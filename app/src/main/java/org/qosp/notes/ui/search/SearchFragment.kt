package org.qosp.notes.ui.search

import android.os.Bundle
import android.view.View
import android.view.MenuItem
import androidx.appcompat.app.AlertDialog
import org.qosp.notes.data.model.NoteColor
import androidx.appcompat.widget.Toolbar
import androidx.core.widget.doAfterTextChanged
import androidx.navigation.fragment.FragmentNavigatorExtras
import androidx.navigation.fragment.findNavController
import androidx.navigation.fragment.navArgs
import androidx.recyclerview.widget.RecyclerView
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout
import org.koin.androidx.viewmodel.ext.android.viewModel
import org.qosp.notes.R
import org.qosp.notes.data.model.Note
import org.qosp.notes.databinding.FragmentSearchBinding
import org.qosp.notes.databinding.LayoutNoteBinding
import org.qosp.notes.ui.common.AbstractNotesFragment
import org.qosp.notes.ui.utils.navigateSafely
import org.qosp.notes.ui.utils.requestFocusAndKeyboard
import org.qosp.notes.ui.utils.viewBinding

class SearchFragment : AbstractNotesFragment(resId = R.layout.fragment_search) {
    private val binding by viewBinding(FragmentSearchBinding::bind)
    private val args: SearchFragmentArgs by navArgs()

    override val currentDestinationId: Int = R.id.fragment_search
    override val model: SearchViewModel by viewModel()

    override val isSelectionEnabled = false
    override val hasMenu: Boolean = false

    override val recyclerView: RecyclerView
        get() = binding.recyclerSearch
    override val swipeRefreshLayout: SwipeRefreshLayout
        get() = binding.layoutSwipeRefresh
    override val emptyIndicator: View
        get() = binding.indicatorNotesEmpty
    override val toolbar: Toolbar
        get() = binding.toolbar

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        recyclerAdapter.searchMode = true
        binding.toolbar.menu.add(R.string.extra_filters).apply {
            setIcon(android.R.drawable.ic_menu_preferences)
            setShowAsAction(MenuItem.SHOW_AS_ACTION_ALWAYS)
        }
        binding.toolbar.setOnMenuItemClickListener {
            showFilterMenu()
            true
        }

        binding.editTextSearch.doAfterTextChanged { text ->
            model.setSearchQuery(text.toString())
        }

        when {
            !model.isFirstLoad -> return
            args.searchQuery.isNotEmpty() -> {
                binding.editTextSearch.setText(args.searchQuery)
                binding.editTextSearch.requestFocusAndMoveCaret()
            }
            binding.editTextSearch.text?.isEmpty() == true -> {
                binding.editTextSearch.requestFocusAndKeyboard()
            }
        }

        model.isFirstLoad = false
    }

    private fun showFilterMenu() {
        val filter = model.filters.value
        val categories = arrayOf(
            getString(R.string.extra_color) + ": " + (filter.color?.name ?: getString(R.string.extra_any)),
            getString(R.string.extra_label) + ": " + (model.availableTags.find { it.id == filter.tagId }?.name ?: getString(R.string.extra_any)),
            getString(R.string.extra_reminder) + ": " + when (filter.reminder) {
                ReminderFilter.ANY -> getString(R.string.extra_any)
                ReminderFilter.WITH -> getString(R.string.extra_with_reminder)
                ReminderFilter.WITHOUT -> getString(R.string.extra_without_reminder)
            },
            getString(R.string.extra_type) + ": " + when (filter.type) {
                NoteTypeFilter.ANY -> getString(R.string.extra_any)
                NoteTypeFilter.TEXT -> getString(R.string.extra_text)
                NoteTypeFilter.CHECKLIST -> getString(R.string.extra_checklist)
                NoteTypeFilter.WITH_IMAGE -> getString(R.string.extra_with_image)
            },
            getString(R.string.extra_clear_filters),
        )
        AlertDialog.Builder(requireContext()).setTitle(R.string.extra_filters)
            .setItems(categories) { _, index ->
                when (index) {
                    0 -> chooseFilter(R.string.extra_color, listOf(getString(R.string.extra_any)) + NoteColor.entries.map { it.name }) { choice ->
                        model.filters.value = filter.copy(color = NoteColor.entries.getOrNull(choice - 1))
                    }
                    1 -> {
                        val tags = model.availableTags
                        chooseFilter(R.string.extra_label, listOf(getString(R.string.extra_any)) + tags.map { it.name }) { choice ->
                            model.filters.value = filter.copy(tagId = tags.getOrNull(choice - 1)?.id)
                        }
                    }
                    2 -> chooseFilter(R.string.extra_reminder, listOf(getString(R.string.extra_any), getString(R.string.extra_with_reminder), getString(R.string.extra_without_reminder))) { choice ->
                        model.filters.value = filter.copy(reminder = ReminderFilter.entries[choice])
                    }
                    3 -> chooseFilter(R.string.extra_type, listOf(getString(R.string.extra_any), getString(R.string.extra_text), getString(R.string.extra_checklist), getString(R.string.extra_with_image))) { choice ->
                        model.filters.value = filter.copy(type = NoteTypeFilter.entries[choice])
                    }
                    4 -> model.filters.value = NoteFilters()
                }
            }.show()
    }

    private fun chooseFilter(title: Int, choices: List<String>, onChosen: (Int) -> Unit) {
        AlertDialog.Builder(requireContext()).setTitle(title)
            .setItems(choices.toTypedArray()) { _, index -> onChosen(index) }.show()
    }

    override fun onNoteClick(noteId: Long, position: Int, viewBinding: LayoutNoteBinding) {
        applyNavToEditorAnimation(position)
        findNavController().navigateSafely(
            SearchFragmentDirections.actionSearchToEditor("editor_$noteId").setNoteId(noteId),
            FragmentNavigatorExtras(viewBinding.root to "editor_$noteId")
        )
    }

    override fun onNoteLongClick(noteId: Long, position: Int, viewBinding: LayoutNoteBinding): Boolean {
        showMenuForNote(position, isSelectionEnabled = false)
        return true
    }

    override fun onNotesChanged(notes: List<Note>) {
        binding.indicatorTextView.text =
            if (notes.isEmpty() && binding.editTextSearch.text?.isNotEmpty() == true) getString(R.string.indicator_no_results_found)
            else getString(R.string.indicator_search_empty)

        if (binding.editTextSearch.text?.isNotEmpty() == true || model.filters.value.active)
            recyclerAdapter.submitList(notes)
        else
            recyclerAdapter.submitList(listOf())
    }
}
