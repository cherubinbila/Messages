package org.fossify.messages.helpers

import android.app.Activity
import android.content.Context
import android.view.View
import android.widget.TextView
import org.fossify.commons.dialogs.RadioGroupDialog
import org.fossify.commons.models.RadioItem
import org.fossify.messages.R
import org.fossify.messages.extensions.config

@Suppress("MagicNumber")
private val UNDO_SEND_DELAYS = listOf(0, 3, 5, 10)

/** Lets the user pick how long a message waits after "Send", to be able to undo it. */
fun Activity.setupUndoSendDelaySetting(holder: View, value: TextView) {
    value.text = getUndoSendDelayText(config.undoSendDelay)
    holder.setOnClickListener {
        val items = UNDO_SEND_DELAYS.mapTo(ArrayList()) { RadioItem(it, getUndoSendDelayText(it), it) }
        RadioGroupDialog(this, items, config.undoSendDelay) {
            config.undoSendDelay = it as Int
            value.text = getUndoSendDelayText(it)
        }
    }
}

private fun Context.getUndoSendDelayText(seconds: Int) = if (seconds <= 0) {
    getString(R.string.undo_send_disabled)
} else {
    resources.getQuantityString(R.plurals.undo_send_seconds, seconds, seconds)
}
