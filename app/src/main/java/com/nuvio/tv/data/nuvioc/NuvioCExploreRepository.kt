package com.nuvio.tv.data.nuvioc

// [fork] Nuvio C round 85 EXPLORE: TMDB discover for Explore (counts, pages, random draws) plus the personal
// checks that run on results by id (watched, library, Trakt hidden). Replaces Roulette's NuvioCRouletteRaw and
// NuvioCShufflePool (round 34 raw shuffle): the same random rule (a random page, then a random title, pools past
// TMDB's 10,000 reachable results weighted by decade then year), the same per-profile 30-day seen memory and the
// same pick check (IMDb id, out to stream, details from the meta add-on). Nothing runs until Explore opens.

import android.content.Context
import android.util.Log
import com.nuvio.tv.core.calendar.CalendarEntryKind
import com.nuvio.tv.core.calendar.TmdbCalendarClient
import com.nuvio.tv.core.network.NetworkResult
import com.nuvio.tv.core.tmdb.TmdbService
import com.nuvio.tv.data.remote.api.TraktApi
import com.nuvio.tv.data.repository.TraktAuthService
import com.nuvio.tv.domain.repository.LibraryRepository
import com.nuvio.tv.domain.repository.MetaRepository
import com.nuvio.tv.domain.repository.WatchProgressRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.QueryMap
import java.security.SecureRandom
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Named
import javax.inject.Singleton

internal interface NuvioCExploreTmdbApi {
    @GET("discover/{type}")
    suspend fun discover(@Path("type") type: String, @QueryMap query: Map<String, String>): Response<ResponseBody>

    @GET("search/{what}")
    suspend fun search(@Path("what") what: String, @QueryMap query: Map<String, String>): Response<ResponseBody>
}

/** One discover result with what the grid, the fan and the MATCHED line need (no extra calls). */
data class NuvioCExploreTitle(
    val item: NuvioCShuffleItem,
    val genreIds: Set<Int> = emptySet(),
    val votes: Int = 0,
    val popularity: Float = 0f,
    val language: String? = null,
    val countries: List<String> = emptyList()
) {
    val key: String get() = item.id
}

/** A pick, filled in from the meta add-on. */
data class NuvioCExplorePick(val title: NuvioCExploreTitle, val runtime: String? = null) {
    val item: NuvioCShuffleItem get() = title.item
}

/** Live count for a filter set: total (TMDB, before personal filters) and the first page (fan, reel strip). */
data class NuvioCExploreCount(val total: Int, val fan: List<NuvioCExploreTitle>)

/** Ids the personal filters use, built once per visit (plan C1). */
class NuvioCExplorePersonal(
    val watched: Set<String>,
    val library: Set<String>,
    val hiddenTmdb: Set<Int>,
    val nuvioSyncOnly: Boolean
) {
    fun inLibrary(t: NuvioCExploreTitle): Boolean = t.item.ids().any { it in library }
    fun hidden(t: NuvioCExploreTitle): Boolean = t.item.tmdbId?.let { it in hiddenTmdb } == true

    companion object {
        val EMPTY = NuvioCExplorePersonal(emptySet(), emptySet(), emptySet(), false)
    }
}

