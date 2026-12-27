package org.qosp.notes

import org.junit.Assert.*
import org.junit.Test
import org.qosp.notes.components.keep.KeepNoteParser
import org.qosp.notes.components.keep.KeepImportMatcher
import org.qosp.notes.components.keep.KeepRichText
import org.qosp.notes.data.model.NoteColor

class KeepReimportTest {
    @Test fun readsExplicitHierarchyAndMetadata() {
        val note = KeepNoteParser.parse("""{"title":"List","color":"CORAL","isPinned":true,"isArchived":true,
            "createdTimestampUsec":10000000,"userEditedTimestampUsec":20000000,
            "labels":[{"name":"Home"}],"listContent":[
            {"text":"Parent","isChecked":false},
            {"text":"Child","isIndented":true,"isChecked":true},
            {"text":"Deep","indentLevel":2},
            {"text":"Next"}]}""")!!
        assertEquals(NoteColor.Red, note.note.color)
        assertTrue(note.note.isPinned)
        assertTrue(note.note.isArchived)
        assertEquals(listOf("Home"), note.labels)
        assertEquals(listOf(0, 1, 2, 0), note.note.taskList.map { it.depth })
        assertTrue(note.note.taskList[1].isDone)
    }

    @Test fun preservesNestedChildrenAndDoesNotGuessMissingDepth() {
        val note = KeepNoteParser.parse("""{"listContent":[
            {"text":"A","childListItems":[{"text":"B","childListItems":[{"text":"C"}]}]},
            {"text":"D"}]}""")!!
        assertEquals(listOf(0, 1, 2, 0), note.note.taskList.map { it.depth })
        val flat = KeepNoteParser.parse("""{"listContent":[{"text":"A"},{"text":"B"}]}""")!!
        assertEquals(listOf(0, 0), flat.note.taskList.map { it.depth })
    }

    @Test fun retainsSupportedFormattingAndFallsBackOnMismatchedText() {
        assertEquals("Hello **world**", KeepRichText.toMarkdown("Hello world", "<p>Hello <b>world</b></p>"))
        assertEquals("_Hi_", KeepRichText.toMarkdown("Hi", "<span style=\"font-style:italic\">Hi</span>"))
        assertEquals("Original", KeepRichText.toMarkdown("Original", "<b>Different</b>"))
        assertEquals("A & B", KeepRichText.toMarkdown("A & B", "<p>A &amp; B</p>"))
    }

    @Test fun legacyMatchingRequiresIdentityAndDoesNotRequireOldDepth() {
        val source = KeepNoteParser.parse("""{"title":"List","createdTimestampUsec":10000000,
            "userEditedTimestampUsec":20000000,"listContent":[{"text":"A"},{"text":"B","isIndented":true}]}""")!!
        val old = source.note.copy(id = 123, taskList = source.note.taskList.map { it.atDepth(0) })
        assertTrue(KeepImportMatcher.legacyIdentityMatches(source, old))
        assertFalse(KeepImportMatcher.legacyIdentityMatches(source, old.copy(title = "Other")))
        assertFalse(KeepImportMatcher.legacyIdentityMatches(source, old.copy(isDeleted = true)))
    }

    @Test fun mapsActualExportColorNames() {
        val colors = mapOf(
            "RED" to NoteColor.Red, "ORANGE" to NoteColor.Orange, "YELLOW" to NoteColor.Yellow,
            "GREEN" to NoteColor.Green, "TEAL" to NoteColor.Teal, "BLUE" to NoteColor.Blue,
            "CERULEAN" to NoteColor.Blue, "PURPLE" to NoteColor.Purple, "PINK" to NoteColor.Pink,
            "BROWN" to NoteColor.Brown, "DEFAULT" to NoteColor.Default,
        )
        for ((name, expected) in colors) {
            val parsed = KeepNoteParser.parse("""{"textContent":"Example","color":"$name"}""")!!
            assertEquals(name, expected, parsed.note.color)
        }
    }
}
