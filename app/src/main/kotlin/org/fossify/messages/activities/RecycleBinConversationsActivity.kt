package org.fossify.messages.activities

import org.fossify.messages.dialogs.ConfirmationDialog
import org.fossify.messages.R
import org.fossify.messages.extensions.conversationsDB
import org.fossify.messages.extensions.emptyMessagesRecycleBin
import org.fossify.messages.extensions.restoreAllMessagesFromRecycleBinForConversation
import org.fossify.messages.helpers.refreshConversations
import org.fossify.messages.models.Conversation
import org.fossify.messages.ui.conversations.BinTexts

/** The conversations with messages in the recycle bin. */
class RecycleBinConversationsActivity : ConversationBinActivity() {
    override val isArchive = false

    override fun texts() = BinTexts(
        title = getString(org.fossify.commons.R.string.recycle_bin),
        empty = getString(R.string.no_conversations_found),
        restore = getString(R.string.restore_all_messages),
        emptyAll = getString(org.fossify.commons.R.string.empty_recycle_bin),
    )

    override fun loadConversations() = try {
        conversationsDB.getAllWithMessagesInRecycleBin()
    } catch (ignored: Exception) {
        emptyList()
    }

    override fun restore(conversations: List<Conversation>) {
        conversations.forEach { restoreAllMessagesFromRecycleBinForConversation(it.threadId) }
    }

    override fun askRestore(conversations: List<Conversation>) {
        if (conversations.isEmpty()) {
            return
        }
        val items = resources.getQuantityString(R.plurals.delete_conversations, conversations.size, conversations.size)
        val question = String.format(getString(R.string.restore_confirmation), items)
        ConfirmationDialog(this, question) { super.askRestore(conversations) }
    }

    override fun askEmptyAll() {
        ConfirmationDialog(
            activity = this,
            message = "",
            messageId = R.string.empty_recycle_bin_messages_confirmation,
            positive = org.fossify.commons.R.string.yes,
            negative = org.fossify.commons.R.string.no
        ) {
            runAndReload { emptyMessagesRecycleBin() }
        }
    }
}
