package com.nuvio.tv.core.nuvioc

import com.nuvio.tv.domain.model.MDBListRatings

/** [fork] round 119 pure rules (tests in NuvioCRound119Test). */
object NuvioCRound119Rules {
    // ---- loading page ----

    /** Whether there is a rating to show at all; an answer without any is the same as no answer. */
    fun any(r: MDBListRatings): Boolean = listOf(r.trakt, r.imdb, r.tmdb, r.letterboxd, r.tomatoes, r.audience, r.metacritic, r.mal).any { it != null && it > 0.0 }

    // ---- seek pictures ----

    private const val STEP_MS = 10_000L

    /** The two places after the next one in the direction [way]; as indexes into [times], nothing twice. */
    fun further(times: LongArray, ms: Long, way: Int): List<Int> =
        listOf(2, 3).map { NuvioCSeekThumbRules.closest(times, (ms + way * STEP_MS * it).coerceAtLeast(0L)) }.filter { it >= 0 }.distinct()

    // ---- Live TV, Sports ----

    /** One of a team's two colours as a card's ground: dark enough for white words, never white or grey when the other one isn't. ARGB. */
    fun ground(first: String, second: String): Long {
        val a = parse(first); val b = parse(second)
        val pick = when {
            a != null && !pale(a) -> a
            b != null && !pale(b) -> b
            else -> a ?: b ?: return 0xFF2B3442
        }
        var (r, g, l) = pick
        // brought to one brightness, so a yellow card isn't louder than a navy one
        val light = (0.299 * r + 0.587 * g + 0.114 * l).coerceAtLeast(1.0)
        val k = when { light > 78 -> 78 / light; light < 34 -> 1.0; else -> 1.0 }
        r = (r * k).toInt(); g = (g * k).toInt(); l = (l * k).toInt()
        if (light < 34) { val up = ((34 - light) * 0.9).toInt(); r += up; g += up; l += up }
        return 0xFF000000L or (r.coerceIn(0, 255).toLong() shl 16) or (g.coerceIn(0, 255).toLong() shl 8) or l.coerceIn(0, 255).toLong()
    }

    private fun parse(hex: String): Triple<Int, Int, Int>? = hex.trim().removePrefix("#").takeIf { it.length == 6 }?.toIntOrNull(16)?.let { Triple(it shr 16 and 255, it shr 8 and 255, it and 255) }
    /** White, or close to it. */
    private fun pale(c: Triple<Int, Int, Int>) = minOf(c.first, c.second, c.third) > 200

    /** Crests that vanish on a dark card have a light version at the same place. */
    fun crest(url: String): String = if ("/500/" in url && "espncdn" in url) url.replace("/500/", "/500-dark/") else url

    /** "Finding channels for 12 games". */
    fun finding(games: Int): String = if (games == 1) "Finding the channel for 1 game" else "Finding channels for $games games"

    /** The names of the days in the list, today first. */
    const val DAYS_SHOWN = 7
}
