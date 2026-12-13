package org.fossify.messages.extensions

import android.content.ContentValues
import org.fossify.messages.models.Message

inline fun <T> List<T>.indexOfFirstOrNull(predicate: (T) -> Boolean): Int? {
    var index = 0
    for (item in this) {
        if (predicate(item))
            return index
        index++
    }
    return null
}

fun Map<String, Any>.toContentValues(): ContentValues {
    val contentValues = ContentValues()
    for (item in entries) {
        when (val value = item.value) {
            is String -> contentValues.put(item.key, value)
            is Byte -> contentValues.put(item.key, value)
            is Short -> contentValues.put(item.key, value)
            is Int -> contentValues.put(item.key, value)
            is Long -> contentValues.put(item.key, value)
            is Float -> contentValues.put(item.key, value)
            is Double -> contentValues.put(item.key, value)
            is Boolean -> contentValues.put(item.key, value)
            is ByteArray -> contentValues.put(item.key, value)
        }
    }

    return contentValues
}

fun <T> Collection<T>.toArrayList() = ArrayList(this)

inline fun <T> Collection<T>.filterNotInByKey(
    existing: List<T>,
    crossinline key: (T) -> Long
): ArrayList<T> {
    if (isEmpty()) return arrayListOf()
    if (existing.isEmpty()) {
        return ArrayList(this)
    }

    val seen = HashSet<Long>(existing.size * 2)
    for (item in existing) {
        seen.add(key(item))
    }

    return filter { seen.add(key(it)) }.toArrayList()
}

fun Collection<Message>.toSortedMessages(): List<Message> {
    return ArrayList(this).apply { sortBy { it.date } }
}

/**
 * Merges [latestPage], the newest messages of a thread just fetched, into the loaded messages ([this]).
 *
 * [snapshot] is the loaded list as it was when the fetch started. Messages added or changed locally
 * since then (a different instance than in [snapshot]) are kept as they are, and messages removed
 * locally since then stay removed, as the page may predate those changes. Otherwise the page wins
 * for its own date range: its messages replace the loaded ones, and loaded messages it no longer
 * contains were deleted. Loaded messages older than the page (older pages the user scrolled to) are
 * kept when [keepOlderMessages] is set.
 */
fun List<Message>.mergeLatestPage(
    snapshot: List<Message>,
    latestPage: List<Message>,
    keepOlderMessages: Boolean,
): List<Message> {
    val snapshotById = snapshot.associateBy { it.getStableId() }
    val currentIds = mapTo(HashSet()) { it.getStableId() }
    val keepUpToDate = if (keepOlderMessages) {
        latestPage.filterNot { it.isScheduled }.minOfOrNull { it.date }
    } else {
        null
    }
    val merged = LinkedHashMap<Long, Message>()
    val olderMessages = ArrayList<Message>()
    for (message in this) {
        val id = message.getStableId()
        if (snapshotById[id] !== message) {
            merged[id] = message
        } else if (keepUpToDate != null && !message.isScheduled && message.date <= keepUpToDate) {
            olderMessages.add(message)
        }
    }

    for (message in latestPage) {
        val id = message.getStableId()
        val isRemovedLocally = id in snapshotById && id !in currentIds
        if (!isRemovedLocally && id !in merged) {
            merged[id] = message
        }
    }

    for (message in olderMessages) {
        val id = message.getStableId()
        if (id !in merged) {
            merged[id] = message
        }
    }
    return merged.values.toSortedMessages()
}
