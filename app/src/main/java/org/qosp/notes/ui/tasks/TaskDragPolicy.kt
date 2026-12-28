package org.qosp.notes.ui.tasks

import kotlin.math.abs

/** Chooses only the neighboring row after the dragged center crosses its midpoint. */
internal object TaskDragPolicy {
    data class Target(val position: Int, val center: Float)

    fun targetPosition(selected: Int, center: Float, targets: List<Target>, margin: Float): Int? {
        return targets.filter {
            when (it.position) {
                selected + 1 -> center >= it.center + margin
                selected - 1 -> center <= it.center - margin
                else -> false
            }
        }.minByOrNull { abs(center - it.center) }?.position
    }
}
