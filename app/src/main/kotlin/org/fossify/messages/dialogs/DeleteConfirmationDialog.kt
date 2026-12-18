package org.fossify.messages.dialogs

import android.app.Activity
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import org.fossify.messages.R
import org.fossify.messages.ui.dialogs.DialogButton
import org.fossify.messages.ui.dialogs.showComposeDialog

/**
 * Asks before deleting messages; with [showSkipRecycleBinOption], a box to delete them for good
 * instead of moving them to the recycle bin. [callback] gets whether the box was ticked.
 */
class DeleteConfirmationDialog(
    activity: Activity,
    private val message: String,
    private val showSkipRecycleBinOption: Boolean,
    private val callback: (skipRecycleBin: Boolean) -> Unit,
) {
    init {
        activity.showComposeDialog { dismiss ->
            var skipBin by remember { mutableStateOf(false) }
            AlertDialog(
                onDismissRequest = dismiss,
                confirmButton = {
                    DialogButton(stringResource(org.fossify.commons.R.string.yes), {
                        dismiss()
                        callback(skipBin)
                    })
                },
                dismissButton = { DialogButton(stringResource(org.fossify.commons.R.string.no), dismiss) },
                text = {
                    Column {
                        Text(message)
                        if (showSkipRecycleBinOption) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 12.dp)
                                    .toggleable(skipBin, role = Role.Checkbox) { skipBin = it },
                            ) {
                                Checkbox(checked = skipBin, onCheckedChange = null)
                                Text(
                                    stringResource(R.string.skip_the_recycle_bin_messages),
                                    modifier = Modifier.padding(start = 12.dp),
                                )
                            }
                        }
                    }
                },
            )
        }
    }
}
