package org.qosp.notes.data.model

import android.os.Parcelable
import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Junction
import androidx.room.PrimaryKey
import androidx.room.Relation
import kotlinx.parcelize.Parcelize
import kotlinx.serialization.Serializable
import java.time.Instant

@Entity(
    tableName = "notes",
    foreignKeys = [
        ForeignKey(
            onDelete = ForeignKey.SET_NULL,
            entity = Notebook::class,
            parentColumns = ["id"],
            childColumns = ["notebookId"]
        ),
    ]
)
@Serializable
data class NoteEntity(
    val title: String,
    val content: String,
    val isList: Boolean,
    val taskList: List<NoteTask>,
    val isArchived: Boolean,
    val isDeleted: Boolean,
    val isPinned: Boolean,
    val isHidden: Boolean,
    val isMarkdownEnabled: Boolean,
    val isLocalOnly: Boolean,
    val isCompactPreview: Boolean,
    val screenAlwaysOn: Boolean,
    val creationDate: Long,
    val modifiedDate: Long,
    val deletionDate: Long?,
    val attachments: List<Attachment>,
    val color: NoteColor,
    @ColumnInfo(index = true)
    val notebookId: Long?,
    @PrimaryKey(autoGenerate = true)
    val id: Long,
)

@Serializable
@Parcelize
data class Note(
    val title: String = "",
    val content: String = "",
    val isList: Boolean = false,
    val taskList: List<NoteTask> = listOf(),
    val isArchived: Boolean = false,
    val isDeleted: Boolean = false,
    val isPinned: Boolean = false,
    val isHidden: Boolean = false,
    val isMarkdownEnabled: Boolean = true,
    val isLocalOnly: Boolean = false,
    val isCompactPreview: Boolean = false,
    val screenAlwaysOn: Boolean = false,
    val creationDate: Long = Instant.now().epochSecond,
    val modifiedDate: Long = Instant.now().epochSecond,
    val deletionDate: Long? = null,
    val attachments: List<Attachment> = listOf(),
    val color: NoteColor = NoteColor.Default,
    val notebookId: Long? = null,
    val id: Long = 0L,
    @Relation(
        entity = Tag::class,
        parentColumn = "id",
        entityColumn = "id",
        associateBy = Junction(
            value = NoteTagJoin::class,
            parentColumn = "noteId",
            entityColumn = "tagId",
        )
    )
    val tags: List<Tag> = listOf(),
    @Relation(
        parentColumn = "id",
        entityColumn = "noteId",
    )
    val reminders: List<Reminder> = listOf(),
) : Parcelable {

    fun isEmpty(): Boolean {
        val baseCondition =
            title.isBlank() && attachments.isEmpty() && reminders.isEmpty() && tags.isEmpty()
        return when {
            isList -> baseCondition && taskList.isEmpty()
            else -> baseCondition && content.isBlank()
        }
    }

    private fun indentationDepth(prefix: String, previousDepth: Int): Int {
        val width = prefix.count { it == ' ' } + 4 * prefix.count { it == '\t' }
        val requested = (width + 3) / 4
        return minOf(requested, 2, (previousDepth + 1).coerceAtLeast(0))
    }

    fun stringToTaskList(): List<NoteTask> {
        val tasks = mutableListOf<NoteTask>()
        content.lines().forEachIndexed { index, line ->
            val prefix = line.takeWhile { it == ' ' || it == '\t' }
            val depth = indentationDepth(prefix, tasks.lastOrNull()?.depth ?: -1)
            tasks.add(NoteTask(index.toLong(), line.trim(), false).atDepth(depth))
        }
        return tasks
    }

    fun mdToTaskList(content: String): List<NoteTask> {
        val pattern = Regex("""^([ \t]*)[-+*] *\[([ xX])](.*)$""")
        val colorPattern = Regex("""\s*<!-- quillpad-color:([A-Za-z]+) -->\s*$""")
        val tasks = mutableListOf<NoteTask>()
        content.lines().forEachIndexed { index, line ->
            val match = pattern.find(line)
            if (match != null) {
                val depth = indentationDepth(match.groupValues[1], tasks.lastOrNull()?.depth ?: -1)
                val raw = match.groupValues[3].trim()
                val colorMatch = colorPattern.find(raw)
                val color = colorMatch?.groupValues?.get(1)?.let { name ->
                    NoteColor.entries.find { it.name.equals(name, ignoreCase = true) }
                }
                val text = if (color != null && colorMatch != null) raw.removeRange(colorMatch.range).trimEnd() else raw
                tasks.add(NoteTask(index.toLong(), text, match.groupValues[2].equals("x", true), color = color ?: NoteColor.Default).atDepth(depth))
            } else if (line.isNotBlank() && tasks.isNotEmpty()) {
                val last = tasks.removeAt(tasks.lastIndex)
                tasks.add(last.copy(content = last.content + "\n" + line.trim()))
            }
        }
        return tasks
    }

    fun toStorableContent(): String {
        return when {
            isList -> taskListToMd()
            else -> content
        }
    }

    fun taskListToMd(): String {
        return taskList.joinToString("\n") {
            val prefix = if (it.isDone) "- [x]" else "- [ ]"
            val indent = "    ".repeat(it.depth)
            val color = if (it.color == NoteColor.Default) "" else " <!-- quillpad-color:" + it.color.name + " -->"
            indent + prefix + " " + it.content.trim() + color
        }
    }

    fun taskListToString(withCheckmarks: Boolean = false): String {
        return taskList.joinToString("\n") {
            val prefix = when {
                withCheckmarks -> if (it.isDone) "☑ " else "☐ "
                else -> ""
            }
            "    ".repeat(it.depth) + prefix + it.content.trim()
        }
    }

    fun toEntity(): NoteEntity = NoteEntity(
        title = title,
        content = content,
        isList = isList,
        taskList = taskList,
        isArchived = isArchived,
        isDeleted = isDeleted,
        isPinned = isPinned,
        isHidden = isHidden,
        isMarkdownEnabled = isMarkdownEnabled,
        isLocalOnly = isLocalOnly,
        isCompactPreview = isCompactPreview,
        screenAlwaysOn = screenAlwaysOn,
        creationDate = creationDate,
        modifiedDate = modifiedDate,
        deletionDate = deletionDate,
        attachments = attachments,
        color = color,
        notebookId = notebookId,
        id = id
    )
}
