package org.fossify.messages.helpers

import android.content.Context
import org.fossify.messages.extensions.getMessages
import org.fossify.messages.models.Message

/** How far back a conversation is read for its details: plenty for years of messages. */
private const val SCAN_LIMIT = 5000

/** A conversation's messages, oldest first, scheduled ones included. Slow: call it off the main thread. */
fun Context.readConversation(threadId: Long): List<Message> =
    getMessages(threadId, includeScheduledMessages = true, limit = SCAN_LIMIT)

/** What [messages] hold besides their text: pictures, files, contacts and links. */
fun sharedContentOf(messages: List<Message>): SharedContent {
    val attachments = messages.flatMap { message ->
        message.attachment?.attachments.orEmpty().map {
            SharedAttachment(it.uriString, it.mimetype, it.filename, message.date)
        }
    }
    val bodies = messages.filter { it.body.isNotBlank() }.map { it.date to it.body }
    return collectSharedContent(attachments, bodies)
}
