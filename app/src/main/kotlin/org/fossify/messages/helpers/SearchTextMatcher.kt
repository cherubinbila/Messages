package org.fossify.messages.helpers

import java.text.Normalizer
import java.util.Locale

/**
 * Finds a search query in message text, ignoring case and accents, so that "ecole" finds
 * "École". Matches are given as ranges of the original text, ready to be highlighted.
 */
object SearchTextMatcher {
    private const val ASCII_LIMIT = 128

    /** [text] folded for search, with where each folded char comes from in [text]. */
    private class Folded(val text: String, val starts: IntArray, val ends: IntArray)

    /** The query as the matcher compares it, or an empty string when there is nothing to find. */
    fun normalizeQuery(query: String): String = fold(query.trim()).text

    fun contains(text: String, normalizedQuery: String): Boolean {
        return normalizedQuery.isNotEmpty() && fold(text).text.contains(normalizedQuery)
    }

    /** The ranges of [text], end exclusive, where [normalizedQuery] appears. */
    fun findMatches(text: String, normalizedQuery: String): List<Pair<Int, Int>> {
        if (normalizedQuery.isEmpty()) return emptyList()

        val folded = fold(text)
        val matches = ArrayList<Pair<Int, Int>>()
        var from = folded.text.indexOf(normalizedQuery)
        while (from != -1) {
            val last = from + normalizedQuery.length - 1
            matches.add(folded.starts[from] to folded.ends[last])
            from = folded.text.indexOf(normalizedQuery, last + 1)
        }
        return matches
    }

    private fun fold(text: String): Folded {
        val builder = StringBuilder(text.length)
        val starts = ArrayList<Int>(text.length)
        val ends = ArrayList<Int>(text.length)
        var index = 0
        while (index < text.length) {
            val codePoint = text.codePointAt(index)
            val next = index + Character.charCount(codePoint)
            val folded = foldCodePoint(codePoint)
            for (char in folded) {
                builder.append(char)
                starts.add(index)
                ends.add(next)
            }
            index = next
        }
        return Folded(builder.toString(), starts.toIntArray(), ends.toIntArray())
    }

    private fun foldCodePoint(codePoint: Int): String {
        if (codePoint < ASCII_LIMIT) {
            return Character.toLowerCase(codePoint.toChar()).toString()
        }

        val decomposed = Normalizer.normalize(String(Character.toChars(codePoint)), Normalizer.Form.NFD)
        val withoutAccents = decomposed.filter { Character.getType(it) != Character.NON_SPACING_MARK.toInt() }
        return withoutAccents.lowercase(Locale.ROOT)
    }
}
