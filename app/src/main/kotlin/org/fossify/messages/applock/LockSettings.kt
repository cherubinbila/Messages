package org.fossify.messages.applock

import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import org.fossify.commons.extensions.toast
import org.fossify.commons.models.RadioItem
import org.fossify.messages.R
import org.fossify.messages.dialogs.RadioGroupDialog
import org.fossify.messages.helpers.SETTING_TEXTS
import org.fossify.messages.ui.settings.SegmentOption
import org.fossify.messages.ui.settings.SettingEntry
import org.fossify.messages.ui.settings.SettingItem
import org.fossify.messages.ui.settings.SettingSegments

/**
 * The lines of the Security page: the lock, its method, the code, the fingerprint, when to lock
 * again, and hiding the app in recent apps. Turning the lock off, changing its method or its code
 * first asks for the current unlock. Built while [activity] is created, as it waits for results.
 */
@Suppress("TooManyFunctions") // One page: each line, and the checks asked before changing it
class LockSettings(private val activity: AppCompatActivity, private val refresh: () -> Unit) {
    // Read once the screen exists: the activity has no context yet while it is being built
    private val store by lazy { LockStore(activity) }
    private var afterVerify: (() -> Unit)? = null
    private var afterNewPin: (() -> Unit)? = null

    private val verify = activity.registerForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        val next = afterVerify
        afterVerify = null
        if (it.resultCode == AppCompatActivity.RESULT_OK) next?.invoke()
        refresh()
    }

    private val choosePin = activity.registerForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        val next = afterNewPin
        afterNewPin = null
        if (it.resultCode == AppCompatActivity.RESULT_OK) next?.invoke()
        refresh()
    }

    fun builders(): Map<Int, () -> List<SettingEntry>> = mapOf(
        R.id.settings_app_password_protection_holder to {
            activity.switch(R.id.settings_app_password_protection_holder, store.isEnabled, refresh) { on ->
                if (on) turnOn() else whenVerified(::turnOff)
            }
        },
        R.id.settings_lock_method_holder to { if (store.isEnabled) methodEntry() else emptyList() },
        R.id.settings_lock_change_code_holder to {
            if (isPinOn()) {
                activity.entry(R.id.settings_lock_change_code_holder) { whenVerified { askNewPin {} } }
            } else {
                emptyList()
            }
        },
        R.id.settings_lock_biometrics_holder to {
            if (isPinOn() && BiometricGate.canUseFingerprint(activity)) {
                activity.switch(R.id.settings_lock_biometrics_holder, isBiometricsOn(), refresh) { on ->
                    if (on) {
                        // Asks for the code, so a finger added to the phone cannot let itself in
                        whenVerified { store.useBiometrics = BiometricKey.create() }
                    } else {
                        store.useBiometrics = false
                        BiometricKey.delete()
                    }
                }
            } else {
                emptyList()
            }
        },
        R.id.settings_lock_relock_after_holder to {
            if (store.isEnabled) {
                val delay = activity.relockText(store.relockAfterMs)
                activity.entry(R.id.settings_lock_relock_after_holder, delay, ::pickRelockDelay)
            } else {
                emptyList()
            }
        },
        R.id.settings_lock_hide_recents_holder to {
            activity.switch(R.id.settings_lock_hide_recents_holder, store.hideInRecents, refresh) {
                store.hideInRecents = it
                AppLock.updateSecureFlag(activity)
            }
        },
    )

    private fun isPinOn() = store.isEnabled && store.method == LockStore.METHOD_PIN

    private fun isBiometricsOn() = store.useBiometrics && BiometricKey.cipher() != null

    /** A new code: the fingerprint shortcut gets a new key, bound to the fingerprints of today. */
    private fun onNewPin() {
        BiometricKey.delete()
        store.useBiometrics = BiometricGate.canUseFingerprint(activity) && BiometricKey.create()
    }

    /** With a screen lock on the phone, the phone's lock, checked once; otherwise a new app code. */
    private fun turnOn() {
        if (AppLock.isDeviceSecure(activity)) {
            store.method = LockStore.METHOD_DEVICE
            afterVerify = { enable() }
            verify.launch(LockActivity.intent(activity, LockActivity.MODE_VERIFY))
        } else {
            askNewPin {
                store.method = LockStore.METHOD_PIN
                enable()
            }
        }
    }

    private fun enable() {
        FossifyLockMigration.dropFossifyLock(activity)
        store.isEnabled = true
        store.hideInRecents = true
        AppLock.unlock()
        AppLock.updateSecureFlag(activity)
    }

    private fun turnOff() {
        store.isEnabled = false
        store.clearPin()
        BiometricKey.delete()
        store.method = LockStore.METHOD_DEVICE
    }

    private fun methodEntry(): List<SettingEntry> {
        val options = listOf(
            SegmentOption(LockStore.METHOD_DEVICE, activity.getString(R.string.lock_method_device)),
            SegmentOption(LockStore.METHOD_PIN, activity.getString(R.string.lock_method_pin)),
        )
        return listOf(
            SettingSegments(
                id = R.id.settings_lock_method_holder,
                title = activity.getString(R.string.setting_title_lock_method),
                options = options,
                selected = store.method,
                onSelect = ::changeMethod,
            )
        )
    }

    private fun changeMethod(method: Int) {
        when {
            method == store.method -> Unit
            method == LockStore.METHOD_PIN -> whenVerified {
                askNewPin { store.method = LockStore.METHOD_PIN }
            }
            !AppLock.isDeviceSecure(activity) -> activity.toast(R.string.lock_needs_device_lock)
            else -> whenVerified {
                store.method = LockStore.METHOD_DEVICE
                store.clearPin()
                BiometricKey.delete()
            }
        }
    }

    private fun whenVerified(action: () -> Unit) {
        afterVerify = action
        verify.launch(LockActivity.intent(activity, LockActivity.MODE_VERIFY))
    }

    private fun askNewPin(onSaved: () -> Unit) {
        afterNewPin = {
            onNewPin()
            onSaved()
        }
        choosePin.launch(LockActivity.intent(activity, LockActivity.MODE_SET_PIN))
    }

    private fun pickRelockDelay() {
        val items = RELOCK_DELAYS.mapIndexed { index, ms -> RadioItem(index, activity.relockText(ms), ms) }
        RadioGroupDialog(activity, items, RELOCK_DELAYS.indexOf(store.relockAfterMs)) {
            store.relockAfterMs = it as Long
            refresh()
        }
    }

    companion object {
        const val MINUTE_MS = 60_000L
        private val RELOCK_DELAYS = listOf(0L, MINUTE_MS, 5 * MINUTE_MS, 15 * MINUTE_MS, 60 * MINUTE_MS)
    }
}

private fun AppCompatActivity.entry(id: Int, value: String? = null, onClick: () -> Unit): List<SettingEntry> {
    val text = SETTING_TEXTS[id]
    val title = text?.let { getString(it.titleRes) }.orEmpty()
    return listOf(SettingItem(id, title, text?.hintRes?.let(::getString), value, onClick = onClick))
}

/** A setting with a switch, which hands the new state to [onChange] then shows the result. */
private fun AppCompatActivity.switch(
    id: Int,
    checked: Boolean,
    refresh: () -> Unit,
    onChange: (Boolean) -> Unit,
): List<SettingEntry> {
    val text = SETTING_TEXTS[id]
    val title = text?.let { getString(it.titleRes) }.orEmpty()
    return listOf(
        SettingItem(id, title, text?.hintRes?.let(::getString), null, checked) {
            onChange(!checked)
            refresh()
        }
    )
}

private fun AppCompatActivity.relockText(ms: Long) = if (ms == 0L) {
    getString(R.string.relock_immediately)
} else {
    getString(R.string.relock_minutes, ms / LockSettings.MINUTE_MS)
}
