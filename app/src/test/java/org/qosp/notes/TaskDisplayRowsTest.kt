package org.qosp.notes

import org.junit.Assert.*
import org.junit.Test
import org.qosp.notes.data.model.NoteTask
import org.qosp.notes.ui.tasks.TaskDisplayRow
import org.qosp.notes.ui.tasks.TaskDisplayRows
import org.qosp.notes.ui.tasks.TaskSwipePolicy

class TaskDisplayRowsTest {
    private val tasks = listOf(
        NoteTask(1, "Done", true),
        NoteTask(2, "Open", false).atDepth(1),
        NoteTask(3, "Also done", true),
        NoteTask(4, "Another", false),
    )

    @Test fun completedAreCollapsedWithoutChangingStoredOrderOrDepth() {
        val rows = TaskDisplayRows.build(tasks, groupCompleted = true, expanded = false)
        assertEquals(listOf(1, 3), rows.filterIsInstance<TaskDisplayRow.Item>().map { it.index })
        assertEquals(TaskDisplayRow.Completed(2, false), rows.last())
        assertEquals(1, tasks[1].depth)
        assertEquals(listOf(1L, 2L, 3L, 4L), tasks.map { it.id })
    }

    @Test fun expandedRowsRetainCanonicalIndices() {
        val rows = TaskDisplayRows.build(tasks, groupCompleted = true, expanded = true)
        assertEquals(TaskDisplayRow.Completed(2, true), rows[2])
        assertEquals(listOf(1, 3, 0, 2), rows.filterIsInstance<TaskDisplayRow.Item>().map { it.index })
    }

    @Test fun previewsAndEmptyCompletedGroupsHaveNoHeader() {
        assertEquals(4, TaskDisplayRows.build(tasks, false, false).size)
        assertTrue(TaskDisplayRows.build(tasks, false, false).all { it is TaskDisplayRow.Item })
        assertTrue(TaskDisplayRows.build(tasks.filterNot { it.isDone }, true, false).all { it is TaskDisplayRow.Item })
    }

    @Test fun indentStopsAndActivatesAtQuarterWidth() {
        assertEquals(100f, TaskSwipePolicy.offset(250f, 400), 0.01f)
        assertEquals(0f, TaskSwipePolicy.offset(-10f, 400), 0.01f)
        assertFalse(TaskSwipePolicy.reached(99f, 400))
        assertTrue(TaskSwipePolicy.reached(100f, 400))
        assertFalse(TaskSwipePolicy.reached(100f, 0))
    }

    @Test fun compactDragKeepsGroupsTogetherAndRestoresRows() {
        val grouped = listOf(
            NoteTask(1, "First", false), NoteTask(2, "Child", false).atDepth(1),
            NoteTask(3, "Deep", false).atDepth(2), NoteTask(4, "Second", false),
            NoteTask(5, "Other child", false).atDepth(1), NoteTask(6, "Last", false),
        )
        val compact = TaskDisplayRows.build(grouped, true, false, compactGroups = true)
            .filterIsInstance<TaskDisplayRow.Item>()
        assertEquals(listOf(0, 1, 2, 3, 4, 5), compact.map { it.index })
        assertEquals(listOf(0, 3, 5), compact.filterNot { it.hiddenInCompactGroup }.map { it.index })
        assertEquals(listOf(1, 2), compact[0].compactDepths)
        assertEquals(listOf(1), compact[3].compactDepths)
        assertEquals(listOf(1, 2, 4), compact.filter { it.hiddenInCompactGroup }.map { it.index })
        assertEquals(6, TaskDisplayRows.build(grouped, true, false).size)
    }
}
