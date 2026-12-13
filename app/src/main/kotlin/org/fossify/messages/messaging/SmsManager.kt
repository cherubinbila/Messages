package org.fossify.messages.messaging

import android.telephony.SmsManager
import com.klinker.android.send_message.Settings

@Suppress("DEPRECATION")
fun getSmsManager(subId: Int): SmsManager {
    if (subId != Settings.DEFAULT_SUBSCRIPTION_ID) {
        try {
            return SmsManager.getSmsManagerForSubscriptionId(subId)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
    return SmsManager.getDefault()
}
