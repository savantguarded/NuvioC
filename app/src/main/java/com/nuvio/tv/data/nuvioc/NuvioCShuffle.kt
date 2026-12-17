package com.nuvio.tv.data.nuvioc

// [fork] Nuvio C round 28 `shuffle_page` models, kept by round 85 EXPLORE (Roulette retired): the title model
// Explore and Library's Random pick use, and the Unwatched / Watched / All chip. Roulette's sources, moods,
// pool file and settings were removed with Roulette (round 85, list in docs/FORK_CHANGES.md).

import kotlinx.serialization.Serializable

/** [fork] round 39 roulette_watched_cycle: what the watched chip picks from (Explore keeps it). */
enum class NuvioCWatchFilter(val key: String) {
    UNWATCHED("unwatched"), WATCHED("watched"), ALL("all");

    fun next(): NuvioCWatchFilter = entries[(ordinal + 1) % entries.size]
}

/** One title in the pool. [id] is what opens its details page (IMDb when known, else "tmdb:<id>"). */
@Serializable
data class NuvioCShuffleItem(
    val id: String,
    val type: String,
    val name: String,
    val poster: String? = null,
    val background: String? = null,
    val logo: String? = null,
    val description: String? = null,
    val year: String? = null,
    val released: String? = null,
    val genres: List<String> = emptyList(),
    val imdbId: String? = null,
    val tmdbId: Int? = null,
    val from: String = "",
    val addonBaseUrl: String? = null,
    /** [fork] round 31: TMDB score (0-10) when known, used to favour well-rated picks. */
    val score: Float? = null,
    /** [fork] round 31: Japanese animation (TMDB animation + Japanese original language, or tagged anime). */
    val anime: Boolean = false,
    /** [fork] round 31: why it's here: "rated|<title>|<1-10>" or "watched|<title>". */
    val because: String? = null
) {
    val isShow: Boolean get() = type == "series"

    /** Every id this title may be stored under in watch history. */
    fun ids(): List<String> = listOfNotNull(id, imdbId, tmdbId?.let { "tmdb:$it" }).distinct()

    /** Identity across sources: IMDb, else TMDB, else the source id. */
    val identity: String get() = (if (isShow) "s:" else "m:") + (imdbId ?: tmdbId?.let { "tmdb$it" } ?: id)
}

fun normalizeShuffleGenre(genre: String): String = genre.trim().lowercase().replace('-', ' ').replace("  ", " ")
