package org.fossify.messages.helpers

/**
 * Search hits newest first: by [date] (in seconds), then by [id] so hits of the same second keep
 * the order they arrived in.
 */
fun <T> List<T>.newestFirst(date: (T) -> Int, id: (T) -> Long): List<T> =
    sortedWith(compareByDescending(date).thenByDescending(id))
