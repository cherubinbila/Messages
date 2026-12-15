package org.fossify.messages.activities

import android.os.Bundle
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import org.fossify.messages.dialogs.ConfirmationDialog
import org.fossify.messages.dialogs.RadioGroupDialog
import org.fossify.commons.extensions.getMyContactsCursor
import org.fossify.commons.extensions.getTimeFormat
import org.fossify.commons.extensions.toast
import org.fossify.commons.helpers.ensureBackgroundThread
import org.fossify.commons.models.RadioItem
import org.fossify.messages.R
import org.fossify.messages.extensions.config
import org.fossify.messages.extensions.deleteSpamMessage
import org.fossify.messages.extensions.emptySpamFolder
import org.fossify.messages.extensions.getNameFromAddress
import org.fossify.messages.extensions.restoreSpamMessage
import org.fossify.messages.extensions.spamMessagesDB
import org.fossify.messages.models.Events
import org.fossify.messages.models.SpamMessage
import org.fossify.messages.ui.setMessagesContent
import org.fossify.messages.ui.settings.PageMenu
import org.fossify.messages.ui.settings.SettingAvatar
import org.fossify.messages.ui.settings.SettingItem
import org.fossify.messages.ui.settings.SettingsPageScreen
import org.fossify.messages.ui.settings.SettingsSection
import org.greenrobot.eventbus.EventBus
import org.greenrobot.eventbus.Subscribe
import org.greenrobot.eventbus.ThreadMode
import org.joda.time.DateTime

/**
 * The spam folder, drawn with Compose: each message with its sender, why it was held back and
 * when; a tap gives it back or deletes it, and the menu empties the folder.
 */
class SpamActivity : SimpleActivity() {
    private class SpamListItem(val message: SpamMessage, val senderName: String)

    private var items by mutableStateOf<List<SpamListItem>?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        EventBus.getDefault().register(this)
    }

    override fun onResume() {
        super.onResume()
        loadSpamMessages()
        setMessagesContent {
            val shown = items
            SettingsPageScreen(
                title = getString(R.string.spam),
                sections = shown?.let(::buildSections).orEmpty(),
                highlightId = null,
                onBack = ::finish,
                emptyText = if (shown?.isEmpty() == true) getString(R.string.no_spam_messages) else null,
                actions = {
                    if (!shown.isNullOrEmpty()) {
                        PageMenu(listOf(getString(R.string.empty_spam_folder) to ::askConfirmEmptySpamFolder))
                    }
                },
            )
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        EventBus.getDefault().unregister(this)
    }

    private fun loadSpamMessages() {
        ensureBackgroundThread {
            val messages = runCatching { spamMessagesDB.getAll() }.getOrDefault(emptyList())
            val names = HashMap<String, String>()
            val loaded = getMyContactsCursor(favoritesOnly = false, withPhoneNumbersOnly = true).use { cursor ->
                messages.map { message ->
                    val name = names.getOrPut(message.address) { getNameFromAddress(message.address, cursor) }
                    SpamListItem(message, name)
                }
            }
            runOnUiThread { items = loaded }
        }
    }

    private fun buildSections(spam: List<SpamListItem>): List<SettingsSection> {
        val dateTimeFormat = "${config.dateFormat} ${getTimeFormat()}"
        val rows = spam.mapIndexed { index, item ->
            val message = item.message
            SettingItem(
                id = index,
                title = item.senderName,
                hint = "${getString(getReasonTextId(message.reason))}\n${message.body}",
                value = DateTime(message.date).toString(dateTimeFormat),
                avatar = SettingAvatar(item.senderName, null),
            ) { showSpamMessageActions(message) }
        }
        return if (rows.isEmpty()) emptyList() else listOf(SettingsSection(null, rows))
    }

    private fun getReasonTextId(reason: Int) = when (reason) {
        SpamMessage.REASON_BLOCKED_KEYWORD -> R.string.spam_reason_blocked_keyword
        SpamMessage.REASON_BLOCKED_NUMBER -> R.string.spam_reason_blocked_number
        else -> R.string.spam_reason_unknown_number
    }

    private fun showSpamMessageActions(spamMessage: SpamMessage) {
        val choices = arrayListOf(
            RadioItem(ACTION_NOT_SPAM, getString(R.string.not_spam)),
            RadioItem(ACTION_DELETE, getString(org.fossify.commons.R.string.delete))
        )

        RadioGroupDialog(activity = this, items = choices) { action ->
            ensureBackgroundThread {
                when (action as Int) {
                    ACTION_NOT_SPAM -> markAsNotSpam(spamMessage)
                    ACTION_DELETE -> spamMessage.id?.let { deleteSpamMessage(it) }
                }
            }
        }
    }

    private fun markAsNotSpam(spamMessage: SpamMessage) {
        if (restoreSpamMessage(spamMessage)) {
            toast(R.string.spam_message_restored)
        } else {
            toast(org.fossify.commons.R.string.unknown_error_occurred)
        }
    }

    private fun askConfirmEmptySpamFolder() {
        ConfirmationDialog(
            activity = this,
            message = "",
            messageId = R.string.empty_spam_folder_confirmation,
            positive = org.fossify.commons.R.string.yes,
            negative = org.fossify.commons.R.string.no
        ) {
            ensureBackgroundThread {
                emptySpamFolder()
            }
        }
    }

    @Subscribe(threadMode = ThreadMode.MAIN)
    fun refreshSpam(@Suppress("unused") event: Events.RefreshSpam) {
        loadSpamMessages()
    }

    companion object {
        private const val ACTION_NOT_SPAM = 1
        private const val ACTION_DELETE = 2
    }
}
