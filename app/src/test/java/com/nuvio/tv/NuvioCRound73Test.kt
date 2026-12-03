package com.nuvio.tv

import com.nuvio.tv.data.nuvioc.NuvioCTitleNames
import com.nuvio.tv.domain.model.LibraryEntry
import com.nuvio.tv.ui.screens.profile.NUVIO_C_PROFILE_BOX_START
import com.nuvio.tv.ui.screens.profile.nuvioCProfileShadeStops73
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** [fork] Nuvio C round 73: the pure rules behind the round's tweaks. */
class NuvioCRound73Test {

    private fun entry(id: String, name: String, imdb: String? = null) = LibraryEntry(
        id = id, type = "movie", name = name, poster = null, background = null, logo = null,
        description = null, releaseInfo = null, imdbRating = null, genres = emptyList(), addonBaseUrl = null, imdbId = imdb
    )

    @Test fun profileShadeIsSolidAtTheBoxEdgeThenFallsWithoutSteps() {
        val s = nuvioCProfileShadeStops73(NUVIO_C_PROFILE_BOX_START)
        assertEquals(0f to 1f, s[0])
        assertEquals(0.02f, s[1].first, 0.0001f)
        assertEquals(1f, s[1].second, 0.0001f)
        assertEquals(1f, s.last().first, 0.0001f)
        assertEquals(0f, s.last().second, 0.0001f)
        for (i in 1 until s.size) {
            assertTrue("positions rise", s[i].first > s[i - 1].first)
            assertTrue("alpha never rises", s[i].second <= s[i - 1].second)
        }
    }

    @Test fun profileShadeWithoutABoxStartsSolid() {
        val s = nuvioCProfileShadeStops73(0f)
        assertEquals(0f to 1f, s[0])
        assertTrue(s[1].second < 1f)
    }

    @Test fun namelessTitlesAreSpotted() {
        assertTrue(NuvioCTitleNames.nameless(entry("tt45368240", "tt45368240")))
        assertTrue(NuvioCTitleNames.nameless(entry("tmdb:1", "")))
        assertFalse(NuvioCTitleNames.nameless(entry("tt1", "Heat")))
        assertEquals("tt45368240", NuvioCTitleNames.imdbOf(entry("tt45368240", "tt45368240")))
        assertEquals("tt0113277", NuvioCTitleNames.imdbOf(entry("tmdb:949", "", imdb = "tt0113277")))
        assertNull(NuvioCTitleNames.imdbOf(entry("tmdb:949", "")))
    }

    @Test fun knownNamesFillIn() {
        val list = listOf(entry("tt1", "tt1"), entry("tt2", "Heat"))
        val out = NuvioCTitleNames.fill(list, mapOf("tt1" to "Sinners"))
        assertEquals("Sinners", out[0].name)
        assertEquals("Heat", out[1].name)
    }
}
