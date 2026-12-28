package org.qosp.notes.ui.tasks

import android.animation.ArgbEvaluator
import android.animation.ValueAnimator
import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Color
import android.graphics.Paint
import android.text.InputType
import android.view.MotionEvent
import android.view.ViewConfiguration
import android.view.inputmethod.EditorInfo
import androidx.appcompat.widget.PopupMenu
import androidx.constraintlayout.widget.ConstraintSet
import androidx.core.animation.doOnEnd
import androidx.core.text.clearSpans
import androidx.core.text.toSpannable
import androidx.core.view.isVisible
import androidx.core.view.ViewCompat
import androidx.core.widget.TextViewCompat
import androidx.core.widget.doOnTextChanged
import androidx.recyclerview.widget.RecyclerView
import io.noties.markwon.Markwon
import io.noties.markwon.editor.MarkwonEditor
import io.noties.markwon.editor.MarkwonEditorTextWatcher
import org.qosp.notes.R
import org.qosp.notes.data.model.NoteTask
import org.qosp.notes.databinding.LayoutTaskBinding
import org.qosp.notes.ui.utils.applyMask
import org.qosp.notes.ui.utils.dp
import org.qosp.notes.ui.utils.ellipsize
import org.qosp.notes.ui.utils.getDrawableCompat
import org.qosp.notes.ui.utils.hideKeyboard
import org.qosp.notes.ui.utils.requestFocusAndKeyboard
import org.qosp.notes.ui.utils.resolveAttribute
import java.util.concurrent.Executors

