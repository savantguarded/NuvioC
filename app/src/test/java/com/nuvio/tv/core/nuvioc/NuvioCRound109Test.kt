package com.nuvio.tv.core.nuvioc

import com.nuvio.tv.core.nuvioc.NuvioCConciergeEngine.Adventure
import com.nuvio.tv.core.nuvioc.NuvioCConciergeEngine.Evidence
import com.nuvio.tv.core.nuvioc.NuvioCConciergeEngine.Fact
import com.nuvio.tv.core.nuvioc.NuvioCConciergeEngine.Kind
import com.nuvio.tv.core.nuvioc.NuvioCConciergeEngine.Named
import com.nuvio.tv.core.nuvioc.NuvioCConciergeEngine.Pool
import com.nuvio.tv.core.nuvioc.NuvioCConciergeEngine.Role
import com.nuvio.tv.core.nuvioc.NuvioCConciergeEngine.Signal
import com.nuvio.tv.core.nuvioc.NuvioCConciergeEngine.Steer
import com.nuvio.tv.data.nuvioc.NuvioCConciergePrefs
import com.nuvio.tv.ui.components.NuvioCSidebarOrder109
import java.time.LocalDate
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** [fork] Nuvio C round 109: Concierge's choices, words and saved settings, and the sidebar order. */
class NuvioCRound109Test {
    private val day = LocalDate.of(2026, 12, 23)

    private fun film(id: Int, vote: Double = 7.5, votes: Int = 5_000, genres: List<String> = listOf("Drama"), maker: Int = 1_000 + id, year: Int = 2010, home: String? = null, runtime: Int = 120) =
        Fact(tmdb = id, show = false, name = "Film $id", year = year, genres = genres, makers = listOf(Named(maker, "Maker $maker")), runtime = runtime, vote = vote, votes = votes, homeAt = home)

    private fun signal(id: Int, z: Double, score: Int? = null, maker: Int = 5_000 + id) =
        Signal(key = "movie:$id", name = "Seen $id", show = false, z = z, score = score, at = id.toLong(), genres = listOf("Drama"), makers = listOf(Named(maker, "Maker $maker")))

    private fun pool(adventure: Adventure = Adventure.BALANCED): Pool {
        val facts = (1..20).map { film(it, vote = 7.0 + it / 20.0) } +
            film(40, vote = 7.6, votes = 200) + film(41, vote = 7.4, votes = 300) +
            film(50, vote = 8.2, genres = listOf("Music")) + film(60, year = 2026, home = "2026-12-01") + film(70)
        val scored = NuvioCConciergeEngine.score(facts, listOf(signal(900, 1.0, 9), signal(901, -1.0, 4)), emptyMap(), 2)
            // round 140: a wildcard shares something with a title you liked
            .map { if (it.fact.tmdb == 50) it.copy(score = -1.0, evidence = listOf(Evidence(Kind.AUDIENCE, "Seen 900", 9))) else it }
        return Pool(scored, saved = setOf("movie:70"), usual = setOf("drama"), today = day, adventure = adventure)
    }

    @Test
    fun `five different films with one job each`() {
        val five = NuvioCConciergeEngine.five(pool(), emptySet(), emptySet())
        assertEquals(5, five.size)
        assertEquals(5, five.map { it.key }.toSet().size)
        assertEquals(listOf(Role.SURE, Role.DEEP, Role.WILD, Role.NEW, Role.SAVED), five.map { it.role })
        assertEquals("movie:50", five[2].key)
        assertEquals("movie:60", five[3].key)
        assertEquals("movie:70", five[4].key)
    }

    @Test
    fun `safe leaves the little known one out`() {
        val five = NuvioCConciergeEngine.five(pool(Adventure.SAFE), emptySet(), emptySet())
        assertFalse(five.any { it.role == Role.DEEP })
        assertEquals(5, five.size)
    }

