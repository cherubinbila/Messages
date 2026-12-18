package org.fossify.messages.dialogs

import android.app.Activity
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.fossify.messages.R
import org.fossify.messages.helpers.SENDABLE_REACTIONS
import org.fossify.messages.ui.dialogs.DialogButton
import org.fossify.messages.ui.dialogs.showComposeDialog

/**
 * Offers the reactions to send to a message, in one row of large emojis. When the user already
 * reacted with [current], it is circled and can be taken back: [callback] then gets it with
 * `remove = true`.
 */
class ReactionPickerDialog(
    private val activity: Activity,
    private val current: String? = null,
    private val callback: (emoji: String, remove: Boolean) -> Unit,
) {
    // A property, not a local of init: the Compose compiler loses locals of init captured in a nested lambda
    private val emojis = if (current != null && current !in SENDABLE_REACTIONS) {
        SENDABLE_REACTIONS + current
    } else {
        SENDABLE_REACTIONS
    }

    init {
        activity.showComposeDialog { dismiss ->
            val pick = { emoji: String ->
                dismiss()
                // Tapping the current reaction again takes it back
                callback(emoji, emoji == current)
            }
            AlertDialog(
                onDismissRequest = dismiss,
                confirmButton = { DialogButton(activity.getString(org.fossify.commons.R.string.cancel), dismiss) },
                dismissButton = current?.let {
                    { DialogButton(activity.getString(R.string.remove_my_reaction), { pick(it) }) }
                },
                title = { Text(activity.getString(R.string.react)) },
                text = {
                    Row(horizontalArrangement = Arrangement.SpaceEvenly, modifier = Modifier.fillMaxWidth()) {
                        emojis.forEach { emoji ->
                            val tint = if (emoji == current) {
                                MaterialTheme.colorScheme.primary.copy(alpha = HIGHLIGHT_ALPHA)
                            } else {
                                Color.Transparent
                            }
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(EMOJI_BOX.dp)
                                    .clip(CircleShape)
                                    .background(tint)
                                    .clickable { pick(emoji) }
                                    .semantics { contentDescription = emoji }
                                    .padding(2.dp),
                            ) {
                                Text(emoji, fontSize = EMOJI_SIZE_SP.sp)
                            }
                        }
                    }
                },
            )
        }
    }

    companion object {
        private const val EMOJI_SIZE_SP = 26
        private const val EMOJI_BOX = 44
        private const val HIGHLIGHT_ALPHA = 0.16f
    }
}
