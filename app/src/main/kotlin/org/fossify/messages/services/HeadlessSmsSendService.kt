package org.fossify.messages.services

import android.app.Service
import android.content.Intent
import android.net.Uri
import com.klinker.android.send_message.Settings
import org.fossify.messages.messaging.sendMessageCompat

class HeadlessSmsSendService : Service() {
    override fun onBind(intent: Intent?) = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        try {
            val addresses = getRecipients(intent?.data)
            val text = intent?.getStringExtra(Intent.EXTRA_TEXT)
            if (!text.isNullOrEmpty() && addresses.isNotEmpty()) {
                val subId = Settings.DEFAULT_SUBSCRIPTION_ID
                sendMessageCompat(text, addresses, subId, emptyList())
            }
        } catch (ignored: Exception) {
        }

        stopSelf(startId)
        return START_NOT_STICKY
    }

    private fun getRecipients(uri: Uri?): List<String> {
        // the scheme specific part is already decoded and excludes the sms/smsto/mms/mmsto scheme
        val recipients = uri?.schemeSpecificPart?.substringBefore('?') ?: return emptyList()
        return recipients
            .split(',', ';')
            .map { it.trim() }
            .filter { it.isNotEmpty() }
    }
}
