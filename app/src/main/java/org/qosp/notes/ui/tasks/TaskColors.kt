package org.qosp.notes.ui.tasks

import android.content.Context
import android.content.res.Configuration
import android.graphics.Color
import org.qosp.notes.data.model.NoteColor

internal fun NoteColor.taskTextColor(context: Context): Int? {
    if (this == NoteColor.Default) return null
    val dark = context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK == Configuration.UI_MODE_NIGHT_YES
    val colors = when (this) {
        NoteColor.Red -> "#B3261E" to "#FF8A80"
        NoteColor.Orange -> "#A54400" to "#FFB77C"
        NoteColor.Yellow -> "#765B00" to "#FFE082"
        NoteColor.Green -> "#246B36" to "#91D69D"
        NoteColor.Teal -> "#00695C" to "#80CBC4"
        NoteColor.Cyan -> "#006778" to "#80DEEA"
        NoteColor.Blue -> "#174EA6" to "#8AB4F8"
        NoteColor.Purple -> "#6536A0" to "#C4A7FF"
        NoteColor.Pink -> "#A31559" to "#FF9FC6"
        NoteColor.Brown -> "#68452C" to "#D8B49A"
        NoteColor.Gray -> "#555B64" to "#B9C1CB"
        NoteColor.Default -> return null
    }
    return Color.parseColor(if (dark) colors.second else colors.first)
}
