package org.fossify.messages.extensions

import android.content.Context
import org.fossify.commons.extensions.getSharedPrefs
import org.fossify.messages.R
import org.fossify.messages.helpers.OtpCodeDetector
import org.fossify.messages.helpers.QUICK_REPLIES
import org.fossify.messages.helpers.QUICK_REPLIES_IN_NOTIFICATIONS
import org.fossify.messages.helpers.QUICK_REPLY_USES
import org.fossify.messages.helpers.ReplyContext
import org.fossify.messages.helpers.ReplyContextDetector
import org.json.JSONArray
import org.json.JSONObject

/** The user's ready-made replies, in their order. Until edited, a few defaults in the app's language. */
var Context.quickReplies: List<String>
    get() {
        val json = getSharedPrefs().getString(QUICK_REPLIES, null)
            ?: return resources.getStringArray(R.array.default_quick_replies).toList()
        val array = JSONArray(json)
        return List(array.length()) { array.getString(it) }
    }
    set(replies) {
        val array = JSONArray()
        replies.map { it.trim() }.filter { it.isNotEmpty() }.distinct().forEach { array.put(it) }
        getSharedPrefs().edit().putString(QUICK_REPLIES, array.toString()).apply()
    }

/** Whether notifications offer suggested replies under their reply field. */
var Context.showQuickRepliesInNotifications: Boolean
    get() = getSharedPrefs().getBoolean(QUICK_REPLIES_IN_NOTIFICATIONS, true)
    set(show) = getSharedPrefs().edit().putBoolean(QUICK_REPLIES_IN_NOTIFICATIONS, show).apply()

/** Replies fitting [receivedMessage], such as "Yes" and "No" for a question. */
fun Context.getContextualReplies(receivedMessage: String?): List<String> {
    if (receivedMessage.isNullOrBlank() || OtpCodeDetector.findCode(receivedMessage) != null) {
        return emptyList()
    }

    return ReplyContextDetector.detect(receivedMessage)
        .flatMap { resources.getStringArray(getRepliesArray(it)).toList() }
        .distinctBy { it.lowercase() }
}

/** The user's quick replies, the most used first. */
fun Context.getQuickRepliesByUse(): List<String> {
    val uses = getQuickReplyUses()
    return quickReplies.sortedByDescending { uses.optInt(it, 0) }
}

/**
 * Up to [max] replies for [receivedMessage]: the fitting ones first, then the most used quick
 * replies. None for verification codes, which are not answered.
 */
fun Context.getSuggestedReplies(receivedMessage: String?, max: Int): List<String> {
    if (receivedMessage != null && OtpCodeDetector.findCode(receivedMessage) != null) {
        return emptyList()
    }

    return (getContextualReplies(receivedMessage) + getQuickRepliesByUse())
        .distinctBy { it.lowercase() }
        .take(max)
}

/** Counts a use of [reply], so often used replies come first. */
fun Context.recordQuickReplyUse(reply: String) {
    val uses = getQuickReplyUses()
    uses.put(reply, uses.optInt(reply, 0) + 1)
    getSharedPrefs().edit().putString(QUICK_REPLY_USES, uses.toString()).apply()
}

private fun Context.getQuickReplyUses(): JSONObject {
    return JSONObject(getSharedPrefs().getString(QUICK_REPLY_USES, null) ?: "{}")
}

private fun getRepliesArray(context: ReplyContext) = when (context) {
    ReplyContext.WHERE_ARE_YOU -> R.array.replies_where_are_you
    ReplyContext.CALL -> R.array.replies_call
    ReplyContext.THANKS -> R.array.replies_thanks
    ReplyContext.GOOD_NIGHT -> R.array.replies_good_night
    ReplyContext.CONGRATS -> R.array.replies_congrats
    ReplyContext.APOLOGY -> R.array.replies_apology
    ReplyContext.GREETING -> R.array.replies_greeting
    ReplyContext.QUESTION -> R.array.replies_question
}
