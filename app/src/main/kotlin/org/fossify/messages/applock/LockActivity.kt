package org.fossify.messages.applock

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.addCallback
import androidx.appcompat.app.AppCompatActivity
import org.fossify.commons.extensions.toast
import org.fossify.messages.R
import org.fossify.messages.ui.theme.MessagesTheme
import org.fossify.messages.ui.updateSystemBars
import androidx.activity.compose.setContent

/**
 * The lock screen, over the app's screens while it is locked ([MODE_UNLOCK]); also used by the
 * settings to make sure it is the owner before a change ([MODE_VERIFY]) and to choose a new code
 * ([MODE_SET_PIN]). Never shown in recent apps, and leaving it while locked leaves the app.
 */
class LockActivity : AppCompatActivity() {
    private val store by lazy { LockStore(this) }
    private val state = LockScreenState()
    private val mode by lazy { intent.getIntExtra(EXTRA_MODE, MODE_UNLOCK) }
    private lateinit var gate: BiometricGate
    private lateinit var pinPad: PinPad
    private var wasPrompted = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        wasPrompted = savedInstanceState?.getBoolean(KEY_PROMPTED) == true
        gate = BiometricGate(this, onSuccess = ::accept, onNoDeviceLock = ::onDeviceLockGone)
        val title = getString(if (mode == MODE_UNLOCK) R.string.lock_title_locked else R.string.lock_confirm_identity)
        pinPad = PinPad(this, state, store, title, onAccepted = ::accept)
        when {
            mode == MODE_SET_PIN -> pinPad.startChoosing()
            store.method == LockStore.METHOD_DEVICE -> {
                state.showKeypad = false
                state.title = title
                state.subtitle = getString(R.string.lock_hint_device)
            }
            else -> {
                state.showBiometric = store.useBiometrics && BiometricGate.canUseFingerprint(this) &&
                    BiometricKey.cipher() != null
                pinPad.startChecking()
            }
        }
        onBackPressedDispatcher.addCallback(this) { leave() }
        updateSystemBars()
        val actions = LockScreenActions(
            onDigit = pinPad::onDigit,
            onErase = pinPad::onErase,
            onOk = pinPad::onOk,
            onBiometric = ::showFingerprint,
            onUnlockDevice = ::showDeviceLock,
        )
        setContent { MessagesTheme { LockScreen(state, actions) } }
    }

    override fun onResume() {
        super.onResume()
        if (mode == MODE_UNLOCK && !AppLock.isLocked()) {
            finish()
            return
        }
        // The system's window opens by itself once, then from the buttons
        if (!wasPrompted && mode != MODE_SET_PIN) {
            wasPrompted = true
            when {
                store.method == LockStore.METHOD_DEVICE -> showDeviceLock()
                state.showBiometric -> showFingerprint()
            }
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putBoolean(KEY_PROMPTED, wasPrompted)
    }

    private fun showDeviceLock() = gate.showDeviceLock(getString(R.string.lock_prompt_title))

    private fun showFingerprint() {
        if (pinPad.isPaused()) {
            return
        }
        val cipher = BiometricKey.cipher()
        if (cipher == null) {
            // A fingerprint or face was added since: only the code opens the app now
            store.useBiometrics = false
            state.showBiometric = false
            pinPad.startChecking()
            return
        }
        gate.showFingerprint(getString(R.string.lock_prompt_title), getString(R.string.lock_prompt_use_code), cipher)
    }

    private fun accept() {
        AppLock.unlock()
        setResult(RESULT_OK)
        finish()
    }

    /** The phone's screen lock was removed: the app lock can no longer work, so it is turned off. */
    private fun onDeviceLockGone() {
        if (store.method == LockStore.METHOD_DEVICE && !AppLock.isDeviceSecure(this)) {
            store.isEnabled = false
            toast(R.string.lock_no_device_lock)
            accept()
        }
    }

    private fun leave() {
        if (mode == MODE_UNLOCK) {
            finishAffinity()
        } else {
            setResult(RESULT_CANCELED)
            finish()
        }
    }

    companion object {
        const val MODE_UNLOCK = 0
        const val MODE_VERIFY = 1
        const val MODE_SET_PIN = 2
        private const val EXTRA_MODE = "mode"
        private const val KEY_PROMPTED = "prompted"

        fun intent(context: Context, mode: Int): Intent =
            Intent(context, LockActivity::class.java).putExtra(EXTRA_MODE, mode)
    }
}
