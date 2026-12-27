package com.nuvio.tv.ui.screens.livetv

// [fork] Nuvio C round 129 LIVE_BELL_OPEN_129: OK while a reminder shows opens its channel. The line itself takes no focus: the
// key is taken before the page sees it, and only while there is a channel to open and no film is playing.

import android.os.SystemClock
import android.view.KeyEvent
import com.nuvio.tv.core.nuvioc.NuvioCRound129Rules

object NuvioCLiveBell129 {
    @Volatile private var open: (() -> Unit)? = null
    private var since = 0L
    private var down = false
    /** When a key was last pressed anywhere: background updates wait for a quiet moment (LIVE_FRESH_129). */
    @Volatile var lastKey = 0L
        private set

    fun offer(what: () -> Unit) { since = SystemClock.uptimeMillis(); open = what }
    fun withdraw() { open = null }

    /** From the activity, for every key. True = taken. */
    fun consume(e: KeyEvent): Boolean {
        if (e.action == KeyEvent.ACTION_DOWN) lastKey = SystemClock.elapsedRealtime()
        if (e.keyCode != KeyEvent.KEYCODE_DPAD_CENTER && e.keyCode != KeyEvent.KEYCODE_ENTER && e.keyCode != KeyEvent.KEYCODE_NUMPAD_ENTER) return false
        if (e.action == KeyEvent.ACTION_DOWN && e.repeatCount == 0) {
            down = open != null && NuvioCRound129Rules.mine(SystemClock.uptimeMillis() - since)
            return down
        }
        if (!down) return false
        if (e.action == KeyEvent.ACTION_UP) { down = false; open.also { open = null }?.invoke() }
        return true
    }
}
