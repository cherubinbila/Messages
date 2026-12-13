package org.fossify.messages.receivers

import android.annotation.SuppressLint
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Handler
import android.os.Looper
import androidx.core.app.RemoteInput
import org.fossify.commons.extensions.showErrorToast
import org.fossify.commons.helpers.SimpleContactsHelper
import org.fossify.commons.helpers.ensureBackgroundThread
import org.fossify.messages.extensions.*
import org.fossify.messages.helpers.REPLY
import org.fossify.messages.helpers.THREAD_ID
import org.fossify.messages.helpers.THREAD_NUMBER
import org.fossify.messages.messaging.sendMessageCompat

class DirectReplyReceiver : BroadcastReceiver() {
    @SuppressLint("MissingPermission")
    override fun onReceive(context: Context, intent: Intent) {
        val address = intent.getStringExtra(THREAD_NUMBER)
        val threadId = intent.getLongExtra(THREAD_ID, 0L)
        var body = RemoteInput.getResultsFromIntent(intent)?.getCharSequence(REPLY)?.toString() ?: return
        if (body in context.quickReplies) {
            context.recordQuickReplyUse(body)
        }

        body = context.removeDiacriticsIfNeeded(body)

        if (address != null) {
            ensureBackgroundThread {
                var messageId = 0L
                try {
                    val subscriptionId = getReplySubscriptionId(context, address, threadId)
                    val addresses = getReplyAddresses(context, threadId, address)
                    context.sendMessageCompat(body, addresses, subscriptionId, emptyList())
                    val message = context.getMessages(
                        threadId = threadId, includeScheduledMessages = false, limit = 1
                    ).lastOrNull()
                    if (message != null) {
                        context.messagesDB.insertOrUpdate(message)
                        messageId = message.id

                        context.updateLastConversationMessage(threadId)
                    }
                } catch (e: Exception) {
                    context.showErrorToast(e)
                }

                val photoUri = SimpleContactsHelper(context).getPhotoUriFromPhoneNumber(address)
                val bitmap = context.getNotificationBitmap(photoUri)
                Handler(Looper.getMainLooper()).post {
                    context.notificationHelper.showMessageNotification(
                        messageId = messageId,
                        isMms = false,
                        address = address,
                        body = body,
                        threadId = threadId,
                        bitmap = bitmap,
                        sender = null,
                        alertOnlyOnce = true
                    )
                }

                context.markThreadMessagesRead(threadId)
                context.conversationsDB.markRead(threadId)
            }
        }
    }

    /**
     * Same SIM choice as in the thread screen: the SIM picked for this number, else the SIM the
     * last message was received on, else null to use the system default.
     * Note that the stored preference is a subscription id, not an index in the SIM list.
     */
    @SuppressLint("MissingPermission")
    private fun getReplySubscriptionId(context: Context, address: String, threadId: Long): Int? {
        val availableSIMs = context.subscriptionManagerCompat().activeSubscriptionInfoList
        if (availableSIMs.isNullOrEmpty() || availableSIMs.size < 2) {
            return null
        }

        val preferredId = context.config.getUseSIMIdAtNumber(address)
        availableSIMs.firstOrNull { it.subscriptionId == preferredId }?.let {
            return it.subscriptionId
        }

        val lastMessage = context.getMessages(
            threadId = threadId, includeScheduledMessages = false, limit = 1
        ).lastOrNull()
        if (lastMessage?.isReceivedMessage() == true) {
            availableSIMs.firstOrNull { it.subscriptionId == lastMessage.subscriptionId }?.let {
                return it.subscriptionId
            }
        }

        return null
    }

    private fun getReplyAddresses(context: Context, threadId: Long, address: String): List<String> {
        if (threadId <= 0L) {
            return listOf(address)
        }

        val participants = context.getThreadParticipants(threadId, null).getAddresses()
        return if (participants.size > 1) participants else listOf(address)
    }
}
