package org.fossify.messages.views

import android.content.Context
import android.util.AttributeSet
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import kotlin.math.max

/**
 * A message bubble: the text, then the time and ticks. Like in most messengers, the time sits at
 * the end of the text's last line when there is room for it, and under the text otherwise.
 * Holds exactly two children: the text first, then the time.
 */
class BubbleLayout @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
) : ViewGroup(context, attrs) {

    private val gap = (GAP_DP * resources.displayMetrics.density).toInt()
    private var isInline = false

    private val body get() = getChildAt(0) as TextView
    private val info get() = getChildAt(1)

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val horizontalPadding = paddingLeft + paddingRight
        val maxWidth = if (MeasureSpec.getMode(widthMeasureSpec) == MeasureSpec.UNSPECIFIED) {
            Int.MAX_VALUE
        } else {
            MeasureSpec.getSize(widthMeasureSpec) - horizontalPadding
        }
        val childSpec = MeasureSpec.makeMeasureSpec(maxWidth.coerceAtLeast(0), MeasureSpec.AT_MOST)
        val unspecified = MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED)

        measureChild(body, childSpec, unspecified)
        measureChild(info, childSpec, unspecified)
        val hasBody = body.visibility != View.GONE
        val bodyWidth = if (hasBody) body.measuredWidth else 0
        val bodyHeight = if (hasBody) body.measuredHeight else 0
        val infoWidth = info.measuredWidth
        val infoHeight = info.measuredHeight

        val lastLineWidth = body.layout?.takeIf { hasBody && it.lineCount > 0 }?.let {
            it.getLineWidth(it.lineCount - 1).toInt() + body.compoundPaddingLeft + body.compoundPaddingRight
        }
        isInline = lastLineWidth != null && lastLineWidth + gap + infoWidth <= maxWidth

        val contentWidth: Int
        val contentHeight: Int
        if (isInline) {
            contentWidth = max(bodyWidth, lastLineWidth!! + gap + infoWidth)
            contentHeight = max(bodyHeight, infoHeight)
        } else {
            contentWidth = max(bodyWidth, infoWidth)
            contentHeight = bodyHeight + infoHeight
        }
        setMeasuredDimension(
            resolveSize(contentWidth + horizontalPadding, widthMeasureSpec),
            resolveSize(contentHeight + paddingTop + paddingBottom, heightMeasureSpec)
        )
    }

    override fun onLayout(changed: Boolean, left: Int, top: Int, right: Int, bottom: Int) {
        val hasBody = body.visibility != View.GONE
        val bodyHeight = if (hasBody) body.measuredHeight else 0
        if (hasBody) {
            body.layout(paddingLeft, paddingTop, paddingLeft + body.measuredWidth, paddingTop + bodyHeight)
        }

        val infoRight = measuredWidth - paddingRight
        val infoTop = if (isInline) {
            // On the last line: both end at the same place
            paddingTop + max(bodyHeight, info.measuredHeight) - info.measuredHeight
        } else {
            paddingTop + bodyHeight
        }
        info.layout(infoRight - info.measuredWidth, infoTop, infoRight, infoTop + info.measuredHeight)
    }

    companion object {
        private const val GAP_DP = 10f
    }
}
