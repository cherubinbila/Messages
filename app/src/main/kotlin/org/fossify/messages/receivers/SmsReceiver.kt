package org.fossify.messages.receivers

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Telephony
import android.telephony.SmsMessage
import android.util.Log
import org.fossify.commons.extensions.baseConfig
import org.fossify.commons.extensions.getMyContactsCursor
import org.fossify.commons.extensions.isNumberBlocked
import org.fossify.commons.helpers.ContactLookupResult
import org.fossify.commons.helpers.SimpleContactsHelper
import org.fossify.commons.helpers.ensureBackgroundThread
import org.fossify.commons.models.PhoneNumber
import org.fossify.commons.models.SimpleContact
import org.fossify.messages.extensions.config
import org.fossify.messages.extensions.getConversations
import org.fossify.messages.extensions.getNameFromAddress
import org.fossify.messages.extensions.getNotificationBitmap
import org.fossify.messages.extensions.getThreadId
import org.fossify.messages.extensions.insertNewSMS
import org.fossify.messages.extensions.insertOrUpdateConversation
import org.fossify.messages.extensions.messagesDB
import org.fossify.messages.extensions.saveSpamMessage
import org.fossify.messages.extensions.shouldUnarchive
import org.fossify.messages.extensions.showReceivedMessageNotification
import org.fossify.messages.extensions.updateConversationArchivedStatus
import org.fossify.messages.helpers.ReceiverUtils.isMessageFilteredOut
import org.fossify.messages.helpers.refreshConversations
import org.fossify.messages.helpers.refreshMessages
import org.fossify.messages.models.Message
import org.fossify.messages.models.SpamMessage

class SmsReceiver : BroadcastReceiver() {

    // Catching everything is deliberate: a crash would kill the process and lose the SMS.
    @Suppress("TooGenericExceptionCaught")
    override fun onReceive(context: Context, intent: Intent) {
        val pending = goAsync()
        val appContext = context.applicationContext

        ensureBackgroundThread {
            try {
                val parts = getMessageParts(intent)
                if (parts.isEmpty()) return@ensureBackgroundThread

                // this is how it has always worked, but need to revisit this.
                val address = parts.last().originatingAddress.orEmpty()
                if (address.isBlank()) return@ensureBackgroundThread
                val subject = parts.last().pseudoSubject.orEmpty()
                val status = parts.last().status
                val body = buildString { parts.forEach { append(it.messageBody.orEmpty()) } }
                // when the SMS center got the message from the sender, i.e. when it was sent
                val dateSent = parts.first().timestampMillis

                val date = System.currentTimeMillis()
                val subscriptionId = intent.getIntExtra("subscription", -1)

                // a blocked message must never reach the SMS provider, at most our own spam folder
                val blockReason = getBlockReason(appContext, address, body)
                if (blockReason != null) {
                    val spamMessage = SpamMessage(
                        address = address,
                        body = body,
                        date = date,
                        dateSent = dateSent,
                        subscriptionId = subscriptionId,
                        reason = blockReason
                    )
                    keepAsSpamIfEnabled(appContext, spamMessage)
                    return@ensureBackgroundThread
                }

                val threadId = appContext.getThreadId(address)

                handleMessageSync(
                    context = appContext,
                    address = address,
                    subject = subject,
                    body = body,
                    date = date,
                    dateSent = dateSent,
                    threadId = threadId,
                    subscriptionId = subscriptionId,
                    status = status
                )
            } catch (e: Exception) {
                // a crash would kill the process and the SMS with it, as nothing else stores it
                Log.e(TAG, "Failed to handle an incoming SMS", e)
            } finally {
                pending.finish()
            }
        }
    }

    /** Returns why the message must be blocked, as a [SpamMessage] reason, or null if it is allowed. */
    private fun getBlockReason(context: Context, address: String, body: String): Int? = when {
        isMessageFilteredOut(context, body) -> SpamMessage.REASON_BLOCKED_KEYWORD
        context.isNumberBlocked(address) -> SpamMessage.REASON_BLOCKED_NUMBER
        context.baseConfig.blockUnknownNumbers && isUnknownNumber(context, address) ->
            SpamMessage.REASON_UNKNOWN_NUMBER

        else -> null
    }

    /** Without the setting, blocked messages are dropped. Nothing is notified either way. */
    private fun keepAsSpamIfEnabled(context: Context, spamMessage: SpamMessage) {
        if (context.config.keepBlockedMessagesInSpam) {
            context.saveSpamMessage(spamMessage)
        }
    }

    private fun isUnknownNumber(context: Context, address: String): Boolean {
        val result = context.getMyContactsCursor(favoritesOnly = false, withPhoneNumbersOnly = true)
            .use { SimpleContactsHelper(context).existsSync(address, it) }
        return result == ContactLookupResult.NotFound
    }

    /** A malformed PDU gives a null part, or no parts at all. */
    private fun getMessageParts(intent: Intent): List<SmsMessage> {
        return Telephony.Sms.Intents.getMessagesFromIntent(intent)?.filterNotNull().orEmpty()
    }

    private fun handleMessageSync(
        context: Context,
        address: String,
        subject: String,
        body: String,
        date: Long,
        dateSent: Long,
        read: Int = 0,
        threadId: Long,
        type: Int = Telephony.Sms.MESSAGE_TYPE_INBOX,
        subscriptionId: Int,
        status: Int
    ) {
        val newMessageId = context.insertNewSMS(
            address = address,
            subject = subject,
            body = body,
            date = date,
            read = read,
            threadId = threadId,
            type = type,
            subscriptionId = subscriptionId,
            dateSent = dateSent
        )

        context.getConversations(threadId).firstOrNull()?.let { conv ->
            runCatching { context.insertOrUpdateConversation(conv) }
        }

        // looked up only once the message is stored, so that a failure here can't lose it
        val photoUri = SimpleContactsHelper(context).getPhotoUriFromPhoneNumber(address)
        val bitmap = context.getNotificationBitmap(photoUri)

        val senderName = context.getMyContactsCursor(favoritesOnly = false, withPhoneNumbersOnly = true).use {
            context.getNameFromAddress(address, it)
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

        val message = Message(
            id = newMessageId,
            body = body,
            type = type,
            status = status,
            participants = arrayListOf(participant),
            date = (date / 1000).toInt(),
            read = false,
            threadId = threadId,
            isMMS = false,
            attachment = null,
            senderPhoneNumber = address,
            senderName = senderName,
            senderPhotoUri = photoUri,
            subscriptionId = subscriptionId,
            dateSent = (dateSent / 1000).toInt()
        )

        context.messagesDB.insertOrUpdate(message)

        if (context.shouldUnarchive()) {
            context.updateConversationArchivedStatus(threadId, false)
        }

        refreshMessages()
        refreshConversations()
        context.showReceivedMessageNotification(
            messageId = newMessageId,
            isMms = false,
            address = address,
            senderName = senderName,
            body = body,
            threadId = threadId,
            bitmap = bitmap
        )
    }

    companion object {
        private const val TAG = "SmsReceiver"
    }
}
