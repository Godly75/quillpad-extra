package org.qosp.notes.data.history

import android.content.Context
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import org.qosp.notes.data.model.Note
import org.qosp.notes.data.model.NoteTask
import java.io.File

@Serializable
data class NoteVersion(
    val timestamp: Long,
    val title: String,
    val content: String,
    val isList: Boolean,
    val tasks: List<NoteTask>,
) {
    fun applyTo(note: Note): Note = note.copy(
        title = title, content = content, isList = isList, taskList = tasks,
        modifiedDate = System.currentTimeMillis() / 1000,
    )

    fun sameText(note: Note) = title == note.title && content == note.content &&
        isList == note.isList && tasks == note.taskList
}

class NoteHistoryStore(context: Context) {
    private val directory = File(context.filesDir, "note_history")
    private val json = Json { ignoreUnknownKeys = true }

    @Synchronized
    fun versions(noteId: Long): List<NoteVersion> = runCatching {
        val file = File(directory, "$noteId.json")
        if (!file.exists()) emptyList() else json.decodeFromString<List<NoteVersion>>(file.readText())
    }.getOrDefault(emptyList())

    @Synchronized
    fun snapshotDue(noteId: Long): Boolean = versions(noteId).firstOrNull()?.let { System.currentTimeMillis() - it.timestamp >= 30_000 } ?: true

    @Synchronized
    fun save(note: Note, force: Boolean = false) {
        if (note.id <= 0 || note.isDeleted || note.isEmpty()) return
        runCatching {
            val previous = versions(note.id)
            val last = previous.firstOrNull()
            val now = System.currentTimeMillis()
            if (last?.sameText(note) == true) return
            if (!force && last != null && now - last.timestamp < 30_000) return
            val version = NoteVersion(now, note.title, note.content, note.isList, note.taskList)
            directory.mkdirs()
            val target = File(directory, "${note.id}.json")
            val temp = File(directory, "${note.id}.tmp")
            temp.writeText(json.encodeToString((listOf(version) + previous).take(30)))
            if (!temp.renameTo(target)) {
                target.writeText(temp.readText())
                temp.delete()
            }
        }
    }

    @Synchronized
    fun delete(noteId: Long) {
        File(directory, "$noteId.json").delete()
        File(directory, "$noteId.tmp").delete()
    }
}
