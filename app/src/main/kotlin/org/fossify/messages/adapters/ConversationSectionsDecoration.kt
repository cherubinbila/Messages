package org.fossify.messages.adapters

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.Typeface
import android.util.TypedValue
import android.view.View
import androidx.recyclerview.widget.RecyclerView
import org.fossify.messages.R
import org.fossify.messages.models.Conversation

/**
 * Titles "Pinned" and "Recent" above the two parts of the conversation list, drawn between the
 * rows so the list itself, its selection and its swipes stay as they are. Without pinned
 * conversations there is a single part and no title.
 */
class ConversationSectionsDecoration(
    context: Context,
    private val adapter: BaseConversationsAdapter,
    private val isPinned: (Conversation) -> Boolean,
    color: Int,
) : RecyclerView.ItemDecoration() {

    private val pinnedLabel = context.getString(R.string.pinned_conversations)
    private val recentLabel = context.getString(R.string.recent_conversations)
    private val metrics = context.resources.displayMetrics
    private val headerHeight = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, HEADER_HEIGHT_DP, metrics).toInt()
    private val startPadding = context.resources.getDimensionPixelSize(org.fossify.commons.R.dimen.activity_margin)
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this.color = color
        alpha = LABEL_ALPHA
        typeface = Typeface.DEFAULT_BOLD
        textSize = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, LABEL_SIZE_SP, metrics)
    }

    private fun getLabel(position: Int): String? {
        val list = adapter.currentList
        val conversation = list.getOrNull(position) ?: return null
        val hasPinned = list.firstOrNull()?.let(isPinned) == true
        return when {
            !hasPinned -> null
            position == 0 -> pinnedLabel
            !isPinned(conversation) && isPinned(list[position - 1]) -> recentLabel
            else -> null
        }
    }

    override fun getItemOffsets(outRect: Rect, view: View, parent: RecyclerView, state: RecyclerView.State) {
        val position = parent.getChildAdapterPosition(view)
        if (position != RecyclerView.NO_POSITION && getLabel(position) != null) {
            outRect.top = headerHeight
        }
    }

    override fun onDraw(canvas: Canvas, parent: RecyclerView, state: RecyclerView.State) {
        for (index in 0 until parent.childCount) {
            val child = parent.getChildAt(index)
            val position = parent.getChildAdapterPosition(child)
            val label = (if (position == RecyclerView.NO_POSITION) null else getLabel(position)) ?: continue
            val baseline = child.top + child.translationY - headerHeight / 2f - (paint.descent() + paint.ascent()) / 2
            canvas.drawText(label, startPadding.toFloat(), baseline, paint)
        }
    }

    companion object {
        private const val HEADER_HEIGHT_DP = 36f
        private const val LABEL_SIZE_SP = 13.5f
        private const val LABEL_ALPHA = 200
    }
}
