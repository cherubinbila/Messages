package org.fossify.messages.dialogs

import android.app.Activity
import org.fossify.commons.models.RadioItem
import org.fossify.messages.ui.dialogs.ChoiceDialog
import org.fossify.messages.ui.dialogs.DialogChoice
import org.fossify.messages.ui.dialogs.showComposeDialog

/**
 * A list of [items] to pick one from, drawn with Compose, the one with [checkedItemId] marked.
 * [callback] gets the value picked; [cancelCallback] runs when the dialog is closed without a
 * pick. Takes the place of the Fossify dialog of the same name.
 */
class RadioGroupDialog(
    activity: Activity,
    items: List<RadioItem>,
    checkedItemId: Int = -1,
    titleId: Int = 0,
    cancelCallback: (() -> Unit)? = null,
    callback: (newValue: Any) -> Unit,
) {
    init {
        val title = titleId.takeIf { it != 0 }?.let(activity::getString)
        activity.showComposeDialog { dismiss ->
            val choices = items.map { item ->
                DialogChoice(item.title, item.id == checkedItemId) {
                    dismiss()
                    callback(item.value)
                }
            }
            ChoiceDialog(
                title = title,
                choices = choices,
                onDismiss = {
                    dismiss()
                    cancelCallback?.invoke()
                },
            )
        }
    }
}
