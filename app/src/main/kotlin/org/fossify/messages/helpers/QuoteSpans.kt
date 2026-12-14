package org.fossify.messages.helpers

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import android.text.Layout
import android.text.Spannable
import android.text.Spanned
import android.text.TextPaint
import android.text.style.ClickableSpan
import android.text.style.LeadingMarginSpan
import android.text.style.RelativeSizeSpan
import android.text.style.StyleSpan
import android.view.View
import org.fossify.messages.models.Message
import kotlin.math.max
import kotlin.math.min

private const val QUOTE_TEXT_SIZE = 0.9f
private const val QUOTE_TEXT_ALPHA = 0.75f
private const val QUOTE_BAR_ALPHA = 0.6f
private const val MAX_ALPHA = 255

private const val QUOTE_BAR_WIDTH_DP = 3

/**
 * The text of [message] as shown in its bubble: links made touchable, a quote it starts with shown
 * as a quote block that calls [onQuoteClick], and the matches of a search highlighted.
 */
fun Context.formatMessageBody(
    message: Message,
    searchHighlight: SearchHighlight,
    onLinkClick: (span: MessageLinkSpan, view: View) -> Unit,
    onQuoteClick: (MessageQuote) -> Unit,
): Spannable {
    val body = linkifyMessageBody(message.body, onLinkClick)
    MessageQuote.find(message.body)?.let { quote ->
        val barWidth = (QUOTE_BAR_WIDTH_DP * resources.displayMetrics.density).toInt()
        val gap = resources.getDimensionPixelSize(org.fossify.commons.R.dimen.medium_margin)
        body.styleQuote(quote, barWidth, gap) { onQuoteClick(quote) }
    }
    return searchHighlight.apply(body, message)
}

/**
 * Shows [quote], at the start of this message text, as a quote block: a bar before it, the text
 * smaller, in italics and dimmed. Touching it calls [onClick]. The text itself is unchanged.
 */
private fun Spannable.styleQuote(quote: MessageQuote, barWidth: Int, gap: Int, onClick: (View) -> Unit) {
    val end = min(quote.end, length)
    setSpan(QuoteBarSpan(barWidth, gap), 0, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
    setSpan(RelativeSizeSpan(QUOTE_TEXT_SIZE), 0, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
    setSpan(StyleSpan(Typeface.ITALIC), 0, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
    setSpan(QuoteTextSpan(onClick), 0, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
}

/** The bar before a quote, in the text color of the bubble. */
private class QuoteBarSpan(private val barWidth: Int, private val gap: Int) : LeadingMarginSpan {
    override fun getLeadingMargin(first: Boolean) = barWidth + gap

    override fun drawLeadingMargin(
        canvas: Canvas, paint: Paint, x: Int, dir: Int, top: Int, baseline: Int, bottom: Int,
        text: CharSequence, start: Int, end: Int, first: Boolean, layout: Layout?
    ) {
        val style = paint.style
        val alpha = paint.alpha
        paint.style = Paint.Style.FILL
        paint.alpha = (alpha * QUOTE_BAR_ALPHA).toInt().coerceIn(0, MAX_ALPHA)
        val edge = x + dir * barWidth
        canvas.drawRect(min(x, edge).toFloat(), top.toFloat(), max(x, edge).toFloat(), bottom.toFloat(), paint)
        paint.style = style
        paint.alpha = alpha
    }
}

/** Dims a quote and makes it touchable, without the look of a link. */
private class QuoteTextSpan(private val onClick: (View) -> Unit) : ClickableSpan() {
    override fun onClick(widget: View) = onClick.invoke(widget)

    override fun updateDrawState(paint: TextPaint) {
        paint.alpha = (paint.alpha * QUOTE_TEXT_ALPHA).toInt().coerceIn(0, MAX_ALPHA)
        paint.isUnderlineText = false
    }
}
