package org.fossify.messages.helpers

import android.content.Context
import org.fossify.messages.extensions.config

object ReceiverUtils {

    fun isMessageFilteredOut(context: Context, body: String): Boolean {
        for (blockedKeyword in context.config.blockedKeywords) {
            // A blank keyword would match every message and silently drop it.
            if (blockedKeyword.isNotBlank() && body.contains(blockedKeyword, ignoreCase = true)) {
                return true
            }
        }

        return false
    }
}
