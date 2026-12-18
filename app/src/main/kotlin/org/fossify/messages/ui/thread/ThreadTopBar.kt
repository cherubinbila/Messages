package org.fossify.messages.ui.thread

import android.view.MenuItem
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.Unarchive
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.view.iterator
import org.fossify.messages.R
import org.fossify.messages.ui.Avatar
import org.fossify.messages.ui.SimBadge

// The menu items shown as icons in the bar, the others go to the overflow menu
private val BAR_ICONS = mapOf(
    R.id.dial_number to Icons.Outlined.Call,
    R.id.archive to Icons.Outlined.Archive,
    R.id.unarchive to Icons.Outlined.Unarchive,
)

/** The top of a conversation: back, the contact's photo, name and SIM, the call and the menu. */
@Composable
fun ThreadTopBar(
    state: ThreadTopBarState,
    onBack: () -> Unit,
    onTitleClick: () -> Unit,
    onMenuItem: (MenuItem) -> Unit,
    modifier: Modifier = Modifier,
) {
    TopAppBar(
        modifier = modifier,
        windowInsets = WindowInsets(0),
        colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
        navigationIcon = {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(org.fossify.commons.R.string.back))
            }
        },
        title = { Title(state, onTitleClick) },
        actions = { Actions(state, onMenuItem) },
    )
}

@Composable
private fun Title(state: ThreadTopBarState, onClick: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
    ) {
        Avatar(name = state.title, photoUri = state.photoUri, isGroup = state.isGroup, size = 40.dp)
        Spacer(Modifier.width(12.dp))
        Column {
            Text(
                text = state.title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Subtitle(state)
        }
    }
}

@Composable
private fun Subtitle(state: ThreadTopBarState) {
    val sim = state.simNumber
    val text = if (sim != null) state.operator.orEmpty() else state.fallbackSubtitle.orEmpty()
    if (sim == null && text.isEmpty()) {
        return
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        if (sim != null) {
            SimBadge(sim.toString(), height = 13.dp)
            Spacer(Modifier.width(5.dp))
        }
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun Actions(state: ThreadTopBarState, onMenuItem: (MenuItem) -> Unit) {
    val version = state.menuVersion
    val visible = remember(version) { state.menu.iterator().asSequence().filter { it.isVisible }.toList() }
    val (inBar, inMenu) = visible.partition { it.itemId in BAR_ICONS }
    inBar.forEach { item ->
        IconButton(onClick = { onMenuItem(item) }) {
            Icon(BAR_ICONS.getValue(item.itemId), item.title?.toString())
        }
    }
    if (inMenu.isNotEmpty()) {
        OverflowMenu(inMenu, onMenuItem)
    }
}

@Composable
private fun OverflowMenu(items: List<MenuItem>, onMenuItem: (MenuItem) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { expanded = true }) {
            Icon(Icons.Filled.MoreVert, stringResource(org.fossify.commons.R.string.more_options))
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            items.forEach { item ->
                DropdownMenuItem(text = { Text(item.title.toString()) }, onClick = {
                    expanded = false
                    onMenuItem(item)
                })
            }
        }
    }
}
