package org.fossify.messages.activities

import android.content.Intent
import android.text.TextUtils
import org.fossify.messages.dialogs.ConfirmationDialog
import org.fossify.commons.extensions.addBlockedNumber
import org.fossify.commons.extensions.copyToClipboard
import org.fossify.commons.extensions.launchActivityIntent
import org.fossify.commons.extensions.notificationManager
import org.fossify.commons.extensions.toast
import org.fossify.commons.helpers.KEY_PHONE
import org.fossify.commons.helpers.ensureBackgroundThread
import org.fossify.messages.R
import org.fossify.messages.dialogs.RenameConversationDialog
import org.fossify.messages.extensions.conversationsDB
import org.fossify.messages.extensions.config
import org.fossify.messages.extensions.deleteConversation
import org.fossify.messages.extensions.dialNumber
import org.fossify.messages.extensions.markThreadMessagesRead
import org.fossify.messages.extensions.markThreadMessagesUnread
import org.fossify.messages.extensions.renameConversation
import org.fossify.messages.extensions.updateConversationArchivedStatus
import org.fossify.messages.helpers.askMuteConversations
import org.fossify.messages.helpers.unmuteConversations
import org.fossify.messages.models.Conversation

/**
 * What can be done with the conversations selected in the list, with the same confirmations as
 * before. [onDone] runs on the main thread once an action is carried out, to reload the list and
 * end the selection; [onRemoved] hides conversations right away, before the reload.
 */
class ConversationListActions(
    private val activity: SimpleActivity,
    private val onDone: () -> Unit,
    private val onRemoved: (Set<Long>) -> Unit,
) {
    fun block(conversations: List<Conversation>) {
        val numbers = TextUtils.join(", ", conversations.map { it.phoneNumber }.distinct())
        val question = activity.getString(org.fossify.commons.R.string.block_confirmation, numbers)
        ConfirmationDialog(activity, question) {
            onRemoved(conversations.map { it.threadId }.toSet())
            ensureBackgroundThread {
                conversations.forEach {
                    activity.addBlockedNumber(it.phoneNumber)
                    // Out of the cached list too, or the reload would show it again for a moment
                    activity.conversationsDB.deleteThreadId(it.threadId)
                }
                done()
            }
        }
    }

    fun delete(conversations: List<Conversation>) {
        val items = activity.resources.getQuantityString(
            R.plurals.delete_conversations, conversations.size, conversations.size
        )
        val question = activity.getString(org.fossify.commons.R.string.deletion_confirmation, items)
        ConfirmationDialog(activity, question) {
            onRemoved(conversations.map { it.threadId }.toSet())
            ensureBackgroundThread {
                conversations.forEach {
                    activity.deleteConversation(it.threadId)
                    activity.notificationManager.cancel(it.threadId.hashCode())
                }
                done()
            }
        }
    }

    fun archive(conversations: List<Conversation>) {
        val items = activity.resources.getQuantityString(
            R.plurals.delete_conversations, conversations.size, conversations.size
        )
        val question = activity.getString(R.string.archive_confirmation, items)
        ConfirmationDialog(activity, question) {
            onRemoved(conversations.map { it.threadId }.toSet())
            ensureBackgroundThread {
                conversations.forEach {
                    activity.updateConversationArchivedStatus(it.threadId, true)
                    activity.notificationManager.cancel(it.threadId.hashCode())
                }
                done()
            }
        }
    }

    fun markRead(conversations: List<Conversation>, read: Boolean) {
        ensureBackgroundThread {
            conversations.filter { it.read != read }.forEach {
                if (read) {
                    activity.markThreadMessagesRead(it.threadId)
                } else {
                    activity.markThreadMessagesUnread(it.threadId)
                }
            }
            done()
        }
    }

    fun pin(conversations: List<Conversation>, pin: Boolean) {
        if (pin) {
            activity.config.addPinnedConversations(conversations)
        } else {
            activity.config.removePinnedConversations(conversations)
        }
        onDone()
    }

    fun mute(conversations: List<Conversation>, mute: Boolean) {
        val threadIds = conversations.map { it.threadId }
        if (mute) {
            activity.askMuteConversations(threadIds) { onDone() }
        } else {
            activity.unmuteConversations(threadIds)
            activity.toast(R.string.notifications_turned_on)
            onDone()
        }
    }

    fun rename(conversation: Conversation) {
        RenameConversationDialog(activity, conversation) { title ->
            ensureBackgroundThread {
                activity.renameConversation(conversation, newTitle = title)
                done()
            }
        }
    }

    fun dial(conversation: Conversation) {
        activity.dialNumber(conversation.phoneNumber) { onDone() }
    }

    fun copyNumber(conversation: Conversation) {
        activity.copyToClipboard(conversation.phoneNumber)
        onDone()
    }

    fun addToContacts(conversation: Conversation) {
        Intent().apply {
            action = Intent.ACTION_INSERT_OR_EDIT
            type = "vnd.android.cursor.item/contact"
            putExtra(KEY_PHONE, conversation.phoneNumber)
            activity.launchActivityIntent(this)
        }
        onDone()
    }

    private val done = { activity.runOnUiThread(onDone) }
}
