package org.fossify.messages.ui.attachments

import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.fossify.messages.R
import org.fossify.messages.helpers.ATTACHMENT_AUDIO
import org.fossify.messages.helpers.ATTACHMENT_MEDIA
import org.fossify.messages.helpers.ATTACHMENT_VCARD
import org.fossify.messages.extensions.isVideoMimeType
import org.fossify.messages.models.AttachmentSelection
import org.fossify.messages.ui.AvatarCache

private val THUMB_SIZE = 76.dp
private val CARD_WIDTH = 230.dp
private const val SCRIM_ALPHA = 0.55f

/** What the attachments waiting to be sent do: open one, take one away, or report a broken picture. */
class ComposerAttachmentActions(
    val onOpen: (AttachmentSelection) -> Unit,
    val onRemove: (AttachmentSelection) -> Unit,
    val onBroken: (AttachmentSelection) -> Unit,
)

/**
 * The attachments waiting to be sent, in a row above the message: pictures and videos as square
 * thumbnails (a spinner while a picture is made smaller for MMS), the rest as cards, each with a
 * small round button to take it away.
 */
@Composable
fun ComposerAttachmentsRow(
    attachments: List<AttachmentSelection>,
    actions: ComposerAttachmentActions,
    modifier: Modifier = Modifier,
) {
    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = PaddingValues(horizontal = 12.dp),
        modifier = modifier.fillMaxWidth(),
    ) {
        items(attachments, key = { it.id }) { attachment ->
            Box(Modifier.padding(top = 8.dp, end = 8.dp)) {
                val clicks = AttachmentClicks(onClick = { actions.onOpen(attachment) })
                val cardModifier = Modifier.width(CARD_WIDTH)
                when (attachment.viewType) {
                    ATTACHMENT_MEDIA -> MediaThumbnail(attachment, actions)
                    ATTACHMENT_AUDIO -> AudioCard(
                        uri = attachment.uri,
                        clicks = clicks,
                        onOpenWith = { actions.onOpen(attachment) },
                        isSelecting = { false },
                        modifier = cardModifier,
                    )
                    ATTACHMENT_VCARD -> ContactCard(attachment.uri, clicks, cardModifier)
                    else -> DocumentCard(attachment.uri, attachment.filename, attachment.mimetype, clicks, cardModifier)
                }
                RemoveButton(
                    onClick = { actions.onRemove(attachment) },
                    modifier = Modifier.align(Alignment.TopEnd).offset(x = 8.dp, y = (-8).dp),
                )
            }
        }
    }
}

@Composable
private fun MediaThumbnail(attachment: AttachmentSelection, actions: ComposerAttachmentActions) {
    val sizePx = with(LocalDensity.current) { THUMB_SIZE.roundToPx() }
    val picture = rememberThumbnail(attachment.uri, sizePx, enabled = !attachment.isPending) {
        actions.onBroken(attachment)
    }
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(THUMB_SIZE)
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .clickable(enabled = !attachment.isPending) { actions.onOpen(attachment) },
    ) {
        picture?.let {
            Image(
                bitmap = it,
                contentDescription = attachment.filename,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }
        when {
            attachment.isPending || picture == null -> {
                CircularProgressIndicator(Modifier.size(28.dp), strokeWidth = 3.dp)
            }
            attachment.mimetype.isVideoMimeType() -> {
                Icon(Icons.Filled.PlayCircle, null, Modifier.size(32.dp), tint = Color.White)
            }
        }
    }
}

/** The picture at [uri], cut square; [onFail] when it cannot be read. */
@Composable
internal fun rememberThumbnail(uri: Uri, sizePx: Int, enabled: Boolean, onFail: () -> Unit): ImageBitmap? {
    val context = LocalContext.current
    val key = "thumb|$uri|$sizePx"
    val currentOnFail by rememberUpdatedState(onFail)
    var picture by remember(key) { mutableStateOf(AvatarCache.get(key)) }
    LaunchedEffect(key, enabled) {
        if (enabled && picture == null) {
            picture = withContext(Dispatchers.IO) {
                AvatarCache.loadPhoto(context, uri, sizePx, key, round = false)
            }
            if (picture == null) currentOnFail()
        }
    }
    return picture
}

@Composable
private fun RemoveButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    val label = stringResource(org.fossify.commons.R.string.remove)
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(24.dp)
            .clip(CircleShape)
            .background(Color.Black.copy(alpha = SCRIM_ALPHA))
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = label },
    ) {
        Icon(Icons.Filled.Close, null, Modifier.size(16.dp), tint = Color.White)
    }
}
