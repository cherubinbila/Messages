package org.fossify.messages.dialogs

import android.app.Activity
import android.util.TypedValue
import android.view.Gravity
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.core.content.res.use
import org.fossify.commons.extensions.getAlertDialogBuilder
import org.fossify.commons.extensions.setupDialogStuff
import org.fossify.messages.R
import org.fossify.messages.helpers.SENDABLE_REACTIONS

/** Offers the reactions to send to a message, in one row of large emojis. */
class ReactionPickerDialog(activity: Activity, callback: (emoji: String) -> Unit) {
    private var dialog: AlertDialog? = null

    init {
        val padding = activity.resources.getDimensionPixelSize(org.fossify.commons.R.dimen.medium_margin)
        val row = LinearLayout(activity).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            setPadding(padding, padding * 2, padding, padding)
        }

        SENDABLE_REACTIONS.forEach { emoji ->
            row.addView(
                TextView(activity).apply {
                    text = emoji
                    gravity = Gravity.CENTER
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, EMOJI_SIZE_SP)
                    setPadding(padding / 2, padding, padding / 2, padding)
                    background = activity.obtainStyledAttributes(
                        intArrayOf(android.R.attr.selectableItemBackgroundBorderless)
                    ).use { it.getDrawable(0) }
                    contentDescription = emoji
                    setOnClickListener {
                        dialog?.dismiss()
                        callback(emoji)
                    }
                },
                LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            )
        }

        activity.getAlertDialogBuilder()
            .setNegativeButton(org.fossify.commons.R.string.cancel, null)
            .apply {
                activity.setupDialogStuff(row, this, R.string.react) { alertDialog ->
                    dialog = alertDialog
                }
            }
    }

    companion object {
        private const val EMOJI_SIZE_SP = 28f
    }
}
