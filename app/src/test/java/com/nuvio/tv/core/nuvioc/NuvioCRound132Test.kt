package com.nuvio.tv.core.nuvioc

import com.nuvio.tv.core.nuvioc.live.NuvioCLiveNav
import com.nuvio.tv.core.nuvioc.live.NuvioCLiveNav.Page
import com.nuvio.tv.core.nuvioc.live.NuvioCLiveNav.Pos
import com.nuvio.tv.core.nuvioc.live.NuvioCLiveNav.Zone
import com.nuvio.tv.ui.components.NuvioCSidebarOrder122
import com.nuvio.tv.ui.screens.player.NuvioCSeekFill132
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NuvioCRound132Test {
    private val r = NuvioCRound132Rules
    private val page = Page(5, 30, 0, 6, 0, 1L) { emptyList() }.also { it.lines = listOf(4, 2) }
    private fun go(p: Pos, dx: Int, dy: Int, held: Boolean = false) = NuvioCLiveNav.move(p, page, dx, dy, held)

    @Test
    fun `rows close together share a panel`() {
        val rows = listOf(100f to 140f, 0f to 40f, 48f to 90f, 200f to 200f)
        assertEquals(listOf(listOf(0f to 40f, 48f to 90f), listOf(100f to 140f)), r.panels(rows, 8f))
        assertTrue(r.panels(emptyList(), 8f).isEmpty())
    }

    @Test
    fun `one full stop goes, dots that mean more stay`() {
        assertEquals("Plays by itself", r.noStop("Plays by itself.")); assertEquals("Wait...", r.noStop("Wait...")); assertEquals("Off", r.noStop("Off"))
    }

    @Test
    fun `the corner is as dark as the picture needs`() {
        assertEquals(0f, r.shade(0.05f), 0.001f); assertEquals(0.78f, r.shade(1f), 0.001f); assertTrue(r.shade(0.3f) in 0.1f..0.6f)
        val w = 160; val h = 90
        val dark = IntArray(w * h) { 0xFF000000.toInt() }
        assertEquals(0f, r.corner(dark, w, h, false), 0.001f)
        val lit = dark.copyOf(); for (y in 72 until h) for (x in 93 until w) lit[y * w + x] = -1
        assertEquals(1f, r.corner(lit, w, h, false), 0.01f); assertEquals(0f, r.corner(lit, w, h, true), 0.001f)
        val lamp = dark.copyOf(); for (y in 80 until 85) for (x in 120 until 130) lamp[y * w + x] = -1
        assertEquals(0f, r.corner(lamp, w, h, false), 0.001f)
        assertEquals(0f, r.corner(IntArray(0), 0, 0, false), 0f)
    }

    @Test
    fun `channels and guide are one page with one button`() {
        if (!NuvioCLiveNav.SPLIT) return
        val top = go(Pos(zone = Zone.PICK), 0, -1)!!
        assertEquals(Zone.HEAD, top.zone); assertEquals(NuvioCLiveNav.VIEW, top.head)
        assertNull(go(top, -1, 0)); assertEquals(top, go(top, -1, 0, held = true)) // the sidebar, never with a held key
        val far = generateSequence(top) { go(it, 1, 0) }.drop(6).first()
        assertEquals(NuvioCLiveNav.SEARCH, far.head); assertEquals(NuvioCLiveNav.CHANNELS, far.tab) // passing over changes nothing
        assertEquals(Zone.GROUPS, go(far, 0, 1)!!.zone)
    }

    @Test
    fun `sports runs from day to search and back`() {
        if (!NuvioCLiveNav.SPLIT) return
        var p = Pos(tab = NuvioCLiveNav.SPORTS, zone = Zone.DAYS, pill = 0)
        repeat(3) { p = go(p, 1, 0)!! }
        assertEquals(Zone.HEAD, p.zone); assertEquals(NuvioCLiveNav.SEARCH, p.head); assertEquals(NuvioCLiveNav.SPORTS, p.tab)
        repeat(3) { p = go(p, -1, 0)!! }
        assertEquals(Zone.DAYS, p.zone); assertEquals(0, p.pill); assertNull(go(p, -1, 0))
    }

    @Test
    fun `back goes to the top first, then leaves`() {
        val low = Pos(zone = Zone.LIST, row = 9, away = true)
        assertEquals(0, NuvioCLiveNav.back(low, page)!!.row); assertNull(NuvioCLiveNav.back(low.copy(row = 0), page))
        assertEquals(0, NuvioCLiveNav.back(Pos(tab = NuvioCLiveNav.SPORTS, zone = Zone.LATER, later = 5), page)!!.later)
        assertNull(NuvioCLiveNav.back(Pos(zone = Zone.HEAD), page))
    }

    @Test
    fun `sports stands after live tv in the sidebar`() {
        val order = NuvioCSidebarOrder122.STANDARD
        assertEquals(order.indexOf("live_tv") + 1, order.indexOf("live_sports"))
        assertEquals(listOf("library", "live_tv", "live_sports"), NuvioCRound122Rules.pages(listOf("library", "live_tv"), listOf("live_tv", "live_sports", "library")))
    }

    @Test
    fun `the seek bar's share`() {
        assertEquals(0.5f, NuvioCSeekFill132.share(50, 100), 0f); assertEquals(0f, NuvioCSeekFill132.share(50, 0), 0f); assertEquals(1f, NuvioCSeekFill132.share(500, 100), 0f)
    }
}
