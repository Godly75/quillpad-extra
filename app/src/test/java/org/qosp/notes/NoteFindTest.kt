package org.qosp.notes

import org.junit.Assert.*
import org.junit.Test
import org.qosp.notes.ui.editor.find.NoteFind

class NoteFindTest {
    @Test fun findsCaseInsensitiveNonOverlappingRanges() {
        assertEquals(listOf(NoteFind.Range(0, 3), NoteFind.Range(4, 7)), NoteFind.ranges("One ONE", "one"))
        assertEquals(listOf(NoteFind.Range(0, 2)), NoteFind.ranges("aaa", "aa"))
        assertTrue(NoteFind.ranges("text", "").isEmpty())
    }

    @Test fun ordersTitleBodyAndChecklistMatches() {
        val matches = NoteFind.matches("a", "A", "ba", listOf("none", "a a"))
        assertEquals(listOf(NoteFind.Field.TITLE, NoteFind.Field.BODY, NoteFind.Field.TASK, NoteFind.Field.TASK), matches.map { it.field })
        assertEquals(listOf(-1, -1, 1, 1), matches.map { it.taskIndex })
        assertEquals(listOf(0, 0, 0, 1), matches.map { it.occurrence })
    }
}
