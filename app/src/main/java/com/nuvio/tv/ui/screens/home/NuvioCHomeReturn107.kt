package com.nuvio.tv.ui.screens.home

// [fork] Nuvio C round 107 HOME_RETURN_107: Home remembers the poster a title was opened from.
//
// "Home" in the sidebar, pressed on Home, raises a counter that sends the rows back to the top. The rows acted on "the
// counter is above zero", and they are built anew each time Home is opened, so after one such press every later return from
// a title also went to the top and focus ended on Continue Watching (or the carousel). The last counter acted on is now
// kept with the page.

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableIntState
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.getValue
import com.nuvio.tv.LocalContentFocusRequester
import com.nuvio.tv.NuvioCFeatures
import com.nuvio.tv.core.nuvioc.NuvioCRound107Rules
import kotlinx.coroutines.delay

/** True once per press of the sidebar's Home. */
internal fun nuvioCTopWanted107(trigger: Int, handled: MutableIntState): Boolean {
    if (!NuvioCFeatures.HOME_RETURN_107) return trigger > 0
    val wanted = NuvioCRound107Rules.topWanted(trigger, handled.intValue)
    handled.intValue = trigger
    return wanted
}

/**
 * Coming back to Home, the remembered poster is asked for focus once, when it is built. If the page being left still held
 * focus at that moment nothing in the rows had it; ask again for a second or so, only while the rows are up and unfocused.
 */
@Composable
internal fun NuvioCHomeFocusRetry107(returning: Boolean, waiting: () -> Boolean, rowsUp: () -> Boolean) {
    val requester = LocalContentFocusRequester.current
    val stillWaiting by rememberUpdatedState(waiting)
    val rowsShown by rememberUpdatedState(rowsUp)
    LaunchedEffect(Unit) {
        if (!NuvioCFeatures.HOME_RETURN_107 || !returning) return@LaunchedEffect
        delay(360) // the page change takes 300 ms
        repeat(if (NuvioCFeatures.HOME_RETURN_HOLD_120) 12 else 8) {
            if (!stillWaiting() || !rowsShown()) return@LaunchedEffect
            runCatching { requester.requestFocus() }
            delay(120)
        }
    }
}

// ---- round 120 HOME_RETURN_HOLD_120 ----

/** How long Home waits for the remembered row before any other may take the focus. */
internal const val NUVIO_C_HOLD_MS_120 = 1_400L

/**
 * Coming back, focus enters the rows as soon as something asks for it. When the remembered row wasn't on screen yet the first
 * visible one took it, and became the remembered one: you landed a row above where you were. Until the remembered row
 * stands there, focus is turned away; [NuvioCHomeFocusRetry107] asks again.
 */
internal class NuvioCHomeHold120(private val until: Long) {
    private var done = false

    fun holds(key: String?, rows: com.nuvio.tv.ui.util.StableList<HeroCarouselRow>, state: androidx.compose.foundation.lazy.LazyListState): Boolean {
        if (done) return false
        if (android.os.SystemClock.elapsedRealtime() > until || (!NuvioCFeatures.HOME_RETURN_121 && placed(key, rows, state))) { done = true; return false }
        return !placed(key, rows, state)
    }

    /** Round 121: within that moment a row that stands there but can't take the focus yet doesn't let another one have it. */
    val strict: Boolean get() = NuvioCFeatures.HOME_RETURN_121 && !done && until > 0L

    fun placed(key: String?, rows: com.nuvio.tv.ui.util.StableList<HeroCarouselRow>, state: androidx.compose.foundation.lazy.LazyListState): Boolean {
        val at = key?.let { k -> rows.list.indexOfFirst { it.key == k } } ?: return false
        return at >= 0 && state.layoutInfo.visibleItemsInfo.any { it.index == at }
    }
}

@Composable
internal fun rememberNuvioCHomeHold120(
    returning: Boolean, active: () -> String?, rows: com.nuvio.tv.ui.util.StableList<HeroCarouselRow>, state: androidx.compose.foundation.lazy.LazyListState
): NuvioCHomeHold120 {
    val hold = androidx.compose.runtime.remember {
        NuvioCHomeHold120(if (NuvioCFeatures.HOME_RETURN_HOLD_120 && returning) android.os.SystemClock.elapsedRealtime() + NUVIO_C_HOLD_MS_120 else 0L)
    }
    val latest by rememberUpdatedState(rows)
    LaunchedEffect(Unit) { // left while the rows were still moving, the remembered one may be out of sight: brought up
        if (!NuvioCFeatures.HOME_RETURN_HOLD_120 || !returning) return@LaunchedEffect
        delay(200)
        val key = active() ?: return@LaunchedEffect
        val at = latest.list.indexOfFirst { it.key == key }
        if (at >= 0 && !hold.placed(key, latest, state)) runCatching { state.scrollToItem(at) }
    }
    return hold
}
