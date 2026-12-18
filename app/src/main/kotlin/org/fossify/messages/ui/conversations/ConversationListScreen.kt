package org.fossify.messages.ui.conversations

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import org.fossify.commons.extensions.getTextSize
import org.fossify.messages.R
import org.fossify.messages.helpers.SWIPE_ACTION_DELETE
import org.fossify.messages.helpers.SWIPE_ACTION_MARK_READ
import org.fossify.messages.models.Conversation

/**
 * The conversation list: a round search field with the menu, the conversations (pinned ones
 * first, under their own title), and the "New message" button. A long press starts selecting;
 * the top bar then offers the actions on the selection.
 */
@Composable
fun ConversationListScreen(
    state: ConversationListState,
    callbacks: ConversationListCallbacks,
    modifier: Modifier = Modifier,
) {
    val snackbar = remember { SnackbarHostState() }
    LaunchedEffect(state.swipesCommitted) { snackbar.currentSnackbarData?.dismiss() }
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    val atTop by remember { derivedStateOf { listState.firstVisibleItemIndex == 0 } }
    val context = LocalContext.current
    val density = LocalDensity.current
    val textSize = remember(state.styleVersion) { with(density) { context.getTextSize().toSp() } }

    val archivedLabel = stringResource(R.string.conversation_archived)
    val deletedLabel = stringResource(R.string.conversation_deleted)
    val undoLabel = stringResource(org.fossify.commons.R.string.undo)
    val onSwipe: (Int, Conversation) -> Unit = { action, conversation ->
        if (action == SWIPE_ACTION_MARK_READ) {
            callbacks.onToggleRead(conversation)
        } else {
            callbacks.onSwipe(action, conversation)
            scope.launch {
                // A new swipe ends the previous bar, whose action then takes effect
                snackbar.currentSnackbarData?.dismiss()
                val message = if (action == SWIPE_ACTION_DELETE) deletedLabel else archivedLabel
                val result = snackbar.showSnackbar(message, actionLabel = undoLabel, withDismissAction = false)
                callbacks.onSwipeSettled(action, conversation, undone = result == SnackbarResult.ActionPerformed)
            }
        }
    }

    Scaffold(
        modifier = modifier,
        topBar = {
            when {
                state.isSelecting -> SelectionBar(
                    state = state,
                    onAction = callbacks::onAction,
                    onClose = { state.selectedIds = emptySet() },
                )
                else -> SearchBar(state, callbacks)
            }
        },
        snackbarHost = { SnackbarHost(snackbar) },
        floatingActionButton = {
            if (!state.isSelecting && !state.isSearchOpen) {
                ExtendedFloatingActionButton(
                    onClick = callbacks::onNewConversation,
                    expanded = atTop,
                    icon = { Icon(Icons.Filled.Edit, contentDescription = null) },
                    text = { Text(stringResource(R.string.new_message)) },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                )
            }
        },
    ) { padding ->
        when {
            state.isSearchOpen ->
                SearchResults(state, textSize, callbacks::onOpenSearchResult, Modifier.padding(padding))
            !state.hasLoaded || state.shownConversations.isEmpty() ->
                EmptyList(state.isLoading || !state.hasLoaded, callbacks::onNewConversation, Modifier.padding(padding))
            else -> ConversationList(state, listState, padding, textSize, callbacks, onSwipe)
        }
    }
}

@Composable
private fun ConversationList(
    state: ConversationListState,
    listState: LazyListState,
    padding: PaddingValues,
    textSize: TextUnit,
    callbacks: ConversationListCallbacks,
    onSwipe: (Int, Conversation) -> Unit,
) {
    val conversations = state.shownConversations
    val pinned = conversations.filter { it.threadId in state.pinnedIds }
    val others = conversations.filter { it.threadId !in state.pinnedIds }
    // A list shown from its very top stays there when rows come above its first one (a pin, a new
    // conversation): the list would otherwise keep its first row in place and hide them above
    val isAtTop by remember {
        derivedStateOf { listState.firstVisibleItemIndex == 0 && listState.firstVisibleItemScrollOffset == 0 }
    }
    val wasAtTop = isAtTop
    val topKey = pinned.firstOrNull()?.threadId ?: others.firstOrNull()?.threadId
    LaunchedEffect(topKey, pinned.size) {
        if (wasAtTop) listState.scrollToItem(0)
    }
    LazyColumn(
        state = listState,
        // Room under the last conversation, so the button never hides it
        contentPadding = PaddingValues(
            top = padding.calculateTopPadding(),
            bottom = padding.calculateBottomPadding() + 88.dp,
        ),
    ) {
        if (pinned.isNotEmpty()) {
            item(key = "pinned") { SectionTitle(stringResource(R.string.pinned_conversations)) }
        }
        items(pinned, key = { it.threadId }) { ConversationItem(it, state, textSize, callbacks, onSwipe) }
        if (pinned.isNotEmpty() && others.isNotEmpty()) {
            item(key = "recent") { SectionTitle(stringResource(R.string.recent_conversations)) }
        }
        items(others, key = { it.threadId }) { ConversationItem(it, state, textSize, callbacks, onSwipe) }
    }
}

