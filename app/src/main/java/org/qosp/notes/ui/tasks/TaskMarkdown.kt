package org.qosp.notes.ui.tasks

/** Toggles formatting around the complete item while preserving its underlying Markdown. */
object TaskMarkdown {
    fun toggle(text: String, marker: String): String {
        if (text.isBlank()) return text
        if (marker == "_" && text.length >= 2 && text.startsWith("*") && text.endsWith("*") &&
            !text.startsWith("**") && !text.endsWith("**")
        ) return text.removeSurrounding("*")
        val alreadyWrapped = text.length >= marker.length * 2 &&
            text.startsWith(marker) && text.endsWith(marker) &&
            (marker != "*" || !text.startsWith("**") && !text.endsWith("**"))
        return if (alreadyWrapped) text.removeSurrounding(marker) else marker + text + marker
    }
}
