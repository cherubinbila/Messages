package org.fossify.messages.helpers

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SearchTextMatcherTest {
    private fun matches(text: String, query: String): List<String> {
        val normalized = SearchTextMatcher.normalizeQuery(query)
        return SearchTextMatcher.findMatches(text, normalized).map { (start, end) -> text.substring(start, end) }
    }

    @Test
    fun ignoresCaseAndAccents() {
        assertEquals(listOf("École"), matches("L'École est fermée", "ecole"))
        assertEquals(listOf("fermée"), matches("L'École est fermée", "FERMEE"))
        assertEquals(listOf("Noël", "noel"), matches("Noël, joyeux noel", "noël"))
        assertEquals(listOf("ça"), matches("ça va ?", "ca"))
    }

    @Test
    fun keepsOriginalRangesAroundEmoji() {
        assertEquals(listOf("Été"), matches("😀 Été 2026", "ete"))
        assertEquals(listOf("2026"), matches("😀 Été 2026", "2026"))
    }

    @Test
    fun handlesEmptyAndMissingQueries() {
        assertEquals(emptyList<String>(), matches("Bonjour", "   "))
        assertEquals(emptyList<String>(), matches("Bonjour", "salut"))
        assertTrue(SearchTextMatcher.contains("Rendez-vous à 18h", SearchTextMatcher.normalizeQuery("a 18H")))
        assertFalse(SearchTextMatcher.contains("Bonjour", ""))
    }

    @Test
    fun findsEveryOccurrence() {
        assertEquals(listOf("ok", "OK", "Ok"), matches("ok OK Ok", "ok"))
        assertEquals(listOf("aa", "aa"), matches("aaaa", "aa"))
    }
}
