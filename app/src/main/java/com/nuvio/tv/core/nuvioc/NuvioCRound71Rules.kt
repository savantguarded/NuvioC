package com.nuvio.tv.core.nuvioc

/** [fork] Nuvio C round 71: pure rules behind the round's tweaks (tested in NuvioCRound71Test). */
object NuvioCRound71Rules {
    /** Compact rail on pages other than Home: shown while the focused item's top is in the upper 42% of the window. */
    const val RAIL_TOP_SHARE = 0.42f

    fun railAtTop(focusedTop: Float?, windowHeight: Float): Boolean =
        focusedTop == null || windowHeight <= 0f || focusedTop < windowHeight * RAIL_TOP_SHARE

    /** Calendar Month cell posters (PR #4945): how many show and the "+N" after them. */
    const val CELL_POSTERS = 3

    fun cellPosters(count: Int): Pair<Int, Int> {
        val shown = count.coerceIn(0, CELL_POSTERS)
        return shown to (count - shown).coerceAtLeast(0)
    }

    /** Skip Intro hides while any player panel is open. */
    fun skipIntroAllowed(panelOpen: Boolean, featureOn: Boolean = true): Boolean = !(featureOn && panelOpen)
}
