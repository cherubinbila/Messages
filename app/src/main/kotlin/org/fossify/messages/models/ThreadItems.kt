package org.fossify.messages.models

/**
 * Thread item representations for the main thread recyclerview. [Message] is also a [ThreadItem]
 */
sealed class ThreadItem {
    data class ThreadDateTime(val date: Int, val simID: String) : ThreadItem()
    data class ThreadError(
        val messageId: Long,
        val messageText: String,
        val reason: String? = null,
        val willRetry: Boolean = false,
    ) : ThreadItem()
    data class ThreadSending(val messageId: Long) : ThreadItem()

    /** The reactions shown under the message whose provider key is [messageKey]. */
    data class ThreadReactions(
        val messageKey: Long,
        val reactions: List<String>,
        val isReceived: Boolean,
    ) : ThreadItem()
}
