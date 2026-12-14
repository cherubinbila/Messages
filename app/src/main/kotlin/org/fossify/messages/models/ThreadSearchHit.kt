package org.fossify.messages.models

/** A message of a conversation whose text matches a search. */
data class ThreadSearchHit(val id: Long, val isMms: Boolean, val dateMillis: Long, val body: String) {
    /** The same key as [org.fossify.messages.models.Message.getProviderKey]. */
    fun getProviderKey(): Long = (id shl 1) or if (isMms) 1L else 0L
}
