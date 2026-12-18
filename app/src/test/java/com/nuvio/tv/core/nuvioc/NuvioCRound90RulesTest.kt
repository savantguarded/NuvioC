package com.nuvio.tv.core.nuvioc

import com.nuvio.tv.core.nuvioc.NuvioCRound90Rules.Sky
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NuvioCRound90RulesTest {

    @Test fun bottomLineJoinsWithDots() =
        assertEquals("2024 · 2 seasons · Comedy · Crime", NuvioCRound90Rules.bottomLine("2024", "2 seasons", listOf("Comedy", "Crime")))

    @Test fun bottomLineSkipsMissingParts() {
        assertEquals("2024 · Comedy", NuvioCRound90Rules.bottomLine("2024", null, listOf(" ", "Comedy")))
        assertEquals("2h 35m", NuvioCRound90Rules.bottomLine(null, "2h 35m", emptyList()))
        assertNull(NuvioCRound90Rules.bottomLine(null, "", emptyList()))
    }

    @Test fun cityFromZone() {
        assertEquals("Lagos", NuvioCRound90Rules.cityFromZone("Africa/Lagos"))
        assertEquals("Buenos Aires", NuvioCRound90Rules.cityFromZone("America/Argentina/Buenos_Aires"))
        assertNull(NuvioCRound90Rules.cityFromZone("UTC"))
        assertNull(NuvioCRound90Rules.cityFromZone(null))
    }

    @Test fun weatherCityPrefersOverride() {
        assertEquals("Abuja", NuvioCRound90Rules.weatherCity(" Abuja ", "Africa/Lagos"))
        assertEquals("Lagos", NuvioCRound90Rules.weatherCity("", "Africa/Lagos"))
        assertNull(NuvioCRound90Rules.weatherCity(null, "GMT"))
    }

    @Test fun skyCodes() {
        assertEquals(Sky.CLEAR, NuvioCRound90Rules.sky(0))
        assertEquals(Sky.PARTLY, NuvioCRound90Rules.sky(2))
        assertEquals(Sky.FOG, NuvioCRound90Rules.sky(48))
        assertEquals(Sky.RAIN, NuvioCRound90Rules.sky(81))
        assertEquals(Sky.SNOW, NuvioCRound90Rules.sky(86))
        assertEquals(Sky.STORM, NuvioCRound90Rules.sky(95))
        assertEquals(Sky.CLOUDY, NuvioCRound90Rules.sky(500))
    }

    @Test fun temperature() {
        assertEquals("29°", NuvioCRound90Rules.temperature(28.6, false))
        assertEquals("83°", NuvioCRound90Rules.temperature(28.6, true))
        assertEquals("-3°", NuvioCRound90Rules.temperature(-2.6, false))
    }

    @Test fun freshness() {
        val now = 10_000_000_000L
        assertFalse(NuvioCRound90Rules.weatherNeedsRefresh(now - 60_000, now))
        assertTrue(NuvioCRound90Rules.weatherNeedsRefresh(now - 31 * 60_000, now))
        assertTrue(NuvioCRound90Rules.weatherNeedsRefresh(now + 60_000, now))
        assertTrue(NuvioCRound90Rules.weatherShowable(now - 5 * 3_600_000L, now))
        assertFalse(NuvioCRound90Rules.weatherShowable(now - 7 * 3_600_000L, now))
    }

    @Test fun zoneFocus() {
        val ids = listOf("", "Africa/Lagos", "Europe/London", "Africa/Algiers", "Africa/Lagos")
        val offsets = listOf(null, 3600, 0, 3600, 3600)
        assertEquals(1, NuvioCRound90Rules.zoneFocusIndex(ids, offsets, null, 1, 3600))
        assertEquals(3, NuvioCRound90Rules.zoneFocusIndex(ids, offsets.mapIndexed { i, o -> if (i == 1) 0 else o }, null, null, 3600))
        assertEquals(2, NuvioCRound90Rules.zoneFocusIndex(ids, offsets, "Europe/London", 1, 3600))
        assertEquals(0, NuvioCRound90Rules.zoneFocusIndex(ids, offsets, "Asia/Nowhere", 1, 3600))
    }
}
