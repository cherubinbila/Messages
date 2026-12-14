package org.fossify.messages.ui.conversations

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.MarkEmailRead
import androidx.compose.material.icons.outlined.MarkEmailUnread
import androidx.compose.material.icons.outlined.NotificationsOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxState
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import org.fossify.messages.R
import org.fossify.messages.helpers.SWIPE_ACTION_ARCHIVE
import org.fossify.messages.helpers.SWIPE_ACTION_DELETE
import org.fossify.messages.helpers.SWIPE_ACTION_MARK_READ
import org.fossify.messages.helpers.SWIPE_ACTION_NONE
import org.fossify.messages.helpers.formatConversationDate
import org.fossify.messages.models.Conversation
import org.fossify.messages.ui.Avatar

private const val MAX_UNREAD_BADGE = 99
private const val DELETE_ARGB = 0xFFD32F2F
private const val READ_ARGB = 0xFF00897B
private const val ARCHIVE_ARGB = 0xFF1F7A45
private val DELETE_COLOR = Color(DELETE_ARGB)
private val READ_COLOR = Color(READ_ARGB)
private val ARCHIVE_COLOR = Color(ARCHIVE_ARGB)
private const val SELECTED_ALPHA = 0.14f
private const val READ_SNIPPET_ALPHA = 0.7f

/** How a conversation row looks, apart from the conversation itself. */
class RowLook(
    val isPinned: Boolean,
    val isMuted: Boolean,
    val isSelected: Boolean,
    val draft: String?,
    val textSize: TextUnit,
)

