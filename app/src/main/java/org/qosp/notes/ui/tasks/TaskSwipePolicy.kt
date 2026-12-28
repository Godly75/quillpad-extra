package org.qosp.notes.ui.tasks

internal enum class TaskSwipeDirection { RIGHT, LEFT }
internal enum class TaskSwipeAction { INDENT, OUTDENT, MENU, TOGGLE, COLOR, MOVE_UP, DELETE }

/** A swipe previews and performs the same action for the item being touched. */
internal object TaskSwipePolicy {
    const val FRACTION = 0.25f

    fun right(depth: Int, canIndent: Boolean): TaskSwipeAction? = when {
        depth > 0 -> TaskSwipeAction.OUTDENT
        canIndent -> TaskSwipeAction.INDENT
        else -> null
    }

    fun contextualLeft(depth: Int): TaskSwipeAction =
        if (depth > 0) TaskSwipeAction.OUTDENT else TaskSwipeAction.MENU

    fun offset(distance: Float, width: Int): Float =
        distance.coerceIn(0f, (width * FRACTION).coerceAtLeast(0f))

    fun reached(distance: Float, width: Int): Boolean = width > 0 && distance >= width * FRACTION
}
