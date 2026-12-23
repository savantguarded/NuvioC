package com.nuvio.tv.data.nuvioc

// [fork] Nuvio C round 110: the order of the Concierge page. Films for you today and Shows for you today first (wide
// cards), then rows of posters: moods, which films and shows share, and the rows made for each side in turn. Pure, so it
// can be tested.

import com.nuvio.tv.core.nuvioc.NuvioCConciergeEngine

/** One row of the page. [wide] = today's picks with their reasons; the others are posters. */
data class NuvioCConciergeLine(val key: String, val title: String, val cards: List<NuvioCConciergeCard>, val wide: Boolean = false, val rate: Boolean = false)

object NuvioCConciergeLines {
    const val FILMS = "films"
    const val SHOWS = "shows"
    private val FIRST = listOf("gems", "short", "light")
    private val LAST = listOf("dark", "odd", "old", "new", "best")
    private const val SHARED_MIN = 5
    private const val SHARED_MAX = 20
    private const val LATE_MINUTES = 110

    /** [hour] = 0..23 on the TV's clock: late in the evening, films that end sooner stand first. */
    fun of(films: NuvioCConciergeSide, shows: NuvioCConciergeSide, hour: Int): List<NuvioCConciergeLine> {
        val late = NuvioCConciergeEngine.isLate(hour)
        val out = ArrayList<NuvioCConciergeLine>()
        val todayFilms = (films.five + films.more).distinctBy { it.fact.key }
        if (todayFilms.isNotEmpty()) out += NuvioCConciergeLine(FILMS, "Films for you today", if (late) shortFirst(todayFilms) else todayFilms, wide = true)
        val todayShows = (shows.five + shows.more).distinctBy { it.fact.key }
        if (todayShows.isNotEmpty()) out += NuvioCConciergeLine(SHOWS, "Shows for you today", todayShows, wide = true)

        fun shared(id: String): NuvioCConciergeLine? {
            val f = films.rows.firstOrNull { it.id == id }
            val s = shows.rows.firstOrNull { it.id == id }
            val cards = inTurn(f?.cards.orEmpty(), s?.cards.orEmpty()).take(SHARED_MAX)
            return if (cards.size < SHARED_MIN) null else NuvioCConciergeLine(id, (f ?: s)!!.title, cards)
        }
        fun own(side: NuvioCConciergeSide, mark: String) = side.rows.filter { it.id !in FIRST && it.id !in LAST }
            .map { NuvioCConciergeLine("${mark}_${it.id}", it.title, it.cards, rate = it.rate) }

        val f = own(films, "f")
        val s = own(shows, "s")
        // watched a lot, rated little: asked early, it makes every other row better
        (f + s).firstOrNull { it.rate }?.let { out += it }
        FIRST.sortedBy { if (late && it == "short") 0 else 1 }.mapNotNullTo(out, ::shared)
        val asked = out.filter { it.rate }.map { it.key }.toSet()
        out += inTurn(f, s).filter { it.key !in asked }
        LAST.mapNotNullTo(out, ::shared)
        return out
    }

    private fun shortFirst(l: List<NuvioCConciergeCard>) = l.partition { (it.fact.runtime ?: Int.MAX_VALUE) in 1..LATE_MINUTES }.let { it.first + it.second }

    /** One of [a], one of [b], and so on; what is left of the longer one at the end. */
    private fun <T> inTurn(a: List<T>, b: List<T>): List<T> = buildList {
        for (i in 0 until maxOf(a.size, b.size)) { a.getOrNull(i)?.let(::add); b.getOrNull(i)?.let(::add) }
    }
}
