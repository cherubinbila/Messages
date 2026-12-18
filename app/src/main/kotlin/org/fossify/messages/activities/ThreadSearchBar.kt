package org.fossify.messages.activities

import android.os.Handler
import android.os.Looper
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import org.fossify.commons.extensions.hideKeyboard
import org.fossify.commons.helpers.ensureBackgroundThread
import org.fossify.messages.R
import org.fossify.messages.helpers.SearchTextMatcher
import org.fossify.messages.models.ThreadSearchHit

/**
 * The search of a conversation, shown in place of its top bar (see ThreadTopBar). It finds the
 * query in the whole conversation and steps through the results, from the newest to the oldest.
 */
class ThreadSearchBar(
    private val activity: SimpleActivity,
    private val search: (query: String) -> List<ThreadSearchHit>,
    private val onHighlightChanged: (normalizedQuery: String, currentHit: ThreadSearchHit?) -> Unit,
    private val onHitSelected: (hit: ThreadSearchHit) -> Unit,
) {
    private val handler = Handler(Looper.getMainLooper())
    private var hits: List<ThreadSearchHit> = emptyList()
    private var position = -1
    private var searchedQuery = ""
    private var highlightedQuery = ""

    var isOpen by mutableStateOf(false)
        private set
    var query by mutableStateOf("")
        private set

    /** "2/5", or that nothing was found; null before anything is searched. */
    var resultText by mutableStateOf<String?>(null)
        private set
    var canGoOlder by mutableStateOf(false)
        private set

    /** Whether the last search found something, so the bar shows where we are and the arrows. */
    var hasHits by mutableStateOf(false)
        private set
    var canGoNewer by mutableStateOf(false)
        private set

    fun open() {
        query = ""
        isOpen = true
        showResults()
    }

    fun close() {
        handler.removeCallbacksAndMessages(null)
        activity.hideKeyboard()
        isOpen = false
        hits = emptyList()
        position = -1
        searchedQuery = ""
        highlightedQuery = ""
        resultText = null
        onHighlightChanged("", null)
    }

    fun onQueryChange(newQuery: String) {
        query = newQuery
        handler.removeCallbacksAndMessages(null)
        handler.postDelayed({ runSearch(newQuery) }, SEARCH_DELAY_MS)
    }

    /** The search key of the keyboard: searches at once and puts the keyboard away. */
    fun searchNow() {
        handler.removeCallbacksAndMessages(null)
        runSearch(query)
        activity.hideKeyboard()
    }

    fun older() = selectHit(position + 1)

    fun newer() = selectHit(position - 1)

    private fun runSearch(query: String) {
        searchedQuery = query
        val normalizedQuery = SearchTextMatcher.normalizeQuery(query)
        if (normalizedQuery.isEmpty()) {
            hits = emptyList()
            position = -1
            highlightedQuery = ""
            showResults()
            return
        }

        ensureBackgroundThread {
            val newHits = search(query)
            activity.runOnUiThread {
                // a newer query or a closed bar makes this result obsolete
                if (query != searchedQuery || !isOpen) return@runOnUiThread
                hits = newHits
                highlightedQuery = normalizedQuery
                if (hits.isEmpty()) {
                    position = -1
                    showResults()
                } else {
                    selectHit(0)
                }
            }
        }
    }

    private fun selectHit(index: Int) {
        if (index !in hits.indices) return
        position = index
        showResults()
        onHitSelected(hits[index])
    }

    private fun showResults() {
        val hasQuery = SearchTextMatcher.normalizeQuery(searchedQuery).isNotEmpty()
        resultText = when {
            !hasQuery -> null
            hits.isEmpty() -> activity.getString(R.string.no_search_results)
            else -> activity.getString(R.string.search_result_position, position + 1, hits.size)
        }
        hasHits = hits.isNotEmpty()
        canGoOlder = position + 1 < hits.size
        canGoNewer = position > 0
        onHighlightChanged(highlightedQuery, hits.getOrNull(position))
    }

    companion object {
        private const val SEARCH_DELAY_MS = 300L
    }
}
