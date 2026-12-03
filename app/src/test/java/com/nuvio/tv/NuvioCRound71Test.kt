package com.nuvio.tv

import com.nuvio.tv.core.nuvioc.NuvioCRound71Rules as R
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** [fork] Nuvio C round 71: the pure rules behind the round's tweaks. */
class NuvioCRound71Test {

    @Test fun compactRailShowsOnlyNearTheTop() {
        assertTrue(R.railAtTop(null, 1080f))
        assertTrue(R.railAtTop(120f, 1080f))
        assertTrue(R.railAtTop(400f, 1080f))
        assertFalse(R.railAtTop(500f, 1080f))
        assertFalse(R.railAtTop(900f, 1080f))
        assertTrue(R.railAtTop(900f, 0f))
    }

    @Test fun calendarCellShowsThreePostersThenPlusN() {
        assertEquals(0 to 0, R.cellPosters(0))
        assertEquals(1 to 0, R.cellPosters(1))
        assertEquals(3 to 0, R.cellPosters(3))
        assertEquals(3 to 4, R.cellPosters(7))
    }

    @Test fun skipIntroHidesWhileAPanelIsOpen() {
        assertTrue(R.skipIntroAllowed(panelOpen = false))
        assertFalse(R.skipIntroAllowed(panelOpen = true))
        assertTrue(R.skipIntroAllowed(panelOpen = true, featureOn = false))
    }
}
