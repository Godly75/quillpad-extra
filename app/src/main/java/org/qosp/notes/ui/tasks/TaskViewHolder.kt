package org.qosp.notes.ui.tasks

import android.animation.ArgbEvaluator
import android.animation.ValueAnimator
import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Color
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
import androidx.core.widget.TextViewCompat
import androidx.core.widget.doOnTextChanged
import androidx.recyclerview.widget.RecyclerView
import io.noties.markwon.Markwon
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
import kotlin.math.abs

class TaskViewHolder(
    private val context: Context,
    private val binding: LayoutTaskBinding,
    private val listener: TaskRecyclerListener?,
    private val inPreview: Boolean,
    private val markwon: Markwon,
) : RecyclerView.ViewHolder(binding.root) {

    private var isContentLoaded: Boolean = false
    private var isChecked: Boolean = false
    private var taskDepth: Int = 0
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
                    if (event.actionMasked == MotionEvent.ACTION_DOWN) listener.onDrag(this@TaskViewHolder)
                    true
                }
                taskOptions.contentDescription = context.getString(R.string.task_options)
                taskOptions.setOnClickListener { showOptions() }

                checkBox.setOnClickListener {
                    listener.onTaskStatusChanged(bindingAdapterPosition, checkBox.isChecked)
                    editText.hideKeyboard()
                }

                checkBox.setOnCheckedChangeListener { buttonView, isChecked ->
                    setContent(isChecked, binding.editText.text.toString())
                }

                editText.doOnTextChanged { text, start, before, count ->
                    setTextViewText(text.toString(), isChecked)
                    if (isContentLoaded) {
                        listener.onTaskContentChanged(bindingAdapterPosition, binding.editText.text.toString())
                    }
                }

                editText.setOnEditorActionListener { v, actionId, event ->
                    when (actionId) {
                        EditorInfo.IME_ACTION_NEXT -> {
                            listener.onNext(bindingAdapterPosition)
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
                editText.isVisible = enabled && !isChecked
                textView.isVisible = !enabled || isChecked
                textView.isEnabled = !isChecked
            }
        }

    fun showOptions() {
        val actions = listener ?: return
        val position = bindingAdapterPosition
        if (position == RecyclerView.NO_POSITION) return
        PopupMenu(context, binding.taskOptions).apply {
            menu.add(0, 1, 0, R.string.task_indent).isEnabled = actions.canIndent(position)
            menu.add(0, 2, 1, R.string.task_outdent).isEnabled = taskDepth > 0
            val colors = menu.addSubMenu(0, 3, 2, R.string.task_color)
            org.qosp.notes.data.model.NoteColor.entries.forEachIndexed { index, color ->
                colors.add(1, 100 + index, index, color.name).isCheckable = true
            }
            colors.setGroupCheckable(1, true, true)
            colors.findItem(100 + taskColor.ordinal)?.isChecked = true
            val formats = menu.addSubMenu(0, 4, 3, R.string.task_format)
            formats.add(0, 5, 0, R.string.action_insert_bold_text)
            formats.add(0, 6, 1, R.string.action_insert_italics)
            formats.add(0, 7, 2, R.string.action_insert_strikethrough)
            menu.add(0, 8, 4, R.string.task_delete)
            setOnMenuItemClickListener { item ->
                val current = bindingAdapterPosition
                if (current == RecyclerView.NO_POSITION) return@setOnMenuItemClickListener false
                when (item.itemId) {
                    1 -> actions.onIndentChanged(current, true)
                    2 -> actions.onIndentChanged(current, false)
                    5 -> actions.onTaskFormatChanged(current, "**")
                    6 -> actions.onTaskFormatChanged(current, "*")
                    7 -> actions.onTaskFormatChanged(current, "~~")
                    8 -> actions.onDelete(current)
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

        textView.isVisible = inPreview || isChecked || !isEnabled
        setTextViewText(text.toString(), isChecked)
        textView.isEnabled = !isChecked
        textView.ellipsize()

        editText.isVisible = !inPreview && !isChecked && isEnabled
        editText.setText(text)

        checkBox.isChecked = isChecked
        checkBoxPreview.setImageDrawable(
            context.getDrawableCompat(
                if (isChecked) R.drawable.ic_box_checked else R.drawable.ic_box
            )
        )

        isContentLoaded = true
    }

    private fun setTextViewText(text: String, isChecked: Boolean) {
        binding.textView.text.toSpannable().clearSpans()
        if (isChecked && text.isNotBlank()) {
            markwon.setMarkdown(binding.textView, "~~" + text.trim() + "~~")
        } else {
            markwon.setMarkdown(binding.textView, text)
        }
    }

    private fun Int.dp(): Int = this.dp(context)

    fun requestFocus() = binding.editText.requestFocusAndKeyboard()

    fun bind(task: NoteTask) {
        taskDepth = task.depth
        taskColor = task.color
        val horizontal = if (inPreview) 0 else 16.dp()
        val vertical = if (inPreview) 4.dp() else 0
        binding.root.setPaddingRelative(horizontal + taskDepth * 24.dp(), vertical, horizontal, vertical)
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
