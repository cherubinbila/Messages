package org.fossify.messages.activities

import android.content.Intent
import android.os.Bundle
import org.fossify.commons.extensions.beGoneIf
import org.fossify.commons.extensions.beVisibleIf
import org.fossify.commons.extensions.formatDateOrTime
import org.fossify.commons.extensions.getProperTextColor
import org.fossify.commons.extensions.viewBinding
import org.fossify.commons.helpers.NavigationIcon
import org.fossify.commons.helpers.ensureBackgroundThread
import org.fossify.messages.R
import org.fossify.messages.adapters.SearchResultsAdapter
import org.fossify.messages.databinding.ActivityStarredMessagesBinding
import org.fossify.messages.helpers.SEARCHED_MESSAGE_ID
import org.fossify.messages.helpers.SEARCHED_MESSAGE_IS_MMS
import org.fossify.messages.helpers.StarredMessage
import org.fossify.messages.helpers.THREAD_ID
import org.fossify.messages.helpers.THREAD_TITLE
import org.fossify.messages.helpers.forgetDeletedStarredMessages
import org.fossify.messages.helpers.getStarredMessages
import org.fossify.messages.models.SearchResult

/** The starred messages of every conversation; touching one opens it in its conversation. */
class StarredMessagesActivity : SimpleActivity() {
    private val binding by viewBinding(ActivityStarredMessagesBinding::inflate)
    private var starredMessages: List<StarredMessage> = emptyList()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(binding.root)
        setupEdgeToEdge(padBottomImeAndSystem = listOf(binding.starredList))
        setupMaterialScrollListener(
            scrollingView = binding.starredList,
            topAppBar = binding.starredAppbar
        )
    }

    override fun onResume() {
        super.onResume()
        setupTopAppBar(binding.starredAppbar, NavigationIcon.Arrow)
        loadStarredMessages()
    }

    private fun loadStarredMessages() {
        ensureBackgroundThread {
            forgetDeletedStarredMessages()
            val messages = getStarredMessages()
            runOnUiThread {
                starredMessages = messages
                showStarredMessages()
            }
        }
    }

    private fun showStarredMessages() {
        val results = starredMessages.mapTo(ArrayList()) { message ->
            val body = if (message.isReceived) message.body else getString(R.string.sent_by_me, message.body)
            SearchResult(
                messageId = message.id,
                title = message.title,
                snippet = body,
                date = (message.date * MILLIS_PER_SECOND).formatDateOrTime(
                    context = this,
                    hideTimeOnOtherDays = true,
                    showCurrentYear = true
                ),
                threadId = message.threadId,
                photoUri = message.photoUri
            )
        }

        val adapter = binding.starredList.adapter as? SearchResultsAdapter
        if (adapter == null) {
            binding.starredList.adapter = SearchResultsAdapter(this, results, binding.starredList, "") { result ->
                openStarredMessage(result as SearchResult)
            }
        } else {
            adapter.updateItems(results)
        }

        binding.starredFastscroller.beGoneIf(results.isEmpty())
        binding.starredPlaceholder.beVisibleIf(results.isEmpty())
        binding.starredPlaceholder.setTextColor(getProperTextColor())
    }

    private fun openStarredMessage(result: SearchResult) {
        val message = starredMessages.firstOrNull {
            it.id == result.messageId && it.threadId == result.threadId
        } ?: return

        Intent(this, ThreadActivity::class.java).apply {
            putExtra(THREAD_ID, message.threadId)
            putExtra(THREAD_TITLE, message.title)
            putExtra(SEARCHED_MESSAGE_ID, message.id)
            putExtra(SEARCHED_MESSAGE_IS_MMS, message.isMms)
            startActivity(this)
        }
    }

    companion object {
        private const val MILLIS_PER_SECOND = 1000L
    }
}
