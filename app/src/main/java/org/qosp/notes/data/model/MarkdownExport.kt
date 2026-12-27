package org.qosp.notes.data.model

/** Creates portable Markdown documents from notes and checklists. */
object MarkdownExport {
    private val unsafeFilename = Regex("""[\\/:*?"<>|\p{Cntrl}]""")

    fun filename(note: Note): String {
        val title = note.title.trim().replace(unsafeFilename, "_").trim('.', ' ').take(100)
        return (title.ifBlank { "Untitled-${note.id}" }) + ".md"
    }

    fun note(note: Note): String {
        val title = note.title.trim().replace(Regex("""[\r\n]+"""), " ").ifBlank { "Untitled" }
        val escaped = buildString {
            for (char in title) {
                if (char in """\`*_{}[]<>#!|""") append('\\')
                append(char)
            }
        }
        val body = if (note.isList) note.taskListToMd() else note.content
        return "# $escaped\n\n$body"
    }

    fun all(notes: List<Note>): String = notes.joinToString("\n\n---\n\n", postfix = "\n", transform = ::note)
}
