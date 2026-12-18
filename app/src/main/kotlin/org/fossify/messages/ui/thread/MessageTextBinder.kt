package org.fossify.messages.ui.thread

import android.annotation.SuppressLint
import android.graphics.Typeface
import android.text.method.LinkMovementMethod
import android.util.TypedValue
import android.view.MotionEvent
import android.view.View
import android.widget.TextView
import androidx.appcompat.content.res.AppCompatResources
import org.fossify.commons.extensions.applyColorFilter
import org.fossify.commons.helpers.FontHelper
import org.fossify.messages.databinding.ItemMessageTextBinding
import org.fossify.messages.helpers.EmojiDetector
import org.fossify.messages.helpers.MessageLinkActions
import org.fossify.messages.helpers.MessageLinkSpan
import org.fossify.messages.helpers.findMessageLinkAt
import org.fossify.messages.helpers.formatMessageBody
import org.fossify.messages.helpers.getMessageInfoText
import org.fossify.messages.helpers.getSentStatusIcon
import org.fossify.messages.models.Message

private const val INFO_TEXT_SCALE = 0.75f
private const val BIG_EMOJI_SCALE = 2.5f

/** The colors and size of a bubble's text. */
class BubbleTextStyle(val textColor: Int, val linkColor: Int, val infoColor: Int, val textSizePx: Float)

/**
 * The text of a message in its bubble, as the former list drew it: links and the quote to tap,
 * a long press on a link for its menu, the search highlight, then the time, star and ticks.
 * A tap or long press elsewhere goes to [onClick] and [onLongClick].
 */
@SuppressLint("ClickableViewAccessibility")
fun ItemMessageTextBinding.bindMessageText(
    message: Message,
    controller: ThreadMessagesController,
    linkActions: MessageLinkActions,
    style: BubbleTextStyle,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
) {
    val context = root.context
    var lastTouchX = 0f
    var lastTouchY = 0f
    var wasLinkLongPressed = false
    val onLinkClick = { link: MessageLinkSpan, view: View ->
        if (!controller.isSelecting() && !wasLinkLongPressed) linkActions.onClick(link, view)
    }

    messageTextBody.apply {
        visibility = if (message.body.isEmpty()) View.GONE else View.VISIBLE
        text = context.formatMessageBody(message, controller.searchHighlight, onLinkClick) { quote ->
            if (!controller.isSelecting() && !wasLinkLongPressed) controller.onQuoteClick(message, quote)
        }
        movementMethod = LinkMovementMethod.getInstance()
        val isBigEmoji = EmojiDetector.isBigEmojiMessage(message.body)
        setTextSize(TypedValue.COMPLEX_UNIT_PX, style.textSizePx * if (isBigEmoji) BIG_EMOJI_SCALE else 1f)
        setTextColor(style.textColor)
        setLinkTextColor(style.linkColor)
        showScheduled(message, style)

        // Only records where a long press starts, to find the link under it
        setOnTouchListener { _, event ->
            if (event.actionMasked == MotionEvent.ACTION_DOWN) {
                lastTouchX = event.x
                lastTouchY = event.y
                wasLinkLongPressed = false
            }
            false
        }
        setOnLongClickListener {
            val link = findMessageLinkAt(this, lastTouchX, lastTouchY)
            if (link != null && !controller.isSelecting()) {
                wasLinkLongPressed = true
                linkActions.showMenu(link, this)
            } else {
                onLongClick()
            }
            true
        }
        setOnClickListener { onClick() }
    }

    bindInfo(message, style)
    root.setOnClickListener { onClick() }
    root.setOnLongClickListener {
        onLongClick()
        true
    }
}

private fun ItemMessageTextBinding.bindInfo(message: Message, style: BubbleTextStyle) {
    val context = root.context
    messageTextInfo.apply {
        text = context.getMessageInfoText(message)
        setTextColor(style.infoColor)
        setTextSize(TypedValue.COMPLEX_UNIT_PX, style.textSizePx * INFO_TEXT_SCALE)
        val statusIcon = message.getSentStatusIcon()?.let {
            AppCompatResources.getDrawable(context, it)?.mutate()?.apply {
                applyColorFilter(style.infoColor)
                setBounds(0, 0, lineHeight, lineHeight)
            }
        }
        setCompoundDrawables(null, null, statusIcon, null)
    }
}

/** A scheduled message is in italics, with a clock after it. */
private fun TextView.showScheduled(message: Message, style: BubbleTextStyle) {
    val font = FontHelper.getTypeface(context)
    typeface = if (message.isScheduled) Typeface.create(font, Typeface.ITALIC) else font
    val scheduledIcon = if (message.isScheduled) {
        AppCompatResources.getDrawable(context, org.fossify.commons.R.drawable.ic_clock_vector)?.mutate()?.apply {
            applyColorFilter(style.textColor)
            setBounds(0, 0, lineHeight, lineHeight)
        }
    } else {
        null
    }
    setCompoundDrawables(null, null, scheduledIcon, null)
}
