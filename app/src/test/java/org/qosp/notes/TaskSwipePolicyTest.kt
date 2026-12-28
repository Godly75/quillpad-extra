package org.qosp.notes

import org.junit.Assert.*
import org.junit.Test
import org.qosp.notes.ui.tasks.TaskSwipeAction
import org.qosp.notes.ui.tasks.TaskSwipePolicy

class TaskSwipePolicyTest {
    @Test fun rightSwipeIndentsAndThenReversesIt() {
        assertEquals(TaskSwipeAction.INDENT, TaskSwipePolicy.right(0, true))
        assertEquals(TaskSwipeAction.OUTDENT, TaskSwipePolicy.right(1, true))
        assertEquals(TaskSwipeAction.OUTDENT, TaskSwipePolicy.right(2, false))
        assertNull(TaskSwipePolicy.right(0, false))
    }

    @Test fun contextualLeftMatchesTheDisplayedAction() {
        assertEquals(TaskSwipeAction.OUTDENT, TaskSwipePolicy.contextualLeft(1))
        assertEquals(TaskSwipeAction.OUTDENT, TaskSwipePolicy.contextualLeft(2))
        assertEquals(TaskSwipeAction.MENU, TaskSwipePolicy.contextualLeft(0))
    }

    @Test fun thresholdAndOffsetAreBounded() {
        assertFalse(TaskSwipePolicy.reached(24f, 100))
        assertTrue(TaskSwipePolicy.reached(25f, 100))
        assertFalse(TaskSwipePolicy.reached(1f, 0))
        assertEquals(25f, TaskSwipePolicy.offset(90f, 100), 0f)
        assertEquals(0f, TaskSwipePolicy.offset(-10f, 100), 0f)
    }
}
