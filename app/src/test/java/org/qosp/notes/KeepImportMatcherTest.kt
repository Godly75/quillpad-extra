package org.qosp.notes

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.qosp.notes.components.keep.KeepImportMatcher
import org.qosp.notes.components.keep.KeepNote
import org.qosp.notes.components.keep.KeepAttachment
import org.qosp.notes.data.model.Attachment
import org.qosp.notes.data.model.Note
import org.qosp.notes.data.model.NoteTask
import org.qosp.notes.data.model.Tag

class KeepImportMatcherTest {
    private val original = Note(
        title = "List", isList = true, creationDate = 10, modifiedDate = 20,
        taskList = listOf(NoteTask(0, "One", false), NoteTask(1, "Two", true)),
    )
    private val imported = KeepNote(original, emptyList(), emptyList(), false)

    @Test fun matchesUnchangedNotesWithDifferentDatabaseIds() {
        assertTrue(KeepImportMatcher.matches(imported, original.copy(id = 123)))
    }

    @Test fun protectsEditedNotesAndChangedHierarchy() {
        assertFalse(KeepImportMatcher.matches(imported, original.copy(title = "Changed")))
        assertFalse(KeepImportMatcher.matches(imported, original.copy(modifiedDate = 21)))
        assertFalse(KeepImportMatcher.matches(imported, original.copy(
            taskList = listOf(original.taskList[0], original.taskList[1].atDepth(1)),
        )))
        assertFalse(KeepImportMatcher.matches(imported, original.copy(isPinned = true)))
        assertFalse(KeepImportMatcher.matches(imported, original.copy(isDeleted = true)))
        assertFalse(KeepImportMatcher.matches(imported, original.copy(tags = listOf(Tag("New")))))
    }

    @Test fun comparesAttachmentNamesAndLabels() {
        val source = KeepNote(original, listOf("Work"), listOf(KeepAttachment("folder/photo.jpg", "image/jpeg")), false)
        val note = original.copy(tags = listOf(Tag("Work")), attachments = listOf(
            Attachment(path = "local-file.jpg", description = "photo.jpg"),
        ))
        assertTrue(KeepImportMatcher.matches(source, note))
        assertFalse(KeepImportMatcher.matches(source, note.copy(attachments = emptyList())))
    }
}
