package org.fossify.messages.ui.thread

import android.view.MenuItem
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.outlined.AddReaction
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Share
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.core.view.iterator
import org.fossify.messages.R

// The selection's actions shown as icons in the bar, the others go to the overflow menu
private val SELECTION_ICONS = mapOf(
    R.id.cab_react to Icons.Outlined.AddReaction,
    R.id.cab_copy_to_clipboard to Icons.Outlined.ContentCopy,
    R.id.cab_share to Icons.Outlined.Share,
    R.id.cab_delete to Icons.Outlined.Delete,
)

/**
 * The top of a conversation while messages are selected, like the conversation list's: a cross,
 * how many are selected, the main actions as icons and the others in a menu, each offered only
 * when it applies to the selection.
 */
@Composable
fun ThreadSelectionTopBar(controller: ThreadMessagesController, modifier: Modifier = Modifier) {
    val version = controller.selectionMenuVersion
    val visible = remember(version) {
        controller.selectionMenu.iterator().asSequence().filter { it.isVisible }.toList()
    }
    val (inBar, inMenu) = visible.partition { it.itemId in SELECTION_ICONS }
    TopAppBar(
        modifier = modifier,
        // The bar's holder already leaves room for the status bar
        windowInsets = WindowInsets(0),
        colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        navigationIcon = {
            IconButton(onClick = controller::clearSelection) {
                Icon(Icons.Filled.Close, stringResource(org.fossify.commons.R.string.close))
            }
        },
        title = { Text(controller.selectedKeys.size.toString()) },
        actions = {
            inBar.forEach { item ->
                IconButton(onClick = { controller.onSelectionItem(item) }) {
                    Icon(SELECTION_ICONS.getValue(item.itemId), item.title?.toString())
                }
            }
            if (inMenu.isNotEmpty()) {
                SelectionMenu(inMenu, controller::onSelectionItem)
            }
        },
    )
}

@Composable
private fun SelectionMenu(items: List<MenuItem>, onItem: (MenuItem) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { expanded = true }) {
            Icon(Icons.Filled.MoreVert, stringResource(org.fossify.commons.R.string.more_options))
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            items.forEach { item ->
                DropdownMenuItem(text = { Text(item.title.toString()) }, onClick = {
                    expanded = false
                    onItem(item)
                })
            }
        }
    }
}
