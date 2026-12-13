package org.fossify.messages.extensions

import android.content.Context
import android.provider.Telephony.Sms
import org.fossify.commons.extensions.getMyContactsCursor
import org.fossify.commons.helpers.MONTH_SECONDS
import org.fossify.commons.helpers.SimpleContactsHelper
import org.fossify.commons.helpers.ensureBackgroundThread
import org.fossify.commons.models.PhoneNumber
import org.fossify.commons.models.SimpleContact
import org.fossify.messages.helpers.refreshConversations
import org.fossify.messages.helpers.refreshMessages
import org.fossify.messages.helpers.refreshSpam
import org.fossify.messages.models.Message
import org.fossify.messages.models.SpamMessage

// spam messages are kept as long as recycle bin items
private const val SPAM_RETENTION_MS = MONTH_SECONDS * 1000L

/** Stores a blocked incoming SMS in the spam folder. Must be called on a background thread. */
fun Context.saveSpamMessage(spamMessage: SpamMessage) {
    spamMessagesDB.insert(spamMessage)
    refreshSpam()
}

/** Must be called on a background thread. */
fun Context.deleteSpamMessage(id: Long) {
    spamMessagesDB.delete(id)
    refreshSpam()
}

/** Must be called on a background thread. */
fun Context.emptySpamFolder() {
    spamMessagesDB.deleteAll()
    refreshSpam()
}

fun Context.deleteOldSpamMessages() {
    ensureBackgroundThread {
        runCatching {
            spamMessagesDB.deleteOlderThan(System.currentTimeMillis() - SPAM_RETENTION_MS)
        }
    }
}

/**
 * Moves a spam message to the regular conversations, as a read received SMS keeping its original dates.
 * Returns false if the SMS provider refused it, in which case it stays in the spam folder.
 * Must be called on a background thread.
 */
fun Context.restoreSpamMessage(spamMessage: SpamMessage): Boolean {
    val threadId = getThreadId(spamMessage.address)
    val newMessageId = insertNewSMS(
        address = spamMessage.address,
        subject = "",
        body = spamMessage.body,
        date = spamMessage.date,
        read = 1,
        threadId = threadId,
        type = Sms.MESSAGE_TYPE_INBOX,
        subscriptionId = spamMessage.subscriptionId,
        dateSent = spamMessage.dateSent
    )
    if (newMessageId == 0L) {
        return false
    }

    getConversations(threadId).firstOrNull()?.let { conv ->
        runCatching { insertOrUpdateConversation(conv) }
    }
    messagesDB.insertOrUpdate(buildRestoredMessage(spamMessage, newMessageId, threadId))
    if (shouldUnarchive()) {
        updateConversationArchivedStatus(threadId, false)
    }

    spamMessage.id?.let { spamMessagesDB.delete(it) }
    refreshMessages()
    refreshConversations()
    refreshSpam()
    return true
}

private fun Context.buildRestoredMessage(spamMessage: SpamMessage, messageId: Long, threadId: Long): Message {
    val address = spamMessage.address
    val photoUri = SimpleContactsHelper(this).getPhotoUriFromPhoneNumber(address)
    val senderName = getMyContactsCursor(favoritesOnly = false, withPhoneNumbersOnly = true).use {
        getNameFromAddress(address, it)
    }

    val participant = SimpleContact(
        rawId = 0,
        contactId = 0,
        name = senderName,
        photoUri = photoUri,
        phoneNumbers = arrayListOf(PhoneNumber(value = address, type = 0, label = "", normalizedNumber = address)),
        birthdays = ArrayList(),
        anniversaries = ArrayList()
    )

    return Message(
        id = messageId,
        body = spamMessage.body,
        type = Sms.MESSAGE_TYPE_INBOX,
        status = Sms.STATUS_NONE,
        participants = arrayListOf(participant),
        date = (spamMessage.date / 1000).toInt(),
        read = true,
        threadId = threadId,
        isMMS = false,
        attachment = null,
        senderPhoneNumber = address,
        senderName = senderName,
        senderPhotoUri = photoUri,
        subscriptionId = spamMessage.subscriptionId,
        dateSent = (spamMessage.dateSent / 1000).toInt()
    )
}
