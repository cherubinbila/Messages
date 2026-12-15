package org.fossify.messages.ui.thread

import org.fossify.messages.models.Message
import org.fossify.messages.models.ThreadItem
import org.fossify.messages.models.ThreadItem.ThreadDateTime
import org.fossify.messages.models.ThreadItem.ThreadError
import org.fossify.messages.models.ThreadItem.ThreadReactions
import org.fossify.messages.models.ThreadItem.ThreadSending

/**
 * One key per item of a conversation, never twice the same: the list crashes on a repeated key.
 * An SMS and an MMS can share an id, and a date can come back, so a key seen before gets the
 * number of its repetition.
 */
fun threadItemKeys(items: List<ThreadItem>): List<String> {
    val seen = HashMap<String, Int>()
    return items.map { item ->
        val base = baseKey(item)
        val count = (seen[base] ?: 0) + 1
        seen[base] = count
        if (count == 1) base else "$base#$count"
    }
}

private fun baseKey(item: ThreadItem): String = when (item) {
    is Message -> "m${item.getStableId()}"
    is ThreadDateTime -> "d${item.date}_${item.simID}"
    is ThreadError -> "e${item.messageId}"
    is ThreadSending -> "s${item.messageId}"
    is ThreadReactions -> "r${item.messageKey}"
}
