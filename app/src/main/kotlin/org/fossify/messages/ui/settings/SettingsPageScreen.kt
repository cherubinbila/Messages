package org.fossify.messages.ui.settings

import androidx.compose.ui.draw.clip
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.material.icons.filled.DragHandle
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.zIndex
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.RowScope
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import org.fossify.messages.ui.Avatar

private const val HIGHLIGHT_MILLIS = 900L
private const val HIGHLIGHT_ALPHA = 0.16f
private const val HINT_MAX_LINES = 3

/**
 * A settings page: its title, then its [sections] as rounded cards under their labels, after an
 * optional [header] (the bubbles preview of "Appearance"). Opened from a search result, the
 * setting [highlightId] comes into view and flashes once.
 */
@Composable
fun SettingsPageScreen(
    title: String,
    sections: List<SettingsSection>,
    highlightId: Int?,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    header: (@Composable () -> Unit)? = null,
    emptyText: String? = null,
    actions: @Composable RowScope.() -> Unit = {},
) {
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    val listState = rememberLazyListState()
    var flashing by remember { mutableStateOf(highlightId) }
    LaunchedEffect(highlightId) {
        val sectionIndex = sections.indexOfFirst { section -> section.entries.any { it.id == highlightId } }
        if (sectionIndex >= 0) {
            listState.animateScrollToItem(sectionIndex + if (header != null) 1 else 0)
            delay(HIGHLIGHT_MILLIS)
        }
        flashing = null
    }

    Scaffold(
        modifier = modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            LargeTopAppBar(
                title = { Text(title) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(org.fossify.commons.R.string.back))
                    }
                },
                actions = actions,
                scrollBehavior = scrollBehavior,
            )
        },
    ) { padding ->
        LazyColumn(
            state = listState,
            contentPadding = PaddingValues(
                start = 14.dp,
                end = 14.dp,
                top = padding.calculateTopPadding(),
                bottom = padding.calculateBottomPadding() + 16.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            header?.let { item { it() } }
            if (sections.isEmpty() && emptyText != null) {
                item {
                    Text(
                        text = emptyText,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth().padding(32.dp),
                    )
                }
            }
            sections.forEach { section ->
                item { Section(section, flashing) }
            }
        }
    }
}

@Composable
private fun Section(section: SettingsSection, flashing: Int?) {
    Column {
        section.label?.let {
            Text(
                text = it,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(start = 8.dp, top = 4.dp, bottom = 8.dp),
            )
        }
        Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceVariant) {
            val onMove = section.onMove
            if (onMove != null) {
                ReorderableEntries(section.entries.filterIsInstance<SettingItem>(), flashing, onMove)
                return@Surface
            }
            Column {
                section.entries.forEachIndexed { index, entry ->
                    if (index > 0) {
                        HorizontalDivider(thickness = 1.5.dp, color = MaterialTheme.colorScheme.background)
                    }
                    when (entry) {
                        is SettingItem -> ItemRow(entry, flashing == entry.id)
                        is SettingSegments -> SegmentsRow(entry)
                    }
                }
            }
        }
    }
}

/**
 * Lines that can be put in another order: dragged by their handle, a line follows the finger and
 * swaps with its neighbour once past half of it; [onMove] gets the move when the finger lifts.
 */
@Composable
private fun ReorderableEntries(items: List<SettingItem>, flashing: Int?, onMove: (from: Int, to: Int) -> Unit) {
    val state = remember(items.map { it.title }) { ReorderState(items.size) }
    val currentOnMove by rememberUpdatedState(onMove)
    Column {
        state.order.forEachIndexed { position, index ->
            key(index) {
                if (position > 0) {
                    HorizontalDivider(thickness = 1.5.dp, color = MaterialTheme.colorScheme.background)
                }
                val isDragged = state.dragged == index
                val handle = Modifier.pointerInput(state, index) {
                    detectDragGestures(
                        onDragStart = { state.start(index) },
                        onDragEnd = { state.finish(currentOnMove) },
                        onDragCancel = { state.finish(currentOnMove) },
                    ) { change, amount ->
                        change.consume()
                        state.drag(amount.y)
                    }
                }
                // Opaque, so the lines it passes over do not show through
                val tone = if (isDragged) {
                    MaterialTheme.colorScheme.primary.copy(alpha = HIGHLIGHT_ALPHA)
                        .compositeOver(MaterialTheme.colorScheme.surfaceVariant)
                } else {
                    Color.Transparent
                }
                Box(
                    Modifier
                        .onSizeChanged { state.heights[index] = it.height }
                        .zIndex(if (isDragged) 1f else 0f)
                        .graphicsLayer { translationY = if (isDragged) state.offset else 0f }
                        .background(tone),
                ) {
                    ItemRow(items[index], flashing == items[index].id, dragHandle = DragHandle(handle))
                }
            }
        }
    }
}

