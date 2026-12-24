package com.nuvio.tv.core.nuvioc

import com.nuvio.tv.ui.screens.home.NuvioCNewCount113
import com.nuvio.tv.ui.screens.player.NextEpisodeInfo
import com.nuvio.tv.ui.screens.player.PlayerUiState
import com.nuvio.tv.ui.screens.player.PostPlayMode
import com.nuvio.tv.ui.screens.player.nuvioCLoadingWords121
import com.nuvio.tv.ui.screens.player.nuvioCNext121
import com.nuvio.tv.ui.screens.player.nuvioCNextCard121
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** [fork] Nuvio C round 121. */
class NuvioCRound121Test {
    private val q = NuvioCQueueRules
    private val show = NuvioCQueueItem("tt11280740", "series", "Severance", 2022, "https://x/p.jpg")
    private fun one(episode: Int, name: String? = "Defiant Jazz") = show.copy(season = 1, episode = episode, episodeName = name, video = "tt11280740:1:$episode")

    @Test
    fun `new means out within sixty days`() {
        val day = 86_400_000L; val now = 1_000 * day
        assertTrue(NuvioCRound121Rules.recent(now - 60 * day, now)); assertFalse(NuvioCRound121Rules.recent(now - 61 * day, now))
        assertFalse(NuvioCRound121Rules.recent(now + 1, now)); assertFalse(NuvioCRound121Rules.recent(null, now))
    }

    @Test
    fun `the count keeps to what came out lately`() {
        val day = 86_400_000L
        fun date(ago: Int) = java.time.Instant.ofEpochMilli(System.currentTimeMillis() - ago * day).toString()
        NuvioCNewCount113.note("a", listOf(Triple(1, 1, date(400)), Triple(2, 1, date(20)), Triple(2, 2, date(13)), Triple(2, 3, null)))
        assertEquals(setOf(2 to 1, 2 to 2), NuvioCNewCount113.recentOf("a"))
        NuvioCNewCount113.note("a", listOf(Triple(1, 1, date(400))))
        assertNull(NuvioCNewCount113.recentOf("a"))
    }

    @Test
    fun `two episodes of a show are two in line, beside the show itself`() {
        val line = listOf(show, one(7)).fold(emptyList<NuvioCQueueItem>()) { l, i -> q.toggled(l, i)!! }
        assertEquals(2, line.size); assertEquals(2, q.place(line, one(7).key)); assertNull(q.place(line, one(8).key))
        assertEquals(listOf(show), q.toggled(line, one(7)))
        assertEquals(listOf(one(7), show), q.moved(line, one(7).key, -1))
        assertEquals("S1 E7 \u00B7 Defiant Jazz", one(7).detail); assertEquals("S1 E7", one(7, null).detail); assertEquals("2022", show.detail)
    }

    @Test
    fun `episodes are written down, and a line from before still reads`() {
        val saved = NuvioCQueueSaved("tt1", 5L, listOf(show, one(7), one(8, null)))
        assertEquals(saved, q.decode(q.encode(saved)))
        val f = "\u001F"
        val old = "1${f}9${f}tt1\ntt2${f}movie${f}Heat${f}1995${f}"
        assertEquals(listOf(NuvioCQueueItem("tt2", "movie", "Heat", 1995, null)), q.decode(old)!!.items)
        assertEquals(1, q.decode(q.encode(saved.copy(items = listOf(show))))!!.items.size)
    }

    @Test
    fun `an episode watched another way leaves the line`() {
        val line = listOf(one(7), show, one(8))
        assertEquals(listOf(show, one(8)), q.without(line, setOf("tt11280740"), 1, 7))
        assertEquals(line, q.without(line, setOf("other"), 1, 7)); assertEquals(line, q.without(line, setOf("tt11280740"), null, null))
    }

    @Test
    fun `a press on Next shows the page, auto-play its card`() {
        val next = NextEpisodeInfo("v", 1, 5, "The Grim Barbarity", "https://x/e5.jpg", "Irving and Dylan", null, true, null, null)
        val page = PlayerUiState(currentSeason = 1, currentEpisode = 4, description = "old", postPlayMode = PostPlayMode.AutoPlay(next, searching = true, nuvioCPage = true))
        assertEquals(next, page.nuvioCNext121); assertFalse(page.nuvioCNextCard121)
        val words = page.nuvioCLoadingWords121()
        assertEquals(5, words.currentEpisode); assertEquals("Irving and Dylan", words.description)
        val card = page.copy(postPlayMode = PostPlayMode.AutoPlay(next, searching = true))
        assertNull(card.nuvioCNext121); assertTrue(card.nuvioCNextCard121); assertEquals("old", card.nuvioCLoadingWords121().description)
    }
}
