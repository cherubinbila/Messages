package org.fossify.messages.activities

import android.content.Intent
import android.os.Bundle
import org.fossify.messages.dialogs.ConfirmationDialog
import org.fossify.commons.extensions.notificationManager
import org.fossify.commons.helpers.ensureBackgroundThread
import org.fossify.messages.R
import org.fossify.messages.extensions.config
import org.fossify.messages.extensions.deleteConversation
import org.fossify.messages.extensions.markThreadMessagesRead
import org.fossify.messages.extensions.markThreadMessagesUnread
import org.fossify.messages.extensions.updateConversationArchivedStatus
import org.fossify.messages.helpers.IS_RECYCLE_BIN
import org.fossify.messages.helpers.SWIPE_ACTION_ARCHIVE
import org.fossify.messages.helpers.SWIPE_ACTION_DELETE
import org.fossify.messages.helpers.SWIPE_ACTION_MARK_READ
import org.fossify.messages.helpers.THREAD_ID
import org.fossify.messages.helpers.THREAD_TITLE
import org.fossify.messages.helpers.refreshConversations
import org.fossify.messages.models.Conversation
import org.fossify.messages.models.Events
import org.fossify.messages.ui.conversations.BinAction
import org.fossify.messages.ui.conversations.BinTexts
import org.fossify.messages.ui.conversations.ConversationBinCallbacks
import org.fossify.messages.ui.conversations.ConversationBinScreen
import org.fossify.messages.ui.conversations.ConversationBinState
import org.fossify.messages.ui.setMessagesContent
import org.greenrobot.eventbus.EventBus
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarResult
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch
import org.fossify.messages.extensions.getAllDrafts
import org.fossify.messages.helpers.getMutedThreadIds
import org.greenrobot.eventbus.Subscribe
import org.greenrobot.eventbus.ThreadMode

/**
 * The archive and the recycle bin, drawn with Compose: their conversations, a selection to
 * restore or delete them, and a menu entry to empty the whole list.
 */
@Suppress("TooManyFunctions") // The screen callbacks, plus what each list does its own way
abstract class ConversationBinActivity : SimpleActivity(), ConversationBinCallbacks {
    protected val binState = ConversationBinState()

    // The conversations swiped out of the archive, carried out once their "Undo" bar goes
    private val pendingUnarchive = HashMap<Long, Conversation>()

    /** True for the archive, false for the recycle bin. */
    protected abstract val isArchive: Boolean

    protected abstract fun texts(): BinTexts

    /** The conversations to show, read on a background thread. */
    protected abstract fun loadConversations(): List<Conversation>

    /** Gives [conversations] back to the main list, on a background thread. */
    protected abstract fun restore(conversations: List<Conversation>)

