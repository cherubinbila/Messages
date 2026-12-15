package org.fossify.messages.applock

import android.content.Context
import org.fossify.commons.extensions.baseConfig
import org.fossify.commons.helpers.PROTECTION_PIN

/** Moving from the lock of older versions, Fossify's, to the app's own. */
object FossifyLockMigration {
    /**
     * Carries over the lock of older versions, then turns theirs off: a code is kept and stored
     * the new way at its first use; a fingerprint or pattern becomes the phone's own lock. On a
     * phone without a screen lock, a pattern cannot be carried over: the old lock then stays on,
     * never leaving the app open, until a new one is chosen; the user is reminded at each start.
     */
    fun migrate(context: Context, store: LockStore) {
        val old = context.baseConfig
        if (!old.isAppPasswordProtectionOn) {
            return
        }
        val wasPin = old.appProtectionType == PROTECTION_PIN && old.appPasswordHash.isNotEmpty()
        when {
            wasPin -> {
                store.pinRecord = PinHasher.legacyRecord(old.appPasswordHash)
                store.pinLength = 0
                store.method = LockStore.METHOD_PIN
                store.useBiometrics = false
                store.isEnabled = true
            }
            AppLock.isDeviceSecure(context) -> {
                store.method = LockStore.METHOD_DEVICE
                store.isEnabled = true
            }
            else -> {
                store.lostPatternLock = true
                return
            }
        }
        store.hideInRecents = store.isEnabled
        dropFossifyLock(context)
    }

    /** Turns off the lock of older versions, kept until now when it could not be carried over. */
    fun dropFossifyLock(context: Context) {
        val old = context.baseConfig
        old.isAppPasswordProtectionOn = false
        old.appPasswordHash = ""
        old.passwordRetryCount = 0
    }
}
