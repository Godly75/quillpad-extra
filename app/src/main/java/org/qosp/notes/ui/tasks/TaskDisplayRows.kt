package org.qosp.notes.ui.tasks

import org.qosp.notes.data.model.NoteTask

internal sealed class TaskDisplayRow {
    data class Item(val index: Int, val task: NoteTask) : TaskDisplayRow()
    data class Completed(val count: Int, val expanded: Boolean) : TaskDisplayRow()
}

internal object TaskDisplayRows {
    fun build(tasks: List<NoteTask>, groupCompleted: Boolean, expanded: Boolean): List<TaskDisplayRow> {
        val items = tasks.mapIndexed { index, task -> TaskDisplayRow.Item(index, task) }
        if (!groupCompleted) return items
        val open = items.filterNot { it.task.isDone }
        val completed = items.filter { it.task.isDone }
        if (completed.isEmpty()) return open
        return buildList {
            addAll(open)
            add(TaskDisplayRow.Completed(completed.size, expanded))
            if (expanded) addAll(completed)
        }
    }
}
