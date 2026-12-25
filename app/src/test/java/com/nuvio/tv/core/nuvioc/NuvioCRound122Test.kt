package com.nuvio.tv.core.nuvioc

import com.nuvio.tv.ui.components.NuvioCSidebarOrder109
import com.nuvio.tv.ui.components.NuvioCSidebarOrder122
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** [fork] Nuvio C round 122. */
class NuvioCRound122Test {
    private val r = NuvioCRound122Rules
    private val usual = listOf("search", "concierge", "explore", "library")

    @Test
    fun `a tab steps to its neighbour and stops at the ends`() {
        assertEquals(1, r.step(3, 0, 1)); assertEquals(1, r.step(3, 2, -1))
        assertNull(r.step(3, 2, 1)); assertNull(r.step(3, 0, -1)); assertNull(r.step(3, -1, 1)); assertNull(r.step(0, 0, 1))
    }

    @Test
    fun `a list fades at its top only once it has moved`() {
        assertEquals(0f, r.topFade(0, 0, 60f)); assertEquals(0.5f, r.topFade(0, 30, 60f)); assertEquals(1f, r.topFade(0, 90, 60f)); assertEquals(1f, r.topFade(2, 0, 60f))
        assertEquals(0f, r.topFade(0, 5, 0f))
    }

    @Test
    fun `your page order holds, new pages stand by their neighbour, unknown ones go`() {
        assertEquals(usual, r.pages(emptyList(), usual))
        assertEquals(listOf("library", "explore", "search", "concierge"), r.pages(listOf("library", "explore", "search", "concierge"), usual))
        assertEquals(listOf("library", "search", "concierge", "explore"), r.pages(listOf("library", "search", "gone", "search"), usual))
        assertEquals(listOf("search", "library", "concierge", "explore"), r.pages(listOf("library", "concierge"), usual).also { assertEquals(4, it.size) })
    }

    @Test
    fun `the usual order is written as nothing`() {
        assertEquals("", r.encode(usual, usual)); assertEquals(emptyList<String>(), r.decode("")); assertEquals(emptyList<String>(), r.decode(null))
        val mine = usual.reversed()
        assertEquals(mine, r.decode(r.encode(mine, usual)))
    }

    @Test
    fun `Home stays first and Settings last whatever the order`() {
        val items = listOf("settings", "library", "home", "search", "live_tv")
        assertEquals(listOf("home", "live_tv", "library", "search", "settings"), NuvioCSidebarOrder109.sort(items, listOf("live_tv", "library", "search")) { it })
        assertEquals(NuvioCSidebarOrder109.sort(items) { it }, NuvioCSidebarOrder109.sort(items, NuvioCSidebarOrder122.STANDARD) { it })
        assertTrue("home" !in NuvioCSidebarOrder122.STANDARD && "settings" !in NuvioCSidebarOrder122.STANDARD)
    }

    @Test
    fun `the page order travels with the profile`() {
        assertTrue("\"sidebar_order\"" in NuvioCCloudSettings.DEFAULTS)
    }

    @Test
    fun `the slowest opening is named first`() {
        assertNull(r.slowest(emptyMap())); assertEquals("Sources 62 ms, Controls 48 ms", r.slowest(linkedMapOf("Controls" to 48L, "Sources" to 62L)))
    }
}
