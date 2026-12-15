package org.fossify.messages.dialogs

import android.app.Activity
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import org.fossify.messages.ui.dialogs.DialogButton
import org.fossify.messages.ui.dialogs.showComposeDialog

/** Shows a message's text to select and copy just a part of it. */
class SelectTextDialog(activity: Activity, private val text: String) {
    init {
        activity.showComposeDialog { dismiss ->
            AlertDialog(
                onDismissRequest = dismiss,
                confirmButton = { DialogButton(stringResource(org.fossify.commons.R.string.ok), dismiss) },
                text = {
                    SelectionContainer(Modifier.verticalScroll(rememberScrollState())) { Text(text) }
                },
            )
        }
    }
}
