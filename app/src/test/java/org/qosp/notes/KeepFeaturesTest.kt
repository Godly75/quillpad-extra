package org.qosp.notes

import org.junit.Assert.*
import org.junit.Test
import org.qosp.notes.data.history.NoteVersion
import org.qosp.notes.data.model.Attachment
import org.qosp.notes.data.model.Note
import org.qosp.notes.data.model.NoteColor
import org.qosp.notes.data.model.NoteTask
import org.qosp.notes.data.model.Reminder
import org.qosp.notes.data.model.Tag
import org.qosp.notes.ui.search.NoteFilters
import org.qosp.notes.ui.search.NoteTypeFilter
import org.qosp.notes.ui.search.ReminderFilter

class KeepFeaturesTest {
    @Test fun filtersCombineWithAnd() {
        val note = Note(
            color = NoteColor.Red, tags = listOf(Tag("Home", 7)),
            reminders = listOf(Reminder("Soon", 1, 123)),
            attachments = listOf(Attachment(Attachment.Type.IMAGE)),
            isList = true,
        )
        assertTrue(NoteFilters().matches(note))
        assertTrue(NoteFilters(NoteColor.Red, 7, ReminderFilter.WITH, NoteTypeFilter.CHECKLIST).matches(note))
        assertTrue(NoteFilters(type = NoteTypeFilter.WITH_IMAGE).matches(note))
        assertFalse(NoteFilters(color = NoteColor.Blue).matches(note))
        assertFalse(NoteFilters(tagId = 8).matches(note))
        assertFalse(NoteFilters(reminder = ReminderFilter.WITHOUT).matches(note))
        assertFalse(NoteFilters(type = NoteTypeFilter.TEXT).matches(note))
        assertFalse(NoteFilters(type = NoteTypeFilter.WITH_IMAGE).matches(Note()))
    }

    @Test fun restoringTextPreservesOtherNoteProperties() {
        val original = Note(id = 9, title = "Current", color = NoteColor.Blue, isPinned = true,
            attachments = listOf(Attachment(Attachment.Type.IMAGE, "photo")))
        val version = NoteVersion(123, "Earlier", "", true, listOf(NoteTask(1, "Task", true, true)))
        val restored = version.applyTo(original)
        assertTrue(version.sameText(restored))
        assertEquals(9L, restored.id)
        assertEquals(NoteColor.Blue, restored.color)
        assertTrue(restored.isPinned)
        assertEquals(original.attachments, restored.attachments)
    }
}
