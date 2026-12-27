package org.qosp.notes.ui.widget

import org.qosp.notes.data.model.Note

internal object WidgetNoteOrder {
    fun visibleNotes(notes: List<Note>): List<Note> = notes
        .filterNot { it.isDeleted || it.isArchived || it.isHidden }
        .sortedWith(compareByDescending<Note> { it.isPinned }
            .thenByDescending { it.modifiedDate }
            .thenByDescending { it.id })
}