/** The gesture of a line's drag handle. */
private class DragHandle(val gesture: Modifier)

/** The lines' order while one is dragged, the dragged line and how far it is from its place. */
private class ReorderState(count: Int) {
    var order by mutableStateOf(List(count) { it })
    var dragged by mutableStateOf<Int?>(null)
    var offset by mutableFloatStateOf(0f)
    val heights = mutableMapOf<Int, Int>()

    fun start(index: Int) {
        dragged = index
        offset = 0f
    }

    fun drag(dy: Float) {
        val index = dragged ?: return
        offset += dy
        val current = order.indexOf(index)
        val next = order.getOrNull(current + 1)?.let { heights[it] ?: 0 }
        val previous = order.getOrNull(current - 1)?.let { heights[it] ?: 0 }
        if (next != null && offset > next / 2f) {
            order = order.toMutableList().apply { add(current + 1, removeAt(current)) }
            offset -= next
        } else if (previous != null && offset < -previous / 2f) {
            order = order.toMutableList().apply { add(current - 1, removeAt(current)) }
            offset += previous
        }
    }

    fun finish(onMove: (from: Int, to: Int) -> Unit) {
        val from = dragged ?: return
        val to = order.indexOf(from)
        dragged = null
        offset = 0f
        if (from != to) {
            onMove(from, to)
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ItemRow(item: SettingItem, isFlashing: Boolean, dragHandle: DragHandle? = null) {
    val flash by animateColorAsState(
        if (isFlashing) MaterialTheme.colorScheme.primary.copy(alpha = HIGHLIGHT_ALPHA) else Color.Transparent
    )
    val checked = item.checked
    val rowModifier = when {
        checked != null -> Modifier.selectable(selected = checked, role = Role.Switch, onClick = item.onClick)
        item.onLongClick != null -> Modifier.combinedClickable(onLongClick = item.onLongClick, onClick = item.onClick)
        else -> Modifier.clickable(onClick = item.onClick)
    }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .background(flash)
            .then(rowModifier)
            .heightIn(min = 58.dp)
            .padding(horizontal = 16.dp, vertical = 10.dp),
    ) {
        item.avatar?.let {
            Avatar(it.name, it.photoUri, isGroup = false, size = 40.dp, photoData = it.photoData)
            Spacer(Modifier.width(14.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(item.title, style = MaterialTheme.typography.bodyLarge)
            item.hint?.let {
                Text(
                    text = it,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = HINT_MAX_LINES,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        item.value?.let {
            Spacer(Modifier.width(12.dp))
            Text(
                text = it,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.primary,
            )
        }
        item.swatch?.let { color ->
            Spacer(Modifier.width(12.dp))
            Box(
                Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(Color(color))
                    .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape)
            )
        }
        if (checked != null) {
            Spacer(Modifier.width(14.dp))
            Switch(
                checked = checked,
                onCheckedChange = null,
                thumbContent = if (checked) {
                    { Icon(Icons.Filled.Check, null, Modifier.size(SwitchDefaults.IconSize)) }
                } else {
                    null
                },
            )
        }
        dragHandle?.let { handle ->
            Spacer(Modifier.width(8.dp))
            Icon(
                Icons.Filled.DragHandle,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = handle.gesture.size(32.dp).padding(4.dp),
            )
        }
    }
}

@Composable
private fun SegmentsRow(segments: SettingSegments) {
    Column(Modifier.padding(14.dp)) {
        Text(
            text = segments.title,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.primary,
        )
        Spacer(Modifier.height(10.dp))
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.background, CircleShape)
                .padding(4.dp),
        ) {
            segments.options.forEach { option ->
                val isSelected = option.value == segments.selected
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 40.dp)
                        .background(
                            if (isSelected) MaterialTheme.colorScheme.surfaceVariant else Color.Transparent,
                            CircleShape,
                        )
                        .selectable(
                            selected = isSelected,
                            role = Role.RadioButton,
                            onClick = { segments.onSelect(option.value) },
                        )
                        .semantics { contentDescription = option.label },
                ) {
                    val tint = if (isSelected) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                    val sample = option.sampleSizeSp
                    if (sample != null) {
                        Text(
                            text = "A",
                            modifier = Modifier.clearAndSetSemantics {},
                            fontSize = sample.sp,
                            fontWeight = FontWeight.Medium,
                            color = tint,
                        )
                    } else {
                        Text(
                            text = option.label,
                            modifier = Modifier.clearAndSetSemantics {}.padding(horizontal = 6.dp),
                            style = MaterialTheme.typography.labelLarge,
                            textAlign = TextAlign.Center,
                            color = tint,
                        )
                    }
                }
            }
        }
    }
}
