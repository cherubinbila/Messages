package org.fossify.messages.applock

import android.content.Context
import androidx.core.content.edit

/**
 * The lock's settings and secrets, in a file of their own that Android backups leave out (see
 * res/xml/backup_rules.xml), so the code's digest never leaves the phone.
 */
class LockStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(FILE_NAME, Context.MODE_PRIVATE)

    var isEnabled: Boolean
        get() = prefs.getBoolean(ENABLED, false)
        set(value) = prefs.edit(commit = true) { putBoolean(ENABLED, value) }

    /** [METHOD_DEVICE] or [METHOD_PIN]. */
    var method: Int
        get() = prefs.getInt(METHOD, METHOD_DEVICE)
        set(value) = prefs.edit(commit = true) { putInt(METHOD, value) }

    /** The code's digest, see [PinHasher]; empty without a code. */
    var pinRecord: String
        get() = prefs.getString(PIN_RECORD, "").orEmpty()
        set(value) = prefs.edit(commit = true) { putString(PIN_RECORD, value) }

    /** How many digits the code has, so it is checked as soon as typed; 0 when not known. */
    var pinLength: Int
        get() = prefs.getInt(PIN_LENGTH, 0)
        set(value) = prefs.edit(commit = true) { putInt(PIN_LENGTH, value) }

    /** Whether a fingerprint or face may stand in for the app's code. */
    var useBiometrics: Boolean
        get() = prefs.getBoolean(USE_BIOMETRICS, true)
        set(value) = prefs.edit { putBoolean(USE_BIOMETRICS, value) }

    /** How long the app may stay in the background before it locks again. */
    var relockAfterMs: Long
        get() = prefs.getLong(RELOCK_AFTER, DEFAULT_RELOCK_MS)
        set(value) = prefs.edit { putLong(RELOCK_AFTER, value) }

    /** Whether the app's screens stay blank in recent apps and screenshots. */
    var hideInRecents: Boolean
        get() = prefs.getBoolean(HIDE_IN_RECENTS, false)
        set(value) = prefs.edit { putBoolean(HIDE_IN_RECENTS, value) }

    /** Wrong codes typed since the last right one. Written at once, so killing the app cannot undo it. */
    var failedAttempts: Int
        get() = prefs.getInt(FAILED_ATTEMPTS, 0)
        set(value) = prefs.edit(commit = true) { putInt(FAILED_ATTEMPTS, value) }

    /** When the current pause began, in time since the phone started; 0 without a pause. */
    var pauseStartElapsedMs: Long
        get() = prefs.getLong(PAUSE_START_ELAPSED, 0L)
        set(value) = prefs.edit(commit = true) { putLong(PAUSE_START_ELAPSED, value) }

    /** Which start of the phone the pause began in, so a restart is noticed. */
    var pauseBootCount: Int
        get() = prefs.getInt(PAUSE_BOOT_COUNT, -1)
        set(value) = prefs.edit(commit = true) { putInt(PAUSE_BOOT_COUNT, value) }

    /** Set when the old pattern lock could not be carried over, to tell the user once. */
    var lostPatternLock: Boolean
        get() = prefs.getBoolean(LOST_PATTERN_LOCK, false)
        set(value) = prefs.edit { putBoolean(LOST_PATTERN_LOCK, value) }

    /** Removes the code, its pauses and failed attempts. */
    fun clearPin() = prefs.edit(commit = true) {
        remove(PIN_RECORD)
        remove(PIN_LENGTH)
        remove(FAILED_ATTEMPTS)
        remove(PAUSE_BOOT_COUNT)
        remove(PAUSE_START_ELAPSED)
    }

    companion object {
        const val FILE_NAME = "app_lock"
        const val METHOD_DEVICE = 0
        const val METHOD_PIN = 1
        const val DEFAULT_RELOCK_MS = 60_000L

        private const val ENABLED = "enabled"
        private const val METHOD = "method"
        private const val PIN_RECORD = "pin_record"
        private const val PIN_LENGTH = "pin_length"
        private const val USE_BIOMETRICS = "use_biometrics"
        private const val RELOCK_AFTER = "relock_after_ms"
        private const val HIDE_IN_RECENTS = "hide_in_recents"
        private const val FAILED_ATTEMPTS = "failed_attempts"
        private const val PAUSE_BOOT_COUNT = "pause_boot_count"
        private const val PAUSE_START_ELAPSED = "pause_start_elapsed"
        private const val LOST_PATTERN_LOCK = "lost_pattern_lock"
    }
}
