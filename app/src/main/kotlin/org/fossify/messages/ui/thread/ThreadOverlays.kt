package org.fossify.messages.ui.thread

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import org.fossify.messages.R

private const val MAX_BADGE_COUNT = 99

/** Whether the button down to the last message shows, and how many new messages wait below. */
class ScrollDownState {
    var isVisible by mutableStateOf(false)
    var newBelow by mutableIntStateOf(0)
}

/** A small round button down to the last message, with the count of new messages below it. */
@Composable
fun ScrollDownButton(state: ScrollDownState, onClick: () -> Unit, modifier: Modifier = Modifier) {
    AnimatedVisibility(
        visible = state.isVisible,
        enter = scaleIn() + fadeIn(),
        exit = scaleOut() + fadeOut(),
        modifier = modifier,
    ) {
        BadgedBox(
            badge = {
                if (state.newBelow > 0) {
                    Badge(containerColor = MaterialTheme.colorScheme.primary) {
                        val count = state.newBelow
                        Text(if (count > MAX_BADGE_COUNT) "$MAX_BADGE_COUNT+" else count.toString())
                    }
                }
            },
            modifier = Modifier.padding(4.dp),
        ) {
            SmallFloatingActionButton(
                onClick = onClick,
                containerColor = MaterialTheme.colorScheme.surfaceVariant,
                contentColor = MaterialTheme.colorScheme.onSurface,
            ) {
                Icon(Icons.Filled.KeyboardArrowDown, stringResource(R.string.scroll_to_bottom))
            }
        }
    }
}

/** In place of the message field: replying to this short code is not possible, and why on tap. */
@Composable
fun ShortCodeNotice(onInfo: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier.fillMaxWidth().padding(start = 16.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
    ) {
        Text(
            text = stringResource(R.string.invalid_short_code),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
        IconButton(onClick = onInfo) {
            Icon(Icons.Outlined.Info, stringResource(org.fossify.commons.R.string.more_info))
        }
    }
}
