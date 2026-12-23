package com.nuvio.tv.core.nuvioc

import com.nuvio.tv.core.nuvioc.NuvioCConciergeEngine.Fact
import com.nuvio.tv.data.nuvioc.NuvioCConciergeCard
import com.nuvio.tv.data.nuvioc.NuvioCConciergeLines
import com.nuvio.tv.data.nuvioc.NuvioCConciergeRow
import com.nuvio.tv.data.nuvioc.NuvioCConciergeSide
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** [fork] Nuvio C round 110: which titles are good enough, the order of Concierge's page, and the Where to watch lines. */
class NuvioCRound110Test {
    private val day = LocalDate.of(2026, 12, 23)

    private fun fact(id: Int, show: Boolean = false, vote: Double = 7.5, votes: Int = 5_000, alt: Double? = null, runtime: Int? = 120, home: String? = null, genres: List<String> = listOf("Drama")) =
        Fact(tmdb = id, show = show, name = "Title $id", year = 2010, genres = genres, runtime = runtime, vote = vote, votes = votes, alt = alt, homeAt = home)

    private fun card(id: Int, show: Boolean = false, runtime: Int? = 120) = NuvioCConciergeCard(fact(id, show, runtime = runtime), null, null, emptyList())
    private fun row(id: String, from: Int, n: Int, show: Boolean = false, rate: Boolean = false) = NuvioCConciergeRow(id, "Row $id", (from until from + n).map { card(it, show) }, rate)

    @Test
    fun `a gem needs enough votes and a second opinion`() {
        assertFalse(NuvioCConciergeEngine.isGem(fact(1, vote = 8.0, votes = 90)))
        assertTrue(NuvioCConciergeEngine.isGem(fact(1, vote = 7.4, votes = 200)))
        assertTrue(NuvioCConciergeEngine.gemAgreed(fact(1, vote = 7.4, votes = 200, alt = 7.1)))
        assertFalse(NuvioCConciergeEngine.gemAgreed(fact(1, vote = 7.4, votes = 800, alt = 5.4)))
        // no second rating to ask: more votes have to stand behind the first
        assertFalse(NuvioCConciergeEngine.gemAgreed(fact(1, vote = 7.4, votes = 200)))
        assertFalse(NuvioCConciergeEngine.gemAgreed(fact(1, vote = 7.4, votes = 200, alt = 0.0)))
        assertTrue(NuvioCConciergeEngine.gemAgreed(fact(1, vote = 7.4, votes = 400, alt = 0.0)))
    }

    @Test
    fun `every pick clears a floor`() {
        assertTrue(NuvioCConciergeEngine.worthy(fact(1, vote = 7.2), day))
        assertFalse(NuvioCConciergeEngine.worthy(fact(1, vote = 6.1), day))
        assertFalse(NuvioCConciergeEngine.worthy(fact(1, vote = 7.9, votes = 60), day))
        assertFalse(NuvioCConciergeEngine.worthy(fact(1, vote = 7.6, alt = 5.0), day))
        assertTrue(NuvioCConciergeEngine.worthy(fact(1, show = true, vote = 8.0, votes = 400), day))
        // a new film has few votes; its own score decides
        assertTrue(NuvioCConciergeEngine.worthy(fact(1, vote = 7.1, votes = 60, home = "2026-12-10"), day))
        assertFalse(NuvioCConciergeEngine.worthy(fact(1, vote = 6.2, votes = 900, home = "2026-12-10"), day))
    }

    @Test
    fun `films made for television are known`() {
        assertTrue(NuvioCConciergeEngine.isTvMovie(fact(1, genres = listOf("Drama", "TV Movie"))))
        assertFalse(NuvioCConciergeEngine.isTvMovie(fact(1)))
        assertFalse(NuvioCConciergeEngine.isTvMovie(fact(1, show = true, genres = listOf("TV Movie"))))
    }

    @Test
    fun `the page starts with films, then shows, then moods and the rest in turn`() {
        val films = NuvioCConciergeSide((1..5).map { card(it) }, listOf(row("gems", 20, 3), row("short", 30, 6), row("light", 40, 2), row("because", 50, 8), row("makers", 60, 8), row("dark", 70, 5)), (6..20).map { card(it) })
        val shows = NuvioCConciergeSide((1..5).map { card(it, true) }, listOf(row("gems", 20, 3, true), row("because", 50, 8, true), row("rate", 80, 5, true, rate = true)))
        val lines = NuvioCConciergeLines.of(films, shows, 18)
        assertEquals(listOf("films", "shows", "s_rate", "gems", "short", "f_because", "s_because", "f_makers", "dark"), lines.map { it.key })
        assertEquals(20, lines[0].cards.size)
        assertEquals(listOf(true, true, false), lines.take(3).map { it.wide })
        // both sides' gems in one row, in turn; two light films are too few for a row
        assertEquals(listOf("movie:20", "tv:20", "movie:21", "tv:21", "movie:22", "tv:22"), lines.first { it.key == "gems" }.cards.map { it.fact.key })
        assertEquals(lines.size, lines.map { it.key }.toSet().size)
    }

    @Test
    fun `only shows is fine, and nothing is nothing`() {
        val none = NuvioCConciergeSide(emptyList(), emptyList())
        assertTrue(NuvioCConciergeLines.of(none, none, 12).isEmpty())
        assertEquals(listOf("shows"), NuvioCConciergeLines.of(none, NuvioCConciergeSide(listOf(card(1, true)), emptyList()), 12).map { it.key })
    }

    @Test
    fun `late in the evening shorter films stand first`() {
        val films = NuvioCConciergeSide(listOf(card(1, runtime = 170), card(2, runtime = 95), card(3, runtime = null), card(4, runtime = 100)), listOf(row("gems", 20, 6), row("short", 30, 6)))
        val none = NuvioCConciergeSide(emptyList(), emptyList())
        assertEquals(listOf(1, 2, 3, 4), NuvioCConciergeLines.of(films, none, 21).first().cards.map { it.fact.tmdb })
        val late = NuvioCConciergeLines.of(films, none, 23)
        assertEquals(listOf(2, 4, 1, 3), late.first().cards.map { it.fact.tmdb })
        assertEquals("short", late[1].key)
        assertTrue(NuvioCConciergeEngine.isLate(2))
        assertFalse(NuvioCConciergeEngine.isLate(5))
    }

    @Test
    fun `services wrap and say how many are left out`() {
        assertEquals(listOf(0 to 0, 0 to 50, 1 to 0), NuvioCRound110Rules.wrap(listOf(40, 40, 40), 100, 10))
        assertEquals(listOf(0 to 0, 1 to 0), NuvioCRound110Rules.wrap(listOf(400, 40), 100, 10))
        assertEquals(6, NuvioCRound110Rules.fit(List(6) { 40 }, 100, 10, 3, 30))
        val n = NuvioCRound110Rules.fit(List(9) { 40 }, 100, 10, 3, 30)
        assertEquals(5, n)
        assertTrue(NuvioCRound110Rules.wrap(List(n) { 40 } + 30, 100, 10).last().first < 3)
        assertEquals(0, NuvioCRound110Rules.fit(emptyList(), 100, 10, 3, 30))
    }
}
