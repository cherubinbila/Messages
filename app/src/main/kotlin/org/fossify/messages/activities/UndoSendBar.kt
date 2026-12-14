package org.fossify.messages.activities

import android.os.Handler
import android.os.Looper
import android.view.View
import com.google.android.material.snackbar.Snackbar
import org.fossify.messages.R

/**
 * Holds a message back for a few seconds after "Send", with a countdown and an "Undo" button.
 * Only one message waits at a time: sending another one, or leaving the screen ([flush]),
 * sends the waiting one at once.
 */
class UndoSendBar(private val root: View, private val anchor: View) {

    private class Pending(val send: () -> Unit, val undo: () -> Unit, var secondsLeft: Int)

    private val handler = Handler(Looper.getMainLooper())
    private var pending: Pending? = null
    private var snackbar: Snackbar? = null

    private val tick = object : Runnable {
        override fun run() {
            val current = pending ?: return
            current.secondsLeft--
            if (current.secondsLeft <= 0) {
                flush()
            } else {
                snackbar?.setText(getText(current.secondsLeft))
                handler.postDelayed(this, SECOND_MILLIS)
            }
        }
    }

    fun schedule(seconds: Int, send: () -> Unit, undo: () -> Unit) {
        flush()
        val current = Pending(send, undo, seconds)
        pending = current
        snackbar = Snackbar.make(root, getText(seconds), Snackbar.LENGTH_INDEFINITE)
            .setAnchorView(anchor)
            .setAction(org.fossify.commons.R.string.undo) { resolve(current, sendIt = false) }
            .addCallback(object : Snackbar.Callback() {
                override fun onDismissed(transientBottomBar: Snackbar, event: Int) {
                    // Swiped away: no need to wait any longer
                    if (event == DISMISS_EVENT_SWIPE) {
                        resolve(current, sendIt = true)
                    }
                }
            })
            .apply { show() }
        handler.postDelayed(tick, SECOND_MILLIS)
    }

    /** Sends the waiting message now, if there is one. */
    fun flush() {
        pending?.let { resolve(it, sendIt = true) }
    }

    private fun resolve(current: Pending, sendIt: Boolean) {
        if (pending !== current) {
            return
        }
        pending = null
        handler.removeCallbacks(tick)
        snackbar?.dismiss()
        snackbar = null
        if (sendIt) current.send() else current.undo()
    }

    private fun getText(seconds: Int) = root.context.getString(R.string.sending_in, seconds)

    companion object {
        private const val SECOND_MILLIS = 1000L
    }
}
