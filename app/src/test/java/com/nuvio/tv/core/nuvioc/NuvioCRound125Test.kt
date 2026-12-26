package com.nuvio.tv.core.nuvioc

import com.nuvio.tv.core.nuvioc.live.NuvioCLiveNav
import com.nuvio.tv.core.nuvioc.live.NuvioCLiveNav.Page
import com.nuvio.tv.core.nuvioc.live.NuvioCLiveNav.Pos
import com.nuvio.tv.core.nuvioc.live.NuvioCLiveNav.Zone
import com.nuvio.tv.core.nuvioc.live.NuvioCLiveRules
import com.nuvio.tv.data.nuvioc.NuvioCSkipSources113
import com.nuvio.tv.data.nuvioc.live.NuvioCLiveSports
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NuvioCRound125Test {
    // ---- Episodes ----

    @Test
    fun `an episode's length joins its date, and only when known`() {
        assertEquals("25 Mar 2022 \u00B7 43 min", NuvioCRound125Rules.dateLine("25 Mar 2022", 43))
        assertEquals("1 h 5 min", NuvioCRound125Rules.dateLine(null, 65)); assertEquals("2 h", NuvioCRound125Rules.length(120))
        assertEquals("25 Mar 2022", NuvioCRound125Rules.dateLine("25 Mar 2022", 0))
        assertNull(NuvioCRound125Rules.dateLine(" ", null))
    }

    // ---- Sports in parts ----

    private val states = List(4) { "in" } + List(2) { "pre" } + List(5) { "post" } // rows of 3, 1 | 2 | 3, 2

    @Test
    fun `every part starts a new row under its heading`() {
        val lines = NuvioCRound125Rules.lines(states, 3)
        assertEquals(listOf("Live" to 4, "Later" to 2, "Finished" to 5), lines.filter { it.heading != null }.map { it.heading to it.count })
        assertEquals(listOf(3, 1, 2, 3, 2), NuvioCRound125Rules.rows(states, 3))
        assertEquals(listOf(0, 3, 4, 6, 9), lines.filter { it.heading == null }.map { it.first })
        assertTrue(NuvioCRound125Rules.lines(emptyList(), 3).isEmpty())
    }

    @Test
    fun `the highlight crosses short rows and stops at every edge`() {
        val page = Page(1, 1, 0, states.size, 0, 108 * 60_000L, { emptyList() }).also { it.lines = NuvioCRound125Rules.rows(states, 3) }
        fun go(p: Pos, dx: Int, dy: Int, held: Boolean = false) = NuvioCLiveNav.move(p, page, dx, dy, held)
        var p = Pos(tab = NuvioCLiveNav.SPORTS, zone = Zone.LATER, later = 2) // last of the first row
        p = go(p, 0, 1)!!; assertEquals(3, p.later) // a row of one
        p = go(p, 0, 1)!!; assertEquals(4, p.later)
        p = go(p, 1, 0)!!; assertEquals(5, p.later); assertEquals(5, go(p, 1, 0)!!.later) // the row ends here
        p = go(p, 0, 1)!!; assertEquals(7, p.later); p = go(p, 0, 1)!!; assertEquals(10, p.later); assertEquals(10, go(p, 0, 1)!!.later)
        assertNull(go(p.copy(later = 3), -1, 0)); assertEquals(3, go(p.copy(later = 3), -1, 0, held = true)!!.later)
        assertEquals(Zone.DAYS, go(p.copy(later = 1), 0, -1)!!.zone); assertEquals(Zone.LATER, go(p.copy(later = 1), 0, -1, held = true)!!.zone)
    }

    @Test
    fun `the tabs lead to the group shown, the guide and the first game`() {
        val page = Page(5, 30, 0, 6, 0, 1L, { emptyList() })
        val ch = NuvioCLiveNav.move(Pos(zone = Zone.HEAD, group = 3, row = 7), page, 0, 1, false)!!
        assertEquals(Zone.GROUPS, ch.zone); assertEquals(3, ch.group); assertEquals(7, ch.row)
        assertEquals(Zone.LIST, NuvioCLiveNav.move(Pos(tab = NuvioCLiveNav.GUIDE, zone = Zone.HEAD, head = 1), page, 0, 1, false)!!.zone)
        val s = NuvioCLiveNav.move(Pos(tab = NuvioCLiveNav.SPORTS, zone = Zone.HEAD, head = 2, later = 4), page, 0, 1, false)!!
        assertEquals(Zone.LATER, s.zone); assertEquals(0, s.later)
    }

    // ---- finding channels ----

    @Test
    fun `the quick way to clean a name gives what the slow one does`() {
        listOf("Arsenal vs. Newcastle Utd", "  A&E  HD ", "Sky+ & More", "C++", "&", "", "UK: Sky-Sports_1 (FHD)", "Nott'm Forest v Spurs").forEach { assertEquals(it, NuvioCLiveRules.slowNorm(it), NuvioCLiveRules.plainNorm(it)) }
        assertNull(NuvioCLiveRules.plainNorm("Atl\u00E9tico")); assertEquals("atletico", NuvioCLiveRules.norm("Atl\u00E9tico"))
    }

    @Test
    fun `only the hours around kick-off are read`() {
        val h = 3_600_000L
        val w = NuvioCLiveSports.windows(listOf(100 * h, 101 * h, 120 * h), 0)
        assertEquals(2, w.size); assertEquals(100 * h - NuvioCLiveSports.BEFORE, w[0].first); assertEquals(101 * h + NuvioCLiveSports.AFTER, w[0].last)
        assertEquals(1, NuvioCLiveSports.windows(listOf(100 * h, 120 * h), 10 * h).size)
    }

    // ---- reminders and favourites ----

    @Test
    fun `coming games of my teams get one bell`() {
        data class G(val id: String, val start: Long, val state: String, val mine: Boolean)
        val l = listOf(G("a", 50, "pre", true), G("b", 50, "pre", false), G("c", 5, "pre", true), G("d", 50, "in", true), G("e", 60, "pre", true))
        assertEquals(listOf("a"), NuvioCRound125Rules.bells(l, 10, { it.start }, { it.state }, { it.mine }, { it.id }, setOf("e")).map { it.id })
    }

    @Test
    fun `a new order leaves the favourites of another playlist where they were`() {
        assertEquals(listOf("c", "x", "a", "b"), NuvioCRound125Rules.merged(listOf("a", "x", "b", "c"), listOf("c", "a", "b")))
        assertEquals(listOf("a", "b"), NuvioCRound125Rules.merged(listOf("a", "b"), listOf("gone", "a", "b")))
    }

    // ---- skip times ----

    @Test
    fun `IntroHater counts only with its own times`() {
        val body = """[{"start":11,"end":70,"label":"Intro","source":"theintrodb","votes":9},{"start":12.5,"end":71,"label":"Intro","source":"community","votes":2},
{"start":1,"end":5,"label":"Intro","source":"community","votes":1},{"start":0,"end":10,"label":"Recap","source":"community","votes":1,"seriesSkip":true},
{"start":1300,"end":1200,"label":"Credits","source":"community","votes":1},{"start":1300,"end":1360,"label":"Preview","source":"community","votes":1}]"""
        assertEquals(listOf(NuvioCRound113Rules.Skip("introhater", "intro", 12.5, 71.0)), NuvioCSkipSources113.introHater(body))
        assertTrue(NuvioCSkipSources113.introHater("[]").isEmpty()); assertTrue(NuvioCSkipSources113.introHater("""{"error":"x"}""").isEmpty())
        assertTrue("introhater" in NuvioCRound113Rules.DEFAULT_ORDER); assertTrue("animeskip" !in NuvioCRound113Rules.DEFAULT_ORDER)
    }
}
