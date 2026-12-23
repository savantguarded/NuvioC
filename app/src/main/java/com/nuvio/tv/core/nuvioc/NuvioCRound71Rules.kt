package com.nuvio.tv.core.nuvioc

/** [fork] Nuvio C round 71: pure rules behind the round's tweaks (tested in NuvioCRound71Test). */
object NuvioCRound71Rules {

    /** Calendar Month cell posters (PR #4945): how many show and the "+N" after them. */
    const val CELL_POSTERS = 3

    fun cellPosters(count: Int): Pair<Int, Int> {
        val shown = count.coerceIn(0, CELL_POSTERS)
        return shown to (count - shown).coerceAtLeast(0)
    }
}
