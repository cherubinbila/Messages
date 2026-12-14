package org.fossify.messages.ui.conversations

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import org.fossify.messages.models.Conversation
import org.fossify.messages.models.SearchResult

/**
 * Everything the conversation list shows, set by the activity as it loads and changes; the screen
 * redraws on its own when any of it changes.
 */
class ConversationListState {
    var conversations by mutableStateOf<List<Conversation>>(emptyList())
    var pinnedIds by mutableStateOf<Set<Long>>(emptySet())
    var mutedIds by mutableStateOf<Set<Long>>(emptySet())
    var drafts by mutableStateOf<Map<Long, String>>(emptyMap())

    /** Conversations swiped or removed, hidden until the list reloads without them. */
    var hiddenIds by mutableStateOf<Set<Long>>(emptySet())
    var isLoading by mutableStateOf(false)
    var hasLoaded by mutableStateOf(false)

    var selectedIds by mutableStateOf<Set<Long>>(emptySet())
    val isSelecting get() = selectedIds.isNotEmpty()

    var isSearchOpen by mutableStateOf(false)
    var query by mutableStateOf("")
    var searchResults by mutableStateOf<List<SearchResult>>(emptyList())

    /** The menu entries and swipes that depend on the settings. */
    var showRecycleBin by mutableStateOf(false)
    var showArchived by mutableStateOf(false)
    var swipeRightAction by mutableIntStateOf(0)
    var swipeLeftAction by mutableIntStateOf(0)

    /** Bumped when the colors or text size may have changed, to redraw with them. */
    var styleVersion by mutableIntStateOf(0)

    /** Bumped when leaving the screen carried out the swipes waiting for "Undo": their bar goes. */
    var swipesCommitted by mutableIntStateOf(0)

    val shownConversations get() = conversations.filter { it.threadId !in hiddenIds }

    val selectedConversations get() = conversations.filter { it.threadId in selectedIds }

    fun toggleSelection(threadId: Long) {
        selectedIds = if (threadId in selectedIds) selectedIds - threadId else selectedIds + threadId
    }
}
