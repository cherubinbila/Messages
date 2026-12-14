package org.fossify.messages.ui.thread

import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import org.fossify.commons.extensions.getProperTextColor
import org.fossify.commons.extensions.getTextSize
import org.fossify.messages.R
import org.fossify.messages.adapters.getBubblePosition
import org.fossify.messages.extensions.getActiveSims
import org.fossify.messages.helpers.SimBadgeDrawable
import org.fossify.messages.helpers.formatRelativeDay
import org.fossify.commons.extensions.formatTime
import org.fossify.messages.models.Message
import org.fossify.messages.models.ThreadItem
import org.fossify.messages.models.ThreadItem.ThreadDateTime
import org.fossify.messages.models.ThreadItem.ThreadError
import org.fossify.messages.models.ThreadItem.ThreadReactions
import org.fossify.messages.models.ThreadItem.ThreadSending

private const val ERROR_ARGB = 0xFFE53935
private const val PILL_TEXT_SCALE = 0.72f
private const val SMALL_TEXT_SCALE = 0.8f

/** The messages of a conversation, with their date pills, reactions and sending states. */
@Composable
fun ThreadMessageList(controller: ThreadMessagesController, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val version = controller.styleVersion
    val textSize = remember(version) { with(density) { context.getTextSize().toSp() } }
    val hasMultipleSims = remember { context.getActiveSims().size > 1 }
    val items = controller.currentList

    LazyColumn(
        state = controller.listState,
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 16.dp, bottom = 8.dp),
    ) {
        itemsIndexed(items, key = { _, item -> itemKey(item) }) { index, item ->
            when (item) {
                is Message -> MessageItem(
                    message = item,
                    position = getBubblePosition(items, index),
                    controller = controller,
                    textSize = textSize,
                    version = version,
                )
                is ThreadDateTime -> DatePill(item, textSize, hasMultipleSims)
                is ThreadError -> ErrorRow(item, textSize) { controller.onItemClick(item) }
                is ThreadSending -> StatusRow(stringResource(R.string.sending), textSize)
                is ThreadReactions -> ReactionsRow(item, textSize)
            }
        }
    }
}

private fun itemKey(item: ThreadItem): Any = when (item) {
    is Message -> "m${item.getStableId()}"
    is ThreadDateTime -> "d${item.date}_${item.simID}"
    is ThreadError -> "e${item.messageId}"
    is ThreadSending -> "s${item.messageId}"
    is ThreadReactions -> "r${item.messageKey}"
}

/** "Aujourd'hui · 09:12" in a pill, with the SIM drawing when the phone has several SIMs. */
@Composable
private fun DatePill(item: ThreadDateTime, textSize: TextUnit, showSim: Boolean) {
    val context = LocalContext.current
    val millis = item.date * 1000L
    val label = remember(millis) { "${millis.formatRelativeDay(context)} · ${millis.formatTime(context)}" }
    Box(Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 4.dp), contentAlignment = Alignment.Center) {
        Surface(shape = CircleShape, color = MaterialTheme.colorScheme.surfaceVariant) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 3.dp),
            ) {
                if (showSim) {
                    SimBadge(item.simID)
                    Spacer(Modifier.width(6.dp))
                }
                Text(
                    text = label,
                    fontSize = textSize * PILL_TEXT_SCALE,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun SimBadge(number: String) {
    val context = LocalContext.current
    val sizePx = with(LocalDensity.current) { 15.dp.roundToPx() }
    val bitmap = remember(number) {
        SimBadgeDrawable(context, number, context.getProperTextColor())
            .toBitmap(sizePx * 4 / 5, sizePx)
            .asImageBitmap()
    }
    Image(bitmap, contentDescription = null, modifier = Modifier.size(12.dp, 15.dp))
}

@Composable
private fun ErrorRow(error: ThreadError, textSize: TextUnit, onClick: () -> Unit) {
    val retryHint = stringResource(if (error.willRetry) R.string.auto_retry_pending else R.string.touch_to_retry)
    val text = if (error.reason != null || error.willRetry) {
        listOfNotNull(error.reason, retryHint).joinToString("\n")
    } else {
        stringResource(R.string.message_not_sent_touch_retry)
    }
    Text(
        text = text,
        color = Color(ERROR_ARGB),
        fontSize = textSize * SMALL_TEXT_SCALE,
        textAlign = TextAlign.End,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 4.dp),
    )
}

@Composable
private fun StatusRow(text: String, textSize: TextUnit) {
    Text(
        text = text,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        fontSize = textSize * SMALL_TEXT_SCALE,
        textAlign = TextAlign.End,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 2.dp),
    )
}

/** The reactions to a message, in a small pill under its bubble. */
@Composable
private fun ReactionsRow(item: ThreadReactions, textSize: TextUnit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            // Received reactions line up with the bubble, after the sender photo
            .padding(start = if (item.isReceived) RECEIVED_BUBBLE_START else 12.dp, end = 12.dp),
        horizontalArrangement = if (item.isReceived) Arrangement.Start else Arrangement.End,
    ) {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.background,
            border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.surfaceVariant),
            modifier = Modifier.padding(top = 2.dp),
        ) {
            Text(
                text = item.reactions.joinToString("  "),
                fontSize = textSize * SMALL_TEXT_SCALE,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
            )
        }
    }
}
