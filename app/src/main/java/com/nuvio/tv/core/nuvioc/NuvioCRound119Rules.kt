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

    // ---- Stream info: what a file name says about where the film comes from ----

    data class Release(val words: String, val group: String?)

    private val SERVICES = mapOf(
        "ALL4" to "ALL4", "AMZN" to "Prime Video", "NF" to "Netflix", "DSNP" to "Disney+", "HMAX" to "Max", "MAX" to "Max", "ATVP" to "Apple TV+", "ATV" to "Apple TV", "HULU" to "Hulu",
        "PCOK" to "Peacock", "PMTP" to "Paramount+", "iP" to "BBC iPlayer", "ITVX" to "ITVX", "NOW" to "NOW", "STAN" to "Stan", "CR" to "Crunchyroll", "MA" to "Movies Anywhere",
        "iT" to "iTunes", "SHO" to "Showtime", "STARZ" to "Starz", "MUBI" to "MUBI", "CRAV" to "Crave", "PLAY" to "Google Play"
    )
    private val KINDS = listOf(
        Regex("(?i)\\bremux\\b") to "Blu-ray REMUX", Regex("(?i)\\bweb-?dl\\b") to "WEB-DL", Regex("(?i)\\bweb-?rip\\b") to "WEBRip", Regex("(?i)\\b(blu-?ray|bdrip|brrip)\\b") to "Blu-ray",
        Regex("(?i)\\bweb\\b") to "WEB", Regex("(?i)\\bhdtv\\b") to "HDTV", Regex("(?i)\\b(dvd|dvdrip)\\b") to "DVD", Regex("(?i)\\b(hdcam|cam|telesync|hdts)\\b") to "Cinema recording"
    )
    private val EXTENSION = Regex("\\.(mkv|mp4|avi|ts|m2ts|mov|webm)$", RegexOption.IGNORE_CASE)
    private val GROUP = Regex("-([A-Za-z][A-Za-z0-9]{1,19})(?:\\[[^]]*])?$")
    private val NOT_A_GROUP = setOf("dl", "ray", "hd", "rip", "ma", "x")

    /** Null when the name says nothing about it. */
    fun release(filename: String?): Release? {
        val name = filename?.trim()?.replace(EXTENSION, "")?.takeIf { it.isNotEmpty() } ?: return null
        val plain = name.replace('.', ' ').replace('_', ' ')
        val kind = KINDS.firstOrNull { it.first.containsMatchIn(plain) } ?: return null
        val group = GROUP.find(name)?.groupValues?.get(1)?.takeIf { it.lowercase() !in NOT_A_GROUP }
        val service = if (!kind.second.startsWith("WEB")) null else {
            // it stands right before the word WEB; anywhere else "MAX" or "NOW" may be the title
            val before = plain.substring(0, kind.first.find(plain)!!.range.first).trim().split(' ', '-').takeLast(2)
            before.asReversed().firstNotNullOfOrNull { SERVICES[it] }
        }
        return Release(if (service != null) "${kind.second} from $service" else kind.second, group)
    }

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
