package org.qosp.notes

import org.junit.Assert.*
import org.junit.Test
import org.qosp.notes.ui.tasks.TaskGroupVisibility

class TaskGroupVisibilityTest {
    @Test fun dragDoesNotExpandManuallyCollapsedGroups() {
        val collapsed = TaskGroupVisibility(collapsed = true)
        assertTrue(collapsed.copy(dragging = true).copy(dragging = false).compact)
    }

    @Test fun dragCompactsOnlyUntilReleased() {
        val dragging = TaskGroupVisibility(dragging = true)
        assertTrue(dragging.compact)
        assertFalse(dragging.copy(dragging = false).compact)
        assertTrue(dragging.copy(collapsed = true, dragging = false).compact)
    }
}
