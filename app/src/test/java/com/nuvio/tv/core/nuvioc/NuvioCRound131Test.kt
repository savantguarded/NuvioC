package com.nuvio.tv.core.nuvioc

import com.nuvio.tv.NuvioCFeatures
import com.nuvio.tv.core.nuvioc.NuvioCRound131Rules.GameKey
import com.nuvio.tv.core.nuvioc.live.NuvioCLiveNav
import com.nuvio.tv.core.nuvioc.live.NuvioCLiveNav.Page
import com.nuvio.tv.core.nuvioc.live.NuvioCLiveNav.Pos
import com.nuvio.tv.core.nuvioc.live.NuvioCLiveNav.Zone
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NuvioCRound131Test {
    private val r = NuvioCRound131Rules

    @Test
    fun `OK does what the button on top says`() {
        assertEquals(GameKey.WATCH, r.gameKey("in", false, 2)); assertEquals(GameKey.SEARCHING, r.gameKey("in", false, null))
        assertEquals(GameKey.PICK, r.gameKey("in", false, 0)); assertEquals(GameKey.REMIND, r.gameKey("pre", true, 3))
        assertEquals(GameKey.WATCH, r.gameKey("pre", false, 1)); assertEquals(GameKey.NOTHING, r.gameKey("post", false, 1))
    }

    @Test
    fun `long scores and names get smaller`() {
        assertTrue(r.scoreSize("2 \u2013 1") > r.scoreSize("10 \u2013 12")); assertTrue(r.scoreSize("10 \u2013 12") > r.scoreSize("114 \u2013 108"))
        assertTrue(r.nameSize("Trail Blazers") > r.nameSize("Bournemouth")); assertTrue(r.nameSize("Bournemouth") > r.nameSize("Wolverhampton"))
    }

    @Test
    fun `the ring stays inside its list`() {
        assertEquals(0f, r.ringTop(-400f, 90f, 300f)); assertEquals(210f, r.ringTop(900f, 90f, 300f)); assertEquals(57f, r.ringTop(57f, 90f, 300f)); assertEquals(0f, r.ringTop(5f, 90f, 40f))
    }

    @Test
    fun `the first add-on's subtitle is taken, whoever answers first`() {
        val order = listOf("A", "B", "C")
        assertEquals(listOf("A1", "A2", "B1", "C1", "X1"), r.inOrder(listOf("C1", "X1", "A1", "B1", "A2"), order) { it.take(1) })
        assertFalse(r.mayTake("B", order, loading = true, waitedMs = 500)); assertTrue(r.mayTake("A", order, true, 0))
        assertTrue(r.mayTake("B", order, true, r.FIRST_ADDON_WAIT_MS)); assertTrue(r.mayTake("B", order, false, 0)); assertTrue(r.mayTake("B", emptyList(), true, 0))
    }

    @Test
    fun `nothing is dimmed twice`() {
        assertEquals(0.6f, r.dimLeft(0.6f, 1f), 0.001f); assertEquals(1f, r.dimLeft(0.6f, 0.5f), 0.001f); assertEquals(0.6f, 0.8f * r.dimLeft(0.6f, 0.8f), 0.001f)
    }

    @Test
    fun `sports has its two buttons in the line of the tabs`() {
        if (!NuvioCFeatures.SPORTS_MATCH_131 || !NuvioCLiveNav.GRID) return
        assertEquals(4, NuvioCLiveNav.ACROSS)
        val page = Page(1, 1, 0, 6, 0, 1L) { emptyList() }.also { it.lines = listOf(4, 2) }
        fun go(p: Pos, dx: Int, dy: Int, held: Boolean = false) = NuvioCLiveNav.move(p, page, dx, dy, held)
        val top = go(Pos(tab = NuvioCLiveNav.SPORTS, zone = Zone.LATER, later = 1), 0, -1)!!
        assertEquals(Zone.DAYS, top.zone)
        assertEquals(Zone.DAYS, go(top, 0, -1)!!.zone) // nothing above it
        assertEquals(Zone.LATER, go(top, 0, 1)!!.zone)
        if (NuvioCLiveNav.SPLIT) assertNull(go(top.copy(pill = 0), -1, 0)) // round 132: no tabs, so the sidebar
        else {
            val tab = go(top.copy(pill = 0), -1, 0)!!
            assertEquals(Zone.HEAD, tab.zone); assertEquals(NuvioCLiveNav.SPORTS, tab.tab)
            assertEquals(if (NuvioCLiveNav.OK_TABS) NuvioCLiveNav.GUIDE else NuvioCLiveNav.SPORTS, tab.head) // round 133: the tab beside it
        }
        val multi = go(top.copy(pill = NuvioCLiveNav.FILTER), 1, 0)!!
        assertEquals(Zone.HEAD, multi.zone); assertEquals(NuvioCLiveNav.MULTI, multi.head); assertEquals(NuvioCLiveNav.SPORTS, multi.tab)
        val back = go(multi, -1, 0)!!
        assertEquals(Zone.DAYS, back.zone); assertEquals(NuvioCLiveNav.FILTER, back.pill)
    }

    @Test
    fun `find a setting takes the words in any order`() {
        assertTrue(NuvioCRound131Rules.found("sub sync", "Auto Sync Subtitles"))
        assertTrue(NuvioCRound131Rules.found("DOLBY", "Dolby Vision Handling"))
        assertFalse(NuvioCRound131Rules.found("badge x", "Size badges"))
        assertFalse(NuvioCRound131Rules.found("  ", "Size badges"))
        assertTrue(NuvioCRound131Rules.stillNew(100, 150, 60))
        assertFalse(NuvioCRound131Rules.stillNew(100, 160, 60))
    }
}
