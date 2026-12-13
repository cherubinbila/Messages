package org.fossify.messages.adapters

import android.graphics.Canvas
import android.os.Build
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.recyclerview.widget.ItemTouchHelper
import androidx.recyclerview.widget.RecyclerView
import org.fossify.messages.activities.SimpleActivity
import org.fossify.messages.extensions.config
import org.fossify.messages.helpers.SWIPE_ACTION_MARK_READ
import org.fossify.messages.helpers.SWIPE_ACTION_NONE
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

    private var hasPassedThreshold = false

    companion object {
        private const val SWIPE_THRESHOLD = 0.35f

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

    override fun getSwipeThreshold(viewHolder: RecyclerView.ViewHolder) = SWIPE_THRESHOLD

    override fun onSwiped(viewHolder: RecyclerView.ViewHolder, direction: Int) {
        val position = viewHolder.bindingAdapterPosition
        val conversation = adapter.currentList.getOrNull(position) ?: return
        val action = getAction(direction)
        actions.perform(action, conversation)
        if (action == SWIPE_ACTION_MARK_READ) {
            // The conversation stays in the list: slide it back
            adapter.notifyItemChanged(position)
        }
    }

    override fun clearView(recyclerView: RecyclerView, viewHolder: RecyclerView.ViewHolder) {
        super.clearView(recyclerView, viewHolder)
        hasPassedThreshold = false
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
        if (actionState == ItemTouchHelper.ACTION_STATE_SWIPE && dX != 0f && conversation != null) {
            val action = getAction(directionOf(isToRight = dX > 0))
            painter.draw(canvas, viewHolder.itemView, dX, action, conversation)
            if (isCurrentlyActive) {
                updateThresholdFeedback(viewHolder.itemView, dX)
            }
        }
        super.onChildDraw(canvas, recyclerView, viewHolder, dX, dY, actionState, isCurrentlyActive)
    }

    // A short vibration tells that releasing now will act
    private fun updateThresholdFeedback(itemView: View, dX: Float) {
        val isPastThreshold = abs(dX) >= itemView.width * SWIPE_THRESHOLD
        if (isPastThreshold && !hasPassedThreshold) {
            val feedback = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                HapticFeedbackConstants.GESTURE_THRESHOLD_ACTIVATE
            } else {
                HapticFeedbackConstants.CONTEXT_CLICK
            }
            itemView.performHapticFeedback(feedback)
        }
        hasPassedThreshold = isPastThreshold
    }

    private fun directionOf(isToRight: Boolean): Int {
        val isRtl = recyclerView.layoutDirection == View.LAYOUT_DIRECTION_RTL
        return if (isToRight != isRtl) ItemTouchHelper.END else ItemTouchHelper.START
    }

    private fun getAction(direction: Int): Int {
        return if (direction == ItemTouchHelper.END) {
            activity.config.swipeRightAction
        } else {
            activity.config.swipeLeftAction
        }
    }
}
