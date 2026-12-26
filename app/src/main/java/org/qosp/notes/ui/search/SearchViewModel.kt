package org.qosp.notes.ui.search

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import org.qosp.notes.data.model.Note
import org.qosp.notes.data.model.Tag
import org.qosp.notes.data.repo.NoteRepository
import org.qosp.notes.data.repo.NotebookRepository
import org.qosp.notes.data.sync.core.BackendProvider
import org.qosp.notes.preferences.PreferenceRepository
import org.qosp.notes.preferences.SortMethod
import org.qosp.notes.ui.common.AbstractNotesViewModel

class SearchViewModel(
    noteRepository: NoteRepository,
    notebookRepository: NotebookRepository,
    preferenceRepository: PreferenceRepository,
    backendProvider: BackendProvider,
) : AbstractNotesViewModel(preferenceRepository, backendProvider) {
    private val searchKeyData = MutableStateFlow("")
    val filters = MutableStateFlow(NoteFilters())
    var availableTags: List<Tag> = emptyList()
        private set
    var isFirstLoad = true

    override val provideNotes = { sortMethod: SortMethod ->
        combine(
            notebookRepository.getAll().distinctUntilChanged(),
            searchKeyData.debounce(300),
            filters,
            noteRepository.getAll(sortMethod),
        ) { notebooks, query, filter, notes ->
            availableTags = notes.flatMap { it.tags }.distinctBy { it.id }.sortedBy { it.name.lowercase() }
            val key = query.trim()
            if (key.isEmpty() && !filter.active) emptyList()
            else notes.filter { note ->
                fun String.matches() = contains(key, ignoreCase = true)
                filter.matches(note) && (key.isEmpty() ||
                    (if (note.isList) note.taskList.any { it.content.matches() } else note.content.matches()) ||
                    note.title.matches() || note.attachments.any { it.description.matches() } ||
                    note.tags.any { it.name.matches() } ||
                    notebooks.any { it.name.matches() && it.id == note.notebookId })
            }
        }
    }

    fun setSearchQuery(query: String) { searchKeyData.value = query }
}
