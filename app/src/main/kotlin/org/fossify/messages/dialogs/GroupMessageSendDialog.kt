package org.fossify.messages.dialogs

import android.app.Activity
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import org.fossify.messages.R
import org.fossify.messages.ui.dialogs.DialogButton
import org.fossify.messages.ui.dialogs.showComposeDialog

/**
 * Asks whether a message to several people goes as one group MMS or as separate messages.
 * [onDismiss] runs when the dialog closes, then [callback] with the choice if one was made.
 */
class GroupMessageSendDialog(
    private val activity: Activity,
    private val callback: (sendAsGroupMms: Boolean) -> Unit,
    private val onDismiss: () -> Unit,
) {
    init {
        activity.showComposeDialog { dismiss ->
            val close = { choice: Boolean? ->
                dismiss()
                onDismiss()
                choice?.let(callback)
            }
            AlertDialog(
                onDismissRequest = { close(null) },
                confirmButton = { DialogButton(activity.getString(R.string.group_mms), { close(true) }) },
                dismissButton = { DialogButton(activity.getString(R.string.separate_messages), { close(false) }) },
                title = { Text(activity.getString(R.string.send_group_message)) },
                text = { Text(activity.getString(R.string.group_message_send_description)) },
            )
        }
    }
}
