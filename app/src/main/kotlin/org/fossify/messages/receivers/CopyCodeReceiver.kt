package org.fossify.messages.receivers

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import org.fossify.commons.extensions.notificationManager
import org.fossify.commons.helpers.ensureBackgroundThread
import org.fossify.messages.extensions.conversationsDB
import org.fossify.messages.extensions.copyOtpCode
import org.fossify.messages.extensions.markThreadMessagesRead
import org.fossify.messages.helpers.OTP_CODE
import org.fossify.messages.helpers.THREAD_ID
import org.fossify.messages.helpers.refreshConversations

/** Copies the one-time code of a notification, then marks its conversation read. */
class CopyCodeReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val code = intent.getStringExtra(OTP_CODE) ?: return
        val threadId = intent.getLongExtra(THREAD_ID, 0L)

        context.copyOtpCode(code)

        context.notificationManager.cancel(threadId.hashCode())
        val pendingResult = goAsync()
        ensureBackgroundThread {
            try {
                context.markThreadMessagesRead(threadId)
                context.conversationsDB.markRead(threadId)
                refreshConversations()
            } finally {
                pendingResult.finish()
            }
        }
    }
}
