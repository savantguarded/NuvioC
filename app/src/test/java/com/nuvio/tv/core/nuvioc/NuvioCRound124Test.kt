package com.nuvio.tv.core.nuvioc

import com.nuvio.tv.core.nuvioc.NuvioCConciergeEngine.Fact
import com.nuvio.tv.core.nuvioc.NuvioCConciergeEngine.Role
import com.nuvio.tv.core.nuvioc.NuvioCConciergeEngine.Signal
import com.nuvio.tv.data.nuvioc.NuvioCConciergeCard
import com.nuvio.tv.data.nuvioc.NuvioCConciergeLines
import com.nuvio.tv.data.nuvioc.NuvioCConciergeRow
import com.nuvio.tv.data.nuvioc.NuvioCConciergeSide
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class NuvioCRound124Test {
    private val day = LocalDate.of(2026, 12, 26) // a Saturday

    // ---- "+3" ----

    @Test
    fun `only episodes that may be recent get a closer look`() {
        assertFalse(NuvioCRound124Rules.maybeRecent(null, "2026-10-27"))
        assertFalse(NuvioCRound124Rules.maybeRecent("2026-10-26T20:00:00Z", "2026-10-27"))
        assertTrue(NuvioCRound124Rules.maybeRecent("2026-10-27", "2026-10-27"))
        assertTrue(NuvioCRound124Rules.maybeRecent("Oct 2026", "2026-10-27"))
    }

    @Test
    fun `counts survive being saved`() {
        val counts = mapOf("tt1" to setOf(2 to 4, 2 to 5), "tmdb:7" to setOf(1 to 9, 1 to 10, 1 to 11), "tt2" to setOf(1 to 1))
        assertEquals(counts - "tt2", NuvioCRound124Rules.decodeCounts(NuvioCRound124Rules.encodeCounts(counts)))
        assertTrue(NuvioCRound124Rules.decodeCounts("").isEmpty())
        assertTrue(NuvioCRound124Rules.decodeCounts("tt1=\nrubbish\n=1.2").isEmpty())
    }

    // ---- the fade and the page order ----

    @Test
    fun `the fade comes with the scroll`() {
        assertEquals(0f, NuvioCRound124Rules.headFade(0, 0, 50f), 0.001f)
        assertEquals(0.5f, NuvioCRound124Rules.headFade(0, 25, 50f), 0.001f)
        assertEquals(1f, NuvioCRound124Rules.headFade(3, 0, 50f), 0.001f)
    }

    @Test
    fun `a page moves one place and stops at the ends`() {
        val l = listOf("a", "b", "c")
        assertEquals(listOf("b", "a", "c"), NuvioCRound124Rules.moved(l, "b", -1))
        assertEquals(null, NuvioCRound124Rules.moved(l, "a", -1))
        assertEquals(null, NuvioCRound124Rules.moved(l, "x", 1))
    }

    // ---- Concierge ----

    private fun film(id: Int, votes: Int = 5_000, vote: Double = 7.5, set: Int? = null, runtime: Int? = 120, genres: List<String> = listOf("Drama")) =
        Fact(tmdb = id, show = false, name = "Film $id", year = 2010, genres = genres, runtime = runtime, vote = vote, votes = votes, setId = set, backdrop = "b$id")

    @Test
    fun `short films stay out, shows are never short`() {
        assertTrue(NuvioCConciergeRows124.isShort(film(1, runtime = 22)))
        assertTrue(NuvioCConciergeRows124.isShort(film(1, runtime = null)))
        assertFalse(NuvioCConciergeRows124.isShort(film(1, runtime = 80)))
        assertFalse(NuvioCConciergeRows124.isShort(film(1, runtime = 22).copy(show = true)))
    }

    @Test
    fun `a row mixes quiet and famous titles and holds two of a series`() {
        val gems = (1..4).map { film(it, votes = 400) }
        val famous = (11..18).map { film(it, votes = 20_000) }
        val plain = (21..28).map { film(it) }
        assertTrue(gems.all(NuvioCConciergeEngine::isGem))
        val row = NuvioCConciergeRows124.shaped(famous + plain + gems)
        assertEquals(20, row.size)
        assertTrue(NuvioCConciergeEngine.isGem(row[2]) && NuvioCConciergeEngine.isGem(row[5]) && NuvioCConciergeEngine.isGem(row[8]))
        assertTrue(row.take(8).count(NuvioCConciergeRows124::isFamous) <= 2)
        // only famous ones: nothing is lost, the order stays
        assertEquals(famous, NuvioCConciergeRows124.shaped(famous))
        val series = (31..35).map { film(it, set = 9) }
        assertEquals(2, NuvioCConciergeRows124.shaped(series).size)
        assertEquals(5, NuvioCConciergeRows124.shaped(series, ownSet = 9).size)
    }

    @Test
    fun `a row about a drama takes no cartoon`() {
        val seed = film(1)
        assertTrue(NuvioCConciergeRows124.offTopic(seed, film(2, genres = listOf("Drama", "Animation"))))
        assertFalse(NuvioCConciergeRows124.offTopic(seed, film(2, genres = listOf("Drama", "Crime"))))
        assertFalse(NuvioCConciergeRows124.offTopic(film(1, genres = listOf("Animation")), film(2, genres = listOf("Animation"))))
    }

    @Test
    fun `on this day asks only for the years films opened on it`() {
        val years = NuvioCConciergeRows124.years(day)
        assertTrue(years.size in 14..24)
        assertTrue(2025 in years) // a Friday
        assertFalse(2026 in years)
        assertEquals(66, NuvioCConciergeRows124.years(LocalDate.of(2026, 12, 25)).size)
        assertEquals(LocalDate.of(2023, 2, 28), NuvioCConciergeRows124.anniversary(LocalDate.of(2028, 2, 29), 2023))
        assertTrue("26 December" in NuvioCConciergeRows124.onThisDay(day))
    }

    @Test
    fun `watch it again waits half a year, or two months when that leaves too few`() {
        val now = 1_800_000_000_000L
        fun seen(id: Int, days: Int, score: Int? = 8, z: Double = 0.8) = Signal("movie:$id", "Film $id", false, z, score, now - days * 86_400_000L)
        val old = (1..12).map { seen(it, 300) }
        assertEquals(12, NuvioCConciergeRows124.again(old + seen(50, 90), now) { 0.0 }.size)
        val few = listOf(seen(1, 300), seen(2, 90), seen(3, 10), seen(4, 300, score = 3, z = -1.0))
        assertEquals(setOf("movie:1", "movie:2"), NuvioCConciergeRows124.again(few, now) { 0.0 }.map { it.key }.toSet())
    }

    @Test
    fun `a page made ahead drops what only fitted its own day`() {
        val friday = day.minusDays(1)
        assertTrue(NuvioCConciergeRows124.stands("because", friday, day))
        assertTrue(NuvioCConciergeRows124.stands(NuvioCConciergeRows124.ON_THIS_DAY, day, day))
        assertFalse(NuvioCConciergeRows124.stands(NuvioCConciergeRows124.ON_THIS_DAY, friday, day))
        assertFalse(NuvioCConciergeRows124.stands("ctx:sunday", LocalDate.of(2026, 12, 27), LocalDate.of(2026, 12, 29)))
        assertFalse(NuvioCConciergeRows124.stands("ctx:gone", friday, day))
    }

    @Test
    fun `two profiles draw differently`() {
        val liked = (1..30).map { Signal("movie:$it", "Film $it", false, 0.8, 8, 1_700_000_000_000L) }
        fun order(who: String) = NuvioCConciergeRows119.seedOrder(liked, emptyMap(), day, 1_800_000_000_000L, who).map { it.key }
        assertNotEquals(order("p1|"), order("p2|"))
        assertEquals(order("p1|"), order("p1|"))
    }

    private fun card(id: Int, role: Role? = null) = NuvioCConciergeCard(film(id), role, null, emptyList())
    private val none = NuvioCConciergeSide(emptyList(), emptyList())

    @Test
    fun `rows on screen keep their place while the page fills`() {
        val first = NuvioCConciergeSide((1..5).map { card(it, Role.SURE) }, listOf(NuvioCConciergeRow("because", "Because", (10..17).map { card(it) })))
        val before = NuvioCConciergeLines.page(first, none, 20, day, filling = true)
        assertEquals(listOf("today", "f_because"), before.map { it.key })
        val then = first.copy(rows = first.rows + NuvioCConciergeRow("short", "Short", (20..26).map { card(it) }))
        val after = NuvioCConciergeLines.steady(before, NuvioCConciergeLines.page(then, none, 20, day, filling = true))
        assertEquals(listOf("today", "f_because", "short"), after.map { it.key })
        val front = NuvioCConciergeLines.front(then, none, after, 20, day)
        assertTrue(NuvioCConciergeLines.steady(null, front, after, filling = true)!!.doors.isEmpty())
        assertEquals(front, NuvioCConciergeLines.steady(null, front, after, filling = false))
    }
}
