package org.fossify.messages.ui.details

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import org.fossify.messages.R
import org.fossify.messages.helpers.SharedAttachment
import org.fossify.messages.helpers.SharedContent
import org.fossify.messages.ui.attachments.AttachmentClicks
import org.fossify.messages.ui.attachments.ContactCard
import org.fossify.messages.ui.attachments.DocumentCard

private const val PER_ROW = 3

/** What the gallery's taps do. */
class MediaActions(
    val onBack: () -> Unit,
    val onOpen: (SharedAttachment) -> Unit,
    val onOpenLink: (String) -> Unit,
)

/**
 * Everything exchanged in a conversation: the pictures and videos in a grid, then the files and
 * contacts as cards, then the links, each newest first. [content] null while it is being read.
 */
@Composable
fun ConversationMediaScreen(content: SharedContent?, actions: MediaActions, modifier: Modifier = Modifier) {
    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.details_media)) },
                navigationIcon = {
                    IconButton(onClick = actions.onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(org.fossify.commons.R.string.back))
                    }
                },
            )
        },
    ) { padding ->
        LazyColumn(
            contentPadding = PaddingValues(
                start = 14.dp,
                end = 14.dp,
                top = padding.calculateTopPadding(),
                bottom = padding.calculateBottomPadding() + 16.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            if (content == null) return@LazyColumn
            if (content.isEmpty) {
                item { EmptyText() }
            }
            if (content.media.isNotEmpty()) {
                item { SectionLabel(stringResource(R.string.media_photos_videos)) }
                items(content.media.chunked(PER_ROW)) { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                        row.forEach { item -> MediaTile(item, onClick = { actions.onOpen(item) }, Modifier.weight(1f)) }
                        repeat(PER_ROW - row.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }
            val cards = content.files + content.contacts
            if (cards.isNotEmpty()) {
                item { SectionLabel(stringResource(R.string.media_files)) }
                items(cards) { item ->
                    val clicks = AttachmentClicks(onClick = { actions.onOpen(item) })
                    if (item in content.contacts) {
                        ContactCard(item.uri.toUri(), clicks, Modifier.fillMaxWidth())
                    } else {
                        DocumentCard(item.uri.toUri(), item.filename, item.mimetype, clicks, Modifier.fillMaxWidth())
                    }
                }
            }
            if (content.links.isNotEmpty()) {
                item { SectionLabel(stringResource(R.string.media_links)) }
                item { LinksCard(content.links, actions.onOpenLink) }
            }
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.Medium,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 8.dp, top = 12.dp, bottom = 4.dp),
    )
}

@Composable
private fun EmptyText() {
    Text(
        text = stringResource(R.string.details_no_media),
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.fillMaxWidth().padding(32.dp),
    )
}

@Composable
private fun LinksCard(links: List<String>, onOpen: (String) -> Unit) {
    DetailsCard {
        links.forEachIndexed { index, link ->
            if (index > 0) HorizontalDivider(thickness = 1.5.dp, color = MaterialTheme.colorScheme.background)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpen(link) }
                    .padding(horizontal = 16.dp, vertical = 14.dp),
            ) {
                Icon(Icons.Outlined.Link, null, tint = MaterialTheme.colorScheme.primary)
                Text(
                    text = link,
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(start = 14.dp),
                )
            }
        }
    }
}
