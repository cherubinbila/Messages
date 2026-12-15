package org.fossify.messages.applock

import androidx.activity.ComponentActivity
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.fossify.messages.R
import org.fossify.messages.applock.LockScreenState.Companion.MAX_PIN_LENGTH
import org.fossify.messages.applock.LockScreenState.Companion.MIN_PIN_LENGTH
import java.util.Locale

/**
 * Typing the app's code on the lock screen: checked as soon as it has as many digits as the code,
 * or on OK when that is not known; wrong codes lead to growing pauses. Also choosing a new code,
 * typed twice. [onAccepted] runs on the right code, or once the new one is saved.
 */
@Suppress("TooManyFunctions") // The code's whole flow: typing, checking, choosing, pausing
class PinPad(
    private val activity: ComponentActivity,
    private val state: LockScreenState,
    private val store: LockStore,
    private val idleTitle: String,
    private val onAccepted: () -> Unit,
) {
    private val policy = LockoutPolicy(activity, store)
    private var isChoosing = false
    private var firstChoice: String? = null
    private var isBusy = false
    private var pauseTicker: Job? = null

    fun startChecking() {
        isChoosing = false
        state.showOk = store.pinLength == 0
        state.slots = store.pinLength.takeIf { it > 0 } ?: MIN_PIN_LENGTH
        showIdle()
        watchPause()
    }

    fun startChoosing() {
        isChoosing = true
        firstChoice = null
        state.showOk = true
        state.showBiometric = false
        state.slots = MIN_PIN_LENGTH
        show(R.string.lock_choose_code, activity.getString(R.string.lock_choose_code_hint), isError = false)
    }

    fun isPaused() = !isChoosing && policy.remainingMs() > 0

    fun onDigit(digit: Char) {
        if (isBusy || !state.isKeypadEnabled || state.entered.length >= MAX_PIN_LENGTH) {
            return
        }
        state.entered += digit
        val length = store.pinLength
        if (!isChoosing && length > 0 && state.entered.length == length) {
            check(state.entered)
        }
    }

    fun onErase() {
        if (!isBusy) {
            state.entered = state.entered.dropLast(1)
        }
    }

    fun onOk() {
        val pin = state.entered
        when {
            isBusy -> Unit
            pin.length < MIN_PIN_LENGTH -> {
                state.subtitle = activity.getString(R.string.lock_choose_code_hint)
                state.isError = true
            }
            isChoosing -> choose(pin)
            else -> check(pin)
        }
    }

    private fun check(pin: String) {
        isBusy = true
        // Counted before checking, so killing the app during the check cannot hide a wrong code
        policy.recordFailure()
        activity.lifecycleScope.launch {
            val record = store.pinRecord
            val isRight = withContext(Dispatchers.Default) { PinHasher.verify(pin, record) }
            if (isRight) {
                policy.reset()
                if (PinHasher.isLegacy(record) || store.pinLength != pin.length) {
                    save(pin)
                }
                onAccepted()
            } else {
                isBusy = false
                state.entered = ""
                if (!watchPause()) {
                    val left = policy.attemptsBeforePause()
                    val hint = activity.resources.getQuantityString(R.plurals.lock_attempts_left, left, left)
                    show(R.string.lock_wrong_code, hint, isError = true)
                }
            }
        }
    }

    private fun choose(pin: String) {
        val first = firstChoice
        state.entered = ""
        when {
            first == null -> {
                firstChoice = pin
                show(R.string.lock_confirm_code, "", isError = false)
            }
            first == pin -> {
                isBusy = true
                activity.lifecycleScope.launch {
                    save(pin)
                    policy.reset()
                    onAccepted()
                }
            }
            else -> {
                firstChoice = null
                show(R.string.lock_choose_code, activity.getString(R.string.lock_codes_differ), isError = true)
            }
        }
    }

    private suspend fun save(pin: String) {
        val record = withContext(Dispatchers.Default) { PinHasher.hash(pin) }
        store.pinRecord = record
        store.pinLength = pin.length
    }

    /** Shows the pause and counts it down while one runs; false when none does. */
    private fun watchPause(): Boolean {
        if (policy.remainingMs() == 0L) {
            return false
        }
        pauseTicker?.cancel()
        pauseTicker = activity.lifecycleScope.launch {
            state.isKeypadEnabled = false
            var remaining = policy.remainingMs()
            while (remaining > 0) {
                val wait = activity.getString(R.string.lock_wait, formatDuration(remaining))
                show(R.string.lock_too_many, wait, isError = true)
                delay(TICK_MS)
                remaining = policy.remainingMs()
            }
            state.isKeypadEnabled = true
            showIdle()
        }
        return true
    }

    private fun showIdle() {
        val hint = if (state.showBiometric) R.string.lock_hint_pin_biometric else R.string.lock_hint_pin
        state.title = idleTitle
        state.subtitle = activity.getString(hint)
        state.isError = false
    }

    private fun show(titleRes: Int, subtitle: String, isError: Boolean) {
        state.title = activity.getString(titleRes)
        state.subtitle = subtitle
        state.isError = isError
    }

    private fun formatDuration(ms: Long): String {
        val seconds = (ms + TICK_MS - 1) / TICK_MS
        return String.format(Locale.ROOT, "%d:%02d", seconds / SECONDS_PER_MINUTE, seconds % SECONDS_PER_MINUTE)
    }

    companion object {
        private const val TICK_MS = 1000L
        private const val SECONDS_PER_MINUTE = 60
    }
}
