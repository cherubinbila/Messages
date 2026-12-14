package org.fossify.messages.receivers

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.provider.Telephony.Sms
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ProcessLifecycleOwner
import org.fossify.commons.extensions.getMyContactsCursor
import org.fossify.commons.helpers.ensureBackgroundThread
import org.fossify.messages.extensions.getMessageRecipientAddress
import org.fossify.messages.extensions.getNameFromAddress
import org.fossify.messages.extensions.getThreadId
import org.fossify.messages.extensions.messagesDB
import org.fossify.messages.extensions.messagingUtils
import org.fossify.messages.extensions.notificationHelper
import org.fossify.messages.helpers.forgetSmsAutoRetry
import org.fossify.messages.helpers.queueSmsAutoRetry
import org.fossify.messages.helpers.refreshConversations
import org.fossify.messages.helpers.refreshMessages

/** Handles updating databases and states when a SMS message is sent. */
class SmsStatusSentReceiver : SendStatusReceiver() {

    // Multipart SMS get one callback per part. Only the first failed part of a send attempt
    // reports the error, so a 4-part SMS doesn't show 4 toasts and 4 notifications.
    private var isAlreadyFailed = false

    override fun updateAndroidDatabase(context: Context, intent: Intent, receiverResultCode: Int) {
        val messageUri: Uri? = intent.data
        val messagingUtils = context.messagingUtils

        val isSuccess = receiverResultCode == Activity.RESULT_OK
        val type = if (isSuccess) Sms.MESSAGE_TYPE_SENT else Sms.MESSAGE_TYPE_FAILED
        if (!isSuccess) {
            isAlreadyFailed = messagingUtils.isSmsMessageFailed(messageUri)
        }
        // Multipart SMS report one callback per part, in no guaranteed order.
        // A successful part must never override a failed one.
        messagingUtils.updateSmsMessageSendingStatus(
            messageUri = messageUri,
            type = type,
            keepFailed = isSuccess,
            errorCode = if (isSuccess) null else receiverResultCode
        )
        if (isAlreadyFailed) {
            return
        }

        messagingUtils.maybeShowErrorToast(
            resultCode = receiverResultCode,
            errorCode = intent.getIntExtra(EXTRA_ERROR_CODE, NO_ERROR_CODE),
            noDefault = intent.getBooleanExtra(EXTRA_NO_DEFAULT, false)
        )
    }

    override fun updateAppDatabase(context: Context, intent: Intent, receiverResultCode: Int) {
        val messageUri = intent.data
        if (messageUri != null) {
            val messageId = messageUri.lastPathSegment?.toLong() ?: 0L
            ensureBackgroundThread {
                if (receiverResultCode == Activity.RESULT_OK) {
                    context.messagesDB.updateTypeUnless(
                        id = messageId,
                        type = Sms.MESSAGE_TYPE_SENT,
                        excludedType = Sms.MESSAGE_TYPE_FAILED
                    )
                    // a part of a multipart SMS can succeed while another one failed
                    if (!context.messagingUtils.isSmsMessageFailed(messageUri)) {
                        context.forgetSmsAutoRetry(messageId)
                    }
                } else {
                    // Only the first failed part plans a new try, and the user hears of the
                    // failure only once the automatic tries are over
                    if (!isAlreadyFailed && !context.queueSmsAutoRetry(messageId, receiverResultCode)) {
                        showSendingFailedNotification(context, messageId)
                    }
                    context.messagesDB.updateType(messageId, Sms.MESSAGE_TYPE_FAILED)
                }
                refreshMessages()
                refreshConversations()
            }
        }
    }

    private fun showSendingFailedNotification(context: Context, messageId: Long) {
        Handler(Looper.getMainLooper()).post {
            if (ProcessLifecycleOwner.get().lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
                return@post
            }
            ensureBackgroundThread {
                val address = context.getMessageRecipientAddress(messageId)
                val threadId = context.getThreadId(address)
                val recipientName = context.getMyContactsCursor(favoritesOnly = false, withPhoneNumbersOnly = true)
                    .use { context.getNameFromAddress(address, it) }
                context.notificationHelper.showSendingFailedNotification(recipientName, threadId, messageId)
            }
        }
    }
}
