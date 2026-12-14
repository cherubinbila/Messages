package org.fossify.messages.extensions

import android.annotation.SuppressLint
import android.content.Context
import android.provider.Telephony.Mms
import android.provider.Telephony.Sms
import androidx.core.net.toUri
import org.fossify.commons.extensions.getLongValue
import org.fossify.commons.extensions.getStringValue
import org.fossify.commons.extensions.queryCursor
import org.fossify.commons.helpers.isQPlus
import org.fossify.messages.helpers.SearchTextMatcher
import org.fossify.messages.models.ThreadSearchHit

private const val MMS_IDS_PER_QUERY = 500
private const val MILLIS_PER_SECOND = 1000L

/**
 * The messages of [threadId] containing [query], newest first. Reads the whole history from
 * the system, not only the messages the app already loaded. Run it off the main thread.
 */
fun Context.searchThreadMessages(threadId: Long, query: String): List<ThreadSearchHit> {
    val normalizedQuery = SearchTextMatcher.normalizeQuery(query)
    if (normalizedQuery.isEmpty()) return emptyList()

    val hits = searchThreadSms(threadId, normalizedQuery) + searchThreadMms(threadId, normalizedQuery)
    return hits.sortedByDescending { it.dateMillis }
}

private fun Context.searchThreadSms(threadId: Long, normalizedQuery: String): List<ThreadSearchHit> {
    val hits = ArrayList<ThreadSearchHit>()
    val projection = arrayOf(Sms._ID, Sms.BODY, Sms.DATE)
    val selection = "${Sms.THREAD_ID} = ?"
    queryCursor(Sms.CONTENT_URI, projection, selection, arrayOf(threadId.toString())) { cursor ->
        val body = cursor.getStringValue(Sms.BODY) ?: return@queryCursor
        if (SearchTextMatcher.contains(body, normalizedQuery)) {
            hits.add(ThreadSearchHit(cursor.getLongValue(Sms._ID), false, cursor.getLongValue(Sms.DATE), body))
        }
    }
    return hits
}

@SuppressLint("NewApi")
private fun Context.searchThreadMms(threadId: Long, normalizedQuery: String): List<ThreadSearchHit> {
    // MMS dates are stored in seconds, SMS dates in milliseconds
    val datesById = HashMap<Long, Long>()
    val selection = "${Mms.THREAD_ID} = ?"
    queryCursor(Mms.CONTENT_URI, arrayOf(Mms._ID, Mms.DATE), selection, arrayOf(threadId.toString())) { cursor ->
        datesById[cursor.getLongValue(Mms._ID)] = cursor.getLongValue(Mms.DATE) * MILLIS_PER_SECOND
    }
    if (datesById.isEmpty()) return emptyList()

    val partsUri = if (isQPlus()) Mms.Part.CONTENT_URI else "content://mms/part".toUri()
    val textsById = HashMap<Long, StringBuilder>()
    datesById.keys.chunked(MMS_IDS_PER_QUERY).forEach { ids ->
        val partSelection = "${Mms.Part.CONTENT_TYPE} = 'text/plain' AND " +
            "${Mms.Part.MSG_ID} IN (${ids.joinToString(",")})"
        queryCursor(partsUri, arrayOf(Mms.Part.MSG_ID, Mms.Part.TEXT), partSelection) { cursor ->
            val text = cursor.getStringValue(Mms.Part.TEXT) ?: return@queryCursor
            textsById.getOrPut(cursor.getLongValue(Mms.Part.MSG_ID)) { StringBuilder() }.append(text).append('\n')
        }
    }

    return textsById
        .map { (id, text) -> ThreadSearchHit(id, true, datesById[id] ?: 0L, text.toString().trimEnd()) }
        .filter { SearchTextMatcher.contains(it.body, normalizedQuery) }
}
