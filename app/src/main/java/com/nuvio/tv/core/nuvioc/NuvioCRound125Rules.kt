package com.nuvio.tv.core.nuvioc

/** [fork] Nuvio C round 125: the rules behind it. Pure, tested. */
object NuvioCRound125Rules {
    // ---- Episodes panel ----

    /** "43 min", "1 h 5 min", "2 h"; null when unknown or senseless. */
    fun length(minutes: Int?): String? = when {
        minutes == null || minutes <= 0 || minutes > 1_000 -> null
        minutes < 60 -> "$minutes min"
        minutes % 60 == 0 -> "${minutes / 60} h"
        else -> "${minutes / 60} h ${minutes % 60} min"
    }

    fun dateLine(date: String?, minutes: Int?): String? = listOfNotNull(date?.ifBlank { null }, length(minutes)).joinToString(" \u00B7 ").ifEmpty { null }

    // ---- Live TV, Sports: Live, Later, Finished ----

    /** One line of the page: a heading, or up to [ACROSS] games given by their first place in the whole list. */
    data class Line(val heading: String?, val count: Int, val first: Int, val size: Int)

    /** [states] are in order: "in", then those to come, then "post". */
    fun lines(states: List<String>, across: Int): List<Line> {
        val out = ArrayList<Line>()
        var i = 0
        while (i < states.size) {
            val part = NuvioCRound118Rules.turn(states[i])
            var end = i
            while (end < states.size && NuvioCRound118Rules.turn(states[end]) == part) end++
            out += Line(when (part) { 0 -> "Live"; 2 -> "Finished"; else -> "Later" }, end - i, i, 0)
            var at = i
            while (at < end) { val n = minOf(across, end - at); out += Line(null, 0, at, n); at += n }
            i = end
        }
        return out
    }

    /** How many games each row of games holds, headings left out: what the highlight needs to know. */
    fun rows(states: List<String>, across: Int): List<Int> = lines(states, across).filter { it.heading == null }.map { it.size }

    /** Row and place in it of game [index]. */
    fun place(rows: List<Int>, index: Int): Pair<Int, Int> {
        var left = index
        rows.forEachIndexed { r, n -> if (left < n) return r to left; left -= n }
        return maxOf(0, rows.lastIndex) to maxOf(0, (rows.lastOrNull() ?: 1) - 1)
    }

    /** The game a row above or below, in the same column or the last one that row has; null past the ends. */
    fun beside(rows: List<Int>, index: Int, dy: Int): Int? {
        val (r, c) = place(rows, index)
        val to = r + dy
        if (to !in rows.indices) return null
        return rows.take(to).sum() + minOf(c, rows[to] - 1)
    }

    // ---- Live TV: finding channels ----

    /** Which games to look for first: live, then the soonest. */
    fun <T> soonest(games: List<T>, now: Long, live: (T) -> Boolean, start: (T) -> Long): List<T> =
        games.sortedWith(compareBy({ if (live(it)) 0 else 1 }, { kotlin.math.abs(start(it) - now) }))

    // ---- Live TV: reminders for the teams you follow ----

    /** The games that should have a bell now: to come, of a followed team, not already belled and not turned off by hand. */
    fun <T> bells(games: List<T>, now: Long, start: (T) -> Long, state: (T) -> String, mine: (T) -> Boolean, id: (T) -> String, known: Set<String>): List<T> =
        games.filter { state(it) == "pre" && start(it) > now && mine(it) && id(it) !in known }

    // ---- Live TV: favourites in your order ----

    /** [all] with the ones on screen in their new order; the others (another playlist's, or gone for now) keep their places. */
    fun merged(all: List<String>, shown: List<String>): List<String> {
        val mine = shown.filter { it in all }
        val next = mine.iterator()
        val set = mine.toSet()
        return all.map { if (it in set && next.hasNext()) next.next() else it }
    }
}
