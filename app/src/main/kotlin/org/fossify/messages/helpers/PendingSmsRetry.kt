package org.fossify.messages.helpers

import android.content.Context
import android.util.Log
import androidx.core.content.edit
import org.fossify.commons.extensions.getSharedPrefs
import org.json.JSONArray
import org.json.JSONObject

private const val PENDING_SMS_RETRIES = "pending_sms_retries"

/** A failed SMS waiting to be sent again by itself, see queueSmsAutoRetry. */
internal data class PendingSmsRetry(val messageId: Long, val attempts: Int, val firstFailedAt: Long) {
    fun isExhausted(now: Long) = attempts >= MAX_AUTO_RETRIES || now - firstFailedAt > GIVE_UP_AFTER_MILLIS

    fun toJson(): JSONObject = JSONObject()
        .put("id", messageId)
        .put("attempts", attempts)
        .put("since", firstFailedAt)

    companion object {
        fun fromJson(json: JSONObject) = PendingSmsRetry(
            messageId = json.getLong("id"),
            attempts = json.getInt("attempts"),
            firstFailedAt = json.getLong("since")
        )
    }
}

internal fun Context.loadPendingRetries(): List<PendingSmsRetry> {
    val json = getSharedPrefs().getString(PENDING_SMS_RETRIES, null) ?: return emptyList()
    return try {
        val array = JSONArray(json)
        (0 until array.length()).map { PendingSmsRetry.fromJson(array.getJSONObject(it)) }
    } catch (e: org.json.JSONException) {
        Log.w("SmsAutoRetry", "Unreadable pending retries", e)
        emptyList()
    }
}

internal fun Context.savePendingRetries(pending: List<PendingSmsRetry>) {
    val array = JSONArray()
    pending.forEach { array.put(it.toJson()) }
    getSharedPrefs().edit(commit = true) { putString(PENDING_SMS_RETRIES, array.toString()) }
}