    @Test
    fun `a later set never repeats and resting titles stay away`() {
        val first = NuvioCConciergeEngine.five(pool(), emptySet(), emptySet()).map { it.key }.toSet()
        val second = NuvioCConciergeEngine.five(pool(), emptySet(), first).map { it.key }
        assertTrue(second.none { it in first })
        assertTrue(NuvioCConciergeEngine.five(pool(), first, emptySet()).none { it.key in first })
    }

    @Test
    fun `no two picks share a director while there is a choice`() {
        val facts = (1..6).map { film(it, vote = 8.5, maker = 7) } + (10..20).map { film(it, vote = 7.0) }
        val scored = NuvioCConciergeEngine.score(facts, listOf(signal(900, 1.0, 9, maker = 7)), emptyMap(), 1)
        val five = NuvioCConciergeEngine.five(Pool(scored, emptySet(), emptySet(), day), emptySet(), emptySet())
        assertEquals(1, five.count { p -> facts.first { it.key == p.key }.makers.first().id == 7 })
    }

    @Test
    fun `the director of a loved film is found and named`() {
        val scored = NuvioCConciergeEngine.score(listOf(film(1, maker = 7), film(2)), listOf(signal(900, 1.2, 9, maker = 7)), emptyMap(), 1)
        val e = scored.first { it.fact.tmdb == 1 }.evidence.first()
        assertEquals(Kind.MAKER, e.kind)
        assertEquals("From the director of Seen 900, your 9", NuvioCConciergeEngine.reason(Role.SURE, film(1), e))
    }

    @Test
    fun `an unwatched favourite never shows as disliked`() {
        assertEquals(NuvioCConciergeEngine.DROPPED_Z, NuvioCConciergeEngine.unratedZ(true, 2, 20, 61, false, false), 0.0)
        assertTrue(NuvioCConciergeEngine.unratedZ(true, 2, 20, 30, false, false) > 0)
        assertTrue(NuvioCConciergeEngine.unratedZ(true, 3, 20, 400, false, false) > 0)
        assertTrue(NuvioCConciergeEngine.unratedZ(true, 2, 2, 400, false, false) > 0) // a finished two-parter
        assertEquals(NuvioCConciergeEngine.BULK_Z, NuvioCConciergeEngine.unratedZ(false, 0, null, 0, true, false), 0.0)
    }

    @Test
    fun `a score counts against your own average`() {
        val high = listOf(9, 9, 8, 9, 8, 9, 9, 8)
        assertTrue(NuvioCConciergeEngine.zOf(6, high) < 0)
        assertTrue(NuvioCConciergeEngine.zOf(9, listOf(5, 6, 5, 6, 7, 5)) > NuvioCConciergeEngine.zOf(9, high))
        assertTrue(NuvioCConciergeEngine.zOf(9, listOf(9, 9, 9)) > 0)
    }

    @Test
    fun `moods`() {
        assertTrue(NuvioCConciergeEngine.passes(film(1, runtime = 90), setOf(Steer.SHORTER), 2026))
        assertFalse(NuvioCConciergeEngine.passes(film(1, runtime = 130), setOf(Steer.SHORTER), 2026))
        assertTrue(NuvioCConciergeEngine.passes(film(1, genres = listOf("Comedy")), setOf(Steer.LIGHTER), 2026))
        assertTrue(NuvioCConciergeEngine.passes(film(1, genres = listOf("Crime"), year = 1995), setOf(Steer.DARKER, Steer.OLDER), 2026))
    }

    @Test
    fun `new at home means the last ninety days`() {
        assertTrue(NuvioCConciergeEngine.isNew(film(1, home = "2026-12-01"), day))
        assertFalse(NuvioCConciergeEngine.isNew(film(1, home = "2026-12-30"), day))
        assertFalse(NuvioCConciergeEngine.isOut(film(1, home = "2026-12-30"), day))
        assertFalse(NuvioCConciergeEngine.isNew(film(1, home = "2026-01-01"), day))
        assertFalse(NuvioCConciergeEngine.isNew(film(1), day))
        assertTrue(NuvioCConciergeEngine.isOut(film(1), day))
    }

