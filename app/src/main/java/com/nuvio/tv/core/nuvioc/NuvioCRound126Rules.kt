package com.nuvio.tv.core.nuvioc

/** [fork] Nuvio C round 126: the rules behind it. Pure, tested. */
object NuvioCRound126Rules {
    /**
     * Details page: how far to scroll so a row under the page's top is in place ([distance]) and no more than [room] of the top
     * is left; [heroEnd] = where the top ends now. The same resting place from above and from below, so nothing swings.
     */
    fun clear(distance: Float, heroEnd: Float, room: Float): Float =
        maxOf(distance, heroEnd - room)
}
