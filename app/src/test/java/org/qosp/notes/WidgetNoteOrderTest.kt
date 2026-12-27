package org.qosp.notes

import org.junit.Assert.assertEquals
import org.junit.Test
import org.qosp.notes.data.model.Note
import org.qosp.notes.ui.widget.WidgetNoteOrder

class WidgetNoteOrderTest {
    @Test
    fun pinnedNotesComeFirstAndEachGroupUsesMostRecentFirst() {
        val notes = listOf(
            Note(id = 1, modifiedDate = 30),
            Note(id = 2, isPinned = true, modifiedDate = 10),
            Note(id = 3, isPinned = true, modifiedDate = 20),
            Note(id = 4, modifiedDate = 40),
        )
        assertEquals(listOf(3L, 2L, 4L, 1L), WidgetNoteOrder.visibleNotes(notes).map { it.id })
    }

    @Test
    fun hiddenArchivedAndDeletedNotesAreExcluded() {
        val notes = listOf(
            Note(id = 1),
            Note(id = 2, isHidden = true, isPinned = true),
            Note(id = 3, isArchived = true),
            Note(id = 4, isDeleted = true),
        )
        assertEquals(listOf(1L), WidgetNoteOrder.visibleNotes(notes).map { it.id })
    }

    @Test
    fun equalDatesUseIdForStableOrdering() {
        val notes = listOf(Note(id = 1, modifiedDate = 10), Note(id = 2, modifiedDate = 10))
        assertEquals(listOf(2L, 1L), WidgetNoteOrder.visibleNotes(notes).map { it.id })
    }
}
