package org.qosp.notes.ui.main

import androidx.recyclerview.widget.ItemTouchHelper
import androidx.recyclerview.widget.RecyclerView
import org.qosp.notes.data.model.Note
import org.qosp.notes.ui.common.recycler.NoteRecyclerAdapter

/** Handles card gestures while keeping pinned and unpinned groups separate. */
class NoteCardGestures(
    private val adapter: NoteRecyclerAdapter,
    private val arranging: () -> Boolean,
    private val enabled: () -> Boolean,
    private val onOrderChanged: (List<Note>) -> Unit,
    private val onDelete: (Note) -> Unit,
) : ItemTouchHelper.SimpleCallback(0, ItemTouchHelper.LEFT) {
    private var moving: MutableList<Note>? = null
    val isDragging get() = moving != null

    override fun isLongPressDragEnabled() = arranging() && enabled()
    override fun isItemViewSwipeEnabled() = !arranging() && enabled()
    override fun getMovementFlags(recyclerView: RecyclerView, viewHolder: RecyclerView.ViewHolder): Int {
        if (!enabled()) return 0
        val drag = if (arranging()) ItemTouchHelper.UP or ItemTouchHelper.DOWN or
            ItemTouchHelper.LEFT or ItemTouchHelper.RIGHT else 0
        val swipe = if (arranging()) 0 else ItemTouchHelper.LEFT
        return makeMovementFlags(drag, swipe)
    }

    override fun getSwipeThreshold(viewHolder: RecyclerView.ViewHolder) = 0.65f

    override fun onSelectedChanged(viewHolder: RecyclerView.ViewHolder?, actionState: Int) {
        if (actionState == ItemTouchHelper.ACTION_STATE_DRAG && moving == null) {
            moving = adapter.currentList.toMutableList()
        }
        super.onSelectedChanged(viewHolder, actionState)
    }

    override fun onMove(
        recyclerView: RecyclerView,
        viewHolder: RecyclerView.ViewHolder,
        target: RecyclerView.ViewHolder,
    ): Boolean {
        val notes = moving ?: return false
        val from = notes.indexOfFirst { it.id == viewHolder.itemId }
        val to = notes.indexOfFirst { it.id == target.itemId }
        if (from < 0 || to < 0 || from == to || notes[from].isPinned != notes[to].isPinned) return false
        notes.add(to, notes.removeAt(from))
        adapter.submitList(notes.toList())
        return true
    }

    override fun clearView(recyclerView: RecyclerView, viewHolder: RecyclerView.ViewHolder) {
        super.clearView(recyclerView, viewHolder)
        val notes = moving ?: return
        moving = null
        onOrderChanged(notes.toList())
    }

    override fun onSwiped(viewHolder: RecyclerView.ViewHolder, direction: Int) {
        val note = adapter.currentList.find { it.id == viewHolder.itemId }
        val position = viewHolder.bindingAdapterPosition
        if (position != RecyclerView.NO_POSITION) adapter.notifyItemChanged(position)
        if (note != null) onDelete(note)
    }
}
