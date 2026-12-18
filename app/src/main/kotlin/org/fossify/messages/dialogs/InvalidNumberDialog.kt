package org.fossify.messages.dialogs

import android.app.Activity
import org.fossify.messages.ui.dialogs.MessageDialog
import org.fossify.messages.ui.dialogs.showComposeDialog

/** Says why a number cannot be written to. */
class InvalidNumberDialog(activity: Activity, text: String) {
    init {
        val ok = activity.getString(org.fossify.commons.R.string.ok)
        activity.showComposeDialog { dismiss ->
            MessageDialog(message = text, confirmText = ok, cancelText = null, onConfirm = dismiss, onDismiss = dismiss)
        }
    }
}
