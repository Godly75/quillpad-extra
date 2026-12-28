package org.qosp.notes.ui.tasks

import org.qosp.notes.data.model.NoteTask

internal sealed class TaskDisplayRow {
    data class Item(
        val index: Int, val task: NoteTask, val compactDepths: List<Int> = emptyList(),
        val hiddenInCompactGroup: Boolean = false,
    ) : TaskDisplayRow()
    data class Completed(val count: Int, val expanded: Boolean) : TaskDisplayRow()
}

internal object TaskDisplayRows {
    fun build(tasks: List<NoteTask>, groupCompleted: Boolean, expanded: Boolean,
              compactGroups: Boolean = false): List<TaskDisplayRow> {
        val items = if (compactGroups) {
            buildList {
                var index = 0
                while (index < tasks.size) {
                    val start = index++
                    val depths = mutableListOf<Int>()
                    while (index < tasks.size && tasks[index].depth > 0) {
                        depths.add(tasks[index].depth)
                        index++
                    }
                    add(TaskDisplayRow.Item(start, tasks[start], depths))
                    for (child in start + 1 until index) {
                        add(TaskDisplayRow.Item(child, tasks[child], hiddenInCompactGroup = true))
                    }
                }
            }
        } else tasks.mapIndexed { index, task -> TaskDisplayRow.Item(index, task) }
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
