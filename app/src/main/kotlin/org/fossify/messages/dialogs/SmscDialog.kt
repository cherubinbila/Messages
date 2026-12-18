package org.fossify.messages.dialogs

import android.app.Activity
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import org.fossify.commons.extensions.toast
import org.fossify.messages.R
import org.fossify.messages.extensions.cleanSmscAddress
import org.fossify.messages.extensions.getCustomSmsc
import org.fossify.messages.extensions.isValidSmscAddress
import org.fossify.messages.extensions.setCustomSmsc
import org.fossify.messages.ui.dialogs.DialogButton
import org.fossify.messages.ui.dialogs.showComposeDialog

/**
 * Edits the service center address the app uses to send SMS from one SIM. An empty value means
 * the SIM's own address, [simSmsc], which is shown under the field when it can be read.
 */
class SmscDialog(
    private val activity: Activity,
    private val subId: Int,
    private val simLabel: String,
    private val simSmsc: String?,
    private val callback: () -> Unit,
) {
    // Properties, not locals of init: the Compose compiler loses locals of init captured in a nested lambda
    private val helper = if (simSmsc != null) {
        activity.getString(R.string.smsc_sim_value, simSmsc)
    } else {
        activity.getString(R.string.smsc_sim_value_unknown)
    }
    private val initial = activity.getCustomSmsc(subId)

    init {
        activity.showComposeDialog { dismiss ->
            var address by remember { mutableStateOf(initial) }
            val focus = remember { FocusRequester() }
            LaunchedEffect(Unit) { focus.requestFocus() }
            AlertDialog(
                onDismissRequest = dismiss,
                confirmButton = {
                    DialogButton(activity.getString(org.fossify.commons.R.string.ok), {
                        if (save(address)) dismiss()
                    })
                },
                dismissButton = {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        DialogButton(activity.getString(R.string.smsc_use_sim_default), {
                            save("")
                            dismiss()
                        })
                        DialogButton(activity.getString(org.fossify.commons.R.string.cancel), dismiss)
                    }
                },
                title = { Text(simLabel) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        Text(activity.getString(R.string.smsc_description))
                        OutlinedTextField(
                            value = address,
                            onValueChange = { address = it },
                            label = { Text(activity.getString(R.string.smsc_address)) },
                            placeholder = simSmsc?.let { { Text(it) } },
                            supportingText = { Text(helper) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            modifier = Modifier.fillMaxWidth().focusRequester(focus),
                        )
                    }
                },
            )
        }
    }

    /** Saves [typed], or refuses it with a message when it is not a valid address. */
    private fun save(typed: String): Boolean {
        val address = cleanSmscAddress(typed)
        if (address.isNotEmpty() && !isValidSmscAddress(address)) {
            activity.toast(R.string.smsc_invalid)
            return false
        }
        activity.setCustomSmsc(subId, address)
        callback()
        return true
    }
}
