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
        repeat(8) {
            if (!stillWaiting() || !rowsShown()) return@LaunchedEffect
            runCatching { requester.requestFocus() }
            delay(120)
        }
    }
}
