package org.qosp.notes.ui.utils.views

import android.content.Context
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View
import android.content.SharedPreferences
import org.qosp.notes.R
import org.qosp.notes.ui.paper.PaperDecoration
import org.qosp.notes.ui.paper.PaperStyleStore
import com.google.android.material.card.MaterialCardView

class NoteCardView : MaterialCardView {
    constructor(context: Context) : super(context)
    constructor(context: Context, attrs: AttributeSet?) : super(context, attrs)
    constructor(context: Context, attrs: AttributeSet?, defStyleAttr: Int) : super(context, attrs, defStyleAttr)

    private var paperNoteId: Long? = null
    private val paperListener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
        if (key == paperNoteId?.let(PaperStyleStore::key)) updatePaperStyle()
    }

    fun bindPaperStyle(noteId: Long) {
        paperNoteId = noteId
        updatePaperStyle()
    }

    private fun updatePaperStyle() {
        val content = findViewById<View>(R.id.linear_layout) ?: return
        val style = paperNoteId?.let { PaperStyleStore.get(context, it) } ?: 0
        content.background = PaperDecoration.create(context, style)
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        PaperStyleStore.preferences(context).registerOnSharedPreferenceChangeListener(paperListener)
        updatePaperStyle()
    }

    override fun onDetachedFromWindow() {
        PaperStyleStore.preferences(context).unregisterOnSharedPreferenceChangeListener(paperListener)
        super.onDetachedFromWindow()
    }

    override fun onInterceptTouchEvent(ev: MotionEvent): Boolean {
        return true
    }
}
