package org.qosp.notes.components.keep

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.longOrNull
import org.qosp.notes.data.model.Note
import org.qosp.notes.data.model.NoteColor
import org.qosp.notes.data.model.NoteTask

data class KeepAttachment(val path: String, val mimeType: String)

data class KeepNote(
    val note: Note,
    val labels: List<String>,
    val attachments: List<KeepAttachment>,
    val trashed: Boolean,
)

/** Reads the structured JSON files in a Takeout Keep export. */
object KeepNoteParser {
    fun parse(text: String): KeepNote? {
        val obj = Json.parseToJsonElement(text) as? JsonObject ?: return null
        if (listOf("textContent", "listContent", "createdTimestampUsec", "userEditedTimestampUsec")
                .none { it in obj }) return null

        fun JsonObject.string(key: String) = (get(key) as? JsonPrimitive)?.contentOrNull.orEmpty()
        fun JsonObject.bool(key: String) = (get(key) as? JsonPrimitive)?.booleanOrNull == true
        fun JsonObject.time(key: String) = (get(key) as? JsonPrimitive)?.longOrNull?.div(1_000_000L)
            ?.takeIf { it > 0 }
        fun JsonObject.objects(key: String) = (get(key) as? JsonArray).orEmpty().mapNotNull { it as? JsonObject }

        val list = (obj["listContent"] as? JsonArray)?.takeIf { it.isNotEmpty() || obj.string("textContent").isEmpty() }
        val tasks = mutableListOf<NoteTask>()
        fun addItems(items: JsonArray, depth: Int) {
            items.forEach { element ->
                val item = element as? JsonObject ?: return@forEach
                val level = if (item.bool("isIndented")) maxOf(1, depth) else depth
                tasks.add(NoteTask(tasks.size.toLong(), item.string("text"), item.bool("isChecked")).atDepth(level))
                (item["childListItems"] as? JsonArray)?.let { addItems(it, depth + 1) }
            }
        }
        if (list != null) addItems(list, 0)
        var body = obj.string("textContent")
        val links = obj.objects("annotations").map { it.string("url") }.filter { it.isNotBlank() && !body.contains(it) }.distinct()
        if (list == null && links.isNotEmpty()) {
            body = (listOf(body).filter { it.isNotBlank() } + links).joinToString("\n")
        }
        val created = obj.time("createdTimestampUsec") ?: java.time.Instant.now().epochSecond
        val edited = obj.time("userEditedTimestampUsec") ?: created
        val note = Note(
            title = obj.string("title"),
            content = if (list == null) body else "",
            isList = list != null,
            taskList = tasks,
            isPinned = obj.bool("isPinned"),
            isArchived = obj.bool("isArchived"),
            color = color(obj.string("color")),
            creationDate = created,
            modifiedDate = edited,
        )
        return KeepNote(
            note,
            obj.objects("labels").map { it.string("name").trim() }.filter { it.isNotEmpty() }.distinct(),
            obj.objects("attachments").map { KeepAttachment(it.string("filePath"), it.string("mimetype")) }
                .filter { it.path.isNotBlank() },
            obj.bool("isTrashed"),
        )
    }

    private fun color(value: String): NoteColor = when (value.uppercase()) {
        "CORAL" -> NoteColor.Red
        "PEACH", "CLAY" -> NoteColor.Orange
        "SAND" -> NoteColor.Yellow
        "MINT", "SAGE" -> NoteColor.Green
        "FOG" -> NoteColor.Gray
        "DUSK", "LAVENDER" -> NoteColor.Purple
        "BLOSSOM" -> NoteColor.Pink
        "CHALK" -> NoteColor.Gray
        "SKY" -> NoteColor.Blue
        "COCOA" -> NoteColor.Brown
        else -> NoteColor.Default
    }
}
