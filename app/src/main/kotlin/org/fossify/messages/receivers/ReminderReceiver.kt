package org.fossify.messages.receivers

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import org.fossify.messages.helpers.getReminderId
import org.fossify.messages.helpers.showReminder

/** Shows a "Remind me later" reminder when its time has come. */
class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        context.showReminder(getReminderId(intent))
    }
}
