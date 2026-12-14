package org.fossify.messages.adapters

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.drawable.Drawable
import android.os.Build
import android.util.TypedValue
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.appcompat.content.res.AppCompatResources
import androidx.core.graphics.withSave
import org.fossify.commons.extensions.applyColorFilter
import org.fossify.messages.R
import org.fossify.messages.activities.SimpleActivity
import org.fossify.messages.helpers.SWIPE_ACTION_ARCHIVE
import org.fossify.messages.helpers.SWIPE_ACTION_DELETE
import org.fossify.messages.helpers.SWIPE_ACTION_MARK_READ
import org.fossify.messages.models.Conversation
import kotlin.math.abs

/** Draws the colored band, icon and label revealed under a swiped conversation. */
class ConversationSwipePainter(
    private val activity: SimpleActivity,
    private val isArchive: Boolean,
    private val actions: ConversationSwipeActions,
) {
    private val backgroundPaint = Paint()
    private var hasPassedThreshold = false
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        isFakeBoldText = true
        textSize = TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_SP, LABEL_TEXT_SIZE_SP, activity.resources.displayMetrics
        )
    }
    private val margin = activity.resources.getDimensionPixelSize(org.fossify.commons.R.dimen.activity_margin)

    companion object {
        private const val LABEL_TEXT_SIZE_SP = 15f
        private const val DELETE_COLOR = 0xFFD32F2F.toInt()
        private const val READ_COLOR = 0xFF00897B.toInt()
        private const val ARCHIVE_COLOR = 0xFF1F7A45.toInt()

        // The icon grows from this size to full size as the swipe nears the point where it acts
        private const val ICON_START_SCALE = 0.7f
        private const val ICON_GROWTH = 0.3f
    }

    fun draw(canvas: Canvas, itemView: View, dX: Float, threshold: Float, action: Int, conversation: Conversation) {
        val isToRight = dX > 0
        val left = if (isToRight) itemView.left.toFloat() else itemView.right + dX
        val right = if (isToRight) itemView.left + dX else itemView.right.toFloat()
        val top = itemView.top.toFloat()
        val bottom = itemView.bottom.toFloat()
        backgroundPaint.color = getColor(action)
        canvas.drawRect(left, top, right, bottom, backgroundPaint)

        val icon = getIcon(action, conversation) ?: return
        val label = actions.getLabel(action, conversation)
        val progress = (abs(dX) / (itemView.width * threshold)).coerceIn(0f, 1f)
        val iconSize = (icon.intrinsicHeight * (ICON_START_SCALE + ICON_GROWTH * progress)).toInt()
        val gap = margin / 2
        val iconLeft = if (isToRight) {
            itemView.left + margin
        } else {
            (itemView.right - margin - textPaint.measureText(label) - gap - iconSize).toInt()
        }
        val iconTop = itemView.top + (itemView.height - iconSize) / 2
        val textY = itemView.top + itemView.height / 2f - (textPaint.descent() + textPaint.ascent()) / 2

        canvas.withSave {
            clipRect(left, top, right, bottom)
            icon.setBounds(iconLeft, iconTop, iconLeft + iconSize, iconTop + iconSize)
            icon.draw(this)
            drawText(label, (iconLeft + iconSize + gap).toFloat(), textY, textPaint)
        }
    }

    private fun getColor(action: Int) = when (action) {
        SWIPE_ACTION_DELETE -> DELETE_COLOR
        SWIPE_ACTION_MARK_READ -> READ_COLOR
        else -> ARCHIVE_COLOR
    }

    private fun getIcon(action: Int, conversation: Conversation): Drawable? {
        val iconId = when (action) {
            SWIPE_ACTION_DELETE -> org.fossify.commons.R.drawable.ic_delete_vector
            SWIPE_ACTION_ARCHIVE -> if (isArchive) R.drawable.ic_unarchive_vector else R.drawable.ic_archive_vector
            SWIPE_ACTION_MARK_READ -> if (conversation.read) {
                org.fossify.commons.R.drawable.ic_mail_vector
            } else {
                org.fossify.commons.R.drawable.ic_check_vector
            }

            else -> return null
        }
        return AppCompatResources.getDrawable(activity, iconId)?.mutate()?.apply {
            applyColorFilter(Color.WHITE)
        }
    }

    // A short vibration tells that releasing now will act
    fun updateThresholdFeedback(itemView: View, dX: Float, threshold: Float) {
        val isPastThreshold = abs(dX) >= itemView.width * threshold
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

    fun resetThresholdFeedback() {
        hasPassedThreshold = false
    }
}
