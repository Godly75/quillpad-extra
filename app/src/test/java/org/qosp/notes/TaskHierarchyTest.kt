package org.qosp.notes

import kotlinx.serialization.json.Json
import org.junit.Assert.*
import org.junit.Test
import org.qosp.notes.data.model.Note
import org.qosp.notes.data.model.NoteColor
import org.qosp.notes.data.model.NoteTask
import org.qosp.notes.data.model.TaskHierarchy

class TaskHierarchyTest {
    private fun task(id: Long, depth: Int = 0) = NoteTask(id, "Item $id", false).atDepth(depth)
    private fun List<NoteTask>.ids() = map { it.id }
    private fun List<NoteTask>.depths() = map { it.depth }

    @Test fun indentSupportsTwoLevelsAndMovesChildren() {
        val tasks = listOf(task(1), task(2), task(3, 1), task(4))
        val result = TaskHierarchy.setIndented(tasks, 1, true)
        assertEquals(listOf(0, 1, 2, 0), result.depths())
        assertFalse(TaskHierarchy.canIndent(result, 2))
        assertFalse(TaskHierarchy.canIndent(result, 0))
        assertTrue(TaskHierarchy.canIndent(result, 3))
    }

    @Test fun outdentKeepsSiblingsWithTheirParent() {
        val tasks = listOf(task(1), task(2, 1), task(3, 2), task(4, 2), task(5, 1), task(6))
        val result = TaskHierarchy.setIndented(tasks, 2, false)
        assertEquals(listOf(1L, 2L, 4L, 3L, 5L, 6L), result.ids())
        assertEquals(listOf(0, 1, 2, 1, 1, 0), result.depths())
    }

    @Test fun checkingAndUncheckingParentUpdatesOnlyItsDescendants() {
        val tasks = listOf(task(1), task(2, 1), task(3, 2), task(4, 1), task(5), task(6, 1))
        val checked = TaskHierarchy.setCompleted(tasks, 0, true)
        assertEquals(listOf(true, true, true, true, false, false), checked.map { it.isDone })
        assertEquals(tasks.ids(), checked.ids())
        assertEquals(tasks.depths(), checked.depths())
        val unchecked = TaskHierarchy.setCompleted(checked, 0, false)
        assertEquals(tasks, unchecked)
    }

    @Test fun nestedParentAffectsOnlyItsOwnSubtree() {
        val tasks = listOf(task(1), task(2, 1), task(3, 2), task(4, 1), task(5))
        val checked = TaskHierarchy.setCompleted(tasks, 1, true)
        assertEquals(listOf(false, true, true, false, false), checked.map { it.isDone })
        val leaf = TaskHierarchy.setCompleted(checked, 2, false)
        assertEquals(listOf(false, true, false, false, false), leaf.map { it.isDone })
    }

    @Test fun completingAnAlreadyCheckedParentRepairsMixedChildren() {
        val tasks = listOf(task(1).copy(isDone = true), task(2, 1), task(3, 2).copy(isDone = true), task(4))
        val checked = TaskHierarchy.setCompleted(tasks, 0, true)
        assertEquals(listOf(true, true, true, false), checked.map { it.isDone })
        assertEquals(checked, TaskHierarchy.setCompleted(checked, 0, true))
        assertEquals(tasks, TaskHierarchy.setCompleted(tasks, -1, false))
    }

    @Test fun removingParentPromotesDescendantsOneLevel() {
        val result = TaskHierarchy.remove(listOf(task(1), task(2, 1), task(3, 2), task(4, 1)), 0)
        assertEquals(listOf(2L, 3L, 4L), result.ids())
        assertEquals(listOf(0, 1, 0), result.depths())
    }

    @Test fun movingBlocksPreservesDescendantsAcrossGroups() {
        val tasks = listOf(task(1), task(2, 1), task(3, 2), task(4, 1), task(5), task(6, 1), task(7, 2))
        val moved = TaskHierarchy.move(tasks, 1, 5)
        assertEquals(listOf(1L, 4L, 5L, 6L, 7L, 2L, 3L), moved.ids())
        assertEquals(listOf(0, 1, 0, 1, 2, 1, 2), moved.depths())
        assertEquals(tasks, TaskHierarchy.move(tasks, 1, 2))
        assertEquals(listOf(5L, 6L, 7L, 1L, 2L, 3L, 4L), TaskHierarchy.move(tasks, 0, 6).ids())
    }

    @Test fun markdownRoundTripPreservesDepthColorAndCompletion() {
        val note = Note(isList = true, taskList = listOf(task(1), task(2, 1).copy(isDone = true), task(3, 2).copy(color = NoteColor.Blue)))
        val markdown = note.taskListToMd()
        assertTrue(markdown.contains("        - [ ] Item 3 <!-- quillpad-color:Blue -->"))
        val restored = note.mdToTaskList(markdown)
        assertEquals(note.taskList.map { it.content }, restored.map { it.content })
        assertEquals(note.taskList.depths(), restored.depths())
        assertEquals(note.taskList.map { it.color }, restored.map { it.color })
        assertEquals(note.taskList.map { it.isDone }, restored.map { it.isDone })
    }

    @Test fun legacyJsonAndMarkdownRemainReadable() {
        val old = Json.decodeFromString<NoteTask>("""{"id":1,"content":"Old item","isDone":false,"isSubtask":true}""")
        assertEquals(1, old.depth)
        assertEquals(NoteColor.Default, old.color)
        val root = Json.decodeFromString<NoteTask>("""{"id":2,"content":"Root","isDone":false}""")
        assertEquals(0, root.depth)
        val parsed = Note().mdToTaskList("- [ ] Root\n    - [x] Child\n        - [ ] Grandchild")
        assertEquals(listOf(0, 1, 2), parsed.depths())
        assertEquals(parsed, Json.decodeFromString<List<NoteTask>>(Json.encodeToString(parsed)))
    }

    @Test fun malformedIndentationCannotSkipLevels() {
        val tasks = Note().mdToTaskList("        - [ ] First\n            - [ ] Second\n            - [ ] Third")
        assertEquals(listOf(0, 1, 1), tasks.depths())
    }
}
