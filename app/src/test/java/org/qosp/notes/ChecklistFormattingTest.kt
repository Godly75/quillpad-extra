package org.qosp.notes

import org.junit.Assert.*
import org.junit.Test
import org.qosp.notes.data.model.NoteTask
import org.qosp.notes.data.model.TaskHierarchy
import org.qosp.notes.ui.tasks.TaskMarkdown

class ChecklistFormattingTest {
    @Test fun clearingFormattingKeepsVisibleText() {
        assertEquals("Bold and italic, done, highlighted", TaskMarkdown.clearFormatting("**Bold** and _italic_, ~~done~~, ==highlighted=="))
        assertEquals("Heading\nCode", TaskMarkdown.clearFormatting("# Heading\n\n" + 96.toChar() + "Code" + 96.toChar()))
        assertEquals("a link", TaskMarkdown.clearFormatting("[a link](https://example.org)"))
    }

    @Test fun movingCompletedKeepsNestedGroupsTogether() {
        fun task(id: Long, depth: Int, done: Boolean) = NoteTask(id, "$id", done).atDepth(depth)
        val tasks = listOf(
            task(1, 0, true), task(2, 1, false),
            task(3, 0, false), task(4, 1, true), task(5, 1, false), task(6, 2, false),
            task(7, 0, false)
        )
        val sorted = TaskHierarchy.moveCompletedToBottom(tasks)
        assertEquals(listOf(3L, 5L, 6L, 4L, 7L, 1L, 2L), sorted.map { it.id })
        assertEquals(listOf(0, 1, 2, 1, 0, 0, 1), sorted.map { it.depth })
        assertEquals(sorted, TaskHierarchy.moveCompletedToBottom(sorted))
    }
}
