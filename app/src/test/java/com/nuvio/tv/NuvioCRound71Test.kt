package com.nuvio.tv

import com.nuvio.tv.core.nuvioc.NuvioCRound71Rules as R
import org.junit.Assert.assertEquals
import org.junit.Test

/** [fork] Nuvio C round 71: the pure rules behind the round's tweaks. */
class NuvioCRound71Test {

    @Test fun calendarCellShowsThreePostersThenPlusN() {
        assertEquals(0 to 0, R.cellPosters(0))
        assertEquals(1 to 0, R.cellPosters(1))
        assertEquals(3 to 0, R.cellPosters(3))
        assertEquals(3 to 4, R.cellPosters(7))
    }
}
