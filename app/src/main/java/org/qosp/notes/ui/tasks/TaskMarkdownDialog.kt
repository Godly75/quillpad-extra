package org.qosp.notes.ui.tasks

import android.app.Dialog
import android.os.Bundle
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.core.os.bundleOf
import androidx.fragment.app.DialogFragment
import io.noties.markwon.Markwon
import org.koin.android.ext.android.inject
import org.qosp.notes.R

/** Edits the exact Markdown source of a single checklist item. */
class TaskMarkdownDialog : DialogFragment() {
    private val markwon: Markwon by inject()
    private lateinit var editor: EditText
    private lateinit var preview: TextView
    private lateinit var previewScroll: ScrollView
    private lateinit var toolbar: HorizontalScrollView
    private var showingPreview = false

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        val context = requireContext()
        val padding = (16 * resources.displayMetrics.density).toInt()
        val root = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(padding, padding, padding, 0)
        }
        editor = EditText(context).apply {
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE or InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
            gravity = Gravity.TOP or Gravity.START
            minLines = 5
            maxLines = 14
            setText(savedInstanceState?.getString(DRAFT) ?: arguments?.getString(CONTENT).orEmpty())
            setSelection(savedInstanceState?.getInt(SELECTION)?.coerceIn(0, length()) ?: length())
        }
        preview = TextView(context).apply {
            textSize = 16f
            minHeight = (120 * resources.displayMetrics.density).toInt()
        }
        previewScroll = ScrollView(context).apply { addView(preview) }
        val buttons = LinearLayout(context)
        toolbar = HorizontalScrollView(context).apply { addView(buttons) }
        fun button(label: String, description: Int, action: () -> Unit) {
            buttons.addView(Button(context).apply {
                text = label
                contentDescription = getString(description)
                minWidth = 0
                setOnClickListener { action() }
            })
        }
        button("B", R.string.action_insert_bold_text) { surround("**") }
        button("I", R.string.action_insert_italics) { surround("_") }
        button("S", R.string.action_insert_strikethrough) { surround("~~") }
        button("Code", R.string.action_insert_code) { surround(96.toChar().toString()) }
        button("H", R.string.action_insert_heading) { prefixLine("# ") }
        button("==", R.string.action_insert_highlight) { surround("==") }
        val previewButton = Button(context)
        root.addView(toolbar)
        root.addView(editor)
        root.addView(previewScroll)
        root.addView(previewButton)
        showPreview(savedInstanceState?.getBoolean(PREVIEW) ?: false, previewButton)
        previewButton.setOnClickListener { showPreview(!showingPreview, previewButton) }
        return AlertDialog.Builder(context)
            .setTitle(R.string.task_markdown_editor)
            .setView(root)
            .setNegativeButton(android.R.string.cancel, null)
            .setPositiveButton(android.R.string.ok) { _, _ ->
                parentFragmentManager.setFragmentResult(RESULT, bundleOf(
                    TASK_ID to (arguments?.getLong(TASK_ID) ?: return@setPositiveButton),
                    CONTENT to editor.text.toString()
                ))
            }.create()
    }

    private fun showPreview(show: Boolean, button: Button) {
        showingPreview = show
        editor.visibility = if (show) View.GONE else View.VISIBLE
        toolbar.visibility = if (show) View.GONE else View.VISIBLE
        previewScroll.visibility = if (show) View.VISIBLE else View.GONE
        if (show) markwon.setMarkdown(preview, editor.text.toString())
        button.setText(if (show) R.string.task_edit_source else R.string.task_preview_markdown)
    }

    private fun surround(marker: String) {
        val text = editor.text ?: return
        val start = minOf(editor.selectionStart, editor.selectionEnd).coerceAtLeast(0)
        val end = maxOf(editor.selectionStart, editor.selectionEnd).coerceAtLeast(start)
        val selected = text.substring(start, end)
        text.replace(start, end, marker + selected + marker)
        editor.setSelection(start + marker.length, end + marker.length)
    }

    private fun prefixLine(prefix: String) {
        val text = editor.text ?: return
        val cursor = editor.selectionStart.coerceAtLeast(0)
        val start = text.lastIndexOf('\n', (cursor - 1).coerceAtLeast(-1)) + 1
        text.insert(start, prefix)
        editor.setSelection((cursor + prefix.length).coerceAtMost(text.length))
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        if (::editor.isInitialized) {
            outState.putString(DRAFT, editor.text.toString())
            outState.putInt(SELECTION, editor.selectionStart)
            outState.putBoolean(PREVIEW, showingPreview)
        }
    }

    companion object {
        const val RESULT = "task_markdown_result"
        const val TASK_ID = "task_id"
        const val CONTENT = "content"
        private const val DRAFT = "draft"
        private const val SELECTION = "selection"
        private const val PREVIEW = "preview"

        fun create(id: Long, content: String) = TaskMarkdownDialog().apply {
            arguments = bundleOf(TASK_ID to id, CONTENT to content)
        }
    }
}
