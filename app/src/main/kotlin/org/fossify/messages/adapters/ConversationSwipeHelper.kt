package org.fossify.messages.adapters

import android.graphics.Canvas
import android.view.View
import androidx.recyclerview.widget.ItemTouchHelper
import androidx.recyclerview.widget.RecyclerView
import org.fossify.messages.activities.SimpleActivity
import org.fossify.messages.extensions.config
import org.fossify.messages.helpers.SWIPE_ACTION_MARK_READ
import org.fossify.messages.helpers.SWIPE_ACTION_NONE
import org.fossify.messages.models.Conversation
import kotlin.math.abs

/**
 * Swipe gestures on a conversation list. The action of each direction is chosen in the settings;
 * [ConversationSwipeActions] carries it out and [ConversationSwipePainter] draws what is revealed.
 */
class ConversationSwipeHelper private constructor(
    private val activity: SimpleActivity,
    private val adapter: BaseConversationsAdapter,
    private val recyclerView: RecyclerView,
    private val actions: ConversationSwipeActions,
    private val painter: ConversationSwipePainter,
) : ItemTouchHelper.SimpleCallback(0, ItemTouchHelper.START or ItemTouchHelper.END) {

    // Mark read/unread keeps the conversation in place: it follows the finger a short way, acts
    // on release and springs back, instead of being swiped out and put back
    private var lastDx = 0f
    private var springBackConversation: Conversation? = null

    companion object {
        private const val SWIPE_THRESHOLD = 0.35f
        private const val SPRING_BACK_MAX_RATIO = 0.45f

        fun attach(
            activity: SimpleActivity,
            adapter: BaseConversationsAdapter,
            recyclerView: RecyclerView,
            isArchive: Boolean,
        ): ConversationSwipeHelper {
            val actions = ConversationSwipeActions(activity, adapter, recyclerView, isArchive)
            val painter = ConversationSwipePainter(activity, isArchive, actions)
            val helper = ConversationSwipeHelper(activity, adapter, recyclerView, actions, painter)
            ItemTouchHelper(helper).attachToRecyclerView(recyclerView)
            adapter.accessibilityActions = actions::getAccessibilityActions
            return helper
        }
    }

    /** Applies the action waiting behind the "Undo" snackbar, when leaving the screen. */
    fun commitPendingAction() = actions.commitPendingAction()

    override fun onMove(
        recyclerView: RecyclerView,
        viewHolder: RecyclerView.ViewHolder,
        target: RecyclerView.ViewHolder,
    ) = false

    override fun getSwipeDirs(recyclerView: RecyclerView, viewHolder: RecyclerView.ViewHolder): Int {
        if (adapter.isSelecting()) {
            return 0
        }

        var directions = 0
        if (getAction(ItemTouchHelper.END) != SWIPE_ACTION_NONE) {
            directions = directions or ItemTouchHelper.END
        }
        if (getAction(ItemTouchHelper.START) != SWIPE_ACTION_NONE) {
            directions = directions or ItemTouchHelper.START
        }
        return directions
    }

    override fun getSwipeThreshold(viewHolder: RecyclerView.ViewHolder): Float {
        return if (getActionForDx(lastDx) == SWIPE_ACTION_MARK_READ) Float.MAX_VALUE else SWIPE_THRESHOLD
    }

    override fun getSwipeEscapeVelocity(defaultValue: Float): Float {
        return if (getActionForDx(lastDx) == SWIPE_ACTION_MARK_READ) Float.MAX_VALUE else defaultValue
    }

    override fun onSwiped(viewHolder: RecyclerView.ViewHolder, direction: Int) {
        val position = viewHolder.bindingAdapterPosition
        val conversation = adapter.currentList.getOrNull(position)
        if (conversation == null) {
            // Nothing to act on: never leave the row swiped out
            adapter.notifyItemChanged(position)
            return
        }
        actions.perform(getAction(direction), conversation)
    }

    override fun clearView(recyclerView: RecyclerView, viewHolder: RecyclerView.ViewHolder) {
        super.clearView(recyclerView, viewHolder)
        painter.resetThresholdFeedback()
        lastDx = 0f
        springBackConversation = null
    }

    override fun onChildDraw(
        canvas: Canvas,
        recyclerView: RecyclerView,
        viewHolder: RecyclerView.ViewHolder,
        dX: Float,
        dY: Float,
        actionState: Int,
        isCurrentlyActive: Boolean,
    ) {
        val conversation = adapter.currentList.getOrNull(viewHolder.bindingAdapterPosition)
        if (actionState != ItemTouchHelper.ACTION_STATE_SWIPE || conversation == null) {
            super.onChildDraw(canvas, recyclerView, viewHolder, dX, dY, actionState, isCurrentlyActive)
            return
        }

        val itemView = viewHolder.itemView
        var shownDx = dX
        if (isCurrentlyActive) {
            lastDx = dX
        }

        if (getActionForDx(dX) == SWIPE_ACTION_MARK_READ) {
            val maxDx = itemView.width * SPRING_BACK_MAX_RATIO
            shownDx = dX.coerceIn(-maxDx, maxDx)
            if (isCurrentlyActive) {
                val isArmed = abs(dX) >= itemView.width * SWIPE_THRESHOLD
                springBackConversation = if (isArmed) conversation else null
            } else {
                // Released: act once, while the row springs back
                springBackConversation?.let { actions.perform(SWIPE_ACTION_MARK_READ, it) }
                springBackConversation = null
            }
        }

        if (shownDx != 0f) {
            val action = getActionForDx(shownDx)
            painter.draw(canvas, itemView, shownDx, SWIPE_THRESHOLD, action, conversation)
            if (isCurrentlyActive) {
                painter.updateThresholdFeedback(itemView, dX, SWIPE_THRESHOLD)
            }
        }
        super.onChildDraw(canvas, recyclerView, viewHolder, shownDx, dY, actionState, isCurrentlyActive)
    }


    /** The action of a swipe moved by [dX], or none before it moves. */
    private fun getActionForDx(dX: Float): Int {
        if (dX == 0f) {
            return SWIPE_ACTION_NONE
        }
        val isRtl = recyclerView.layoutDirection == View.LAYOUT_DIRECTION_RTL
        return getAction(if ((dX > 0) != isRtl) ItemTouchHelper.END else ItemTouchHelper.START)
    }

    private fun getAction(direction: Int): Int {
        return if (direction == ItemTouchHelper.END) {
            activity.config.swipeRightAction
        } else {
            activity.config.swipeLeftAction
        }
    }
}
