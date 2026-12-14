package org.fossify.messages.adapters

import org.fossify.messages.models.Message
import org.fossify.messages.models.ThreadItem
import kotlin.math.abs

/** Where a bubble stands in a run of messages from the same person. */
enum class BubblePosition { SINGLE, FIRST, MIDDLE, LAST }


// Messages further apart than this start a new group, like the date headers do
private const val MAX_GROUP_GAP_SECONDS = 300

private fun ThreadItem?.asMessage() = this as? Message

private fun sameGroup(first: Message?, second: Message?): Boolean {
    if (first == null || second == null) {
        return false
    }
    return first.isReceivedMessage() == second.isReceivedMessage() &&
        (!first.isReceivedMessage() || first.senderPhoneNumber == second.senderPhoneNumber) &&
        abs(second.date - first.date) <= MAX_GROUP_GAP_SECONDS
}

/** The position of the message at [index] in its group; the items between messages split groups. */
fun getBubblePosition(items: List<ThreadItem>, index: Int): BubblePosition {
    val message = items.getOrNull(index).asMessage() ?: return BubblePosition.SINGLE
    val joinsPrevious = sameGroup(items.getOrNull(index - 1).asMessage(), message)
    val joinsNext = sameGroup(message, items.getOrNull(index + 1).asMessage())
    return when {
        joinsPrevious && joinsNext -> BubblePosition.MIDDLE
        joinsPrevious -> BubblePosition.LAST
        joinsNext -> BubblePosition.FIRST
        else -> BubblePosition.SINGLE
    }
}
