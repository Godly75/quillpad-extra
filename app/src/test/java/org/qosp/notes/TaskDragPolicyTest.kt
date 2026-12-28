package org.qosp.notes

import org.junit.Assert.*
import org.junit.Test
import org.qosp.notes.ui.tasks.TaskDragPolicy

class TaskDragPolicyTest {
    private val targets = listOf(
        TaskDragPolicy.Target(1, 100f), TaskDragPolicy.Target(2, 200f),
        TaskDragPolicy.Target(3, 300f), TaskDragPolicy.Target(4, 400f),
    )

    @Test fun scrollsOnlyNearViewportEdgesInBothDirections() {
        fun step(y: Float, elapsed: Long = 16L) =
            TaskDragPolicy.edgeScrollStep(y, 100f, 900f, 64f, 500f, elapsed)
        assertEquals(0f, step(500f), 0.001f)
        assertEquals(-8f, step(100f), 0.001f)
        assertEquals(8f, step(900f), 0.001f)
        assertEquals(4f, step(868f), 0.001f)
        assertEquals(16f, step(950f, 1000L), 0.001f)
        assertEquals(0f, step(900f, 0L), 0.001f)
    }

    @Test fun handlesClippedAndEmptyViewports() {
        assertEquals(-8f, TaskDragPolicy.edgeScrollStep(50f, 50f, 450f, 80f, 500f, 16L), 0.001f)
        assertEquals(8f, TaskDragPolicy.edgeScrollStep(450f, 50f, 450f, 80f, 500f, 16L), 0.001f)
        assertEquals(0f, TaskDragPolicy.edgeScrollStep(200f, 300f, 300f, 80f, 500f, 16L), 0.001f)
    }

    @Test fun keepsDraggedRowUnderPointerWhenViewportMoves() {
        assertEquals(30f, TaskDragPolicy.dragTranslation(300f, 320f, 350f, 300f), 0.001f)
        assertEquals(130f, TaskDragPolicy.dragTranslation(300f, 320f, 350f, 200f), 0.001f)
        assertEquals(-70f, TaskDragPolicy.dragTranslation(300f, 320f, 350f, 400f), 0.001f)
    }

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
