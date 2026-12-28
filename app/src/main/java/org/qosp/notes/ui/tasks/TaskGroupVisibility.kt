package org.qosp.notes.ui.tasks

/** Temporary drag compaction never changes the user's group expansion choice. */
internal data class TaskGroupVisibility(
    val collapsed: Boolean = false,
    val dragging: Boolean = false,
) {
    val compact: Boolean get() = collapsed || dragging
}
