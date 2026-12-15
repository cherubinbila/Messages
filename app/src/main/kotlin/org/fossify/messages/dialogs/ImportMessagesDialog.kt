package org.fossify.messages.dialogs

import android.net.Uri
import org.fossify.commons.extensions.toast
import org.fossify.commons.helpers.ensureBackgroundThread
import org.fossify.messages.R
import org.fossify.messages.activities.SimpleActivity
import org.fossify.messages.extensions.config
import org.fossify.messages.helpers.MessagesImporter
import org.fossify.messages.models.ImportResult
import org.fossify.messages.ui.dialogs.BackupDialog
import org.fossify.messages.ui.dialogs.BackupDialogState
import org.fossify.messages.ui.dialogs.showComposeDialog

/** Asks whether to import the SMS, the MMS or both from [uri], then imports under a progress bar. */
class ImportMessagesDialog(
    private val activity: SimpleActivity,
    private val uri: Uri,
) {
    private val config = activity.config
    private val state = BackupDialogState(
        title = activity.getString(R.string.import_messages),
        smsLabel = activity.getString(R.string.import_sms),
        mmsLabel = activity.getString(R.string.import_mms),
        sms = config.importSms,
        mms = config.importMms,
    )

    init {
        activity.showComposeDialog { dismiss ->
            BackupDialog(state = state, onConfirm = { confirm(dismiss) }, onDismiss = dismiss)
        }
    }

    private fun confirm(dismiss: () -> Unit) {
        if (state.busy) {
            return
        }
        if (!state.sms && !state.mms) {
            activity.toast(R.string.no_option_selected)
            return
        }
        state.busy = true
        activity.toast(org.fossify.commons.R.string.importing)
        config.importSms = state.sms
        config.importMms = state.mms
        ensureBackgroundThread {
            MessagesImporter(activity).restoreMessages(uri) {
                handleParseResult(it)
                activity.runOnUiThread { dismiss() }
            }
        }
    }

    private fun handleParseResult(result: ImportResult) {
        activity.toast(
            when (result) {
                ImportResult.IMPORT_OK -> org.fossify.commons.R.string.importing_successful
                ImportResult.IMPORT_PARTIAL -> org.fossify.commons.R.string.importing_some_entries_failed
                ImportResult.IMPORT_FAIL -> org.fossify.commons.R.string.importing_failed
                else -> org.fossify.commons.R.string.no_items_found
            }
        )
    }
}
