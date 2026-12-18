package org.fossify.messages.helpers

import android.app.Activity
import android.content.Context
import android.text.format.DateUtils
import android.util.Log
import androidx.core.content.edit
import org.fossify.messages.dialogs.RadioGroupDialog
import org.fossify.commons.extensions.getSharedPrefs
import org.fossify.commons.extensions.getTimeFormat
import org.fossify.commons.extensions.toast
import org.fossify.commons.models.RadioItem
import org.fossify.messages.R
import org.fossify.messages.extensions.config
import org.joda.time.DateTime
import org.json.JSONException
import org.json.JSONObject
import java.util.concurrent.TimeUnit

/**
 * Conversations whose new messages arrive without a notification, for a while or until turned
 * back on. Stored as the time each mute ends, [MUTED_FOREVER] when it never does.
 */

private const val MUTED_CONVERSATIONS = "muted_conversations"
private const val MUTED_FOREVER = Long.MAX_VALUE
private const val TAG = "ConversationMute"

@Suppress("MagicNumber")
private val MUTE_DURATIONS = listOf(
    R.string.mute_one_hour to TimeUnit.HOURS.toMillis(1),
    R.string.mute_eight_hours to TimeUnit.HOURS.toMillis(8),
    R.string.mute_one_week to TimeUnit.DAYS.toMillis(7),
    R.string.mute_until_turned_on to MUTED_FOREVER,
)

/** The end of the mute of each muted conversation, by thread id. Ended mutes are left out. */
private fun Context.loadMutes(): Map<Long, Long> {
    val json = getSharedPrefs().getString(MUTED_CONVERSATIONS, null) ?: return emptyMap()
    val now = System.currentTimeMillis()
    return try {
        val mutes = JSONObject(json)
        mutes.keys().asSequence()
            .associate { it.toLong() to mutes.getLong(it) }
            .filterValues { it > now }
    } catch (e: JSONException) {
        Log.w(TAG, "Unreadable muted conversations", e)
        emptyMap()
    }
}

private fun Context.saveMutes(mutes: Map<Long, Long>) {
    val json = JSONObject()
    mutes.forEach { (threadId, until) -> json.put(threadId.toString(), until) }
    getSharedPrefs().edit { putString(MUTED_CONVERSATIONS, json.toString()) }
}

fun Context.isConversationMuted(threadId: Long) = threadId in loadMutes()

/** The ids of the muted conversations. */
fun Context.getMutedThreadIds(): Set<Long> = loadMutes().keys

fun Context.unmuteConversations(threadIds: Collection<Long>) {
    saveMutes(loadMutes() - threadIds.toSet())
}

/** Asks how long to mute [threadIds], mutes them and says until when. */
fun Activity.askMuteConversations(threadIds: Collection<Long>, callback: () -> Unit = {}) {
    val items = MUTE_DURATIONS.mapIndexedTo(ArrayList()) { index, (label, _) -> RadioItem(index, getString(label)) }
    RadioGroupDialog(this, items, titleId = R.string.mute_conversation) {
        val duration = MUTE_DURATIONS[it as Int].second
        val until = if (duration == MUTED_FOREVER) MUTED_FOREVER else System.currentTimeMillis() + duration
        saveMutes(loadMutes() + threadIds.associateWith { until })
        toast(getMutedUntilText(until))
        callback()
    }
}

private fun Context.getMutedUntilText(until: Long): String {
    if (until == MUTED_FOREVER) return getString(R.string.muted_until_turned_on)

    val end = DateTime(until)
    val format = if (DateUtils.isToday(until)) getTimeFormat() else "${config.dateFormat} ${getTimeFormat()}"
    return getString(R.string.muted_until, end.toString(format))
}
