package org.fossify.messages.dialogs

import android.app.Activity
import org.fossify.messages.R
import org.fossify.messages.ui.dialogs.TextInputDialog
import org.fossify.messages.ui.dialogs.TextInputSpec
import org.fossify.messages.ui.dialogs.showComposeDialog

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
        val title = if (originalReply == null) R.string.add_quick_reply else R.string.edit_quick_reply
        val spec = TextInputSpec(
            title = activity.getString(title),
            label = activity.getString(R.string.quick_reply),
            initial = originalReply.orEmpty(),
            multiLine = true,
            deleteText = originalReply?.let { activity.getString(org.fossify.commons.R.string.delete) },
        )
        activity.showComposeDialog { dismiss ->
            TextInputDialog(
                spec = spec,
                onSave = { text ->
                    text.trim().takeIf { it.isNotEmpty() }?.let(callback)
                    true
                },
                onDismiss = dismiss,
                onDelete = { callback(null) },
            )
        }
    }
}
