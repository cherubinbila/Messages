package org.fossify.messages.dialogs

import android.app.Activity
import android.graphics.drawable.GradientDrawable
import android.util.TypedValue
import android.view.Gravity
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.core.content.res.use
import androidx.core.graphics.ColorUtils
import org.fossify.commons.extensions.getAlertDialogBuilder
import org.fossify.commons.extensions.getProperPrimaryColor
import org.fossify.commons.extensions.setupDialogStuff
import org.fossify.messages.R
import org.fossify.messages.helpers.SENDABLE_REACTIONS

/**
 * Offers the reactions to send to a message, in one row of large emojis. When the user already
 * reacted with [current], it is highlighted and can be taken back: [callback] then gets it with
 * `remove = true`.
 */
class ReactionPickerDialog(
    activity: Activity,
    current: String? = null,
    callback: (emoji: String, remove: Boolean) -> Unit,
) {
    private var dialog: AlertDialog? = null

    init {
        val padding = activity.resources.getDimensionPixelSize(org.fossify.commons.R.dimen.medium_margin)
        val row = LinearLayout(activity).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            setPadding(padding, padding * 2, padding, padding)
        }

        val emojis = if (current != null && current !in SENDABLE_REACTIONS) {
            SENDABLE_REACTIONS + current
        } else {
            SENDABLE_REACTIONS
        }
        emojis.forEach { emoji ->
            row.addView(
                TextView(activity).apply {
                    text = emoji
                    gravity = Gravity.CENTER
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, EMOJI_SIZE_SP)
                    setPadding(padding / 2, padding, padding / 2, padding)
                    background = if (emoji == current) {
                        GradientDrawable().apply {
                            cornerRadius = padding.toFloat()
                            setColor(ColorUtils.setAlphaComponent(activity.getProperPrimaryColor(), HIGHLIGHT_ALPHA))
                        }
                    } else {
                        activity.obtainStyledAttributes(
                            intArrayOf(android.R.attr.selectableItemBackgroundBorderless)
                        ).use { it.getDrawable(0) }
                    }
                    contentDescription = emoji
                    setOnClickListener {
                        dialog?.dismiss()
                        // Tapping the current reaction again takes it back
                        callback(emoji, emoji == current)
                    }
                },
                LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            )
        }

        activity.getAlertDialogBuilder()
            .setNegativeButton(org.fossify.commons.R.string.cancel, null)
            .apply {
                if (current != null) {
                    setNeutralButton(R.string.remove_my_reaction) { _, _ -> callback(current, true) }
                }
                activity.setupDialogStuff(row, this, R.string.react) { alertDialog ->
                    dialog = alertDialog
                }
            }
    }

    companion object {
        private const val EMOJI_SIZE_SP = 28f
        private const val HIGHLIGHT_ALPHA = 64
    }
}
