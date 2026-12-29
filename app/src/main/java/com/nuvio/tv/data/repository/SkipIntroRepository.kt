package com.nuvio.tv.data.repository

import android.util.Log
import com.nuvio.tv.BuildConfig
import com.nuvio.tv.core.tmdb.TmdbService
import com.nuvio.tv.data.local.AnimeSkipSettingsDataStore
import com.nuvio.tv.data.remote.api.AniSkipApi
import com.nuvio.tv.data.remote.api.AnimeSkipApi
import com.nuvio.tv.data.remote.api.AnimeSkipRequest
import com.nuvio.tv.data.remote.api.AnimeSkipEpisode
import com.nuvio.tv.data.remote.api.AnimeSkipTimestamp
import com.nuvio.tv.data.remote.api.IntroDbApi
import com.nuvio.tv.data.remote.api.IntroDbSegment
import com.nuvio.tv.data.remote.api.IntroDbSegmentsResponse
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.async
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.firstOrNull

data class SkipInterval(
    val startTime: Double, // seconds
    val endTime: Double,   // seconds
    val type: String,      // intro/op, recap, outro/ed, movie-credits, post-credits
    val provider: String   // "introdb", "aniskip", "animeskip"
)

internal fun IntroDbSegmentsResponse.toSkipIntervals(movie: Boolean): List<SkipInterval> {
    if (!movie) return listOfNotNull(
        intro.toSkipIntervalOrNull("intro"),
        recap.toSkipIntervalOrNull("recap"),
        outro.toSkipIntervalOrNull("outro")
    )
    val credits = outro.toSkipIntervalOrNull("movie-credits")
    val scene = postCredits.toSkipIntervalOrNull("post-credits")
    // Skipping credits must not also skip the post-credits scene.
    val safeCredits = if (credits != null && scene != null &&
        scene.startTime < credits.endTime && scene.endTime > credits.startTime
    ) {
        credits.copy(endTime = scene.startTime).takeIf { it.endTime > it.startTime }
    } else credits
    return listOfNotNull(safeCredits, scene)
}

private fun IntroDbSegment?.toSkipIntervalOrNull(type: String): SkipInterval? {
    if (this == null) return null
    val start = startSec ?: startMs?.let { it / 1000.0 } ?: return null
    val end = endSec ?: endMs?.let { it / 1000.0 } ?: return null
    if (!start.isFinite() || !end.isFinite() || start < 0 || end <= start) return null
    return SkipInterval(startTime = start, endTime = end, type = type, provider = "introdb")
}

/** [fork] round 120 SKIP_SURE_120: the playing file's length for SkipDB (null until known), and what happened last, for Diagnostics. */
internal object NuvioCSkip120 {
    @Volatile var length: Int? = null
    @Volatile var last: String? = null
    /** How many sources had something to say for the episode or film on screen. */
    @Volatile var sources = 0
    fun answered(all: List<SkipInterval>) { sources = all.map { it.provider }.distinct().size }
}

