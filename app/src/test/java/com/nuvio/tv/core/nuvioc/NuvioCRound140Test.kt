package com.nuvio.tv.core.nuvioc

import com.nuvio.tv.core.cloud.NuvioCCloudNames140
import com.nuvio.tv.core.nuvioc.NuvioCConcierge140.Seen
import com.nuvio.tv.core.nuvioc.NuvioCConciergeEngine.Evidence
import com.nuvio.tv.core.nuvioc.NuvioCConciergeEngine.Fact
import com.nuvio.tv.core.nuvioc.NuvioCConciergeEngine.Kind
import com.nuvio.tv.core.nuvioc.NuvioCConciergeEngine.Named
import com.nuvio.tv.core.nuvioc.NuvioCConciergeEngine.Role
import com.nuvio.tv.core.nuvioc.NuvioCConciergeEngine.Signal
import com.nuvio.tv.core.nuvioc.NuvioCRound113Rules.Ep
import com.nuvio.tv.data.nuvioc.NuvioCConciergeCard
import com.nuvio.tv.data.nuvioc.NuvioCConciergeLines
import com.nuvio.tv.data.nuvioc.NuvioCConciergeRow
import com.nuvio.tv.data.nuvioc.NuvioCConciergeSide
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class NuvioCRound140Test {
    private val day = LocalDate.of(2027, 1, 5)
    private val dayMs = 86_400_000L

    // ---- subtitles ----

    @Test
    fun `the first subtitle add-on is taken the moment it answers`() {
        val order = listOf("First", "Second", "Third")
        assertTrue(NuvioCRound131Rules.mayTake("First", order, loading = true, waitedMs = 600, answered = emptySet()))
        // the second waits for the first, but not once that one has answered without anything
        assertFalse(NuvioCRound131Rules.mayTake("Second", order, loading = true, waitedMs = 600, answered = emptySet()))
        assertTrue(NuvioCRound131Rules.mayTake("Second", order, loading = true, waitedMs = 600, answered = setOf("First")))
        assertFalse(NuvioCRound131Rules.mayTake("Third", order, loading = true, waitedMs = 600, answered = setOf("First")))
        // and never for longer than three seconds
        assertTrue(NuvioCRound131Rules.mayTake("Third", order, loading = true, waitedMs = NuvioCRound131Rules.FIRST_ADDON_WAIT_MS, answered = emptySet()))
    }

    // ---- cloud library ----

    @Test
    fun `a film in the cloud library has no season`() {
        assertEquals(null, NuvioCCloudNames140.marks("Dune.Part.Two.2024.2160p.UHD.BluRay.x265.mkv"))
        assertEquals(3 to 7, NuvioCCloudNames140.marks("Some.Show.S03E07.1080p.WEB-DL.mkv"))
        assertEquals(1 to 2, NuvioCCloudNames140.marks("Some Show 1x02.mkv"))
    }

    // ---- specials ----

    @Test
    fun `specials go unless a show has nothing else or one is playing`() {
        assertEquals(listOf(1, 2), NuvioCRound140Rules.seasons(listOf(0, 1, 2), specials = false))
        assertEquals(listOf(0, 1, 2), NuvioCRound140Rules.seasons(listOf(0, 1, 2), specials = true))
        assertEquals(listOf(0), NuvioCRound140Rules.seasons(listOf(0), specials = false))
        assertEquals(listOf(0, 1), NuvioCRound140Rules.seasons(listOf(0, 1), specials = false, now = 0))
    }

    // ---- finding an episode ----

    private val eps = listOf(Ep(0, 1, 1, "The Lighthouse"), Ep(1, 1, 2, "Storm"), Ep(2, 2, 1, "Caf\u00e9"), Ep(3, 0, 1, "Lighthouse special"))
    private val plots = listOf("A ship arrives.", "The lighthouse goes dark in 1950.", "Two keepers talk.", "Behind the scenes.")
    private fun f(q: String) = NuvioCRound140Rules.find(eps, q) { NuvioCRound113Rules.fold(it.name + " " + plots[it.index]) }.map { it.index }

    @Test
    fun `names come first, then plots`() {
        assertEquals(listOf(0, 3, 1), f("lighthouse"))
        assertEquals(listOf(2), f("keepers"))
        assertEquals(listOf(2), f("cafe talk"))
        assertEquals(listOf(2), f("s2e1"))
        assertEquals(listOf(0, 2), f("1"))
        assertTrue(f("nothing here").isEmpty() && f(" ").isEmpty())
    }

    // ---- Concierge ----

    private fun fact(id: Int, genres: List<String> = listOf("Crime"), lang: String = "en", words: List<Pair<Int, String>> = emptyList(), year: Int = 2001) =
        Fact(id, false, "Film $id", genres = genres, lang = lang, keywords = words.map { it.first }, subjects = words.map { it.second }, year = year, vote = 7.5, votes = 2000)
    private fun liked(id: Int, z: Double, at: Long, score: Int? = 9, words: List<Int> = emptyList()) = Signal("movie:$id", "Film $id", false, z, score, at, keywords = words)

    @Test
    fun `recent favourites count a little more and old ones never less`() {
        val now = 2_000 * dayMs
        assertEquals(1.25, NuvioCConcierge140.recent(liked(1, 1.0, now - 30 * dayMs), now).z, 1e-9)
        assertEquals(1.0, NuvioCConcierge140.recent(liked(1, 1.0, now - 900 * dayMs), now).z, 1e-9)
        // what you didn't like stays as it was
        assertEquals(-1.0, NuvioCConcierge140.recent(liked(1, -1.0, now, 3), now).z, 1e-9)
        val seeds = NuvioCConcierge140.seedOrder(listOf(liked(1, 1.5, now - 900 * dayMs), liked(2, 0.9, now - 10 * dayMs)), emptyMap(), day, now, "")
        assertEquals("movie:2", seeds.first().key)
        assertEquals(2, seeds.size)
    }

    @Test
    fun `anime only for who watches it, and about as often`() {
        assertEquals(0.0, NuvioCConcierge140.animeShare(50, 1), 0.0)
        assertEquals(0, NuvioCConcierge140.animeIn(0.0, 20, 0.0))
        assertEquals(2, NuvioCConcierge140.animeIn(NuvioCConcierge140.animeShare(50, 5), 20, 0.5))
        assertEquals(1, NuvioCConcierge140.animeIn(0.04, 20, 0.5))
        assertEquals(0, NuvioCConcierge140.animeIn(0.04, 20, 0.9))
        val anime = fact(2, listOf("Animation"), "ja")
        assertTrue(NuvioCConcierge140.isAnime(anime))
        assertFalse(NuvioCConcierge140.isAnime(fact(3, listOf("Animation"), "en")))
        assertEquals(listOf(1, 3), NuvioCConcierge140.thin(listOf(fact(1), anime, fact(3)), 0) { it }.map { it.tmdb })
    }

    @Test
    fun `what was shown rests, longer each time`() {
        val once = NuvioCConcierge140.mark(emptyMap(), listOf("a"), day)
        assertEquals(once, NuvioCConcierge140.mark(once, listOf("a"), day))
        assertFalse(NuvioCConcierge140.rests(once["a"], day))
        assertTrue(NuvioCConcierge140.rests(once["a"], day.plusDays(29)))
        assertFalse(NuvioCConcierge140.rests(once["a"], day.plusDays(30)))
        val twice = NuvioCConcierge140.mark(once, listOf("a"), day.plusDays(30))
        assertTrue(NuvioCConcierge140.rests(twice["a"], day.plusDays(89)))
        assertFalse(NuvioCConcierge140.rests(twice["a"], day.plusDays(90)))
        assertTrue(NuvioCConcierge140.rests(Seen(day.toString(), 9), day.plusDays(119)))
        assertFalse(NuvioCConcierge140.rests(Seen(day.toString(), 9), day.plusDays(120)))
        assertTrue(NuvioCConcierge140.tidy(twice, day.plusDays(400)).isEmpty())
    }

    @Test
    fun `a reason names two links`() {
        val maker = Evidence(Kind.MAKER, "Heat", 9, "Michael Mann")
        val subject = Evidence(Kind.SUBJECT, "The Town", 8, "heist")
        assertEquals("From the director of Heat, your 9. Shares a subject with The Town: heist", NuvioCConcierge140.reason(Role.SURE, fact(1), listOf(maker, subject)))
        assertEquals("From the director of Heat, your 9", NuvioCConcierge140.reason(Role.SURE, fact(1), listOf(maker)))
        assertEquals("Not your usual. From the director of Heat, your 9", NuvioCConcierge140.reason(Role.WILD, fact(1), listOf(maker, subject)))
        assertFalse(NuvioCConcierge140.sayable("based on novel or book") || NuvioCConcierge140.sayable("intense") || NuvioCConcierge140.sayable("woman director"))
        assertTrue(NuvioCConcierge140.sayable("small town"))
    }

    @Test
    fun `the best scores show what they share`() {
        val heist = listOf(10 to "heist")
        val rated = (1..10).map { liked(it, 1.2, 0) to fact(it, words = if (it <= 5) heist else emptyList(), year = 1960 + it * 6) } +
            (11..30).map { liked(it, 0.1, 0, 7) to fact(it, listOf("Comedy"), year = 2015) }
        val p = NuvioCConcierge140.patterns(rated)
        assertEquals("What your best scores share: heist", p.first().title)
        assertEquals("As in Film 1, Film 2 and Film 3", p.first().note)
        assertTrue(NuvioCConcierge140.turn(p, mapOf(NuvioCConcierge140.PATTERN + p.first().key to day.minusDays(3).toString()), day).none { it.key == p.first().key })
        // too few high scores say nothing
        assertTrue(NuvioCConcierge140.patterns(rated.take(5)).isEmpty())
    }

    @Test
    fun `a wildcard needs a link, and only the first set has one`() {
        val scored = (1..40).map { i -> NuvioCConciergeEngine.Scored(fact(i, if (i % 2 == 0) listOf("Western") else listOf("Crime")), 2.0 - i * 0.01, if (i % 4 == 0 || i % 2 == 1) listOf(Evidence(Kind.AUDIENCE, "Heat", 9)) else emptyList()) }
        val pool = NuvioCConciergeEngine.Pool(scored, emptySet(), setOf("crime"), day)
        val wild = NuvioCConciergeEngine.five(pool, emptySet(), emptySet()).first { it.role == Role.WILD }
        assertEquals(0, wild.key.substringAfter(':').toInt() % 4)
        assertTrue(NuvioCConciergeEngine.five(pool, emptySet(), emptySet(), wild = false).none { it.role == Role.WILD })
    }

    @Test
    fun `the page starts with the top picks and ends with titles to rate`() {
        fun cards(from: Int, n: Int) = (from until from + n).map { NuvioCConciergeCard(fact(it), Role.NEXT, null, emptyList()) }
        fun side(at: Int) = NuvioCConciergeSide(
            cards(at, 5), listOf(NuvioCConciergeRow("rate", "Rate", cards(at + 10, 5), rate = true), NuvioCConciergeRow("because", "Because", cards(at + 20, 6)),
                NuvioCConciergeRow("because_b", "Because", cards(at + 30, 6)), NuvioCConciergeRow("blind", "Blind spots", cards(at + 40, 6), note = "Praised")), cards(at + 50, 15))
        val page = NuvioCConciergeLines.page(side(100), side(300), 14, day, filling = true)
        assertEquals("top", page.first().key)
        assertEquals(listOf(300, 101, 301, 102, 302, 103, 303, 104, 304), page.first().cards.map { it.fact.tmdb })
        assertEquals(listOf("f_because", "s_because", "also", "f_because_b", "s_because_b"), page.map { it.key }.drop(1).take(5))
        assertTrue(page.last().rate && page.dropLast(2).none { it.rate })
        assertEquals("Praised", page.first { it.id == "blind" }.why)
        // rows that arrive later don't push the rating row up
        assertTrue(NuvioCConciergeLines.steady(page.filter { it.rate || it.key == "top" }, page).last().rate)
    }

    @Test
    fun `another page every day`() {
        val pages = (0L..8L).map { NuvioCConcierge140.page(day.plusDays(it), 1, 8) }
        assertTrue(pages.zipWithNext().all { (a, b) -> a != b } && pages.toSet().size == 8 && pages.all { it in 1..8 })
        assertEquals(listOf(3, 6), listOf(NuvioCConcierge140.looked(0, 20), NuvioCConcierge140.looked(5, 6)))
    }

    @Test
    fun `people and crew still make a link`() {
        val seen = Signal("movie:900", "Heat", false, 1.0, 9, 0, makers = listOf(Named(1, "Mann")))
        val scored = NuvioCConciergeEngine.score(listOf(fact(1).copy(makers = listOf(Named(1, "Mann"))), fact(2)), listOf(seen), emptyMap(), 1)
        assertEquals(Kind.MAKER, scored.first { it.fact.tmdb == 1 }.evidence.first().kind)
    }
}
