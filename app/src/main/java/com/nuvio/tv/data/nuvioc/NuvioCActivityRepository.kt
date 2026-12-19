package com.nuvio.tv.data.nuvioc

// [fork] Nuvio C round 84 ACTIVITY: where the Activity page's rows come from.
// - Trakt connected: Trakt's sync/history (every play with its exact time and history id), one month per call, cached
//   per profile on the TV (filesDir/nuvio_c_activity/p<id>/<yyyy-MM>.json). A month is fetched again only when Trakt's
//   sync/last_activities says the history changed since it was cached.
// - Otherwise: the active tracker's (Simkl, MDBList) or Nuvio Sync's own watched items (the latest watch of each
//   episode / film), through WatchProgressRepository.watchedItems; nothing extra is fetched.
// - Unfinished plays: Continue Watching's in-progress items.
// - Stills: TMDB season details, one call per show-season (all its episodes at once), kept in memory and in a small
//   file per season (cacheDir); the show's backdrop when a still is missing. Films: TMDB movie details.
// Nothing runs until the page is opened.

import com.nuvio.tv.NuvioCFeatures
import coil3.imageLoader
import coil3.request.ImageRequest
import android.content.Context
import android.util.Log
import com.nuvio.tv.core.calendar.CalendarZoneProvider
import com.nuvio.tv.core.nuvioc.NuvioCActivityEntry
import com.nuvio.tv.core.nuvioc.NuvioCActivitySource
import com.nuvio.tv.core.tmdb.TmdbService
import com.nuvio.tv.data.remote.api.NuvioCActivityTmdbApi
import com.nuvio.tv.data.remote.api.NuvioCActivityTraktApi
import com.nuvio.tv.data.remote.api.NuvioCTraktPlayDto
import com.nuvio.tv.data.remote.api.NuvioCTraktRemovePlaysDto
import com.nuvio.tv.data.repository.TraktAuthService
import com.nuvio.tv.domain.model.WatchProgress
import com.nuvio.tv.domain.model.WatchedItem
import com.nuvio.tv.domain.repository.WatchProgressRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.time.Instant
import java.time.YearMonth
import java.time.ZoneId
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

/** What TMDB knows about a row: picture paths (TMDB image paths), synopsis, runtime, the season's episode numbers. */
data class NuvioCActivityArt(
    val still: String? = null,
    val backdrop: String? = null,
    val synopsis: String? = null,
    val runtimeMin: Int? = null,
    val episodeTitle: String? = null,
    val name: String? = null,
    val seasonEpisodes: List<Int> = emptyList(),
    val seasons: Int? = null,
    val year: String? = null
)

/** A month of Trakt plays: [failed] when Trakt could not be reached and nothing was cached. */
data class NuvioCActivityMonth(val entries: List<NuvioCActivityEntry>, val failed: Boolean = false)

