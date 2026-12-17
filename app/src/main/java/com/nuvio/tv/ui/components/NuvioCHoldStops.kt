package com.nuvio.tv.ui.components

// [fork] Nuvio C round 85 EXPLORE_HOLD_STOPS (moved from Roulette's nuvioCHoldRightStop, round 31): a held
// direction key stops at the edge of a row, list or grid instead of jumping to another area or the sidebar; a fresh
// press still moves on. [atEdge] says whether focus is on the last item that way.

import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.onPreviewKeyEvent

enum class NuvioCHoldDir(val keyCode: Int) {
    LEFT(android.view.KeyEvent.KEYCODE_DPAD_LEFT),
    RIGHT(android.view.KeyEvent.KEYCODE_DPAD_RIGHT),
    UP(android.view.KeyEvent.KEYCODE_DPAD_UP),
    DOWN(android.view.KeyEvent.KEYCODE_DPAD_DOWN)
}

/** Pure (unit-tested): true when this key event is a held [dir] press that must stop here. */
fun nuvioCHoldStops(keyCode: Int, action: Int, repeatCount: Int, dir: NuvioCHoldDir, atEdge: Boolean): Boolean =
    keyCode == dir.keyCode && action == android.view.KeyEvent.ACTION_DOWN && repeatCount > 0 && atEdge

/** Stops a held [dir] press when [atEdge] is true. */
fun Modifier.nuvioCHoldStop(dir: NuvioCHoldDir, atEdge: () -> Boolean): Modifier =
    if (!com.nuvio.tv.NuvioCFeatures.EXPLORE_HOLD_STOPS) this else this.onPreviewKeyEvent { event ->
        val n = event.nativeKeyEvent
        nuvioCHoldStops(n.keyCode, n.action, n.repeatCount, dir, atEdge())
    }

/** Stops held presses in every direction whose edge is reached ([edges] gives the edges focus is on now). */
fun Modifier.nuvioCHoldStops(edges: () -> Set<NuvioCHoldDir>): Modifier =
    if (!com.nuvio.tv.NuvioCFeatures.EXPLORE_HOLD_STOPS) this else this.onPreviewKeyEvent { event ->
        val n = event.nativeKeyEvent
        if (n.action != android.view.KeyEvent.ACTION_DOWN || n.repeatCount == 0) return@onPreviewKeyEvent false
        val dir = NuvioCHoldDir.entries.firstOrNull { it.keyCode == n.keyCode } ?: return@onPreviewKeyEvent false
        dir in edges()
    }
