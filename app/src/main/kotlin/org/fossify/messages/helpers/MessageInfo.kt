package org.fossify.messages.helpers

import android.content.Context
import android.provider.Telephony
import org.fossify.messages.R
import org.fossify.messages.extensions.config
import org.fossify.commons.extensions.getTimeFormat
import org.fossify.messages.models.Message
import org.joda.time.DateTime

private const val MIN_SHOWN_SENT_DELAY_SECS = 60
private const val MILLIS_PER_SECOND = 1000L

/**
 * The message time. For a received message that the sender sent noticeably earlier (e.g. while
 * this phone was off), the time it was sent is added: "14:30 · sent at 14:02".
 */
fun Context.getMessageInfoText(message: Message): String {
    val star = if (isMessageStarred(message)) "★ " else ""
    val time = star + DateTime(message.millis()).toString(getTimeFormat())
    val sentDelay = message.date - message.dateSent
    if (!message.isReceivedMessage() || message.dateSent <= 0 || sentDelay < MIN_SHOWN_SENT_DELAY_SECS) {
        return time
    }

    val sent = DateTime(message.dateSent * MILLIS_PER_SECOND)
    val sentText = if (sent.withTimeAtStartOfDay() == DateTime(message.millis()).withTimeAtStartOfDay()) {
        getString(R.string.message_sent_at_time, sent.toString(getTimeFormat()))
    } else {
        val format = "${config.dateFormat} ${getTimeFormat()}"
        getString(R.string.message_sent_on_date, sent.toString(format))
    }
    return "$time · $sentText"
}

/** The ticks of a sent message: one once sent, two once delivered. */
fun Message.getSentStatusIcon(): Int? {
    if (isReceivedMessage() || isScheduled || type != Telephony.Sms.MESSAGE_TYPE_SENT) {
        return null
    }

    return if (status == Telephony.Sms.STATUS_COMPLETE) {
        R.drawable.ic_check_double_vector
    } else {
        org.fossify.commons.R.drawable.ic_check_vector
    }
}
