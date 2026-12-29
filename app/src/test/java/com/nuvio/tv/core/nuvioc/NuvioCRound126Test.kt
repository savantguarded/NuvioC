package com.nuvio.tv.core.nuvioc

import com.nuvio.tv.core.nuvioc.live.NuvioCLiveNav
import com.nuvio.tv.core.nuvioc.live.NuvioCLiveNav.Page
import com.nuvio.tv.core.nuvioc.live.NuvioCLiveNav.Pos
import com.nuvio.tv.core.nuvioc.live.NuvioCLiveNav.Zone
import com.nuvio.tv.ui.screens.home.NextUpInfo
import com.nuvio.tv.ui.screens.home.nuvioCPremiereFilled126
import kotlinx.coroutines.launch
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class NuvioCRound126Test {
    private val r = NuvioCRound126Rules

    @Test
    fun `a row below takes the whole top off the screen`() {
        assertEquals(1040f, r.clear(900f, 1080f, 40f)) // buttons would have peeked
        assertEquals(1060f, r.clear(1060f, 1080f, 40f)) // already far enough
        assertEquals(140f, r.clear(0f, 180f, 40f)) // half way there
        assertEquals(0f, r.clear(-30f, 40f, 40f)) // coming from below it stops at the same place
        assertEquals(-40f, r.clear(-150f, 0f, 40f))
        assertEquals(25f, r.clear(25f, -500f, 40f))
        assertEquals(-100f, r.clear(-100f, -500f, 40f)) // far below: moves as before
    }

    @Test
    fun `a premiere card takes the words and keeps its own date`() {
        fun info(text: String?, title: String?, stamp: Long, genres: List<String> = emptyList()) = NextUpInfo(
            contentId = "tt1", contentType = "series", name = "Show", poster = "p", backdrop = null, logo = null, videoId = "tt1:1:1", season = 1, episode = 1,
            episodeTitle = title, episodeDescription = text, thumbnail = null, lastWatched = 0, genres = genres, sortTimestamp = stamp, isPremiere = stamp == 5L
        )
        val out = nuvioCPremiereFilled126(info(null, "", 5), info("A quiet start.", "Pilot", 9, listOf("Drama")))
        assertEquals("A quiet start.", out.episodeDescription); assertEquals("Pilot", out.episodeTitle); assertEquals(listOf("Drama"), out.genres)
        assertEquals(5L, out.sortTimestamp); assertEquals(true, out.isPremiere)
    }

    @Test
    fun `a queued job may ask for a turn inside its own and the next one still gets its turn`() = kotlinx.coroutines.runBlocking {
        NuvioCStartupQueue.release()
        val done = kotlinx.coroutines.withTimeoutOrNull(5_000) {
            val inner = NuvioCStartupQueue.inTurn { kotlinx.coroutines.coroutineScope { NuvioCStartupQueue.inTurn { 1 } } }
            inner + NuvioCStartupQueue.inTurn { 2 }
        }
        assertEquals(3, done)
    }

    @Test
    fun `a card's rating does not wait for a long background job`() = kotlinx.coroutines.runBlocking {
        NuvioCStartupQueue.release()
        val busy = kotlinx.coroutines.CompletableDeferred<Unit>()
        val job = launch { NuvioCStartupQueue.inTurn { busy.complete(Unit); kotlinx.coroutines.awaitCancellation() } }
        busy.await()
        assertEquals(7, kotlinx.coroutines.withTimeoutOrNull(5_000) { NuvioCStartupQueue.inTurn(forCards = true) { 7 } })
        job.cancel()
    }

    @Test
    fun `the player's info shows facts and genres on lines of their own`() {
        fun plain(t: String?) = t?.replace('\u00A0', ' ')?.replace(Regex(" +"), " ")
        val (facts, genres) = r.aboutLines("S5 \u00B7 E4 \u00B7 June 12, 2026 \u00B7 1h 2m", listOf("Drama", " Drama ", "Sci-Fi & Fantasy", "Crime", "War"))
        assertEquals("S5 E4 \u00B7 June 12, 2026 \u00B7 1h 2m", plain(facts)); assertEquals("Drama \u00B7 Sci-Fi & Fantasy \u00B7 Crime", plain(genres))
        assertEquals(2, facts!!.count { it == ' ' }) // it can only wrap after a dot
        assertEquals(null to null, r.aboutLines(" ", emptyList()))
    }

    @Test
    fun `sports is the first tab and the rest follow`() {
        assertEquals(listOf("Sports", "Channels", "Guide"), NuvioCLiveNav.TABS)
        if (NuvioCLiveNav.SPLIT || NuvioCLiveNav.OK_TABS) return // round 132: no tabs; round 133: only OK opens them, see NuvioCRound133Test
        val page = Page(5, 30, 0, 6, 0, 1L) { emptyList() }
        var p = Pos(zone = Zone.HEAD)
        assertEquals(NuvioCLiveNav.CHANNELS, p.head)
        p = NuvioCLiveNav.move(p, page, 1, 0, false)!!; assertEquals(NuvioCLiveNav.GUIDE, p.tab)
        repeat(2) { p = NuvioCLiveNav.move(p, page, -1, 0, false)!! }
        assertEquals(NuvioCLiveNav.SPORTS, p.tab); assertEquals(0, p.head)
        assertNull(NuvioCLiveNav.move(p, page, -1, 0, false)) // the sidebar
    }
}
