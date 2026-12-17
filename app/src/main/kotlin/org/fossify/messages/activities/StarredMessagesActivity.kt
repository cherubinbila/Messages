package org.fossify.messages.activities

import android.content.Intent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import org.fossify.commons.extensions.formatDateOrTime
import org.fossify.commons.helpers.ensureBackgroundThread
import org.fossify.messages.R
import org.fossify.messages.helpers.SEARCHED_MESSAGE_ID
import org.fossify.messages.helpers.SEARCHED_MESSAGE_IS_MMS
import org.fossify.messages.helpers.StarredMessage
import org.fossify.messages.helpers.THREAD_ID
import org.fossify.messages.helpers.THREAD_TITLE
import org.fossify.messages.helpers.forgetDeletedStarredMessages
import org.fossify.messages.helpers.getStarredMessages
import org.fossify.messages.ui.setMessagesContent
import org.fossify.messages.ui.settings.SettingAvatar
import org.fossify.messages.ui.settings.SettingItem
import org.fossify.messages.ui.settings.SettingsPageScreen
import org.fossify.messages.ui.settings.SettingsSection

/** The starred messages of every conversation, drawn with Compose; touching one opens it in place. */
class StarredMessagesActivity : SimpleActivity() {
    private var starredMessages by mutableStateOf<List<StarredMessage>?>(null)

    override fun onResume() {
        super.onResume()
        loadStarredMessages()
        setMessagesContent {
            val messages = starredMessages
            SettingsPageScreen(
                title = getString(R.string.starred_messages),
                sections = messages?.let(::buildSections).orEmpty(),
                highlightId = null,
                onBack = ::finish,
                emptyText = if (messages?.isEmpty() == true) getString(R.string.no_starred_messages) else null,
            )
        }
    }

    private fun loadStarredMessages() {
        ensureBackgroundThread {
            forgetDeletedStarredMessages()
            // From a conversation's details, only that conversation's favorites
            val threadId = intent.getLongExtra(THREAD_ID, 0L)
            val messages = getStarredMessages().filter { threadId == 0L || it.threadId == threadId }
            runOnUiThread { starredMessages = messages }
        }
    }

    private fun buildSections(messages: List<StarredMessage>): List<SettingsSection> {
        val items = messages.mapIndexed { index, message ->
            val body = if (message.isReceived) message.body else getString(R.string.sent_by_me, message.body)
            SettingItem(
                id = index,
                title = message.title,
                hint = body,
                value = (message.date * MILLIS_PER_SECOND).formatDateOrTime(
                    context = this,
                    hideTimeOnOtherDays = true,
                    showCurrentYear = true
                ),
                avatar = SettingAvatar(message.title, message.photoUri),
            ) { openStarredMessage(message) }
        }
        return if (items.isEmpty()) emptyList() else listOf(SettingsSection(null, items))
    }

    private fun openStarredMessage(message: StarredMessage) {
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
