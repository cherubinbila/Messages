package org.fossify.messages.ui.attachments

import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import org.fossify.commons.extensions.toast
import org.fossify.messages.R
import org.fossify.messages.helpers.AudioPlayerManager
import java.util.Locale

private const val MILLIS_PER_SECOND = 1000
private const val SECONDS_PER_MINUTE = 60

/**
 * A voice message or a sound: a round play button, the position to drag, and the time. Playback
 * goes through [AudioPlayerManager], so a single sound plays at a time across the conversation.
 * While [isSelecting], a tap selects instead of playing.
 */
@Composable
fun AudioCard(
    uri: Uri,
    clicks: AttachmentClicks,
    onOpenWith: () -> Unit,
    isSelecting: () -> Boolean,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var playing by remember(uri) { mutableStateOf(false) }
    var position by remember(uri) { mutableIntStateOf(0) }
    var duration by remember(uri) { mutableIntStateOf(0) }
    val openWith by rememberUpdatedState(onOpenWith)

    LaunchedEffect(uri) { AudioPlayerManager.getDurationMs(uri, context) { duration = it } }
    DisposableEffect(uri) {
        val listener = object : AudioPlayerManager.AudioPlayerListener {
            override fun onPlaybackStateChanged(isPlaying: Boolean) {
                playing = isPlaying
            }

            override fun onProgressUpdated(positionMs: Int) {
                position = positionMs
            }

            override fun onPlaybackCompleted() {
                position = 0
                playing = false
            }

            override fun onPlaybackError() {
                onPlaybackCompleted()
                context.toast(org.fossify.commons.R.string.unknown_error_occurred)
                openWith()
            }
        }
        if (!AudioPlayerManager.attachListener(uri, listener)) {
            playing = false
        }
        onDispose { AudioPlayerManager.detachListener(listener) }
    }

    val playOrSelect = {
        if (isSelecting()) clicks.onClick() else AudioPlayerManager.togglePlay(uri, position, context)
    }
    AttachmentFrame(AttachmentClicks(playOrSelect, clicks.onLongClick), modifier) {
        val label = stringResource(if (playing) R.string.pause else R.string.play)
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primary)
                .clickable(role = Role.Button, onClick = playOrSelect)
                .semantics { contentDescription = label },
        ) {
            Icon(
                if (playing) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimary,
            )
        }
        Slider(
            value = position.toFloat().coerceAtMost(duration.toFloat()),
            onValueChange = {
                position = it.toInt()
                AudioPlayerManager.seekTo(uri, position)
            },
            valueRange = 0f..duration.coerceAtLeast(1).toFloat(),
            enabled = duration > 0 && !isSelecting(),
            colors = SliderDefaults.colors(inactiveTrackColor = MaterialTheme.colorScheme.background),
            modifier = Modifier.weight(1f).widthIn(min = 72.dp).padding(horizontal = 8.dp),
        )
        Spacer(Modifier.width(4.dp))
        Text(
            text = formatMs(if (playing || position > 0) position else duration),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            softWrap = false,
        )
    }
}

private fun formatMs(ms: Int): String {
    val totalSeconds = ms / MILLIS_PER_SECOND
    return String.format(Locale.ROOT, "%d:%02d", totalSeconds / SECONDS_PER_MINUTE, totalSeconds % SECONDS_PER_MINUTE)
}
