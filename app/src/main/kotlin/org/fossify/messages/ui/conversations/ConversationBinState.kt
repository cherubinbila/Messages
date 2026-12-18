package org.fossify.messages.ui.conversations

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import org.fossify.messages.models.Conversation

/** What the archive or recycle bin list shows: its conversations and the ones selected. */
class ConversationBinState {
    var conversations by mutableStateOf<List<Conversation>>(emptyList())
    var pinnedIds by mutableStateOf<Set<Long>>(emptySet())
    var mutedIds by mutableStateOf<Set<Long>>(emptySet())
    var drafts by mutableStateOf<Map<Long, String>>(emptyMap())

    /** The conversations swiped out of the list, waiting for their "Undo" bar to go. */
    var hiddenIds by mutableStateOf<Set<Long>>(emptySet())
    val snackbar = SnackbarHostState()
    var selectedIds by mutableStateOf<Set<Long>>(emptySet())
    var hasLoaded by mutableStateOf(false)
    var swipeRightAction by mutableIntStateOf(0)
    var swipeLeftAction by mutableIntStateOf(0)

    /** Bumped on each load, so a row swiped away and kept comes back in place. */
    var generation by mutableIntStateOf(0)
    var styleVersion by mutableIntStateOf(0)

    val isSelecting get() = selectedIds.isNotEmpty()
    val shownConversations get() = conversations.filter { it.threadId !in hiddenIds }
    val selectedConversations get() = conversations.filter { it.threadId in selectedIds }

    fun toggleSelection(conversation: Conversation) {
        val id = conversation.threadId
        selectedIds = if (id in selectedIds) selectedIds - id else selectedIds + id
    }
}

/** The actions of the archive or recycle bin list. */
enum class BinAction { RESTORE, DELETE, SELECT_ALL, EMPTY_ALL }

/** What the archive or recycle bin list does when touched. */
interface ConversationBinCallbacks {
    fun onBack()
    fun onOpen(conversation: Conversation)
    fun onAction(action: BinAction)
    fun onSwipe(swipeAction: Int, conversation: Conversation)
}

/** The words of the list: its [title], the text when [empty], and its two main actions. */
class BinTexts(val title: String, val empty: String, val restore: String, val emptyAll: String)
