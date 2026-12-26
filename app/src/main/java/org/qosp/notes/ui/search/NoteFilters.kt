package org.qosp.notes.ui.search

import org.qosp.notes.data.model.Note
import org.qosp.notes.data.model.NoteColor

enum class ReminderFilter { ANY, WITH, WITHOUT }
enum class NoteTypeFilter { ANY, TEXT, CHECKLIST, WITH_IMAGE }

data class NoteFilters(
    val color: NoteColor? = null,
    val tagId: Long? = null,
    val reminder: ReminderFilter = ReminderFilter.ANY,
    val type: NoteTypeFilter = NoteTypeFilter.ANY,
) {
    val active: Boolean get() = this != NoteFilters()

    fun matches(note: Note): Boolean =
        (color == null || note.color == color) &&
            (tagId == null || note.tags.any { it.id == tagId }) &&
            when (reminder) {
                ReminderFilter.ANY -> true
                ReminderFilter.WITH -> note.reminders.isNotEmpty()
                ReminderFilter.WITHOUT -> note.reminders.isEmpty()
            } && when (type) {
                NoteTypeFilter.ANY -> true
                NoteTypeFilter.TEXT -> !note.isList
                NoteTypeFilter.CHECKLIST -> note.isList
                NoteTypeFilter.WITH_IMAGE -> note.attachments.any { it.type == org.qosp.notes.data.model.Attachment.Type.IMAGE }
            }
}
