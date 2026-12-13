package org.fossify.messages.receivers

import android.content.BroadcastReceiver
import android.content.ClipData
import android.content.ClipDescription
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.PersistableBundle
import org.fossify.commons.extensions.notificationManager
import org.fossify.commons.extensions.toast
import org.fossify.commons.helpers.ensureBackgroundThread
import org.fossify.commons.helpers.isTiramisuPlus
import org.fossify.messages.R
import org.fossify.messages.extensions.conversationsDB
import org.fossify.messages.extensions.markThreadMessagesRead
import org.fossify.messages.helpers.OTP_CODE
import org.fossify.messages.helpers.THREAD_ID
import org.fossify.messages.helpers.refreshConversations

/** Copies the one-time code of a notification, then marks its conversation read. */
class CopyCodeReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val code = intent.getStringExtra(OTP_CODE) ?: return
        val threadId = intent.getLongExtra(THREAD_ID, 0L)

        val clip = ClipData.newPlainText(context.getString(R.string.code), code)
        if (isTiramisuPlus()) {
            // Keeps the code out of the clipboard preview Android shows
            clip.description.extras = PersistableBundle().apply {
                putBoolean(ClipDescription.EXTRA_IS_SENSITIVE, true)
            }
        }
        context.getSystemService(ClipboardManager::class.java).setPrimaryClip(clip)

        // Android 13 and later confirms the copy itself
        if (!isTiramisuPlus()) {
            context.toast(R.string.code_copied)
        }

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
