package org.fossify.messages.ui.details

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import org.fossify.commons.models.SimpleContact
import org.fossify.messages.R
import org.fossify.messages.extensions.isVideoMimeType
import org.fossify.messages.helpers.SharedAttachment
import org.fossify.messages.helpers.SharedContent
import org.fossify.messages.ui.Avatar
import org.fossify.messages.ui.attachments.rememberThumbnail

private const val STRIP_SIZE = 4
private val THUMB_SIZE = 80.dp

/** A rounded card in the soft surface tone, with an optional [label] and [action] on top. */
@Composable
internal fun DetailsCard(
    label: String? = null,
    action: Pair<String, () -> Unit>? = null,
    content: @Composable () -> Unit,
) {
    Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceVariant) {
        Column(Modifier.fillMaxWidth()) {
            if (label != null) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 4.dp, top = 6.dp),
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f).padding(vertical = 8.dp),
                    )
                    action?.let { (text, onClick) ->
                        Text(
                            text = "$text ›",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.clip(RoundedCornerShape(12.dp)).clickable(onClick = onClick)
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                        )
                    }
                }
            }
            content()
        }
    }
}

@Composable
internal fun ParticipantsCard(participants: List<SimpleContact>, actions: DetailsActions) {
    DetailsCard(label = stringResource(R.string.members)) {
        participants.forEachIndexed { index, contact ->
            if (index > 0) HorizontalDivider(thickness = 1.5.dp, color = MaterialTheme.colorScheme.background)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { actions.onOpenMember(contact) }
                    .padding(horizontal = 16.dp, vertical = 8.dp),
            ) {
                Avatar(contact.name, contact.photoUri, isGroup = false, size = 36.dp)
                Spacer(Modifier.width(12.dp))
                Column {
                    Text(contact.name, style = MaterialTheme.typography.bodyLarge)
                    contact.phoneNumbers.firstOrNull()?.value?.takeIf { it != contact.name }?.let {
                        Text(
                            text = it,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

/** The latest pictures and videos as tiles, and how many files, links and contacts there are. */
@Composable
internal fun SharedCard(shared: SharedContent?, actions: DetailsActions) {
    val hasContent = shared != null && !shared.isEmpty
    val seeAll = if (hasContent) stringResource(R.string.details_see_all) to actions::onSeeAllMedia else null
    DetailsCard(label = stringResource(R.string.details_media), action = seeAll) {
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(start = 14.dp, end = 14.dp, bottom = 14.dp),
        ) {
            when {
                shared == null -> Spacer(Modifier.heightIn(min = THUMB_SIZE))
                shared.isEmpty -> Text(
                    text = stringResource(R.string.details_no_media),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                else -> {
                    if (shared.media.isNotEmpty()) MediaStrip(shared, actions)
                    sharedCounts(shared)?.let {
                        Text(
                            text = it,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MediaStrip(shared: SharedContent, actions: DetailsActions) {
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
        val shown = shared.media.take(STRIP_SIZE)
        val more = shared.media.size - shown.size
        shown.forEachIndexed { index, item ->
            val isLast = index == shown.lastIndex && more > 0
            MediaTile(
                item = item,
                onClick = { if (isLast) actions.onSeeAllMedia() else actions.onOpenAttachment(item) },
                modifier = Modifier.weight(1f),
                overlay = if (isLast) "+$more" else null,
            )
        }
        repeat(STRIP_SIZE - shown.size) { Spacer(Modifier.weight(1f)) }
    }
}

/** A picture or video as a square tile; [overlay] darkens it under a count. */
@Composable
internal fun MediaTile(
    item: SharedAttachment,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    overlay: String? = null,
) {
    val sizePx = with(LocalDensity.current) { THUMB_SIZE.roundToPx() }
    val picture = rememberThumbnail(item.uri.toUri(), sizePx, enabled = true) {}
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .aspectRatio(1f)
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.background)
            .clickable(onClick = onClick),
    ) {
        picture?.let { Image(it, item.filename, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize()) }
        if (overlay != null) {
            Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = OVERLAY_ALPHA)))
            Text(overlay, color = Color.White, style = MaterialTheme.typography.titleMedium)
        } else if (item.mimetype.isVideoMimeType()) {
            Icon(Icons.Filled.PlayCircle, null, Modifier.size(28.dp), tint = Color.White)
        }
    }
}

private const val OVERLAY_ALPHA = 0.45f

@Composable
private fun sharedCounts(shared: SharedContent): String? {
    val files = shared.files.size
    val links = shared.links.size
    val contacts = shared.contacts.size
    val parts = buildList {
        if (files > 0) add(pluralStringResource(R.plurals.details_files, files, files))
        if (links > 0) add(pluralStringResource(R.plurals.details_links, links, links))
        if (contacts > 0) add(pluralStringResource(R.plurals.details_contacts, contacts, contacts))
    }
    return parts.takeIf { it.isNotEmpty() }?.joinToString(" · ")
}

/** The conversation's own favorites, scheduled messages and notifications. */
@Composable
internal fun ConversationCard(model: DetailsModel, actions: DetailsActions) {
    val notificationsRes = if (model.flags.customNotifications) {
        R.string.details_notifications_custom
    } else {
        R.string.details_notifications_default
    }
    DetailsCard {
        DetailsRow(
            RowSpec(
                Icons.Outlined.StarOutline,
                stringResource(R.string.starred_messages),
                model.starredCount.toString(),
            ),
            actions::onStarred,
        )
        if (model.scheduledCount > 0) {
            HorizontalDivider(thickness = 1.5.dp, color = MaterialTheme.colorScheme.background)
            DetailsRow(
                RowSpec(
                    Icons.Outlined.Schedule,
                    stringResource(R.string.details_scheduled),
                    model.scheduledCount.toString(),
                ),
                actions::onScheduled,
            )
        }
        HorizontalDivider(thickness = 1.5.dp, color = MaterialTheme.colorScheme.background)
        val notifications = stringResource(org.fossify.commons.R.string.notifications)
        DetailsRow(
            RowSpec(Icons.Outlined.Notifications, notifications, stringResource(notificationsRes)),
            actions::onNotifications,
        )
    }
}

/** Block and delete, apart and in red so they are not touched by mistake. */
@Composable
internal fun DangerCard(canBlock: Boolean, actions: DetailsActions) {
    DetailsCard {
        if (canBlock) {
            val block = stringResource(R.string.details_block)
            DetailsRow(RowSpec(Icons.Outlined.Block, block, isDanger = true), actions::onBlock)
            HorizontalDivider(thickness = 1.5.dp, color = MaterialTheme.colorScheme.background)
        }
        val delete = stringResource(R.string.details_delete)
        DetailsRow(RowSpec(Icons.Outlined.Delete, delete, isDanger = true), actions::onDelete)
    }
}

@Composable
private fun DetailsRow(spec: RowSpec, onClick: () -> Unit) {
    val isDanger = spec.isDanger
    val tint = if (isDanger) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp),
    ) {
        Icon(spec.icon, null, Modifier.size(20.dp), tint = tint)
        Spacer(Modifier.width(14.dp))
        Text(
            text = spec.title,
            style = MaterialTheme.typography.bodyLarge,
            color = if (isDanger) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
        )
        spec.value?.let {
            Text(
                text = it,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.primary,
            )
        }
    }
}

/** A row of the details: its icon, title, [value] in the main color, red when [isDanger]. */
private class RowSpec(
    val icon: ImageVector,
    val title: String,
    val value: String? = null,
    val isDanger: Boolean = false,
)
