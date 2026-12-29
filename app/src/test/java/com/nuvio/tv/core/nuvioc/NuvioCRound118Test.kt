package com.nuvio.tv.core.nuvioc

import com.nuvio.tv.core.nuvioc.live.NuvioCLiveNav
import com.nuvio.tv.core.nuvioc.live.NuvioCLiveNav.Page
import com.nuvio.tv.core.nuvioc.live.NuvioCLiveNav.Pos
import com.nuvio.tv.core.nuvioc.live.NuvioCLiveNav.Zone
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NuvioCRound118Test {
    @Test
    fun `a row that has only just passed the top is not skipped`() {
        assertEquals(0, NuvioCRound118Rules.landing(listOf(-20, 200, 480), listOf(196, 250, 250))) // Upcoming, not the bar under it
        assertEquals(1, NuvioCRound118Rules.landing(listOf(-150, 60, 340), listOf(196, 250, 250)))
        assertEquals(1, NuvioCRound118Rules.landing(listOf(-90, 80), listOf(120, 250))) // more than half gone
        assertEquals(0, NuvioCRound118Rules.landing(listOf(0), listOf(250))); assertEquals(-1, NuvioCRound118Rules.landing(emptyList(), emptyList()))
    }

    @Test
    fun `a held key asks for one picture a minute`() {
        val asked = (0L..600_000L step 10_000L).map { NuvioCRound118Rules.stop(it) }.distinct()
        assertEquals((0L..10L).map { it * 60_000L }, asked)
        assertEquals(0L, NuvioCRound118Rules.ahead(5_000, -1)); assertEquals(70_000L, NuvioCRound118Rules.ahead(60_000, 1))
    }

    @Test
    fun `the film's shape, or none when the player does not know it`() {
        assertEquals(2.4f, NuvioCRound118Rules.ratio(1920, 800)!!, 0.001f)
        assertNull(NuvioCRound118Rules.ratio(null, 800)); assertNull(NuvioCRound118Rules.ratio(1920, 0)); assertNull(NuvioCRound118Rules.ratio(5000, 100))
    }

    @Test
    fun `sports has two buttons over a grid of four`() {
        if (!NuvioCLiveNav.GRID || NuvioCLiveNav.ACROSS != 4 || NuvioCLiveNav.MATCH) return // round 119: three across, see NuvioCRound119Test
        val page = Page(1, 1, 0, 10, 0, 126 * 60_000L, { emptyList() }) // lines of 4, 4 and 2
        var p = Pos(tab = NuvioCLiveNav.SPORTS, zone = Zone.DAYS)
        assertNull(NuvioCLiveNav.move(p, page, -1, 0, false)) // the sidebar
        repeat(3) { p = NuvioCLiveNav.move(p, page, 1, 0, false)!! }
        assertEquals(NuvioCLiveNav.FILTER, p.pill)
        p = NuvioCLiveNav.move(p, page, 0, 1, false)!!
        assertEquals(Zone.LATER, p.zone); assertEquals(0, p.later)
        repeat(5) { p = NuvioCLiveNav.move(p, page, 1, 0, false)!! }
        assertEquals(3, p.later) // stops at the end of its line
        repeat(3) { p = NuvioCLiveNav.move(p, page, 0, 1, false)!! }
        assertEquals(9, p.later) // the short last line
        p = NuvioCLiveNav.move(p, page, 0, -1, false)!!; assertEquals(5, p.later)
        repeat(2) { p = NuvioCLiveNav.move(p, page, 0, -1, false)!! }
        assertEquals(Zone.DAYS, p.zone)
    }

    @Test
    fun `games in order and counted`() {
        assertEquals(listOf("in", "pre", "post"), listOf("post", "pre", "in").sortedBy { NuvioCRound118Rules.turn(it) })
        assertEquals("2 live, 1 later", NuvioCRound118Rules.count(listOf("in", "in", "pre"))); assertEquals("1 finished", NuvioCRound118Rules.count(listOf("post"))); assertEquals("", NuvioCRound118Rules.count(emptyList()))
    }

    @Test
    fun `every award is said, Best only once`() {
        assertEquals("Best Picture, Director, Actor, Supporting Actor, Cinematography, Film Editing, Original Score",
            NuvioCRound118Rules.awards("Best Picture, Best Director, Best Actor, Best Supporting Actor, Best Cinematography, Best Film Editing, Best Original Score"))
        assertEquals("Palme d'Or", NuvioCRound118Rules.awards("Palme d'Or"))
    }
}
