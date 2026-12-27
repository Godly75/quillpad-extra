package org.qosp.notes.components.keep

import org.qosp.notes.data.model.Note

/** Matches only unchanged imports. Ambiguous or edited notes are left alone. */
internal object KeepImportMatcher {
    /** Used only for older imports that recorded the fingerprint without a note ID. */
    fun legacyIdentityMatches(imported: KeepNote, existing: Note): Boolean {
        val source = imported.note
        if (existing.isDeleted || existing.creationDate != source.creationDate ||
            existing.modifiedDate != source.modifiedDate || existing.title != source.title ||
            existing.isList != source.isList) return false
        fun plain(s: String) = s.replace("**", "").replace("_", "").replace("~~", "")
        if (plain(existing.content) != plain(source.content)) return false
        return existing.taskList.map { plain(it.content) to it.isDone } ==
            source.taskList.map { plain(it.content) to it.isDone }
    }

    fun matches(imported: KeepNote, existing: Note): Boolean {
        val original = imported.note
        if (existing.isDeleted || existing.isHidden || existing.isLocalOnly ||
            existing.notebookId != null || existing.reminders.isNotEmpty() ||
            existing.screenAlwaysOn || existing.isCompactPreview || !existing.isMarkdownEnabled) return false
        if (existing.title != original.title || existing.content != original.content ||
            existing.isList != original.isList || existing.creationDate != original.creationDate ||
            existing.modifiedDate != original.modifiedDate || existing.isPinned != original.isPinned ||
            existing.isArchived != original.isArchived || existing.color != original.color) return false
        fun tasks(note: Note) = note.taskList.map { Triple(it.content, it.isDone, it.depth) }
        if (tasks(existing) != tasks(original)) return false
        if (existing.tags.map { it.name }.toSet() != imported.labels.toSet()) return false
        val expectedFiles = imported.attachments.map { it.path.replace('\\', '/').substringAfterLast('/') }.sorted()
        val actualFiles = existing.attachments.map { it.description }.sorted()
        return expectedFiles == actualFiles
    }
}
