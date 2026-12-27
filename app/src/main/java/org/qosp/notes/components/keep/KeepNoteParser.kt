package org.qosp.notes.components.keep

import kotlinx.serialization.json.*
import org.qosp.notes.data.model.Note
import org.qosp.notes.data.model.NoteColor
import org.qosp.notes.data.model.NoteTask

data class KeepAttachment(val path: String, val mimeType: String)
data class KeepNote(val note: Note, val labels: List<String>, val attachments: List<KeepAttachment>, val trashed: Boolean)

object KeepNoteParser {
    fun parse(text: String): KeepNote? {
        val obj = Json.parseToJsonElement(text) as? JsonObject ?: return null
        if (listOf("textContent", "listContent", "createdTimestampUsec", "userEditedTimestampUsec")
                .none { it in obj }) return null

        fun JsonObject.string(key: String) = (get(key) as? JsonPrimitive)?.contentOrNull.orEmpty()
        fun JsonObject.bool(key: String) = (get(key) as? JsonPrimitive)?.booleanOrNull == true
        fun JsonObject.time(key: String) = (get(key) as? JsonPrimitive)?.longOrNull?.div(1_000_000L)?.takeIf { it > 0 }
        fun JsonObject.objects(key: String) = (get(key) as? JsonArray).orEmpty().mapNotNull { it as? JsonObject }

        val list = (obj["listContent"] as? JsonArray)?.takeIf { it.isNotEmpty() || obj.string("textContent").isEmpty() }
        val tasks = mutableListOf<NoteTask>()
        fun addItems(items: JsonArray, depth: Int) {
            items.forEach { element ->
                val item = element as? JsonObject ?: return@forEach
                val explicitDepth = (item["indentLevel"] as? JsonPrimitive)?.intOrNull
                    ?: (item["depth"] as? JsonPrimitive)?.intOrNull
                val level = (explicitDepth ?: if (item.bool("isIndented")) maxOf(1, depth) else depth).coerceIn(0, 2)
                val raw = item.string("text").ifEmpty { (item["text"] as? JsonObject)?.string("text").orEmpty() }
                val content = KeepRichText.toMarkdown(raw, item.string("textHtml"))
                tasks.add(NoteTask(tasks.size.toLong(), content, item.bool("isChecked") || item.bool("checked")).atDepth(level))
                (item["childListItems"] as? JsonArray)?.let { addItems(it, level + 1) }
            }
        }
        if (list != null) addItems(list, 0)
        var body = KeepRichText.toMarkdown(obj.string("textContent"), obj.string("textContentHtml"))
        val links = obj.objects("annotations").map { it.string("url") }.filter { it.isNotBlank() && !body.contains(it) }.distinct()
        if (list == null && links.isNotEmpty()) body = (listOf(body).filter { it.isNotBlank() } + links).joinToString("\n")
        val created = obj.time("createdTimestampUsec") ?: java.time.Instant.now().epochSecond
        val edited = obj.time("userEditedTimestampUsec") ?: created
        val note = Note(
            title = obj.string("title"), content = if (list == null) body else "", isList = list != null,
            taskList = tasks, isPinned = obj.bool("isPinned"), isArchived = obj.bool("isArchived"),
            color = color(obj.string("color")), creationDate = created, modifiedDate = edited,
        )
        return KeepNote(note, obj.objects("labels").map { it.string("name").trim() }.filter { it.isNotEmpty() }.distinct(),
            obj.objects("attachments").map { KeepAttachment(it.string("filePath"), it.string("mimetype")) }
                .filter { it.path.isNotBlank() }, obj.bool("isTrashed"))
    }

private fun color(value: String): NoteColor = when (value.trim().uppercase()) {
        "RED", "CORAL" -> NoteColor.Red
        "ORANGE", "PEACH", "CLAY" -> NoteColor.Orange
        "YELLOW", "SAND" -> NoteColor.Yellow
        "GREEN", "MINT", "SAGE" -> NoteColor.Green
        "TEAL" -> NoteColor.Teal
        "CYAN" -> NoteColor.Cyan
        "BLUE", "SKY", "CERULEAN" -> NoteColor.Blue
        "PURPLE", "DUSK", "LAVENDER" -> NoteColor.Purple
        "PINK", "BLOSSOM" -> NoteColor.Pink
        "BROWN", "COCOA" -> NoteColor.Brown
        "GRAY", "GREY", "FOG", "CHALK" -> NoteColor.Gray
        else -> NoteColor.Default
    }
}
