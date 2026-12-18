package org.fossify.messages.applock

import android.app.Activity
import android.app.KeyguardManager
import android.content.Context
import android.content.Intent
import android.os.SystemClock
import android.view.WindowManager
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ProcessLifecycleOwner

/**
 * Whether the app is locked. It starts locked whenever the lock is on, and locks again once it
 * has stayed in the background longer than the chosen delay. Each screen asks [guard] when it
 * comes to the front, which covers it with [LockActivity] while locked.
 */
object AppLock : DefaultLifecycleObserver {
    @Volatile
    private var isUnlocked = false
    private var backgroundSince = 0L
    private lateinit var store: LockStore

    fun init(context: Context) {
        store = LockStore(context)
        FossifyLockMigration.migrate(context, store)
        ProcessLifecycleOwner.get().lifecycle.addObserver(this)
    }

    fun isLocked() = store.isEnabled && !isUnlocked

    fun unlock() {
        isUnlocked = true
    }

    /** Covers [activity] with the lock screen while locked, and hides it from recent apps if asked. */
    fun guard(activity: Activity) {
        updateSecureFlag(activity)
        if (isLocked()) {
            activity.startActivity(
                Intent(activity, LockActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
            )
            activity.overridePendingTransition(0, 0)
        }
    }

    fun updateSecureFlag(activity: Activity) {
        if (store.hideInRecents) {
            activity.window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        } else {
            activity.window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
        }
    }

    /** True once per start while the old pattern lock is kept until a new lock is chosen. */
    fun takePatternNotice(): Boolean {
        val wasLost = store.lostPatternLock
        if (wasLost) {
            store.lostPatternLock = false
        }
        return wasLost
    }

    /** Whether the phone has a screen lock the system can check: needed for [LockStore.METHOD_DEVICE]. */
    fun isDeviceSecure(context: Context) =
        context.getSystemService(KeyguardManager::class.java)?.isDeviceSecure == true

    override fun onStop(owner: LifecycleOwner) {
        backgroundSince = SystemClock.elapsedRealtime()
    }

    override fun onStart(owner: LifecycleOwner) {
        val away = SystemClock.elapsedRealtime() - backgroundSince
        if (backgroundSince != 0L && away >= store.relockAfterMs) {
            isUnlocked = false
        }
    }
}
