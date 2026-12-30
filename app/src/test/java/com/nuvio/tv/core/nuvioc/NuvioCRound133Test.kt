package com.nuvio.tv.core.nuvioc

import com.nuvio.tv.core.nuvioc.live.NuvioCLiveNav
import com.nuvio.tv.core.nuvioc.live.NuvioCLiveNav.Page
import com.nuvio.tv.core.nuvioc.live.NuvioCLiveNav.Pos
import com.nuvio.tv.core.nuvioc.live.NuvioCLiveNav.Zone
import com.nuvio.tv.data.nuvioc.live.LiveGame
import com.nuvio.tv.data.nuvioc.live.LiveTeam
import com.nuvio.tv.data.nuvioc.live.NuvioCLiveMore133
import com.nuvio.tv.data.nuvioc.live.NuvioCLiveSports
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

class NuvioCRound133Test {
    private val r = NuvioCRound133Rules
    private val zone = ZoneId.of("Africa/Lagos")
    private fun league(id: String) = NuvioCLiveMore133.LEAGUES.first { it.id == id }

    @Test
    fun `fixed keeps the line in the middle, gliding moves the list at its edges only`() {
        assertEquals(6f, r.aim(false, 0f, 10, 40, 8), 0f); assertEquals(7f, r.aim(false, 6f, 11, 40, 8), 0f)
        assertEquals(0f, r.aim(false, 0f, 2, 40, 8), 0f); assertEquals(32f, r.aim(false, 0f, 39, 40, 8), 0f); assertEquals(0f, r.aim(false, 0f, 3, 5, 8), 0f)
        assertEquals(3f, r.aim(true, 3f, 6, 40, 8), 0f); assertEquals(4f, r.aim(true, 3f, 11, 40, 8), 0f); assertEquals(2f, r.aim(true, 3f, 2, 40, 8), 0f)
        assertEquals(100f, r.aim(false, 0f, 100f, 220f, 900f, 264f), 0f) // Sports, Fixed: to the top
        assertEquals(0f, r.aim(true, 0f, 100f, 220f, 900f, 264f), 0f); assertEquals(56f, r.aim(true, 0f, 200f, 320f, 900f, 264f), 0f); assertEquals(636f, r.aim(false, 0f, 800f, 900f, 900f, 264f), 0f)
    }

    @Test
    fun `fixed in Sports keeps every row at the same height`() {
        val tops = listOf(25f, 123f, 247f, 345f) // a heading, two rows, a heading, two rows
        tops.forEach { assertEquals(25f, it - r.standing(it, tops[0]), 0f) }
        assertEquals(0f, r.standing(0f, 0f), 0f)
    }

    @Test
    fun `a held key's step fills the time to the next`() {
        assertEquals(180f, r.stepMs(4_000), 0f); assertEquals(86.25f, r.stepMs(75), 0.01f); assertEquals(34f, r.stepMs(3), 0f); assertTrue(r.stepMs(170) <= 180f)
    }

    @Test
    fun `only OK goes from tab to tab`() {
        if (!NuvioCLiveNav.OK_TABS) return
        val page = Page(5, 30, 0, 6, 0, 1L) { emptyList() }.also { it.lines = listOf(4, 2) }
        fun go(p: Pos, dx: Int, held: Boolean = false) = NuvioCLiveNav.move(p, page, dx, 0, held)
        var p = Pos(zone = Zone.HEAD)
        repeat(4) { p = go(p, 1)!!; assertEquals(NuvioCLiveNav.CHANNELS, p.tab) }
        assertEquals(NuvioCLiveNav.SEARCH, p.head)
        repeat(4) { p = go(p, -1)!! }
        assertEquals(0, p.head); assertEquals(NuvioCLiveNav.CHANNELS, p.tab); assertEquals(p, go(p, -1, held = true)); assertNull(go(p, -1))
        assertEquals(Zone.GROUPS, NuvioCLiveNav.move(p, page, 0, 1, false)!!.zone) // Down goes into the page that is open
        // Sports: its two buttons stand between the tabs and Multiview
        var s = Pos(tab = NuvioCLiveNav.SPORTS, zone = Zone.HEAD, head = 0)
        val way = generateSequence(s) { go(it, 1) }.take(7).map { it.zone to if (it.zone == Zone.DAYS) it.pill else it.head }.toList()
        assertEquals(listOf(Zone.HEAD to 0, Zone.HEAD to 1, Zone.HEAD to 2, Zone.DAYS to 0, Zone.DAYS to 1, Zone.HEAD to NuvioCLiveNav.MULTI, Zone.HEAD to NuvioCLiveNav.SEARCH), way)
        s = Pos(tab = NuvioCLiveNav.SPORTS, zone = Zone.DAYS, pill = 0)
        assertEquals(2, go(s, -1)!!.head)
    }

