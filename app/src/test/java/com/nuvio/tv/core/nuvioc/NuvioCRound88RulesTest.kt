package com.nuvio.tv.core.nuvioc

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class NuvioCRound88RulesTest {

    @Test
    fun bothPartsKeptApart() {
        assertEquals(
            NuvioCRound88Rules.Eyebrow("NEW EPISODE TUESDAY", "APPLE TV+ ORIGINAL"),
            NuvioCRound88Rules.eyebrow("NEW EPISODE TUESDAY", "APPLE TV+ ORIGINAL")
        )
    }

    @Test
    fun onlyTheNetworkPart() {
        assertEquals(NuvioCRound88Rules.Eyebrow(null, "HBO ORIGINAL"), NuvioCRound88Rules.eyebrow(null, "HBO ORIGINAL"))
        assertEquals(NuvioCRound88Rules.Eyebrow(null, "HBO ORIGINAL"), NuvioCRound88Rules.eyebrow("  ", "HBO ORIGINAL"))
    }

    @Test
    fun secondDroppedWhenFirstSaysIt() {
        assertEquals(NuvioCRound88Rules.Eyebrow("FINAL SEASON · NETFLIX", null), NuvioCRound88Rules.eyebrow("FINAL SEASON · NETFLIX", "netflix"))
    }

    @Test
    fun nothingToShow() {
        assertNull(NuvioCRound88Rules.eyebrow(null, null))
        assertNull(NuvioCRound88Rules.eyebrow("", " "))
    }
}
