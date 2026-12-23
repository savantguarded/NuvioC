package com.nuvio.tv.core

import android.os.SystemClock

// [fork] Nuvio C bg_trailer_smooth (2026-10-16): when the user last pressed a key (any key, set from
// MainActivity.onUserInteraction). Lets background work that briefly blocks the UI thread, like the
// trailer's black-bar sampling, wait until the remote has been still for a moment.
object NuvioCInput {
    /** [fork] round 52 details_smooth: true while a page list (details) is still scrolling. */
    @Volatile var pageScrolling: Boolean = false
        set(value) {
            if (field && !value) pageStoppedAtMs = SystemClock.uptimeMillis()
            field = value
        }

    /** [fork] round 112: when that list last came to rest. */
    @Volatile var pageStoppedAtMs: Long = 0L
        private set

    /** Ms since the last key. */
    fun sinceKeyMs(): Long = SystemClock.uptimeMillis() - lastAtMs

    @Volatile
    private var lastAtMs: Long = 0L

    fun onInteraction() {
        lastAtMs = SystemClock.uptimeMillis()
    }

    /** True if a key was pressed in the last [windowMs] ms (focus moving, list scrolling). */
    fun recentlyActive(windowMs: Long): Boolean =
        SystemClock.uptimeMillis() - lastAtMs < windowMs
}
