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
    fun aRowScrolledPastItsFirstCardIsNoticed() {
        assertFalse(NuvioCRound137Rules.offStart(0, 0))
        assertTrue(NuvioCRound137Rules.offStart(0, 30))
        assertTrue(NuvioCRound137Rules.offStart(1, 0))
    }

    @Test
    fun picturesAreSmallerWithSeekr() {
        assertEquals(135, NuvioCRound137Rules.seekPictureHeight(true))
        assertEquals(180, NuvioCRound137Rules.seekPictureHeight(false))
    }
}
