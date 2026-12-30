package com.nuvio.tv.core.nuvioc

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NuvioCRound137Test {
    @Test
    fun theRowsPictureStandsStillAllTheWay() {
        for (step in 0..10) {
            val p = step / 10f
            val rise = (1f - p) * 400f // how far the rows page still sits too low
            assertEquals(0f, rise + NuvioCRound137Rules.still(p, 400f), 0.001f)
        }
    }

    @Test
    fun theColoursAreWholeWhileTheCarouselStillCovers() {
        assertEquals(0f, NuvioCRound137Rules.colours(0f), 0f)
        assertEquals(1f, NuvioCRound137Rules.colours(0.25f), 0f)
        assertEquals(1f, NuvioCRound137Rules.colours(1f), 0f)
    }

    @Test
    fun theFootIsWholeAtRestAndOnlyGoneWithTheText() {
        assertEquals(1f, NuvioCRound137Rules.footFrom(NuvioCRound137Rules.foot(0f)), 0f)
        assertEquals(0.66f, NuvioCRound137Rules.footFrom(NuvioCRound137Rules.foot(0.35f)), 0.001f)
        assertEquals(0f, NuvioCRound135Rules.leaving(0.35f), 0.001f)
    }

    @Test
    fun theTwoLogosAreNeverUpTogether() {
        for (step in 0..100) {
            val p = step / 100f
            assertTrue(NuvioCRound135Rules.leaving(p) == 0f || NuvioCRound135Rules.coming(p) == 0f)
        }
    }

    @Test
    fun aRowScrolledPastItsFirstCardIsNoticed() {
        assertFalse(NuvioCRound137Rules.offStart(0, 0))
        assertTrue(NuvioCRound137Rules.offStart(0, 30))
        assertTrue(NuvioCRound137Rules.offStart(1, 0))
    }
}
