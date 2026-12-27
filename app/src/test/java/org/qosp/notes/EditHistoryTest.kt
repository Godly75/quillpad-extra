package org.qosp.notes

import org.junit.Assert.*
import org.junit.Test
import org.qosp.notes.ui.editor.history.EditHistory
import org.qosp.notes.ui.tasks.TaskMarkdown

class EditHistoryTest {
    @Test fun typingGroupsAndUndoRedoRestoresSnapshots() {
        val history = EditHistory<String>()
        history.record("", "a", "typing", 10)
        history.record("a", "ab", "typing", 100)
        history.record("ab", "ab!", time = 150)
        assertEquals("ab", history.undo())
        assertEquals("", history.undo())
        assertFalse(history.canUndo)
        assertEquals("ab", history.redo())
        assertEquals("ab!", history.redo())
    }

    @Test fun newEditDiscardsRedoAndDoesNotMergeAcrossUndo() {
        val history = EditHistory<String>(2)
        history.record("", "a", "typing", 10)
        history.record("a", "b", "other", 20)
        assertEquals("a", history.undo())
        history.record("a", "c", "typing", 30)
        assertFalse(history.canRedo)
        assertEquals("a", history.undo())
        assertEquals("", history.undo())
    }

    @Test fun formattingTogglesWithoutConfusingBoldAndItalic() {
        assertEquals("item", TaskMarkdown.toggle("**item**", "**"))
        assertEquals("**item**", TaskMarkdown.toggle("item", "**"))
        assertEquals("item", TaskMarkdown.toggle("*item*", "_"))
        assertEquals("_item_", TaskMarkdown.toggle("item", "_"))
        assertEquals("*item*", TaskMarkdown.toggle("item", "*"))
        assertEquals("***item***", TaskMarkdown.toggle("**item**", "*"))
        assertEquals("~~item~~", TaskMarkdown.toggle("item", "~~"))
    }
}