@Singleton
class NuvioCExploreRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    @Named("tmdb") tmdbRetrofit: Retrofit,
    private val tmdbService: TmdbService,
    private val tmdbCalendar: TmdbCalendarClient,
    private val metaRepository: MetaRepository,
    private val watchProgress: WatchProgressRepository,
    private val libraryRepository: LibraryRepository,
    private val traktApi: TraktApi,
    private val traktAuth: TraktAuthService,
    private val tmdbMetadata: com.nuvio.tv.core.tmdb.TmdbMetadataService
) {
    private val api = tmdbRetrofit.create(NuvioCExploreTmdbApi::class.java)
    private val json = Json { ignoreUnknownKeys = true; isLenient = true }
    private val random = SecureRandom()
    private val net = Semaphore(3) // at most 3 TMDB requests at once (2 GB TV)
    private val totals = HashMap<String, Pair<Long, Int>>() // slice key -> (fetched at, total results)
    private val totalsMutex = Mutex()
    private val imdbOfTmdb = java.util.concurrent.ConcurrentHashMap<String, String>() // "movie:123" -> tt…, "" = none

    // ---- TMDB keyword ids for the curated themes (looked up once, kept on the TV; Roulette's store) ----
    private val keywordPrefs by lazy { context.getSharedPreferences("nuvio_c_roulette_keywords", Context.MODE_PRIVATE) }

    fun themeId(t: NuvioCRouletteTheme): String? =
        t.keyword ?: keywordPrefs.getString(t.key, null)?.takeIf { it.isNotBlank() }

    /** Looks up the keyword ids of picked themes that have only a name (War is searched as "war"). */
    suspend fun ensureThemeIds(themes: List<NuvioCRouletteTheme>) {
        for (t in themes) {
            if (themeId(t) != null) continue
            val name = t.search ?: if (t == NuvioCRouletteTheme.WAR) "war" else continue
            val id = searchNamed("keyword", name).let { found ->
                (found.firstOrNull { it.name.equals(name, ignoreCase = true) } ?: found.firstOrNull())?.id
            } ?: continue
            keywordPrefs.edit().putString(t.key, id.toString()).apply()
        }
    }

    // ---- counting ----------------------------------------------------------------------------------

    private fun slicesOf(f: NuvioCExploreFilters, type: NuvioCExploreType, region: NuvioCExploreRegion, sort: NuvioCExploreQuery.Sort = NuvioCExploreQuery.Sort.POPULAR) =
        NuvioCExploreQuery.slices(f, type, region, LocalDate.now(), sort) { themeId(it) }

    /** Matches for a filter set (TMDB totals, cached for the session) and its first page (the fan picks 3 of it). */
    suspend fun count(
        f: NuvioCExploreFilters,
        type: NuvioCExploreType,
        region: NuvioCExploreRegion
    ): NuvioCExploreCount? {
        ensureThemeIds(f.themeValues + f.leaveThemeValues)
        val slices = slicesOf(f, type, region) ?: return NuvioCExploreCount(0, emptyList())
        var sum = 0
        var fan = emptyList<NuvioCExploreTitle>()
        for ((i, s) in slices.withIndex()) {
            // the newest slice (last) gives the fan; its page 1 is the count call itself
            if (i == slices.lastIndex) {
                val (n, items) = fetch(type, s + ("page" to "1")) ?: return null
                putTotal(type, s, n)
                sum += n
                fan = items
            } else sum += total(type, s) ?: return null
        }
        return NuvioCExploreCount(sum, fan)
    }

    /** Just the total (the other type's chip, "cutting the most"). */
    suspend fun total(f: NuvioCExploreFilters, type: NuvioCExploreType, region: NuvioCExploreRegion): Int? {
        ensureThemeIds(f.themeValues + f.leaveThemeValues)
        val slices = slicesOf(f, type, region) ?: return 0
        var sum = 0
        for (s in slices) sum += total(type, s) ?: return null
        return sum
    }

    private suspend fun putTotal(type: NuvioCExploreType, s: Map<String, String>, n: Int) =
        totalsMutex.withLock { totals[NuvioCExploreQuery.key(type, s)] = System.currentTimeMillis() to n }

    private suspend fun total(type: NuvioCExploreType, s: Map<String, String>): Int? {
        val key = NuvioCExploreQuery.key(type, s)
        totalsMutex.withLock { totals[key]?.takeIf { System.currentTimeMillis() - it.first < TOTALS_MS }?.let { return it.second } }
        val n = fetch(type, s + ("page" to "1"))?.first ?: return null
        putTotal(type, s, n)
        return n
    }

    /** Clears the totals cache (Explore settings "Refresh"); returns the plain film + show totals. */
    suspend fun clearAndCount(region: NuvioCExploreRegion): Int {
        totalsMutex.withLock { totals.clear() }
        var sum = 0
        for (type in NuvioCExploreType.entries) sum += total(NuvioCExploreFilters(), type, region) ?: 0
        return sum
    }

    // ---- pages (See all) ---------------------------------------------------------------------------

    /** Pages of a filter set in [sort] order; a Wide set's two slices are merged in order. */
    inner class Pager(val filters: NuvioCExploreFilters, val type: NuvioCExploreType, val region: NuvioCExploreRegion, val sort: NuvioCExploreQuery.Sort) {
        private inner class Part(val query: Map<String, String>) {
            var nextPage = 1
            var totalPages = Int.MAX_VALUE
            val buffer = ArrayDeque<NuvioCExploreTitle>()
            val done: Boolean get() = buffer.isEmpty() && (nextPage > totalPages || nextPage > 500)
        }

        private var parts: List<Part>? = null
        var total: Int = 0
            private set

        /** The next (up to) 20 titles in order; empty = the end; null = TMDB error. */
        suspend fun next(): List<NuvioCExploreTitle>? {
            val ps = parts ?: run {
                ensureThemeIds(filters.themeValues + filters.leaveThemeValues)
                val slices = slicesOf(filters, type, region, sort) ?: return emptyList<NuvioCExploreTitle>().also { parts = emptyList() }
                slices.map { Part(it) }.also { parts = it }
            }
            val out = ArrayList<NuvioCExploreTitle>()
            while (out.size < NuvioCExploreQuery.PAGE_SIZE) {
                for (p in ps) if (p.buffer.isEmpty() && !p.done) {
                    val r = fetch(type, p.query + ("page" to p.nextPage.toString())) ?: return if (out.isEmpty()) null else out
                    if (p.nextPage == 1) {
                        putTotal(type, p.query, r.first)
                        var sum = 0
                        for (other in ps) sum += totalsCached(type, other.query)
                        total = sum
                    }
                    p.totalPages = (r.first + NuvioCExploreQuery.PAGE_SIZE - 1) / NuvioCExploreQuery.PAGE_SIZE
                    p.nextPage++
                    p.buffer.addAll(r.second)
                    if (r.second.isEmpty()) p.totalPages = 0
                }
                val live = ps.filter { it.buffer.isNotEmpty() }
                if (live.isEmpty()) break
                val head = live.minWithOrNull { a, b -> compare(a.buffer.first(), b.buffer.first()) } ?: break
                out += head.buffer.removeFirst()
            }
            return out
        }

        private fun compare(a: NuvioCExploreTitle, b: NuvioCExploreTitle): Int = when (sort) {
            NuvioCExploreQuery.Sort.POPULAR -> b.popularity.compareTo(a.popularity)
            NuvioCExploreQuery.Sort.RATED -> (b.item.score ?: 0f).compareTo(a.item.score ?: 0f)
            NuvioCExploreQuery.Sort.VOTES -> b.votes.compareTo(a.votes)
            NuvioCExploreQuery.Sort.NEWEST -> (b.item.released ?: "").compareTo(a.item.released ?: "")
            NuvioCExploreQuery.Sort.OLDEST -> (a.item.released ?: "").compareTo(b.item.released ?: "")
            NuvioCExploreQuery.Sort.AZ -> a.item.name.compareTo(b.item.name, ignoreCase = true)
        }
    }

    private suspend fun totalsCached(type: NuvioCExploreType, s: Map<String, String>): Int = total(type, s) ?: 0

    fun pager(f: NuvioCExploreFilters, type: NuvioCExploreType, region: NuvioCExploreRegion, sort: NuvioCExploreQuery.Sort) = Pager(f, type, region, sort)

    // ---- shuffling -----------------------------------------------------------------------------------

    /**
     * One random title for a filter set that passes [accept], or null (nothing left after 5 pages). A pool up to
     * 10,000: a random page, then a random title. Bigger: a decade by its size, then a year by its size (totals
     * cached per filter set), then a random page and title. Every reachable title about equally likely.
     */
    suspend fun draw(
        f: NuvioCExploreFilters,
        type: NuvioCExploreType,
        region: NuvioCExploreRegion,
        accept: suspend (NuvioCExploreTitle) -> Boolean
    ): NuvioCExploreTitle? {
        ensureThemeIds(f.themeValues + f.leaveThemeValues)
        val slices = slicesOf(f, type, region) ?: return null
        val sized = coroutineScope { slices.map { s -> async { total(type, s)?.takeIf { it > 0 }?.let { s to it } } }.awaitAll() }.filterNotNull()
        if (sized.isEmpty()) return null
        repeat(DRAW_PAGES) {
            val (slice, n) = NuvioCExploreQuery.weighted(sized, random) ?: return null
            val (q, reach) = narrow(type, slice, n) ?: return@repeat
            val index = random.nextInt(reach.coerceAtMost(NuvioCExploreQuery.MAX_REACHABLE).coerceAtLeast(1))
            val page = index / NuvioCExploreQuery.PAGE_SIZE + 1
            val items = fetch(type, q + ("page" to page.toString()))?.second ?: return@repeat
            if (items.isEmpty()) return@repeat
            val first = items.getOrNull(index % NuvioCExploreQuery.PAGE_SIZE)
            if (first != null && accept(first)) return first
            for (t in items.shuffled(random)) if (t !== first && accept(t)) return t
        }
        return null
    }

    /** A slice small enough to page through: itself, or a decade / year of it chosen by size. */
    private suspend fun narrow(type: NuvioCExploreType, slice: Map<String, String>, n: Int): Pair<Map<String, String>, Int>? {
        if (n <= NuvioCExploreQuery.MAX_REACHABLE) return slice to n
        val movie = type.movie
        val years = NuvioCExploreQuery.yearsOf(slice, movie, LocalDate.now())
        val decades = (years.first - years.first % 10..years.last step 10).mapNotNull { d -> NuvioCExploreQuery.withinYears(slice, movie, d, d + 9) }
        val (decade, dn) = NuvioCExploreQuery.weighted(sizes(type, decades), random) ?: return null
        if (dn <= NuvioCExploreQuery.MAX_REACHABLE) return decade to dn
        val dYears = NuvioCExploreQuery.yearsOf(decade, movie, LocalDate.now())
        val perYear = dYears.mapNotNull { y -> NuvioCExploreQuery.withinYears(decade, movie, y, y) }
        return NuvioCExploreQuery.weighted(sizes(type, perYear), random) ?: (decade to dn)
    }

    private suspend fun sizes(type: NuvioCExploreType, qs: List<Map<String, String>>): List<Pair<Map<String, String>, Int>> = coroutineScope {
        qs.chunked(4).flatMap { chunk -> chunk.map { q -> async { total(type, q)?.takeIf { it > 0 }?.let { q to it } } }.awaitAll().filterNotNull() }
    }

    // ---- personal filters -------------------------------------------------------------------------

    /** Watched films and started shows (every id form), library + watchlist ids, Trakt hidden. Once per visit. */
    suspend fun personal(): NuvioCExplorePersonal = withContext(Dispatchers.Default) {
        val watched = HashSet<String>()
        withTimeoutOrNull(3_000) { watchProgress.observeWatchedMovieIds().first() }?.let(watched::addAll)
        runCatching { watchProgress.getWatchedShowEpisodes().keys }.getOrNull()?.let(watched::addAll)
        runCatching { watchProgress.getShowIdSiblings() }.getOrNull()?.forEach { (k, v) -> if (k in watched) watched.addAll(v) }
        withTimeoutOrNull(3_000) { watchProgress.allProgress.first() }?.forEach { p ->
            if (p.contentType.equals("series", true) || p.season != null) watched += p.contentId
        }
        val library = HashSet<String>()
        withTimeoutOrNull(4_000) { libraryRepository.libraryItems.first() }.orEmpty().forEach { e ->
            library += e.id
            e.imdbId?.let { library += it }
            e.tmdbId?.let { library += "tmdb:$it" }
        }
        val hidden = HashSet<Int>()
        val traktOn = runCatching { traktAuth.getCurrentAuthState().isAuthenticated }.getOrDefault(false)
        if (traktOn) for (t in listOf("movie", "show")) {
            val r = runCatching { traktAuth.executeAuthorizedRequest { traktApi.getHiddenItems(it, section = "recommendations", type = t) } }.getOrNull()
            r?.takeIf { it.isSuccessful }?.body()?.forEach { h -> (h.movie?.ids?.tmdb ?: h.show?.ids?.tmdb)?.let(hidden::add) }
        }
        NuvioCExplorePersonal(watched, library, hidden, nuvioSyncOnly = !traktOn)
    }

    /** True when the title is in the watched set under any of its ids (IMDb looked up once, cached). */
    suspend fun isWatched(t: NuvioCExploreTitle, p: NuvioCExplorePersonal): Boolean {
        if (p.watched.isEmpty()) return false
        if (t.item.ids().any { it in p.watched }) return true
        val imdb = imdbOf(t) ?: return false
        return imdb in p.watched
    }

    /** IMDb id of a TMDB title (cached; "" stored for none). */
    suspend fun imdbOf(t: NuvioCExploreTitle): String? {
        t.item.imdbId?.let { return it }
        val tmdb = t.item.tmdbId ?: return null
        val key = (if (t.item.isShow) "tv:" else "movie:") + tmdb
        imdbOfTmdb[key]?.let { return it.ifEmpty { null } }
        val found = net.withPermit { runCatching { tmdbService.tmdbToImdb(tmdb, if (t.item.isShow) "tv" else "movie") }.getOrNull() }
        imdbOfTmdb[key] = found ?: ""
        return found
    }

    // ---- seen memory (Roulette's per-profile 30 days, plan L9 "Start over" clears it) ----------------
    private val seenPrefs by lazy { context.getSharedPreferences("nuvio_c_roulette_seen", Context.MODE_PRIVATE) }
    private fun seenKey(identity: String) = "p${com.nuvio.tv.core.nuvioc.NuvioCActiveProfile.id()}:$identity"

    fun seenRecently(item: NuvioCShuffleItem): Boolean {
        val at = seenPrefs.getLong(seenKey(item.identity), 0L)
        return at > 0L && System.currentTimeMillis() - at < SEEN_MS
    }

    fun markSeen(item: NuvioCShuffleItem) {
        val now = System.currentTimeMillis()
        val editor = seenPrefs.edit().putLong(seenKey(item.identity), now)
        val all = seenPrefs.all
        if (all.size > SEEN_CAP) all.entries.filter { (it.value as? Long ?: 0L) < now - SEEN_MS }.forEach { editor.remove(it.key) }
        editor.apply()
    }

    /** Start over: this profile's seen titles are forgotten (Recent spins stay). */
    fun clearSeen() {
        val prefix = "p${com.nuvio.tv.core.nuvioc.NuvioCActiveProfile.id()}:"
        val editor = seenPrefs.edit()
        seenPrefs.all.keys.filter { it.startsWith(prefix) }.forEach { editor.remove(it) }
        editor.apply()
    }

    // ---- the pick ----------------------------------------------------------------------------------

    /**
     * Checks a drawn title and fills in its details. Null = set it aside (watched under its IMDb id, not out to
     * stream yet, or no details anywhere).
     */
    suspend fun check(t: NuvioCExploreTitle, watched: Set<String>, region: NuvioCExploreRegion): NuvioCExplorePick? {
        val item = t.item
        val imdb = imdbOf(t)
        if (imdb != null && imdb in watched) return null
        val openId = imdb ?: item.id
        if (!isOut(item, imdb, region)) return null
        val meta = withTimeoutOrNull(6_000) { metaRepository.getMetaFromPrimaryAddon(item.type, openId).first { it !is NetworkResult.Loading } }
        val m = (meta as? NetworkResult.Success)?.data
        if (m == null && item.poster == null && item.description == null) return null
        val filled = item.copy(
            id = openId,
            imdbId = imdb ?: m?.imdbId,
            name = m?.name?.takeIf { it.isNotBlank() } ?: item.name,
            poster = m?.poster ?: item.poster,
            background = m?.background ?: item.background,
            logo = m?.logo ?: item.logo,
            description = m?.description?.takeIf { it.isNotBlank() } ?: item.description,
            year = m?.releaseInfo?.take(4) ?: item.year,
            genres = m?.genres?.takeIf { it.isNotEmpty() }?.map(::normalizeShuffleGenre) ?: item.genres
        )
        return NuvioCExplorePick(t.copy(item = filled), runtime = m?.runtime)
    }

    /** Shows: first aired by today. Films: over 9 months old counts as out; newer ones need a digital date by today. */
    private suspend fun isOut(item: NuvioCShuffleItem, imdb: String?, region: NuvioCExploreRegion): Boolean {
        val today = LocalDate.now()
        val date = item.released?.let { runCatching { LocalDate.parse(it.take(10)) }.getOrNull() }
        if (item.isShow) return date == null || !date.isAfter(today)
        val year = item.year?.toIntOrNull()
        if (date != null && date.isBefore(today.minusDays(OUT_AFTER_DAYS))) return true
        if (date == null && year != null && year < today.year - 1) return true
        if (date != null && date.isAfter(today)) return false
        val tmdb = item.tmdbId ?: imdb?.let { net.withPermit { tmdbService.imdbToTmdb(it, "movie") } } ?: return date == null
        val dates = runCatching { net.withPermit { tmdbCalendar.film(tmdb.toLong(), region.releaseRegion) } }.getOrNull() ?: return true
        val digital = dates.entries.firstOrNull { it.kind == CalendarEntryKind.MOVIE_DIGITAL }?.airDate
            ?.let { runCatching { LocalDate.parse(it.take(10)) }.getOrNull() }
        return digital != null && !digital.isAfter(today)
    }

    /** Spin similar: TMDB recommendations for [item] as titles (no TMDB id = none). */
    suspend fun similar(item: NuvioCShuffleItem): List<NuvioCExploreTitle> {
        val id = item.tmdbId ?: return emptyList()
        val type = if (item.isShow) com.nuvio.tv.domain.model.ContentType.SERIES else com.nuvio.tv.domain.model.ContentType.MOVIE
        return runCatching { tmdbMetadata.fetchMoreLikeThis(id.toString(), type, maxItems = 20) }.getOrNull().orEmpty()
            .mapNotNull { m -> NuvioCExploreRules.itemOf(m)?.let { NuvioCExploreTitle(it) } }
    }

    // ---- searches (Theme keywords, People, Studio): plan A3, 400 ms pause in the dialog -------------
    private val searchCache = HashMap<String, List<NuvioCExploreNamed>>()

    /** [what] = keyword, person or company. */
    suspend fun searchNamed(what: String, text: String): List<NuvioCExploreNamed> {
        val q = text.trim()
        if (q.length < 2) return emptyList()
        val key = "$what|${q.lowercase()}"
        synchronized(searchCache) { searchCache[key] }?.let { return it }
        val found = runCatching {
            val body = net.withPermit { api.search(what, mapOf("api_key" to tmdbService.apiKey(), "query" to q, "include_adult" to "false")) }
                .takeIf { it.isSuccessful }?.body()?.use { it.string() } ?: return@runCatching null
            json.parseToJsonElement(body).jsonObject["results"]?.jsonArray.orEmpty().mapNotNull { e ->
                val o = e as? JsonObject ?: return@mapNotNull null
                val id = (o["id"] as? JsonPrimitive)?.intOrNull ?: return@mapNotNull null
                val name = (o["name"] as? JsonPrimitive)?.contentOrNull?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
                NuvioCExploreNamed(id, name)
            }.take(20)
        }.getOrNull() ?: return emptyList()
        synchronized(searchCache) { searchCache[key] = found }
        return found
    }

    // ---- TMDB ----------------------------------------------------------------------------------------

    /** (total results, titles of that page); null = error. */
    private suspend fun fetch(type: NuvioCExploreType, q: Map<String, String>): Pair<Int, List<NuvioCExploreTitle>>? = runCatching {
        val body = net.withPermit { api.discover(type.tmdb, q + ("api_key" to tmdbService.apiKey())) }
            .takeIf { it.isSuccessful }?.body()?.use { it.string() } ?: return@runCatching null
        val root = json.parseToJsonElement(body).jsonObject
        val total = root["total_results"]?.jsonPrimitive?.intOrNull ?: 0
        val results = root["results"]?.jsonArray.orEmpty().mapNotNull { (it as? JsonObject)?.toTitle(type) }
        total to results
    }.onFailure { Log.w(TAG, "discover failed: ${it.message}") }.getOrNull()

    private fun JsonObject.toTitle(type: NuvioCExploreType): NuvioCExploreTitle? {
        fun s(k: String) = (this[k] as? JsonPrimitive)?.contentOrNull?.takeIf { it.isNotBlank() && it != "null" }
        val id = (this["id"] as? JsonPrimitive)?.intOrNull ?: return null
        val name = s("title") ?: s("name") ?: return null
        val released = s("release_date") ?: s("first_air_date")
        val genreIds = (this["genre_ids"] as? JsonArray).orEmpty().mapNotNull { it.jsonPrimitive.intOrNull }
        val item = NuvioCShuffleItem(
            id = "tmdb:$id",
            type = if (type.movie) "movie" else "series",
            name = name,
            poster = s("poster_path")?.let { "https://image.tmdb.org/t/p/w342$it" },
            background = s("backdrop_path")?.let { "https://image.tmdb.org/t/p/w1280$it" },
            description = s("overview"),
            year = released?.take(4),
            released = released,
            genres = genreIds.mapNotNull { NuvioCExploreRules.GENRE_NAMES[it] },
            tmdbId = id,
            from = "tmdb",
            score = s("vote_average")?.toFloatOrNull()
        )
        return NuvioCExploreTitle(
            item = item,
            genreIds = genreIds.toSet(),
            votes = (this["vote_count"] as? JsonPrimitive)?.intOrNull ?: 0,
            popularity = s("popularity")?.toFloatOrNull() ?: 0f,
            language = s("original_language"),
            countries = (this["origin_country"] as? JsonArray).orEmpty().mapNotNull { (it as? JsonPrimitive)?.contentOrNull }
        )
    }

    companion object {
        private const val TAG = "NuvioCExplore"
        private const val TOTALS_MS = 24 * 60 * 60 * 1000L
        private const val SEEN_MS = 30L * 24 * 60 * 60 * 1000
        private const val SEEN_CAP = 3000
        private const val OUT_AFTER_DAYS = 270L
        const val DRAW_PAGES = 5
    }
}
