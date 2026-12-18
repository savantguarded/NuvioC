package com.nuvio.tv.core.nuvioc

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NuvioCRound91RulesTest {

    private val fresh = listOf("a", "b", "c", "d")

    @Test fun nextAfterTitleStillInFreshSet() {
        assertEquals(2, NuvioCRound91Rules.entryIndex(fresh, "b", 1))
        assertEquals(0, NuvioCRound91Rules.entryIndex(fresh, "d", 1))
    }

    @Test fun previousBeforeTitleStillInFreshSet() {
        assertEquals(0, NuvioCRound91Rules.entryIndex(fresh, "b", -1))
        assertEquals(3, NuvioCRound91Rules.entryIndex(fresh, "a", -1))
    }

    @Test fun titleGoneStartsAtAnEnd() {
        assertEquals(0, NuvioCRound91Rules.entryIndex(fresh, "x", 1))
        assertEquals(3, NuvioCRound91Rules.entryIndex(fresh, "x", -1))
        assertEquals(0, NuvioCRound91Rules.entryIndex(fresh, null, 1))
        assertEquals(0, NuvioCRound91Rules.entryIndex(emptyList(), "a", 1))
    }

    @Test fun swapNowWhenHiddenOrSingleTitle() {
        assertTrue(NuvioCRound91Rules.swapNow(carouselOnScreen = false, lastSetSize = 5))
        assertTrue(NuvioCRound91Rules.swapNow(carouselOnScreen = true, lastSetSize = 1))
        assertFalse(NuvioCRound91Rules.swapNow(carouselOnScreen = true, lastSetSize = 5))
    }

    @Test fun openOnLastOnlyWithoutFreshTitles() {
        assertEquals(false, NuvioCRound91Rules.openOnLast(freshEmpty = false, lastEmpty = false))
        assertEquals(true, NuvioCRound91Rules.openOnLast(freshEmpty = true, lastEmpty = false))
        assertNull(NuvioCRound91Rules.openOnLast(freshEmpty = true, lastEmpty = true))
    }
}
