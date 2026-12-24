package com.nuvio.tv.core.nuvioc

import com.nuvio.tv.core.nuvioc.live.LiveFail
import com.nuvio.tv.core.nuvioc.live.LiveTry
import com.nuvio.tv.core.nuvioc.live.NuvioCLiveNav
import com.nuvio.tv.core.nuvioc.live.NuvioCLiveNav.Page
import com.nuvio.tv.core.nuvioc.live.NuvioCLiveNav.Pos
import com.nuvio.tv.core.nuvioc.live.NuvioCLiveNav.Zone
import com.nuvio.tv.core.nuvioc.live.NuvioCLiveRules
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NuvioCRound116Test {
    @Test
    fun `other downloads wait for the first stretch of the video`() {
        assertFalse(NuvioCRound116Rules.calm(ready = true, aheadMs = 3_000, loading = true, waitedMs = 2_000))
        assertFalse(NuvioCRound116Rules.calm(ready = false, aheadMs = 20_000, loading = true, waitedMs = 2_000))
        assertTrue(NuvioCRound116Rules.calm(ready = true, aheadMs = 15_000, loading = true, waitedMs = 2_000))
        assertTrue(NuvioCRound116Rules.calm(ready = true, aheadMs = 9_000, loading = false, waitedMs = 2_000)) // little memory: it has all it wants
        assertTrue(NuvioCRound116Rules.calm(ready = false, aheadMs = 0, loading = true, waitedMs = 25_000)) // never for ever
    }

    @Test
    fun `a source is opened twice at most, and not when its answer is final`() {
        assertTrue(NuvioCRound116Rules.retrySource(false, null)); assertTrue(NuvioCRound116Rules.retrySource(false, 503)); assertTrue(NuvioCRound116Rules.retrySource(false, 429))
        assertFalse(NuvioCRound116Rules.retrySource(true, 503)); assertFalse(NuvioCRound116Rules.retrySource(false, 404))
    }

    @Test
    fun `the reason shown has no address in it`() {
        assertEquals("Failed to open", NuvioCRound116Rules.reason("Failed to open https://host/secret/token.mkv\nmore"))
        assertEquals("no reason given", NuvioCRound116Rules.reason("")); assertTrue(NuvioCRound116Rules.reason("x".repeat(300)).length <= 90)
    }

    @Test
    fun `the error shown is the one that tells most, not the last`() {
        val tries = listOf(LiveTry(LiveFail.NETWORK), LiveTry(LiveFail.SERVER, "error 503"), LiveTry(LiveFail.GONE, "error 404", side = true))
        assertEquals(LiveTry(LiveFail.SERVER, "error 503"), NuvioCLiveRules.telling(tries))
        assertEquals(LiveFail.GONE, NuvioCLiveRules.telling(tries.takeLast(1))!!.fail); assertNull(NuvioCLiveRules.telling(emptyList()))
        assertEquals("Home \u00B7 error 503 \u00B7 tried 3 times", NuvioCLiveRules.small("Home", "error 503", 3)); assertEquals("Home", NuvioCLiveRules.small("Home", "", 1))
        assertEquals(LiveFail.SERVER, NuvioCLiveRules.fail(503)); assertEquals(LiveFail.REFUSED, NuvioCLiveRules.fail(403)); assertEquals(LiveFail.LIMIT, NuvioCLiveRules.fail(429))
    }

    @Test
    fun `favourites of one playlist`() {
        val keys = listOf("a|one", "b|two", "ab|three")
        assertEquals(listOf("a|one"), NuvioCLiveRules.ofPlaylist(keys, "a")); assertEquals(keys, NuvioCLiveRules.ofPlaylist(keys, null))
    }

    @Test
    fun `the playlist button stands between the groups and the tabs`() {
        val page = Page(5, 30, 0, 0, 0L, 1L) { emptyList() }
        val pick = NuvioCLiveNav.move(Pos(zone = Zone.GROUPS), page, 0, -1, held = false)!!
        assertEquals(Zone.PICK, pick.zone)
        assertEquals(Pos(zone = Zone.GROUPS), NuvioCLiveNav.move(Pos(zone = Zone.GROUPS), page, 0, -1, held = true)) // a held key stops at the first group
        assertEquals(Zone.HEAD, NuvioCLiveNav.move(pick, page, 0, -1, false)!!.zone); assertEquals(Zone.GROUPS, NuvioCLiveNav.move(pick, page, 0, 1, false)!!.zone)
        assertEquals(Zone.LIST, NuvioCLiveNav.move(pick, page, 1, 0, false)!!.zone); assertNull(NuvioCLiveNav.move(pick, page, -1, 0, false))
        val guide = NuvioCLiveNav.move(Pos(tab = NuvioCLiveNav.GUIDE, zone = Zone.PANEL), page, 0, -1, false)!!
        assertEquals(Zone.PICK, guide.zone); assertEquals(Zone.PANEL, NuvioCLiveNav.move(guide, page, 0, 1, false)!!.zone)
    }
}
