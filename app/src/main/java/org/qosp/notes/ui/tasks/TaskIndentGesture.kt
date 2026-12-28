package org.qosp.notes.ui.tasks

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.view.MotionEvent
import android.view.ViewConfiguration
import androidx.recyclerview.widget.RecyclerView
import org.qosp.notes.R
import kotlin.math.abs

/** Keeps the row on screen and resolves the action by task ID when the gesture ends. */
internal class TaskIndentGesture(
    private val enabled: () -> Boolean,
    private val taskId: (TaskViewHolder) -> Long?,
    private val actionFor: (Long, TaskSwipeDirection) -> TaskSwipeAction?,
    private val onAction: (Long, TaskSwipeAction) -> Unit,
) : RecyclerView.ItemDecoration(), RecyclerView.OnItemTouchListener {
    private data class Candidate(val holder: TaskViewHolder, val id: Long)
    private var candidate: Candidate? = null
    private var active: Candidate? = null
    private var direction: TaskSwipeDirection? = null
    private var action: TaskSwipeAction? = null
    private var downX = 0f
    private var downY = 0f
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val bounds = RectF()

    override fun onInterceptTouchEvent(rv: RecyclerView, event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                candidate = if (enabled()) {
                    val holder = rv.findChildViewUnder(event.x, event.y)?.let { rv.getChildViewHolder(it) as? TaskViewHolder }
                    holder?.let { h -> taskId(h)?.let { Candidate(h, it) } }
                } else null
                downX = event.rawX
                downY = event.rawY
            }
            MotionEvent.ACTION_MOVE -> {
                val item = candidate ?: return false
                val dx = event.rawX - downX
                val dy = event.rawY - downY
                val slop = ViewConfiguration.get(rv.context).scaledTouchSlop
                if (abs(dx) > slop && abs(dx) > abs(dy) * 1.25f && enabled()) {
                    val dir = if (dx > 0) TaskSwipeDirection.RIGHT else TaskSwipeDirection.LEFT
                    val resolved = actionFor(item.id, dir) ?: run { candidate = null; return false }
                    if (taskId(item.holder) != item.id) { candidate = null; return false }
                    active = item
                    direction = dir
                    action = resolved
                    candidate = null
                    item.holder.itemView.animate().cancel()
                    moveRow(rv, item, dx, dir)
                    rv.parent?.requestDisallowInterceptTouchEvent(true)
                    return true
                }
                if (abs(dy) > slop && abs(dy) >= abs(dx)) candidate = null
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> candidate = null
        }
        return false
    }

    private fun moveRow(rv: RecyclerView, item: Candidate, dx: Float, dir: TaskSwipeDirection) {
        val distance = if (dir == TaskSwipeDirection.RIGHT) dx else -dx
        val offset = TaskSwipePolicy.offset(distance, rv.width)
        item.holder.itemView.translationX = if (dir == TaskSwipeDirection.RIGHT) offset else -offset
        rv.invalidate()
    }

    override fun onTouchEvent(rv: RecyclerView, event: MotionEvent) {
        val item = active ?: return
        val dir = direction ?: return
        val resolved = action
        val dx = event.rawX - downX
        if (event.actionMasked == MotionEvent.ACTION_MOVE) {
            moveRow(rv, item, dx, dir)
        } else if (event.actionMasked == MotionEvent.ACTION_UP || event.actionMasked == MotionEvent.ACTION_CANCEL) {
            val distance = if (dir == TaskSwipeDirection.RIGHT) dx else -dx
            val commit = event.actionMasked == MotionEvent.ACTION_UP && enabled() &&
                TaskSwipePolicy.reached(distance, rv.width) && taskId(item.holder) == item.id &&
                actionFor(item.id, dir) == resolved
            item.holder.itemView.translationX = 0f
            active = null
            candidate = null
            direction = null
            action = null
            rv.parent?.requestDisallowInterceptTouchEvent(false)
            rv.invalidate()
            if (commit && resolved != null) onAction(item.id, resolved)
        }
    }

    override fun onRequestDisallowInterceptTouchEvent(disallowIntercept: Boolean) = Unit

    override fun onDraw(c: Canvas, parent: RecyclerView, state: RecyclerView.State) {
        val view = active?.holder?.itemView ?: return
        val offset = view.translationX
        val selected = action ?: return
        if (offset > 0) bounds.set(view.left.toFloat(), view.top.toFloat(), view.left + offset, view.bottom.toFloat())
        else if (offset < 0) bounds.set(view.right + offset, view.top.toFloat(), view.right.toFloat(), view.bottom.toFloat())
        else return
        paint.color = if (selected == TaskSwipeAction.DELETE) Color.RED else Color.DKGRAY
        c.drawRect(bounds, paint)
        val label = parent.context.getString(when (selected) {
            TaskSwipeAction.INDENT -> R.string.task_indent
            TaskSwipeAction.OUTDENT -> R.string.task_outdent
            TaskSwipeAction.MENU -> R.string.task_swipe_menu
            TaskSwipeAction.TOGGLE -> R.string.task_swipe_toggle
            TaskSwipeAction.COLOR -> R.string.task_color
            TaskSwipeAction.MOVE_UP -> R.string.task_swipe_move_up
            TaskSwipeAction.DELETE -> R.string.task_delete
        })
        paint.color = Color.WHITE
        paint.textSize = 14 * parent.resources.displayMetrics.scaledDensity
        val inset = 8 * parent.resources.displayMetrics.density
        if (bounds.width() >= paint.measureText(label) + inset * 2) {
            paint.textAlign = if (offset > 0) Paint.Align.LEFT else Paint.Align.RIGHT
            val x = if (offset > 0) bounds.left + inset else bounds.right - inset
            c.drawText(label, x, bounds.centerY() - (paint.ascent() + paint.descent()) / 2, paint)
        }
    }
}
