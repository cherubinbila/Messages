package org.fossify.messages.activities

import android.os.Handler
import android.os.Looper
import android.view.View
import android.view.inputmethod.EditorInfo
import androidx.core.widget.doAfterTextChanged
import org.fossify.commons.extensions.applyColorFilter
import org.fossify.commons.extensions.beGone
import org.fossify.commons.extensions.beVisible
import org.fossify.commons.extensions.beVisibleIf
import org.fossify.commons.extensions.getProperBackgroundColor
import org.fossify.commons.extensions.getProperPrimaryColor
import org.fossify.commons.extensions.getProperTextColor
import org.fossify.commons.extensions.hideKeyboard
import org.fossify.commons.extensions.showKeyboard
import org.fossify.commons.helpers.ensureBackgroundThread
import org.fossify.messages.R
import org.fossify.messages.databinding.LayoutThreadSearchBarBinding
import org.fossify.messages.models.ThreadSearchHit
import org.fossify.messages.helpers.SearchTextMatcher

/**
 * The search bar of a conversation. It takes the place of the toolbar, finds the query in the
 * whole conversation and steps through the results, from the newest to the oldest.
 */
class ThreadSearchBar(
    private val activity: SimpleActivity,
    private val binding: LayoutThreadSearchBarBinding,
    private val toolbar: View,
    private val search: (query: String) -> List<ThreadSearchHit>,
    private val onHighlightChanged: (normalizedQuery: String, currentHit: ThreadSearchHit?) -> Unit,
    private val onHitSelected: (hit: ThreadSearchHit) -> Unit,
) {
    private val handler = Handler(Looper.getMainLooper())
    private var hits: List<ThreadSearchHit> = emptyList()
    private var position = -1
    private var searchedQuery = ""
    private var highlightedQuery = ""

    val isOpen get() = binding.threadSearchBar.visibility == View.VISIBLE

    init {
        binding.apply {
            threadSearchClose.setOnClickListener { close() }
            threadSearchOlder.setOnClickListener { selectHit(position + 1) }
            threadSearchNewer.setOnClickListener { selectHit(position - 1) }
            threadSearchQuery.doAfterTextChanged {
                handler.removeCallbacksAndMessages(null)
                handler.postDelayed({ runSearch(it?.toString().orEmpty()) }, SEARCH_DELAY_MS)
            }
            threadSearchQuery.setOnEditorActionListener { _, actionId, _ ->
                if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                    handler.removeCallbacksAndMessages(null)
                    runSearch(threadSearchQuery.text.toString())
                    activity.hideKeyboard()
                    true
                } else {
                    false
                }
            }
        }
    }

    fun open() {
        binding.apply {
            val textColor = activity.getProperTextColor()
            val backgroundColor = activity.getProperBackgroundColor()
            threadSearchBar.setBackgroundColor(backgroundColor)
            threadSearchCount.setTextColor(textColor)
            arrayOf(threadSearchClose, threadSearchOlder, threadSearchNewer).forEach {
                it.applyColorFilter(textColor)
            }
            threadSearchQuery.setColors(textColor, activity.getProperPrimaryColor(), backgroundColor)

            toolbar.beGone()
            threadSearchBar.beVisible()
            threadSearchQuery.setText("")
            activity.showKeyboard(threadSearchQuery)
        }
        showResults()
    }

    fun close() {
        handler.removeCallbacksAndMessages(null)
        activity.hideKeyboard()
        binding.threadSearchBar.beGone()
        toolbar.beVisible()
        hits = emptyList()
        position = -1
        searchedQuery = ""
        highlightedQuery = ""
        onHighlightChanged("", null)
    }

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
        binding.apply {
            val hasQuery = SearchTextMatcher.normalizeQuery(searchedQuery).isNotEmpty()
            threadSearchCount.beVisibleIf(hasQuery)
            threadSearchCount.text = if (hits.isEmpty()) {
                activity.getString(R.string.no_search_results)
            } else {
                activity.getString(R.string.search_result_position, position + 1, hits.size)
            }

            setEnabled(threadSearchOlder, position + 1 < hits.size)
            setEnabled(threadSearchNewer, position > 0)
        }
        onHighlightChanged(highlightedQuery, hits.getOrNull(position))
    }

    private fun setEnabled(view: View, isEnabled: Boolean) {
        view.isEnabled = isEnabled
        view.alpha = if (isEnabled) 1f else DISABLED_ALPHA
    }

    companion object {
        private const val SEARCH_DELAY_MS = 300L
        private const val DISABLED_ALPHA = 0.4f
    }
}
