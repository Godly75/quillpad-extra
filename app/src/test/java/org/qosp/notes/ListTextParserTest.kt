package org.qosp.notes

import org.junit.Assert.*
import org.junit.Test
import org.qosp.notes.data.model.ListTextParser
import org.qosp.notes.data.model.Note
import org.qosp.notes.data.model.NoteColor

class ListTextParserTest {
    @Test fun convertsHierarchicalNumbersWithoutPhysicalIndentation() {
        val note = Note(content = "1. Parent\n1.1. Child\n1.1.1. Grandchild\n1.2. Sibling\n2. Next")
        val tasks = note.stringToTaskList()
        assertEquals(listOf("Parent", "Child", "Grandchild", "Sibling", "Next"), tasks.map { it.content })
        assertEquals(listOf(0, 1, 2, 1, 0), tasks.map { it.depth })
    }

    @Test fun recognizesIndentedOrderedListsAndCheckboxes() {
        val tasks = Note().mdToTaskList("1) Parent\n  1) [x] Child\n    1. [ ] Grandchild <!-- quillpad-color:Blue -->\n2) Next")
        assertEquals(listOf(0, 1, 2, 0), tasks.map { it.depth })
        assertTrue(tasks[1].isDone)
        assertEquals("Grandchild", tasks[2].content)
        assertEquals(NoteColor.Blue, tasks[2].color)
    }

    @Test fun normalizesCommonIndentAndPreservesContinuationLines() {
        val tasks = Note().mdToTaskList("    1. Parent\n      1. Child\n        continuation\n    2. Next")
        assertEquals(listOf(0, 1, 0), tasks.map { it.depth })
        assertEquals("Child\ncontinuation", tasks[1].content)
    }

    @Test fun doesNotInventMissingParentsOrStripOrdinaryText() {
        val tasks = Note(content = "1.1. First\n1.1.1. Second\nPlain text\n2026-12-27").stringToTaskList()
        assertEquals(listOf(0, 1, 0, 0), tasks.map { it.depth })
        assertEquals("2026-12-27", tasks.last().content)
        assertNull(ListTextParser.parseItem("Version 1.2 is ready"))
        assertNull(ListTextParser.parseItem("1.2.3"))
    }

    @Test fun retainsExistingBulletAndTabIndentation() {
        val tasks = Note().mdToTaskList("- [ ] Root\n\t- [x] Child\n\t\t- [ ] Grandchild")
        assertEquals(listOf(0, 1, 2), tasks.map { it.depth })
        assertTrue(tasks[1].isDone)
    }

    @Test fun placesNumberedItemsUnderEachPlainHeading() {
        val tasks = Note(content = "Overview\nStatus text\nREADY FOR BUILD\n\n1. First\n2. Second\n1.1. Detail\nNEXT BUILD\n1) Third\n2) Fourth").stringToTaskList()
        assertEquals(listOf(0, 0, 0, 1, 1, 2, 0, 1, 1), tasks.map { it.depth })
        assertEquals("READY FOR BUILD", tasks[2].content)
        assertEquals("First", tasks[3].content)
        assertEquals("NEXT BUILD", tasks[6].content)
        assertEquals("Third", tasks[7].content)
    }

    @Test fun preservesTopLevelNumbersWithoutAHeading() {
        val tasks = Note(content = "1. First\n2. Second\n3. Third").stringToTaskList()
        assertEquals(listOf(0, 0, 0), tasks.map { it.depth })
    }
}