@Singleton
class SkipIntroRepository @Inject constructor(
    private val introDbApi: IntroDbApi,
    private val aniSkipApi: AniSkipApi,
    private val animeSkipApi: AnimeSkipApi,
    private val simklResolver: SimklIdResolver,
    private val animeSkipSettingsDataStore: AnimeSkipSettingsDataStore,
    private val tmdbService: TmdbService,
    private val nuvioCSources: com.nuvio.tv.data.nuvioc.NuvioCSkipSources113 // [fork] round 113
) {
    private val cache = ConcurrentHashMap<String, List<SkipInterval>>()
    private val animeSkipShowIdCache = ConcurrentHashMap<String, String>()
    private val introDbConfigured = BuildConfig.INTRODB_API_URL.isNotEmpty()

    suspend fun getMovieSkipIntervals(contentId: String?, videoId: String? = null): List<SkipInterval> {
        if (!introDbConfigured && !nuvioCSources.on) return emptyList() // [fork] round 113
        val ids = listOfNotNull(contentId, videoId).distinct()
        val imdbId = ids.firstNotNullOfOrNull { id ->
            id.substringBefore(':').takeIf { it.matches(Regex("tt[0-9]+")) }
        } ?: ids.firstNotNullOfOrNull { id ->
            val parts = id.split(':')
            val value = parts.getOrNull(1) ?: return@firstNotNullOfOrNull null
            when (parts[0]) {
                "tmdb" -> value.toIntOrNull()?.let { tmdbService.tmdbToImdb(it, "movie") }
                "mal", "kitsu" -> simklResolver.resolveIds(parts[0], value)?.imdb
                else -> null
            }
        } ?: return emptyList()
        if (nuvioCSources.on) return nuvioCFilm113(imdbId) // [fork] round 113
        val key = "movie:$imdbId"
        cache[key]?.let { return it }
        var complete = true
        val onFailure = { complete = false }
        return fetchFromIntroDb(imdbId, isMovie = true, onFailure = onFailure).also { if (complete) cache[key] = it }
    }

    /**
     * Standard path for IMDB-identified content.
     */
    suspend fun getSkipIntervals(imdbId: String?, season: Int, episode: Int): List<SkipInterval> = coroutineScope {
        if (imdbId == null) return@coroutineScope emptyList()
        if (nuvioCSources.on) return@coroutineScope nuvioCEpisode113("$imdbId:$season:$episode", imdbId, season, episode) { nuvioCAnime113(imdbId, season, episode) } // [fork] round 113
        val cacheKey = "$imdbId:$season:$episode"
        cache[cacheKey]?.let { return@coroutineScope it }
        var complete = true
        val onFailure = { complete = false }

        val introDbDeferred = async {
            if (introDbConfigured) fetchFromIntroDb(imdbId, season, episode, onFailure = onFailure) else emptyList()
        }
        // Resolve IMDB -> season-specific MAL/AniList via Simkl episode mapping
        val simklIdsDeferred = async { simklResolver.resolveIdsForImdbEpisode(imdbId, season, episode, onFailure) }
        val simklIds = simklIdsDeferred.await()
        val malId = simklIds?.mal
        val anilistId = simklIds?.anilist

        // Remap the TVDB episode number to the anime-entry-local episode number.
        // When the resolved entry owns a specific TVDB season, its episode mapping
        // tells us which anime episode corresponds to the requested TVDB episode.
        val animeEpisode = if (simklIds != null) {
            val mapping = simklResolver.getEpisodeMapping(simklIds.simklId, simklIds.type, onFailure)
            mapping.firstOrNull { it.tvdbSeason == season && it.tvdbEpisode == episode }
                ?.animeEpisode
                ?: episode
        } else episode

        val aniSkipDeferred = async {
            if (malId != null) fetchFromAniSkip(malId, animeEpisode, onFailure) else emptyList()
        }
        val animeSkipDeferred = async {
            if (anilistId != null) fetchFromAnimeSkip(anilistId, animeEpisode, season = null, onFailure) else emptyList()
        }

        return@coroutineScope mergeByPriority(
            introDbDeferred.await(),
            aniSkipDeferred.await(),
            animeSkipDeferred.await()
        ).also { if (complete) cache[cacheKey] = it }
    }

    suspend fun getSkipIntervalsForMal(
        malId: String,
        episode: Int,
        imdbId: String? = null,
        imdbSeason: Int? = null,
        imdbEpisode: Int? = null
    ): List<SkipInterval> = coroutineScope {
        if (nuvioCSources.on) return@coroutineScope nuvioCEpisode113("mal:$malId:$episode", imdbId, imdbSeason, imdbEpisode ?: episode) { nuvioCAnime113("mal", malId, episode, imdbId, imdbSeason, imdbEpisode) } // [fork] round 113
        val cacheKey = "mal:$malId:$episode"
        cache[cacheKey]?.let { return@coroutineScope it }
        var complete = true
        val onFailure = { complete = false }

        val aniSkipDeferred = async { fetchFromAniSkip(malId, episode, onFailure) }

        val simklIdsDeferred = async { simklResolver.resolveIds("mal", malId, onFailure = onFailure) }
        val simklIds = simklIdsDeferred.await()
        val resolvedImdbId = imdbId ?: simklIds?.imdb

        val tvdbDeferred = async {
            if (introDbConfigured && resolvedImdbId != null && imdbSeason == null && simklIds != null) {
                simklResolver.resolveEpisodeTvdb("mal", malId, episode, onFailure)
            } else null
        }

        // Anime-Skip only needs the AniList id, so it must not depend on the IntroDB episode mapping.
        val anilistId = simklIds?.anilist
        val animeSkipDeferred = async {
            if (anilistId != null) fetchFromAnimeSkip(anilistId, episode, season = null, onFailure) else emptyList()
        }

        var introDb = emptyList<SkipInterval>()
        if (resolvedImdbId != null && introDbConfigured) {
            val tvdb = tvdbDeferred.await()
            val introDbSeason = imdbSeason ?: tvdb?.first
            if (introDbSeason != null) {
                val introDbEpisode = imdbEpisode ?: tvdb?.second ?: episode
                introDb = fetchFromIntroDb(resolvedImdbId, introDbSeason, introDbEpisode, onFailure = onFailure)
            }
        }

        return@coroutineScope mergeByPriority(introDb, aniSkipDeferred.await(), animeSkipDeferred.await())
            .also { if (complete) cache[cacheKey] = it }
    }

    suspend fun getSkipIntervalsForKitsu(
        kitsuId: String,
        episode: Int,
        imdbId: String? = null,
        imdbSeason: Int? = null,
        imdbEpisode: Int? = null
    ): List<SkipInterval> = coroutineScope {
        if (nuvioCSources.on) return@coroutineScope nuvioCEpisode113("kitsu:$kitsuId:$episode", imdbId, imdbSeason, imdbEpisode ?: episode) { nuvioCAnime113("kitsu", kitsuId, episode, imdbId, imdbSeason, imdbEpisode) } // [fork] round 113
        val cacheKey = "kitsu:$kitsuId:$episode"
        cache[cacheKey]?.let { return@coroutineScope it }
        var complete = true
        val onFailure = { complete = false }

        // Resolve all IDs via Simkl
        val simklIdsDeferred = async { simklResolver.resolveIds("kitsu", kitsuId, onFailure = onFailure) }
        val simklIds = simklIdsDeferred.await()
        val malIdStr = simklIds?.mal
        val resolvedImdbId = imdbId ?: simklIds?.imdb

        val aniSkipDeferred = async {
            if (malIdStr != null) fetchFromAniSkip(malIdStr, episode, onFailure) else emptyList()
        }

        val tvdbDeferred = async {
            if (introDbConfigured && resolvedImdbId != null && imdbSeason == null && simklIds != null) {
                simklResolver.resolveEpisodeTvdb("kitsu", kitsuId, episode, onFailure)
            } else null
        }

        // Anime-Skip only needs the AniList id, so it must not depend on the IntroDB episode mapping.
        val anilistId = simklIds?.anilist
        val animeSkipDeferred = async {
            if (anilistId != null) fetchFromAnimeSkip(anilistId, episode, season = null, onFailure) else emptyList()
        }

        var introDb = emptyList<SkipInterval>()
        if (resolvedImdbId != null && introDbConfigured) {
            val tvdb = tvdbDeferred.await()
            val introDbSeason = imdbSeason ?: tvdb?.first
            if (introDbSeason != null) {
                val introDbEpisode = imdbEpisode ?: tvdb?.second ?: episode
                introDb = fetchFromIntroDb(resolvedImdbId, introDbSeason, introDbEpisode, onFailure = onFailure)
            }
        }

        return@coroutineScope mergeByPriority(introDb, aniSkipDeferred.await(), animeSkipDeferred.await())
            .also { if (complete) cache[cacheKey] = it }
    }

    // ---- [fork] round 113 SKIP_SOURCES_113 ----

    /** An anime episode's other names: its MyAnimeList and AniList ids with its number there, and its place on IMDb. */
    private class NuvioCAnime113(val mal: String?, val anilist: String?, val episode: Int, val imdb: String?, val season: Int?, val imdbEpisode: Int?)

    /** From an IMDb episode; null for anything that isn't anime. */
    private suspend fun nuvioCAnime113(imdbId: String, season: Int, episode: Int): NuvioCAnime113? {
        val ids = simklResolver.resolveIdsForImdbEpisode(imdbId, season, episode) ?: return null
        val local = simklResolver.getEpisodeMapping(ids.simklId, ids.type).firstOrNull { it.tvdbSeason == season && it.tvdbEpisode == episode }?.animeEpisode ?: episode
        return NuvioCAnime113(ids.mal, ids.anilist, local, imdbId, season, episode)
    }

    private suspend fun nuvioCAnime113(service: String, id: String, episode: Int, imdbId: String?, imdbSeason: Int?, imdbEpisode: Int?): NuvioCAnime113? {
        val ids = simklResolver.resolveIds(service, id)
        val imdb = imdbId ?: ids?.imdb
        val tvdb = if (imdb != null && imdbSeason == null && ids != null) simklResolver.resolveEpisodeTvdb(service, id, episode) else null
        return NuvioCAnime113(if (service == "mal") id else ids?.mal, ids?.anilist, episode, imdb, imdbSeason ?: tvdb?.first, imdbEpisode ?: tvdb?.second ?: episode)
    }

    /**
     * Every source at once, four seconds each. The ones that go by IMDb start right away when [imdbId] and [season] are known;
     * otherwise, like the anime ones, as soon as [names] has found them.
     */
    private suspend fun nuvioCEpisode113(key: String, imdbId: String?, season: Int?, episode: Int?, names: suspend () -> NuvioCAnime113?): List<SkipInterval> = coroutineScope {
        val config = nuvioCSources.config()
        val length = NuvioCSkip120.length // [fork] round 120
        val cacheKey = "$key|${config.encode()}" + (length?.let { "|$it" } ?: "")
        cache[cacheKey]?.let { return@coroutineScope it }
        var complete = true // [fork] beta.11: an answer with a source that failed is not kept
        val onFailure = { complete = false }
        val anime = async { nuvioCSources.within { try { names() } catch (e: CancellationException) { throw e } catch (e: Exception) { null } } }
        suspend fun place(): Triple<String, Int, Int>? = if (imdbId != null && season != null && episode != null) Triple(imdbId, season, episode)
            else anime.await()?.let { a -> if (a.imdb != null && a.season != null && a.imdbEpisode != null) Triple(a.imdb, a.season, a.imdbEpisode) else null }
        val asked = listOf(
            async { place()?.let { (i, s, e) -> nuvioCSources.ask("skipdb", config) { nuvioCSources.skipDb(i, s, e, length) } }.orEmpty() },
            async { place()?.let { (i, s, e) -> nuvioCSources.ask("theintrodb", config) { nuvioCSources.theIntroDb(i, s, e) } }.orEmpty() },
            async { if (!introDbConfigured) emptyList() else place()?.let { (i, s, e) -> nuvioCSources.ask("introdb", config) { fetchFromIntroDb(i, s, e, onFailure = onFailure) } }.orEmpty() },
            async { anime.await()?.let { a -> a.mal?.let { m -> nuvioCSources.ask("aniskip", config) { fetchFromAniSkip(m, a.episode, onFailure) } } }.orEmpty() },
            async { if (!com.nuvio.tv.NuvioCFeatures.SKIP_INTROHATER_125) emptyList() else place()?.let { (i, s, e) -> nuvioCSources.ask("introhater", config) { nuvioCSources.introHater(i, s, e) } }.orEmpty() }, // [fork] round 125
            async { if (com.nuvio.tv.NuvioCFeatures.NO_ANIMESKIP_125) emptyList() else anime.await()?.let { a -> a.anilist?.let { l -> nuvioCSources.ask("animeskip", config) { fetchFromAnimeSkip(l, a.episode, season = null, onFailure) } } }.orEmpty() }
        )
        val all = asked.flatMap { it.await() }
        NuvioCSkip120.answered(all)
        nuvioCSources.choose(all, config).also { if (complete && (it.isNotEmpty() || !com.nuvio.tv.NuvioCFeatures.SKIP_SURE_120)) cache[cacheKey] = it }
    }

    private suspend fun nuvioCFilm113(imdbId: String): List<SkipInterval> = coroutineScope {
        val config = nuvioCSources.config()
        val length = NuvioCSkip120.length // [fork] round 120
        val cacheKey = "movie:$imdbId|${config.encode()}" + (length?.let { "|$it" } ?: "")
        cache[cacheKey]?.let { return@coroutineScope it }
        var complete = true // [fork] beta.11: an answer with a source that failed is not kept
        val onFailure = { complete = false }
        val asked = listOf(
            async { nuvioCSources.ask("skipdb", config) { nuvioCSources.skipDb(imdbId, null, null, length) } },
            async { nuvioCSources.ask("theintrodb", config) { nuvioCSources.theIntroDb(imdbId, null, null) } },
            async { if (!introDbConfigured) emptyList() else nuvioCSources.ask("introdb", config) { fetchFromIntroDb(imdbId, isMovie = true, onFailure = onFailure) } }
        )
        val all = asked.flatMap { it.await() }
        NuvioCSkip120.answered(all)
        nuvioCSources.chooseFilm(all, config).also { if (complete && (it.isNotEmpty() || !com.nuvio.tv.NuvioCFeatures.SKIP_SURE_120)) cache[cacheKey] = it }
    }

    /**
     * Merge provider results into one best-of: fill each segment category (opening / ending /
     * recap) from the highest-priority provider that has it. Arguments MUST be passed in priority
     * order (IntroDB, then AniSkip, then Anime-Skip as fallback),
     * so a partial result from one provider never shadows a complete segment from another.
     */
    private fun mergeByPriority(vararg providerResults: List<SkipInterval>): List<SkipInterval> {
        val chosen = LinkedHashMap<String, SkipInterval>()
        for (result in providerResults) {
            for (interval in result) {
                val category = segmentCategory(interval.type) ?: continue
                chosen.putIfAbsent(category, interval)
            }
        }
        return chosen.values.toList()
    }

    private suspend fun fetchFromIntroDb(
        imdbId: String,
        season: Int? = null,
        episode: Int? = null,
        isMovie: Boolean = false,
        onFailure: () -> Unit
    ): List<SkipInterval> {
        return try {
            val response = introDbApi.getSegments(imdbId, season, episode, true.takeIf { isMovie })
            if (response.isSuccessful && response.body() != null) {
                response.body()!!.toSkipIntervals(isMovie)
            } else {
                onFailure()
                emptyList()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.d("SkipIntro", "IntroDB: no data for $imdbId S${season}E${episode}")
            onFailure()
            emptyList()
        }
    }

    private suspend fun fetchFromAniSkip(malId: String, episode: Int, onFailure: () -> Unit): List<SkipInterval> {
        return try {
            val types = listOf("op", "ed", "recap", "mixed-op", "mixed-ed")
            val response = aniSkipApi.getSkipTimes(malId, episode, types)
            if (response.isSuccessful && response.body()?.found == true) {
                response.body()!!.results?.map { result ->
                    SkipInterval(
                        startTime = result.interval.startTime,
                        endTime = result.interval.endTime,
                        type = result.skipType,
                        provider = "aniskip"
                    )
                } ?: emptyList()
            } else {
                if (!response.isSuccessful && response.code() != 404) onFailure()
                emptyList()
            }
        } catch (e: Exception) {
            Log.d("SkipIntro", "AniSkip: no data for MAL $malId ep $episode")
            onFailure()
            emptyList()
        }
    }

    // season: null when anilistId is season-specific; pass season number when using fallback ID
    private suspend fun fetchFromAnimeSkip(
        anilistId: String,
        episode: Int,
        season: Int?,
        onFailure: () -> Unit
    ): List<SkipInterval> {
        val clientId = animeSkipSettingsDataStore.clientId.firstOrNull()?.trim()
        if (clientId.isNullOrBlank()) return emptyList()
        val enabled = animeSkipSettingsDataStore.enabled.firstOrNull() ?: false
        if (!enabled) return emptyList()
        return try {
            val showIds = resolveAnimeSkipShowIds(anilistId, clientId, onFailure)
            if (showIds.isEmpty()) return emptyList()

            for (showId in showIds) {
                val episodesResponse = animeSkipApi.query(
                    clientId = clientId,
                    body = AnimeSkipRequest(
                        query = "{ findEpisodesByShowId(showId: \"$showId\") { season number baseDuration timestamps { at type { name } } } }"
                    )
                )
                val episodes = episodesResponse.body()?.data?.findEpisodesByShowId
                if (episodes == null) {
                    onFailure()
                    continue
                }
                val result = episodes
                    .filter { ep ->
                        ep.number?.toIntOrNull() == episode &&
                            (season == null || ep.season?.toIntOrNull() == season)
                    }
                    .bestAnimeSkipIntervals()
                if (result.isNotEmpty()) return result
            }
            emptyList()
        } catch (e: Exception) {
            Log.d("SkipIntro", "AnimeSkip: error for anilist $anilistId ep $episode: ${e.message}")
            onFailure()
            emptyList()
        }
    }

    private suspend fun resolveAnimeSkipShowIds(
        anilistId: String,
        clientId: String,
        onFailure: () -> Unit
    ): List<String> {
        animeSkipShowIdCache[anilistId]?.let { cached ->
            return if (cached == NO_ID) emptyList() else listOf(cached)
        }
        val showIds = try {
            animeSkipApi.query(
                clientId = clientId,
                body = AnimeSkipRequest(
                    query = "{ findShowsByExternalId(service: ANILIST, serviceId: \"$anilistId\") { id } }"
                )
            ).body()?.data?.findShowsByExternalId?.map { it.id }
        } catch (e: Exception) { null }
        if (showIds == null) {
            onFailure()
            return emptyList()
        }
        if (showIds.size == 1) animeSkipShowIdCache[anilistId] = showIds[0]
        else if (showIds.isEmpty()) animeSkipShowIdCache[anilistId] = NO_ID
        return showIds
    }

    companion object {
        private const val NO_ID = "__none__"
    }
}

/**
 * A show can hold several community entries for the same episode number, some of them incomplete.
 * Pick the entry covering the most segment categories (opening / ending / recap), then the one
 * with the most segments; on a tie the earlier entry wins.
 */
internal fun List<AnimeSkipEpisode>.bestAnimeSkipIntervals(): List<SkipInterval> =
    map { it.timestamps.orEmpty().toAnimeSkipIntervals(it.baseDuration) }
        .filter { it.isNotEmpty() }
        .maxWithOrNull(
            compareBy<List<SkipInterval>>(
                { intervals -> intervals.mapNotNull { segmentCategory(it.type) }.toSet().size },
                { it.size }
            )
        )
        .orEmpty()

/**
 * Anime-Skip timestamps only mark where a segment starts; each one ends where the next begins.
 * The last timestamp has no known end. Only an ending may run to the end of the episode, and only
 * when it starts in the second half of it (if the duration is known); an open-ended intro or recap
 * is dropped, since stretching it would skip the whole episode.
 */
internal fun List<AnimeSkipTimestamp>.toAnimeSkipIntervals(baseDuration: Double? = null): List<SkipInterval> {
    val sorted = sortedBy { it.at }
    return sorted.mapIndexedNotNull { i, ts ->
        val type = when (ts.type.name.lowercase()) {
            "intro", "new intro" -> "op"
            "credits", "new credits" -> "ed"
            "mixed intro" -> "mixed-op"
            "mixed credits" -> "mixed-ed"
            "recap" -> "recap"
            else -> return@mapIndexedNotNull null
        }
        val next = sorted.getOrNull(i + 1)
        val endTime = when {
            next != null -> next.at.takeIf { it > ts.at } ?: return@mapIndexedNotNull null
            segmentCategory(type) == "ending" && (baseDuration == null || ts.at >= baseDuration / 2) ->
                Double.MAX_VALUE
            else -> return@mapIndexedNotNull null
        }
        SkipInterval(startTime = ts.at, endTime = endTime, type = type, provider = "animeskip")
    }
}

internal fun segmentCategory(type: String): String? = when (type.lowercase()) {
    "intro", "op", "mixed-op" -> "opening"
    "outro", "ed", "mixed-ed", "credits", "ending" -> "ending"
    "recap" -> "recap"
    else -> null
}
