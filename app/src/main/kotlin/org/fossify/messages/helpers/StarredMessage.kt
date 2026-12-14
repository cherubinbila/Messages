package org.fossify.messages.helpers

import android.content.Context
import android.provider.Telephony.Mms
import android.provider.Telephony.Sms
import android.util.Log
import androidx.core.content.edit
import org.fossify.commons.extensions.getSharedPrefs
import org.fossify.messages.models.Message
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

/**
 * Messages starred to be found again easily. What the list shows is kept with each one, so the
 * list opens fast; messages deleted since are dropped from it.
 */
data class StarredMessage(
    val id: Long,
    val isMms: Boolean,
    val threadId: Long,
    val title: String,
    val body: String,
    val photoUri: String,
    val date: Int,
    val isReceived: Boolean,
) {
    /** The same key as [Message.getProviderKey]. */
    val key get() = (id shl 1) or if (isMms) 1L else 0L

    fun toJson(): JSONObject = JSONObject()
        .put("id", id)
        .put("mms", isMms)
        .put("thread", threadId)
        .put("title", title)
        .put("body", body)
        .put("photo", photoUri)
        .put("date", date)
        .put("received", isReceived)

    companion object {
        fun fromJson(json: JSONObject) = StarredMessage(
            id = json.getLong("id"),
            isMms = json.getBoolean("mms"),
            threadId = json.getLong("thread"),
            title = json.getString("title"),
            body = json.getString("body"),
            photoUri = json.optString("photo"),
            date = json.getInt("date"),
            isReceived = json.optBoolean("received", true),
        )
    }
}

private const val STARRED_MESSAGES = "starred_messages"
private const val TAG = "StarredMessages"
private val lock = Any()

@Volatile
private var cachedKeys: Set<Long>? = null

/** The starred messages, the most recent first. */
fun Context.getStarredMessages(): List<StarredMessage> = synchronized(lock) {
    val json = getSharedPrefs().getString(STARRED_MESSAGES, null) ?: return emptyList()
    try {
        val array = JSONArray(json)
        (0 until array.length()).map { StarredMessage.fromJson(array.getJSONObject(it)) }
    } catch (e: JSONException) {
        Log.w(TAG, "Unreadable starred messages", e)
        emptyList()
    }
}

fun Context.isMessageStarred(message: Message): Boolean {
    val keys = cachedKeys ?: getStarredMessages().mapTo(HashSet()) { it.key }.also { cachedKeys = it }
    return message.getProviderKey() in keys
}

/** Stars [messages], shown in the list under [title], or removes their star. */
fun Context.setMessagesStarred(messages: List<Message>, title: String, starred: Boolean) = synchronized(lock) {
    val keys = messages.mapTo(HashSet()) { it.getProviderKey() }
    val others = getStarredMessages().filterNot { it.key in keys }
    val added = if (starred) {
        messages.map {
            StarredMessage(
                it.id, it.isMMS, it.threadId, title, it.body, it.senderPhotoUri, it.date, it.isReceivedMessage()
            )
        }
    } else {
        emptyList()
    }
    saveStarredMessages((added + others).sortedByDescending { it.date })
}

/** Drops the starred messages deleted since they were starred. Run it off the main thread. */
fun Context.forgetDeletedStarredMessages() = synchronized(lock) {
    val starred = getStarredMessages()
    val existing = starred.filter { messageExists(it) }
    if (existing.size != starred.size) saveStarredMessages(existing)
}

/** Whether [message] still exists. True when the system can't tell, so no star is lost to an error. */
private fun Context.messageExists(message: StarredMessage): Boolean {
    val uri = if (message.isMms) Mms.CONTENT_URI else Sms.CONTENT_URI
    return try {
        contentResolver.query(uri, arrayOf(Sms._ID), "${Sms._ID} = ?", arrayOf(message.id.toString()), null)
            ?.use { it.count > 0 } ?: true
    } catch (e: SecurityException) {
        Log.w(TAG, "Can't check starred message ${message.id}", e)
        true
    }
}

private fun Context.saveStarredMessages(messages: List<StarredMessage>) {
    val array = JSONArray()
    messages.forEach { array.put(it.toJson()) }
    getSharedPrefs().edit { putString(STARRED_MESSAGES, array.toString()) }
    cachedKeys = messages.mapTo(HashSet()) { it.key }
}
