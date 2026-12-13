package org.fossify.messages.adapters

import android.content.Context
import android.graphics.Canvas
import android.os.Build
import android.util.TypedValue
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.appcompat.content.res.AppCompatResources
import androidx.recyclerview.widget.ItemTouchHelper
import androidx.recyclerview.widget.RecyclerView
import org.fossify.commons.extensions.applyColorFilter
import org.fossify.commons.extensions.getProperTextColor
import org.fossify.messages.R
import org.fossify.messages.models.Message
import kotlin.math.abs
import kotlin.math.min

/**
 * Swiping a message to the right starts a reply that quotes it, as in other messaging apps. The
 * message only follows the finger a short way and springs back: nothing is removed.
 */
class MessageSwipeToReply(
    private val context: Context,
    private val adapter: ThreadAdapter,
    private val onReply: (Message) -> Unit,
) : ItemTouchHelper.Callback() {

    private val maxOffset = dpToPx(MAX_OFFSET_DP)
    private val triggerOffset = dpToPx(TRIGGER_OFFSET_DP)
    private val icon = AppCompatResources.getDrawable(context, R.drawable.ic_reply_vector)?.mutate()?.apply {
        applyColorFilter(context.getProperTextColor())
    }
    private var armedMessage: Message? = null

    companion object {
        private const val MAX_OFFSET_DP = 80f
        private const val TRIGGER_OFFSET_DP = 56f
        private const val FULL_ALPHA = 255
    }

    override fun getMovementFlags(recyclerView: RecyclerView, viewHolder: RecyclerView.ViewHolder): Int {
        val message = getMessage(viewHolder)
        val canReply = message != null && message.body.isNotBlank() && !adapter.isSelecting()
        return if (canReply) makeMovementFlags(0, ItemTouchHelper.END) else 0
    }

    override fun onMove(
        recyclerView: RecyclerView,
        viewHolder: RecyclerView.ViewHolder,
        target: RecyclerView.ViewHolder,
    ) = false

    // Never dismissed: the item always springs back
    override fun onSwiped(viewHolder: RecyclerView.ViewHolder, direction: Int) = Unit

    override fun getSwipeThreshold(viewHolder: RecyclerView.ViewHolder) = Float.MAX_VALUE

    override fun getSwipeEscapeVelocity(defaultValue: Float) = Float.MAX_VALUE

    override fun onChildDraw(
        canvas: Canvas,
        recyclerView: RecyclerView,
        viewHolder: RecyclerView.ViewHolder,
        dX: Float,
        dY: Float,
        actionState: Int,
        isCurrentlyActive: Boolean,
    ) {
        if (actionState != ItemTouchHelper.ACTION_STATE_SWIPE) {
            super.onChildDraw(canvas, recyclerView, viewHolder, dX, dY, actionState, isCurrentlyActive)
            return
        }

        val offset = min(abs(dX), maxOffset) * if (dX < 0) -1 else 1
        val itemView = viewHolder.itemView
        if (isCurrentlyActive) {
            updateArmedMessage(itemView, viewHolder, abs(offset) >= triggerOffset)
        } else {
            armedMessage?.let(onReply)
            armedMessage = null
        }

        drawIcon(canvas, itemView, offset)
        super.onChildDraw(canvas, recyclerView, viewHolder, offset, dY, actionState, isCurrentlyActive)
    }

    private fun updateArmedMessage(itemView: View, viewHolder: RecyclerView.ViewHolder, isArmed: Boolean) {
        if (isArmed && armedMessage == null) {
            val feedback = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                HapticFeedbackConstants.GESTURE_THRESHOLD_ACTIVATE
            } else {
                HapticFeedbackConstants.CONTEXT_CLICK
            }
            itemView.performHapticFeedback(feedback)
        }
        armedMessage = if (isArmed) getMessage(viewHolder) else null
    }

    private fun drawIcon(canvas: Canvas, itemView: View, offset: Float) {
        val icon = icon ?: return
        if (offset == 0f) {
            return
        }

        val size = icon.intrinsicWidth
        val centerX = if (offset > 0) itemView.left + offset / 2 else itemView.right + offset / 2
        val left = (centerX - size / 2).toInt()
        val top = itemView.top + (itemView.height - size) / 2
        icon.alpha = (FULL_ALPHA * min(1f, abs(offset) / triggerOffset)).toInt()
        icon.setBounds(left, top, left + size, top + size)
        icon.draw(canvas)
    }

    private fun getMessage(viewHolder: RecyclerView.ViewHolder): Message? {
        return adapter.currentList.getOrNull(viewHolder.bindingAdapterPosition) as? Message
    }

    private fun dpToPx(dp: Float): Float {
        return TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, dp, context.resources.displayMetrics)
    }
}
