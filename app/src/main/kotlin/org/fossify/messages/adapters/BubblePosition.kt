package org.fossify.messages.adapters

import android.content.Context
import android.graphics.drawable.GradientDrawable
import android.view.View
import androidx.core.view.updateLayoutParams
import androidx.recyclerview.widget.RecyclerView
import org.fossify.messages.databinding.ItemMessageBinding
import org.fossify.messages.models.Message
import org.fossify.messages.models.ThreadItem
import kotlin.math.abs

/** Where a bubble stands in a run of messages from the same person. */
enum class BubblePosition { SINGLE, FIRST, MIDDLE, LAST }

private const val BIG_RADIUS_DP = 20f
private const val SMALL_RADIUS_DP = 5f
private const val GROUPED_GAP_DP = 2
private const val GROUP_GAP_DP = 10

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

/** The bubble positions of [items], by message, to see which change when the list changes. */
fun getBubblePositions(items: List<ThreadItem>): Map<Long, BubblePosition> {
    val positions = HashMap<Long, BubblePosition>()
    items.forEachIndexed { index, item ->
        if (item is Message) {
            positions[item.getStableId()] = getBubblePosition(items, index)
        }
    }
    return positions
}

/**
 * Redraws the bubbles whose position changed, e.g. the last bubble of a group when a new message
 * joins it: the list only rebinds the items whose content changed.
 */
fun RecyclerView.Adapter<*>.refreshChangedBubbles(before: Map<Long, BubblePosition>, items: List<ThreadItem>) {
    items.forEachIndexed { index, item ->
        if (item is Message) {
            val old = before[item.getStableId()]
            if (old != null && old != getBubblePosition(items, index)) {
                notifyItemChanged(index)
            }
        }
    }
}

/**
 * Shapes a message as part of its group: messages that follow each other are close together, only
 * the first one has a round corner on the sender's side, and the sender's photo shows once, next to
 * the last one.
 */
fun ItemMessageBinding.applyBubbleGroup(context: Context, position: BubblePosition, isReceived: Boolean, color: Int) {
    val density = context.resources.displayMetrics.density
    val startsGroup = position == BubblePosition.SINGLE || position == BubblePosition.FIRST
    val big = BIG_RADIUS_DP * density
    val small = SMALL_RADIUS_DP * density
    val senderSideTop = if (startsGroup) big else small

    // top-left, top-right, bottom-right, bottom-left
    val radii = if (isReceived) {
        floatArrayOf(senderSideTop, senderSideTop, big, big, big, big, small, small)
    } else {
        floatArrayOf(big, big, senderSideTop, senderSideTop, small, small, big, big)
    }
    threadMessageBubble.background = GradientDrawable().apply {
        cornerRadii = radii
        setColor(color)
    }

    val gap = if (startsGroup) GROUP_GAP_DP else GROUPED_GAP_DP
    threadMessageHolder.updateLayoutParams<RecyclerView.LayoutParams> {
        topMargin = (gap * density).toInt()
    }

    if (isReceived) {
        val endsGroup = position == BubblePosition.SINGLE || position == BubblePosition.LAST
        threadMessageSenderPhoto.visibility = if (endsGroup) View.VISIBLE else View.INVISIBLE
    }
}