class TaskViewHolder(
    private val context: Context,
    private val binding: LayoutTaskBinding,
    private val listener: TaskRecyclerListener?,
    private val inPreview: Boolean,
    private val markwon: Markwon,
    private val markwonEditor: MarkwonEditor? = null,
) : RecyclerView.ViewHolder(binding.root) {

    private var isContentLoaded: Boolean = false
    private var isChecked: Boolean = false
    private var taskDepth: Int = 0
    private var boundTaskId: Long? = null
    private var optionsPopup: PopupMenu? = null
    private var markdownEnabled = false
    private var markdownWatcher: MarkwonEditorTextWatcher? = null
    private var taskColor = org.qosp.notes.data.model.NoteColor.Default
    private val defaultTextColors = binding.textView.textColors
    private val defaultEditColors = binding.editText.textColors

    init {
        with(binding) {
            val verticalPadding = if (inPreview) 4.dp() else 0.dp()
            val horizonalPading = if (inPreview) 0.dp() else 16.dp()

            root.setPadding(
                horizonalPading,
                verticalPadding,
                horizonalPading,
                verticalPadding
            )

            checkBoxPreview.isVisible = inPreview
            checkBox.isVisible = !inPreview

            editText.imeOptions = EditorInfo.IME_ACTION_NEXT
            editText.setRawInputType(InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_CAP_SENTENCES)

            textView.maxLines = if (inPreview) 2 else 4

            if (!inPreview) {
                // Style textView to match editText
                TextViewCompat.setTextAppearance(textView, R.style.TextAppearance_MaterialComponents_Body1)
                with(ConstraintSet()) {
                    clone(root)
                    connect(textView.id, ConstraintSet.START, checkBox.id, ConstraintSet.END, 0)
                    connect(textView.id, ConstraintSet.END, taskOptions.id, ConstraintSet.START, 8.dp())
                    applyTo(root)
                }
            }


            dragHandle.isVisible = !inPreview
            taskOptions.isVisible = !inPreview

            if (listener != null && !inPreview) {
                dragHandle.contentDescription = context.getString(R.string.task_drag)
                @SuppressLint("ClickableViewAccessibility")
                dragHandle.setOnTouchListener { _, event ->
                    if (event.actionMasked == MotionEvent.ACTION_DOWN) listener.onDrag(this@TaskViewHolder, event.rawY)
                    true
                }
                taskOptions.contentDescription = context.getString(R.string.task_options)
                taskOptions.setOnClickListener { showOptions() }
                taskOptions.setOnLongClickListener {
                    listener.onToggleAllGroups(this@TaskViewHolder)
                    true
                }
                ViewCompat.addAccessibilityAction(taskOptions, context.getString(R.string.task_toggle_all_groups)) { _, _ ->
                    listener.onToggleAllGroups(this@TaskViewHolder)
                    true
                }


                textView.setTextIsSelectable(false)
                textView.setOnClickListener {
                    if (isEnabled && !isChecked) beginEditing()
                }
                editText.setOnFocusChangeListener { _, focused ->
                    updateVisibility()
                    if (!focused) {
                        val id = boundTaskId
                        val content = editText.text.toString()
                        root.post {
                            if (boundTaskId == id && !editText.hasFocus()) {
                                listener.onTaskEditingFinished(taskPosition(), content)
                            }
                        }
                    }
                }

                checkBox.setOnClickListener {
                    listener.onTaskStatusChanged(taskPosition(), checkBox.isChecked)
                    editText.hideKeyboard()
                }

                checkBox.setOnCheckedChangeListener { buttonView, isChecked ->
                    setContent(isChecked, binding.editText.text.toString())
                }

                editText.doOnTextChanged { text, start, before, count ->
                    setTextViewText(text.toString(), isChecked)
                    if (isContentLoaded) {
                        listener.onTaskContentChanged(taskPosition(), binding.editText.text.toString())
                    }
                }

                editText.setOnEditorActionListener { v, actionId, event ->
                    when (actionId) {
                        EditorInfo.IME_ACTION_NEXT -> {
                            listener.onNext(taskPosition())
                            true
                        }
                        else -> false
                    }
                }
            }
        }
    }


    private val colorMaskDrag = context.resolveAttribute(R.attr.colorHighlightMask) ?: Color.TRANSPARENT
    var taskBackgroundColor = Color.TRANSPARENT

    var isBeingMoved = false
        set(value) {
            field = value
            val colorWithMask = taskBackgroundColor.applyMask(colorMaskDrag)
            val fromColor = if (value) taskBackgroundColor else colorWithMask
            val toColor = if (value) colorWithMask else taskBackgroundColor

            ValueAnimator.ofObject(ArgbEvaluator(), fromColor, toColor).apply {
                duration = 300
                addUpdateListener { binding.root.setBackgroundColor(it.animatedValue as Int) }
                doOnEnd { if (!value) binding.root.setBackgroundColor(Color.TRANSPARENT) }
                start()
            }
        }

    var isEnabled = true
        set(enabled) {
            field = enabled
            with(binding) {
                dragHandle.isVisible = enabled

                taskOptions.isVisible = enabled
                if (!enabled) editText.clearFocus()
                updateVisibility()
            }
        }

    private fun taskPosition(): Int =
        (bindingAdapter as? TasksAdapter)?.taskIndexAt(bindingAdapterPosition) ?: RecyclerView.NO_POSITION

    fun showOptions() {
        val actions = listener ?: return
        if (!binding.taskOptions.isAttachedToWindow || !binding.taskOptions.isShown) return
        val position = taskPosition()
        if (position == RecyclerView.NO_POSITION) return
        optionsPopup?.dismiss()
        PopupMenu(context, binding.taskOptions).apply {
            optionsPopup = this
            setOnDismissListener { optionsPopup = null }
            menu.add(0, 1, 0, R.string.task_indent).isEnabled = actions.canIndent(position)
            menu.add(0, 2, 1, R.string.task_outdent).isEnabled = taskDepth > 0
            val colors = menu.addSubMenu(0, 3, 2, R.string.task_color)
            org.qosp.notes.data.model.NoteColor.entries.forEachIndexed { index, color ->
                colors.add(1, 100 + index, index, color.name).isCheckable = true
            }
            colors.setGroupCheckable(1, true, true)
            colors.findItem(100 + taskColor.ordinal)?.isChecked = true
            val formats = menu.addSubMenu(0, 4, 3, R.string.task_format)
            formats.item.isEnabled = markdownEnabled
            formats.add(0, 5, 0, R.string.action_insert_bold_text)
            formats.add(0, 6, 1, R.string.action_insert_italics)
            formats.add(0, 7, 2, R.string.action_insert_strikethrough)
            formats.add(0, 10, 3, R.string.task_clear_format)
            formats.add(0, 9, 4, R.string.task_markdown_editor)
            menu.add(0, 8, 4, R.string.task_delete)
            setOnMenuItemClickListener { item ->
                val current = taskPosition()
                if (current == RecyclerView.NO_POSITION) return@setOnMenuItemClickListener false
                when (item.itemId) {
                    1 -> actions.onIndentChanged(current, true)
                    2 -> actions.onIndentChanged(current, false)
                    5 -> actions.onTaskFormatChanged(current, "**")
                    6 -> actions.onTaskFormatChanged(current, "_")
                    7 -> actions.onTaskFormatChanged(current, "~~")
                    8 -> actions.onDelete(current)
                    9 -> actions.onTaskMarkdownEditor(current)
                    10 -> actions.onTaskFormatChanged(current, "")
                    in 100 until 100 + org.qosp.notes.data.model.NoteColor.entries.size ->
                        actions.onTaskColorChanged(current, org.qosp.notes.data.model.NoteColor.entries[item.itemId - 100])
                    else -> return@setOnMenuItemClickListener false
                }
                true
            }
        }.show()
    }

    private fun setContent(isChecked: Boolean, text: String? = null) = with(binding) {
        // Needed so the textChangedListener does nothing for input not by the user
        isContentLoaded = false
        this@TaskViewHolder.isChecked = isChecked

        setTextViewText(text.orEmpty(), isChecked)
        textView.ellipsize()
        if (editText.text.toString() != text.orEmpty()) editText.setText(text.orEmpty())
        updateVisibility()

        checkBox.isChecked = isChecked
        checkBoxPreview.setImageDrawable(
            context.getDrawableCompat(
                if (isChecked) R.drawable.ic_box_checked else R.drawable.ic_box
            )
        )

        isContentLoaded = true
    }

    private fun updateVisibility() = with(binding) {
        val editing = !inPreview && isEnabled && !isChecked && editText.hasFocus()
        editText.isVisible = editing
        textView.isVisible = !editing
        textView.isEnabled = true
        textView.isClickable = !inPreview && isEnabled && !isChecked
    }

    private fun beginEditing() = with(binding) {
        editText.isVisible = true
        textView.isVisible = false
        editText.requestFocusAndKeyboard()
    }

    private fun setTextViewText(text: String, isChecked: Boolean) {
        binding.textView.apply {
            if (markdownEnabled) markwon.setMarkdown(this, text) else this.text = text
            paintFlags = if (isChecked) paintFlags or Paint.STRIKE_THRU_TEXT_FLAG
                else paintFlags and Paint.STRIKE_THRU_TEXT_FLAG.inv()
        }
    }

    private fun setMarkdownEnabled(enabled: Boolean) = with(binding.editText) {
        if (markdownEnabled == enabled) return@with
        markdownEnabled = enabled
        if (enabled && markwonEditor != null) {
            val watcher = markdownWatcher ?: MarkwonEditorTextWatcher.withPreRender(
                markwonEditor, markdownExecutor, this
            ).also { markdownWatcher = it }
            addTextChangedListener(watcher)
            withOnlyTextWatcher<MarkwonEditorTextWatcher> { setText(text.toString()) }
        } else {
            markdownWatcher?.let { removeTextChangedListener(it) }
            val raw = text.toString()
            withoutTextWatchers { setText(raw) }
        }
    }

    private fun Int.dp(): Int = this.dp(context)

    companion object {
        private val markdownExecutor = Executors.newSingleThreadExecutor()
    }

    fun applyFind(query: String, activeOccurrence: Int) {
        org.qosp.notes.ui.editor.find.NoteFindHighlight.apply(binding.textView, query, activeOccurrence)
        org.qosp.notes.ui.editor.find.NoteFindHighlight.apply(binding.editText, query, activeOccurrence)
    }

    fun findTextView(): android.widget.TextView =
        if (binding.editText.isVisible) binding.editText else binding.textView

    fun requestFocus() = beginEditing()

    fun dismissOptions() {
        optionsPopup?.dismiss()
        optionsPopup = null
    }

    fun bind(
        task: NoteTask, markdownEnabled: Boolean, compactDepths: List<Int> = emptyList(),
        hiddenInCompactGroup: Boolean = false,
    ) {
        val params = itemView.layoutParams
        val height = if (hiddenInCompactGroup) 0 else android.view.ViewGroup.LayoutParams.WRAP_CONTENT
        if (params != null && params.height != height) {
            params.height = height
            itemView.layoutParams = params
        }
        itemView.visibility = if (hiddenInCompactGroup) android.view.View.INVISIBLE else android.view.View.VISIBLE
        itemView.importantForAccessibility = if (hiddenInCompactGroup)
            android.view.View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS
            else android.view.View.IMPORTANT_FOR_ACCESSIBILITY_AUTO
        if (hiddenInCompactGroup) dismissOptions()
        setMarkdownEnabled(markdownEnabled)
        boundTaskId = task.id
        taskDepth = task.depth
        taskColor = task.color
        val horizontal = if (inPreview) 0 else 16.dp()
        val vertical = if (inPreview) 4.dp() else 0.dp()
        val barsHeight = binding.root.setCompactDepths(compactDepths, defaultTextColors.defaultColor)
        binding.root.setPaddingRelative(horizontal + taskDepth * 24.dp(), vertical, horizontal, vertical + barsHeight)
        val color = task.color.taskTextColor(context)
        if (color == null) {
            binding.textView.setTextColor(defaultTextColors)
            binding.editText.setTextColor(defaultEditColors)
        } else {
            binding.textView.setTextColor(color)
            binding.editText.setTextColor(color)
        }
        setContent(task.isDone, task.content)
    }
}
