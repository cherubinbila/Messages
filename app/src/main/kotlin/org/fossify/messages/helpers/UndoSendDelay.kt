package org.fossify.messages.helpers

import android.app.Activity
import android.content.Context
import org.fossify.messages.dialogs.RadioGroupDialog
import org.fossify.commons.models.RadioItem
import org.fossify.messages.R
import org.fossify.messages.extensions.config

@Suppress("MagicNumber")
private val UNDO_SEND_DELAYS = listOf(0, 3, 5, 10)

/** Lets the user pick how long a message waits after "Send", to be able to undo it. */
fun Activity.pickUndoSendDelay(onPicked: () -> Unit) {
    val items = UNDO_SEND_DELAYS.mapTo(ArrayList()) { RadioItem(it, getUndoSendDelayText(it), it) }
    RadioGroupDialog(this, items, config.undoSendDelay) {
        config.undoSendDelay = it as Int
        onPicked()
    }
}

fun Context.getUndoSendDelayText(seconds: Int): String = if (seconds <= 0) {
    getString(R.string.undo_send_disabled)
} else {
    resources.getQuantityString(R.plurals.undo_send_seconds, seconds, seconds)
}
