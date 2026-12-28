package org.qosp.notes

import org.junit.Assert.*
import org.junit.Test
import org.qosp.notes.ui.tasks.TaskDragPolicy

class TaskDragPolicyTest {
    private val targets = listOf(
        TaskDragPolicy.Target(1, 100f), TaskDragPolicy.Target(2, 200f),
        TaskDragPolicy.Target(3, 300f), TaskDragPolicy.Target(4, 400f),
    )

    @Test fun neverSkipsNeighborsEvenForLargeMovements() {
        assertNull(TaskDragPolicy.targetPosition(1, 390f, targets.filter { it.position > 2 }, 8f))
        assertEquals(2, TaskDragPolicy.targetPosition(1, 390f, targets, 8f))
        assertEquals(3, TaskDragPolicy.targetPosition(4, 90f, targets, 8f))
    }

    @Test fun skipsCollapsedChildrenWithoutSkippingVisibleGroups() {
        val groups = listOf(TaskDragPolicy.Target(3, 100f), TaskDragPolicy.Target(8, 200f), TaskDragPolicy.Target(12, 300f))
        assertEquals(8, TaskDragPolicy.targetPosition(3, 350f, groups, 8f, null, 8))
        assertNull(TaskDragPolicy.targetPosition(3, 350f, groups.filter { it.position == 12 }, 8f, null, 8))
        assertEquals(3, TaskDragPolicy.targetPosition(8, 90f, groups, 8f, 3, 12))
    }

    @Test fun requiresCrossingTheNeighborWithMargin() {
        assertNull(TaskDragPolicy.targetPosition(1, 207f, targets, 8f))
        assertEquals(2, TaskDragPolicy.targetPosition(1, 208f, targets, 8f))
        assertNull(TaskDragPolicy.targetPosition(3, 193f, targets, 8f))
        assertEquals(2, TaskDragPolicy.targetPosition(3, 192f, targets, 8f))
    }
}
