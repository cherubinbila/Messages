package org.fossify.messages.dialogs

import android.app.Activity
import android.content.DialogInterface.BUTTON_NEUTRAL
import android.content.DialogInterface.BUTTON_POSITIVE
import org.fossify.commons.extensions.getAlertDialogBuilder
import org.fossify.commons.extensions.setupDialogStuff
import org.fossify.commons.extensions.showKeyboard
import org.fossify.commons.extensions.toast
import org.fossify.messages.R
import org.fossify.messages.databinding.DialogSmscBinding
import org.fossify.messages.extensions.cleanSmscAddress
import org.fossify.messages.extensions.getCustomSmsc
import org.fossify.messages.extensions.isValidSmscAddress
import org.fossify.messages.extensions.setCustomSmsc

/**
 * Edits the service center address the app uses to send SMS from one SIM. An empty value means
 * the SIM's own address, [simSmsc], which is shown as a hint when it can be read.
 */
class SmscDialog(
    private val activity: Activity,
    private val subId: Int,
    private val simLabel: String,
    private val simSmsc: String?,
    private val callback: () -> Unit,
) {
    init {
        val binding = DialogSmscBinding.inflate(activity.layoutInflater)
        binding.smscInputLayout.helperText = if (simSmsc != null) {
            activity.getString(R.string.smsc_sim_value, simSmsc)
        } else {
            activity.getString(R.string.smsc_sim_value_unknown)
        }
        binding.smscEditText.setText(activity.getCustomSmsc(subId))
        simSmsc?.let { binding.smscInputLayout.placeholderText = it }

        activity.getAlertDialogBuilder()
            .setPositiveButton(org.fossify.commons.R.string.ok, null)
            .setNeutralButton(R.string.smsc_use_sim_default, null)
            .setNegativeButton(org.fossify.commons.R.string.cancel, null)
            .apply {
                activity.setupDialogStuff(binding.root, this, titleText = simLabel) { alertDialog ->
                    alertDialog.showKeyboard(binding.smscEditText)
                    alertDialog.getButton(BUTTON_POSITIVE).setOnClickListener {
                        val address = cleanSmscAddress(binding.smscEditText.text.toString())
                        if (address.isNotEmpty() && !isValidSmscAddress(address)) {
                            activity.toast(R.string.smsc_invalid)
                            return@setOnClickListener
                        }

                        activity.setCustomSmsc(subId, address)
                        callback()
                        alertDialog.dismiss()
                    }
                    alertDialog.getButton(BUTTON_NEUTRAL).setOnClickListener {
                        activity.setCustomSmsc(subId, "")
                        callback()
                        alertDialog.dismiss()
                    }
                }
            }
    }
}
