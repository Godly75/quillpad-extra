package org.qosp.notes.data.model

import android.os.Parcelable
import kotlinx.parcelize.Parcelize
import kotlinx.serialization.Serializable

@Serializable
@Parcelize
data class NoteTask(
    val id: Long,
    val content: String,
    val isDone: Boolean,
    val isSubtask: Boolean = false,
    val indentLevel: Int = if (isSubtask) 1 else 0,
    val color: NoteColor = NoteColor.Default,
) : Parcelable {
    val depth: Int get() = if (isSubtask) indentLevel.coerceIn(1, 2) else 0

    fun atDepth(level: Int): NoteTask {
        val depth = level.coerceIn(0, 2)
        return copy(isSubtask = depth > 0, indentLevel = depth)
    }
}
