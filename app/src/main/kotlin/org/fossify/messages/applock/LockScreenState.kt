package org.fossify.messages.applock

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/** What the lock screen shows: its texts, the digits typed so far, and which keys are offered. */
class LockScreenState {
    var title by mutableStateOf("")
    var subtitle by mutableStateOf("")
    var isError by mutableStateOf(false)
    var entered by mutableStateOf("")
    var slots by mutableIntStateOf(MIN_PIN_LENGTH)
    var isKeypadEnabled by mutableStateOf(true)
    var showKeypad by mutableStateOf(true)
    var showOk by mutableStateOf(false)
    var showBiometric by mutableStateOf(false)

    companion object {
        const val MIN_PIN_LENGTH = 4
        const val MAX_PIN_LENGTH = 8
    }
}

/** What the lock screen's buttons do. */
class LockScreenActions(
    val onDigit: (Char) -> Unit,
    val onErase: () -> Unit,
    val onOk: () -> Unit,
    val onBiometric: () -> Unit,
    val onUnlockDevice: () -> Unit,
)
