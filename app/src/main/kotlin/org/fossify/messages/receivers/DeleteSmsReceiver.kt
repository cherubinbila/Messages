package org.fossify.messages.receivers

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import org.fossify.commons.extensions.notificationManager
import org.fossify.commons.helpers.ensureBackgroundThread
import org.fossify.messages.extensions.deleteMessage
import org.fossify.messages.extensions.updateLastConversationMessage
import org.fossify.messages.helpers.IS_MMS
import org.fossify.messages.helpers.MESSAGE_ID
import org.fossify.messages.helpers.NOTIFICATION_MMS_IDS
import org.fossify.messages.helpers.NOTIFICATION_SMS_IDS
import org.fossify.messages.helpers.THREAD_ID
import org.fossify.messages.helpers.refreshConversations
import org.fossify.messages.helpers.refreshMessages

/** Deletes every message shown in a new message notification. */
class DeleteSmsReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val threadId = intent.getLongExtra(THREAD_ID, 0L)
        val smsIds = getMessageIds(intent, NOTIFICATION_SMS_IDS, isMms = false)
        val mmsIds = getMessageIds(intent, NOTIFICATION_MMS_IDS, isMms = true)
        context.notificationManager.cancel(threadId.hashCode())
        ensureBackgroundThread {
            smsIds.forEach { context.deleteMessage(it, isMMS = false) }
            mmsIds.forEach { context.deleteMessage(it, isMMS = true) }
            context.updateLastConversationMessage(threadId)
            refreshMessages()
            refreshConversations()
        }
    }

    private fun getMessageIds(intent: Intent, key: String, isMms: Boolean): LongArray {
        intent.getLongArrayExtra(key)?.let { return it }

        // notifications posted before the ids were stored only carry the newest message
        val messageId = intent.getLongExtra(MESSAGE_ID, 0L)
        val isMessageMms = intent.getBooleanExtra(IS_MMS, false)
        return if (messageId > 0L && isMessageMms == isMms) longArrayOf(messageId) else LongArray(0)
    }
}
