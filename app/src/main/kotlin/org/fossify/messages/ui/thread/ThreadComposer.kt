package org.fossify.messages.ui.thread

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Reply
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import org.fossify.messages.R
import org.fossify.messages.ui.SimBadge

private const val PICKER_OPEN_ROTATION = -135f
private const val DISABLED_ALPHA = 0.4f
private val BUTTON_SIZE = 48.dp

/**
 * The bottom of a conversation: the reply and scheduling bars, the attachments, then the message
 * in a pill with the attachment, SIM and quick reply buttons, and the round send button.
 */
@Composable
fun ThreadComposer(state: ThreadComposerState, actions: ThreadComposerActions, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp)) {
        state.replyTitle?.let { title ->
            InfoBar(onClose = actions.onCancelReply, closeLabel = stringResource(R.string.cancel_reply)) {
                Icon(Icons.AutoMirrored.Filled.Reply, null, Modifier.padding(horizontal = 12.dp))
                Column(Modifier.weight(1f).padding(vertical = 8.dp)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = state.replyExcerpt,
                        style = MaterialTheme.typography.bodyMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
        state.scheduledText?.let { text ->
            InfoBar(
                onClose = { actions.onScheduled(true) },
                closeLabel = stringResource(R.string.cancel_schedule_send),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f).clickable { actions.onScheduled(false) },
                ) {
                    Icon(Icons.Outlined.Schedule, null, Modifier.padding(12.dp))
                    Text(text, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
        // Always composed: the list view can't move to a new host once its first one is gone
        AndroidView(
            factory = { state.attachmentsList },
            modifier = Modifier
                .fillMaxWidth()
                .then(if (state.showAttachments) Modifier.padding(bottom = 6.dp) else Modifier.height(0.dp)),
        )
        InputRow(state, actions)
    }
}

@Composable
private fun InfoBar(onClose: () -> Unit, closeLabel: String, content: @Composable () -> Unit) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) { content() }
            IconButton(onClick = onClose) {
                Icon(Icons.Filled.Close, closeLabel)
            }
        }
    }
}

@Composable
private fun InputRow(state: ThreadComposerState, actions: ThreadComposerActions) {
    Row(verticalAlignment = Alignment.Bottom) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surfaceVariant,
            modifier = Modifier.weight(1f),
        ) {
            Row(verticalAlignment = Alignment.Bottom) {
                val rotation by animateFloatAsState(if (state.isPickerOpen) PICKER_OPEN_ROTATION else 0f)
                IconButton(onClick = actions.onAddAttachment) {
                    Icon(Icons.Filled.Add, stringResource(R.string.attachment), Modifier.rotate(rotation))
                }
                AndroidView(
                    factory = { state.input },
                    modifier = Modifier.weight(1f).defaultMinSize(minHeight = BUTTON_SIZE),
                )
                state.counterText?.let { counter ->
                    Text(
                        text = counter,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = 4.dp, bottom = 15.dp),
                    )
                }
                state.simNumber?.let { sim ->
                    IconButton(onClick = actions.onSimClick) {
                        SimBadge(sim, height = 20.dp)
                    }
                }
                IconButton(onClick = actions.onQuickReplies) {
                    Icon(
                        painterResource(R.drawable.ic_quick_reply_vector),
                        stringResource(R.string.quick_replies),
                        Modifier.size(22.dp),
                    )
                }
            }
        }
        Spacer(Modifier.width(6.dp))
        SendButton(state, actions)
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SendButton(state: ThreadComposerState, actions: ThreadComposerActions) {
    val label = stringResource(
        if (state.sendIcon == SendButtonIcon.MIC) R.string.voice_message else R.string.send_message
    )
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(BUTTON_SIZE)
            .alpha(if (state.sendEnabled) 1f else DISABLED_ALPHA)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.primary)
            .combinedClickable(
                enabled = state.sendEnabled,
                onClickLabel = label,
                onClick = actions.onSend,
                onLongClick = actions.onSendLongClick,
            ),
    ) {
        val tint = MaterialTheme.colorScheme.onPrimary
        when (state.sendIcon) {
            SendButtonIcon.SEND -> Icon(Icons.AutoMirrored.Filled.Send, label, tint = tint)
            SendButtonIcon.MIC -> Icon(Icons.Filled.Mic, label, tint = tint)
            SendButtonIcon.SCHEDULE -> Icon(painterResource(R.drawable.ic_schedule_send_vector), label, tint = tint)
        }
    }
}
