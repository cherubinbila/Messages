package org.fossify.messages.dialogs

import org.fossify.commons.activities.BaseSimpleActivity
import org.fossify.commons.extensions.getCurrentFormattedDateTime
import org.fossify.commons.extensions.getParentPath
import org.fossify.commons.extensions.internalStoragePath
import org.fossify.commons.extensions.isAValidFilename
import org.fossify.commons.extensions.toast
import org.fossify.messages.R
import org.fossify.messages.extensions.config
import org.fossify.messages.helpers.BLOCKED_KEYWORDS_EXPORT_EXTENSION
import org.fossify.messages.ui.dialogs.TextInputDialog
import org.fossify.messages.ui.dialogs.TextInputSpec
import org.fossify.messages.ui.dialogs.showComposeDialog
import java.io.File

/** Asks the name of the file the blocked keywords are exported to; [callback] gets that file. */
class ExportBlockedKeywordsDialog(
    activity: BaseSimpleActivity,
    path: String,
    callback: (file: File) -> Unit,
) {
    init {
        val folder = path.ifEmpty { activity.internalStoragePath }
        val spec = TextInputSpec(
            title = activity.getString(R.string.export_blocked_keywords),
            label = activity.getString(org.fossify.commons.R.string.filename_without_txt),
            initial = "${activity.getString(R.string.blocked_keywords)}_${activity.getCurrentFormattedDateTime()}",
        )
        activity.showComposeDialog { dismiss ->
            TextInputDialog(
                spec = spec,
                onSave = { filename ->
                    when {
                        filename.isEmpty() -> activity.toast(org.fossify.commons.R.string.empty_name)
                        !filename.isAValidFilename() -> activity.toast(org.fossify.commons.R.string.invalid_name)
                        else -> {
                            val file = File(folder, "$filename$BLOCKED_KEYWORDS_EXPORT_EXTENSION")
                            activity.config.lastBlockedKeywordExportPath = file.absolutePath.getParentPath()
                            callback(file)
                        }
                    }
                    filename.isNotEmpty() && filename.isAValidFilename()
                },
                onDismiss = dismiss,
            )
        }
    }
}
