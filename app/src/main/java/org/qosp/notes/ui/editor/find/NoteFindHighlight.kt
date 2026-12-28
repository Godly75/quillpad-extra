package org.qosp.notes.ui.editor.find

import android.graphics.Color
import android.text.Spannable
import android.text.SpannableString
import android.text.Spanned
import android.text.TextPaint
import android.text.style.CharacterStyle
import android.text.style.UpdateAppearance
import android.widget.TextView

/** Adds display-only spans without changing the note text. */
internal object NoteFindHighlight {
    private class FindSpan(private val active: Boolean) : CharacterStyle(), UpdateAppearance {
        override fun updateDrawState(paint: TextPaint) {
            paint.bgColor = if (active) 0xFFFFA726.toInt() else 0xFFFFE082.toInt()
            paint.color = Color.BLACK
        }
    }

    fun apply(view: TextView, query: String, activeOccurrence: Int = -1) {
        val original = view.text ?: return
        val ranges = NoteFind.ranges(original.toString(), query)
        if (original !is Spannable && ranges.isEmpty()) return
        val text = if (original is Spannable) original else SpannableString(original)
        text.getSpans(0, text.length, FindSpan::class.java).forEach { text.removeSpan(it) }
        ranges.forEachIndexed { index, range ->
            text.setSpan(FindSpan(index == activeOccurrence), range.start, range.end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        }
        if (text !== original) view.setText(text, TextView.BufferType.SPANNABLE)
        else view.invalidate()
    }
}
