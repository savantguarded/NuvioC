package com.nuvio.tv.core.nuvioc

import com.nuvio.tv.core.nuvioc.live.NuvioCLiveNav
import com.nuvio.tv.core.nuvioc.live.NuvioCLiveNav.Page
import com.nuvio.tv.core.nuvioc.live.NuvioCLiveNav.Pos
import com.nuvio.tv.core.nuvioc.live.NuvioCLiveNav.Zone
import com.nuvio.tv.data.nuvioc.live.NuvioCLiveSports
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

class NuvioCRound114RulesTest {

    @Test
    fun `the larger pill follows the name between its limits`() {
        assertEquals(190f, NuvioCRound114Rules.pill(10f), 0.01f)
        assertEquals(231f, NuvioCRound114Rules.pill(100f), 0.01f)
        assertEquals(420f, NuvioCRound114Rules.pill(600f), 0.01f)
    }

    @Test
    fun `awards say Best once and count the rest`() {
        assertEquals("Best Picture, Director, Actor, Supporting Actor and 3 more", NuvioCRound114Rules.awards("Best Picture, Best Director, Best Actor, Best Supporting Actor, Best Cinematography, Best Film Editing, Best Original Score"))
        assertEquals("Best Picture, Director", NuvioCRound114Rules.awards("Best Picture, Best Director"))
        assertEquals("Palme d'Or, Best Actor", NuvioCRound114Rules.awards("Palme d'Or, Best Actor"))
        assertEquals("", NuvioCRound114Rules.awards(""))
    }

    @Test
    fun `time until a programme starts`() {
        val m = 60_000L
        assertEquals("in 22m", NuvioCRound114Rules.startsIn(22 * m, 0))
        assertEquals("in 1m", NuvioCRound114Rules.startsIn(10, 0))
        assertEquals("in 1h", NuvioCRound114Rules.startsIn(60 * m, 0))
        assertEquals("in 2h 10m", NuvioCRound114Rules.startsIn(130 * m, 0))
        assertEquals("in 0m", NuvioCRound114Rules.startsIn(0, 5 * m))
    }

    @Test
    fun `sports reaches the fourteenth day, then the two switches, and stops`() {
        if (NuvioCLiveNav.GRID) return // round 118: NuvioCRound118Test
        val page = Page(1, 1, 0, 4, 0, 126 * 60_000L, { emptyList() })
        var p = Pos(tab = NuvioCLiveNav.SPORTS, zone = Zone.DAYS)
        repeat(14) { p = NuvioCLiveNav.move(p, page, 1, 0, false)!! }
        assertEquals(NuvioCLiveNav.DAY_PILLS - 1, p.pill)
        p = NuvioCLiveNav.move(p, page, 1, 0, false)!!
        assertEquals(NuvioCLiveNav.MINE, p.pill)
        repeat(5) { p = NuvioCLiveNav.move(p, page, 1, 0, true)!! }
        assertEquals(NuvioCLiveNav.MINE + 1, p.pill)
        assertEquals(Zone.LATER, NuvioCLiveNav.move(p, page, 0, 1, false)!!.zone)
        assertNull(NuvioCLiveNav.move(p.copy(pill = 0), page, -1, 0, false)) // the sidebar
    }

    @Test
    fun `a day two weeks away is asked for by its own date`() {
        val urls = NuvioCLiveSports.urls("soccer/eng.1", LocalDate.of(2027, 1, 6), ZoneId.of("Africa/Lagos"))
        assertEquals(listOf("20270105", "20270106"), urls.map { it.substringAfter("dates=") })
    }
}
