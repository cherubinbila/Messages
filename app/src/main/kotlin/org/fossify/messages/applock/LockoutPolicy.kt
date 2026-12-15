package org.fossify.messages.applock

import android.content.Context
import android.os.SystemClock
import android.provider.Settings

/**
 * How long one must wait after wrong codes: nothing for the first [FREE_ATTEMPTS], then a pause
 * after each series of [FREE_ATTEMPTS] more, starting at 30 seconds and doubling each time, up
 * to an hour. The pause is counted only on the time since the phone started, which the user
 * cannot change; the wall clock is never trusted. After a restart, the pause starts over whole.
 */
class LockoutPolicy(private val context: Context, private val store: LockStore) {

    /** Milliseconds left before a code may be typed again; 0 when it may. */
    fun remainingMs(): Long {
        val pause = pauseMs(store.failedAttempts)
        if (pause == 0L || store.pauseStartElapsedMs == 0L) {
            return 0L
        }
        val elapsedNow = SystemClock.elapsedRealtime()
        if (store.pauseBootCount != bootCount() || elapsedNow < store.pauseStartElapsedMs) {
            // The phone restarted since the pause began: it starts over
            startPause()
            return pause
        }
        return (pause - (elapsedNow - store.pauseStartElapsedMs)).coerceAtLeast(0L)
    }

    /** Counts a wrong code, and starts a pause when a series is complete. */
    fun recordFailure() {
        store.failedAttempts += 1
        if (pauseMs(store.failedAttempts) > 0L && store.failedAttempts % FREE_ATTEMPTS == 0) {
            startPause()
        }
    }

    /** Attempts left before the next pause. */
    fun attemptsBeforePause() = FREE_ATTEMPTS - store.failedAttempts % FREE_ATTEMPTS

    fun reset() {
        store.failedAttempts = 0
        store.pauseStartElapsedMs = 0L
    }

    private fun startPause() {
        store.pauseStartElapsedMs = SystemClock.elapsedRealtime().coerceAtLeast(1L)
        store.pauseBootCount = bootCount()
    }

    private fun bootCount() = Settings.Global.getInt(context.contentResolver, Settings.Global.BOOT_COUNT, -1)

    companion object {
        const val FREE_ATTEMPTS = 3
        private const val FIRST_PAUSE_MS = 30_000L
        private const val MAX_PAUSE_MS = 60 * 60_000L
        private const val MAX_DOUBLINGS = 7

        /** The pause due after [failures] wrong codes in a row. */
        fun pauseMs(failures: Int): Long {
            val series = failures / FREE_ATTEMPTS
            if (series == 0) {
                return 0L
            }
            val doublings = (series - 1).coerceAtMost(MAX_DOUBLINGS)
            return (FIRST_PAUSE_MS shl doublings).coerceIn(FIRST_PAUSE_MS, MAX_PAUSE_MS)
        }
    }
}