@Singleton
class NuvioCActivityRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val trakt: NuvioCActivityTraktApi,
    private val tmdb: NuvioCActivityTmdbApi,
    private val traktAuth: TraktAuthService,
    private val progress: WatchProgressRepository,
    private val tmdbService: TmdbService,
    private val zones: CalendarZoneProvider
) {
    private val fileLock = Mutex()

    init { NuvioCActivityPlayLog.install(context) }

    fun zone(): ZoneId = zones.zone()

    suspend fun usesTrakt(): Boolean = runCatching {
        traktAuth.hasRequiredCredentials() && !traktAuth.getCurrentAuthState().accessToken.isNullOrBlank()
    }.getOrDefault(false)

    // ---- Trakt ----------------------------------------------------------------------------------------------------

    /** Trakt's last change to watched history ("episodes|movies" watched_at), or null when it can't be asked. */
    suspend fun traktStamp(): String? {
        val r = runCatching { traktAuth.executeAuthorizedRequest { trakt.lastActivities(it) } }.getOrNull() ?: return null
        if (!r.isSuccessful) return null
        val b = r.body() ?: return null
        return "${b.episodes?.watchedAt}|${b.movies?.watchedAt}"
    }

    private fun monthFile(profile: Int, month: YearMonth) = File(File(context.filesDir, "nuvio_c_activity/p$profile"), "$month.json")

    /** The cached month only (opens the page at once). */
    suspend fun cachedMonth(profile: Int, month: YearMonth): List<NuvioCActivityEntry>? = withContext(Dispatchers.IO) {
        fileLock.withLock { readMonth(monthFile(profile, month))?.second }
    }

    /**
     * A month of plays: the cached copy when it matches [stamp] (or Trakt can't be asked), else fetched again
     * (pages of 100) and cached.
     */
    suspend fun traktMonth(profile: Int, month: YearMonth, zone: ZoneId, stamp: String?): NuvioCActivityMonth = withContext(Dispatchers.IO) {
        val file = monthFile(profile, month)
        val cached = fileLock.withLock { readMonth(file) }
        if (cached != null && (stamp == null || cached.first == stamp)) return@withContext NuvioCActivityMonth(cached.second)
        val (from, to) = com.nuvio.tv.core.nuvioc.NuvioCActivityRules.monthRange(month, zone)
        val plays = fetchPages { page ->
            traktAuth.executeAuthorizedRequest { trakt.history(it, from.toString(), to.toString(), page) }
        }
        if (plays == null) return@withContext NuvioCActivityMonth(cached?.second.orEmpty(), failed = cached == null)
        val entries = plays.mapNotNull(::fromTrakt)
        fileLock.withLock { writeMonth(file, stamp ?: "", entries) }
        NuvioCActivityMonth(entries)
    }

    /** One show's (or film's) plays, every month, for the One show filter. Null when Trakt can't be reached. */
    suspend fun traktPlaysOf(isFilm: Boolean, traktId: Int): List<NuvioCActivityEntry>? = withContext(Dispatchers.IO) {
        fetchPages { page ->
            traktAuth.executeAuthorizedRequest { trakt.historyOf(it, if (isFilm) "movies" else "shows", traktId.toString(), page) }
        }?.mapNotNull(::fromTrakt)
    }

    /** The month of the oldest Trakt play (two small calls, kept until history changes). */
    suspend fun traktOldestMonth(profile: Int, zone: ZoneId, stamp: String?): YearMonth? = withContext(Dispatchers.IO) {
        val prefs = context.getSharedPreferences("nuvio_c_activity_cache", Context.MODE_PRIVATE) // not synced
        val savedStamp = prefs.getString("p$profile:oldest_stamp", null)
        val saved = prefs.getString("p$profile:oldest", null)?.let { runCatching { YearMonth.parse(it) }.getOrNull() }
        if (saved != null && (stamp == null || savedStamp == stamp)) return@withContext saved
        val first = traktAuth.executeAuthorizedRequest { trakt.history(it, page = 1, limit = 1) } ?: return@withContext saved
        if (!first.isSuccessful) return@withContext saved
        val count = first.headers()["X-Pagination-Item-Count"]?.toIntOrNull() ?: return@withContext saved
        if (count <= 0) return@withContext YearMonth.now(zone)
        val last = traktAuth.executeAuthorizedRequest { trakt.history(it, page = count, limit = 1) } ?: return@withContext saved
        val at = last.body()?.firstOrNull()?.watchedAt?.let { runCatching { Instant.parse(it) }.getOrNull() } ?: return@withContext saved
        val month = YearMonth.from(at.atZone(zone))
        prefs.edit().putString("p$profile:oldest", month.toString()).putString("p$profile:oldest_stamp", stamp ?: "").apply()
        month
    }

    private suspend fun fetchPages(call: suspend (Int) -> retrofit2.Response<List<NuvioCTraktPlayDto>>?): List<NuvioCTraktPlayDto>? {
        val out = ArrayList<NuvioCTraktPlayDto>()
        var page = 1
        while (page <= MAX_PAGES) {
            val r = runCatching { call(page) }.getOrNull() ?: return null
            if (!r.isSuccessful) return null
            out += r.body().orEmpty()
            val pages = r.headers()["X-Pagination-Page-Count"]?.toIntOrNull() ?: 1
            if (page >= pages) break
            page++
        }
        return out
    }

    /** Removes one Trakt play by its history id. */
    suspend fun removeTraktPlay(id: Long): Boolean = withContext(Dispatchers.IO) {
        val r = runCatching { traktAuth.executeAuthorizedRequest { trakt.removePlays(it, NuvioCTraktRemovePlaysDto(listOf(id))) } }.getOrNull()
        r?.isSuccessful == true
    }

    /** Removes the play everywhere: Trakt, Simkl, MDBList where connected, and Nuvio Sync (the app's own path). */
    suspend fun removeEverywhere(e: NuvioCActivityEntry): Boolean = runCatching {
        val id = appContentId(e)
        progress.removeFromHistory(id, null, e.season, e.episode)
        true
    }.getOrDefault(false)

    /** Drops a removed / hidden play from every cached month of this profile, so the page doesn't show it again. */
    suspend fun forgetCached(profile: Int, month: YearMonth, key: String) = withContext(Dispatchers.IO) {
        fileLock.withLock {
            val f = monthFile(profile, month)
            val (stamp, entries) = readMonth(f) ?: return@withLock
            writeMonth(f, stamp, entries.filterNot { it.key == key })
        }
    }

    /** The id the app's own history uses: the IMDb id, else "tmdb:<id>", else what the row carries. */
    fun appContentId(e: NuvioCActivityEntry): String =
        e.imdb?.takeIf { it.startsWith("tt") } ?: e.tmdb?.let { "tmdb:$it" } ?: e.contentId

    // ---- Other sources --------------------------------------------------------------------------------------------

    /** The active tracker's (or Nuvio Sync's) watched items: the latest watch of each episode / film. */
    fun otherHistory(): Flow<List<NuvioCActivityEntry>> =
        progress.watchedItems.map { list -> list.mapNotNull(::fromWatched) }.distinctUntilChanged()
            .let { if (NuvioCFeatures.ACTIVITY_FAST_103) it.flowOn(Dispatchers.Default) else it }

    /** Unfinished plays (Continue Watching's in-progress items). */
    fun unfinished(): Flow<List<NuvioCActivityEntry>> =
        progress.continueWatching.map { list -> list.mapNotNull(::fromProgress) }.distinctUntilChanged()
            .let { if (NuvioCFeatures.ACTIVITY_FAST_103) it.flowOn(Dispatchers.Default) else it }

    // ---- TMDB art -------------------------------------------------------------------------------------------------

    private val tmdbIds = ConcurrentHashMap<String, Int>()
    private val seasons = ConcurrentHashMap<String, JSONObject>()
    private val inFlight = HashMap<String, CompletableDeferred<JSONObject?>>()
    private val flightLock = Mutex()

    /** TMDB's still, backdrop, synopsis and runtime for a row (one call per show-season / film, cached). */
    suspend fun art(e: NuvioCActivityEntry): NuvioCActivityArt? = withContext(Dispatchers.IO) {
        val id = tmdbId(e) ?: return@withContext null
        if (e.isFilm) {
            val m = cachedJson("movie_$id") { tmdb.movie(id, tmdbService.apiKey()).takeIf { it.isSuccessful }?.body()?.let { b ->
                JSONObject().apply {
                    put("title", b.title ?: ""); put("overview", b.overview ?: ""); put("backdrop", b.backdrop ?: "")
                    put("runtime", b.runtime ?: 0); put("released", b.released ?: "")
                }
            } } ?: return@withContext null
            return@withContext NuvioCActivityArt(
                backdrop = m.optString("backdrop").ifBlank { null },
                synopsis = m.optString("overview").ifBlank { null },
                runtimeMin = m.optInt("runtime").takeIf { it > 0 },
                name = m.optString("title").ifBlank { null },
                year = m.optString("released").take(4).ifBlank { null }
            )
        }
        val show = cachedJson("tv_$id") { tmdb.show(id, tmdbService.apiKey()).takeIf { it.isSuccessful }?.body()?.let { b ->
            JSONObject().apply {
                put("name", b.name ?: ""); put("overview", b.overview ?: ""); put("backdrop", b.backdrop ?: "")
                put("seasons", b.seasons ?: 0); put("runtime", b.runtimes?.firstOrNull() ?: 0)
            }
        } }
        val season = e.season?.let { s ->
            cachedJson("tv_${id}_s$s") { tmdb.season(id, s, tmdbService.apiKey()).takeIf { it.isSuccessful }?.body()?.let { b ->
                JSONObject().put("episodes", JSONArray().apply {
                    b.episodes.orEmpty().forEach { ep ->
                        put(JSONObject().apply {
                            put("n", ep.number ?: -1); put("name", ep.name ?: ""); put("overview", ep.overview ?: "")
                            put("still", ep.still ?: ""); put("runtime", ep.runtime ?: 0)
                        })
                    }
                })
            } }
        }
        val eps = season?.optJSONArray("episodes")
        val list = (0 until (eps?.length() ?: 0)).mapNotNull { eps?.optJSONObject(it) }
        val ep = list.firstOrNull { it.optInt("n") == e.episode }
        NuvioCActivityArt(
            still = ep?.optString("still")?.ifBlank { null },
            backdrop = show?.optString("backdrop")?.ifBlank { null },
            synopsis = ep?.optString("overview")?.ifBlank { null } ?: show?.optString("overview")?.ifBlank { null },
            runtimeMin = ep?.optInt("runtime")?.takeIf { it > 0 } ?: show?.optInt("runtime")?.takeIf { it > 0 },
            episodeTitle = ep?.optString("name")?.ifBlank { null },
            name = show?.optString("name")?.ifBlank { null },
            seasonEpisodes = list.map { it.optInt("n") }.filter { it > 0 },
            seasons = show?.optInt("seasons")?.takeIf { it > 0 }
        )
    }

    /**
     * Round 84b ACTIVITY_PREFETCH_84B: puts a row's thumbnail (the w300 still, else the backdrop) in the image cache
     * before the row scrolls in, so it shows at once instead of popping in.
     */
    fun warmStill(a: NuvioCActivityArt?, e: NuvioCActivityEntry) {
        val path = a?.still ?: a?.backdrop
        val url = path?.takeIf { it.isNotBlank() }?.let { "https://image.tmdb.org/t/p/w300$it" } ?: e.backdrop ?: return
        runCatching { context.imageLoader.enqueue(ImageRequest.Builder(context).data(url).build()) }
    }

    private suspend fun tmdbId(e: NuvioCActivityEntry): Int? {
        e.tmdb?.let { return it }
        val key = (if (e.isFilm) "m:" else "s:") + e.contentId
        tmdbIds[key]?.let { return it }
        val id = runCatching { tmdbService.ensureTmdbId(e.contentId, if (e.isFilm) "movie" else "series", e.imdb) }.getOrNull()?.toIntOrNull()
        if (id != null) tmdbIds[key] = id
        return id
    }

    /** Memory, then the file in cacheDir, then [fetch] once (concurrent asks for the same key share one call). */
    private suspend fun cachedJson(key: String, fetch: suspend () -> JSONObject?): JSONObject? {
        seasons[key]?.let { return it }
        val file = File(File(context.cacheDir, "nuvio_c_activity_art"), "$key.json")
        runCatching { if (file.exists()) JSONObject(file.readText()) else null }.getOrNull()?.let { seasons[key] = it; return it }
        val (mine, deferred) = flightLock.withLock {
            inFlight[key]?.let { false to it } ?: (true to CompletableDeferred<JSONObject?>().also { inFlight[key] = it })
        }
        if (!mine) return deferred.await()
        val got = runCatching { fetch() }.onFailure { Log.w(TAG, "TMDB $key: ${it.message}") }.getOrNull()
        if (got != null) {
            seasons[key] = got
            runCatching { file.parentFile?.mkdirs(); file.writeText(got.toString()) }
        }
        flightLock.withLock { inFlight.remove(key) }
        deferred.complete(got)
        return got
    }

    // ---- Mapping --------------------------------------------------------------------------------------------------

    private fun fromTrakt(p: NuvioCTraktPlayDto): NuvioCActivityEntry? {
        val id = p.id ?: return null
        val at = p.watchedAt?.let { runCatching { Instant.parse(it).toEpochMilli() }.getOrNull() } ?: return null
        val film = p.type == "movie"
        val media = (if (film) p.movie else p.show) ?: return null
        val ids = media.ids
        val contentId = ids?.imdb?.takeIf { it.isNotBlank() } ?: ids?.tmdb?.let { "tmdb:$it" } ?: ids?.trakt?.let { "trakt:$it" } ?: return null
        return NuvioCActivityEntry(
            key = "t$id", contentId = contentId, isFilm = film, title = media.title ?: contentId,
            season = if (film) null else p.episode?.season, episode = if (film) null else p.episode?.number,
            episodeTitle = if (film) null else p.episode?.title, atMs = at, source = NuvioCActivitySource.TRAKT,
            traktHistoryId = id, imdb = ids?.imdb, tmdb = ids?.tmdb, traktId = ids?.trakt
        )
    }

    private fun fromWatched(w: WatchedItem): NuvioCActivityEntry? {
        val base = NuvioCWatchedLibrary.localBaseId(w.contentId).takeIf { it.isNotBlank() } ?: return null
        val film = w.season == null && w.episode == null && !w.contentType.equals("series", true) && !w.contentType.equals("tv", true)
        return NuvioCActivityEntry(
            key = "w|$base|${w.season}|${w.episode}|${w.watchedAt}", contentId = base, isFilm = film,
            title = w.title.ifBlank { base }, season = w.season, episode = w.episode, atMs = w.watchedAt,
            source = if (w.trackingProviderId != null) NuvioCActivitySource.TRACKER else NuvioCActivitySource.NUVIO,
            imdb = base.takeIf { it.startsWith("tt") }, tmdb = base.takeIf { it.startsWith("tmdb:", true) }?.substringAfter(':')?.toIntOrNull(),
            poster = w.poster
        )
    }

    private fun fromProgress(p: WatchProgress): NuvioCActivityEntry? {
        if (p.position <= 0L && (p.progressPercent ?: 0f) <= 0f) return null // next-up seeds, not plays
        if (p.lastWatched <= 0L) return null
        val base = NuvioCWatchedLibrary.localBaseId(p.contentId).takeIf { it.isNotBlank() } ?: return null
        val film = p.season == null && p.episode == null && !p.contentType.equals("series", true)
        return NuvioCActivityEntry(
            key = "u|$base|${p.season}|${p.episode}", contentId = base, isFilm = film, title = p.name.ifBlank { base },
            season = p.season, episode = p.episode, episodeTitle = p.episodeTitle, atMs = p.lastWatched,
            progress = p.progressPercentage.coerceIn(0f, 0.999f), positionMs = p.position.takeIf { it > 0 },
            durationMs = p.duration.takeIf { it > 0 }, source = NuvioCActivitySource.UNFINISHED,
            imdb = base.takeIf { it.startsWith("tt") }, tmdb = base.takeIf { it.startsWith("tmdb:", true) }?.substringAfter(':')?.toIntOrNull(),
            traktId = p.traktShowId ?: p.traktMovieId, poster = p.poster, backdrop = p.backdrop, logo = p.logo
        )
    }

    // ---- Month files ----------------------------------------------------------------------------------------------

    private fun readMonth(f: File): Pair<String, List<NuvioCActivityEntry>>? = runCatching {
        if (!f.exists()) return null
        val o = JSONObject(f.readText())
        val arr = o.optJSONArray("plays") ?: JSONArray()
        o.optString("stamp") to (0 until arr.length()).mapNotNull { i -> arr.optJSONObject(i)?.let(::decodeEntry) }
    }.getOrNull()

    private fun writeMonth(f: File, stamp: String, entries: List<NuvioCActivityEntry>) {
        runCatching {
            f.parentFile?.mkdirs()
            f.writeText(JSONObject().put("stamp", stamp).put("plays", JSONArray().apply { entries.forEach { put(encodeEntry(it)) } }).toString())
        }.onFailure { Log.w(TAG, "cache write: ${it.message}") }
    }

    private fun encodeEntry(e: NuvioCActivityEntry) = JSONObject().apply {
        put("k", e.key); put("c", e.contentId); put("f", e.isFilm); put("t", e.title); put("a", e.atMs)
        e.season?.let { put("s", it) }; e.episode?.let { put("e", it) }; e.episodeTitle?.let { put("et", it) }
        e.traktHistoryId?.let { put("h", it) }; e.imdb?.let { put("i", it) }; e.tmdb?.let { put("m", it) }; e.traktId?.let { put("r", it) }
    }

    private fun decodeEntry(o: JSONObject): NuvioCActivityEntry? {
        val key = o.optString("k").ifBlank { return null }
        return NuvioCActivityEntry(
            key = key, contentId = o.optString("c"), isFilm = o.optBoolean("f"), title = o.optString("t"), atMs = o.optLong("a"),
            season = if (o.has("s")) o.optInt("s") else null, episode = if (o.has("e")) o.optInt("e") else null,
            episodeTitle = if (o.has("et")) o.optString("et") else null, source = NuvioCActivitySource.TRAKT,
            traktHistoryId = if (o.has("h")) o.optLong("h") else null, imdb = if (o.has("i")) o.optString("i") else null,
            tmdb = if (o.has("m")) o.optInt("m") else null, traktId = if (o.has("r")) o.optInt("r") else null
        )
    }

    private companion object {
        const val TAG = "NuvioCActivity"
        const val MAX_PAGES = 30
    }
}
