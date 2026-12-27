package org.qosp.notes

import org.junit.Assert.*
import org.junit.Test
import org.qosp.notes.components.keep.KeepNoteParser
import org.qosp.notes.data.model.NoteColor

class KeepNoteParserTest {
    @Test fun importsTextMetadataAndAttachments() {
        val parsed = KeepNoteParser.parse(
            """{"title":"Ideas","textContent":"Hello","color":"SKY","isPinned":true,
                "isArchived":true,"createdTimestampUsec":1700000000123456,
                "userEditedTimestampUsec":1700000100000000,
                "labels":[{"name":"Work"},{"name":"Work"}],
                "attachments":[{"filePath":"photo.jpg","mimetype":"image/jpeg"}],
                "annotations":[{"url":"https://example.org"}]}"""
        )!!
        assertEquals("Ideas", parsed.note.title)
        assertEquals("Hello\nhttps://example.org", parsed.note.content)
        assertEquals(NoteColor.Blue, parsed.note.color)
        assertTrue(parsed.note.isPinned)
        assertTrue(parsed.note.isArchived)
        assertEquals(1700000000L, parsed.note.creationDate)
        assertEquals(1700000100L, parsed.note.modifiedDate)
        assertEquals(listOf("Work"), parsed.labels)
        assertEquals("photo.jpg", parsed.attachments.single().path)
    }

    @Test fun importsCheckedItemsAndNestedChildren() {
        val parsed = KeepNoteParser.parse(
            """{"title":"Shopping","listContent":[
                {"text":"Fruit","isChecked":false,"childListItems":[{"text":"Apples","isChecked":true}]},
                {"text":"Milk","isChecked":false}
            ],"isTrashed":true}"""
        )!!
        assertTrue(parsed.note.isList)
        assertTrue(parsed.trashed)
        assertEquals(listOf("Fruit", "Apples", "Milk"), parsed.note.taskList.map { it.content })
        assertEquals(listOf(0, 1, 0), parsed.note.taskList.map { it.depth })
        assertTrue(parsed.note.taskList[1].isDone)
    }

    @Test fun rejectsUnrelatedJsonAndHandlesMissingFields() {
        assertNull(KeepNoteParser.parse("""{"name":"unrelated"}"""))
        val parsed = KeepNoteParser.parse("""{"textContent":"","color":"DEFAULT"}""")!!
        assertFalse(parsed.note.isList)
        assertEquals(NoteColor.Default, parsed.note.color)
        assertTrue(parsed.labels.isEmpty())
    }
}
