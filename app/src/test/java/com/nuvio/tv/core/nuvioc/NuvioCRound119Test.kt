package com.nuvio.tv.core.nuvioc

import com.nuvio.tv.core.nuvioc.live.NuvioCLiveNav
import com.nuvio.tv.core.nuvioc.live.NuvioCLiveNav.Page
import com.nuvio.tv.core.nuvioc.live.NuvioCLiveNav.Pos
import com.nuvio.tv.core.nuvioc.live.NuvioCLiveNav.Zone
import com.nuvio.tv.domain.model.MDBListRatings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class NuvioCRound119Test {
    private val rows = NuvioCConciergeRows119

    @Test
    fun `other subjects every day, none back within a week`() {
        val shown = HashMap<String, String>()
        var day = LocalDate.of(2027, 2, 16)
        val byDay = List(30) {
            val today = rows.choose(day, shown, emptyList(), rain = false)
            assertTrue("$day has ${today.size}", today.size >= rows.ROWS_A_DAY)
            // asked again the same day: the same answer
            val kept = today.take(rows.ROWS_A_DAY)
            kept.forEach { shown[it.key] = day.toString() }
            assertEquals(kept.map { it.key }, rows.choose(day, shown, emptyList(), rain = false).take(rows.ROWS_A_DAY).map { it.key })
            day = day.plusDays(1)
            kept.map { it.key }
        }
        byDay.windowed(7).forEach { week -> assertEquals(week.flatten().size, week.flatten().toSet().size) }
    }

    @Test
    fun `a season row stands only in its season`() {
        assertTrue(rows.choose(LocalDate.of(2026, 12, 24), emptyMap(), emptyList(), false).any { it.kind == NuvioCConciergeRows119.Kind.SEASON })
        val spooky = rows.spec("ctx:spooky")!!
        assertTrue(rows.fits(spooky, LocalDate.of(2026, 10, 20), false)); assertFalse(rows.fits(spooky, LocalDate.of(2026, 12, 24), false))
        val rainy = rows.spec("ctx:rainy")!!
        assertTrue(rows.fits(rainy, LocalDate.of(2027, 6, 2), true)); assertFalse(rows.fits(rainy, LocalDate.of(2027, 6, 2), false))
    }

    @Test
    fun `an African row within a fortnight`() {
        val shown = HashMap<String, String>()
        var found = 0
        for (i in 0L until 14L) {
            val day = LocalDate.of(2027, 3, 20).plusDays(i)
            rows.choose(day, shown, emptyList(), false).take(rows.ROWS_A_DAY).forEach { shown[it.key] = day.toString(); if (it.fewVotes) found++ }
        }
        assertTrue("$found", found >= 5)
    }

    @Test
    fun `every row has names, words and a question for TMDB`() {
        val day = LocalDate.of(2026, 12, 24)
        val seen = HashSet<String>()
        val shown = HashMap<String, String>()
        for (i in 0L until 200L) rows.choose(day.plusDays(i), shown, emptyList(), i % 9 == 0L).forEach { s ->
            shown[s.key] = day.plusDays(i).toString()
            if (!seen.add(s.key)) return@forEach
            assertFalse(rows.name(s, day).isBlank() || "{" in rows.name(s, day))
            assertTrue(s.looks(false).isNotEmpty() || s.looks(true).isNotEmpty())
            (s.looks(false) + s.looks(true)).forEach { l -> assertNotNull(rows.query(s, l, false, 0, 1, day, listOf(1, 2))["vote_count.gte"]) }
        }
        assertTrue("${seen.size}", seen.size > 60)
    }

    @Test
    fun `the four moods take turns`() {
        val day = LocalDate.of(2026, 12, 24)
        assertEquals(rows.ALL_MOODS, (0L until 4L).flatMap { rows.moods(day.plusDays(it)) }.toSet())
        assertTrue(rows.moods(day).intersect(rows.moods(day.plusDays(1)).toSet()).isEmpty())
    }

    @Test
    fun `titles shown lately go last`() {
        val day = LocalDate.of(2026, 12, 24)
        assertEquals(listOf("b", "d", "a", "c"), rows.rested(listOf("a", "b", "c", "d"), mapOf("a" to "2026-12-20", "c" to "2026-12-22", "d" to "2026-11-01"), day) { it })
    }

    @Test
    fun `what a file name says about its release`() {
        assertEquals(NuvioCRound119Rules.Release("WEB-DL from ALL4", "RAWR"), NuvioCRound119Rules.release("Utopia.S02E03.1080p.ALL4.WEB-DL.AAC2.0.H.264-RAWR.mkv"))
        assertEquals(NuvioCRound119Rules.Release("Blu-ray REMUX", "FraMeSToR"), NuvioCRound119Rules.release("Dune.2021.2160p.UHD.BluRay.REMUX.DV.HDR.HEVC.Atmos-FraMeSToR.mkv"))
        assertEquals("WEB-DL from Netflix", NuvioCRound119Rules.release("The Film 2024 2160p NF WEB-DL DDP5.1 HEVC-GRP")?.words)
        assertEquals("WEB-DL", NuvioCRound119Rules.release("Mad.Max.2015.1080p.WEB-DL.x264.mkv")?.words) // Max is the title here
        assertNull(NuvioCRound119Rules.release("holiday video.mp4")); assertNull(NuvioCRound119Rules.release(null))
    }

    @Test
    fun `no ratings is no line`() {
        assertFalse(NuvioCRound119Rules.any(MDBListRatings())); assertTrue(NuvioCRound119Rules.any(MDBListRatings(imdb = 7.1)))
    }

    @Test
    fun `three pictures ahead, the next one apart`() {
        val times = LongArray(100) { it * 10_000L }
        assertEquals(listOf(12, 13), NuvioCRound119Rules.further(times, 100_000L, 1))
        assertEquals(listOf(8, 7), NuvioCRound119Rules.further(times, 100_000L, -1))
        assertEquals(listOf(0), NuvioCRound119Rules.further(times, 0L, -1))
        assertTrue(NuvioCRound119Rules.further(LongArray(0), 0L, 1).isEmpty())
    }

    @Test
    fun `a card never turns white or loud`() {
        fun light(c: Long) = 0.299 * (c shr 16 and 255) + 0.587 * (c shr 8 and 255) + 0.114 * (c and 255)
        listOf("ffffff" to "11408f", "ffd700" to "000000", "000000" to "ffffff", "132257" to "ffffff", "" to "", "ffffff" to "ffffff").forEach { (a, b) ->
            val c = NuvioCRound119Rules.ground(a, b)
            assertEquals(0xFFL, c shr 24); assertTrue("$a $b ${light(c)}", light(c) in 20.0..90.0)
        }
        val blue = NuvioCRound119Rules.ground("ffffff", "11408f") // a white team wears its second colour
        assertTrue((blue and 255) > (blue shr 16 and 255))
    }

    @Test
    fun `crests and the message`() {
        assertEquals("https://a.espncdn.com/i/teamlogos/soccer/500-dark/367.png", NuvioCRound119Rules.crest("https://a.espncdn.com/i/teamlogos/soccer/500/367.png"))
        assertEquals("https://x.test/500/1.png", NuvioCRound119Rules.crest("https://x.test/500/1.png"))
        assertEquals("Finding channels for 12 games", NuvioCRound119Rules.finding(12)); assertEquals("Finding the channel for 1 game", NuvioCRound119Rules.finding(1))
    }

    @Test
    fun `sports is a grid of three`() {
        if (NuvioCLiveNav.ACROSS != 3) return
        val page = Page(1, 1, 0, 8, 0, 126 * 60_000L, { emptyList() }) // lines of 3, 3 and 2
        var p = Pos(tab = NuvioCLiveNav.SPORTS, zone = Zone.DAYS)
        p = NuvioCLiveNav.move(p, page, 0, 1, false)!!
        assertEquals(Zone.LATER, p.zone)
        repeat(4) { p = NuvioCLiveNav.move(p, page, 1, 0, false)!! }
        assertEquals(2, p.later)
        repeat(3) { p = NuvioCLiveNav.move(p, page, 0, 1, false)!! }
        assertEquals(7, p.later) // the short last line
        repeat(3) { p = NuvioCLiveNav.move(p, page, 0, -1, false)!! }
        assertEquals(Zone.DAYS, p.zone)
    }
}
