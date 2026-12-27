package org.qosp.notes.data.model

/** Converts Markdown list markers and hierarchical numbers into checklist items. */
object ListTextParser {
    private val marker = Regex("""^([ \t]*)(?:(\d+(?:\.\d+)*)[.)][ \t]+|(\d+(?:\.\d+)+)[ \t]+|[-+*][ \t]+)(.*)$""")
    private val checkbox = Regex("""^\[([ xX])]([ \t]*)(.*)$""")
    private val colorComment = Regex("""\s*<!-- quillpad-color:([A-Za-z]+) -->\s*$""")

    data class Item(
        val text: String,
        val done: Boolean,
        val indent: Int,
        val numberDepth: Int,
        val numbered: Boolean,
        val checkbox: Boolean,
        val color: NoteColor,
    )

    fun parseItem(line: String): Item? {
        val match = marker.matchEntire(line) ?: return null
        val number = match.groupValues[2].ifEmpty { match.groupValues[3] }
        val checked = checkbox.matchEntire(match.groupValues[4])
        val raw = (checked?.groupValues?.get(3) ?: match.groupValues[4]).trim()
        val colorMatch = colorComment.find(raw)
        val color = colorMatch?.groupValues?.get(1)?.let { name ->
            NoteColor.entries.find { it.name.equals(name, ignoreCase = true) }
        }
        val text = if (color != null && colorMatch != null) raw.removeRange(colorMatch.range).trimEnd() else raw
        val prefix = match.groupValues[1]
        return Item(
            text = text,
            done = checked?.groupValues?.get(1)?.equals("x", ignoreCase = true) == true,
            indent = prefix.count { it == ' ' } + 4 * prefix.count { it == '\t' },
            numberDepth = if (number.isEmpty()) 0 else (number.count { it == '.' }).coerceAtMost(2),
            numbered = number.isNotEmpty(),
            checkbox = checked != null,
            color = color ?: NoteColor.Default,
        )
    }

    fun isChecklistDocument(content: String): Boolean {
        val lines = content.lines().filter { it.isNotBlank() }
        return lines.isNotEmpty() && lines.all { parseItem(it)?.checkbox == true }
    }

    fun parse(content: String, plainLinesAsItems: Boolean): List<NoteTask> {
        val lines = content.lines()
        val parsed = lines.map(::parseItem)
        val indents = lines.indices.mapNotNull { index ->
            parsed[index]?.indent ?: if (plainLinesAsItems && lines[index].isNotBlank()) {
                val prefix = lines[index].takeWhile { it == ' ' || it == '\t' }
                prefix.count { it == ' ' } + 4 * prefix.count { it == '\t' }
            } else null
        }
        val base = indents.minOrNull() ?: 0
        val levels = mutableListOf(base)
        val tasks = mutableListOf<NoteTask>()
        var previousWasPlainTitle = false
        var previousWasNumbered = false
        var numberedSectionBase = 0
        for ((index, line) in lines.withIndex()) {
            val item = parsed[index]
            if (plainLinesAsItems && line.isBlank() && (previousWasPlainTitle || previousWasNumbered)) {
                val next = (index + 1 until lines.size).firstOrNull { lines[it].isNotBlank() }
                if (next != null && parsed[next]?.numbered == true) continue
            }
            if (item == null && !plainLinesAsItems && line.isBlank()) continue
            if (item == null && !plainLinesAsItems && tasks.isNotEmpty()) {
                val last = tasks.removeAt(tasks.lastIndex)
                tasks.add(last.copy(content = last.content + "\n" + line.trim()))
                continue
            }
            val prefix = line.takeWhile { it == ' ' || it == '\t' }
            val indent = item?.indent ?: (prefix.count { it == ' ' } + 4 * prefix.count { it == '\t' })
            while (levels.size > 1 && indent < levels.last()) levels.removeAt(levels.lastIndex)
            if (indent > levels.last()) levels.add(indent)
            if (plainLinesAsItems && item?.numbered == true && previousWasPlainTitle) {
                numberedSectionBase = ((tasks.lastOrNull()?.depth ?: -1) + 1).coerceIn(0, 2)
            } else if (item?.numbered != true) {
                numberedSectionBase = 0
            }
            val numberedDepth = if (item?.numbered == true) numberedSectionBase + item.numberDepth else 0
            val requested = maxOf(levels.lastIndex, numberedDepth)
            val depth = minOf(requested, 2, (tasks.lastOrNull()?.depth ?: -1) + 1)
            tasks.add(
                NoteTask(
                    id = index.toLong(),
                    content = item?.text ?: line.trim(),
                    isDone = item?.done ?: false,
                    color = item?.color ?: NoteColor.Default,
                ).atDepth(depth)
            )
            previousWasPlainTitle = plainLinesAsItems && item == null && line.isNotBlank()
            previousWasNumbered = item?.numbered == true
        }
        return tasks
    }
}
