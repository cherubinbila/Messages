package org.fossify.messages.ui.conversations

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.RestoreFromTrash
import androidx.compose.material.icons.outlined.Unarchive
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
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
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import org.fossify.commons.extensions.getTextSize
import org.fossify.messages.helpers.SWIPE_ACTION_NONE

/**
 * The archived conversations, or those with messages in the recycle bin. A tap opens one, a long
 * press starts a selection to restore or delete; the menu empties the whole list.
 */
@Composable
fun ConversationBinScreen(
    state: ConversationBinState,
    texts: BinTexts,
    isArchive: Boolean,
    callbacks: ConversationBinCallbacks,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val textSize = remember(state.styleVersion) { with(density) { context.getTextSize().toSp() } }
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    BackHandler(enabled = state.isSelecting) { state.selectedIds = emptySet() }

    Scaffold(
        modifier = modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        snackbarHost = { SnackbarHost(state.snackbar) },
        topBar = {
            if (state.isSelecting) {
                BinSelectionBar(state, texts, isArchive, callbacks)
            } else {
                LargeTopAppBar(
                    title = { Text(texts.title) },
                    navigationIcon = {
                        IconButton(onClick = callbacks::onBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(org.fossify.commons.R.string.back))
                        }
                    },
                    actions = {
                        if (state.conversations.isNotEmpty()) {
                            BinMenu(listOf(texts.emptyAll to BinAction.EMPTY_ALL), callbacks)
                        }
                    },
                    scrollBehavior = scrollBehavior,
                )
            }
        },
    ) { padding ->
        if (state.hasLoaded && state.shownConversations.isEmpty()) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.TopCenter) {
                Text(
                    text = texts.empty,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(32.dp),
                )
            }
            return@Scaffold
        }
        LazyColumn(
            contentPadding = PaddingValues(
                top = padding.calculateTopPadding(),
                bottom = padding.calculateBottomPadding() + 16.dp,
            ),
        ) {
            items(state.shownConversations, key = { "${it.threadId}-${state.generation}" }) { conversation ->
                ConversationRow(
                    conversation = conversation,
                    look = RowLook(
                        isPinned = conversation.threadId in state.pinnedIds,
                        isMuted = conversation.threadId in state.mutedIds,
                        isSelected = conversation.threadId in state.selectedIds,
                        draft = state.drafts[conversation.threadId],
                        textSize = textSize,
                    ),
                    // The recycle bin keeps its conversations still
                    swipeRight = if (isArchive) state.swipeRightAction else SWIPE_ACTION_NONE,
                    swipeLeft = if (isArchive) state.swipeLeftAction else SWIPE_ACTION_NONE,
                    onClick = {
                        if (state.isSelecting) state.toggleSelection(conversation) else callbacks.onOpen(conversation)
                    },
                    onLongClick = { state.toggleSelection(conversation) },
                    onSwipe = { callbacks.onSwipe(it, conversation) },
                    isArchive = isArchive,
                )
            }
        }
    }
}

@Composable
private fun BinSelectionBar(
    state: ConversationBinState,
    texts: BinTexts,
    isArchive: Boolean,
    callbacks: ConversationBinCallbacks,
) {
    TopAppBar(
        colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        navigationIcon = {
            IconButton(onClick = { state.selectedIds = emptySet() }) {
                Icon(Icons.Filled.Close, stringResource(org.fossify.commons.R.string.close))
            }
        },
        title = { Text(state.selectedIds.size.toString()) },
        actions = {
            IconButton(onClick = { callbacks.onAction(BinAction.RESTORE) }) {
                Icon(if (isArchive) Icons.Outlined.Unarchive else Icons.Outlined.RestoreFromTrash, texts.restore)
            }
            IconButton(onClick = { callbacks.onAction(BinAction.DELETE) }) {
                Icon(Icons.Outlined.Delete, stringResource(org.fossify.commons.R.string.delete))
            }
            BinMenu(listOf(stringResource(org.fossify.commons.R.string.select_all) to BinAction.SELECT_ALL), callbacks)
        },
    )
}

@Composable
private fun BinMenu(entries: List<Pair<String, BinAction>>, callbacks: ConversationBinCallbacks) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { expanded = true }) {
            Icon(Icons.Filled.MoreVert, stringResource(org.fossify.commons.R.string.more_options))
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            entries.forEach { (label, action) ->
                DropdownMenuItem(text = { Text(label) }, onClick = {
                    expanded = false
                    callbacks.onAction(action)
                })
            }
        }
    }
}
