package com.nuvio.tv.ui.screens.detail

// [fork] Nuvio C round 105 TRAILER_IDLE_FULL_105: a background trailer opens full screen when the page is left alone.
// Focus has to be on Play, no button pressed for the chosen time (Settings, 20 s by default), nothing over the page, and
// the trailer really on screen. Once per visit. The first button brings the page back and does nothing else.
// The key time and Play's focus are plain fields, read twice a second while a background trailer plays: no redraws.

import android.os.SystemClock
import android.view.KeyEvent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.nuvio.tv.NuvioCFeatures
import com.nuvio.tv.core.nuvioc.NuvioCPrefs
import com.nuvio.tv.core.nuvioc.NuvioCRound105Rules
import kotlinx.coroutines.delay

/** One per details page. Stable: nothing on screen is drawn from it. */
@androidx.compose.runtime.Stable
internal class NuvioCTrailerIdle {
    var lastKeyMs: Long = 0L
    var playFocused: Boolean = false
    private var swallowing: Int = 0

    /**
     * Every key on the page passes here first. True = the key is used up. While the idle trailer is full screen any key
     * except Back (which has its own path to the same place) calls [onWake]; its repeats and release are used up too.
     */
    fun onKey(event: KeyEvent, idleFull: Boolean, onWake: () -> Unit): Boolean {
        lastKeyMs = SystemClock.uptimeMillis()
        if (swallowing != 0 && event.keyCode == swallowing) {
            if (event.action == KeyEvent.ACTION_UP) { swallowing = 0; return true }
            if (event.repeatCount > 0) return true
        }
        if (!idleFull || event.keyCode == KeyEvent.KEYCODE_BACK || event.keyCode == KeyEvent.KEYCODE_ESCAPE) return false
        if (event.action != KeyEvent.ACTION_DOWN) return true
        swallowing = event.keyCode
        onWake()
        return true
    }
}

internal val LocalNuvioCTrailerIdle = staticCompositionLocalOf<NuvioCTrailerIdle?> { null }

/** [active] = a background trailer is playing and nothing covers the page. */
@Composable
internal fun NuvioCTrailerIdleEffect(idle: NuvioCTrailerIdle?, active: Boolean, rendering: () -> Boolean, onFull: () -> Unit) {
    if (!NuvioCFeatures.TRAILER_IDLE_FULL_105 || idle == null) return
    val context = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val isRendering by rememberUpdatedState(rendering)
    val goFull by rememberUpdatedState(onFull)
    LaunchedEffect(active, idle) {
        if (!active) return@LaunchedEffect
        val seconds = NuvioCPrefs.trailerIdleFull(context)
        if (seconds <= 0) return@LaunchedEffect
        var since = SystemClock.uptimeMillis()
        while (true) {
            delay(500)
            val now = SystemClock.uptimeMillis()
            if (!idle.playFocused || !lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED) || !isRendering()) since = now
            else if (NuvioCRound105Rules.idleLongEnough(now, idle.lastKeyMs, since, seconds)) { goFull(); return@LaunchedEffect }
        }
    }
}
