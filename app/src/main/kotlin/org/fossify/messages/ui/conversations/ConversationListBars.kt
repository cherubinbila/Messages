package org.fossify.messages.ui.conversations

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.PushPin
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import org.fossify.messages.R
import org.fossify.messages.extensions.config
import org.fossify.messages.helpers.SearchTextMatcher
import org.fossify.messages.messaging.isShortCodeWithLetters
import org.fossify.messages.models.SearchResult
import org.fossify.messages.ui.Avatar

/**
 * The top bar while selecting: how many are selected, the main actions as buttons and the others
 * in a menu, each offered only when it applies to the selection.
 */
@Composable
fun SelectionBar(
    state: ConversationListState,
    onAction: (ListAction) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val selected = state.selectedConversations
    val single = selected.singleOrNull()
    val isGroup = single?.isGroupConversation == true
    val allPinned = selected.all { it.threadId in state.pinnedIds }
    TopAppBar(
        modifier = modifier,
        colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        navigationIcon = {
            IconButton(onClick = onClose) {
                Icon(Icons.Filled.Close, stringResource(org.fossify.commons.R.string.close))
            }
        },
        title = { Text(selected.size.toString()) },
        actions = {
            IconButton(onClick = { onAction(if (allPinned) ListAction.UNPIN else ListAction.PIN) }) {
                Icon(
                    if (allPinned) Icons.Filled.PushPin else Icons.Outlined.PushPin,
                    stringResource(if (allPinned) R.string.unpin_conversation else R.string.pin_conversation)
                )
            }
            if (LocalContext.current.config.isArchiveAvailable) {
                IconButton(onClick = { onAction(ListAction.ARCHIVE) }) {
                    Icon(Icons.Outlined.Archive, stringResource(R.string.archive))
                }
            }
            IconButton(onClick = { onAction(ListAction.DELETE) }) {
                Icon(Icons.Outlined.Delete, stringResource(org.fossify.commons.R.string.delete))
            }
            val entries = buildList {
                if (selected.any { !it.read }) add(ListAction.MARK_READ to stringResource(R.string.mark_as_read))
                if (selected.any { it.read }) add(ListAction.MARK_UNREAD to stringResource(R.string.mark_as_unread))
                if (selected.any { it.threadId !in state.mutedIds }) {
                    add(ListAction.MUTE to stringResource(R.string.mute_conversation))
                } else {
                    add(ListAction.UNMUTE to stringResource(R.string.unmute_conversation))
                }
                add(ListAction.BLOCK to stringResource(org.fossify.commons.R.string.block_number))
                if (single != null && !isGroup) {
                    if (!isShortCodeWithLetters(single.phoneNumber)) {
                        add(ListAction.DIAL to stringResource(org.fossify.commons.R.string.dial_number))
                    }
                    add(ListAction.COPY_NUMBER to stringResource(org.fossify.commons.R.string.copy_number_to_clipboard))
                    val addLabel = stringResource(org.fossify.commons.R.string.add_number_to_contact)
                    add(ListAction.ADD_TO_CONTACTS to addLabel)
                }
                if (single != null && isGroup) add(ListAction.RENAME to stringResource(R.string.rename_conversation))
                if (single != null) add(ListAction.DETAILS to stringResource(R.string.conversation_details))
                add(ListAction.SELECT_ALL to stringResource(org.fossify.commons.R.string.select_all))
            }
            OverflowMenu(entries, onAction)
        },
    )
}

@Composable
private fun OverflowMenu(entries: List<Pair<ListAction, String>>, onAction: (ListAction) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { expanded = true }) {
            Icon(Icons.Filled.MoreVert, stringResource(org.fossify.commons.R.string.more_options))
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            entries.forEach { (action, label) ->
                DropdownMenuItem(text = { Text(label) }, onClick = {
                    expanded = false
                    onAction(action)
                })
            }
        }
    }
}

/** The search results: matching conversations, then messages, with the searched words in bold. */
@Composable
fun SearchResults(
    state: ConversationListState,
    textSize: TextUnit,
    onOpen: (SearchResult) -> Unit,
    modifier: Modifier = Modifier,
) {
    val hint = when {
        state.query.trim().length < 2 -> stringResource(org.fossify.commons.R.string.type_2_characters)
        state.searchResults.isEmpty() -> stringResource(org.fossify.commons.R.string.no_items_found)
        else -> null
    }
    if (hint != null) {
        Text(
            text = hint,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = modifier.fillMaxWidth().padding(24.dp),
        )
        return
    }
    val normalized = SearchTextMatcher.normalizeQuery(state.query)
    LazyColumn(modifier) {
        items(state.searchResults) { result ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpen(result) }
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Avatar(result.title, result.photoUri, isGroup = false)
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Row {
                        Text(
                            text = result.title,
                            fontSize = textSize * 1.1f,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            text = result.date,
                            fontSize = textSize * 0.8f,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Text(
                        text = highlight(result.snippet, normalized),
                        fontSize = textSize * 0.9f,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun highlight(text: String, normalizedQuery: String) = buildAnnotatedString {
    append(text)
    val style = SpanStyle(fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
    SearchTextMatcher.findMatches(text, normalizedQuery).forEach { (start, end) -> addStyle(style, start, end) }
}
