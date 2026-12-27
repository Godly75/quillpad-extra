package org.qosp.notes.ui.tasks

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.util.AttributeSet
import androidx.constraintlayout.widget.ConstraintLayout
import kotlin.math.min

/** Draws the temporarily collapsed children inside the draggable row. */
class TaskRowLayout @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null, defStyleAttr: Int = 0,
) : ConstraintLayout(context, attrs, defStyleAttr) {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private var depths: List<Int> = emptyList()
    private var barColor: Int = 0
    private fun dp(value: Int) = (value * resources.displayMetrics.density + 0.5f).toInt()

    fun setCompactDepths(value: List<Int>, color: Int): Int {
        depths = value
        barColor = color
        invalidate()
        return if (value.isEmpty()) 0 else dp(4 + min(value.size, 8) * 5)
    }

    override fun dispatchDraw(canvas: Canvas) {
        super.dispatchDraw(canvas)
        if (depths.isEmpty()) return
        paint.color = barColor
        paint.alpha = 125
        val count = min(depths.size, 8)
        val top = height - paddingBottom + dp(2)
        val rtl = layoutDirection == LAYOUT_DIRECTION_RTL
        for (i in 0 until count) {
            val inset = (if (rtl) paddingRight else paddingLeft) + dp(72 + depths[i] * 24)
            val width = dp(38)
            val left = if (rtl) width.toFloat().let { this.width - inset - it } else inset.toFloat()
            val y = (top + i * dp(5)).toFloat()
            canvas.drawRoundRect(left, y, left + width, y + dp(2), dp(1).toFloat(), dp(1).toFloat(), paint)
        }
        if (depths.size > count) {
            paint.alpha = 190
            paint.textSize = dp(10).toFloat()
            val inset = (if (rtl) paddingRight else paddingLeft) + dp(72 + depths[count - 1] * 24)
            val label = "+${depths.size - count}"
            val x = if (rtl) width - inset - dp(42) - paint.measureText(label) else inset + dp(42).toFloat()
            canvas.drawText(label, x, (top + (count - 1) * dp(5) + dp(4)).toFloat(), paint)
        }
    }
}
