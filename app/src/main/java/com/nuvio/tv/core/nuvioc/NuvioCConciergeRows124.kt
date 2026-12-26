package com.nuvio.tv.core.nuvioc

import com.nuvio.tv.core.nuvioc.NuvioCConciergeEngine.Fact
import com.nuvio.tv.core.nuvioc.NuvioCConciergeEngine.Signal
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale

/**
 * [fork] Nuvio C round 124 CONCIERGE_ROWS_124: how a Concierge row is put together (quiet titles, famous ones, film series),
 * and three more rows: On this day, Watch it again, From the people behind. Pure, tested.
 */
object NuvioCConciergeRows124 {
    const val ON_THIS_DAY = "otd"
    const val AGAIN = "again"
    const val BEHIND = "behind"

    // ---- what never gets in ----

    private const val SHORT_FILM = 40

    /** A short film, or one whose length nobody filled in (mostly shorts too). Shows are never short in this sense. */
    fun isShort(f: Fact): Boolean = !f.show && (f.runtime ?: 0) < SHORT_FILM

    /** Genres that say who or what a title is for. A row built on a title without one of them doesn't take a title with it. */
    private val APART = setOf("animation", "documentary", "family", "kids", "reality", "talk", "news", "soap", "music")
    fun offTopic(seed: Fact, f: Fact): Boolean {
        val own = seed.genres.map { it.lowercase() }
        return f.genres.any { g -> g.lowercase() in APART && g.lowercase() !in own }
    }

    // ---- the order inside a row ----

    private const val QUIET_EVERY = 3
    private const val FAMOUS_EVERY = 4
    private const val OF_A_SET = 2

    fun isFamous(f: Fact): Boolean = f.votes > if (f.show) 4_000 else 15_000

    /**
     * [list] in its own order, except: every third place goes to the next little-known title, a title everyone knows takes at
     * most one place in four, and of one film series only two get in ([ownSet], the row's own, as many as it likes). When only
     * famous ones are left they follow at the end, so a row never gets shorter than it has to.
     */
    fun shaped(list: List<Fact>, ownSet: Int? = null): List<Fact> {
        val sets = HashMap<Int, Int>()
        val rest = list.filterTo(ArrayList()) { f -> f.setId == null || f.setId == ownSet || (sets.merge(f.setId, 1, Int::plus) ?: 1) <= OF_A_SET }
        val out = ArrayList<Fact>(rest.size)
        var famous = 0
        while (rest.isNotEmpty()) {
            val quiet = if (out.size % QUIET_EVERY == QUIET_EVERY - 1) rest.indexOfFirst(NuvioCConciergeEngine::isGem) else -1
            val full = famous >= out.size / FAMOUS_EVERY + 1
            val at = if (quiet >= 0) quiet else if (full) rest.indexOfFirst { !isFamous(it) }.coerceAtLeast(0) else 0
            val f = rest.removeAt(at)
            if (isFamous(f)) famous++
            out += f
        }
        return out
    }

    // ---- On this day ----

    private const val FIRST_YEAR = 1960

    /** The years since 1960 in which the date fell on a Wednesday or a Friday, when films open: about 19 questions, not 66. Christmas Day is one every year. */
    fun years(day: LocalDate): List<Int> = (FIRST_YEAR until day.year).filter { y ->
        (day.monthValue == 12 && day.dayOfMonth == 25) || anniversary(day, y).dayOfWeek.let { it == DayOfWeek.WEDNESDAY || it == DayOfWeek.FRIDAY }
    }

    /** [day] in [year]; the 29th of February becomes the 28th. */
    fun anniversary(day: LocalDate, year: Int): LocalDate = day.withYear(year)

    fun onThisDay(day: LocalDate): String = "${day.dayOfMonth} ${day.month.getDisplayName(TextStyle.FULL, Locale.ENGLISH)}".let { d ->
        listOf("On this day, $d", "Opened on $d", "$d through the years")[day.toEpochDay().mod(3L).toInt()]
    }

    // ---- Watch it again ----

    private const val DAY_MS = 86_400_000L
    private const val LONG_AGO = 180
    private const val WHILE_AGO = 60
    private const val ENOUGH = 12

    /**
     * Titles worth a second time: nothing you rated under 5, no show you gave up, and not seen for half a year (two months
     * when that leaves too few). [chance] mixes them differently every day.
     */
    fun again(signals: List<Signal>, now: Long, chance: (String) -> Double): List<Signal> {
        val good = signals.filter { s -> (s.score ?: 10) >= 5 && s.at > 0 && if (s.show) s.z >= NuvioCConciergeEngine.FINISHED_Z else s.z > NuvioCConciergeEngine.BULK_Z }
        fun older(days: Int) = good.filter { now - it.at >= days * DAY_MS }
        return older(LONG_AGO).takeIf { it.size >= ENOUGH }.let { it ?: older(WHILE_AGO) }.sortedByDescending { it.z.coerceAtMost(1.5) * 0.4 + chance("again|" + it.key) * 3 }
    }

    // ---- a page made ahead ----

    /** Whether row [id], made for [made], still stands on [day]: weekdays, seasons and dates don't wait. */
    fun stands(id: String, made: LocalDate, day: LocalDate): Boolean = when {
        id == ON_THIS_DAY -> made == day
        !id.startsWith(NuvioCConciergeRows119.PREFIX) || made == day -> true
        else -> NuvioCConciergeRows119.spec(id)?.let { NuvioCConciergeRows119.fits(it, day, rain = false) } == true
    }
}
