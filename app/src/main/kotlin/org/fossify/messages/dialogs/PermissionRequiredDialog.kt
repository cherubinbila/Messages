package org.fossify.messages.dialogs

import android.app.Activity
import org.fossify.messages.ui.dialogs.MessageDialog
import org.fossify.messages.ui.dialogs.showComposeDialog

/**
 * Explains why a permission is needed; [positiveActionCallback] runs on "Grant permission",
 * [negativeActionCallback] on cancel. Takes the place of the Fossify dialog of the same name.
 */
class PermissionRequiredDialog(
    activity: Activity,
    textId: Int,
    private val positiveActionCallback: () -> Unit,
    private val negativeActionCallback: (() -> Unit)? = null,
) {
    init {
        val title = activity.getString(org.fossify.commons.R.string.permission_required)
        val text = activity.getString(textId)
        val grant = activity.getString(org.fossify.commons.R.string.grant_permission)
        val cancel = activity.getString(org.fossify.commons.R.string.cancel)
        activity.showComposeDialog { dismiss ->
            MessageDialog(
                title = title,
                message = text,
                confirmText = grant,
                cancelText = cancel,
                onConfirm = {
                    dismiss()
                    positiveActionCallback()
                },
                onDismiss = {
                    dismiss()
                    negativeActionCallback?.invoke()
                },
            )
        }
    }
}
