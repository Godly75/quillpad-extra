package org.qosp.notes

import org.junit.Assert.*
import org.junit.Test
import org.qosp.notes.data.model.MarkdownExport
import org.qosp.notes.data.model.Note
import org.qosp.notes.data.model.NoteTask
import org.qosp.notes.data.sync.toLocalNote
import org.qosp.notes.data.sync.core.SyncNote
import org.qosp.notes.data.sync.nextcloud.model.asNextcloudNote

class MarkdownExportTest {
    @Test fun exportsOneAndAllNotesWithNestedCheckboxes() {
        val note = Note(
            id = 4, title = "Shopping", isList = true,
            taskList = listOf(NoteTask(1, "Fruit", false), NoteTask(2, "**Apples**", true).atDepth(1))
        )
        val text = MarkdownExport.note(note)
        assertEquals("# Shopping\n\n- [ ] Fruit\n    - [x] **Apples**", text)
        assertEquals("Shopping.md", MarkdownExport.filename(note))
        assertTrue(MarkdownExport.all(listOf(note, Note(title = "Other", content = "Text"))).contains("\n\n---\n\n# Other\n\nText"))
    }

    @Test fun sanitizesTitlesAndFileNames() {
        val note = Note(id = 8, title = "A/B\n# heading")
        assertFalse(MarkdownExport.filename(note).contains('/'))
        assertTrue(MarkdownExport.note(note).startsWith("# A/B \\# heading"))
        assertEquals("Untitled-8.md", MarkdownExport.filename(Note(id = 8)))
    }

    @Test fun nextcloudRoundTripPreservesChecklistHierarchy() {
        val original = Note(title = "List", isList = true, taskList = listOf(
            NoteTask(0, "Parent", false), NoteTask(1, "Child", true).atDepth(1)
        ))
        val remote = original.asNextcloudNote(1, "")
        val imported = SyncNote(1, "1", remote.content, remote.title, 123).toLocalNote(false)
        assertTrue(imported.isList)
        assertEquals(listOf(0, 1), imported.taskList.map { it.depth })
        assertTrue(imported.taskList[1].isDone)
        assertFalse(SyncNote(2, "2", "Intro\n- [ ] Task", "Mixed", 123).toLocalNote(false).isList)
    }
}
