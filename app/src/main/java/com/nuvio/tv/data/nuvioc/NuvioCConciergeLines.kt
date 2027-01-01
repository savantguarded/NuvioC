package com.nuvio.tv.data.nuvioc

// [fork] Nuvio C round 110: the order of the Concierge page. Films for you today and Shows for you today first (wide
// cards), then rows of posters: moods, which films and shows share, and the rows made for each side in turn. Pure, so it
// can be tested.

import com.nuvio.tv.core.nuvioc.NuvioCConciergeEngine
import com.nuvio.tv.NuvioCFeatures
import com.nuvio.tv.core.nuvioc.NuvioCConciergeRows119
import com.nuvio.tv.core.nuvioc.NuvioCConciergeRows124
import com.nuvio.tv.core.nuvioc.NuvioCConciergeWords112
import java.time.LocalDate

/** One row of the page. [wide] = today's picks with their reasons; the others are posters. */
data class NuvioCConciergeLine(val key: String, val title: String, val cards: List<NuvioCConciergeCard>, val wide: Boolean = false, val rate: Boolean = false, val id: String = key, /** Round 112: why the row is there, beside its name. */ val why: String = "")

/** Round 112: a way in: its words, a picture and the row it leads to. */
data class NuvioCConciergeDoor(val line: String, val title: String, val text: String, val card: NuvioCConciergeCard)
/** Round 112: what stands at the top of the page. */
data class NuvioCConciergeFront(val lead: NuvioCConciergeCard, val sentence: String, val doors: List<NuvioCConciergeDoor>)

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

    // ---- round 112: one pick, four ways in, and landscape rows with films and shows mixed ----

    private val MIXED = listOf("gems", "short", "light", "left", "makers", "sets", "mini", "new", "dark", "odd", "old", "best")
    private const val MIXED_MIN = 5
    private const val DOORS = 4
    private const val EVENING = 19

    /** The rows under the front page. */
    fun page(films: NuvioCConciergeSide, shows: NuvioCConciergeSide, hour: Int, day: LocalDate, /** Round 124: more rows are coming. */ filling: Boolean = false): List<NuvioCConciergeLine> {
        val late = NuvioCConciergeEngine.isLate(hour)
        val lead = lead(films, shows, hour)?.fact?.key
        val out = ArrayList<NuvioCConciergeLine>()
        fun line(id: String, key: String, title: String?, cards: List<NuvioCConciergeCard>, rate: Boolean = false, note: String = "") {
            if (cards.isNotEmpty()) out += NuvioCConciergeLine(key, NuvioCConciergeWords112.title(id, day, hour) ?: title.orEmpty(), cards, rate = rate, id = id, why = note.ifEmpty { NuvioCConciergeWords112.why(id, day) })
        }
        val today = inTurn((films.five + films.more).distinctBy { it.fact.key }, (shows.five + shows.more).distinctBy { it.fact.key }).filter { it.fact.key != lead }
        val rest = LinkedHashMap<String, NuvioCConciergeLine>()
        fun mixed(id: String) {
            val cards = inTurn(films.rows.firstOrNull { it.id == id }?.cards.orEmpty(), shows.rows.firstOrNull { it.id == id }?.cards.orEmpty()).distinctBy { it.fact.key }.take(SHARED_MAX)
            if (cards.size >= if (id == "left") 3 else MIXED_MIN) line(id, id, (films.rows + shows.rows).firstOrNull { it.id == id }?.title, cards)
        }
        fun own(id: String) = listOf("f" to films, "s" to shows).forEach { (mark, side) -> side.rows.filter { it.id == id }.forEach { r -> line(id, "${mark}_$id", r.title, r.cards, r.rate, r.note) } }
        // round 119: the day's subjects between the rows made for you; only the two moods of the day
        val subjects = (films.rows + shows.rows).map { it.id }.filter { it.startsWith(NuvioCConciergeRows119.PREFIX) }.distinct()
        if (subjects.isNotEmpty() || filling || (NuvioCFeatures.CONCIERGE_PAGE_140 && (films.rows + shows.rows).none { it.id == "season" || it.id == "theme" })) {
            fun kind(k: NuvioCConciergeRows119.Kind) = subjects.filter { NuvioCConciergeRows119.spec(it)?.kind == k }
            val rest = kind(NuvioCConciergeRows119.Kind.EVERGREEN)
            // round 124: a page made ahead may be used a day later than meant, so the moods are the ones it holds
            val held = NuvioCConciergeRows119.moods(day)
            val moods = if (!NuvioCFeatures.CONCIERGE_AHEAD_124) held else (films.rows + shows.rows).map { it.id }.distinct().filter { it in NuvioCConciergeRows119.ALL_MOODS && (it != "short" || it in held) }
            if (NuvioCFeatures.CONCIERGE_PAGE_140) {
                // round 140: the day's picks in a row of their own, in their own order; what was chosen after them stands further
                // down; the rows made for you between the day's subjects; titles to rate last
                line("top", "top", null, inTurn(films.five, shows.five).filter { it.fact.key != lead }.distinctBy { it.fact.key })
                kind(NuvioCConciergeRows119.Kind.SEASON).forEach(::mixed)
                if (hour >= EVENING || late) mixed("short")
                kind(NuvioCConciergeRows119.Kind.MOMENT).forEach(::mixed)
                own("because")
                val also = inTurn(films.more, shows.more).filter { it.fact.key != lead }.distinctBy { it.fact.key }
                line("also", "also", null, if (late) shortFirst(also) else also)
                own("pattern")
                own("because_b")
                moods.filter { m -> out.none { it.key == m } }.forEach(::mixed)
                own("blind")
                rest.take(1).forEach(::mixed)
                mixed(NuvioCConciergeRows124.ON_THIS_DAY)
                own(NuvioCConciergeRows124.BEHIND)
                rest.drop(1).forEach(::mixed)
                listOf("left", "makers", "sets", "mini").forEach(::mixed)
                own("mild")
                mixed(NuvioCConciergeRows124.AGAIN)
                own("rate")
                return out.distinctBy { it.key }
            }
            kind(NuvioCConciergeRows119.Kind.SEASON).forEach(::mixed)
            line("today", "today", null, if (late) shortFirst(today) else today)
            own("rate")
            if (hour >= EVENING || late) mixed("short")
            kind(NuvioCConciergeRows119.Kind.MOMENT).forEach(::mixed)
            mixed(NuvioCConciergeRows124.ON_THIS_DAY) // round 124
            own("because")
            rest.take(1).forEach(::mixed)
            moods.filter { m -> out.none { it.key == m } }.forEach(::mixed)
            rest.drop(1).forEach(::mixed)
            listOf("left", "makers", "sets", "mini").forEach(::mixed)
            own(NuvioCConciergeRows124.BEHIND) // round 124
            own("mild")
            mixed(NuvioCConciergeRows124.AGAIN) // round 124
            return out.distinctBy { it.key }
        }
        own("season")
        line("today", "today", null, if (late) shortFirst(today) else today)
        own("rate")
        if (late) mixed("short")
        own("because")
        for (id in MIXED) if (out.none { it.key == id }) { mixed(id); if (id == "light") own("theme"); if (id == "makers") own("mild") }
        // anything a later round adds still finds its place, at the end
        val known = MIXED.toSet() + setOf("season", "rate", "because", "theme", "mild")
        listOf("f" to films, "s" to shows).forEach { (mark, side) -> side.rows.filter { it.id !in known }.forEach { r -> line(r.id, "${mark}_${r.id}", r.title, r.cards, r.rate) } }
        out.forEach { rest.putIfAbsent(it.key, it) }
        return rest.values.toList()
    }

    /** The one on the left: today's first film; late in the evening the first that still ends in time. */
    fun lead(films: NuvioCConciergeSide, shows: NuvioCConciergeSide, hour: Int): NuvioCConciergeCard? {
        val five = films.five.ifEmpty { shows.five }
        return if (NuvioCConciergeEngine.isLate(hour)) shortFirst(five).firstOrNull() else five.firstOrNull()
    }

    /** Four rows worth a door of their own, the ones that fit the hour and the season first; no picture twice. */
    fun front(films: NuvioCConciergeSide, shows: NuvioCConciergeSide, lines: List<NuvioCConciergeLine>, hour: Int, day: LocalDate): NuvioCConciergeFront? {
        val lead = lead(films, shows, hour) ?: return null
        val evening = hour >= 19 || hour < 5
        val subjects = lines.map { it.id }.filter { it.startsWith(NuvioCConciergeRows119.PREFIX) }
        val order = buildList {
            if (evening) add("short")
            addAll(subjects.filter { NuvioCConciergeRows119.spec(it)?.kind == NuvioCConciergeRows119.Kind.SEASON })
            add("season"); add("left")
            // the others take turns, so the doors are not the same every day
            val others = listOf("odd", "gems", "light", "makers", "theme", "because", "pattern", "blind", "because_b", "otd", "behind", "again", "sets", "mini", "new", "dark", "best", "old", "short").let { l -> subjects.flatMapIndexed { i, s -> listOf(s) + l.drop(i * 3).take(3) } + l } // round 119: the day's subjects among them
            val from = (day.toEpochDay() * 3).mod(others.size.toLong()).toInt()
            addAll(others.drop(from) + others.take(from))
        }.distinct()
        val used = hashSetOf(lead.fact.key)
        val doors = ArrayList<NuvioCConciergeDoor>(DOORS)
        for (id in order) {
            if (doors.size == DOORS) break
            val l = lines.firstOrNull { it.id == id && !it.rate } ?: continue
            val c = l.cards.firstOrNull { it.fact.key !in used && it.fact.backdrop != null } ?: continue
            used += c.fact.key
            doors += NuvioCConciergeDoor(l.key, l.title, NuvioCConciergeWords112.door(id, day, hour, l.cards.size), c)
        }
        return NuvioCConciergeFront(lead, NuvioCConciergeWords112.sentence(lead.role ?: NuvioCConciergeEngine.Role.NEXT, lead.fact, lead.evidence.firstOrNull(), day, hour, lead.fact.tmdb), doors)
    }

    /** Round 124: while a page is being made, rows and titles already on screen keep their places and new ones follow them. */
    fun steady(shown: List<NuvioCConciergeLine>, now: List<NuvioCConciergeLine>): List<NuvioCConciergeLine> {
        if (shown.isEmpty()) return now
        val next = now.associateBy { it.key }
        val kept = shown.mapNotNull { s ->
            val n = next[s.key] ?: return@mapNotNull null
            val have = s.cards.map { it.fact.key }
            val cards = n.cards.associateBy { it.fact.key }
            n.copy(cards = have.mapNotNull { cards[it] } + n.cards.filter { it.fact.key !in have })
        }
        val placed = kept.map { it.key }.toSet()
        val all = kept + now.filter { it.key !in placed }
        return if (NuvioCFeatures.CONCIERGE_PAGE_140) all.partition { !it.rate }.let { it.first + it.second } else all // round 140: titles to rate stay last
    }

    /** Round 124: the same for the four doors: none until there are four, then those stay while their rows do. */
    fun steady(shown: NuvioCConciergeFront?, now: NuvioCConciergeFront?, lines: List<NuvioCConciergeLine>, filling: Boolean): NuvioCConciergeFront? {
        if (now == null) return null
        val same = shown != null && shown.doors.size == DOORS && shown.lead.fact.key == now.lead.fact.key && shown.doors.all { d -> lines.any { it.key == d.line } }
        return if (same) now.copy(doors = shown!!.doors) else if (filling && now.doors.size < DOORS) now.copy(doors = emptyList()) else now
    }

    private fun shortFirst(l: List<NuvioCConciergeCard>) = l.partition { (it.fact.runtime ?: Int.MAX_VALUE) in 1..LATE_MINUTES }.let { it.first + it.second }

    /** One of [a], one of [b], and so on; what is left of the longer one at the end. */
    private fun <T> inTurn(a: List<T>, b: List<T>): List<T> = buildList {
        for (i in 0 until maxOf(a.size, b.size)) { a.getOrNull(i)?.let(::add); b.getOrNull(i)?.let(::add) }
    }
}