@Composable
private fun ConversationItem(
    conversation: Conversation,
    state: ConversationListState,
    textSize: TextUnit,
    callbacks: ConversationListCallbacks,
    onSwipe: (Int, Conversation) -> Unit,
) {
    val look = RowLook(
        isPinned = conversation.threadId in state.pinnedIds,
        isMuted = conversation.threadId in state.mutedIds,
        isSelected = conversation.threadId in state.selectedIds,
        draft = state.drafts[conversation.threadId],
        textSize = textSize,
    )
    ConversationRow(
        conversation = conversation,
        look = look,
        swipeRight = if (state.isSelecting) 0 else state.swipeRightAction,
        swipeLeft = if (state.isSelecting) 0 else state.swipeLeftAction,
        onClick = {
            if (state.isSelecting) state.toggleSelection(conversation.threadId) else callbacks.onOpen(conversation)
        },
        onLongClick = { state.toggleSelection(conversation.threadId) },
        onSwipe = { onSwipe(it, conversation) },
    )
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(start = 20.dp, top = 12.dp, bottom = 4.dp),
    )
}

@Composable
private fun EmptyList(isLoading: Boolean, onNewConversation: () -> Unit, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
        if (isLoading) {
            LinearProgressIndicator(Modifier.fillMaxWidth())
        }
        Text(
            text = stringResource(if (isLoading) R.string.loading_messages else R.string.no_conversations_found),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 40.dp, start = 24.dp, end = 24.dp),
        )
        if (!isLoading) {
            Text(
                text = stringResource(R.string.start_conversation),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.clickable(onClick = onNewConversation).padding(16.dp),
            )
        }
    }
}

/** The round search field, which also holds the menu; typing in it searches the messages. */
@Composable
private fun SearchBar(state: ConversationListState, callbacks: ConversationListCallbacks) {
    val focusRequester = remember { FocusRequester() }
    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceVariant,
        modifier = Modifier
            .statusBarsPadding()
            .padding(horizontal = 14.dp, vertical = 8.dp)
            .fillMaxWidth()
            .height(56.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 4.dp)) {
            if (state.isSearchOpen) {
                IconButton(onClick = { closeSearch(state, callbacks) }) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(org.fossify.commons.R.string.back))
                }
            } else {
                IconButton(onClick = { state.isSearchOpen = true }) {
                    Icon(Icons.Filled.Search, stringResource(org.fossify.commons.R.string.search))
                }
            }
            Box(Modifier.weight(1f).clickable(enabled = !state.isSearchOpen) { state.isSearchOpen = true }) {
                if (state.isSearchOpen) {
                    BasicTextField(
                        value = state.query,
                        onValueChange = callbacks::onQueryChange,
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyLarge.copy(
                            color = MaterialTheme.colorScheme.onSurface
                        ),
                        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                        modifier = Modifier.fillMaxWidth().focusRequester(focusRequester),
                    )
                    LaunchedEffect(Unit) { focusRequester.requestFocus() }
                }
                if (state.query.isEmpty()) {
                    Text(
                        text = stringResource(R.string.search_in_messages),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            if (state.isSearchOpen && state.query.isNotEmpty()) {
                IconButton(onClick = { callbacks.onQueryChange("") }) {
                    Icon(Icons.Filled.Close, stringResource(org.fossify.commons.R.string.close))
                }
            }
            if (!state.isSearchOpen) {
                MainMenu(state, callbacks::onAction)
            }
        }
    }
}

private fun closeSearch(state: ConversationListState, callbacks: ConversationListCallbacks) {
    callbacks.onQueryChange("")
    state.isSearchOpen = false
}

@Composable
private fun MainMenu(state: ConversationListState, onAction: (ListAction) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { expanded = true }) {
            Icon(Icons.Filled.MoreVert, stringResource(org.fossify.commons.R.string.more_options))
        }
        MainMenuItems(state, expanded, onDismiss = { expanded = false }, onAction = onAction)
    }
}

@Composable
private fun MainMenuItems(
    state: ConversationListState,
    expanded: Boolean,
    onDismiss: () -> Unit,
    onAction: (ListAction) -> Unit,
) {
    DropdownMenu(expanded = expanded, onDismissRequest = onDismiss) {
        val entries = buildList {
            if (state.showRecycleBin) {
                add(ListAction.RECYCLE_BIN to stringResource(org.fossify.commons.R.string.show_the_recycle_bin))
            }
            if (state.showArchived) add(ListAction.ARCHIVED to stringResource(R.string.show_archived_conversations))
            add(ListAction.SPAM to stringResource(R.string.spam))
            add(ListAction.STARRED to stringResource(R.string.starred_messages))
            add(ListAction.SETTINGS to stringResource(org.fossify.commons.R.string.settings))
            add(ListAction.ABOUT to stringResource(org.fossify.commons.R.string.about))
        }
        entries.forEach { (action, label) ->
            DropdownMenuItem(text = { Text(label) }, onClick = {
                onDismiss()
                onAction(action)
            })
        }
    }
}
