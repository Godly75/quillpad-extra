package org.qosp.notes.ui.editor

import android.app.AlarmManager
import android.app.ProgressDialog
import android.widget.EditText
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.qosp.notes.data.history.NoteHistoryStore
import org.qosp.notes.data.ocr.PhotoTextRecognizer
import org.qosp.notes.ui.drawing.DrawingActivity
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.text.Editable
import android.text.InputType
import android.text.TextWatcher
import android.util.Log
import android.view.ContextThemeWrapper
import android.view.Menu
import android.view.MenuInflater
import android.view.MenuItem
import android.view.View
import android.view.WindowManager
import android.view.inputmethod.EditorInfo
import android.widget.TextView
import androidx.activity.addCallback
import androidx.annotation.ColorInt
import androidx.appcompat.widget.Toolbar
import androidx.constraintlayout.widget.ConstraintLayout
import androidx.core.graphics.drawable.toBitmap
import androidx.core.view.ViewCompat
import androidx.core.view.doOnNextLayout
import androidx.core.view.doOnPreDraw
import androidx.core.view.isVisible
import androidx.core.view.marginBottom
import androidx.core.view.updateLayoutParams
import androidx.core.widget.doOnTextChanged
import androidx.fragment.app.clearFragmentResult
import androidx.fragment.app.setFragmentResultListener
import androidx.lifecycle.lifecycleScope
import androidx.navigation.NavOptions
import androidx.navigation.fragment.findNavController
import androidx.navigation.fragment.navArgs
import androidx.recyclerview.widget.ItemTouchHelper
import androidx.recyclerview.widget.ItemTouchHelper.ACTION_STATE_DRAG
import androidx.recyclerview.widget.ItemTouchHelper.ACTION_STATE_SWIPE
import androidx.recyclerview.widget.ItemTouchHelper.DOWN
import androidx.recyclerview.widget.ItemTouchHelper.LEFT
import androidx.recyclerview.widget.ItemTouchHelper.RIGHT
import androidx.recyclerview.widget.ItemTouchHelper.UP
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.snackbar.BaseTransientBottomBar
import com.google.android.material.snackbar.Snackbar
import com.google.android.material.transition.MaterialContainerTransform
import com.google.android.material.transition.MaterialSharedAxis
import io.noties.markwon.Markwon
import io.noties.markwon.editor.MarkwonEditor
import io.noties.markwon.editor.MarkwonEditorTextWatcher
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import org.commonmark.node.Code
import org.koin.android.ext.android.inject
import org.koin.androidx.viewmodel.ext.android.viewModel
import org.qosp.notes.R
import org.qosp.notes.data.model.Attachment
import org.qosp.notes.data.model.Note
import org.qosp.notes.data.model.NoteColor
import org.qosp.notes.data.model.NoteTask
import org.qosp.notes.data.model.ListTextParser
import org.qosp.notes.data.model.TaskHierarchy
import org.qosp.notes.preferences.LeftSwipeAction
import org.qosp.notes.databinding.FragmentEditorBinding
import org.qosp.notes.databinding.LayoutAttachmentBinding
import org.qosp.notes.preferences.DefaultEditorMode
import org.qosp.notes.ui.attachments.dialog.EditAttachmentDialog
import org.qosp.notes.ui.attachments.fromUri
import org.qosp.notes.ui.attachments.recycler.AttachmentRecyclerListener
import org.qosp.notes.ui.attachments.recycler.AttachmentsAdapter
import org.qosp.notes.ui.attachments.recycler.AttachmentsGridManager
import org.qosp.notes.ui.attachments.uri
import org.qosp.notes.ui.common.BaseDialog
import org.qosp.notes.ui.common.BaseFragment
import org.qosp.notes.ui.common.showMoveToNotebookDialog
import org.qosp.notes.ui.editor.dialog.InsertHyperlinkDialog
import org.qosp.notes.ui.editor.dialog.InsertImageDialog
import org.qosp.notes.ui.editor.dialog.InsertTableDialog
import org.qosp.notes.ui.editor.history.EditHistory
import org.qosp.notes.ui.editor.find.NoteFind
import org.qosp.notes.ui.editor.find.NoteFindHighlight
import org.qosp.notes.ui.tasks.TaskDragPolicy
import org.qosp.notes.ui.tasks.TaskIndentGesture
import org.qosp.notes.ui.tasks.TaskSwipeAction
import org.qosp.notes.ui.tasks.TaskSwipeDirection
import org.qosp.notes.ui.tasks.TaskSwipePolicy
import org.qosp.notes.ui.tasks.TaskMarkdown
import org.qosp.notes.ui.tasks.TaskMarkdownDialog
import org.qosp.notes.ui.editor.markdown.MarkdownSpan
import org.qosp.notes.ui.editor.markdown.applyTo
import org.qosp.notes.ui.editor.markdown.insertMarkdown
import org.qosp.notes.ui.editor.markdown.toggleCheckmarkCurrentLine
import org.qosp.notes.ui.media.MediaActivity
import org.qosp.notes.ui.recorder.RECORDED_ATTACHMENT
import org.qosp.notes.ui.recorder.RECORD_CODE
import org.qosp.notes.ui.recorder.RecordAudioDialog
import org.qosp.notes.ui.reminders.EditReminderDialog
import org.qosp.notes.ui.tasks.TaskRecyclerListener
import org.qosp.notes.ui.paper.PaperDecoration
import org.qosp.notes.ui.paper.PaperStyleStore
import org.qosp.notes.ui.tasks.TaskViewHolder
import org.qosp.notes.ui.tasks.TasksAdapter
import org.qosp.notes.ui.utils.ChooseFilesContract
import org.qosp.notes.ui.utils.TakePictureContract
import org.qosp.notes.ui.utils.collect
import org.qosp.notes.ui.utils.dp
import org.qosp.notes.ui.utils.getDimensionAttribute
import org.qosp.notes.ui.utils.getDrawableCompat
import org.qosp.notes.ui.utils.hideKeyboard
import org.qosp.notes.ui.utils.liftAppBarOnScroll
import org.qosp.notes.ui.utils.navigateSafely
import org.qosp.notes.ui.utils.requestFocusAndKeyboard
import org.qosp.notes.ui.utils.resId
import org.qosp.notes.ui.utils.resolveAttribute
import org.qosp.notes.ui.utils.shareAttachment
import org.qosp.notes.ui.utils.shareNote
import org.qosp.notes.ui.utils.viewBinding
import org.qosp.notes.ui.utils.views.BottomSheet
import org.qosp.notes.ui.widget.WidgetUpdateHelper
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.concurrent.Executors

private typealias Data = EditorViewModel.Data

class EditorFragment : BaseFragment(R.layout.fragment_editor) {
    private val binding by viewBinding(FragmentEditorBinding::bind)
    private val model: EditorViewModel by viewModel()

    private val history: NoteHistoryStore by inject()

    private val args: EditorFragmentArgs by navArgs()
    private var snackbar: Snackbar? = null
    private var mainMenu: Menu? = null
    private var contentHasFocus: Boolean = false
    private var isNoteDeleted: Boolean = false
    private var markwonTextWatcher: TextWatcher? = null
    private var editorViewClosing = false
    private var findMatches: List<NoteFind.Match> = emptyList()
    private var findIndex = -1

    @ColorInt
    private var backgroundColor: Int = Color.TRANSPARENT
    private var data = Data()

    private var nextTaskId: Long = 0L
    private var isList: Boolean = false
    private var isFirstLoad: Boolean = true
    private var formatter: DateTimeFormatter? = null

    private lateinit var attachmentsAdapter: AttachmentsAdapter
    private lateinit var tasksAdapter: TasksAdapter
    private val taskHistory = EditHistory<List<NoteTask>>()
    private val titleHistory = EditHistory<String>()
    private var dragBefore: List<NoteTask>? = null
    private var draggingGroup = false
    private var draggedHolder: TaskViewHolder? = null
    private var groupsCollapsed = false
    private var draggedTaskId: Long? = null
    private var dragSession = 0L
    private var dragPointerY = 0f
    private var dragStartPointerY = 0f
    private var dragStartTop = 0f
    private var dragPointerActive = false
    private var dragFrameTime = 0L
    private var dragScrollRemainder = 0f
    private var dragAnimator: RecyclerView.ItemAnimator? = null

    private val taskDragFrame = object : Runnable {
        override fun run() {
            if (!dragPointerActive || draggedHolder == null || view == null) return
            val scroll = binding.scrollView
            val recycler = binding.recyclerTasks
            val now = android.os.SystemClock.uptimeMillis()
            val elapsed = if (dragFrameTime == 0L) 16L else now - dragFrameTime
            dragFrameTime = now
            val viewport = android.graphics.Rect()
            scroll.getDragViewportOnScreen(viewport)
            val density = resources.displayMetrics.density
            dragScrollRemainder += TaskDragPolicy.edgeScrollStep(
                dragPointerY, viewport.top.toFloat(), viewport.bottom.toFloat(),
                80f * density, 650f * density, elapsed
            )
            val step = dragScrollRemainder.toInt()
            if (step != 0) {
                val moved = scroll.scrollForDrag(step)
                dragScrollRemainder = if (moved == step) dragScrollRemainder - step else 0f
            }
            moveTaskAtPointer(recycler)
            recycler.invalidate()
            scroll.postOnAnimation(this)
        }
    }

