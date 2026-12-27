package org.qosp.notes.ui.editor.history

/** Keeps immutable editor snapshots and groups consecutive typing changes. */
class EditHistory<T>(private val limit: Int = 100) {
    private data class Entry<T>(val before: T, val after: T, val group: String?, val time: Long)

    private val entries = mutableListOf<Entry<T>>()
    private var cursor = 0
    private var canMerge = false

    val canUndo: Boolean get() = cursor > 0
    val canRedo: Boolean get() = cursor < entries.size

    fun record(before: T, after: T, group: String? = null, time: Long = System.currentTimeMillis()) {
        if (before == after) return
        if (canRedo) entries.subList(cursor, entries.size).clear()
        val previous = entries.lastOrNull()
        if (canMerge && group != null && previous?.group == group && previous.after == before &&
            time - previous.time in 0..750
        ) {
            entries[entries.lastIndex] = previous.copy(after = after, time = time)
        } else {
            entries.add(Entry(before, after, group, time))
            if (entries.size > limit.coerceAtLeast(1)) entries.removeAt(0)
        }
        cursor = entries.size
        canMerge = group != null
    }

    fun undo(): T? {
        if (!canUndo) return null
        canMerge = false
        return entries[--cursor].before
    }

    fun redo(): T? {
        if (!canRedo) return null
        canMerge = false
        return entries[cursor++].after
    }

    fun clear() {
        entries.clear()
        cursor = 0
        canMerge = false
    }
}
