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

internal object TaskIndentPolicy {
    const val FRACTION = 0.25f
    fun offset(distance: Float, width: Int): Float =
        distance.coerceIn(0f, (width * FRACTION).coerceAtLeast(0f))

    fun reached(distance: Float, width: Int): Boolean = width > 0 && distance >= width * FRACTION
}

/** Handles right swipes without dismissing the row off the screen. */
internal class TaskIndentGesture(
    private val enabled: () -> Boolean,
    private val canIndent: (RecyclerView.ViewHolder) -> Boolean,
    private val onIndent: (RecyclerView.ViewHolder) -> Unit,
) : RecyclerView.ItemDecoration(), RecyclerView.OnItemTouchListener {
    private var candidate: RecyclerView.ViewHolder? = null
    private var active: RecyclerView.ViewHolder? = null
    private var downX = 0f
    private var downY = 0f
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val bounds = RectF()

    override fun onInterceptTouchEvent(rv: RecyclerView, event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                candidate = if (enabled()) {
                    rv.findChildViewUnder(event.x, event.y)?.let { rv.getChildViewHolder(it) }
                        ?.takeIf { it is TaskViewHolder && canIndent(it) }
                } else null
                downX = event.rawX
                downY = event.rawY
            }
            MotionEvent.ACTION_MOVE -> {
                val holder = candidate ?: return false
                val dx = event.rawX - downX
                val dy = event.rawY - downY
                val slop = ViewConfiguration.get(rv.context).scaledTouchSlop
                if (dx > slop && dx > abs(dy) * 1.25f && enabled()) {
                    active = holder
                    candidate = null
                    holder.itemView.animate().cancel()
                    holder.itemView.translationX = TaskIndentPolicy.offset(dx, rv.width)
                    rv.parent?.requestDisallowInterceptTouchEvent(true)
                    rv.invalidate()
                    return true
                }
                if (abs(dy) > slop && abs(dy) >= abs(dx) || dx < -slop) candidate = null
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> candidate = null
        }
        return false
    }

    override fun onTouchEvent(rv: RecyclerView, event: MotionEvent) {
        val holder = active ?: return
        val dx = event.rawX - downX
        when (event.actionMasked) {
            MotionEvent.ACTION_MOVE -> {
                holder.itemView.translationX = TaskIndentPolicy.offset(dx, rv.width)
                rv.invalidate()
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                val indent = event.actionMasked == MotionEvent.ACTION_UP &&
                    TaskIndentPolicy.reached(dx, rv.width) && enabled() && canIndent(holder)
                active = null
                candidate = null
                rv.parent?.requestDisallowInterceptTouchEvent(false)
                holder.itemView.animate().translationX(0f).setDuration(120).withEndAction {
                    if (indent && holder.itemView.isAttachedToWindow && canIndent(holder)) onIndent(holder)
                    rv.invalidate()
                }.start()
                rv.invalidate()
            }
        }
    }

    override fun onRequestDisallowInterceptTouchEvent(disallowIntercept: Boolean) = Unit

    override fun onDraw(c: Canvas, parent: RecyclerView, state: RecyclerView.State) {
        val view = active?.itemView ?: return
        val offset = view.translationX
        if (offset <= 0f) return
        bounds.set(view.left.toFloat(), view.top.toFloat(), view.left + offset, view.bottom.toFloat())
        paint.color = Color.DKGRAY
        c.drawRect(bounds, paint)
        val label = parent.context.getString(R.string.task_indent)
        paint.color = Color.WHITE
        paint.textSize = 14 * parent.resources.displayMetrics.scaledDensity
        val inset = 8 * parent.resources.displayMetrics.density
        if (bounds.width() >= paint.measureText(label) + inset * 2) {
            val y = bounds.centerY() - (paint.ascent() + paint.descent()) / 2
            c.drawText(label, bounds.left + inset, y, paint)
        }
    }
}
