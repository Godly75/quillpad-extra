package org.qosp.notes.data.model

/** Operations on a flat preorder list with up to two nested levels. */
object TaskHierarchy {
    private fun subtreeEnd(tasks: List<NoteTask>, start: Int): Int {
        var end = start + 1
        while (end < tasks.size && tasks[end].depth > tasks[start].depth) end++
        return end
    }

    private fun parentAt(tasks: List<NoteTask>, position: Int, depth: Int): Int {
        var index = position
        while (index > 0 && tasks[index].depth > depth) index--
        return index
    }

    fun canIndent(tasks: List<NoteTask>, position: Int): Boolean {
        if (position <= 0 || position >= tasks.size) return false
        val depth = tasks[position].depth
        if (depth >= 2 || tasks[position - 1].depth < depth) return false
        return (position until subtreeEnd(tasks, position)).all { tasks[it].depth < 2 }
    }

    fun setIndented(tasks: List<NoteTask>, position: Int, indented: Boolean): List<NoteTask> {
        if (position !in tasks.indices) return tasks
        val depth = tasks[position].depth
        if (indented && !canIndent(tasks, position) || !indented && depth == 0) return tasks
        val end = subtreeEnd(tasks, position)
        val result = tasks.toMutableList()
        val block = tasks.subList(position, end).map { it.atDepth(it.depth + if (indented) 1 else -1) }
        if (indented) {
            for (index in position until end) result[index] = block[index - position]
        } else {
            // Place the promoted block after its former parent's remaining children.
            val parent = parentAt(tasks, position, depth - 1)
            val destination = subtreeEnd(tasks, parent) - block.size
            result.subList(position, end).clear()
            result.addAll(destination, block)
        }
        return result
    }

    /** Apply completion to an item and its entire subtree, leaving siblings unchanged. */
    fun setCompleted(tasks: List<NoteTask>, position: Int, completed: Boolean): List<NoteTask> {
        if (position !in tasks.indices) return tasks
        val end = subtreeEnd(tasks, position)
        return tasks.mapIndexed { index, task ->
            if (index in position until end && task.isDone != completed) task.copy(isDone = completed) else task
        }
    }

    fun remove(tasks: List<NoteTask>, position: Int): List<NoteTask> {
        if (position !in tasks.indices) return tasks
        val end = subtreeEnd(tasks, position)
        val result = tasks.toMutableList()
        for (index in position + 1 until end) result[index] = tasks[index].atDepth(tasks[index].depth - 1)
        result.removeAt(position)
        return result
    }

    /** Moves completed siblings after open siblings while keeping each subtree together. */
    fun moveCompletedToBottom(tasks: List<NoteTask>): List<NoteTask> {
        fun sortSiblings(start: Int, end: Int): List<NoteTask> {
            val groups = mutableListOf<List<NoteTask>>()
            var index = start
            while (index < end) {
                val next = minOf(subtreeEnd(tasks, index), end)
                groups.add(listOf(tasks[index]) + sortSiblings(index + 1, next))
                index = next
            }
            return groups.filterNot { it.first().isDone }.flatten() +
                groups.filter { it.first().isDone }.flatten()
        }
        return sortSiblings(0, tasks.size)
    }

    fun move(tasks: List<NoteTask>, from: Int, to: Int): List<NoteTask> {
        if (from !in tasks.indices || to !in tasks.indices || from == to) return tasks
        val end = subtreeEnd(tasks, from)
        if (to in from until end) return tasks
        val depth = tasks[from].depth
        val target = parentAt(tasks, to, depth)
        if (tasks[target].depth < depth - 1) return tasks
        val block = tasks.subList(from, end).toList()
        val result = tasks.toMutableList()
        result.subList(from, end).clear()
        val targetIndex = if (target >= end) target - block.size else target
        val destination = when {
            tasks[target].depth == depth - 1 -> targetIndex + 1
            from < target -> subtreeEnd(result, targetIndex)
            else -> targetIndex
        }
        result.addAll(destination, block)
        return result
    }
}
