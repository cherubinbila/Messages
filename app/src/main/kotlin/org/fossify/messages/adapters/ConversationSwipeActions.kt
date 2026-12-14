package org.fossify.messages.adapters

import android.view.View
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.snackbar.Snackbar
import org.fossify.commons.extensions.notificationManager
import org.fossify.commons.helpers.ensureBackgroundThread
import org.fossify.messages.R
import org.fossify.messages.activities.SimpleActivity
import org.fossify.messages.extensions.config
import org.fossify.messages.extensions.deleteConversation
import org.fossify.messages.extensions.markThreadMessagesRead
import org.fossify.messages.extensions.markThreadMessagesUnread
import org.fossify.messages.extensions.updateConversationArchivedStatus
import org.fossify.messages.helpers.SWIPE_ACTION_ARCHIVE
import org.fossify.messages.helpers.SWIPE_ACTION_DELETE
import org.fossify.messages.helpers.SWIPE_ACTION_MARK_READ
import org.fossify.messages.helpers.SWIPE_ACTION_NONE
import org.fossify.messages.helpers.refreshConversations
import org.fossify.messages.models.Conversation

/**
 * Carries out the swipe actions of a conversation list. Archive and delete take effect only when
 * their "Undo" snackbar goes away, so an accidental swipe costs nothing.
 */
class ConversationSwipeActions(
    private val activity: SimpleActivity,
    private val adapter: BaseConversationsAdapter,
    private val recyclerView: RecyclerView,
    private val isArchive: Boolean,
) {
    private var snackbar: Snackbar? = null

    companion object {
        private const val UNDO_DURATION_MS = 5000
    }

    fun commitPendingAction() {
        snackbar?.dismiss()
    }

    fun perform(action: Int, conversation: Conversation) {
        when (action) {
            SWIPE_ACTION_MARK_READ -> toggleRead(conversation)
            SWIPE_ACTION_ARCHIVE, SWIPE_ACTION_DELETE -> removeWithUndo(action, conversation)
        }
    }

    /** The configured actions, offered to accessibility services as custom actions. */
    fun getAccessibilityActions(conversation: Conversation): List<Pair<String, () -> Unit>> {
        return listOf(activity.config.swipeRightAction, activity.config.swipeLeftAction)
            .filter { it != SWIPE_ACTION_NONE }
            .distinct()
            .map { action -> getLabel(action, conversation) to { perform(action, conversation) } }
    }

    fun getLabel(action: Int, conversation: Conversation): String {
        val labelId = when (action) {
            SWIPE_ACTION_DELETE -> org.fossify.commons.R.string.delete
            SWIPE_ACTION_ARCHIVE -> if (isArchive) R.string.unarchive else R.string.archive
            SWIPE_ACTION_MARK_READ -> if (conversation.read) R.string.mark_as_unread else R.string.mark_as_read
            else -> return ""
        }
        return activity.getString(labelId)
    }

    private fun toggleRead(conversation: Conversation) {
        val isNowRead = !conversation.read
        adapter.replaceConversation(
            conversation.copy(
                read = isNowRead,
                unreadCount = if (isNowRead) 0 else maxOf(conversation.unreadCount, 1)
            )
        )
        ensureBackgroundThread {
            if (conversation.read) {
                activity.markThreadMessagesUnread(conversation.threadId)
            } else {
                activity.markThreadMessagesRead(conversation.threadId)
            }
            activity.runOnUiThread { refreshConversations() }
        }
    }

    private fun removeWithUndo(action: Int, conversation: Conversation) {
        // A new swipe applies the previous action at once
        snackbar?.dismiss()
        adapter.hideConversation(conversation.threadId)

        val message = when {
            action == SWIPE_ACTION_DELETE -> R.string.conversation_deleted
            isArchive -> R.string.conversation_unarchived
            else -> R.string.conversation_archived
        }
        snackbar = Snackbar.make(recyclerView, message, UNDO_DURATION_MS)
            // Above the "New message" button rather than over it
            .setAnchorView(activity.findViewById<View>(R.id.conversations_fab))
            .setAction(org.fossify.commons.R.string.undo) {
                adapter.showConversation(conversation.threadId)
            }
            .addCallback(object : Snackbar.Callback() {
                override fun onDismissed(transientBottomBar: Snackbar, event: Int) {
                    if (snackbar === transientBottomBar) {
                        snackbar = null
                    }
                    if (event != DISMISS_EVENT_ACTION) {
                        commit(action, conversation)
                    }
                }
            })
            .apply { show() }
    }

    private fun commit(action: Int, conversation: Conversation) {
        val context = activity.applicationContext
        ensureBackgroundThread {
            if (action == SWIPE_ACTION_DELETE) {
                context.deleteConversation(conversation.threadId)
            } else {
                context.updateConversationArchivedStatus(conversation.threadId, !isArchive)
            }
            context.notificationManager.cancel(conversation.threadId.hashCode())
            activity.runOnUiThread {
                adapter.forgetHiddenConversation(conversation.threadId)
                refreshConversations()
            }
        }
    }
}
