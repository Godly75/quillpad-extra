package org.qosp.notes.data.model

/** Operations on a flat list whose subitems belong to the preceding top-level item. */
object TaskHierarchy {
    fun canIndent(tasks: List<NoteTask>, position: Int): Boolean =
        position > 0 && position < tasks.size && !tasks[position].isSubtask &&
            (position == tasks.lastIndex || !tasks[position + 1].isSubtask)

    fun setIndented(tasks: List<NoteTask>, position: Int, indented: Boolean): List<NoteTask> {
        if (position !in tasks.indices || tasks[position].isSubtask == indented) return tasks
        if (indented && !canIndent(tasks, position)) return tasks
        val result = tasks.toMutableList()
        val task = result.removeAt(position).copy(isSubtask = indented)
        if (indented) {
            result.add(position, task)
        } else {
            // Keep the remaining siblings with their original parent.
            var destination = position
            while (destination < result.size && result[destination].isSubtask) destination++
            result.add(destination, task)
        }
        return result
    }

    fun remove(tasks: List<NoteTask>, position: Int): List<NoteTask> {
        if (position !in tasks.indices) return tasks
        val result = tasks.toMutableList()
        val removed = result.removeAt(position)
        if (!removed.isSubtask) {
            var index = position
            while (index < result.size && result[index].isSubtask) {
                result[index] = result[index].copy(isSubtask = false)
                index++
            }
        }
        return result
    }

    private fun groupStart(tasks: List<NoteTask>, position: Int): Int {
        var index = position
        while (index > 0 && tasks[index].isSubtask) index--
        return index
    }

    private fun groupEnd(tasks: List<NoteTask>, start: Int): Int {
        var end = start + 1
        while (end < tasks.size && tasks[end].isSubtask) end++
        return end
    }

    fun move(tasks: List<NoteTask>, from: Int, to: Int): List<NoteTask> {
        if (from !in tasks.indices || to !in tasks.indices || from == to) return tasks
        val result = tasks.toMutableList()
        val start = groupStart(tasks, from)
        val targetStart = groupStart(tasks, to)
        if (tasks[from].isSubtask) {
            // Subitems can be reordered among their siblings.
            if (start != targetStart || !tasks[to].isSubtask) return tasks
            result.add(to, result.removeAt(from))
        } else {
            if (start == targetStart) return tasks
            val end = groupEnd(tasks, start)
            val group = result.subList(start, end).toList()
            val targetEnd = groupEnd(tasks, targetStart)
            val destination = if (from < to) targetEnd - group.size else targetStart
            result.subList(start, end).clear()
            result.addAll(destination, group)
        }
        return result
    }
}
