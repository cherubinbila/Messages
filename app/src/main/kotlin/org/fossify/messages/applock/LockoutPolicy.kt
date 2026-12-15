package org.fossify.messages.applock

import android.os.SystemClock

/**
 * How long one must wait after wrong codes: nothing for the first [FREE_ATTEMPTS], then a pause
 * after each series of [FREE_ATTEMPTS] more, starting at 30 seconds and doubling each time, up
 * to an hour. The pause is counted on the time since the phone started, which the user cannot
 * change; after a restart, on the wall clock, and moving the clock back starts it over.
 */
class LockoutPolicy(private val store: LockStore) {

    /** Milliseconds left before a code may be typed again; 0 when it may. */
    fun remainingMs(): Long {
        val pause = pauseMs(store.failedAttempts)
        if (pause == 0L || store.pauseStartWallMs == 0L) {
            return 0L
        }
        val elapsedNow = SystemClock.elapsedRealtime()
        val wallNow = System.currentTimeMillis()
        val spent = when {
            elapsedNow >= store.pauseStartElapsedMs -> elapsedNow - store.pauseStartElapsedMs
            wallNow >= store.pauseStartWallMs -> wallNow - store.pauseStartWallMs
            else -> {
                // The clock went back since the phone restarted: the pause starts over
                startPause()
                0L
            }
        }
        return (pause - spent).coerceAtLeast(0L)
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
        store.pauseStartWallMs = 0L
        store.pauseStartElapsedMs = 0L
    }

    private fun startPause() {
        store.pauseStartWallMs = System.currentTimeMillis()
        store.pauseStartElapsedMs = SystemClock.elapsedRealtime()
    }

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
