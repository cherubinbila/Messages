package org.fossify.messages.dialogs

import android.net.Uri
import android.provider.DocumentsContract
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import org.fossify.commons.extensions.getCurrentFormattedDateTime
import org.fossify.commons.extensions.isAValidFilename
import org.fossify.commons.extensions.showErrorToast
import org.fossify.commons.extensions.toast
import org.fossify.commons.helpers.ensureBackgroundThread
import org.fossify.messages.R
import org.fossify.messages.activities.SimpleActivity
import org.fossify.messages.extensions.config
import org.fossify.messages.helpers.writeMessagesBackup
import org.fossify.messages.ui.dialogs.BackupDialog
import org.fossify.messages.ui.dialogs.BackupDialogState
import org.fossify.messages.ui.dialogs.showComposeDialog

/**
 * Asks what to export and the file's name, which [callback] gets to pick where to save it; the
 * file picked comes back to [exportMessages], which writes it under a progress bar.
 */
class ExportMessagesDialog(
    private val activity: SimpleActivity,
    private val callback: (fileName: String) -> Unit,
) {
    private val config = activity.config
    private val state = BackupDialogState(
        title = activity.getString(R.string.export_messages),
        smsLabel = activity.getString(R.string.export_sms),
        mmsLabel = activity.getString(R.string.export_mms),
        sms = config.exportSms,
        mms = config.exportMms,
    )
    private var fileName by mutableStateOf(
        "${activity.getString(R.string.messages)}_${activity.getCurrentFormattedDateTime()}"
    )
    private var dismiss: () -> Unit = {}

    init {
        activity.showComposeDialog { close ->
            dismiss = close
            BackupDialog(
                state = state,
                onConfirm = ::confirm,
                onDismiss = close,
            ) {
                OutlinedTextField(
                    value = fileName,
                    onValueChange = { fileName = it },
                    label = { Text(activity.getString(org.fossify.commons.R.string.filename_without_json)) },
                    singleLine = true,
                    enabled = !state.busy,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }

    private fun confirm() {
        config.exportSms = state.sms
        config.exportMms = state.mms
        when {
            fileName.isEmpty() -> activity.toast(org.fossify.commons.R.string.empty_name)
            fileName.isAValidFilename() -> callback(fileName)
            else -> activity.toast(org.fossify.commons.R.string.invalid_name)
        }
    }

    fun exportMessages(uri: Uri) {
        state.busy = true
        ensureBackgroundThread {
            var success = false
            try {
                val exportedCount = writeMessages(uri)
                if (exportedCount == 0) {
                    activity.toast(org.fossify.commons.R.string.no_entries_for_exporting)
                } else {
                    success = true
                    activity.toast(org.fossify.commons.R.string.exporting_successful)
                }
            } catch (e: Throwable) {
                activity.showErrorToast(e.toString())
            } finally {
                if (!success) {
                    // delete the file to avoid leaving behind an empty/corrupt file
                    try {
                        DocumentsContract.deleteDocument(activity.contentResolver, uri)
                    } catch (_: Exception) {
                        // ignored because we don't want to show two error messages
                    }
                }
                activity.runOnUiThread { dismiss() }
            }
        }
    }

    private fun writeMessages(uri: Uri): Int {
        return activity.contentResolver.openOutputStream(uri)!!.buffered().use { outputStream ->
            writeMessagesBackup(activity, outputStream, getSms = config.exportSms, getMms = config.exportMms)
        }
    }
}
