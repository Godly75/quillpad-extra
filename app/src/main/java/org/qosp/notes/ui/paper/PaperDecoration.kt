package org.qosp.notes.ui.paper

import android.content.Context
import android.content.SharedPreferences
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorFilter
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.drawable.Drawable

object PaperStyleStore {
    const val PREFERENCES = "note_paper_styles"
    fun key(noteId: Long) = "note_$noteId"
    fun preferences(context: Context): SharedPreferences =
        context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)

    fun get(context: Context, noteId: Long): Int =
        preferences(context).getInt(key(noteId), 0) and ALL

    fun set(context: Context, noteId: Long, style: Int) {
        preferences(context).edit().putInt(key(noteId), style and ALL).apply()
    }

    const val GRID = 1
    const val RINGS = 2
    const val STICKY = 4
    const val ALL = GRID or RINGS or STICKY
}

/** Transparent decoration drawn over the note's selected background color. */
class PaperDecoration private constructor(
    private val style: Int,
    private val density: Float,
) : Drawable() {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val path = Path()
    private fun dp(value: Float) = value * density

    override fun draw(canvas: Canvas) {
        val l = bounds.left.toFloat()
        val t = bounds.top.toFloat()
        val r = bounds.right.toFloat()
        val b = bounds.bottom.toFloat()
        if (r <= l || b <= t) return
        val save = canvas.save()
        canvas.clipRect(l, t, r, b)
        if (style and PaperStyleStore.GRID != 0) {
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = dp(0.7f)
            paint.color = 0x24000000
            val step = dp(20f)
            var x = l + step
            while (x < r) { canvas.drawLine(x, t, x, b, paint); x += step }
            var y = t + step
            while (y < b) { canvas.drawLine(l, y, r, y, paint); y += step }
            paint.color = 0x19ffffff
            y = t + step + dp(1f)
            while (y < b) { canvas.drawLine(l, y, r, y, paint); y += step }
        }
        if (style and PaperStyleStore.RINGS != 0) {
            paint.style = Paint.Style.FILL
            var y = t + dp(13f)
            while (y < b - dp(5f)) {
                paint.color = 0x33000000
                canvas.drawCircle(l + dp(6f), y + dp(1f), dp(3.2f), paint)
                paint.color = 0x66ffffff
                canvas.drawCircle(l + dp(6f), y, dp(2.4f), paint)
                y += dp(22f)
            }
            paint.color = 0x30000000
            paint.strokeWidth = dp(0.8f)
            var dashY = t
            while (dashY < b) {
                canvas.drawLine(l + dp(11f), dashY, l + dp(11f), (dashY + dp(2f)).coerceAtMost(b), paint)
                dashY += dp(5f)
            }
        }
        if (style and PaperStyleStore.STICKY != 0) {
            paint.style = Paint.Style.FILL
            paint.color = 0x18000000
            canvas.drawRect(l + dp(2f), b - dp(3f), r, b, paint)
            val fold = minOf(dp(22f), (r - l) / 4f, (b - t) / 3f)
            path.reset()
            path.moveTo(r - fold - dp(2f), b)
            path.lineTo(r, b - fold - dp(2f))
            path.lineTo(r, b)
            path.close()
            paint.color = 0x44000000
            canvas.drawPath(path, paint)
            path.reset()
            path.moveTo(r - fold, b)
            path.lineTo(r, b - fold)
            path.lineTo(r, b)
            path.close()
            paint.color = 0x77ffffff
            canvas.drawPath(path, paint)
        }
        canvas.restoreToCount(save)
    }

    @Suppress("DEPRECATION")
    override fun getOpacity() = PixelFormat.TRANSLUCENT
    override fun setAlpha(alpha: Int) = Unit
    override fun setColorFilter(colorFilter: ColorFilter?) = Unit

    companion object {
        fun create(context: Context, style: Int): Drawable? =
            if (style and PaperStyleStore.ALL == 0) null
            else PaperDecoration(style, context.resources.displayMetrics.density)
    }
}
