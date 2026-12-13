package org.fossify.messages.helpers

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.text.Spannable
import android.text.SpannableString
import android.text.Spanned
import android.text.style.ClickableSpan
import android.text.style.URLSpan
import android.text.util.Linkify
import android.util.Log
import android.view.View
import android.widget.PopupMenu
import android.widget.TextView
import androidx.core.net.toUri
import androidx.core.text.util.LinkifyCompat
import org.fossify.commons.extensions.copyToClipboard
import org.fossify.commons.extensions.launchViewIntent
import org.fossify.commons.extensions.toast

private const val TAG = "MessageLinks"
private const val TEL_SCHEME = "tel:"
private const val MAILTO_SCHEME = "mailto:"

/** A link, e-mail address or phone number of a message, with the text it covers. */
class MessageLinkSpan(
    val url: String,
    private val onClick: (span: MessageLinkSpan, view: View) -> Unit,
) : ClickableSpan() {
    val isPhoneNumber get() = url.startsWith(TEL_SCHEME)

    override fun onClick(widget: View) = onClick(this, widget)
}

/**
 * Links the web addresses, e-mail addresses and phone numbers of [body]. Each link calls [onClick]
 * instead of opening right away, so that phone numbers can offer a menu.
 */
fun linkifyMessageBody(
    body: String,
    onClick: (span: MessageLinkSpan, view: View) -> Unit,
): Spannable {
    val spannable = SpannableString(body)
    LinkifyCompat.addLinks(
        spannable,
        Linkify.WEB_URLS or Linkify.EMAIL_ADDRESSES or Linkify.PHONE_NUMBERS
    )
    spannable.getSpans(0, spannable.length, URLSpan::class.java).forEach { urlSpan ->
        val start = spannable.getSpanStart(urlSpan)
        val end = spannable.getSpanEnd(urlSpan)
        spannable.removeSpan(urlSpan)
        spannable.setSpan(
            MessageLinkSpan(urlSpan.url, onClick),
            start,
            end,
            Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
        )
    }
    return spannable
}

/** The link under the point ([x], [y]) of [textView], relative to the view. */
fun findMessageLinkAt(textView: TextView, x: Float, y: Float): MessageLinkSpan? {
    val layout = textView.layout ?: return null
    val text = textView.text as? Spanned ?: return null
    val localX = x - textView.totalPaddingLeft + textView.scrollX
    val localY = y - textView.totalPaddingTop + textView.scrollY
    val line = layout.getLineForVertical(localY.toInt())
    if (localX < layout.getLineLeft(line) || localX > layout.getLineRight(line)) {
        return null
    }

    val offset = layout.getOffsetForHorizontal(line, localX)
    return text.getSpans(offset, offset, MessageLinkSpan::class.java).firstOrNull()
}

/** What a tap or long press on a link of a message does. */
class MessageLinkActions(private val activity: Activity) {

    /** A tap opens web and e-mail links, and shows the menu of phone numbers. */
    fun onClick(span: MessageLinkSpan, anchor: View) {
        if (span.isPhoneNumber) {
            showMenu(span, anchor)
        } else {
            activity.launchViewIntent(span.url)
        }
    }

    fun showMenu(span: MessageLinkSpan, anchor: View) {
        val shownText = getShownText(span, anchor)
        PopupMenu(activity, anchor).apply {
            if (span.isPhoneNumber) {
                menu.add(org.fossify.commons.R.string.call).setOnMenuItemClickListener {
                    startActivity(Intent(Intent.ACTION_DIAL, span.url.toUri()))
                    true
                }
                menu.add(org.fossify.commons.R.string.send_sms).setOnMenuItemClickListener {
                    val number = span.url.removePrefix(TEL_SCHEME)
                    val intent = Intent(Intent.ACTION_SENDTO, "smsto:$number".toUri())
                        .setPackage(activity.packageName)
                    startActivity(intent)
                    true
                }
            } else {
                menu.add(org.fossify.messages.R.string.open_link).setOnMenuItemClickListener {
                    activity.launchViewIntent(span.url)
                    true
                }
            }

            menu.add(org.fossify.commons.R.string.copy).setOnMenuItemClickListener {
                activity.copyToClipboard(shownText)
                true
            }

            if (!span.isPhoneNumber) {
                menu.add(org.fossify.commons.R.string.share).setOnMenuItemClickListener {
                    share(shownText)
                    true
                }
            }
            show()
        }
    }

    // The text as written in the message: "06 12 34 56 78" rather than "tel:0612345678"
    private fun getShownText(span: MessageLinkSpan, anchor: View): String {
        val text = (anchor as? TextView)?.text as? Spanned
        val start = text?.getSpanStart(span) ?: -1
        val end = text?.getSpanEnd(span) ?: -1
        return if (text != null && start in 0 until end) {
            text.substring(start, end)
        } else {
            span.url.removePrefix(TEL_SCHEME).removePrefix(MAILTO_SCHEME)
        }
    }

    private fun share(text: String) {
        val intent = Intent(Intent.ACTION_SEND)
            .setType("text/plain")
            .putExtra(Intent.EXTRA_TEXT, text)
        startActivity(Intent.createChooser(intent, activity.getString(org.fossify.commons.R.string.share)))
    }

    private fun startActivity(intent: Intent) {
        try {
            activity.startActivity(intent)
        } catch (e: ActivityNotFoundException) {
            Log.w(TAG, "No app for ${intent.action}", e)
            activity.toast(org.fossify.commons.R.string.no_app_found)
        }
    }
}
