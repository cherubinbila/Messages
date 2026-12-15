package org.fossify.messages.dialogs

import android.app.Activity
import org.fossify.commons.extensions.toast
import org.fossify.messages.R
import org.fossify.messages.models.Conversation
import org.fossify.messages.ui.dialogs.TextInputDialog
import org.fossify.messages.ui.dialogs.TextInputSpec
import org.fossify.messages.ui.dialogs.showComposeDialog

/** Gives the conversation a name of its own; an empty name is refused. */
class RenameConversationDialog(
    activity: Activity,
    conversation: Conversation,
    callback: (name: String) -> Unit,
) {
    init {
        val spec = TextInputSpec(
            title = activity.getString(R.string.rename_conversation),
            label = activity.getString(R.string.conversation_name),
            initial = if (conversation.usesCustomTitle) conversation.title else "",
            placeholder = conversation.title,
        )
        activity.showComposeDialog { dismiss ->
            TextInputDialog(
                spec = spec,
                onSave = { name ->
                    if (name.isEmpty()) {
                        activity.toast(org.fossify.commons.R.string.empty_name)
                        false
                    } else {
                        callback(name)
                        true
                    }
                },
                onDismiss = dismiss,
            )
        }
    }
}
