package org.qosp.notes.ui.tasks

interface TaskRecyclerListener {
    fun onDrag(viewHolder: TaskViewHolder, rawY: Float)
    fun onToggleAllGroups(viewHolder: TaskViewHolder)
    fun onTaskStatusChanged(position: Int, isDone: Boolean)
    fun onTaskContentChanged(position: Int, content: String)
    fun onTaskEditingFinished(position: Int, content: String)
    fun onNext(position: Int)
    fun canIndent(position: Int): Boolean
    fun onIndentChanged(position: Int, indented: Boolean)
    fun onTaskColorChanged(position: Int, color: org.qosp.notes.data.model.NoteColor)
    fun onTaskFormatChanged(position: Int, marker: String)
    fun onTaskMarkdownEditor(position: Int)
    fun onDelete(position: Int)
}
