package org.fossify.messages.dialogs

import org.fossify.commons.activities.BaseSimpleActivity
import org.fossify.messages.R
import org.fossify.messages.extensions.config
import org.fossify.messages.ui.dialogs.TextInputDialog
import org.fossify.messages.ui.dialogs.TextInputSpec
import org.fossify.messages.ui.dialogs.showComposeDialog

/** Adds a blocked keyword, or changes [originalKeyword]; [callback] runs once it is saved. */
class AddBlockedKeywordDialog(
    activity: BaseSimpleActivity,
    originalKeyword: String? = null,
    callback: () -> Unit,
) {
    init {
        val spec = TextInputSpec(
            title = null,
            label = activity.getString(R.string.keyword),
            initial = originalKeyword.orEmpty(),
        )
        activity.showComposeDialog { dismiss ->
            TextInputDialog(
                spec = spec,
                onSave = { keyword ->
                    if (originalKeyword != null && keyword != originalKeyword) {
                        activity.config.removeBlockedKeyword(originalKeyword)
                    }
                    if (keyword.isNotBlank()) {
                        activity.config.addBlockedKeyword(keyword)
                    }
                    callback()
                    true
                },
                onDismiss = dismiss,
            )
        }
    }
}