    private fun moveTaskAtPointer(recycler: RecyclerView) {
        if (recycler.isComputingLayout || recycler.hasPendingAdapterUpdates()) return
        val index = tasksAdapter.tasks.indexOfFirst { it.id == draggedTaskId }
        if (index < 0) return
        val position = tasksAdapter.adapterPositionForTask(index)
        val selected = recycler.findViewHolderForAdapterPosition(position) ?: return
        val location = IntArray(2)
        val targets = listOfNotNull(
            tasksAdapter.adjacentDragTaskPosition(position, -1),
            tasksAdapter.adjacentDragTaskPosition(position, 1)
        ).mapNotNull { p ->
            val holder = recycler.findViewHolderForAdapterPosition(p) ?: return@mapNotNull null
            holder.itemView.getLocationOnScreen(location)
            val top = location[1] - holder.itemView.translationY
            TaskDragPolicy.Target(p, top + holder.itemView.height / 2f)
        }
        val center = dragStartTop + dragPointerY - dragStartPointerY + selected.itemView.height / 2f
        val next = TaskDragPolicy.targetPosition(
            position, center, targets, 8.dp(requireContext()).toFloat(),
            tasksAdapter.adjacentDragTaskPosition(position, -1),
            tasksAdapter.adjacentDragTaskPosition(position, 1)
        ) ?: return
        val to = tasksAdapter.taskIndexAt(next)
        if (tasksAdapter.tasks.getOrNull(index)?.isDone != tasksAdapter.tasks.getOrNull(to)?.isDone) return
        val updated = TaskHierarchy.move(tasksAdapter.tasks, index, to)
        if (updated != tasksAdapter.tasks) tasksAdapter.submitList(updated)
    }
    private var lastTitle = ""
    private var applyingTitleHistory = false

    val markwon: Markwon by inject()

    val markwonEditor: MarkwonEditor by inject()

    override val hasDefaultAnimation = false
    override val toolbar: Toolbar
        get() = binding.toolbar

