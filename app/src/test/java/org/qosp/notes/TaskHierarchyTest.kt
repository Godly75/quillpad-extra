package org.qosp.notes

import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.qosp.notes.data.model.Note
import org.qosp.notes.data.model.NoteTask
import org.qosp.notes.data.model.TaskHierarchy

class TaskHierarchyTest {
    private fun task(id: Long, subtask: Boolean = false) = NoteTask(id, "Item $id", false, subtask)

    @Test
    fun indentRequiresPreviousItemAndPreservesExistingGroups() {
        val tasks = listOf(task(1), task(2, true), task(3), task(4, true), task(5))
        assertFalse(TaskHierarchy.canIndent(tasks, 0))
        assertFalse(TaskHierarchy.canIndent(tasks, 2))
        assertTrue(TaskHierarchy.canIndent(tasks, 4))
        assertEquals(tasks, TaskHierarchy.setIndented(tasks, 2, true))
        assertTrue(TaskHierarchy.setIndented(tasks, 4, true).last().isSubtask)
    }

    @Test
    fun outdentKeepsRemainingSiblingsWithTheirParent() {
        val tasks = listOf(task(1), task(2, true), task(3, true), task(4))
        val result = TaskHierarchy.setIndented(tasks, 1, false)
        assertEquals(listOf(1L, 3L, 2L, 4L), result.map { it.id })
        assertEquals(listOf(false, true, false, false), result.map { it.isSubtask })
    }

    @Test
    fun removingParentPromotesItsChildren() {
        val result = TaskHierarchy.remove(listOf(task(1), task(2), task(3, true), task(4, true)), 1)
        assertEquals(listOf(1L, 3L, 4L), result.map { it.id })
        assertTrue(result.none { it.isSubtask })
    }

    @Test
    fun movingParentMovesItsChildrenAndChildCannotCrossGroups() {
        val tasks = listOf(task(1), task(2, true), task(3), task(4, true), task(5))
        assertEquals(listOf(3L, 4L, 1L, 2L, 5L), TaskHierarchy.move(tasks, 0, 3).map { it.id })
        assertEquals(tasks, TaskHierarchy.move(tasks, 1, 3))
    }

    @Test
    fun markdownRoundTripPreservesIndentAndCompletion() {
        val note = Note(isList = true, taskList = listOf(task(1), task(2, true).copy(isDone = true), task(3)))
        val markdown = note.taskListToMd()
        assertEquals("- [ ] Item 1\n    - [x] Item 2\n- [ ] Item 3", markdown)
        val restored = note.mdToTaskList(markdown)
        assertEquals(note.taskList.map { it.content }, restored.map { it.content })
        assertEquals(note.taskList.map { it.isSubtask }, restored.map { it.isSubtask })
        assertEquals(note.taskList.map { it.isDone }, restored.map { it.isDone })
    }

    @Test
    fun legacyTaskJsonDefaultsToTopLevel() {
        val restored = Json.decodeFromString<NoteTask>("""{"id":1,"content":"Old item","isDone":false}""")
        assertFalse(restored.isSubtask)
        assertEquals(restored, Json.decodeFromString<NoteTask>(Json.encodeToString(restored)))
    }
}
