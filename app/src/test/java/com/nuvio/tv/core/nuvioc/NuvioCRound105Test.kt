package com.nuvio.tv.core.nuvioc

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NuvioCRound105Test {
    @Test fun addonSourceWinsOnlyInALanguageRankedAsHigh() {
        assertTrue(NuvioCRound105Rules.addonWins(addon = 0, builtIn = 0))
        assertTrue(NuvioCRound105Rules.addonWins(addon = 0, builtIn = 1))
        assertTrue(NuvioCRound105Rules.addonWins(addon = 1, builtIn = -1))
        assertFalse(NuvioCRound105Rules.addonWins(addon = 1, builtIn = 0)) // built-in is in the first language
        assertFalse(NuvioCRound105Rules.addonWins(addon = -1, builtIn = -1))
        assertFalse(NuvioCRound105Rules.addonWins(addon = -1, builtIn = 0))
    }

    @Test fun twoSdhSwitchesBecomeOneChoice() {
        assertEquals(NuvioCRound105Rules.Sdh.NO_PREFERENCE, NuvioCRound105Rules.sdh(prefer = false, strip = false))
        assertEquals(NuvioCRound105Rules.Sdh.PREFER, NuvioCRound105Rules.sdh(prefer = true, strip = false))
        assertEquals(NuvioCRound105Rules.Sdh.HIDE, NuvioCRound105Rules.sdh(prefer = true, strip = true))
    }

    @Test fun idleCountsFromTheLastButtonOrTheTrailer() {
        assertFalse(NuvioCRound105Rules.idleLongEnough(now = 19_999, lastTouch = 0, playSince = 0, seconds = 20))
        assertTrue(NuvioCRound105Rules.idleLongEnough(now = 20_000, lastTouch = 0, playSince = 0, seconds = 20))
        assertFalse(NuvioCRound105Rules.idleLongEnough(now = 20_000, lastTouch = 5_000, playSince = 0, seconds = 20))
        assertFalse(NuvioCRound105Rules.idleLongEnough(now = 20_000, lastTouch = 0, playSince = 9_000, seconds = 20))
        assertFalse(NuvioCRound105Rules.idleLongEnough(now = 999_000, lastTouch = 0, playSince = 0, seconds = 0))
    }

    @Test fun newSettingsTravelWithTheProfile() {
        val d = NuvioCCloudSettings.decode(NuvioCCloudSettings.DEFAULTS)!!
        assertEquals("false", d["addon_subs_first"]?.content)
        assertEquals("20", d["trailer_idle_full"]?.content)
    }
}