    private val drawingLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        val uri = result.data?.data
        if (result.resultCode == android.app.Activity.RESULT_OK && uri != null) {
            model.insertAttachments(Attachment.fromUri(requireContext(), uri))
        }
    }
    private val drawingPhotoLauncher = registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) launchDrawing(uri)
    }
    private val ocrPhotoLauncher = registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) recognizePhoto(uri)
    }

    private fun launchDrawing(uri: android.net.Uri? = null) {
        drawingLauncher.launch(Intent(requireContext(), DrawingActivity::class.java).apply {
            data = uri
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        })
    }

    private fun showDrawingOptions(note: Note) {
        val images = note.attachments.filter { it.type == Attachment.Type.IMAGE }
        val choices = listOf(getString(R.string.extra_draw_blank), getString(R.string.extra_choose_photo)) +
            images.map { it.description.ifBlank { it.fileName.ifBlank { it.path.substringAfterLast('/') } } }
        AlertDialog.Builder(requireContext()).setTitle(R.string.extra_draw)
            .setItems(choices.toTypedArray()) { _, index ->
                when (index) {
                    0 -> launchDrawing()
                    1 -> drawingPhotoLauncher.launch("image/*")
                    else -> images[index - 2].uri(requireContext())?.let { launchDrawing(it) }
                        ?: sendMessage(getString(R.string.extra_photo_error))
                }
            }.show()
    }

    private fun showPhotoTextOptions(note: Note) {
        val images = note.attachments.filter { it.type == Attachment.Type.IMAGE }
        val choices = images.map { it.description.ifBlank { it.fileName.ifBlank { it.path.substringAfterLast('/') } } } +
            getString(R.string.extra_choose_photo)
        AlertDialog.Builder(requireContext()).setTitle(R.string.extra_ocr)
            .setItems(choices.toTypedArray()) { _, index ->
                if (index == images.size) ocrPhotoLauncher.launch("image/*")
                else images[index].uri(requireContext())?.let { recognizePhoto(it) }
                    ?: sendMessage(getString(R.string.extra_photo_error))
            }.show()
    }

    @Suppress("DEPRECATION")
    private fun recognizePhoto(uri: android.net.Uri) {
        val ctx = requireContext().applicationContext
        val progress = ProgressDialog.show(requireContext(), null, getString(R.string.extra_ocr), true, false)
        lifecycleScope.launch {
            val result = withContext(Dispatchers.IO) { runCatching { PhotoTextRecognizer.recognize(ctx, uri) } }
            if (!isAdded || view == null) return@launch
            progress.dismiss()
            val text = result.getOrNull()
            when {
                text == null -> sendMessage(getString(R.string.extra_ocr_error))
                text.isBlank() -> sendMessage(getString(R.string.extra_ocr_empty))
                else -> {
                    val input = EditText(requireContext()).apply {
                        setText(text)
                        minLines = 4
                        gravity = android.view.Gravity.TOP
                    }
                    AlertDialog.Builder(requireContext()).setTitle(R.string.extra_ocr_review)
                        .setView(input)
                        .setNegativeButton(android.R.string.cancel, null)
                        .setPositiveButton(R.string.action_save) { _, _ ->
                            model.appendRecognizedText(input.text.toString())
                        }.show()
                }
            }
        }
    }

    private fun showVersionHistory(note: Note) {
        lifecycleScope.launch {
            val versions = withContext(Dispatchers.IO) { history.versions(note.id).filterNot { it.sameText(note) } }
            if (!isAdded || view == null) return@launch
            if (versions.isEmpty()) {
                AlertDialog.Builder(requireContext()).setMessage(R.string.extra_history_empty)
                    .setPositiveButton(android.R.string.ok, null).show()
                return@launch
            }
            val format = java.text.DateFormat.getDateTimeInstance()
            val labels = versions.map { version ->
                val preview = version.title.ifBlank { version.content.ifBlank { version.tasks.firstOrNull()?.content.orEmpty() } }
                format.format(java.util.Date(version.timestamp)) + "\n" + preview.take(70)
            }
            AlertDialog.Builder(requireContext()).setTitle(R.string.extra_history)
                .setItems(labels.toTypedArray()) { _, index ->
                    val version = versions[index]
                    val preview = if (version.isList) version.tasks.joinToString("\n") { it.content } else version.content
                    AlertDialog.Builder(requireContext()).setTitle(R.string.extra_history_restore)
                        .setMessage(version.title + "\n\n" + preview)
                        .setNegativeButton(android.R.string.cancel, null)
                        .setPositiveButton(R.string.extra_restore) { _, _ ->
                            lifecycleScope.launch(Dispatchers.IO) { history.save(note, force = true) }
                            model.restoreVersion(version)
                        }.show()
                }.show()
        }
    }

    private val requestMediaLauncher = registerForActivityResult(ChooseFilesContract) { uris ->
        if (uris.isEmpty()) return@registerForActivityResult

        val attachments = uris.map {
            requireContext().contentResolver.takePersistableUriPermission(it, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            Attachment.fromUri(requireContext(), it)
        }

        model.insertAttachments(*attachments.toTypedArray())
    }

    private val takePhotoLauncher = registerForActivityResult(TakePictureContract) { saved ->
        if (!saved) return@registerForActivityResult
        val uri = activityModel.tempPhotoUri ?: return@registerForActivityResult

        model.insertAttachments(Attachment.fromUri(requireContext(), uri))
        activityModel.tempPhotoUri = null
    }

    private val itemTouchHelper = ItemTouchHelper(object : ItemTouchHelper.SimpleCallback(UP or DOWN, 0) {
        override fun isLongPressDragEnabled() = false

        override fun isItemViewSwipeEnabled() = false

        override fun getSwipeThreshold(viewHolder: RecyclerView.ViewHolder) = 0.4F

        override fun getDragDirs(recyclerView: RecyclerView, viewHolder: RecyclerView.ViewHolder): Int =
            if (viewHolder is TaskViewHolder) UP or DOWN else 0

        override fun getMoveThreshold(viewHolder: RecyclerView.ViewHolder): Float =
            if (draggingGroup) 0f else super.getMoveThreshold(viewHolder)

        override fun chooseDropTarget(
            selected: RecyclerView.ViewHolder,
            dropTargets: MutableList<RecyclerView.ViewHolder>,
            curX: Int,
            curY: Int,
        ): RecyclerView.ViewHolder? =
            if (draggedHolder != null) null else super.chooseDropTarget(selected, dropTargets, curX, curY)

        override fun onChildDraw(
            c: Canvas, recyclerView: RecyclerView, viewHolder: RecyclerView.ViewHolder,
            dX: Float, dY: Float, actionState: Int, isCurrentlyActive: Boolean,
        ) {
            if (viewHolder === draggedHolder && actionState == ACTION_STATE_DRAG) {
                val location = IntArray(2)
                viewHolder.itemView.getLocationOnScreen(location)
                val layoutTop = location[1] - viewHolder.itemView.translationY
                val translation = TaskDragPolicy.dragTranslation(
                    dragStartTop, dragStartPointerY, dragPointerY, layoutTop
                )
                super.onChildDraw(c, recyclerView, viewHolder, 0f, translation, actionState, isCurrentlyActive)
            } else {
                super.onChildDraw(c, recyclerView, viewHolder, dX, dY, actionState, isCurrentlyActive)
            }
        }

        override fun interpolateOutOfBoundsScroll(
            recyclerView: RecyclerView, viewSize: Int, viewSizeOutOfBounds: Int,
            totalSize: Int, msSinceStartScroll: Long,
        ): Int = if (draggedHolder != null) 0 else super.interpolateOutOfBoundsScroll(
            recyclerView, viewSize, viewSizeOutOfBounds, totalSize, msSinceStartScroll
        )

        override fun onMoved(
            recyclerView: RecyclerView, viewHolder: RecyclerView.ViewHolder, fromPos: Int,
            target: RecyclerView.ViewHolder, toPos: Int, x: Int, y: Int,
        ) {
            if (draggedHolder == null) super.onMoved(recyclerView, viewHolder, fromPos, target, toPos, x, y)
        }

        override fun onSwiped(viewHolder: RecyclerView.ViewHolder, direction: Int) = Unit

        override fun onMove(
            recyclerView: RecyclerView,
            viewHolder: RecyclerView.ViewHolder,
            target: RecyclerView.ViewHolder,
        ): Boolean {
            if (draggingGroup) {
                val position = viewHolder.bindingAdapterPosition
                val neighbors = listOf(
                    tasksAdapter.adjacentVisibleTaskPosition(position, -1),
                    tasksAdapter.adjacentVisibleTaskPosition(position, 1),
                )
                if (target.bindingAdapterPosition !in neighbors) return false
            }
            val from = tasksAdapter.taskIndexAt(viewHolder.bindingAdapterPosition)
            val to = tasksAdapter.taskIndexAt(target.bindingAdapterPosition)
            if (tasksAdapter.tasks.getOrNull(from)?.isDone != tasksAdapter.tasks.getOrNull(to)?.isDone) return false
            val updated = TaskHierarchy.move(tasksAdapter.tasks, from, to)
            if (updated == tasksAdapter.tasks) return false
            tasksAdapter.submitList(updated)
            return true
        }
        override fun onSelectedChanged(viewHolder: RecyclerView.ViewHolder?, actionState: Int) {
            super.onSelectedChanged(viewHolder, actionState)

            (viewHolder as? TaskViewHolder)?.let { vh ->
                vh.taskBackgroundColor = backgroundColor
                vh.isBeingMoved = true
            }
        }

        override fun clearView(recyclerView: RecyclerView, viewHolder: RecyclerView.ViewHolder) {
            if (viewHolder !== draggedHolder) {
                super.clearView(recyclerView, viewHolder)
                (viewHolder as? TaskViewHolder)?.isBeingMoved = false
                return
            }
            val scroll = view?.findViewById<org.qosp.notes.ui.utils.views.DragLockedScrollView>(R.id.scroll_view)
            if (draggedHolder != null) {
                dragPointerActive = false
                scroll?.removeCallbacks(taskDragFrame)
                scroll?.setDragPointerListener(null)
            }
            val locationBeforeClear = IntArray(2)
            viewHolder.itemView.getLocationInWindow(locationBeforeClear)
            super.clearView(recyclerView, viewHolder)
            (viewHolder as? TaskViewHolder)?.let {
                if (it.isBeingMoved) it.isBeingMoved = false
            }
            if (!editorViewClosing && scroll != null) {
                val desiredY = locationBeforeClear[1]
                val taskId = draggedTaskId
                val session = dragSession
                if (draggingGroup) tasksAdapter.setCompactDrag(false)
                recyclerView.doOnPreDraw {
                    if (session == dragSession) {
                        val index = tasksAdapter.tasks.indexOfFirst { it.id == taskId }
                        val holder = recyclerView.findViewHolderForAdapterPosition(tasksAdapter.adapterPositionForTask(index))
                        scroll.alignDragAnchor(holder?.itemView, desiredY)
                        scroll.unlockDrag()
                        recyclerView.itemAnimator = dragAnimator
                        dragAnimator = null
                    }
                }
                scroll.postDelayed({
                    if (session == dragSession) {
                        scroll.unlockDrag()
                        if (dragAnimator != null) {
                            recyclerView.itemAnimator = dragAnimator
                            dragAnimator = null
                        }
                    }
                }, 500L)
                draggedTaskId = null
            }
            draggingGroup = false
            draggedHolder = null
            draggedTaskId = null
            if (!editorViewClosing) dragBefore?.let { recordTaskChange(it) }
            dragBefore = null
            model.updateTaskList(tasksAdapter.tasks)
        }
    })

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        groupsCollapsed = savedInstanceState?.getBoolean("groups_collapsed") ?: false
        sharedElementEnterTransition = MaterialContainerTransform().apply {
            drawingViewId = R.id.nav_host_fragment
            duration = 300L
            scrimColor = Color.TRANSPARENT

            requireContext().resolveAttribute(R.attr.colorBackground)?.let { setAllContainerColors(it) }
        }
        reenterTransition = MaterialSharedAxis(MaterialSharedAxis.Z, true).apply { duration = 300L }

        postponeEnterTransition()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putBoolean("groups_collapsed", groupsCollapsed)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        editorViewClosing = false
        super.onViewCreated(view, savedInstanceState)

        data = Data()
        isFirstLoad = true

        if (model.isNotInitialized) {
            model.initialize(
                noteId = args.noteId,
                newNoteTitle = args.newNoteTitle,
                newNoteContent = args.newNoteContent,
                newNoteAttachments = args.newNoteAttachments?.toList() ?: emptyList(),
                newNoteIsList = args.newNoteIsList,
                newNoteNotebookId = args.newNoteNotebookId.takeIf { it > 0L }
            )
        }

        setupAttachmentsRecycler()
        setupTasksRecycler()
        setupNoteFind()
        observeData()
        setupEditTexts()
        setupMarkdown()
        setupListeners()

        toolbar.setTitleTextColor(Color.TRANSPARENT)
        ViewCompat.setTransitionName(binding.root, args.transitionName)
        binding.scrollView.liftAppBarOnScroll(
            binding.layoutAppBar,
            requireContext().resources.getDimension(R.dimen.app_bar_elevation)
        )

        childFragmentManager.setFragmentResultListener(TaskMarkdownDialog.RESULT, viewLifecycleOwner) { _, bundle ->
            val id = bundle.getLong(TaskMarkdownDialog.TASK_ID)
            val position = tasksAdapter.tasks.indexOfFirst { it.id == id }
            val content = bundle.getString(TaskMarkdownDialog.CONTENT)
            if (position >= 0 && content != null) {
                updateTask(position, content = content)
                tasksAdapter.notifyTaskChanged(position)
            }
        }

        setFragmentResultListener(RECORD_CODE) { _, bundle ->
            val attachment = bundle.getParcelable<Attachment>(RECORDED_ATTACHMENT) ?: return@setFragmentResultListener
            model.insertAttachments(attachment)
        }

        setFragmentResultListener(MARKDOWN_DIALOG_RESULT) { _, bundle ->
            val markdown = bundle.getString(MARKDOWN_DIALOG_RESULT) ?: return@setFragmentResultListener
            binding.editTextContent.apply {
                if (selectedText?.isNotEmpty() == true) {
                    text?.replace(selectionStart, selectionEnd, "")
                }
                text?.insert(selectionStart, markdown)
            }
        }

        binding.fabChangeMode.setOnClickListener {
            updateEditMode(!model.inEditMode)
            if (model.inEditMode) requestFocusForFields(true) else view.hideKeyboard()
        }
    }

    @Deprecated("Deprecated in Java")
    override fun onCreateOptionsMenu(menu: Menu, inflater: MenuInflater) {
        inflater.inflate(R.menu.editor_top, menu)
        this.mainMenu = menu

        lifecycleScope.launch {
            model.data.first().note?.let { setupMenuItems(it, it.reminders.isNotEmpty()) }
        }
    }

    @Deprecated("Deprecated in Java")
    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        if (item.itemId == R.id.action_find_in_note) {
            openNoteFind()
            return true
        }
        data.note?.let { note ->
            when (item.itemId) {
                R.id.action_undo -> undoOrRedo(false)
                R.id.action_redo -> undoOrRedo(true)
                R.id.action_version_history -> showVersionHistory(note)
                R.id.action_draw -> showDrawingOptions(note)
                R.id.action_extract_text -> showPhotoTextOptions(note)
                R.id.action_convert_note -> {
                    if (note.isList) model.toTextNote() else model.toList()
                }

                R.id.action_archive_note -> {
                    if (note.isArchived) activityModel.unarchiveNotes(note) else activityModel.archiveNotes(note)
                    sendMessage(getString(R.string.indicator_archive_note))
                    activity?.onBackPressedDispatcher?.onBackPressed()
                }

                R.id.action_delete_note -> {
                    activityModel.deleteNotes(note)
                    sendMessage(getString(R.string.indicator_moved_note_to_bin))
                    activity?.onBackPressedDispatcher?.onBackPressed()
                }

                R.id.action_restore_note -> {
                    activityModel.restoreNotes(note)
                    activity?.onBackPressedDispatcher?.onBackPressed()
                }

                R.id.action_delete_permanently_note -> {
                    activityModel.deleteNotesPermanently(note)
                    sendMessage(getString(R.string.indicator_deleted_note_permanently))
                    activity?.onBackPressedDispatcher?.onBackPressed()
                }

                R.id.action_view_tags -> {
                    findNavController().navigateSafely(
                        EditorFragmentDirections.actionEditorToTags().setNoteId(note.id)
                    )
                }

                R.id.action_view_reminders -> {
                    showRemindersDialog(note)
                }

                R.id.action_pin_note -> {
                    activityModel.pinNotes(note)
                    // Refresh widgets to reflect pin state change
                    WidgetUpdateHelper.updateAllWidgets(requireContext())
                }

                R.id.action_change_mode -> {
                    updateEditMode(!model.inEditMode)
                    if (model.inEditMode) requestFocusForFields(true) else view?.hideKeyboard()
                    setupMenuItems(note, note.reminders.isNotEmpty())
                }

                R.id.action_hide_note -> {
                    if (note.isHidden) activityModel.showNotes(note) else activityModel.hideNotes(note)
                }

                R.id.action_do_not_sync -> {
                    if (note.isLocalOnly) activityModel.makeNotesSyncable(note) else activityModel.makeNotesLocal(note)
                }

                R.id.action_change_color -> {
                    showColorChangeDialog()
                }
                R.id.action_paper_style -> showPaperStyleDialog()

                R.id.action_export_markdown -> exportMarkdown(listOf(note))
                R.id.action_export_note -> {
                    activityModel.notesToBackup = setOf(note)
                    exportNotesLauncher.launch(null)
                }

                R.id.action_share -> {
                    shareNote(requireContext(), note)
                }

                R.id.action_attach_file -> {
                    requestMediaLauncher.launch(null)
                }

                R.id.action_take_photo -> {
                    lifecycleScope.launch {
                        runCatching {
                            takePhotoLauncher.launch(activityModel.createImageFile())
                        }.getOrElse { Log.e(TAG, "Cannot launch camera app", it) }
                    }
                }

                R.id.action_record_audio -> {
                    clearFragmentResult(RECORD_CODE)
                    RecordAudioDialog().show(parentFragmentManager, null)
                }

                R.id.action_enable_disable_markdown -> {
                    model.setMarkdownEnabled(!note.isMarkdownEnabled)
                }

                R.id.action_screen_always_on -> {
                    if (note.screenAlwaysOn) {
                        activityModel.disableScreenAlwaysOn(note)
                    } else {
                        activityModel.enableScreenAlwaysOn(note)
                    }
                    setupScreenAlwaysOn(!note.screenAlwaysOn)
                }

                R.id.action_auto_move_completed -> {
                    val enabled = !model.moveCheckedItems
                    model.changeMoveCheckedItems(enabled)
                    item.isChecked = enabled
                    if (enabled) updateTaskHierarchy(TaskHierarchy.moveCompletedToBottom(tasksAdapter.tasks), -1)
                    true
                }

                R.id.action_move_completed_bottom -> {
                    updateTaskHierarchy(TaskHierarchy.moveCompletedToBottom(tasksAdapter.tasks), -1)
                    true
                }

                R.id.action_uncheck_all_tasks -> {
                    uncheckAllTasks()
                    true
                }

                R.id.action_remove_all_checked_tasks -> {
                    removeAllCheckedTasks()
                    true
                }

                else -> false
            }
        }
        return super.onOptionsItemSelected(item)
    }

    override fun onPause() {
        data.note?.let { note -> lifecycleScope.launch(Dispatchers.IO) { history.save(note, force = true) } }
        model.selectedRange = with(binding.editTextContent) { selectionStart to selectionEnd }
        super.onPause()
    }

    override fun onDestroyView() {
        editorViewClosing = true
        dragPointerActive = false
        val root = view
        val scroll = root?.findViewById<org.qosp.notes.ui.utils.views.DragLockedScrollView>(R.id.scroll_view)
        val recycler = root?.findViewById<RecyclerView>(R.id.recycler_tasks)
        scroll?.removeCallbacks(taskDragFrame)
        scroll?.setDragPointerListener(null)
        if (dragAnimator != null) {
            recycler?.itemAnimator = dragAnimator
            dragAnimator = null
        }
        scroll?.unlockDrag()
        // Dismiss the snackbar which is shown for deleted notes
        snackbar?.dismiss()
        itemTouchHelper.attachToRecyclerView(null)
        attachmentsAdapter.listener = null
        tasksAdapter.listener = null
        setupScreenAlwaysOn(false)
        mainMenu = null
        super.onDestroyView()
    }

    private fun jumpToNextTaskOrAdd(fromPosition: Int) {
        val next = tasksAdapter.tasks.getOrNull(fromPosition + 1)
        if (next == null || next.content.isNotEmpty() || next.isDone) {
            addTask(fromPosition + 1)
            return
        }
        (binding.recyclerTasks.findViewHolderForAdapterPosition(tasksAdapter.adapterPositionForTask(fromPosition + 1)) as TaskViewHolder).requestFocus()
    }

    private fun setupTasksRecycler() {
        tasksAdapter = TasksAdapter(
            false,
            object : TaskRecyclerListener {
                override fun onDrag(viewHolder: TaskViewHolder, rawY: Float) {
                    dragSession++
                    binding.scrollView.unlockDrag()
                    dragBefore = tasksAdapter.tasks.toList()
                    val index = tasksAdapter.taskIndexAt(viewHolder.bindingAdapterPosition)
                    if (index !in tasksAdapter.tasks.indices) {
                        dragBefore = null
                        return
                    }
                    draggingGroup = tasksAdapter.tasks[index].depth == 0
                    draggedHolder = viewHolder
                    val scroll = binding.scrollView
                    val recycler = binding.recyclerTasks
                    val screenLocation = IntArray(2)
                    viewHolder.itemView.getLocationOnScreen(screenLocation)
                    dragStartTop = screenLocation[1].toFloat()
                    dragStartPointerY = rawY
                    dragPointerY = rawY
                    dragPointerActive = true
                    dragFrameTime = 0L
                    dragScrollRemainder = 0f
                    if (dragAnimator == null) dragAnimator = recycler.itemAnimator
                    recycler.itemAnimator = null
                    val desiredY = scroll.lockForDrag(viewHolder.itemView)
                    scroll.setDragPointerListener { y, action ->
                        dragPointerY = y
                        if (action == android.view.MotionEvent.ACTION_UP ||
                            action == android.view.MotionEvent.ACTION_CANCEL) {
                            dragPointerActive = false
                            scroll.removeCallbacks(taskDragFrame)
                        }
                    }
                    val taskId = tasksAdapter.tasks.getOrNull(index)?.id
                    draggedTaskId = taskId
                    val session = dragSession
                    if (draggingGroup) {
                        tasksAdapter.setCompactDrag(true)
                        recycler.doOnPreDraw {
                            if (session == dragSession && draggingGroup) {
                                val current = tasksAdapter.tasks.indexOfFirst { it.id == taskId }
                                val holder = recycler.findViewHolderForAdapterPosition(tasksAdapter.adapterPositionForTask(current))
                                scroll.alignDragAnchor(holder?.itemView, desiredY)
                            }
                        }
                    }
                    scroll.postOnAnimation(taskDragFrame)
                    itemTouchHelper.startDrag(viewHolder)
                }

                override fun onToggleAllGroups(viewHolder: TaskViewHolder) {
                    if (!model.inEditMode || dragBefore != null || tasksAdapter.tasks.none { it.depth > 0 }) return
                    var index = tasksAdapter.taskIndexAt(viewHolder.bindingAdapterPosition)
                    if (index !in tasksAdapter.tasks.indices) return
                    while (index > 0 && tasksAdapter.tasks[index].depth > 0) index--
                    val rootId = tasksAdapter.tasks[index].id
                    val scroll = binding.scrollView
                    val recycler = binding.recyclerTasks
                    val session = ++dragSession
                    scroll.unlockDrag()
                    val desiredY = scroll.lockForDrag(viewHolder.itemView)
                    groupsCollapsed = !groupsCollapsed
                    tasksAdapter.setGroupsCollapsed(groupsCollapsed)
                    recycler.doOnPreDraw {
                        if (session == dragSession) {
                            val rootIndex = tasksAdapter.tasks.indexOfFirst { it.id == rootId }
                            val holder = recycler.findViewHolderForAdapterPosition(tasksAdapter.adapterPositionForTask(rootIndex))
                            scroll.alignDragAnchor(holder?.itemView, desiredY)
                            scroll.unlockDrag()
                        }
                    }
                    scroll.postDelayed({ if (session == dragSession) scroll.unlockDrag() }, 500L)
                }

                override fun onTaskStatusChanged(position: Int, isDone: Boolean) {
                    updateTask(position = position, isDone = isDone)
                }

                override fun onTaskContentChanged(position: Int, content: String) {
                    updateTask(position = position, content = content)
                }

                override fun onTaskEditingFinished(position: Int, content: String) {
                    recognizeNumberedTask(position, content)
                }

                override fun onNext(position: Int) {
                    val content = tasksAdapter.tasks.getOrNull(position)?.content
                    if (content != null) recognizeNumberedTask(position, content)
                    jumpToNextTaskOrAdd(position)
                }

                override fun canIndent(position: Int) = TaskHierarchy.canIndent(tasksAdapter.tasks, position)

                override fun onIndentChanged(position: Int, indented: Boolean) {
                    updateTaskHierarchy(TaskHierarchy.setIndented(tasksAdapter.tasks, position, indented), position)
                }

                override fun onTaskColorChanged(position: Int, color: NoteColor) {
                    setTaskColor(position, color)
                }

                override fun onTaskFormatChanged(position: Int, marker: String) {
                    val task = tasksAdapter.tasks.getOrNull(position) ?: return
                    if (task.content.isBlank()) return
                    val text = task.content
                    val formatted = if (marker.isEmpty()) TaskMarkdown.clearFormatting(text) else TaskMarkdown.toggle(text, marker)
                    updateTask(position, content = formatted)
                    tasksAdapter.notifyTaskChanged(position)
                }

                override fun onTaskMarkdownEditor(position: Int) {
                    val task = tasksAdapter.tasks.getOrNull(position) ?: return
                    TaskMarkdownDialog.create(task.id, task.content).show(childFragmentManager, "task_markdown_editor")
                }

                override fun onDelete(position: Int) {
                    val before = tasksAdapter.tasks.toList()
                    val after = TaskHierarchy.remove(before, position)
                    if (before == after) return
                    updateTaskHierarchy(after, position)
                    Snackbar.make(binding.root, R.string.task_delete, Snackbar.LENGTH_LONG)
                        .setAction(R.string.editor_undo) {
                            if (tasksAdapter.tasks == after) updateTaskHierarchy(before, position)
                        }.show()
                }
            },
            markwon = markwon,
            markwonEditor = markwonEditor,
        )
        tasksAdapter.setGroupsCollapsed(groupsCollapsed)

        binding.recyclerTasks.apply {
            isVisible = true
            layoutManager = LinearLayoutManager(context, LinearLayoutManager.VERTICAL, false)
            itemAnimator = null
            adapter = tasksAdapter
            val indentGesture = TaskIndentGesture(
                enabled = { model.inEditMode && dragBefore == null },
                taskId = { holder ->
                    val index = tasksAdapter.taskIndexAt(holder.bindingAdapterPosition)
                    tasksAdapter.tasks.getOrNull(index)?.id
                },
                actionFor = ::taskSwipeAction,
                onAction = ::performTaskSwipe,
            )
            addItemDecoration(indentGesture)
            addOnItemTouchListener(indentGesture)
            itemTouchHelper.attachToRecyclerView(this)
        }
    }

    private fun setupAttachmentsRecycler() = with(binding) {
        // Create the adapter
        val listener = object : AttachmentRecyclerListener {
            override fun onItemClick(position: Int, viewBinding: LayoutAttachmentBinding) {
                val attachment = attachmentsAdapter.getItemAtPosition(position)

                if (data.openMediaInternally) {
                    startActivity(
                        Intent(requireContext(), MediaActivity::class.java).apply {
                            putExtra(MediaActivity.ATTACHMENT, attachment)
                        }
                    )
                } else {
                    Intent(Intent.ACTION_VIEW).apply {
                        data = attachment.uri(requireContext()) ?: return@apply
                        flags = Intent.FLAG_GRANT_READ_URI_PERMISSION
                        startActivity(this)
                    }
                }
            }

            override fun onLongClick(position: Int, viewBinding: LayoutAttachmentBinding): Boolean {
                if (data.note?.isDeleted == true) return false

                data.note?.id?.let { noteId ->
                    val attachment = attachmentsAdapter.getItemAtPosition(position)

                    BottomSheet.show(attachment.description, parentFragmentManager) {
                        action(R.string.attachments_edit_description, R.drawable.ic_pencil) {
                            EditAttachmentDialog.build(noteId, attachment.path).show(parentFragmentManager, null)
                        }
                        action(R.string.action_delete, R.drawable.ic_bin) {
                            model.deleteAttachment(attachment)
                        }
                        action(R.string.action_share, R.drawable.ic_share) {
                            shareAttachment(requireContext(), attachment)
                        }
                    }
                }
                return true
            }
        }

        attachmentsAdapter = AttachmentsAdapter(listener)
        // Configure the recycler view
        recyclerAttachments.apply {
            layoutManager = AttachmentsGridManager(requireContext())
            adapter = attachmentsAdapter
        }
    }

    private fun setMarkdownToolbarVisibility(note: Note? = data.note) = with(binding) {
        if (note == null) return@with

        containerBottomToolbar.isVisible = !isList && note.isMarkdownEnabled && model.inEditMode && contentHasFocus

        scrollView.updateLayoutParams<ConstraintLayout.LayoutParams> {
            val actionBarSize = requireContext().getDimensionAttribute(R.attr.actionBarSize) ?: 0
            bottomMargin = when {
                containerBottomToolbar.isVisible -> actionBarSize
                else -> 0
            }
        }
    }

    private fun setupEditTexts() = with(binding) {
        editTextTitle.apply {
            imeOptions = EditorInfo.IME_ACTION_NEXT
            setRawInputType(InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_CAP_SENTENCES)

            setOnEditorActionListener { _, actionId, _ ->
                when {
                    actionId == EditorInfo.IME_ACTION_NEXT && data.note?.isList == true -> {
                        jumpToNextTaskOrAdd(-1)
                        true
                    }

                    else -> false
                }
            }

            setOnFocusChangeListener { _, _ -> updateUndoRedoMenu() }
            doOnTextChanged { text, _, _, _ ->
                if (data.note == null) return@doOnTextChanged
                val value = text.toString()
                if (!applyingTitleHistory) titleHistory.record(lastTitle, value, "title")
                lastTitle = value
                updateUndoRedoMenu()
                model.setNoteTitle(value.trim())
            }
        }

        editTextContent.apply {
            enableUndoRedo(this@EditorFragment)
            setRawInputType(InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_CAP_SENTENCES)
            doOnTextChanged { text, _, _, _ ->
                // Only listen for meaningful changes, we do not care about empty text
                if (data.note == null) {
                    return@doOnTextChanged
                }

                model.setNoteContent(text.toString().trim())
            }
            setOnFocusChangeListener { _, hasFocus ->
                contentHasFocus = hasFocus
                updateUndoRedoMenu()
                setMarkdownToolbarVisibility()
            }


            addTextChangedListener(object : TextWatcher {
                var changedText = ""
                private val listRegex = Regex("^((\\s*)([\\-+*] +)).*")
                private val checkRegex = Regex("^((\\s*)[-+*] *\\[([ xX])] +).*")
                private val numListRegex = Regex("((\\s*)([1-9][0-9]*)[.] +).*")
                private val indentedLine = Regex("((\\s+)).*")

                override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}

                override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                    changedText = s?.substring(start, start + count).toString()
                }

                override fun afterTextChanged(s: Editable?) {
                    if (changedText.endsWith('\n')) {
                        val txt = text ?: return
                        val prevLine = txt.lines().getOrNull(currentLineIndex - 1) ?: return
                        when {
                            prevLine.matches(checkRegex) -> nextListLine(checkRegex, prevLine, txt, "- [ ] ")
                            prevLine.matches(listRegex) -> nextListLine(listRegex, prevLine, txt)
                            prevLine.matches(numListRegex) -> {
                                val nextNum = numListRegex.find(prevLine)?.groupValues?.get(3)?.toInt()?.inc() ?: 1
                                nextListLine(numListRegex, prevLine, txt, "$nextNum. ")
                            }

                            prevLine.matches(indentedLine) -> nextListLine(indentedLine, prevLine, txt)
                        }
                    }
                }

                private fun nextListLine(regex: Regex, line: String, text: Editable, suffix: String? = null) {
                    val groups = regex.find(line)?.groupValues
                    val matchedLine = groups?.getOrNull(1) ?: ""
                    if (matchedLine == line) {
                        text.delete(currentLineStartPos - line.length - 1, currentLineStartPos - 1)
                    } else {
                        val indent = groups?.getOrNull(2) ?: ""
                        text.insert(currentLineStartPos, "$indent${suffix ?: groups?.getOrNull(3) ?: ""}")
                    }
                }
            })

            setOnCanUndoRedoListener { _, _ -> updateUndoRedoMenu() }
        }

        // Used to clear focus and hide the keyboard when touching outside of the edit texts
        linearLayout.setOnFocusChangeListener { _, hasFocus ->
            if (hasFocus) root.hideKeyboard()
        }
    }

    private fun setupMenuItems(note: Note, hasReminders: Boolean) = mainMenu?.run {
        findItem(R.id.action_export_markdown)?.isVisible = !note.isDeleted
        findItem(R.id.action_version_history)?.isVisible = !note.isDeleted
        findItem(R.id.action_draw)?.isVisible = !note.isDeleted
        findItem(R.id.action_extract_text)?.isVisible = !note.isDeleted
        findItem(R.id.action_restore_note)?.isVisible = note.isDeleted
        findItem(R.id.action_delete_permanently_note)?.isVisible = note.isDeleted
        findItem(R.id.action_delete_note)?.isVisible = !note.isDeleted
        findItem(R.id.action_view_tags)?.isVisible = !note.isDeleted
        findItem(R.id.action_change_color)?.isVisible = !note.isDeleted
        findItem(R.id.action_paper_style)?.isVisible = !note.isDeleted
        findItem(R.id.action_attach_file)?.isVisible = !note.isDeleted
        findItem(R.id.action_record_audio)?.isVisible = !note.isDeleted
        findItem(R.id.action_take_photo)?.isVisible = !note.isDeleted
        findItem(R.id.action_convert_note)?.apply {
            title =
                if (note.isList) getString(R.string.action_convert_to_note) else getString(R.string.action_convert_to_list)
            isVisible = !note.isDeleted
        }

        findItem(R.id.action_change_mode)?.apply {
            // if view/edit mode FAB isn't displayed (user pref) show it in the top menu
            if (!data.showFabChangeMode) {
                setIcon(if (model.inEditMode) R.drawable.ic_show else R.drawable.ic_pencil)

                isVisible = !note.isDeleted && !hasNoteEmptyContent(note)
            }
        }

        findItem(R.id.action_pin_note)?.apply {
            setIcon(if (note.isPinned) R.drawable.ic_pin_filled else R.drawable.ic_pin)
            setTitle(if (note.isPinned) R.string.action_unpin else R.string.action_pin)
            isVisible = !note.isDeleted
        }

        findItem(R.id.action_view_reminders)?.apply {
            setIcon(if (hasReminders) R.drawable.ic_bell_filled else R.drawable.ic_bell)
            isVisible = !note.isDeleted
        }

        findItem(R.id.action_archive_note)?.apply {
            title = if (note.isArchived) getString(R.string.action_unarchive) else getString(R.string.action_archive)
            isVisible = !note.isDeleted
        }

        updateUndoRedoMenu()

        findItem(R.id.action_enable_disable_markdown)?.apply {
            isCheckable = true
            isChecked = note.isMarkdownEnabled
            title =
                if (note.isMarkdownEnabled) getString(R.string.action_disable_markdown) else getString(R.string.action_enable_markdown)
            isVisible = !note.isDeleted
        }

        findItem(R.id.action_hide_note)?.apply {
            isChecked = note.isHidden
            isVisible = !note.isDeleted
        }

        findItem(R.id.action_do_not_sync)?.apply {
            isChecked = note.isLocalOnly
            isVisible = !note.isDeleted
        }

        findItem(R.id.action_screen_always_on)?.apply {
            isChecked = note.screenAlwaysOn
            isVisible = !note.isDeleted
        }

        findItem(R.id.action_auto_move_completed)?.apply {
            isVisible = note.isList && !note.isDeleted
            isChecked = model.moveCheckedItems
        }
        findItem(R.id.action_move_completed_bottom)?.isVisible = note.isList && !note.isDeleted
        findItem(R.id.action_uncheck_all_tasks)?.apply {
            isVisible = note.isList && !note.isDeleted
        }

        findItem(R.id.action_remove_all_checked_tasks)?.apply {
            isVisible = note.isList && !note.isDeleted
        }
    }

    private fun observeData() = with(binding) {
        model.data.collect(viewLifecycleOwner) { data ->
            if (data.note == null && data.isInitialized) {
                closeEditor()
                return@collect
            }

            if (!data.isInitialized || data.note == null) return@collect

            this@EditorFragment.data = data

            val isConverted = data.note.isList != isList
            val isMarkdownEnabled = data.note.isMarkdownEnabled
            val (dateFormat, timeFormat) = data.dateTimeFormats
            val screenAlwaysOn = data.note.screenAlwaysOn

            isList = data.note.isList
            tasksAdapter.markdownEnabled = isMarkdownEnabled
            isNoteDeleted = data.note.isDeleted

            if (isMarkdownEnabled) {
                enableMarkdownTextWatcher()
            } else {
                disableMarkdownTextWatcher()
            }

            setupScreenAlwaysOn(screenAlwaysOn)

            // Update Title and Content only the first the since they are EditTexts
            if (isFirstLoad) {

                if (data.defaultEditorMode == DefaultEditorMode.EDIT) {
                    model.inEditMode = true
                }

                // apply font size preference
                if (data.editorFontSize != -1) { // is customised
                    val fontSizeFloat = data.editorFontSize.toFloat()

                    textViewTitlePreview.textSize = fontSizeFloat
                    textViewContentPreview.textSize = fontSizeFloat

                    editTextTitle.textSize = fontSizeFloat
                    editTextContent.textSize = fontSizeFloat

                    if (isList) {
                        tasksAdapter.setFontSize(fontSizeFloat)
                    }
                }

                lastTitle = data.note.title
                titleHistory.clear()
                taskHistory.clear()
                editTextTitle.withoutTextWatchers {
                    setText(data.note.title)
                }

                when {
                    isList -> tasksAdapter.submitList(data.note.taskList)
                    else -> {
                        viewLifecycleOwner.lifecycleScope.launchWhenResumed {
                            editTextContent.withOnlyTextWatcher<MarkwonEditorTextWatcher> {
                                setText(data.note.content)
                            }
                            val (selStart, selEnd) = model.selectedRange
                            if (selStart >= 0 && selEnd <= editTextContent.length()) {
                                editTextContent.setSelection(selStart, selEnd)
                            }
                        }
                    }
                }

                nextTaskId = data.note.taskList.maxOfOrNull { it.id }?.plus(1) ?: 0L
            }

            // We only want to update the task list when the user converts the note from text to list
            if (isConverted) {
                taskHistory.clear()

                if (data.editorFontSize != -1) {
                    tasksAdapter.setFontSize(data.editorFontSize.toFloat())
                }

                tasksAdapter.submitList(data.note.taskList, useDiff = false)
                editTextContent.withOnlyTextWatcher<MarkwonEditorTextWatcher> {
                    setText(data.note.content)
                }
            }
            recyclerTasks.isVisible = isList

            updateEditMode(note = data.note)

            // Must be called after updateEditMode since that method changes the visibility of the inputs
            if (isFirstLoad) requestFocusForFields()

            // Also set text of preview textviews
            textViewTitlePreview.text = data.note.title.ifEmpty { getString(R.string.indicator_untitled) }

            if (isMarkdownEnabled) {
                // Seems to be crashing often without wrapping it in a post { } call
                textViewContentPreview.post {
                    markwon.applyTo(textViewContentPreview, data.note.content) {
                        tableReplacement = { Code(getString(R.string.message_cannot_preview_table)) }
                        maximumTableColumns = 15
                    }
                }
            } else {
                textViewContentPreview.text = data.note.content
            }

            setupMenuItems(data.note, data.note.reminders.isNotEmpty())
            if (findBar.isVisible) {
                root.post { if (!editorViewClosing && findBar.isVisible) refreshNoteFind(false, false) }
            }

            // Update notebook indicator
            notebookView.setCompoundDrawablesRelativeWithIntrinsicBounds(
                requireContext().getDrawableCompat(R.drawable.ic_notebook),
                null,
                requireContext().getDrawableCompat(if (data.notebook == null) R.drawable.ic_add else R.drawable.ic_swap),
                null
            )
            notebookView.text = data.notebook?.name ?: getString(R.string.notebooks_unassigned)

            linearLayout.background = PaperDecoration.create(
                requireContext(), PaperStyleStore.get(requireContext(), data.note.id)
            )

            // Update fragment background colour
            data.note.color.resId(requireContext())?.let { resId ->
                backgroundColor = resId
                root.setBackgroundColor(resId)
                containerBottomToolbar.setBackgroundColor(resId)
                toolbar.setBackgroundColor(resId)
            }

            // Update date
            val offset = ZoneId.systemDefault().rules.getOffset(Instant.now())
            val creationDate = LocalDateTime.ofEpochSecond(data.note.creationDate, 0, offset)
            val modifiedDate = LocalDateTime.ofEpochSecond(data.note.modifiedDate, 0, offset)

            formatter =
                DateTimeFormatter.ofPattern("${getString(dateFormat.patternResource)}, ${getString(timeFormat.patternResource)}")

            textViewDate.isVisible = data.showDates
            if (formatter != null && data.showDates) {
                textViewDate.text =
                    getString(
                        R.string.indicator_note_date,
                        creationDate.format(formatter),
                        modifiedDate.format(formatter)
                    )
            }

            // We want to start the transition only when everything is loaded
            binding.root.doOnPreDraw {
                startPostponedEnterTransition()
            }

            if (isNoteDeleted) {
                snackbar = Snackbar.make(binding.root, "", Snackbar.LENGTH_INDEFINITE)
                    .setText(getString(R.string.indicator_deleted_note_cannot_be_edited))
                    .setAction(getString(R.string.action_restore)) { _ ->
                        activityModel.restoreNotes(data.note)
                        activity?.onBackPressedDispatcher?.onBackPressed()
                    }
                snackbar?.show()
                snackbar?.addCallback(object : BaseTransientBottomBar.BaseCallback<Snackbar>() {
                    override fun onShown(transientBottomBar: Snackbar?) {
                        super.onShown(transientBottomBar)
                        scrollView.apply {
                            setPadding(paddingLeft, paddingTop, paddingRight, snackbar?.view?.height ?: paddingBottom)
                        }
                    }
                })
            }

            // Update attachments
            attachmentsAdapter.submitList(data.note.attachments)

            // Update tags
            containerTags.removeAllViews()
            data.note.tags.forEach { tag ->
                containerTags.addView(
                    TextView(ContextThemeWrapper(requireContext(), R.style.TagChip)).apply {
                        text = "# ${tag.name}"
                    }
                )
            }

            isFirstLoad = false
        }
    }

    private fun setupListeners() = with(binding) {
        bottomToolbar.setOnMenuItemClickListener {

            val span = when (it.itemId) {
                R.id.action_insert_bold -> MarkdownSpan.BOLD
                R.id.action_insert_italics -> MarkdownSpan.ITALICS
                R.id.action_insert_strikethrough -> MarkdownSpan.STRIKETHROUGH
                R.id.action_insert_code -> MarkdownSpan.CODE
                R.id.action_insert_quote -> MarkdownSpan.QUOTE
                R.id.action_insert_heading -> MarkdownSpan.HEADING
                R.id.action_insert_highlight -> MarkdownSpan.HIGHLIGHT
                R.id.action_insert_link -> {
                    clearFragmentResult(MARKDOWN_DIALOG_RESULT)
                    InsertHyperlinkDialog
                        .build(editTextContent.selectedText ?: "")
                        .show(parentFragmentManager, null)
                    null
                }

                R.id.action_insert_image -> {
                    clearFragmentResult(MARKDOWN_DIALOG_RESULT)
                    InsertImageDialog
                        .build(editTextContent.selectedText ?: "")
                        .show(parentFragmentManager, null)
                    null
                }

                R.id.action_insert_table -> {
                    clearFragmentResult(MARKDOWN_DIALOG_RESULT)
                    InsertTableDialog().show(parentFragmentManager, null)
                    null
                }

                R.id.action_toggle_check_line -> {
                    editTextContent.toggleCheckmarkCurrentLine()
                    null
                }

                R.id.action_scroll_to_top -> {
                    scrollView.smoothScrollTo(0, 0)
                    editTextContent.setSelection(0)
                    null
                }

                R.id.action_scroll_to_bottom -> {
                    scrollView.smoothScrollTo(
                        0,
                        editTextContent.bottom + editTextContent.paddingBottom + editTextContent.marginBottom
                    )
                    editTextContent.setSelection(editTextContent.length())
                    null
                }

                R.id.action_undo -> {
                    editTextContent.undo()
                    null
                }

                R.id.action_redo -> {
                    editTextContent.redo()
                    null
                }

                else -> return@setOnMenuItemClickListener false
            }
            editTextContent.insertMarkdown(span ?: return@setOnMenuItemClickListener false)
            true
        }

        notebookView.setOnClickListener {
            data.note?.let { showMoveToNotebookDialog(it) }
        }

        actionAddTask.setOnClickListener {
            // Always add new tasks at the top (position 0)
            addTask(0)
        }
    }

    private fun setupMarkdown() {
        markwonTextWatcher = MarkwonEditorTextWatcher.withPreRender(
            markwonEditor, Executors.newCachedThreadPool(),
            binding.editTextContent
        )
    }

    private fun enableMarkdownTextWatcher() = with(binding) {
        if (markwonTextWatcher != null && !editTextContent.isMarkdownEnabled) {
            // TextWatcher is created and currently not attached to the EditText, we attach it
            editTextContent.addTextChangedListener(markwonTextWatcher)

            // Re-set text to notify the listener
            editTextContent.withOnlyTextWatcher<MarkwonEditorTextWatcher> {
                setText(text)
            }

            editTextContent.isMarkdownEnabled = true
            setMarkdownToolbarVisibility()
        }
    }

    private fun disableMarkdownTextWatcher() = with(binding) {
        if (markwonTextWatcher != null && editTextContent.isMarkdownEnabled) {
            // TextWatcher is created and currently attached to the EditText, we detach it
            editTextContent.removeTextChangedListener(markwonTextWatcher)
            val text = editTextContent.text.toString()

            editTextContent.text?.clearSpans()
            editTextContent.withoutTextWatchers {
                setText(text)
            }

            editTextContent.isMarkdownEnabled = false
            setMarkdownToolbarVisibility()
        }
    }

    private fun setupScreenAlwaysOn(enable: Boolean) {
        if (enable) {
            activity?.window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        } else {
            activity?.window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    override fun setupToolbar(): Unit = with(binding) {
        super.setupToolbar()
        val onBackPressedHandler = {
            if (findBar.isVisible) {
                closeNoteFind()
            } else {
                toolbar.setTitleTextColor(Color.TRANSPARENT)
                notebookView.isVisible = false
                closeEditor()
            }
        }

        toolbar.setNavigationOnClickListener { onBackPressedHandler() }
        activity?.onBackPressedDispatcher?.addCallback(viewLifecycleOwner) {
            onBackPressedHandler()
        }
    }

    private fun setupNoteFind() = with(binding) {
        findQuery.doOnTextChanged { _, _, _, _ ->
            if (findBar.isVisible && !editorViewClosing) refreshNoteFind(true, true)
        }
        findPrevious.setOnClickListener { stepNoteFind(-1) }
        findNext.setOnClickListener { stepNoteFind(1) }
        findClose.setOnClickListener { closeNoteFind() }
        findQuery.setOnEditorActionListener { _, action, _ ->
            if (action == EditorInfo.IME_ACTION_NEXT || action == EditorInfo.IME_ACTION_DONE) {
                stepNoteFind(1)
                true
            } else false
        }
    }

    private fun openNoteFind() = with(binding) {
        if (!findBar.isVisible) {
            findBar.isVisible = true
            if (isList) tasksAdapter.setFindExpanded(true, groupsCollapsed)
            refreshNoteFind(true, false)
        }
        findQuery.requestFocusAndKeyboard()
    }

    private fun closeNoteFind() = with(binding) {
        findBar.isVisible = false
        findQuery.hideKeyboard()
        findQuery.text?.clear()
        findQuery.clearFocus()
        findMatches = emptyList()
        findIndex = -1
        listOf(editTextTitle, textViewTitlePreview, editTextContent, textViewContentPreview).forEach {
            NoteFindHighlight.apply(it, "")
        }
        tasksAdapter.setFind("", -1, -1)
        tasksAdapter.setFindExpanded(false, groupsCollapsed)
    }

    private fun refreshNoteFind(reset: Boolean, move: Boolean) = with(binding) {
        if (!findBar.isVisible) return@with
        val query = findQuery.text.toString().trim()
        val title = editTextTitle.text.toString()
        val body = if (isList) "" else if (model.inEditMode) editTextContent.text.toString()
            else textViewContentPreview.text.toString()
        findMatches = NoteFind.matches(query, title, body, if (isList) tasksAdapter.tasks.map { it.content } else emptyList())
        findIndex = if (findMatches.isEmpty()) -1 else if (reset) 0 else findIndex.coerceIn(0, findMatches.lastIndex)
        val match = findMatches.getOrNull(findIndex)
        findCount.text = getString(R.string.find_count, findIndex + 1, findMatches.size)
        findPrevious.isEnabled = findMatches.isNotEmpty()
        findNext.isEnabled = findMatches.isNotEmpty()
        val titleOccurrence = if (match?.field == NoteFind.Field.TITLE) match.occurrence else -1
        val bodyOccurrence = if (match?.field == NoteFind.Field.BODY) match.occurrence else -1
        NoteFindHighlight.apply(editTextTitle, query, titleOccurrence)
        NoteFindHighlight.apply(textViewTitlePreview, if (title.isBlank()) "" else query, titleOccurrence)
        NoteFindHighlight.apply(editTextContent, query, bodyOccurrence)
        NoteFindHighlight.apply(textViewContentPreview, query, bodyOccurrence)
        tasksAdapter.setFind(query, if (match?.field == NoteFind.Field.TASK) match.taskIndex else -1,
            if (match?.field == NoteFind.Field.TASK) match.occurrence else -1)
        if (move && match != null) scrollToNoteFind(match)
    }

    private fun stepNoteFind(direction: Int) {
        if (findMatches.isEmpty()) return
        findIndex = (findIndex + direction + findMatches.size) % findMatches.size
        refreshNoteFind(false, true)
    }

    private fun scrollToNoteFind(match: NoteFind.Match) {
        val scroll = binding.scrollView
        scroll.post {
            if (editorViewClosing || view == null || !binding.findBar.isVisible || findMatches.getOrNull(findIndex) != match) return@post
            val target = when (match.field) {
                NoteFind.Field.TITLE -> if (model.inEditMode) binding.editTextTitle else binding.textViewTitlePreview
                NoteFind.Field.BODY -> if (model.inEditMode) binding.editTextContent else binding.textViewContentPreview
                NoteFind.Field.TASK -> {
                    val position = tasksAdapter.adapterPositionForTask(match.taskIndex)
                    (binding.recyclerTasks.findViewHolderForAdapterPosition(position) as? TaskViewHolder)?.findTextView()
                }
            } ?: return@post
            val location = IntArray(2)
            val viewport = IntArray(2)
            target.getLocationInWindow(location)
            scroll.getLocationInWindow(viewport)
            val range = NoteFind.ranges(target.text.toString(), binding.findQuery.text.toString().trim()).getOrNull(match.occurrence)
            val layout = target.layout
            val lineTop = if (range != null && layout != null && range.start <= target.length())
                layout.getLineTop(layout.getLineForOffset(range.start)) + target.totalPaddingTop - target.scrollY else 0
            scroll.smoothScrollTo(0, (scroll.scrollY + location[1] - viewport[1] + lineTop - scroll.height / 3).coerceAtLeast(0))
        }
    }

    /** Return to the previous screen, or the notes list for a directly opened editor. */
    private fun closeEditor() {
        if (!isAdded || view == null || editorViewClosing) return
        val nav = findNavController()
        if (nav.currentDestination?.id != R.id.fragment_editor) return
        if (nav.previousBackStackEntry != null && nav.popBackStack()) return
        nav.navigate(
            R.id.fragment_main, null,
            NavOptions.Builder()
                .setPopUpTo(R.id.fragment_editor, true)
                .setLaunchSingleTop(true)
                .build()
        )
    }

    private fun addTask(position: Int = 0) {
        val before = tasksAdapter.tasks.toList()
        val previous = tasksAdapter.tasks.getOrNull(position - 1)
        val next = tasksAdapter.tasks.getOrNull(position)
        val depth = when {
            previous == null -> 0
            next != null && next.depth > previous.depth -> next.depth
            else -> previous.depth
        }
        tasksAdapter.tasks.add(position, NoteTask(nextTaskId, "", false).atDepth(depth))
        tasksAdapter.refreshRows()

        binding.recyclerTasks.doOnNextLayout {
            (binding.recyclerTasks.findViewHolderForAdapterPosition(tasksAdapter.adapterPositionForTask(position)) as TaskViewHolder).requestFocus()
        }

        nextTaskId += 1
        recordTaskChange(before)
        model.updateTaskList(tasksAdapter.tasks)
    }

    private fun recognizeNumberedTask(position: Int, content: String) {
        val tasks = tasksAdapter.tasks
        val task = tasks.getOrNull(position) ?: return
        if (task.content != content) return
        val parsed = ListTextParser.parseItem(content)?.takeIf { it.numbered } ?: return
        var updated: List<NoteTask> = tasks.toList()
        while (updated[position].depth < parsed.numberDepth && TaskHierarchy.canIndent(updated, position)) {
            updated = TaskHierarchy.setIndented(updated, position, true)
        }
        val result = updated.toMutableList()
        result[position] = result[position].copy(content = parsed.text, isDone = task.isDone || parsed.done)
        updateTaskHierarchy(result, position)
    }

    private fun setTaskColor(position: Int, color: NoteColor) {
        val task = tasksAdapter.tasks.getOrNull(position) ?: return
        val before = tasksAdapter.tasks.toList()
        val updated = before.toMutableList()
        updated[position] = task.copy(color = color)
        tasksAdapter.submitList(updated)
        recordTaskChange(before)
        model.updateTaskList(updated)
    }

    private fun taskSwipeAction(id: Long, direction: TaskSwipeDirection): TaskSwipeAction? {
        val index = tasksAdapter.tasks.indexOfFirst { it.id == id }
        val task = tasksAdapter.tasks.getOrNull(index) ?: return null
        if (direction == TaskSwipeDirection.RIGHT) {
            return TaskSwipePolicy.right(task.depth, TaskHierarchy.canIndent(tasksAdapter.tasks, index))
        }
        return when (data.leftSwipeAction) {
            LeftSwipeAction.CONTEXTUAL -> TaskSwipePolicy.contextualLeft(task.depth)
            LeftSwipeAction.MENU -> TaskSwipeAction.MENU
            LeftSwipeAction.TOGGLE -> TaskSwipeAction.TOGGLE
            LeftSwipeAction.OUTDENT -> TaskSwipeAction.OUTDENT.takeIf { task.depth > 0 }
            LeftSwipeAction.COLOR -> TaskSwipeAction.COLOR
            LeftSwipeAction.MOVE_UP -> TaskSwipeAction.MOVE_UP
            LeftSwipeAction.DELETE -> TaskSwipeAction.DELETE
            LeftSwipeAction.NONE -> null
        }
    }

    private fun performTaskSwipe(id: Long, action: TaskSwipeAction) {
        if (!model.inEditMode) return
        val position = tasksAdapter.tasks.indexOfFirst { it.id == id }
        val task = tasksAdapter.tasks.getOrNull(position) ?: return
        when (action) {
            TaskSwipeAction.INDENT, TaskSwipeAction.OUTDENT -> {
                updateTaskHierarchy(TaskHierarchy.setIndented(tasksAdapter.tasks, position, action == TaskSwipeAction.INDENT), position)
            }
            TaskSwipeAction.DELETE -> {
                val before = tasksAdapter.tasks.toList()
                val after = TaskHierarchy.remove(before, position)
                updateTaskHierarchy(after, position)
                Snackbar.make(binding.root, R.string.task_delete, Snackbar.LENGTH_LONG)
                    .setAction(R.string.editor_undo) {
                        if (tasksAdapter.tasks == after) updateTaskHierarchy(before, position)
                    }.show()
            }
            TaskSwipeAction.TOGGLE -> {
                updateTask(position, isDone = !task.isDone)
                if (tasksAdapter.tasks.getOrNull(position)?.id == id) tasksAdapter.notifyTaskChanged(position)
            }
            TaskSwipeAction.COLOR -> showTaskColorPicker(position)
            TaskSwipeAction.MOVE_UP -> {
                val previous = (position - 1 downTo 0).firstOrNull { tasksAdapter.tasks[it].depth <= task.depth }
                val updated = if (previous != null && tasksAdapter.tasks[previous].depth == task.depth)
                    TaskHierarchy.move(tasksAdapter.tasks, position, previous) else tasksAdapter.tasks
                updateTaskHierarchy(updated, position)
            }
            TaskSwipeAction.MENU -> {
                val recycler = binding.recyclerTasks
                recycler.post {
                    if (!recycler.isAttachedToWindow || !model.inEditMode) return@post
                    val current = tasksAdapter.tasks.indexOfFirst { it.id == id }
                    val holder = recycler.findViewHolderForAdapterPosition(tasksAdapter.adapterPositionForTask(current)) as? TaskViewHolder
                    if (holder != null && holder.bindingAdapterPosition != RecyclerView.NO_POSITION &&
                        tasksAdapter.taskIndexAt(holder.bindingAdapterPosition) == current) holder.showOptions()
                }
            }
        }
    }

    private fun showTaskColorPicker(position: Int) {
        if (position !in tasksAdapter.tasks.indices) return
        AlertDialog.Builder(requireContext()).setTitle(R.string.task_color)
            .setItems(NoteColor.entries.map { it.name }.toTypedArray()) { _, index ->
                setTaskColor(position, NoteColor.entries[index])
            }.show()
    }

    private fun updateTaskHierarchy(updated: List<NoteTask>, position: Int) {
        if (updated == tasksAdapter.tasks) {
            if (position in tasksAdapter.tasks.indices) tasksAdapter.notifyTaskChanged(position)
            return
        }
        val before = tasksAdapter.tasks.toList()
        binding.scrollView.findFocus()?.clearFocus()
        tasksAdapter.submitList(updated)
        recordTaskChange(before)
        model.updateTaskList(updated)
    }

    private fun updateTask(position: Int, content: String? = null, isDone: Boolean? = null) {
        val tasks = tasksAdapter.tasks
        val oldTask = tasks.getOrNull(position) ?: return
        val before = tasks.toList()

        if (isDone != null) {
            var updated = TaskHierarchy.setCompleted(before, position, isDone)
            if (content != null) {
                updated = updated.toMutableList().apply { this[position] = this[position].copy(content = content) }
            }
            if (updated != before && model.moveCheckedItems) {
                val sorted = TaskHierarchy.moveCompletedToBottom(updated)
                if (sorted != updated) binding.scrollView.findFocus()?.clearFocus()
                updated = sorted
            }
            if (updated != before) {
                tasksAdapter.submitList(updated)
                recordTaskChange(before)
                model.updateTaskList(updated)
            }
            return
        }

        if (content == null || content == oldTask.content) return
        tasks[position] = oldTask.copy(content = content)
        tasksAdapter.refreshRows(notify = false)
        recordTaskChange(before, "task:" + oldTask.id)
        model.updateTaskList(tasks)
    }

    private fun recordTaskChange(before: List<NoteTask>, group: String? = null) {
        taskHistory.record(before, tasksAdapter.tasks.toList(), group)
        updateUndoRedoMenu()
    }

    private fun updateUndoRedoMenu() {
        if (editorViewClosing) return
        val menu = mainMenu ?: return
        val editing = model.inEditMode && !isNoteDeleted
        val titleFocused = binding.editTextTitle.hasFocus()
        val canUndo = when {
            titleFocused -> titleHistory.canUndo
            isList -> taskHistory.canUndo
            else -> binding.editTextContent.canUndo()
        }
        val canRedo = when {
            titleFocused -> titleHistory.canRedo
            isList -> taskHistory.canRedo
            else -> binding.editTextContent.canRedo()
        }
        menu.findItem(R.id.action_undo)?.apply { isVisible = editing; isEnabled = canUndo }
        menu.findItem(R.id.action_redo)?.apply { isVisible = editing; isEnabled = canRedo }
    }

    private fun undoOrRedo(redo: Boolean) {
        if (binding.editTextTitle.hasFocus()) {
            val value = (if (redo) titleHistory.redo() else titleHistory.undo()) ?: return
            applyingTitleHistory = true
            binding.editTextTitle.setText(value)
            binding.editTextTitle.setSelection(value.length)
            applyingTitleHistory = false
        } else if (isList) {
            val value = (if (redo) taskHistory.redo() else taskHistory.undo()) ?: return
            binding.scrollView.findFocus()?.clearFocus()
            tasksAdapter.submitList(value)
            model.updateTaskList(value)
        } else {
            if (redo) binding.editTextContent.redo() else binding.editTextContent.undo()
        }
        updateUndoRedoMenu()
    }

    private fun showPaperStyleDialog() {
        val noteId = data.note?.id ?: return
        val context = requireContext()
        val flags = intArrayOf(PaperStyleStore.GRID, PaperStyleStore.RINGS, PaperStyleStore.STICKY)
        var style = PaperStyleStore.get(context, noteId)
        val checked = BooleanArray(flags.size) { style and flags[it] != 0 }
        BaseDialog.build(context) {
            setTitle(getString(R.string.paper_style_title))
            setMultiChoiceItems(
                arrayOf(getString(R.string.paper_style_grid), getString(R.string.paper_style_rings),
                    getString(R.string.paper_style_sticky)),
                checked
            ) { _, which, enabled ->
                style = if (enabled) style or flags[which] else style and flags[which].inv()
                PaperStyleStore.set(context, noteId, style)
                binding.linearLayout.background = PaperDecoration.create(context, style)
            }
            setPositiveButton(getString(R.string.action_done)) { _, _ -> }
        }.show()
    }

    private fun showColorChangeDialog() {
        val selected = NoteColor.entries.indexOf(data.note?.color).coerceAtLeast(0)
        val dialog = BaseDialog.build(requireContext()) {
            setTitle(getString(R.string.action_change_color))
            setSingleChoiceItems(
                NoteColor.entries.map { it.localizedName }.toTypedArray(),
                selected
            ) { _, which ->
                model.setColor(NoteColor.entries[which])
            }
            setPositiveButton(getString(R.string.action_done)) { _, _ -> }
        }

        dialog.show()
    }

    private fun showRemindersDialog(note: Note) {
        BottomSheet.show(getString(R.string.reminders), parentFragmentManager) {
            data.note?.reminders?.forEach { reminder ->
                val offset = ZoneId.systemDefault().rules.getOffset(Instant.now())
                val reminderDate = LocalDateTime.ofEpochSecond(reminder.date, 0, offset)

                action(reminder.name + " (${reminderDate.format(formatter)})", R.drawable.ic_bell) {
                    checkSchedulePermission {
                        EditReminderDialog.build(note.id, reminder).show(parentFragmentManager, null)
                    }
                }
            }
            action(R.string.action_new_reminder, R.drawable.ic_add) {
                checkSchedulePermission {
                    EditReminderDialog.build(note.id, null).show(parentFragmentManager, null)
                }
            }
        }
    }

    private fun checkSchedulePermission(onPermissionGranted: () -> Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val alarmManager = context?.getSystemService(AlarmManager::class.java)
            if (alarmManager?.canScheduleExactAlarms() != true) {
                val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                    data = Uri.fromParts("package", context?.packageName, null)
                }
                context?.startActivity(intent)
                return
            }
        }
        onPermissionGranted()
    }

    /** Gives the focus to the note body if it is empty */
    private fun requestFocusForFields(forceFocus: Boolean = false) = with(binding) {
        if (data.note?.isEmpty() == true || forceFocus) {
            editTextContent.requestFocusAndKeyboard()
        }
    }

    private fun updateEditMode(inEditMode: Boolean = model.inEditMode, note: Note? = data.note) = with(binding) {
        // If the note is empty the fragment should open in edit mode by default
        val noteHasEmptyContent = hasNoteEmptyContent(note)

        model.inEditMode = (inEditMode || noteHasEmptyContent) && !isNoteDeleted
        tasksAdapter.editingEnabled = model.inEditMode
        updateUndoRedoMenu()

        textViewTitlePreview.isVisible = !model.inEditMode
        editTextTitle.isVisible = model.inEditMode

        actionAddTask.isVisible = isList && model.inEditMode
        recyclerTasks.doOnPreDraw {
            for (pos in 0 until tasksAdapter.itemCount) {
                (recyclerTasks.findViewHolderForAdapterPosition(pos) as? TaskViewHolder)?.isEnabled = model.inEditMode
            }
        }

        textViewContentPreview.isVisible = !model.inEditMode && !isList
        editTextContent.isVisible = model.inEditMode && !isList

        val shouldDisplayFAB = data.showFabChangeMode && !isNoteDeleted && !noteHasEmptyContent
        when {
            fabChangeMode.isVisible == shouldDisplayFAB -> { /* FAB is already like it should be, no reason to animate */
            }

            fabChangeMode.isVisible && !shouldDisplayFAB -> fabChangeMode.hide()
            else -> fabChangeMode.show()
        }

        fabChangeMode.setImageResource(if (model.inEditMode) R.drawable.ic_show else R.drawable.ic_pencil)
        setMarkdownToolbarVisibility(note)
    }

    private fun hasNoteEmptyContent(note: Note? = data.note): Boolean {
        return note?.content?.isBlank() == true || (note?.isList == true && note.taskList.isEmpty())
    }

    private fun uncheckAllTasks() {
        binding.scrollView.findFocus()?.clearFocus()
        val before = tasksAdapter.tasks.toList()
        val updatedTasks = before.map { task ->
            task.copy(isDone = false)
        }
        tasksAdapter.submitList(updatedTasks)
        recordTaskChange(before)

        model.updateTaskList(updatedTasks)
    }

    private fun removeAllCheckedTasks() {
        binding.scrollView.findFocus()?.clearFocus()
        val before = tasksAdapter.tasks.toList()
        var updatedTasks: List<NoteTask> = before
        for (position in updatedTasks.indices.reversed()) {
            if (updatedTasks[position].isDone) updatedTasks = TaskHierarchy.remove(updatedTasks, position)
        }
        tasksAdapter.submitList(updatedTasks)
        recordTaskChange(before)

        model.updateTaskList(updatedTasks)
    }

    private val NoteColor.localizedName
        get() = getString(
            when (this) {
                NoteColor.Default -> R.string.default_string
                NoteColor.Red -> R.string.preferences_color_scheme_red
                NoteColor.Orange -> R.string.preferences_color_scheme_orange
                NoteColor.Yellow -> R.string.preferences_color_scheme_yellow
                NoteColor.Green -> R.string.preferences_color_scheme_green
                NoteColor.Teal -> R.string.preferences_color_scheme_teal
                NoteColor.Cyan -> R.string.preferences_color_scheme_cyan
                NoteColor.Blue -> R.string.preferences_color_scheme_blue
                NoteColor.Purple -> R.string.preferences_color_scheme_purple
                NoteColor.Pink -> R.string.preferences_color_scheme_pink
                NoteColor.Brown -> R.string.preferences_color_scheme_brown
                NoteColor.Gray -> R.string.preferences_color_scheme_gray
            }
        )

    companion object {
        const val MARKDOWN_DIALOG_RESULT = "MARKDOWN_DIALOG_RESULT"
    }
}
