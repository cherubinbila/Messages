package org.fossify.messages.dialogs

import android.app.Activity
import org.fossify.messages.ui.dialogs.MessageDialog
import org.fossify.messages.ui.dialogs.showComposeDialog

/**
 * A question with a yes and a no, drawn with Compose; [callback] runs on yes. [negative] 0 shows
 * only the yes. Takes the place of the Fossify dialog of the same name.
 */
class ConfirmationDialog(
    activity: Activity,
    message: String = "",
    messageId: Int = org.fossify.commons.R.string.proceed_with_deletion,
    positive: Int = org.fossify.commons.R.string.yes,
    negative: Int = org.fossify.commons.R.string.no,
    callback: () -> Unit,
) {
    init {
        val text = message.ifEmpty { activity.getString(messageId) }
        val confirmText = activity.getString(positive)
        val cancelText = negative.takeIf { it != 0 }?.let(activity::getString)
        activity.showComposeDialog { dismiss ->
            MessageDialog(
                message = text,
                confirmText = confirmText,
                cancelText = cancelText,
                onConfirm = {
                    dismiss()
                    callback()
                },
                onDismiss = dismiss,
            )
        }
    }
}
