package org.qosp.notes.ui.tasks

import kotlin.math.abs

/** Chooses only the neighboring row after the dragged center crosses its midpoint. */
internal object TaskDragPolicy {
    data class Target(val position: Int, val center: Float)

    /** Scroll speed increases toward either edge of the visible viewport. */
    fun edgeScrollStep(pointerY: Float, top: Float, bottom: Float, edge: Float,
                       maxPixelsPerSecond: Float, elapsedMs: Long): Float {
        if (bottom <= top || edge <= 0f || elapsedMs <= 0) return 0f
        val zone = minOf(edge, (bottom - top) / 2f)
        val speed = when {
            pointerY < top + zone -> -((top + zone - pointerY) / zone).coerceIn(0f, 1f)
            pointerY > bottom - zone -> ((pointerY - bottom + zone) / zone).coerceIn(0f, 1f)
            else -> 0f
        }
        return speed * maxPixelsPerSecond * minOf(elapsedMs, 32L) / 1000f
    }

    fun dragTranslation(startTop: Float, startPointer: Float, pointer: Float, layoutTop: Float): Float =
        startTop + pointer - startPointer - layoutTop

    fun targetPosition(
        selected: Int, center: Float, targets: List<Target>, margin: Float,
        previous: Int? = selected - 1, next: Int? = selected + 1,
    ): Int? {
        return targets.filter {
            when (it.position) {
                next -> center >= it.center + margin
                previous -> center <= it.center - margin
                else -> false
            }
        }.minByOrNull { abs(center - it.center) }?.position
    }
}
