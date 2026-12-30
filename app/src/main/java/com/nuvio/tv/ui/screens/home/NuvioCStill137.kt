package com.nuvio.tv.ui.screens.home

// [fork] Nuvio C round 137.
// FEATURED_STILL_137: under the carousel the rows page sits lower and rises into place. Its picture and colours rose with it, so the
// upper edge of that page crossed the screen as a line between two colours (owner's photo). They now stand where they belong from the
// start and only fade in; the text and the rows alone rise.
// CW_FIRST_137: back from playback the watched card moves to the front of Continue Watching with the focus, and the row could stay
// scrolled past it.

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import com.nuvio.tv.NuvioCFeatures
import com.nuvio.tv.core.nuvioc.NuvioCRound137Rules
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.first

/** Px the rows page's picture is moved by to stand still; null outside Featured. Read at draw time. */
internal val LocalNuvioCStill137 = staticCompositionLocalOf<(() -> Float)?> { null }

/** Normal background: the fades over the picture are whole as soon as it starts to come, or its lower edge would show through them. */
internal fun Modifier.nuvioCHeroFades137(shown: () -> Float, still: () -> Float): Modifier = graphicsLayer {
    alpha = if (shown() > 0f) 1f else 0f
    translationY = still()
    compositingStrategy = CompositingStrategy.ModulateAlpha
}

/** While the first card of a row has the focus, the row stands at its beginning, whatever moved the card there. */
@Composable
internal fun NuvioCFirstCard137(state: LazyListState, focused: Boolean) {
    if (!NuvioCFeatures.CW_FIRST_137 || !focused) return
    LaunchedEffect(state) {
        fun off() = !state.isScrollInProgress && NuvioCRound137Rules.offStart(state.firstVisibleItemIndex, state.firstVisibleItemScrollOffset)
        while (true) {
            snapshotFlow { off() }.first { it }
            delay(SETTLE_MS) // the row's own scroll to the focus goes first
            if (off()) try {
                state.animateScrollToItem(0)
            } catch (e: CancellationException) {
                currentCoroutineContext().ensureActive() // another scroll took over: look again once it is done
            }
        }
    }
}

private const val SETTLE_MS = 80L
