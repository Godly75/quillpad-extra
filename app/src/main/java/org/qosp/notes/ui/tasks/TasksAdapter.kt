package org.qosp.notes.ui.tasks

import android.util.TypedValue
import android.view.Gravity
import android.view.LayoutInflater
import android.view.ViewGroup
import android.widget.TextView
import androidx.appcompat.widget.AppCompatTextView
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.RecyclerView
import io.noties.markwon.Markwon
import io.noties.markwon.editor.MarkwonEditor
import org.qosp.notes.R
import org.qosp.notes.data.model.NoteTask
import org.qosp.notes.databinding.LayoutTaskBinding
import java.lang.Float.min
import java.util.Collections

class TasksAdapter(
    private val inPreview: Boolean,
    var listener: TaskRecyclerListener?,
    private val markwon: Markwon,
    private val markwonEditor: MarkwonEditor? = null,
) : RecyclerView.Adapter<RecyclerView.ViewHolder>() {

    private var fontSize: Float = -1.0f
    private var completedExpanded = false
    private var groupVisibility = TaskGroupVisibility()
    private var rows: List<TaskDisplayRow> = emptyList()
    private var findQuery = ""
    private var findTaskIndex = -1
    private var findOccurrence = -1
    private var savedCompletedExpanded: Boolean? = null
    var tasks: MutableList<NoteTask> = mutableListOf()

    var markdownEnabled = true
        set(value) {
            if (field == value) return
            field = value
            if (itemCount > 0) notifyItemRangeChanged(0, itemCount)
        }

    var editingEnabled = !inPreview
        set(value) {
            if (field == value) return
            field = value
            if (itemCount > 0) notifyItemRangeChanged(0, itemCount)
        }

    override fun getItemCount() = rows.size

    override fun getItemViewType(position: Int) = if (rows[position] is TaskDisplayRow.Completed) 1 else 0

    fun taskIndexAt(position: Int): Int =
        (rows.getOrNull(position) as? TaskDisplayRow.Item)?.index ?: RecyclerView.NO_POSITION

    fun adapterPositionForTask(index: Int): Int =
        rows.indexOfFirst { it is TaskDisplayRow.Item && it.index == index }

    fun adjacentVisibleTaskPosition(position: Int, direction: Int): Int? {
        var next = position + direction
        while (next in rows.indices) {
            val row = rows[next]
            if (row is TaskDisplayRow.Item && !row.hiddenInCompactGroup) return next
            next += direction
        }
        return null
    }

    /** Skip the dragged item's descendants when choosing the next drop target. */
    fun adjacentDragTaskPosition(position: Int, direction: Int): Int? {
        val selected = rows.getOrNull(position) as? TaskDisplayRow.Item ?: return null
        var next = position + direction
        while (next in rows.indices) {
            val row = rows[next] as? TaskDisplayRow.Item
            if (row != null && !row.hiddenInCompactGroup && (direction < 0 || row.task.depth <= selected.task.depth)) {
                return next
            }
            next += direction
        }
        return null
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        if (viewType == 1) {
            val context = parent.context
            val density = context.resources.displayMetrics.density
            val text = AppCompatTextView(context).apply {
                layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, (40 * density).toInt())
                gravity = Gravity.CENTER_VERTICAL or Gravity.START
                setPadding((16 * density).toInt(), 0, (16 * density).toInt(), 0)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
                val value = TypedValue()
                if (context.theme.resolveAttribute(android.R.attr.selectableItemBackground, value, true)) {
                    setBackgroundResource(value.resourceId)
                }
                isFocusable = true
            }
            return CompletedHeaderHolder(text)
        }
        val binding = LayoutTaskBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        if (fontSize > 0) binding.editText.textSize = fontSize
        val ratio = if (fontSize > 0) min(fontSize / 16, 1.0F) else 1.0F
        binding.checkBox.scaleX = ratio
        binding.checkBox.scaleY = ratio
        return TaskViewHolder(parent.context, binding, listener, inPreview, markwon, markwonEditor)
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        when (val row = rows[position]) {
            is TaskDisplayRow.Item -> (holder as TaskViewHolder).apply {
                bind(row.task, markdownEnabled, row.compactDepths, row.hiddenInCompactGroup)
                isEnabled = editingEnabled
                applyFind(findQuery, if (row.index == findTaskIndex) findOccurrence else -1)
            }
            is TaskDisplayRow.Completed -> (holder as CompletedHeaderHolder).apply {
                val count = itemView.resources.getQuantityString(R.plurals.task_completed_count, row.count, row.count)
                text.text = (if (row.expanded) "▾  " else "▸  ") + count
                text.setOnClickListener {
                    completedExpanded = !completedExpanded
                    refreshRows()
                }
            }
        }
    }

    fun setFind(query: String, taskIndex: Int, occurrence: Int) {
        if (findQuery == query && findTaskIndex == taskIndex && findOccurrence == occurrence) return
        findQuery = query
        findTaskIndex = taskIndex
        findOccurrence = occurrence
        if (itemCount > 0) notifyItemRangeChanged(0, itemCount, FIND_PAYLOAD)
    }

    fun setFindExpanded(enabled: Boolean, collapsed: Boolean) {
        if (enabled && savedCompletedExpanded == null) {
            savedCompletedExpanded = completedExpanded
            completedExpanded = true
            setGroupsCollapsed(false)
            refreshRows()
        } else if (!enabled && savedCompletedExpanded != null) {
            completedExpanded = savedCompletedExpanded ?: false
            savedCompletedExpanded = null
            setGroupsCollapsed(collapsed)
            refreshRows()
        }
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int, payloads: MutableList<Any>) {
        if (FIND_PAYLOAD in payloads && holder is TaskViewHolder) {
            val row = rows.getOrNull(position) as? TaskDisplayRow.Item ?: return
            holder.applyFind(findQuery, if (row.index == findTaskIndex) findOccurrence else -1)
        } else super.onBindViewHolder(holder, position, payloads)
    }

    private companion object {
        val FIND_PAYLOAD = Any()
    }

    fun moveItem(fromPos: Int, toPos: Int) {
        Collections.swap(tasks, fromPos, toPos)
        refreshRows()
    }

    fun submitList(list: List<NoteTask>?, useDiff: Boolean = true) {
        if (list == null) return
        tasks = list.toMutableList()
        refreshRows(notify = true, useDiff = useDiff)
    }

    fun setCompactDrag(enabled: Boolean) = updateGroupVisibility(groupVisibility.copy(dragging = enabled))

    fun setGroupsCollapsed(collapsed: Boolean) = updateGroupVisibility(groupVisibility.copy(collapsed = collapsed))

    private fun updateGroupVisibility(visibility: TaskGroupVisibility) {
        val changed = groupVisibility.compact != visibility.compact
        groupVisibility = visibility
        if (changed) refreshRows()
    }

    fun refreshRows(notify: Boolean = true, useDiff: Boolean = true) {
        val old = rows
        rows = TaskDisplayRows.build(tasks, groupCompleted = !inPreview, expanded = completedExpanded, compactGroups = groupVisibility.compact)
        if (!notify) return
        if (useDiff) DiffUtil.calculateDiff(RowDiff(old, rows)).dispatchUpdatesTo(this)
        else notifyDataSetChanged()
    }

    fun notifyTaskChanged(index: Int) {
        refreshRows()
        val position = adapterPositionForTask(index)
        if (position != RecyclerView.NO_POSITION) notifyItemChanged(position)
    }

    fun setFontSize(fs: Float) {
        fontSize = fs
    }

    override fun onViewRecycled(holder: RecyclerView.ViewHolder) {
        (holder as? TaskViewHolder)?.dismissOptions()
        super.onViewRecycled(holder)
    }

    override fun onViewDetachedFromWindow(holder: RecyclerView.ViewHolder) {
        (holder as? TaskViewHolder)?.dismissOptions()
        super.onViewDetachedFromWindow(holder)
    }

    private class CompletedHeaderHolder(val text: TextView) : RecyclerView.ViewHolder(text)

    private class RowDiff(val old: List<TaskDisplayRow>, val new: List<TaskDisplayRow>) : DiffUtil.Callback() {
        override fun getOldListSize() = old.size
        override fun getNewListSize() = new.size
        override fun areItemsTheSame(oldItemPosition: Int, newItemPosition: Int): Boolean {
            val a = old[oldItemPosition]
            val b = new[newItemPosition]
            return if (a is TaskDisplayRow.Item && b is TaskDisplayRow.Item) a.task.id == b.task.id
            else a is TaskDisplayRow.Completed && b is TaskDisplayRow.Completed
        }
        override fun getChangePayload(oldItemPosition: Int, newItemPosition: Int): Any? =
            if (old[oldItemPosition] is TaskDisplayRow.Item && new[newItemPosition] is TaskDisplayRow.Item) Unit else null

        override fun areContentsTheSame(oldItemPosition: Int, newItemPosition: Int): Boolean {
            val a = old[oldItemPosition]
            val b = new[newItemPosition]
            return if (a is TaskDisplayRow.Item && b is TaskDisplayRow.Item) a.task == b.task && a.compactDepths == b.compactDepths && a.hiddenInCompactGroup == b.hiddenInCompactGroup else a == b
        }
    }
}
