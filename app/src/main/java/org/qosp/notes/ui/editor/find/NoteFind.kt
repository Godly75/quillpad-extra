package org.qosp.notes.ui.editor.find

/** Case-insensitive, non-overlapping matches in the order shown in a note. */
internal object NoteFind {
    enum class Field { TITLE, BODY, TASK }
    data class Range(val start: Int, val end: Int)
    data class Match(val field: Field, val taskIndex: Int, val occurrence: Int, val range: Range)

    fun ranges(text: String, query: String): List<Range> {
        if (query.isBlank()) return emptyList()
        val result = mutableListOf<Range>()
        var start = 0
        while (start < text.length) {
            val index = text.indexOf(query, start, ignoreCase = true)
            if (index < 0) break
            result.add(Range(index, index + query.length))
            start = index + query.length
        }
        return result
    }

    fun matches(query: String, title: String, body: String, tasks: List<String>): List<Match> = buildList {
        fun addField(field: Field, index: Int, text: String) {
            ranges(text, query).forEachIndexed { occurrence, range ->
                add(Match(field, index, occurrence, range))
            }
        }
        addField(Field.TITLE, -1, title)
        addField(Field.BODY, -1, body)
        tasks.forEachIndexed { index, text -> addField(Field.TASK, index, text) }
    }
}
