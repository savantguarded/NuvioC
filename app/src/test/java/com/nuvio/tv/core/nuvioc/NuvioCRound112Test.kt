package com.nuvio.tv.core.nuvioc

import com.nuvio.tv.core.nuvioc.NuvioCConciergeEngine.Evidence
import com.nuvio.tv.core.nuvioc.NuvioCConciergeEngine.Fact
import com.nuvio.tv.core.nuvioc.NuvioCConciergeEngine.Kind
import com.nuvio.tv.core.nuvioc.NuvioCConciergeEngine.Role
import com.nuvio.tv.core.nuvioc.NuvioCRound70Rules.WatchProvider
import com.nuvio.tv.data.nuvioc.NuvioCConciergeCard
import com.nuvio.tv.data.nuvioc.NuvioCConciergeLines
import com.nuvio.tv.data.nuvioc.NuvioCConciergeRow
import com.nuvio.tv.data.nuvioc.NuvioCConciergeSide
import com.nuvio.tv.ui.screens.player.StreamInfoData
import com.nuvio.tv.ui.screens.player.nuvioCSimpleInfo112
import com.nuvio.tv.ui.screens.player.nuvioCSoundName112
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class NuvioCRound112Test {
    private val day = LocalDate.of(2026, 12, 23)

    @Test
    fun `a late row waits until the page rests`() {
        fun may(moving: Boolean = false, still: Long = 500, key: Long = 500, last: Long = 500, on: Set<String> = emptySet()) =
            NuvioCRound112Rules.mayDraw(moving, still, key, last, "a", listOf("a", "b"), on)
        assertTrue(may())
        assertFalse(may(moving = true))
        assertFalse(may(still = 50))
        // a key held at the very end: after a second of standing still
        assertFalse(may(key = 10))
        assertTrue(may(key = 10, still = 1_200))
        // one at a time, the one on screen first
        assertFalse(may(last = 40))
        assertFalse(may(on = setOf("b")))
        assertTrue(may(on = setOf("a", "b")))
    }

    @Test
    fun `held back loads start one after the other`() {
        assertEquals(1_000L, NuvioCRound112Rules.startsIn(0, 1_000, null, 0, 200))
        assertEquals(1_400L, NuvioCRound112Rules.startsIn(0, 1_000, null, 2, 200))
        assertEquals(200L, NuvioCRound112Rules.startsIn(300, 1_000, 300, 1, 200))
        assertEquals(0L, NuvioCRound112Rules.startsIn(5_000, 1_000, null, 3, 200))
    }

    @Test
    fun `every service stands once`() {
        assertEquals("Paramount+" to "Prime Video", NuvioCRound112Rules.serviceName("Paramount+ Amazon Channel"))
        assertEquals("The Roku Channel" to null, NuvioCRound112Rules.serviceName("The Roku Channel"))
        assertEquals("Netflix" to null, NuvioCRound112Rules.serviceName("Netflix Standard with Ads"))
        val l = NuvioCRound112Rules.services(listOf("Paramount+ Amazon Channel", "Paramount Plus", "Netflix", "Netflix Standard with Ads").mapIndexed { i, n -> WatchProvider(i, n, null, i, false) })
        assertEquals(listOf("Paramount Plus", "Netflix"), l.map { it.name })
        assertEquals(listOf("Prime Video"), l.first().inside)
    }

    @Test
    fun `the profile pill follows the name inside its limits`() {
        assertEquals(150f, NuvioCRound112Rules.pill(10f), 0.01f)
        assertEquals(182f, NuvioCRound112Rules.pill(75f), 0.01f)
        assertEquals(320f, NuvioCRound112Rules.pill(400f), 0.01f)
    }

    // ---- stream info ----

    @Test
    fun `stream info in plain words leaves out what is not known`() {
        assertTrue(nuvioCSimpleInfo112(StreamInfoData(), null, { it }, null) { it }.isEmpty())
        val rows = nuvioCSimpleInfo112(
            StreamInfoData(addonName = "Torrentio", filename = "film.mkv", fileSize = 4_000_000_000, videoWidth = 3840, videoHeight = 2160, videoFrameRate = 23.976f, audioCodec = "E-AC-3 JOC", audioLanguage = "en", audioSampleRate = 48_000),
            "DV", { it }, null
        ) { "English" }
        assertEquals(4, rows.size)
        assertTrue(rows[0].main.endsWith("Dolby Vision") && "24 fps" in rows[0].detail)
        assertEquals("Dolby Atmos", rows[1].main)
        assertTrue("English" in rows[1].detail && "48 kHz" in rows[1].detail)
        assertEquals("film.mkv", rows[2].detail)
        assertEquals("Torrentio", rows[3].main)
    }

    @Test
    fun `sound formats have their known names`() {
        assertEquals("Dolby Digital Plus", nuvioCSoundName112("audio/eac3"))
        assertEquals("Dolby Digital", nuvioCSoundName112("AC-3"))
        assertEquals("Dolby TrueHD", nuvioCSoundName112("TrueHD"))
        assertEquals("DTS-HD", nuvioCSoundName112("DTS-HD MA"))
        assertEquals("AAC", nuvioCSoundName112("AAC"))
        assertEquals(null, nuvioCSoundName112(" "))
    }

    // ---- Concierge ----

    private fun fact(id: Int, show: Boolean = false, runtime: Int? = 120) =
        Fact(tmdb = id, show = show, name = "Title $id", year = 2010, genres = listOf("Crime", "Drama"), runtime = runtime, vote = 7.5, votes = 5_000, backdrop = "b$id")
    private fun card(id: Int, show: Boolean = false, role: Role? = null, runtime: Int? = 120) = NuvioCConciergeCard(fact(id, show, runtime), role, null, emptyList())
    private fun row(id: String, from: Int, n: Int, show: Boolean = false, rate: Boolean = false) = NuvioCConciergeRow(id, "Row $id", (from until from + n).map { card(it, show) }, rate)

    private val films = NuvioCConciergeSide((1..5).map { card(it, role = Role.SURE, runtime = if (it == 3) 90 else 150) }, listOf(row("gems", 20, 6), row("short", 30, 6), row("season", 40, 8), row("because", 50, 8), row("makers", 60, 4), row("odd", 70, 5)), (6..20).map { card(it) })
    private val shows = NuvioCConciergeSide((1..5).map { card(it, true, Role.SURE) }, listOf(row("gems", 20, 6, true), row("left", 40, 3, true), row("makers", 60, 4, true), row("rate", 80, 5, true, rate = true)))

    @Test
    fun `the page has one pick and four ways in that lead to rows`() {
        val lines = NuvioCConciergeLines.page(films, shows, 20, day)
        assertEquals(lines.size, lines.map { it.key }.toSet().size)
        assertTrue(lines.none { it.title.isBlank() })
        assertEquals("f_season", lines.first().key)
        val front = NuvioCConciergeLines.front(films, shows, lines, 20, day)!!
        assertEquals("movie:1", front.lead.fact.key)
        assertEquals(4, front.doors.size)
        assertTrue(front.doors.all { d -> lines.any { it.key == d.line && !it.rate } && d.text.isNotBlank() })
        assertEquals(listOf("short", "f_season", "left"), front.doors.take(3).map { it.line })
        assertEquals(5, (front.doors.map { it.card.fact.key } + front.lead.fact.key).toSet().size)
        // the pick is not shown again under itself; films and shows take turns
        val today = lines.first { it.key == "today" }.cards.map { it.fact.key }
        assertFalse("movie:1" in today)
        assertEquals(listOf("tv:1", "movie:2", "tv:2"), today.take(3))
        assertEquals(listOf("movie:60", "tv:60"), lines.first { it.key == "makers" }.cards.take(2).map { it.fact.key })
    }

    @Test
    fun `late in the evening the pick still ends in time`() {
        assertEquals("movie:3", NuvioCConciergeLines.lead(films, shows, 23)!!.fact.key)
        val none = NuvioCConciergeSide(emptyList(), emptyList())
        assertTrue(NuvioCConciergeLines.page(none, none, 20, day).isEmpty())
        assertEquals(null, NuvioCConciergeLines.front(none, none, emptyList(), 20, day))
        assertEquals("tv:1", NuvioCConciergeLines.lead(none, shows, 20)!!.fact.key)
    }

    @Test
    fun `no wording stands two days running and none is empty or broken`() {
        val e = listOf(null, Evidence(Kind.MAKER, "Heat", 9, "Michael Mann"), Evidence(Kind.AUDIENCE, "Heat", null), Evidence(Kind.CAST, "Heat", 8, "Al Pacino"), Evidence(Kind.SET, "Heat", 7), Evidence(Kind.CLOSE, "Heat", 9))
        for (role in Role.entries) for (ev in e) for (d in 0L..12L) {
            val a = NuvioCConciergeWords112.sentence(role, fact(1), ev, day.plusDays(d), seed = 3)
            val b = NuvioCConciergeWords112.sentence(role, fact(1), ev, day.plusDays(d + 1), seed = 3)
            assertNotEquals("$role $ev", a, b)
            assertTrue(a, a.isNotBlank() && "null" !in a && "  " !in a && a.last() in ".?")
        }
        for (d in 0L..12L) assertNotEquals(NuvioCConciergeWords112.under(day.plusDays(d)), NuvioCConciergeWords112.under(day.plusDays(d + 1)))
        assertTrue("You gave Heat an 8." in (0L..5L).map { NuvioCConciergeWords112.sentence(Role.NEXT, fact(1), Evidence(Kind.CLOSE, "Heat", 8), day.plusDays(it)) }.joinToString(" "))
    }

    @Test
    fun `greeting season and facts`() {
        assertEquals("Good evening, Charles", NuvioCConciergeWords112.greeting(20, "Charles"))
        assertEquals("Still up?", NuvioCConciergeWords112.greeting(2, null))
        assertEquals("Four nights left to use this excuse", NuvioCConciergeWords112.season(day))
        assertEquals("Last night to use this excuse", NuvioCConciergeWords112.season(LocalDate.of(2026, 12, 26)))
        assertEquals("", NuvioCConciergeWords112.season(LocalDate.of(2026, 3, 3)))
        assertEquals("2010 \u00B7 2 hr \u00B7 Crime, Drama", NuvioCConciergeWords112.facts(fact(1)))
        assertEquals("1 hr 35 min", NuvioCConciergeWords112.length(95))
        // seasons never overlap
        for (d in 0L..365L) { val x = LocalDate.of(2026, 1, 1).plusDays(d); val m = java.time.MonthDay.from(x); assertTrue(NuvioCConciergeThemes.SEASONS.count { !m.isBefore(it.from) && !m.isAfter(it.to) } <= 1) }
    }
}
