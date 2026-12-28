package org.qosp.notes.ui.common

import java.text.BreakIterator
import java.util.Locale

internal object NoteSummary {
    fun firstSentence(text: String, locale: Locale): String {
        val cleaned = text.replace('\uFFFC', ' ').trim()
        if (cleaned.isEmpty()) return ""
        val firstParagraph = cleaned.lineSequence().firstOrNull { it.isNotBlank() }?.trim().orEmpty()
        val sentences = BreakIterator.getSentenceInstance(locale)
        sentences.setText(firstParagraph)
        val end = sentences.next()
        val sentence = if (end == BreakIterator.DONE) firstParagraph else firstParagraph.substring(0, end)
        return sentence.trim().replace(Regex("\\s+"), " ").take(240).trimEnd()
    }
}
