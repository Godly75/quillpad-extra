package org.qosp.notes

import java.util.Locale
import org.junit.Assert.*
import org.junit.Test
import org.qosp.notes.ui.common.NoteSummary

class NoteSummaryTest {
    @Test fun takesFirstSentenceAndSkipsBlankLines() {
        assertEquals("First sentence.", NoteSummary.firstSentence("\nFirst sentence. Second sentence.", Locale.ENGLISH))
        assertEquals("Eerste zin!", NoteSummary.firstSentence("Eerste zin! Tweede zin.", Locale.forLanguageTag("nl")))
    }

    @Test fun handlesEmptyAndUnpunctuatedNotes() {
        assertEquals("", NoteSummary.firstSentence("  ", Locale.ENGLISH))
        assertEquals("Shopping list", NoteSummary.firstSentence("Shopping list", Locale.ENGLISH))
        assertTrue(NoteSummary.firstSentence("a".repeat(500), Locale.ENGLISH).length <= 240)
    }
}