    /** Asks, then empties the whole list. */
    protected abstract fun askEmptyAll()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        EventBus.getDefault().register(this)
    }

    override fun onResume() {
        super.onResume()
        binState.swipeRightAction = config.swipeRightAction
        binState.swipeLeftAction = config.swipeLeftAction
        binState.styleVersion++
        load()
        val texts = texts()
        setMessagesContent(themeKey = { binState.styleVersion }) {
            ConversationBinScreen(binState, texts, isArchive, this)
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        EventBus.getDefault().unregister(this)
    }

    protected fun load() {
        ensureBackgroundThread {
            val pinned = config.pinnedConversations
            val muted = getMutedThreadIds()
            val drafts = getAllDrafts()
            val conversations = loadConversations().sortedWith(
                compareByDescending<Conversation> { pinned.contains(it.threadId.toString()) }
                    .thenByDescending { it.date }
            )
            runOnUiThread {
                val ids = conversations.map { it.threadId }.toSet()
                binState.conversations = conversations
                binState.pinnedIds = pinned.mapNotNull { it.toLongOrNull() }.toSet()
                binState.mutedIds = muted
                binState.drafts = drafts
                binState.hiddenIds = pendingUnarchive.keys.toSet()
                binState.selectedIds = binState.selectedIds intersect ids
                binState.hasLoaded = true
                binState.generation++
            }
        }
    }

    @Subscribe(threadMode = ThreadMode.MAIN)
    fun onRefreshConversations(@Suppress("unused") event: Events.RefreshConversations) {
        load()
    }

    override fun onBack() = finish()

    override fun onOpen(conversation: Conversation) {
        Intent(this, ThreadActivity::class.java).apply {
            putExtra(THREAD_ID, conversation.threadId)
            putExtra(THREAD_TITLE, conversation.title)
            putExtra(IS_RECYCLE_BIN, !isArchive)
            startActivity(this)
        }
    }

    override fun onAction(action: BinAction) {
        val selected = binState.selectedConversations
        when (action) {
            BinAction.SELECT_ALL -> binState.selectedIds = binState.conversations.map { it.threadId }.toSet()
            BinAction.DELETE -> askDelete(selected)
            BinAction.RESTORE -> askRestore(selected)
            BinAction.EMPTY_ALL -> askEmptyAll()
        }
    }

    /** In the archive, the swipes chosen in the settings; archiving there takes the conversation out. */
    override fun onSwipe(swipeAction: Int, conversation: Conversation) {
        when (swipeAction) {
            SWIPE_ACTION_ARCHIVE -> unarchiveWithUndo(conversation)
            SWIPE_ACTION_DELETE -> askDelete(listOf(conversation))
            SWIPE_ACTION_MARK_READ -> runAndReload {
                if (conversation.read) {
                    markThreadMessagesUnread(conversation.threadId)
                } else {
                    markThreadMessagesRead(conversation.threadId)
                }
            }
        }
    }

    private fun unarchiveWithUndo(conversation: Conversation) {
        val id = conversation.threadId
        pendingUnarchive[id] = conversation
        binState.hiddenIds += id
        lifecycleScope.launch {
            // A new swipe ends the previous bar, whose action then takes effect
            binState.snackbar.currentSnackbarData?.dismiss()
            val result = binState.snackbar.showSnackbar(
                message = getString(R.string.conversation_unarchived),
                actionLabel = getString(org.fossify.commons.R.string.undo),
                duration = SnackbarDuration.Short,
            )
            // Already carried out when leaving the screen
            val pending = pendingUnarchive.remove(id) ?: return@launch
            if (result == SnackbarResult.ActionPerformed) {
                binState.hiddenIds -= id
            } else {
                runAndReload { restore(listOf(pending)) }
            }
        }
    }

    override fun onPause() {
        super.onPause()
        // Leaving the screen ends the "Undo" bar: its action takes effect
        if (pendingUnarchive.isNotEmpty()) {
            val pending = pendingUnarchive.values.toList()
            pendingUnarchive.clear()
            binState.snackbar.currentSnackbarData?.dismiss()
            runAndReload { restore(pending) }
        }
    }

    protected open fun askRestore(conversations: List<Conversation>) {
        runAndReload { restore(conversations) }
    }

    private fun askDelete(conversations: List<Conversation>) {
        if (conversations.isEmpty()) {
            return
        }
        val items = resources.getQuantityString(R.plurals.delete_conversations, conversations.size, conversations.size)
        val question = String.format(getString(org.fossify.commons.R.string.deletion_confirmation), items)
        ConfirmationDialog(this, question) {
            runAndReload {
                conversations.forEach {
                    deleteConversation(it.threadId)
                    notificationManager.cancel(it.threadId.hashCode())
                }
            }
        }
        // A swiped row comes back if the deletion is refused
        load()
    }

    /** Runs [action] on a background thread, then ends the selection and reloads every list. */
    protected fun runAndReload(action: () -> Unit) {
        ensureBackgroundThread {
            action()
            runOnUiThread {
                binState.selectedIds = emptySet()
                refreshConversations()
            }
        }
    }
}