/**
 * A conversation in the list, which the configured swipes archive, delete or mark read. A tap
 * opens it, or while selecting adds or removes it; a long press starts the selection.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ConversationRow(
    conversation: Conversation,
    look: RowLook,
    swipeRight: Int,
    swipeLeft: Int,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onSwipe: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = LocalHapticFeedback.current
    @Suppress("DEPRECATION")
    val state = rememberSwipeToDismissBoxState(
        confirmValueChange = { value ->
            val action = actionFor(value, swipeRight, swipeLeft)
            if (action != SWIPE_ACTION_NONE) {
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                onSwipe(action)
            }
            // Marking read keeps the row in place: it springs back
            action != SWIPE_ACTION_NONE && action != SWIPE_ACTION_MARK_READ
        }
    )
    SwipeToDismissBox(
        state = state,
        modifier = modifier,
        enableDismissFromStartToEnd = swipeRight != SWIPE_ACTION_NONE && !look.isSelected,
        enableDismissFromEndToStart = swipeLeft != SWIPE_ACTION_NONE && !look.isSelected,
        backgroundContent = { SwipeBackground(state, conversation, swipeRight, swipeLeft) },
    ) {
        RowContent(conversation, look, onClick, onLongClick)
    }
}

private fun actionFor(value: SwipeToDismissBoxValue, swipeRight: Int, swipeLeft: Int) = when (value) {
    SwipeToDismissBoxValue.StartToEnd -> swipeRight
    SwipeToDismissBoxValue.EndToStart -> swipeLeft
    SwipeToDismissBoxValue.Settled -> SWIPE_ACTION_NONE
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun RowContent(conversation: Conversation, look: RowLook, onClick: () -> Unit, onLongClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val isUnread = !conversation.read
    val background = if (look.isSelected) {
        colors.primary.copy(alpha = SELECTED_ALPHA).compositeOver(colors.background)
    } else {
        colors.background
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(background)
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box {
            Avatar(conversation.title, conversation.photoUri, conversation.isGroupConversation)
            if (look.isSelected) {
                Box(
                    modifier = Modifier.size(52.dp).background(colors.primary, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Filled.Check, contentDescription = null, tint = colors.onPrimary)
                }
            }
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = conversation.title,
                    fontSize = look.textSize * 1.15f,
                    fontWeight = if (isUnread) FontWeight.Bold else FontWeight.Normal,
                    fontStyle = if (conversation.isScheduled) FontStyle.Italic else FontStyle.Normal,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = (conversation.date * 1000L).formatConversationDate(LocalContext.current),
                    fontSize = look.textSize * 0.8f,
                    fontWeight = if (isUnread) FontWeight.Bold else FontWeight.Normal,
                    color = if (isUnread) colors.primary else colors.onSurfaceVariant,
                )
            }
            Spacer(Modifier.height(3.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Snippet(conversation, look, Modifier.weight(1f))
                if (look.isMuted) {
                    SmallIcon(Icons.Outlined.NotificationsOff, stringResource(R.string.muted_until_turned_on))
                }
                if (look.isPinned) {
                    SmallIcon(Icons.Filled.PushPin, null)
                }
                if (isUnread) {
                    UnreadBadge(conversation.unreadCount, look.textSize)
                }
            }
        }
    }
}

@Composable
private fun Snippet(conversation: Conversation, look: RowLook, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    val isUnread = !conversation.read
    val text = buildAnnotatedString {
        if (!look.draft.isNullOrEmpty()) {
            withStyle(SpanStyle(color = colors.primary, fontStyle = FontStyle.Italic)) {
                append(stringResource(R.string.draft))
            }
            append("  ")
            append(look.draft)
        } else {
            append(conversation.snippet)
        }
    }
    Text(
        text = text,
        fontSize = look.textSize * 0.9f,
        fontWeight = if (isUnread) FontWeight.SemiBold else FontWeight.Normal,
        color = if (isUnread) colors.onBackground else colors.onBackground.copy(alpha = READ_SNIPPET_ALPHA),
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier,
    )
}

@Composable
private fun SmallIcon(icon: ImageVector, description: String?) {
    Icon(icon, description, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(16.dp))
}

@Composable
private fun UnreadBadge(count: Int, textSize: TextUnit) {
    val label = when {
        count > MAX_UNREAD_BADGE -> "$MAX_UNREAD_BADGE+"
        count <= 0 -> ""
        else -> count.toString()
    }
    Box(
        modifier = Modifier
            .defaultMinSize(minWidth = 22.dp, minHeight = 22.dp)
            .background(MaterialTheme.colorScheme.primary, CircleShape)
            .padding(horizontal = 6.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            fontSize = textSize * 0.75f,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onPrimary,
        )
    }
}

/** The colored band revealed under a swiped row, with the action's icon and name. */
@Composable
private fun SwipeBackground(
    state: SwipeToDismissBoxState,
    conversation: Conversation,
    swipeRight: Int,
    swipeLeft: Int,
) {
    val action = actionFor(state.dismissDirection, swipeRight, swipeLeft)
    if (action == SWIPE_ACTION_NONE) {
        return
    }
    val (color, icon, label) = when (action) {
        SWIPE_ACTION_DELETE -> Triple(
            DELETE_COLOR, Icons.Outlined.Delete, stringResource(org.fossify.commons.R.string.delete)
        )
        SWIPE_ACTION_ARCHIVE -> Triple(ARCHIVE_COLOR, Icons.Outlined.Archive, stringResource(R.string.archive))
        else -> if (conversation.read) {
            Triple(READ_COLOR, Icons.Outlined.MarkEmailUnread, stringResource(R.string.mark_as_unread))
        } else {
            Triple(READ_COLOR, Icons.Outlined.MarkEmailRead, stringResource(R.string.mark_as_read))
        }
    }
    val isToRight = state.dismissDirection == SwipeToDismissBoxValue.StartToEnd
    Row(
        modifier = Modifier.fillMaxSize().background(color).padding(horizontal = 24.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = if (isToRight) Arrangement.Start else Arrangement.End,
    ) {
        // The icon grows as the swipe nears the point where it acts
        val iconSize = (20 + 8 * state.progress.coerceIn(0f, 1f)).dp
        Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(iconSize))
        Spacer(Modifier.width(8.dp))
        Text(label, color = Color.White, fontWeight = FontWeight.Bold)
    }
}
