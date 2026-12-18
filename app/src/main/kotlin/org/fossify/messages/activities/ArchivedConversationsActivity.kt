package org.fossify.messages.activities

import org.fossify.messages.dialogs.ConfirmationDialog
import org.fossify.messages.R
import org.fossify.messages.extensions.conversationsDB
import org.fossify.messages.extensions.removeAllArchivedConversations
import org.fossify.messages.extensions.updateConversationArchivedStatus
import org.fossify.messages.helpers.refreshConversations
import org.fossify.messages.models.Conversation
import org.fossify.messages.ui.conversations.BinTexts

/** The archived conversations. */
class ArchivedConversationsActivity : ConversationBinActivity() {
    override val isArchive = true

    override fun texts() = BinTexts(
        title = getString(R.string.archived_conversations),
        empty = getString(R.string.no_archived_conversations),
        restore = getString(R.string.unarchive),
        emptyAll = getString(R.string.empty_archive),
    )

    override fun loadConversations() = try {
        conversationsDB.getAllArchived()
    } catch (ignored: Exception) {
        emptyList()
    }

    override fun restore(conversations: List<Conversation>) {
        conversations.forEach { updateConversationArchivedStatus(it.threadId, false) }
    }

    override fun askEmptyAll() {
        ConfirmationDialog(
            activity = this,
            message = "",
            messageId = R.string.empty_archive_confirmation,
            positive = org.fossify.commons.R.string.yes,
            negative = org.fossify.commons.R.string.no
        ) {
            removeAllArchivedConversations { runOnUiThread { refreshConversations() } }
        }
    }
}
