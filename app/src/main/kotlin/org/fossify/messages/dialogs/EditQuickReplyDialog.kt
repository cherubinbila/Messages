package org.fossify.messages.dialogs

import android.app.Activity
import androidx.appcompat.app.AlertDialog
import org.fossify.commons.extensions.getAlertDialogBuilder
import org.fossify.commons.extensions.setupDialogStuff
import org.fossify.commons.extensions.showKeyboard
import org.fossify.commons.extensions.value
import org.fossify.messages.R
import org.fossify.messages.databinding.DialogEditQuickReplyBinding

/**
 * Adds a quick reply, or edits [originalReply]. [callback] gets the new text, or null when the
 * reply is deleted.
 */
class EditQuickReplyDialog(
    activity: Activity,
    originalReply: String?,
    callback: (String?) -> Unit,
) {
    init {
        val binding = DialogEditQuickReplyBinding.inflate(activity.layoutInflater)
        originalReply?.let { binding.quickReplyEdittext.setText(it) }

        activity.getAlertDialogBuilder()
            .setPositiveButton(org.fossify.commons.R.string.ok, null)
            .setNegativeButton(org.fossify.commons.R.string.cancel, null)
            .apply {
                if (originalReply != null) {
                    setNeutralButton(org.fossify.commons.R.string.delete) { _, _ -> callback(null) }
                }
            }
            .apply {
                val title = if (originalReply == null) R.string.add_quick_reply else R.string.edit_quick_reply
                activity.setupDialogStuff(binding.root, this, title) { alertDialog ->
                    alertDialog.showKeyboard(binding.quickReplyEdittext)
                    alertDialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                        val reply = binding.quickReplyEdittext.value.trim()
                        if (reply.isNotEmpty()) {
                            callback(reply)
                        }
                        alertDialog.dismiss()
                    }
                }
            }
    }
}
