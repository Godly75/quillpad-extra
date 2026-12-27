package org.qosp.notes.components.keep

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import org.qosp.notes.App
import org.qosp.notes.data.model.Attachment
import org.qosp.notes.data.model.Note
import org.qosp.notes.data.model.Tag
import org.qosp.notes.data.repo.NoteRepository
import org.qosp.notes.data.repo.TagRepository
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.security.MessageDigest
import java.util.zip.ZipEntry
import java.util.zip.ZipFile

data class KeepImportResult(val imported: Int, val skipped: Int, val failed: Int, val missingAttachments: Int, val updated: Int = 0)

data class KeepRemovalCandidate(val note: Note, val fingerprint: String)
data class KeepRemovalPreview(val candidates: List<KeepRemovalCandidate>, val skipped: Int)
data class KeepRemovalResult(val moved: Int, val skipped: Int)

/** Imports a user-selected Takeout archive into private app storage. */
class KeepImporter(
    private val context: Context,
    private val notes: NoteRepository,
    private val tags: TagRepository,
) {
    companion object {
        private const val MAX_ARCHIVE = 1024L * 1024 * 1024
        private const val MAX_JSON = 4L * 1024 * 1024
        private const val MAX_ATTACHMENT = 100L * 1024 * 1024
        private const val MAX_ENTRIES = 100_000
        private const val MAX_NOTES = 20_000
    }

    suspend fun importArchive(uri: Uri, replaceExisting: Boolean = false): KeepImportResult = withContext(Dispatchers.IO) {
        val archive = File.createTempFile("keep_import_", ".zip", context.cacheDir)
        try {
            val input = context.contentResolver.openInputStream(uri) ?: throw IOException("Cannot open archive")
            input.use { source -> archive.outputStream().use { source.copyLimitedTo(it, MAX_ARCHIVE) } }
            ZipFile(archive).use { zip ->
                val all = zip.entries().asSequence().take(MAX_ENTRIES + 1).toList()
                require(all.size <= MAX_ENTRIES) { "Too many archive entries" }
                val entries = all.filter { !it.isDirectory && isKeepPath(it.name) }
                val jsonEntries = entries.filter { it.name.endsWith(".json", ignoreCase = true) }
                require(jsonEntries.size <= MAX_NOTES) { "Too many notes" }
                val byPath = entries.mapNotNull { entry -> cleanPath(entry.name)?.let { it to entry } }
                    .groupBy({ it.first }, { it.second })
                val importedKeys = context.getSharedPreferences("keep_import", Context.MODE_PRIVATE)
                val tagCache = mutableMapOf<String, Long>()
                val existingNotes = if (replaceExisting) notes.getAll().first().filterNot { it.isDeleted } else emptyList()
                val existingById = existingNotes.associateBy { it.id }
                val existingByDate = existingNotes.groupBy { it.creationDate }
                val claimedIds = mutableSetOf<Long>()
                var imported = 0
                var updated = 0
                var skipped = 0
                var failed = 0
                var missing = 0
                var mediaBytes = 0L
                var recognized = 0
                var jsonBytes = 0L
                for (entry in jsonEntries) {
                    currentCoroutineContext().ensureActive()
                    val files = mutableListOf<File>()
                    var inserted = false
                    try {
                        val bytes = zip.getInputStream(entry).use { it.readLimited(MAX_JSON) }
                        jsonBytes += bytes.size
                        require(jsonBytes <= 128L * 1024 * 1024) { "Too much note data" }
                        val key = fingerprint(entry.name, bytes)
                        val wasImported = importedKeys.getBoolean(key, false)
                        if (wasImported && !replaceExisting) {
                            recognized++
                            skipped++
                            continue
                        }
                        val parsed = KeepNoteParser.parse(bytes.toString(Charsets.UTF_8))
                        if (parsed != null) recognized++
                        if (parsed == null) continue
                        if (parsed.trashed) {
                            skipped++
                            continue
                        }
                        val existing = if (wasImported) {
                            val recordedId = importedKeys.getLong("id_" + key, -1L)
                            if (recordedId >= 0) existingById[recordedId]
                            else existingByDate[parsed.note.creationDate].orEmpty()
                                .filter { KeepImportMatcher.legacyIdentityMatches(parsed, it) }.singleOrNull()
                        } else null
                        if (wasImported && (existing == null || !claimedIds.add(existing.id))) {
                            skipped++
                            continue
                        }
                        val missingBefore = missing
                        val attachments = parsed.attachments.mapNotNull { ref ->
                            val media = findAttachment(entry.name, ref.path, byPath)
                            if (media == null || media.size > MAX_ATTACHMENT) {
                                missing++
                                return@mapNotNull null
                            }
                            try {
                                val name = ref.path.replace('\\', '/').substringAfterLast('/')
                                val ext = name.substringAfterLast('.', "").takeIf { it.matches(Regex("[A-Za-z0-9]{1,10}")) }
                                val dir = File(context.filesDir, App.MEDIA_FOLDER).apply { mkdirs() }
                                val file = File.createTempFile("keep_", if (ext == null) ".bin" else "." + ext, dir)
                                files.add(file)
                                val written = try {
                                    zip.getInputStream(media).use { source ->
                                        file.outputStream().use { source.copyLimitedTo(it, minOf(MAX_ATTACHMENT, MAX_ARCHIVE - mediaBytes)) }
                                }
                                } catch (e: IOException) {
                                    file.delete()
                                    files.remove(file)
                                    throw e
                                }
                                mediaBytes += written
                                val type = when {
                                    ref.mimeType.startsWith("image/", true) -> Attachment.Type.IMAGE
                                    ref.mimeType.startsWith("audio/", true) -> Attachment.Type.AUDIO
                                    ref.mimeType.startsWith("video/", true) -> Attachment.Type.VIDEO
                                    else -> Attachment.Type.GENERIC
                                }
                                Attachment(type = type, path = file.name, description = name)
                            } catch (e: IOException) {
                                missing++
                                null
                            }
                        }
                        val media = if (existing != null && missing != missingBefore) {
                            files.forEach { it.delete() }
                            files.clear()
                            existing.attachments
                        } else attachments
                        val replacement = existing?.copy(
                            title = parsed.note.title, content = parsed.note.content,
                            isList = parsed.note.isList, taskList = parsed.note.taskList,
                            isPinned = parsed.note.isPinned, isArchived = parsed.note.isArchived,
                            color = parsed.note.color, creationDate = parsed.note.creationDate,
                            modifiedDate = parsed.note.modifiedDate, attachments = media,
                        )
                        val id = if (replacement != null) {
                            notes.updateNotes(replacement, sync = false)
                            replacement.id
                        } else notes.insertNote(parsed.note.copy(attachments = media))
                        inserted = true
                        importedKeys.edit().putBoolean(key, true).putLong("id_" + key, id).commit()
                        if (existing != null) {
                            for (tag in existing.tags.filter { it.name !in parsed.labels }) {
                                tags.deleteTagFromNote(tag.id, id, shouldSync = false)
                            }
                        }
                        for (label in parsed.labels) {
                            val tagId = tagCache[label] ?: (tags.getByName(label).first()?.id
                                ?: tags.insert(Tag(label))).also { tagCache[label] = it }
                            tags.addTagToNote(tagId, id, shouldSync = false)
                        }
                        val finalNote = notes.getById(id).first()
                        if (finalNote != null) notes.updateNotes(finalNote.copy(tags = tags.getByNoteId(id).first()))
                        if (replacement != null) updated++ else imported++
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        failed++
                    } finally {
                        if (!inserted) files.forEach { it.delete() }
                    }
                }
                if (recognized == 0) {
                    throw IOException("No Keep notes found")
                }
                KeepImportResult(imported, skipped, failed, missing, updated)
            }
        } finally {
            archive.delete()
        }
    }

    /** Finds unchanged notes from a previous import of this archive. */
    suspend fun previewRemoval(uri: Uri): KeepRemovalPreview = withContext(Dispatchers.IO) {
        val archive = File.createTempFile("keep_review_", ".zip", context.cacheDir)
        try {
            val input = context.contentResolver.openInputStream(uri) ?: throw IOException("Cannot open archive")
            input.use { source -> archive.outputStream().use { source.copyLimitedTo(it, MAX_ARCHIVE) } }
            val prefs = context.getSharedPreferences("keep_import", Context.MODE_PRIVATE)
            val existing = notes.getAll().first().filterNot { it.isDeleted }.groupBy { it.creationDate }
            val candidates = mutableListOf<KeepRemovalCandidate>()
            val used = mutableSetOf<Long>()
            var skipped = 0
            ZipFile(archive).use { zip ->
                val entries = zip.entries().asSequence().take(MAX_ENTRIES + 1).toList()
                require(entries.size <= MAX_ENTRIES) { "Too many archive entries" }
                val json = entries.filter { !it.isDirectory && isKeepPath(it.name) && it.name.endsWith(".json", true) }
                require(json.size <= MAX_NOTES) { "Too many notes" }
                var total = 0L
                for (entry in json) {
                    currentCoroutineContext().ensureActive()
                    val bytes = zip.getInputStream(entry).use { it.readLimited(MAX_JSON) }
                    total += bytes.size
                    require(total <= 128L * 1024 * 1024) { "Too much note data" }
                    val key = fingerprint(entry.name, bytes)
                    if (!prefs.getBoolean(key, false)) continue
                    val parsed = KeepNoteParser.parse(bytes.toString(Charsets.UTF_8))
                    if (parsed == null || parsed.trashed) {
                        skipped++
                        continue
                    }
                    val recordedId = prefs.getLong("id_" + key, -1L)
                    val matches = existing[parsed.note.creationDate].orEmpty().filter {
                        (recordedId < 0 || it.id == recordedId) && it.id !in used && KeepImportMatcher.matches(parsed, it)
                    }
                    val match = matches.singleOrNull()
                    if (match == null) {
                        skipped++
                    } else {
                        used.add(match.id)
                        candidates.add(KeepRemovalCandidate(match, key))
                    }
                }
            }
            KeepRemovalPreview(candidates, skipped)
        } finally {
            archive.delete()
        }
    }

    /** Rechecks each snapshot before moving it to trash. */
    suspend fun removeImported(preview: KeepRemovalPreview): KeepRemovalResult = withContext(Dispatchers.IO) {
        val current = notes.getAll().first().associateBy { it.id }
        val unchanged = preview.candidates.filter { current[it.note.id] == it.note && !it.note.isDeleted }
        if (unchanged.isNotEmpty()) {
            notes.moveNotesToBin(*unchanged.map { it.note }.toTypedArray())
            val prefs = context.getSharedPreferences("keep_import", Context.MODE_PRIVATE).edit()
            for (candidate in unchanged) {
                prefs.remove(candidate.fingerprint)
                prefs.remove("id_" + candidate.fingerprint)
            }
            prefs.commit()
        }
        KeepRemovalResult(unchanged.size, preview.skipped + preview.candidates.size - unchanged.size)
    }

    private fun findAttachment(notePath: String, ref: String, entries: Map<String, List<ZipEntry>>): ZipEntry? {
        val cleaned = cleanPath(ref) ?: return null
        val parent = cleanPath(notePath)?.substringBeforeLast('/', "") ?: return null
        val direct = listOf(parent + "/" + cleaned, cleaned).mapNotNull { entries[it]?.singleOrNull() }
        if (direct.isNotEmpty()) return direct.first()
        return entries.filterKeys { it.substringAfterLast('/') == cleaned.substringAfterLast('/') }
            .values.flatten().singleOrNull()
    }

    private fun isKeepPath(path: String): Boolean {
        val clean = cleanPath(path) ?: return false
        return '/' !in clean || clean.split('/').dropLast(1).any { it.equals("Keep", true) }
    }

    private fun cleanPath(path: String): String? {
        val parts = path.replace('\\', '/').split('/').filter { it.isNotEmpty() && it != "." }
        if (parts.any { it == ".." } || parts.isEmpty()) return null
        return parts.joinToString("/")
    }

    private fun fingerprint(name: String, bytes: ByteArray): String {
        val digest = MessageDigest.getInstance("SHA-256")
        digest.update(name.toByteArray(Charsets.UTF_8))
        digest.update(0.toByte())
        return digest.digest(bytes).joinToString("") { "%02x".format(it) }
    }

    private fun InputStream.readLimited(limit: Long): ByteArray =
        java.io.ByteArrayOutputStream().also { copyLimitedTo(it, limit) }.toByteArray()

    private fun InputStream.copyLimitedTo(output: OutputStream, limit: Long): Long {
        require(limit >= 0)
        val buffer = ByteArray(8192)
        var total = 0L
        while (true) {
            val read = read(buffer)
            if (read < 0) break
            total += read
            if (total > limit) throw IOException("Import size limit exceeded")
            output.write(buffer, 0, read)
        }
        return total
    }
}
