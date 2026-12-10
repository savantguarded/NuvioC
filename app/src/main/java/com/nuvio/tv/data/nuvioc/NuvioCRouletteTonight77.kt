package com.nuvio.tv.data.nuvioc

import com.nuvio.tv.domain.model.MetaPreview

// [fork] Nuvio C round 77 ROULETTE_EXTRAS_77: Tonight chip and Spin similar helpers (pure, unit-tested).

object NuvioCRouletteTonight77 {
    /**
     * (episodes, total minutes) for a title: a film = (1, runtime); a show = every regular season's episodes
     * (specials, season 0, left out) times the episode length. Null when TMDB doesn't say.
     */
    fun fit(isShow: Boolean, runtimeMinutes: Int?, seasonEpisodes: Map<Int, Int>): Pair<Int, Int>? {
        val rt = runtimeMinutes?.takeIf { it > 0 } ?: return null
        if (!isShow) return 1 to rt
        val eps = seasonEpisodes.filterKeys { it > 0 }.values.sum()
        if (eps <= 0) return null
        return eps to eps * rt
    }

    /** "5 h 30" / "1 h 52" / "45 min" (unit-tested). */
    fun duration(minutes: Int): String {
        val h = minutes / 60
        val m = minutes % 60
        return when {
            h == 0 -> "$m min"
            m == 0 -> "$h h"
            else -> "$h h ${m.toString().padStart(2, '0')}"
        }
    }

    /** A TMDB recommendation as a Roulette item (null without a TMDB id). */
    fun itemOf(m: MetaPreview): NuvioCShuffleItem? {
        val tmdb = m.id.removePrefix("tmdb:").toIntOrNull() ?: return null
        return NuvioCShuffleItem(
            id = "tmdb:$tmdb",
            type = if (m.apiType.equals("series", true) || m.apiType.equals("tv", true)) "series" else "movie",
            name = m.name,
            poster = m.poster,
            background = m.background,
            logo = m.logo,
            description = m.description,
            year = (m.releaseInfo ?: m.released)?.let { Regex("\\d{4}").find(it)?.value },
            released = m.released,
            genres = m.genres,
            imdbId = m.imdbId,
            tmdbId = tmdb,
            from = "tmdb",
            score = m.imdbRating
        )
    }
}
