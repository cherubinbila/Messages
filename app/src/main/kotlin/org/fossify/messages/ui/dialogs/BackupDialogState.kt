package org.fossify.messages.ui.dialogs

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties

/**
 * What an export or import dialog shows: its [title], the SMS and MMS boxes with their labels,
 * and while the work runs, [busy], which locks the dialog under a progress bar.
 */
class BackupDialogState(
    val title: String,
    val smsLabel: String,
    val mmsLabel: String,
    sms: Boolean,
    mms: Boolean,
) {
    var sms by mutableStateOf(sms)
    var mms by mutableStateOf(mms)
    var busy by mutableStateOf(false)
}

/** The export or import of messages: what to take, [extra] fields above, then OK. */
@Composable
fun BackupDialog(
    state: BackupDialogState,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    extra: @Composable () -> Unit = {},
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(dismissOnBackPress = !state.busy, dismissOnClickOutside = !state.busy),
        confirmButton = {
            TextButton(onClick = onConfirm, enabled = !state.busy) {
                Text(stringResource(org.fossify.commons.R.string.ok))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !state.busy) {
                Text(stringResource(org.fossify.commons.R.string.cancel))
            }
        },
        title = { Text(state.title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (state.busy) {
                    LinearProgressIndicator(Modifier.fillMaxWidth().padding(bottom = 8.dp))
                }
                extra()
                CheckRow(state.smsLabel, state.sms, !state.busy) { state.sms = it }
                CheckRow(state.mmsLabel, state.mms, !state.busy) { state.mms = it }
            }
        },
    )
}

@Composable
private fun CheckRow(label: String, checked: Boolean, enabled: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .toggleable(checked, enabled = enabled, role = Role.Checkbox, onValueChange = onChange)
            .padding(vertical = 4.dp),
    ) {
        Checkbox(checked = checked, onCheckedChange = null, enabled = enabled)
        Text(label, modifier = Modifier.padding(start = 12.dp))
    }
}
