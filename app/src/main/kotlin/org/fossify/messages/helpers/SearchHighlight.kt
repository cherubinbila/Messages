package org.fossify.messages.helpers

import android.graphics.Color
import android.text.Spannable
import android.text.Spanned
import android.text.style.BackgroundColorSpan
import android.text.style.ForegroundColorSpan
import org.fossify.messages.models.Message

/** Highlights a search in the messages of a conversation, like the find bar of a browser. */
class SearchHighlight {
    private var normalizedQuery = ""
    private var currentHit: Pair<Long, Boolean>? = null

    /** Sets the query, folded for matching, and the result shown; returns whether they changed. */
    fun update(normalizedQuery: String, currentHit: Pair<Long, Boolean>?): Boolean {
        if (normalizedQuery == this.normalizedQuery && currentHit == this.currentHit) return false
        this.normalizedQuery = normalizedQuery
        this.currentHit = currentHit
        return true
    }

    /** Marks the matches in [text], the shown body of [message]: in orange for the result shown. */
    fun apply(text: Spannable, message: Message): Spannable {
        if (normalizedQuery.isEmpty()) return text

        val color = if (currentHit == (message.id to message.isMMS)) CURRENT_MATCH_COLOR else MATCH_COLOR
        SearchTextMatcher.findMatches(message.body, normalizedQuery).forEach { (start, end) ->
            text.setSpan(BackgroundColorSpan(color), start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            // dark text stays readable on the highlight, whatever the bubble color
            text.setSpan(ForegroundColorSpan(Color.BLACK), start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        }
        return text
    }

    companion object {
        private const val MATCH_COLOR = 0xFFFFE082.toInt()
        private const val CURRENT_MATCH_COLOR = 0xFFFF9632.toInt()
    }
}