    @Test
    fun `the day turns over at five in the morning`() {
        val lagos = ZoneId.of("Africa/Lagos")
        val at = { h: Int -> day.atTime(h, 30).atZone(lagos).toInstant().toEpochMilli() }
        assertEquals(day.minusDays(1), NuvioCConciergeEngine.dayOf(at(4), lagos))
        assertEquals(day, NuvioCConciergeEngine.dayOf(at(5), lagos))
        assertEquals(NuvioCConciergeEngine.dayPush("movie:1", day), NuvioCConciergeEngine.dayPush("movie:1", day), 0.0)
    }

    @Test
    fun `row name and sentences`() {
        assertEquals("Handpicked for Charles", NuvioCConciergeEngine.barName("Charles"))
        assertEquals("Handpicked for you", NuvioCConciergeEngine.barName("Profile 2"))
        assertEquals("Handpicked for you", NuvioCConciergeEngine.barName(null))
        val e = Evidence(Kind.MAKER, "Prisoners", 8)
        Role.entries.forEach { r ->
            (-3..3).forEach { seed ->
                listOf(e, null, Evidence(Kind.CAST, "Heat", 9, "Al Pacino"), Evidence(Kind.CLOSE, "Heat", null)).forEach { ev ->
                    val s = NuvioCConciergeEngine.sentence(r, film(1), ev, seed)
                    assertTrue(s, s.endsWith(".") && !s.contains("null") && !s.contains("\u2014"))
                }
            }
        }
        assertTrue((0..2).all { "an 8" in NuvioCConciergeEngine.sentence(Role.SURE, film(1), e, it) })
    }

    @Test
    fun `the check needs twenty ratings`() {
        val few = (1..10).map { signal(it, 0.5, 8) to film(it) }
        assertNull(NuvioCConciergeEngine.report(few, emptyList(), emptyMap()))
        val many = (1..40).map { i -> signal(i, if (i % 2 == 0) 1.0 else -1.0, if (i % 2 == 0) 9 else 4) to film(i, vote = if (i % 2 == 0) 8.4 else 5.2) }
        val r = NuvioCConciergeEngine.report(many, emptyList(), emptyMap())
        assertNotNull(r)
        assertTrue(r!!.loved > r.luck)
        assertTrue(r.loved in 0.0..10.0 && r.disliked in 0.0..10.0)
    }

    @Test
    fun `themes last long and fit the side`() {
        assertEquals(NuvioCConciergeThemes.ALL.size, NuvioCConciergeThemes.ALL.map { it.id }.toSet().size)
        val shown = LinkedHashSet<String>()
        repeat(20) { i ->
            val t = NuvioCConciergeThemes.ofDay(day.plusDays(i.toLong()), false, listOf("drama", "thriller"), shown)
            assertNotNull(t)
            assertTrue(t!!.films && shown.add(t.id))
        }
        assertNotNull(NuvioCConciergeThemes.season(LocalDate.of(2026, 12, 23)))
    }

    @Test
    fun `settings survive the trip through sync`() {
        assertEquals(setOf("horror", "sci-fi"), NuvioCConciergePrefs.decodeGenres(NuvioCConciergePrefs.encodeGenres(setOf("Sci-fi", "Horror"))))
        assertEquals(emptySet<String>(), NuvioCConciergePrefs.decodeGenres(null))
        assertEquals(Adventure.BALANCED, NuvioCConciergePrefs.adventureOf("nonsense"))
        assertEquals(Adventure.BOLD, NuvioCConciergePrefs.adventureOf("BOLD"))
    }

    @Test
    fun `sidebar order`() {
        val mixed = listOf("home", "search", "library", "activity", "calendar", "explore", "taste", "concierge", "settings")
        assertEquals(listOf("home", "search", "concierge", "explore", "library", "calendar", "activity", "taste", "settings"), NuvioCSidebarOrder109.sort(mixed) { it })
        assertNull(NuvioCSidebarOrder109.rowHeight(7))
        assertEquals(40, NuvioCSidebarOrder109.rowHeight(8))
        assertEquals(38, NuvioCSidebarOrder109.rowHeight(9))
    }
}