    @Test
    fun `a whole sport in one answer`() {
        val one = """{"scores":[{"leagues":[{"name":"Vijay Hazare Trophy"}],"events":[{"id":"7","date":"2026-12-29T03:15Z","status":{"type":{"state":"in","shortDetail":"Live"}},"competitors":[
{"homeAway":"home","score":"156/2 (20.2/50 ov, target 453)","team":{"displayName":"Assam","shortDisplayName":"ASM","abbreviation":"ASM"}},{"homeAway":"away","score":"452/7","team":{"displayName":"Bengal","shortDisplayName":"BEN","abbreviation":"BEN"}}]}]}]}"""
        val g = NuvioCLiveMore133.parse(one, league("cricket/all"), LocalDate.of(2026, 12, 29), zone).single()
        assertEquals("Vijay Hazare Trophy", g.league); assertEquals("156/2", g.home.score); assertEquals("452/7", g.away!!.score); assertTrue(g.live); assertEquals("cricket/all", g.leagueId)
        assertTrue(NuvioCLiveMore133.urls(league("rugby/all"), LocalDate.of(2026, 12, 29), zone).all { "/rugby/scorepanel?" in it })
        assertTrue(NuvioCLiveMore133.parse("<html>", league("rugby/all"), LocalDate.now(), zone).isEmpty())
    }

    @Test
    fun `tennis counts sets and leaves out doubles and unknown players`() {
        fun match(id: String, a: String, b: String) = """{"id":"$id","date":"2026-10-21T12:00Z","status":{"type":{"state":"in","shortDetail":"3rd Set"}},"competitors":[
{"athlete":{"displayName":"$a","shortName":"$a"},"linescores":[{"value":6.0},{"value":3.0},{"value":2.0}]},{"athlete":{"displayName":"$b","shortName":"$b"},"linescores":[{"value":4.0},{"value":6.0},{"value":1.0}]}]}"""
        val body = """{"events":[{"name":"Open","groupings":[{"grouping":{"slug":"mens-singles"},"competitions":[${match("1", "Ade Bello", "Tom Moreau")},${match("2", "TBD", "TBD")}]},{"grouping":{"slug":"mens-doubles"},"competitions":[${match("3", "X", "Y")}]}]}]}"""
        val g = NuvioCLiveMore133.parse(body, league("tennis/atp"), LocalDate.of(2026, 10, 21), zone).single()
        assertEquals("1" to "1", g.home.score to g.away!!.score); assertEquals("3rd Set, 2\u20131", g.clock)
        assertEquals(2, r.sets(listOf(6, 7), listOf(3, 5), live = false)); assertEquals(0, r.sets(listOf(6), listOf(3), live = true))
    }

    @Test
    fun `darts and golf are one card a day without a time`() {
        val day = LocalDate.now(zone)
        val darts = NuvioCLiveMore133.parse("""{"events":[{"idEvent":"9","strEvent":"World Darts Championship Day  17","strLeague":"PDC Darts","dateEvent":"$day","strTime":"00:00:00","strPostponed":"no"}]}""", league("darts/pdc"), day, zone).single()
        assertTrue(darts.allDay); assertEquals("World Darts Championship Day 17", darts.title); assertEquals("pre", darts.state)
        assertTrue(NuvioCLiveMore133.starts(darts).size > 1)
        val golf = """{"sports":[{"leagues":[{"events":[{"id":"4","name":"Mexico Open","date":"${day.minusDays(1)}T04:00:00Z","endDate":"${day.plusDays(2)}T04:00:00Z","status":"in","summary":"Round 2"}]}]}]}"""
        val g = NuvioCLiveMore133.parse(golf, league("golf/pga"), day, zone).single()
        assertTrue(g.live && g.allDay); assertTrue(NuvioCLiveMore133.parse(golf, league("golf/pga"), day.plusDays(5), zone).isEmpty())
        // a listing any time that day finds it
        val m = NuvioCLiveSports.Matcher(listOf(darts))
        m.guide("p|1", darts.start + 7 * 3_600_000L, darts.start + 10 * 3_600_000L, "Live: World Darts Championship", "")
        assertEquals(listOf("p|1"), m.gids())
    }

    @Test
    fun `the saved games come back as they were`() {
        val day = LocalDate.of(2026, 12, 30)
        fun game(id: String, state: String) = LiveGame(id, "Premier League", "soccer/eng.1", 5L, LiveTeam("Arsenal", "Arsenal", "ARS", "f00", "l", "1", "fff"), LiveTeam("Hull City", "Hull", "HUL", "", "", "0"), state, "33'", listOf("Sky"), listOf("a \"b\""), allDay = false)
        val games = listOf(game("1", "in"), game("2", "pre"))
        val text = NuvioCLiveMore133.pack(day, 1_000L, games)
        assertEquals(games, NuvioCLiveMore133.unpack(text, day, 2_000L))
        assertEquals(listOf("2"), NuvioCLiveMore133.unpack(text, day, 1_000L + 3 * 3_600_000L).map { it.id }) // a game on then may be long over
        assertTrue(NuvioCLiveMore133.unpack(text, day.plusDays(1), 2_000L).isEmpty()); assertTrue(NuvioCLiveMore133.unpack("{", day, 0).isEmpty())
        assertFalse(r.stillShown("pre", 25 * 3_600_000L))
    }
}
