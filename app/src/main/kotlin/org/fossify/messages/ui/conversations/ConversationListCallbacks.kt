package org.fossify.messages.ui.conversations

import org.fossify.messages.models.Conversation
import org.fossify.messages.models.SearchResult

/** What the conversation list asks the activity to do. */
interface ConversationListCallbacks {
    fun onOpen(conversation: Conversation)
    fun onNewConversation()
    fun onQueryChange(query: String)
    fun onOpenSearchResult(result: SearchResult)
    fun onAction(action: ListAction)

    /** A conversation was swiped away with [swipeAction]: hide it while its "Undo" bar shows. */
    fun onSwipe(swipeAction: Int, conversation: Conversation)

    /** The "Undo" bar of a swipe went away: carry the action out, or put the conversation back. */
    fun onSwipeSettled(swipeAction: Int, conversation: Conversation, undone: Boolean)

    /** The read swipe: marks the conversation read or unread at once, without removing it. */
    fun onToggleRead(conversation: Conversation)
}
