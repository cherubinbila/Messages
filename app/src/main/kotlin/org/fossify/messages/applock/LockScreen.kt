package org.fossify.messages.applock

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Backspace
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Fingerprint
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.fossify.messages.R

private const val DISABLED_ALPHA = 0.35f
private const val TILE_ALPHA = 0.12f
private val KEY_SIZE = 76.dp

/**
 * The lock screen: a lock on a soft tile, a title and a hint, then either the code's dots over a
 * round keypad, or for the phone's own lock a single button opening the system's window.
 */
@Composable
fun LockScreen(state: LockScreenState, actions: LockScreenActions, modifier: Modifier = Modifier) {
    Surface(modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.safeDrawingPadding().padding(top = 72.dp, bottom = 24.dp),
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(72.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = TILE_ALPHA)),
            ) {
                Icon(Icons.Outlined.Lock, null, Modifier.size(32.dp), tint = MaterialTheme.colorScheme.primary)
            }
            Text(
                text = state.title,
                style = MaterialTheme.typography.headlineSmall,
                modifier = Modifier.padding(top = 20.dp),
            )
            Text(
                text = state.subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = if (state.isError) {
                    MaterialTheme.colorScheme.error
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                textAlign = TextAlign.Center,
                minLines = 2,
                modifier = Modifier.widthIn(max = 300.dp).padding(top = 8.dp),
            )
            if (state.showKeypad) {
                PinDots(state)
                Spacer(Modifier.height(40.dp))
                Keypad(state, actions)
            } else {
                Button(onClick = actions.onUnlockDevice, modifier = Modifier.padding(top = 28.dp).height(48.dp)) {
                    Text(stringResource(R.string.lock_unlock))
                }
            }
        }
    }
}

@Composable
private fun PinDots(state: LockScreenState) {
    val count = maxOf(state.slots, state.entered.length)
    Row(
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier.padding(top = 18.dp).height(16.dp).semantics(mergeDescendants = true) {},
    ) {
        repeat(count) { index ->
            val filled = index < state.entered.length
            val ring = if (state.isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.outline
            Box(
                Modifier
                    .size(14.dp)
                    .clip(CircleShape)
                    .then(
                        if (filled) {
                            Modifier.background(MaterialTheme.colorScheme.primary)
                        } else {
                            Modifier.border(2.dp, ring, CircleShape)
                        }
                    )
            )
        }
    }
}

@Composable
private fun Keypad(state: LockScreenState, actions: LockScreenActions) {
    val enabled = state.isKeypadEnabled
    Column(
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier.alpha(if (enabled) 1f else DISABLED_ALPHA),
    ) {
        listOf("123", "456", "789").forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(28.dp)) {
                row.forEach { digit -> DigitKey(digit, enabled) { actions.onDigit(digit) } }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(28.dp)) {
            when {
                state.showOk -> {
                    val label = stringResource(org.fossify.commons.R.string.ok)
                    IconKey(Icons.Outlined.Check, label, enabled, actions.onOk)
                }
                state.showBiometric -> {
                    val label = stringResource(R.string.lock_use_fingerprint)
                    IconKey(Icons.Outlined.Fingerprint, label, true, actions.onBiometric)
                }
                else -> Spacer(Modifier.size(KEY_SIZE))
            }
            DigitKey('0', enabled) { actions.onDigit('0') }
            val eraseLabel = stringResource(R.string.lock_erase)
            IconKey(Icons.AutoMirrored.Outlined.Backspace, eraseLabel, enabled, actions.onErase)
        }
    }
}

@Composable
private fun DigitKey(digit: Char, enabled: Boolean, onClick: () -> Unit) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(KEY_SIZE)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
    ) {
        Text(digit.toString(), fontSize = 30.sp, color = MaterialTheme.colorScheme.onSurface)
    }
}

@Composable
private fun IconKey(icon: ImageVector, label: String, enabled: Boolean, onClick: () -> Unit) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(KEY_SIZE)
            .clip(CircleShape)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .semantics { contentDescription = label },
    ) {
        Icon(icon, null, Modifier.size(30.dp), tint = MaterialTheme.colorScheme.primary)
    }
}
