package org.fossify.messages.ui.details

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.NotificationsOff
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.fossify.messages.R
import org.fossify.messages.ui.Avatar
import org.fossify.messages.ui.SimBadge

private const val TILE_ALPHA = 0.12f

/**
 * A conversation's details: the photo, name, number and SIM; quick actions as tiles; for a group
 * its participants; the photos, videos and files exchanged; the conversation's own favorites,
 * scheduled messages and notifications; and, apart in red, block and delete.
 */
@Composable
fun ConversationDetailsScreen(model: DetailsModel, actions: DetailsActions, modifier: Modifier = Modifier) {
    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = {},
                navigationIcon = {
                    IconButton(onClick = actions::onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(org.fossify.commons.R.string.back))
                    }
                },
                actions = { if (!model.header.isGroup) DetailsMenu(actions) },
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
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item { Header(model.header, actions) }
            item { QuickActions(model, actions) }
            if (model.header.isGroup) {
                item { ParticipantsCard(model.participants, actions) }
            }
            item { SharedCard(model.shared, actions) }
            item { ConversationCard(model, actions) }
            item { DangerCard(model.flags.canBlock, actions) }
        }
    }
}

@Composable
private fun DetailsMenu(actions: DetailsActions) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { expanded = true }) {
            Icon(Icons.Filled.MoreVert, stringResource(org.fossify.commons.R.string.more_options))
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            DropdownMenuItem(text = { Text(stringResource(R.string.rename_conversation)) }, onClick = {
                expanded = false
                actions.onRename()
            })
            val copyLabel = stringResource(org.fossify.commons.R.string.copy_number_to_clipboard)
            DropdownMenuItem(text = { Text(copyLabel) }, onClick = {
                expanded = false
                actions.onCopyNumber()
            })
        }
    }
}

@Composable
private fun Header(header: DetailsHeader, actions: DetailsActions) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
        Avatar(header.name, header.photoUri, header.isGroup, size = 92.dp)
        Spacer(Modifier.height(10.dp))
        val nameModifier = if (header.isGroup) {
            Modifier.clip(RoundedCornerShape(12.dp)).clickable(onClick = actions::onRename)
        } else {
            Modifier
        }
        Row(verticalAlignment = Alignment.CenterVertically, modifier = nameModifier.padding(horizontal = 8.dp)) {
            Text(
                text = header.name,
                style = MaterialTheme.typography.headlineSmall,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (header.isGroup) {
                Spacer(Modifier.width(8.dp))
                Icon(Icons.Outlined.Edit, null, Modifier.size(20.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        SubtitleRow(header, actions::onCopyNumber)
    }
}

/** The number or the group's size, then the SIM with its operator, in a small pill. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SubtitleRow(header: DetailsHeader, onCopyNumber: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.padding(top = 4.dp),
    ) {
        header.subtitle?.let {
            // A long press on the number copies it
            val copyLabel = stringResource(org.fossify.commons.R.string.copy_number_to_clipboard)
            Text(
                text = it,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .combinedClickable(
                        onClick = {},
                        onLongClick = if (header.isGroup) null else onCopyNumber,
                        onLongClickLabel = copyLabel,
                    )
                    .padding(horizontal = 4.dp, vertical = 2.dp),
            )
        }
        val sim = header.simNumber
        if (sim != null || header.operator != null) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .padding(horizontal = 8.dp, vertical = 2.dp),
            ) {
                sim?.let { SimBadge(it.toString(), height = 13.dp) }
                header.operator?.let {
                    Text(
                        text = it,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = if (sim != null) 4.dp else 0.dp),
                    )
                }
            }
        }
    }
}

/** The main actions as tiles under the name: what applies to a person, or to a group. */
@Composable
private fun QuickActions(model: DetailsModel, actions: DetailsActions) {
    val muteLabel = stringResource(if (model.flags.isMuted) R.string.details_unmute else R.string.details_mute)
    val muteIcon = if (model.flags.isMuted) Icons.Outlined.NotificationsActive else Icons.Outlined.NotificationsOff
    val tiles = buildList {
        if (model.header.isGroup) {
            add(Tile(Icons.Outlined.PersonAdd, stringResource(R.string.details_add), actions::onAddPeople))
            add(Tile(Icons.Outlined.Edit, stringResource(R.string.details_rename), actions::onRename))
        } else if (model.flags.canCall) {
            add(Tile(Icons.Outlined.Call, stringResource(R.string.details_call), actions::onCall))
            add(Tile(Icons.Outlined.Person, stringResource(R.string.details_contact), actions::onContact))
        }
        add(Tile(Icons.Outlined.Search, stringResource(R.string.details_search), actions::onSearch))
        add(Tile(muteIcon, muteLabel, actions::onMute))
    }
    Row(Modifier.fillMaxWidth().padding(top = 4.dp)) {
        tiles.forEach { tile -> TileButton(tile, Modifier.weight(1f)) }
    }
}

private class Tile(val icon: ImageVector, val label: String, val onClick: () -> Unit)

@Composable
private fun TileButton(tile: Tile, modifier: Modifier = Modifier) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(role = Role.Button, onClick = tile.onClick)
            .padding(vertical = 6.dp),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(width = 56.dp, height = 48.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(MaterialTheme.colorScheme.primary.copy(alpha = TILE_ALPHA)),
        ) {
            Icon(tile.icon, null, tint = MaterialTheme.colorScheme.primary)
        }
        Text(
            text = tile.label,
            style = MaterialTheme.typography.labelMedium,
            maxLines = 1,
            modifier = Modifier.padding(top = 6.dp),
        )
    }
}
