package com.nuvio.tv.core.nuvioc

import kotlin.math.abs
import kotlin.math.roundToInt

/** [fork] round 136 SEEKR_136, pure rules (tests in NuvioCRound136Test): which title Seekr is asked for, and when its pictures are used. */
object NuvioCRound136Rules {
    /** What Seekr is asked for. An episode carries its show's ids. */
    sealed interface Title {
        data class Movie(val imdb: String?, val tmdb: Int?) : Title
        data class Episode(val imdb: String?, val tmdb: Int?, val season: Int, val episode: Int) : Title
        data class Anime(val kitsu: Int, val episode: Int?) : Title
    }

    /** Trailers and extras have no pictures. */
    const val SHORTEST_MS = 5 * 60_000L
    /** Lengths this close are taken for the same cut, as for the pictures kept on the TV. */
    const val SAME_CUT_MS = NuvioCRound130Rules.SAME_LENGTH_MS
    /** Only where this TV can make no pictures of its own. */
    const val NEAR_CUT_MS = 10_000L
    /** A picture kept on the TV this close to the place is as good as Seekr's, which are about ten seconds apart. */
    const val KEPT_NEAR_MS = 5_000L
    /** After this long the TV starts its own; whichever is there first stays. */
    const val SLOW_MS = 1_500L

    /** [ids] = every name the title (for an episode: its show) goes by; null = nothing Seekr would know. */
    fun title(videoId: String?, ids: Collection<String>, series: Boolean, season: Int?, episode: Int?): Title? {
        val video = videoId.orEmpty().split(':')
        if (video[0] == "kitsu") return video.getOrNull(1)?.toIntOrNull()?.takeIf { it > 0 }?.let { id ->
            val number = (video.getOrNull(2)?.toIntOrNull() ?: if (series) episode else null)?.takeIf { it > 0 }
            if (series && number == null) null else Title.Anime(id, number)
        }
        val imdb = (listOf(video[0]) + ids.map { it.substringBefore(':') }).firstOrNull { IMDB.matches(it) }
        val tmdb = (listOf(videoId.orEmpty()) + ids).firstNotNullOfOrNull { TMDB.find(it)?.groupValues?.get(1)?.toIntOrNull() }?.takeIf { it > 0 }
        if (imdb == null && tmdb == null) return null
        if (!series) return Title.Movie(imdb, tmdb)
        if (season == null || episode == null || season < 0 || episode < 1) return null
        return Title.Episode(imdb, tmdb, season, episode)
    }

    private val IMDB = Regex("tt\\d{5,}")
    private val TMDB = Regex("^tmdb:(?:(?:movie|tv|series):)?(\\d+)")

    /** How far Seekr's version is from this film in length; its times are already on our clock when [scale] says another speed. Null = not told. */
    fun apart(sourceMs: Long, scale: Double, lengthMs: Long): Long? {
        if (sourceMs <= 0L || lengthMs <= 0L) return null
        val asItIs = abs(sourceMs - lengthMs)
        if (scale <= 0.0 || abs(scale - 1.0) < 0.0001) return asItIs
        return minOf(asItIs, abs((sourceMs * scale).toLong() - lengthMs), abs((sourceMs / scale).toLong() - lengthMs))
    }

    /** A wrong picture is worse than none: another cut is never used, a nearly right one only where the TV has nothing. */
    fun fits(apartMs: Long?, exact: Boolean, tvCanMake: Boolean): Boolean = when {
        apartMs != null && apartMs <= SAME_CUT_MS -> true
        tvCanMake -> false
        apartMs != null -> apartMs <= NEAR_CUT_MS
        else -> exact
    }

    /** Seekr's picture is from the start of its stretch: past the middle the next one is nearer. */
    fun nextIsNearer(ms: Long, startMs: Long, endMs: Long): Boolean = ms - startMs > endMs - ms

    /** The film's own part of a picture that was given black bars to fill its box: left, top, width, height. */
    fun withoutBars(width: Int, height: Int, ratio: Float?): IntArray {
        val whole = intArrayOf(0, 0, width, height)
        if (ratio == null || ratio <= 0f || width <= 0 || height <= 0) return whole
        val own = width / height.toFloat()
        if (abs(own - ratio) / ratio < 0.03f) return whole
        return if (ratio > own) (width / ratio).roundToInt().coerceIn(1, height).let { h -> intArrayOf(0, (height - h) / 2, width, h) }
        else (height * ratio).roundToInt().coerceIn(1, width).let { w -> intArrayOf((width - w) / 2, 0, w, height) }
    }
}
