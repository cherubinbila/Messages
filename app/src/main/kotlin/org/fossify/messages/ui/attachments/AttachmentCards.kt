package org.fossify.messages.ui.attachments

import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.pluralStringResource
import android.net.Uri
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import org.fossify.commons.extensions.formatSize
import org.fossify.messages.R
import org.fossify.messages.extensions.getFileSizeFromUri
import org.fossify.messages.extensions.isAudioMimeType
import org.fossify.messages.extensions.isCalendarMimeType
import org.fossify.messages.extensions.isPdfMimeType
import org.fossify.messages.extensions.isZipMimeType
import org.fossify.messages.helpers.parseNameFromVCard
import org.fossify.messages.helpers.parseVCardFromUri
import org.fossify.messages.ui.Avatar
import kotlin.coroutines.resume

private const val TILE_ALPHA = 0.14f
internal val CARD_SHAPE = RoundedCornerShape(16.dp)

/** What a tap and a long press on an attachment do. */
class AttachmentClicks(val onClick: () -> Unit, val onLongClick: () -> Unit = {})

/**
 * The frame every attachment card shares: a rounded card in the soft surface tone, the content in
 * a row, tapped or long pressed as one.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun AttachmentFrame(
    clicks: AttachmentClicks,
    modifier: Modifier = Modifier,
    content: @Composable RowScope.() -> Unit,
) {
    Surface(
        shape = CARD_SHAPE,
        color = MaterialTheme.colorScheme.surfaceVariant,
        modifier = modifier
            .clip(CARD_SHAPE)
            .combinedClickable(onClick = clicks.onClick, onLongClick = clicks.onLongClick),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.heightIn(min = 64.dp).padding(horizontal = 12.dp, vertical = 10.dp),
        ) { content() }
    }
}

/** A file: an icon for its kind on a soft tile, its name, and its size once known. */
@Composable
fun DocumentCard(
    uri: Uri,
    title: String,
    mimeType: String,
    clicks: AttachmentClicks,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val size by produceState<String?>(null, uri) {
        value = withContext(Dispatchers.IO) {
            runCatching { context.getFileSizeFromUri(uri).takeIf { it > 0 }?.formatSize() }.getOrNull()
        }
    }
    AttachmentFrame(clicks, modifier) {
        IconTile(iconForMimeType(mimeType))
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f, fill = false)) {
            Text(
                text = title.ifEmpty { context.getString(R.string.attachment) },
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            size?.let {
                Text(
                    text = it,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

/** A shared contact: its photo or initials, its name, and how many more the card holds. */
@Composable
fun ContactCard(uri: Uri, clicks: AttachmentClicks, modifier: Modifier = Modifier, showOpenHint: Boolean = true) {
    val context = LocalContext.current
    val card by produceState<ContactSummary?>(null, uri) {
        value = suspendCancellableCoroutine { continuation ->
            parseVCardFromUri(context, uri) { vCards ->
                val first = vCards.firstOrNull()
                val photo = first?.photos?.firstOrNull()
                val summary = ContactSummary(
                    name = first.parseNameFromVCard().orEmpty(),
                    others = (vCards.size - 1).coerceAtLeast(0),
                    // Only the photo inside the card: loading a link from a received card would tell
                    // its sender, without a tap, when and from where the message was seen
                    photoData = photo?.data,
                )
                if (continuation.isActive) continuation.resume(summary)
            }
        }
    }
    AttachmentFrame(clicks, modifier) {
        val summary = card
        Avatar(
            name = summary?.name.orEmpty(),
            photoUri = null,
            isGroup = false,
            size = 40.dp,
            photoData = summary?.photoData,
        )
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f, fill = false)) {
            Text(
                text = summary?.name?.ifEmpty { null } ?: context.getString(org.fossify.commons.R.string.unknown),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            val others = summary?.others ?: 0
            val hint = when {
                others > 0 -> pluralStringResource(R.plurals.and_other_contacts, others, others)
                showOpenHint -> stringResource(org.fossify.commons.R.string.view_contact_details)
                else -> null
            }
            hint?.let {
                Text(it, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
            }
        }
    }
}

private class ContactSummary(val name: String, val others: Int, val photoData: ByteArray?)

@Composable
internal fun IconTile(iconRes: Int) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(40.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.primary.copy(alpha = TILE_ALPHA)),
    ) {
        Icon(painterResource(iconRes), null, Modifier.size(22.dp), tint = MaterialTheme.colorScheme.primary)
    }
}

private fun iconForMimeType(mimeType: String) = when {
    mimeType.isAudioMimeType() -> R.drawable.ic_vector_audio_file
    mimeType.isCalendarMimeType() -> R.drawable.ic_calendar_month_vector
    mimeType.isPdfMimeType() -> R.drawable.ic_vector_pdf
    mimeType.isZipMimeType() -> R.drawable.ic_vector_folder_zip
    else -> R.drawable.ic_document_vector
}
