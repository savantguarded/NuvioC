package com.nuvio.tv.data.nuvioc

// [fork] Nuvio C round 109 CONCIERGE_109: gathers what Concierge chooses from and keeps the day's choice.
//  - Your side: Insights' history, ratings from every service and title facts (NuvioCTasteRepository.conciergeSource),
//    plus scores given on the Concierge page by a profile with no tracker.
//  - The titles to choose from: TMDB lists (what people who liked your favourites also liked, little-known, new at home,
//    well loved outside your usual) and your Library. Lists are kept for days, title facts for two months.
//  - The choice itself is NuvioCConciergeEngine, on the TV. One file per profile keeps the day's set, so Home and the
//    page only read; a second, tiny file holds what the bar on Home shows.
//  - Round 124: tomorrow's page is made while today's is read, so a cold start opens on a finished one. A page still being
//    made shows its rows as they come.
// Nothing runs while a film plays; the daily work waits its turn behind Home (NuvioCStartupQueue).

import android.content.Context
import android.util.Log
import com.nuvio.tv.NuvioCFeatures
import com.nuvio.tv.core.NuvioCPlayback
import com.nuvio.tv.core.network.NetworkResult
import com.nuvio.tv.core.nuvioc.NuvioCConcierge140
import com.nuvio.tv.core.nuvioc.NuvioCConciergeEngine
import com.nuvio.tv.core.nuvioc.NuvioCConciergeEngine.Evidence
import com.nuvio.tv.core.nuvioc.NuvioCConciergeEngine.Fact
import com.nuvio.tv.core.nuvioc.NuvioCConciergeEngine.Kind
import com.nuvio.tv.core.nuvioc.NuvioCConciergeEngine.Named
import com.nuvio.tv.core.nuvioc.NuvioCConciergeEngine.Pick
import com.nuvio.tv.core.nuvioc.NuvioCConciergeEngine.Role
import com.nuvio.tv.core.nuvioc.NuvioCConciergeEngine.Scored
import com.nuvio.tv.core.nuvioc.NuvioCConciergeEngine.Signal
import com.nuvio.tv.core.nuvioc.NuvioCConciergeEngine.Steer
import com.nuvio.tv.core.nuvioc.NuvioCConciergeRows119
import com.nuvio.tv.core.nuvioc.NuvioCConciergeRows124
import com.nuvio.tv.core.nuvioc.NuvioCRound129Rules
import com.nuvio.tv.core.nuvioc.NuvioCConciergeThemes
import com.nuvio.tv.core.nuvioc.NuvioCConciergeWords112
import com.nuvio.tv.core.nuvioc.NuvioCRound107Rules
import com.nuvio.tv.core.nuvioc.NuvioCWeather90
import com.nuvio.tv.core.nuvioc.NuvioCRound107Rules.Rated
import com.nuvio.tv.core.profile.ProfileManager
import com.nuvio.tv.core.tmdb.TmdbService
import com.nuvio.tv.domain.repository.LibraryRepository
import com.nuvio.tv.domain.repository.MetaRepository
import com.nuvio.tv.domain.repository.WatchProgressRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.Serializable
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject
import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.QueryMap
import java.io.File
import java.time.LocalDate
import java.time.ZoneId
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Named as InjectNamed
import javax.inject.Singleton
import kotlin.math.abs
import kotlin.math.ln

internal interface NuvioCConciergeTmdbApi {
    @GET("{type}/{id}")
    suspend fun details(@Path("type") type: String, @Path("id") id: Int, @QueryMap query: Map<String, String>): Response<ResponseBody>

    @GET("{type}/{id}/recommendations")
    suspend fun related(@Path("type") type: String, @Path("id") id: Int, @QueryMap query: Map<String, String>): Response<ResponseBody>

    @GET("discover/{type}")
    suspend fun discover(@Path("type") type: String, @QueryMap query: Map<String, String>): Response<ResponseBody>

    @GET("search/keyword")
    suspend fun keyword(@QueryMap query: Map<String, String>): Response<ResponseBody>

    @GET("person/{id}/{kind}")
    suspend fun credits(@Path("id") id: Int, @Path("kind") kind: String, @QueryMap query: Map<String, String>): Response<ResponseBody>
}

/** One slice of the bar on Home. */
@Serializable
data class NuvioCConciergeStripItem(
    val key: String,
    val name: String,
    val backdrop: String?,
    val logo: String?,
    val role: String,
    val line: String,
    /** Round 112: year, length, genres. */
    val facts: String = "",
    /** Round 119: a film's IMDb id, to leave it out once seen. */
    val imdb: String = ""
)

@Serializable
data class NuvioCConciergeStrip(val title: String, val items: List<NuvioCConciergeStripItem>, val shows: Boolean = false, /** Round 119: the day it stands for. */ val day: String = "")

/** One title as the page shows it. */
data class NuvioCConciergeCard(val fact: Fact, val role: Role?, val reason: String?, val evidence: List<Evidence>)
data class NuvioCConciergeRow(val id: String, val title: String, val cards: List<NuvioCConciergeCard>, val rate: Boolean = false, /** Round 140: the small line beside its name, when the row brings its own. */ val note: String = "")
/** [five] is what the bar on Home shows; [more] are the day's further sets, after them on the page. */
data class NuvioCConciergeSide(val five: List<NuvioCConciergeCard>, val rows: List<NuvioCConciergeRow>, val more: List<NuvioCConciergeCard> = emptyList())

enum class NuvioCConciergeStage { LOADING, FIRST_VISIT, READY, FAILED }

data class NuvioCConciergeState(
    val profile: Int = -1,
    val stage: NuvioCConciergeStage = NuvioCConciergeStage.LOADING,
    val films: NuvioCConciergeSide = NuvioCConciergeSide(emptyList(), emptyList()),
    val shows: NuvioCConciergeSide = NuvioCConciergeSide(emptyList(), emptyList()),
    /** 0..1 while the first set is being put together. */
    val progress: Float = 0f,
    /** Round 119: today's picks are here, the rows under them are still being made. */
    val filling: Boolean = false
) {
    fun side(shows: Boolean) = if (shows) this.shows else films
}

@Singleton
class NuvioCConcierge @Inject constructor(
    @ApplicationContext private val context: Context,
    @InjectNamed("tmdb") tmdbRetrofit: Retrofit,
    private val tmdbService: TmdbService,
    private val taste: NuvioCTasteRepository,
    private val ratings: NuvioCRatingService,
    private val profiles: ProfileManager,
    private val library: LibraryRepository,
    private val watchProgress: WatchProgressRepository,
    private val metaRepository: MetaRepository
) {
    // ---- what is kept on the TV ----
    @Serializable private data class SavedEvidence(val kind: String, val title: String, val score: Int? = null, val detail: String? = null)
    @Serializable private data class SavedCard(val key: String, val score: Double = 0.0, val ev: List<SavedEvidence> = emptyList())
    @Serializable private data class SavedPick(val key: String, val role: String)
    @Serializable private data class SavedRow(val id: String, val title: String, val keys: List<String>, val rate: Boolean = false, val why: String? = null, val note: String = "")
    @Serializable private data class SavedSide(
        val five: List<SavedPick> = emptyList(),
        val rows: List<SavedRow> = emptyList(),
        val pool: List<SavedCard> = emptyList(),
        val saved: List<String> = emptyList(),
        val usual: List<String> = emptyList(),
        val more: List<SavedPick> = emptyList(), // round 110: sets two to four
        val next: List<SavedPick> = emptyList() // round 119: the fives of the next two days, chosen ahead
    )
    @Serializable private data class MyScore(val key: String, val score: Int, val at: Long)
    @Serializable private data class DayFile(
        val v: Int = VERSION,
        val day: String = "",
        val films: SavedSide = SavedSide(),
        val shows: SavedSide = SavedSide(),
        /** Title key -> the last day it was in the five. */
        val shown: Map<String, String> = emptyMap(),
        /** Title key -> rests until (ms); [FOREVER] = "Not for me". */
        val hidden: Map<String, Long> = emptyMap(),
        val scores: List<MyScore> = emptyList(),
        val themes: Map<String, String> = emptyMap(),
        /** First visit skipped: choose from what nearly everyone rates highly. */
        val skipped: Boolean = false,
        /** Round 110: the same for titles shown in the later sets; they rest for days, not weeks. */
        val shownMore: Map<String, String> = emptyMap(),
        /** Round 119: subject -> the last day it had a row; title key -> the last day it stood in one; title key -> the last day a "because" row was built on it. */
        val rowsShown: Map<String, String> = emptyMap(),
        val inRows: Map<String, String> = emptyMap(),
        val seeds: Map<String, String> = emptyMap(),
        /** The rules this day was chosen by; another number = choose again. */
        val rules: Int = 0,
        /** Round 124: a score or a "Not for me" came in after tomorrow's page was made, so that one is made again. */
        val redo: Boolean = false,
        /** Round 140 CONCIERGE_PICKS_140: every title that has been in front of this profile, on the bar or on the page. */
        val memory: Map<String, NuvioCConcierge140.Seen> = emptyMap()
    )
    @Serializable private data class Light(val id: Int, val vote: Double = 0.0, val votes: Int = 0, val genres: List<Int> = emptyList(), val date: String? = null)
    @Serializable private data class LightList(val at: Long, val items: List<Light>)

    private val api = tmdbRetrofit.create(NuvioCConciergeTmdbApi::class.java)
    private val json = Json { ignoreUnknownKeys = true; isLenient = true; encodeDefaults = false }
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val work = Mutex()
    private val fileLock = Any()

    private val factsFile get() = File(context.filesDir, "nuvio_c_concierge_facts.json")
    private val listsFile get() = File(context.filesDir, "nuvio_c_concierge_lists.json")
    private fun dayFile(profile: Int) = File(context.filesDir, "nuvio_c_concierge_p$profile.json")
    private fun stripFile(profile: Int) = File(context.filesDir, "nuvio_c_concierge_strip_p$profile.json")
    /** Round 119: the bars of the next two days, five after five. */
    private fun nextFile(profile: Int) = File(context.filesDir, "nuvio_c_concierge_next_p$profile.json")

    /** Round 124: tomorrow's page, whole. */
    private fun aheadFile(profile: Int) = File(context.filesDir, "nuvio_c_concierge_ahead_p$profile.json")

    @Volatile private var facts: ConcurrentHashMap<String, Fact>? = null
    @Volatile private var lists: ConcurrentHashMap<String, LightList>? = null
    @Volatile private var kept: Pair<Int, DayFile>? = null
    @Volatile private var started = false

    private val _state = MutableStateFlow(NuvioCConciergeState())
    /** What the page shows, for the active profile. */
    val state: StateFlow<NuvioCConciergeState> = _state.asStateFlow()

    private val saved = MutableStateFlow<Pair<Int, NuvioCConciergeStrip?>>(-1 to null)
    private val _strip = MutableStateFlow<NuvioCConciergeStrip?>(null)

    /** Follows the active profile: its settings and what its bar on Home shows (from the small file, no requests). */
    fun start() {
        if (started) return
        started = true
        scope.launch {
            var last: Int? = null
            profiles.activeProfileId.collect { id ->
                if (last != null && last != id) moves.incrementAndGet() // round 124: what is being made for the other profile stops
                last = id
                NuvioCConciergePrefs.reload(context, id)
                saved.value = id to loadStrip(id)
                turnOver()
                if (_state.value.profile != id) _state.value = NuvioCConciergeState(profile = id)
            }
        }
        scope.launch { // the set turns over at 05:00 also when the app is left on
            while (true) {
                delay(30 * 60_000L)
                turnOver()
                if (!NuvioCPlayback.active && !pageOpen && NuvioCConciergePrefs.config.value.let { it.home || it.menu } && due()) runCatching { refresh() }
            }
        }
        scope.launch {
            combine(saved, NuvioCConciergePrefs.config, profiles.activeProfileId) { s, c, id -> s.second?.takeIf { c.home && s.first == id && it.items.size >= 3 } }
                .collect { _strip.value = it; NuvioCConciergeBar.strip.value = it }
        }
    }

    private fun loadStrip(profile: Int): NuvioCConciergeStrip? = runCatching {
        stripFile(profile).takeIf { it.exists() }?.readText()?.let { json.decodeFromString<NuvioCConciergeStrip>(it) }
    }.getOrNull()

    // ---- round 119 CONCIERGE_READY_119: the bar is new from the first look of the day ------------------------

    private val turning = Mutex()

    /** A new day: the bar chosen for it earlier takes over, from a small file, with no request. Titles seen since are left out. */
    private suspend fun turnOver() {
        if (!NuvioCFeatures.CONCIERGE_READY_119) return
        turning.withLock {
            withContext(Dispatchers.IO) {
                val profile = profiles.activeProfileId.value
                val today = today().toString()
                loadStrip(profile)?.takeIf { it.day == today }?.let { here ->
                    // round 129 CONCIERGE_FIVE_129: a bar that came up short is made whole, tried once a day
                    if (!NuvioCFeatures.CONCIERGE_FIVE_129 || here.items.size >= BAR || topped == profile to today) return@withContext
                    topped = profile to today
                    val full = here.copy(items = topUp(profile, here.items, here.shows))
                    if (full.items.size == here.items.size) return@withContext
                    synchronized(fileLock) { write(stripFile(profile), json.encodeToString(full)) }
                    if (profiles.activeProfileId.value == profile) saved.value = profile to full
                    return@withContext
                }
                val next = runCatching { nextFile(profile).takeIf { it.exists() }?.readText()?.let { json.decodeFromString<NuvioCConciergeStrip>(it) } }.getOrNull() ?: return@withContext
                val seen = withTimeoutOrNull(1_500) { watchProgress.observeWatchedMovieIds().first() }.orEmpty()
                val open = next.items.filter { it.imdb.isEmpty() || it.imdb !in seen }
                val five = open.take(BAR).let { if (NuvioCFeatures.CONCIERGE_FIVE_129 && it.size < BAR) topUp(profile, it, next.shows) else it }
                if (five.size < 3) return@withContext
                val strip = next.copy(items = five, day = today)
                synchronized(fileLock) {
                    write(stripFile(profile), json.encodeToString(strip))
                    write(nextFile(profile), json.encodeToString(next.copy(items = open.drop(BAR))))
                }
                if (profiles.activeProfileId.value == profile) saved.value = profile to strip
            }
        }
    }

    @Volatile private var topped: Pair<Int, String>? = null

    /** Round 129: [have] with the next best of what is kept on the TV, up to five; no request. */
    private suspend fun topUp(profile: Int, have: List<NuvioCConciergeStripItem>, onShows: Boolean): List<NuvioCConciergeStripItem> {
        val idle = facts == null && !pageOpen && !work.isLocked
        val f = day(profile)
        val seen = withTimeoutOrNull(1_500) { watchProgress.observeWatchedMovieIds().first() }.orEmpty()
        val now = System.currentTimeMillis()
        val side = if (onShows) f.shows else f.films
        val taken = have.map { it.key }.toSet() + side.five.map { it.key } // what stood in the last page's five is not new
        val spare = side.more + side.pool.filter { it.ev.isNotEmpty() }.map { SavedPick(it.key, Role.NEXT.name) }
        val fit = NuvioCRound129Rules.spare(spare.map { it.key }, taken) { k -> (f.hidden[k] ?: 0L) < now && factMap()[k]?.let { it.imdb == null || it.imdb !in seen } == true }.take(BAR - have.size).toSet()
        val cards = view(side.copy(five = spare.filter { it.key in fit }.distinctBy { it.key }, more = emptyList(), rows = emptyList())).five
        val all = have + cards.mapNotNull { stripItem(it, today()) }
        if (idle && !pageOpen && !work.isLocked) { facts = null; kept = null } // nothing of it stays in memory but the bar
        return all.take(BAR)
    }

    /** The app came back to the front (a TV that slept keeps it running): a new day turns over now, and its rows are made a little later. */
    fun wake() {
        if (!NuvioCFeatures.CONCIERGE_READY_119 || !started) return
        scope.launch {
            turnOver()
            delay(90_000)
            if (!NuvioCPlayback.active && !pageOpen && NuvioCConciergePrefs.config.value.let { it.home || it.menu } && due()) runCatching { refresh() }
        }
    }

    /** The five already promised for [today]: what the bar shows, or the ones chosen ahead. */
    private fun promised(s: SavedSide, show: Boolean, profile: Int, today: LocalDate): List<SavedPick> {
        val bar = loadStrip(profile)?.takeIf { it.day == today.toString() && it.shows == show }?.items.orEmpty().map { SavedPick(it.key, it.role) }.filter { it.key.startsWith(if (show) "tv:" else "movie:") }
        return bar.ifEmpty { s.next.take(BAR) }
    }

    /** What the page can show of a new day before its rows are made; null = nothing was chosen ahead. */
    private fun early(f: DayFile, profile: Int, today: LocalDate): DayFile? {
        if (!NuvioCFeatures.CONCIERGE_READY_119 || f.rules != RULES || f.day == today.toString()) return null
        val now = System.currentTimeMillis()
        fun side(s: SavedSide, show: Boolean) = s.copy(five = promised(s, show, profile, today).filter { (f.hidden[it.key] ?: 0L) < now }, more = emptyList(), rows = emptyList())
        return f.copy(films = side(f.films, false), shows = side(f.shows, true)).takeIf { it.films.five.size >= 3 || it.shows.five.size >= 3 }
    }

    // ---- round 124 CONCIERGE_AHEAD_124: tomorrow's page, made today ------------------------------------------

    /** Counts profile changes. A set being made for the profile that left is dropped, so the next one doesn't wait for it. */
    private val moves = java.util.concurrent.atomic.AtomicInteger(0)
    private class Moved : Exception("another profile")

    /** What today's page holds so far, while the rest is still being made. */
    @Volatile private var partial: Pair<Int, DayFile>? = null
    /** Titles taken off the page (rated, hidden) while a set is being made. */
    private val dropped: MutableSet<String> = ConcurrentHashMap.newKeySet()

    private fun readAhead(profile: Int): DayFile? = runCatching {
        aheadFile(profile).takeIf { it.exists() }?.readText()?.let { json.decodeFromString<DayFile>(it) }
    }.getOrNull()?.takeIf { it.v == VERSION && it.rules == RULES && it.day.isNotEmpty() }

    /** Something is left to make: today's page, or tomorrow's. */
    private fun due(): Boolean {
        val profile = profiles.activeProfileId.value
        val f = day(profile)
        val today = today().toString()
        return f.day != today || (NuvioCFeatures.CONCIERGE_AHEAD_124 && (f.redo || (readAhead(profile)?.day ?: "") <= today))
    }

    /** A new day: the page made for it takes over, with no request. False = there is none, or today's is here already. */
    private suspend fun adopt(profile: Int): Boolean {
        if (!NuvioCFeatures.CONCIERGE_AHEAD_124) return false
        return turning.withLock {
            withContext(Dispatchers.IO) {
                val today = today()
                val now = day(profile)
                if (now.rules != RULES || now.day == today.toString()) return@withContext false
                val a = readAhead(profile)?.takeIf { it.day <= today.toString() && it.day >= today.minusDays(AHEAD_KEEPS).toString() } ?: return@withContext false
                val seen = withTimeoutOrNull(1_500) { watchProgress.observeWatchedMovieIds().first() }.orEmpty()
                val f = adopted(a, now, today, seen)
                if (f.films.five.size < 3 && f.shows.five.size < 3) return@withContext false
                save(profile, f)
                runCatching { aheadFile(profile).delete() }
                if (profiles.activeProfileId.value == profile) bars(profile, f, view(f.films), view(f.shows)) // Home's bar and the next two follow this page
                true
            }
        }
    }

    /** [a], made for its own day, as the page of [today]: without what you hid or saw since, and without rows that only fitted that day. */
    private fun adopted(a: DayFile, now: DayFile, today: LocalDate, seen: Set<String>): DayFile {
        val made = LocalDate.parse(a.day)
        val ms = System.currentTimeMillis()
        fun hidden(key: String) = (now.hidden[key] ?: 0L) > ms
        fun open(key: String) = !hidden(key) && (key.startsWith("tv:") || factMap()[key]?.imdb?.let { it in seen } != true)
        fun side(s: SavedSide): SavedSide {
            val taken = HashSet<String>()
            val five = (s.five + s.more).filter { open(it.key) }.distinctBy { it.key }
            val top = five.take(BAR).onEach { taken += it.key }
            val rows = s.rows.filter { NuvioCConciergeRows124.stands(it.id, made, today) }.mapNotNull { r ->
                val own = r.rate || r.id == "left" || r.id == NuvioCConciergeRows124.AGAIN // titles you have seen, on purpose
                val spec = NuvioCConciergeRows119.spec(r.id)?.takeIf { it.kind == NuvioCConciergeRows119.Kind.MOMENT }
                r.copy(title = spec?.let { NuvioCConciergeRows119.name(it, today) } ?: r.title, keys = r.keys.filter { it !in taken && if (own) !hidden(it) else open(it) }).takeIf { it.keys.size >= 3 }
            }
            return s.copy(five = top, more = five.drop(BAR), rows = rows, next = s.next.filter { open(it.key) })
        }
        val day = today.toString()
        fun dated(m: Map<String, String>) = m.mapValues { if (it.value == a.day) day else it.value }
        return a.copy(
            day = day, films = side(a.films), shows = side(a.shows), hidden = now.hidden, scores = now.scores, skipped = now.skipped, redo = false, memory = NuvioCConcierge140.mark(now.memory, (a.films.five + a.shows.five).map { it.key }, today), // round 140
            shown = dated(a.shown), shownMore = dated(a.shownMore), rowsShown = dated(a.rowsShown), inRows = dated(a.inRows), seeds = dated(a.seeds), themes = dated(a.themes)
        )
    }

    /** Makes the page of the day after [today], quietly, unless it is there. Never while the page is open. */
    private suspend fun ahead(profile: Int, today: LocalDate) {
        if (!NuvioCFeatures.CONCIERGE_AHEAD_124 || pageOpen) return
        val file = day(profile)
        if (file.day != today.toString() || (file.films.five.isEmpty() && file.shows.five.isEmpty())) return
        val tomorrow = today.plusDays(1)
        if (!file.redo && readAhead(profile)?.day == tomorrow.toString()) return
        val built = make { build(profile, tomorrow, file, quiet = true) }?.takeIf { it.films.five.isNotEmpty() || it.shows.five.isNotEmpty() } ?: return
        withContext(Dispatchers.IO) {
            synchronized(fileLock) { write(aheadFile(profile), json.encodeToString(built)) }
            // a score given meanwhile is not in it yet
            val now = day(profile)
            if (now.redo && dropped.isEmpty()) save(profile, now.copy(redo = false))
        }
    }

    private suspend fun make(block: suspend () -> DayFile?): DayFile? = try {
        dropped.clear()
        withContext(Dispatchers.IO) { block() }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.w(TAG, "Concierge build failed: ${e.message}")
        null
    }

    /** What you did on the page while [f] was being made is kept. */
    private fun carried(f: DayFile, profile: Int): DayFile {
        if (!NuvioCFeatures.CONCIERGE_AHEAD_124) return f
        val now = day(profile)
        return dropped.toList().fold(f.copy(hidden = f.hidden + now.hidden, scores = now.scores, memory = now.memory + f.memory.filterValues { it.day == f.day })) { d, key -> without(d, key) }
    }

    /** Shows the part of today's page that is ready. A page made ahead stays out of sight. */
    private fun part(profile: Int, day: LocalDate, old: DayFile, films: SavedSide?, shows: SavedSide?) {
        if (!NuvioCFeatures.CONCIERGE_AHEAD_124 || day != today()) return
        val base = early(old, profile, day) ?: old.copy(films = SavedSide(), shows = SavedSide())
        val f = carried(base.copy(day = day.toString(), films = films ?: base.films, shows = shows ?: base.shows), profile)
        if (f.films.five.isEmpty() && f.shows.five.isEmpty()) return
        partial = profile to f
        if (pageOpen) show(profile, f, filling = true)
    }

    // ---- opening and building ------------------------------------------------------------------------------

    /** The page opened: the kept set at once; a new one is put together when the day turned over. */
    suspend fun open() {
        start()
        pageOpen = true
        val profile = profiles.activeProfileId.value
        if (NuvioCFeatures.CONCIERGE_AHEAD_124) { turnOver(); adopt(profile) } // round 124: the page made for today, if there is one
        val file = withContext(Dispatchers.IO) { day(profile) }
        val have = file.rules == RULES && (file.films.five.isNotEmpty() || file.shows.five.isNotEmpty())
        val today = today()
        if (NuvioCFeatures.CONCIERGE_READY_119 && file.day != today.toString()) { // round 119: never yesterday's page
            turnOver()
            val early = partial?.takeIf { it.first == profile && it.second.day == today.toString() }?.second ?: if (have) early(file, profile, today) else null
            if (early != null) withContext(Dispatchers.IO) { show(profile, early, filling = true) } else _state.value = NuvioCConciergeState(profile = profile)
            ensure(quiet = false)
            return
        }
        if (have) withContext(Dispatchers.IO) { publish(profile, file) }
        else _state.value = NuvioCConciergeState(profile = profile)
        ensure(quiet = have)
    }

    /** Puts together today's set when there is none yet. [quiet]: behind Home, one or two requests at a time. */
    suspend fun ensure(quiet: Boolean, force: Boolean = false): Unit = work.withLock {
        // round 124: the profile changed while its set was being made and the page is waiting: once more, for the new one
        var turns = 0
        var again = once(quiet, force)
        while (again && pageOpen && turns < 2) { turns++; again = once(quiet, force) }
        // round 129: given up on for now: the page says no longer that more is coming
        if (NuvioCFeatures.CONCIERGE_BUILDING_129 && again && _state.value.filling) _state.value = _state.value.copy(filling = false)
        Unit
    }

    /** True = another profile took over meanwhile. */
    private suspend fun once(quiet: Boolean, force: Boolean): Boolean {
        val profile = profiles.activeProfileId.value
        val today = today()
        val from = moves.get()
        if (!force) adopt(profile)
        val file = withContext(Dispatchers.IO) { day(profile) }
        if (!force && file.rules == RULES && file.day == today.toString() && (file.films.five.isNotEmpty() || file.shows.five.isNotEmpty())) {
            // the page is waiting and has not been given this one yet
            if (NuvioCFeatures.CONCIERGE_AHEAD_124 && pageOpen && _state.value.let { it.profile != profile || it.stage != NuvioCConciergeStage.READY || it.filling }) withContext(Dispatchers.IO) { publish(profile, file) }
            ahead(profile, today)
            return false
        }
        partial = null
        val built = make { build(profile, today, file, quiet) }?.let { carried(it, profile) }
        val part = partial?.takeIf { it.first == profile }?.second
        partial = null
        if (profiles.activeProfileId.value != profile) return true
        if (NuvioCFeatures.CONCIERGE_AHEAD_124 && moves.get() != from) return true
        when {
            built != null && (built.films.five.isNotEmpty() || built.shows.five.isNotEmpty()) -> { save(profile, built.copy(redo = false)); publish(profile, built); if (quiet) ahead(profile, today) }
            built != null -> { save(profile, built); _state.value = NuvioCConciergeState(profile, NuvioCConciergeStage.FIRST_VISIT) }
            part != null && pageOpen -> show(profile, part, filling = false) // round 124: it broke off halfway; what is there stays for this visit
            file.films.five.isEmpty() && file.shows.five.isEmpty() -> _state.value = NuvioCConciergeState(profile, NuvioCConciergeStage.FAILED)
            // round 119: no connection: the page keeps what it has rather than waiting for ever
            NuvioCFeatures.CONCIERGE_READY_119 && pageOpen -> if (_state.value.stage == NuvioCConciergeStage.READY) _state.value = _state.value.copy(filling = false) else publish(profile, file)
        }
        return false
    }

    @Volatile private var pageOpen = false

    /** The daily set, put together quietly behind Home; nothing of it stays in memory but the bar. */
    suspend fun refresh() {
        ensure(quiet = true)
        if (!pageOpen) release()
    }

    /** Round 140: titles that were on screen during this visit, kept until it ends. */
    private val looked: MutableSet<String> = ConcurrentHashMap.newKeySet()

    /** Round 140 CONCIERGE_PICKS_140: these cards have been in front of you. */
    fun saw(keys: List<String>) { if (NuvioCFeatures.CONCIERGE_PICKS_140) looked += keys }

    /** They rest from tomorrow on; when tomorrow's page holds one of them it is made again. */
    private fun remember140(profile: Int) {
        val keys = looked.toSet()
        looked.clear()
        if (keys.isEmpty() || profile < 0 || profiles.activeProfileId.value != profile) return
        val f = day(profile)
        val memory = NuvioCConcierge140.mark(f.memory, keys, today())
        if (memory == f.memory) return
        val ahead = readAhead(profile)?.let { a -> (a.films.five + a.films.more + a.shows.five + a.shows.more).map { it.key } + (a.films.rows + a.shows.rows).filter { !it.rate }.flatMap { it.keys } }.orEmpty()
        save(profile, f.copy(memory = memory, redo = f.redo || ahead.any { it in keys }))
    }

    /** The page left the screen: a minute later the title facts go, unless it is back. What it shows stays. */
    fun leave() {
        pageOpen = false
        val whose = _state.value.profile
        scope.launch {
            withContext(Dispatchers.IO) { remember140(whose) } // round 140
            delay(60_000)
            // round 124: a visit is often what made today's page, or what brought a new score: tomorrow's is made after it
            if (NuvioCFeatures.CONCIERGE_AHEAD_124 && !pageOpen && !NuvioCPlayback.active && !work.isLocked && due()) runCatching { ensure(quiet = true) }
            if (!pageOpen && !work.isLocked) { facts = null; lists = null }
        }
    }

    /** The page closed for good: title facts leave memory (they stay on disk). */
    fun close() { pageOpen = false; release() }

    private fun release() {
        if (work.isLocked) return
        facts = null
        lists = null
        kept = null
        _state.value = NuvioCConciergeState(profile = profiles.activeProfileId.value)
    }

    private fun today(): LocalDate = NuvioCConciergeEngine.dayOf(System.currentTimeMillis(), ZoneId.systemDefault())

    private class Mine(val films: List<Signal>, val shows: List<Signal>, val rated: Int, val seenImdb: Set<String>, val seen: Set<String>, val left: List<String>, val unrated: List<String>, val source: NuvioCTasteRepository.ConciergeSource, /** Round 124: goes into every draw, so two profiles with the same favourites get different titles. */ val who: String, /** Round 140: how much of what you liked is anime: films, shows. */ val anime: Pair<Double, Double> = 0.0 to 0.0) {
        fun anime(show: Boolean) = if (show) anime.second else anime.first
    }

    private suspend fun build(profile: Int, today: LocalDate, old: DayFile, quiet: Boolean): DayFile? = coroutineScope {
        val net = if (NuvioCFeatures.CONCIERGE_AHEAD_124) Net(Semaphore(5), quiet, moves.get()) else Net(Semaphore(if (quiet) 2 else 5), quiet)
        val now = System.currentTimeMillis()
        val config = NuvioCConciergePrefs.read(context, profile)
        val me = mine(old, net, now, if (NuvioCFeatures.CONCIERGE_OWN_DICE_124) "p$profile|" else "")
        if (NuvioCFeatures.CONCIERGE_AHEAD_124) {
            if (me.source.profile != profile) throw Moved()
            // a slow start gave no history: that is no reason to throw a good page away
            if (me.films.isEmpty() && me.shows.isEmpty() && !old.skipped && (old.films.five.isNotEmpty() || old.shows.five.isNotEmpty())) return@coroutineScope null
        }
        if (me.films.isEmpty() && me.shows.isEmpty() && !old.skipped) return@coroutineScope old.copy(day = "", films = SavedSide(), shows = SavedSide())
        progress(0.12f)
        val lib = withTimeoutOrNull(5_000) { library.libraryItems.first() }.orEmpty()
        val savedKeys = lib.sortedByDescending { it.listedAt }.take(80).mapNotNull { e ->
            val show = e.type.equals("series", true) || e.type.equals("tv", true)
            val id = e.tmdbId ?: e.id.removePrefix("tmdb:").toIntOrNull()
            Triple(show, id, e.imdbId ?: e.id.takeIf { it.startsWith("tt") })
        }
        val themes = HashMap(old.themes.filterValues { it > today.minusDays(40).toString() })
        val seeds = HashMap(old.seeds.filterValues { it > today.minusDays(40).toString() })
        val films0 = side(false, me, savedKeys, old, today, now, config, net, themes, profile, seeds) { progress(0.12f + 0.36f * it) }
        if (NuvioCFeatures.CONCIERGE_AHEAD_124 && films0 != null) { part(profile, today, old, films0, null); saveFacts((films0.keys() + old.films.keys() + old.shows.keys()).toSet()) }
        val shows0 = side(true, me, savedKeys, old, today, now, config, net, themes, profile, seeds) { progress(0.48f + 0.36f * it) }
        if (shows0 != null) part(profile, today, old, films0, shows0)
        // round 119: the day's subjects, the same for films and shows
        val rowsShown = HashMap(old.rowsShown.filterValues { it > today.minusDays(60).toString() })
        val (films1, shows) = if (!NuvioCFeatures.CONCIERGE_ROWS_119 || (films0 == null && shows0 == null)) films0 to shows0
            else subjects(films0 ?: old.films, shows0 ?: old.shows, me, old, today, now, config, net, rowsShown)
        // round 124: On this day comes last, as it asks the most of TMDB
        val films = if (!NuvioCFeatures.CONCIERGE_ROWS_124 || films1 == null) films1 else {
            part(profile, today, old, films1, shows)
            onThisDay(films1, me, old, today, now, config, net)
        }
        saveFacts((films?.keys().orEmpty() + shows?.keys().orEmpty() + if (NuvioCFeatures.CONCIERGE_AHEAD_124) old.films.keys() + old.shows.keys() else emptyList()).toSet())
        saveLists(now)
        if (films == null && shows == null) return@coroutineScope null
        val f = films ?: old.films
        val s = shows ?: old.shows
        val shown = old.shown.filterValues { it > today.minusDays(60).toString() } + (f.five + s.five).associate { it.key to today.toString() }
        val shownMore = old.shownMore.filterValues { it > today.minusDays(10).toString() } + (f.more + s.more).associate { it.key to today.toString() }
        val inRows = if (!NuvioCFeatures.CONCIERGE_ROWS_119) emptyMap() else {
            val moods = NuvioCConciergeRows119.moods(today)
            old.inRows.filterValues { it > today.minusDays(15).toString() } + (f.rows + s.rows).filter { r -> !r.rate && r.id != "left" && r.id != NuvioCConciergeRows124.AGAIN && (r.id !in NuvioCConciergeRows119.ALL_MOODS || r.id in moods) }
                .flatMap { it.keys }.associateWith { today.toString() }
        }
        val memory = NuvioCConcierge140.mark(NuvioCConcierge140.tidy(old.memory, today), (f.five + s.five).map { it.key }, today) // round 140: the bar shows these
        old.copy(memory = memory, v = VERSION, rules = RULES, rowsShown = rowsShown, inRows = inRows, seeds = seeds, shownMore = shownMore, day = today.toString(), films = f, shows = s, shown = shown, hidden = old.hidden.filterValues { it > now }, themes = themes)
    }

    private fun SavedSide.keys(): List<String> = (five + more + next).map { it.key } + rows.flatMap { it.keys }

    private fun progress(p: Float) { if (_state.value.stage == NuvioCConciergeStage.LOADING || (NuvioCFeatures.CONCIERGE_BUILDING_129 && _state.value.filling)) _state.value = _state.value.copy(progress = p.coerceIn(0f, 1f)) }

    // ---- your side -----------------------------------------------------------------------------------------

    private suspend fun mine(old: DayFile, net: Net, now: Long, who: String = ""): Mine {
        val src = taste.conciergeSource()
        val own = old.scores.mapNotNull { NuvioCRound107Rules.ratedFromKey(it.key, it.score, it.at) }
        val rated = NuvioCRound107Rules.mergeRatings(listOf(src.rated, own))
        val byAny = HashMap<String, Rated>()
        rated.forEach { r -> r.keys.forEach { byAny[it] = r } }
        val all = rated.map { it.score }
        val byKey = src.history.filter { it.contentId.startsWith("tt") || it.contentId.startsWith("tmdb:") }.groupBy(::tasteKeyOf)
        val minutes = HashMap<Long, HashSet<String>>()
        byKey.forEach { (k, l) -> l.forEach { minutes.getOrPut(it.watchedAt / 60_000L) { HashSet(2) }.add(k) } }
        val bulk = NuvioCConciergeEngine.bulkMinutes(minutes.mapValues { it.value.size })
        val out = LinkedHashMap<String, Signal>()
        val seenImdb = HashSet<String>()
        val left = ArrayList<Pair<String, Long>>()
        val unrated = ArrayList<Pair<String, Long>>()
        val counted = HashSet<Rated>()
        byKey.forEach { (k, l) ->
            val t = src.titles[k] ?: return@forEach
            val p = if (t.isShow) "show:" else "movie:"
            val r = t.imdbId?.let { byAny[p + it] } ?: byAny[p + "tmdb" + t.tmdbId]
            r?.let(counted::add)
            t.imdbId?.let(seenImdb::add)
            val last = l.maxOf { it.watchedAt }
            val eps = l.mapNotNull { w -> w.season?.let { it to (w.episode ?: 0) } }.toSet().size
            val idle = (now - last) / DAY_MS
            val isBulk = (last / 60_000L) in bulk
            val z = r?.let { NuvioCConciergeEngine.zOf(it.score, all) } ?: NuvioCConciergeEngine.unratedZ(
                t.isShow, eps, t.episodes, idle, isBulk, t.isShow && runCatching { watchProgress.isDroppedShow(l.first().contentId) }.getOrDefault(false)
            )
            val key = NuvioCConciergeEngine.keyOf(t.isShow, t.tmdbId)
            out[key] = signal(key, t, z, r?.score, if (r != null && r.at > 0) maxOf(r.at, last) else last)
            if (t.isShow && t.episodes != null && eps < t.episodes * 0.9 && idle >= 60) left += key to last
            if (r == null && !isBulk && (!t.isShow || eps >= 3)) unrated += key to last
        }
        // rated, but not in the watch history
        val loose = rated.filter { it !in counted }.sortedByDescending { abs(NuvioCConciergeEngine.zOf(it.score, all)) }
        var asked = 0
        loose.forEach { r ->
            val t = r.imdb?.let { src.titles[(if (r.show) "tv:" else "movie:") + it] }
            val z = NuvioCConciergeEngine.zOf(r.score, all)
            r.imdb?.let(seenImdb::add)
            if (t != null) { val key = NuvioCConciergeEngine.keyOf(r.show, t.tmdbId); out.getOrPut(key) { signal(key, t, z, r.score, r.at) }; return@forEach }
            val id = r.tmdb ?: if (asked < 60) { asked++; r.imdb?.let { i -> net.run { tmdbService.imdbToTmdb(i, if (r.show) "tv" else "movie") } } } else null
            id ?: return@forEach
            val key = NuvioCConciergeEngine.keyOf(r.show, id)
            if (key in out) return@forEach
            val f = factMap()[key] ?: if (asked < 60) { asked++; fact(r.show, id, net, now) } else null
            f ?: return@forEach
            out[key] = signal(f, z, r.score, r.at)
        }
        // "Not for me" counts as a film you disliked
        old.hidden.filterValues { it == FOREVER }.keys.forEach { key -> if (key !in out) factMap()[key]?.let { out[key] = signal(it, NuvioCConciergeEngine.DROPPED_Z, null, now) } }
        val signals = out.values.toList()
        return Mine(
            films = signals.filter { !it.show }, shows = signals.filter { it.show }, rated = rated.size, seenImdb = seenImdb, seen = out.keys.toSet(),
            left = left.sortedByDescending { it.second }.map { it.first }, unrated = unrated.sortedByDescending { it.second }.map { it.first }, source = src, who = who,
            anime = src.titles.values.filter { NuvioCConcierge140.isAnime(it.genres, it.lang) }.mapTo(HashSet()) { NuvioCConciergeEngine.keyOf(it.isShow, it.tmdbId) }.let { keys ->
                fun share(show: Boolean) = signals.filter { it.show == show && it.z >= NuvioCConciergeEngine.WATCHED_Z }.let { l -> NuvioCConcierge140.animeShare(l.size, l.count { it.key in keys || factMap()[it.key]?.let(NuvioCConcierge140::isAnime) == true }) }
                share(false) to share(true)
            }
        )
    }

    private fun signal(key: String, t: NuvioCTasteTitle, z: Double, score: Int?, at: Long): Signal {
        val f = factMap()[key]
        return Signal(
            key, t.name, t.isShow, z, score, at, t.year, t.genres.distinct(), t.directors.map { Named(it.id, it.name) }.ifEmpty { f?.makers.orEmpty() },
            f?.crew.orEmpty(), t.cast.map { Named(it.id, it.name) }, f?.keywords.orEmpty(), t.collectionId
        )
    }

    private fun signal(f: Fact, z: Double, score: Int?, at: Long) =
        Signal(f.key, f.name, f.show, z, score, at, f.year, f.genres, f.makers, f.crew, f.cast, f.keywords, f.setId)

    // ---- one side (films or shows) -------------------------------------------------------------------------

    private suspend fun side(
        show: Boolean, me: Mine, savedKeys: List<Triple<Boolean, Int?, String?>>, old: DayFile, today: LocalDate, now: Long,
        config: NuvioCConciergeConfig, net: Net, themes: MutableMap<String, String>, profile: Int, seeds: MutableMap<String, String>, progress: (Float) -> Unit
    ): SavedSide? = coroutineScope {
        val signals0 = if (show) me.shows else me.films
        val other = if (show) me.films else me.shows
        val type = if (show) "tv" else "movie"
        // a side without its own history leans on the other one for genres
        val forGenres = signals0.filter { it.z > 0 }.ifEmpty { other.filter { it.z > 0 } }
        val usual = forGenres.flatMap { s -> s.genres.map { it to s.z } }.groupBy({ it.first }, { it.second }).mapValues { it.value.sum() }
            .entries.sortedByDescending { it.value }.map { it.key.lowercase() }.filter { it !in config.leaveOut }
        val top = usual.take(3).toSet()
        val push = { k: String -> NuvioCConciergeEngine.dayPush(me.who + k, today) }

        // your favourites (some always, some in turn) and a few you disliked: what people who watched them also liked
        val anyRated = signals0.any { it.rated }
        val liked = signals0.filter { if (anyRated) it.loved else it.z >= NuvioCConciergeEngine.WATCHED_Z }
        val steady = liked.sortedWith(compareByDescending<Signal> { it.z }.thenByDescending { it.at }).take(8)
        val turning = liked.filter { it !in steady }.sortedByDescending { push(it.key) }.take(if (steady.size < 8) 0 else 8)
        val recent = liked.sortedByDescending { it.at }.take(4)
        val low = signals0.filter { it.z < -0.6 }.sortedBy { it.z }.take(5)
        val anchors = (steady + turning + recent + low).distinctBy { it.key }
        val related = HashMap<String, HashMap<String, Double>>()
        val lights = LinkedHashMap<Int, Light>()
        val relatedOf = HashMap<String, List<Light>>()
        anchors.map { a -> async { a to relatedList(a.key, net, now) } }.awaitAll().forEach { (a, l) ->
            relatedOf[a.key] = l
            l.forEachIndexed { i, x ->
                related.getOrPut(NuvioCConciergeEngine.keyOf(show, x.id)) { HashMap() }[a.key] = 1.0 - i / 25.0
                if (a.z > 0) lights.putIfAbsent(x.id, x)
            }
        }
        progress(0.2f)

        val ids = top.mapNotNull { genreId(it, show) }
        val plain = if (show) "10763,10764,10766,10767" else "99,10402,10770"
        val page = (if (NuvioCFeatures.CONCIERGE_PICKS_140) NuvioCConcierge140.page(today, profile, if (show) 6 else 9) else 1 + (today.toEpochDay() / 3 + if (NuvioCFeatures.CONCIERGE_OWN_DICE_124) profile else 0).mod(3)).toString()
        val from90 = today.minusDays(90).toString()
        suspend fun list(name: String, vararg q: Pair<String, String>) = async { name to discover("$type|$name|$page|${q.joinToString("&") { "${it.first}=${it.second}" }}", type, q.toMap(), net, now) }
        val asks = listOf(
            list("gem", "vote_count.gte" to if (show) "60" else "150", "vote_count.lte" to if (show) "300" else "900", "vote_average.gte" to if (show) "7.5" else "7.0",
                "with_genres" to ids.joinToString("|"), "without_genres" to plain, "sort_by" to "vote_average.desc", "page" to page),
            list("gem2", "vote_count.gte" to if (show) "60" else "150", "vote_count.lte" to if (show) "300" else "900", "vote_average.gte" to if (show) "7.5" else "7.0",
                "with_genres" to ids.joinToString("|"), "without_genres" to plain, "sort_by" to "popularity.desc", "page" to page),
            if (show) list("new", "first_air_date.gte" to from90, "first_air_date.lte" to today.toString(), "vote_count.gte" to "15", "without_genres" to plain, "sort_by" to "popularity.desc")
            else list("new", "release_date.gte" to from90, "release_date.lte" to today.toString(), "with_release_type" to "4|5", "region" to "US", "vote_count.gte" to "40", "without_genres" to plain, "sort_by" to "popularity.desc"),
            list("wild", "vote_count.gte" to if (show) "300" else "1200", "without_genres" to (ids.joinToString(",") + "," + plain).trim(','), "sort_by" to "vote_average.desc", "page" to page),
            list("best", "vote_count.gte" to if (show) "500" else "2500", "with_genres" to ids.joinToString("|"), "without_genres" to plain, "sort_by" to "vote_average.desc", "page" to page)
        ).awaitAll().toMap().let { found -> // round 140: a list that ends before today's page is read from nearer its start
            if (!NuvioCFeatures.CONCIERGE_PICKS_140) found else found.mapValues { (n, l) -> if (l.size >= 8 || n == "new") l else l + nearer(n, show, ids, plain, today, profile, net, now) }
        }
        val savedIds = savedKeys.filter { it.first == show }.sortedByDescending { push(it.second?.toString() ?: it.third.orEmpty()) }.take(14).map { (_, id, imdb) ->
            async { id ?: imdb?.let { i -> net.run { tmdbService.imdbToTmdb(i, type) } } }
        }.awaitAll().filterNotNull()
        progress(0.35f)

        fun free(id: Int) = NuvioCConciergeEngine.keyOf(show, id).let { it !in me.seen && (old.hidden[it] ?: 0L) < now && !NuvioCConcierge140.rests(old.memory[it], today) }
        fun cheap(l: Light): Double {
            val k = NuvioCConciergeEngine.keyOf(show, l.id)
            val near = related[k].orEmpty().entries.sumOf { (a, r) -> r * (signals0.firstOrNull { it.key == a }?.z ?: 0.0) }
            return NuvioCConciergeEngine.quality(l.vote, l.votes, show) * 1.2 + 0.8 * ln(1 + near.coerceAtLeast(0.0)) + push(k)
        }
        val wanted = LinkedHashSet<Int>()
        wanted += savedIds.filter { free(it) }
        wanted += lights.values.filter { free(it.id) && it.votes >= 20 }.sortedByDescending(::cheap).take(100).map { it.id }
        listOf("gem" to 16, "gem2" to 14, "new" to 14, "wild" to 20, "best" to 20).forEach { (n, max) -> wanted += asks[n].orEmpty().filter { free(it.id) }.take(max).map { it.id } }
        // what your favourites need to be compared by subject and crew
        val deep = anchors.map { it.key.substringAfter(':').toInt() }
        val fetched = facts(show, (wanted + deep).toList(), net, now) { progress(0.35f + 0.4f * it) }
        val signals = signals0.map { s -> factMap()[s.key]?.let { f -> s.copy(crew = f.crew, keywords = f.keywords, makers = s.makers.ifEmpty { f.makers }) } ?: s }
        val leaning = if (NuvioCFeatures.CONCIERGE_PICKS_140) signals.map { NuvioCConcierge140.recent(it, now) } else signals // round 140: a little more for what you liked lately
        val anime = me.anime(show)

        fun fine(f: Fact) = f.poster != null && f.key !in me.seen && !(NuvioCFeatures.CONCIERGE_PICKS_140 && (NuvioCConcierge140.rests(old.memory[f.key], today) || (anime == 0.0 && NuvioCConcierge140.isAnime(f)))) && (f.imdb == null || f.imdb !in me.seenImdb) && (old.hidden[f.key] ?: 0L) < now &&
            f.genres.none { it.lowercase() in config.leaveOut } && NuvioCConciergeEngine.isOut(f, today) &&
            !(NuvioCFeatures.CONCIERGE_PICKS_110 && NuvioCConciergeEngine.isTvMovie(f)) && !(NuvioCFeatures.CONCIERGE_NO_SHORTS_124 && NuvioCConciergeRows124.isShort(f))
        val open = fetched.filter { it.tmdb in wanted && fine(it) && it.backdrop != null }
        // a second opinion on the little-known ones, from your meta add-on (kept with the title for two months)
        if (NuvioCFeatures.CONCIERGE_PICKS_110 && open.size >= 12) dress(open.filter(NuvioCConciergeEngine::isGem).sortedByDescending(NuvioCConciergeEngine::gemQuality).take(24).filter { it.alt == null }, net)
        val pool = open.map { factMap()[it.key] ?: it }.let { all -> all.filter { NuvioCConciergeEngine.worthy(it, today) }.takeIf { it.size >= 12 } ?: all }
        val before = if (show) old.shows else old.films
        val savedSet = savedIds.map { NuvioCConciergeEngine.keyOf(show, it) }.toSet()
        val scored = if (pool.size >= 12) NuvioCConciergeEngine.score(pool, leaning, related, signals.count { it.rated })
            .map { it.copy(score = it.score + push(it.fact.key)) }.sortedByDescending { it.score }
        else before.pool.mapNotNull { c -> factMap()[c.key]?.takeIf(::fine)?.let { f -> Scored(f, c.score, c.ev.map(::evidence)) } } // offline: choose again from what is here
        if (scored.size < 5) return@coroutineScope null
        // round 140: of the day's picks about as many are anime as of what you watch
        val asked = if (!NuvioCFeatures.CONCIERGE_PICKS_140) scored else NuvioCConcierge140.animeIn(anime, BAR * SETS, (push("anime|$type") / 0.7 + 0.5)).let { most -> NuvioCConcierge140.thin(scored, most) { it.fact } }
        val one = !NuvioCFeatures.CONCIERGE_PICKS_140 // every set has a wildcard; since round 140 only the day's first
        val p = NuvioCConciergeEngine.Pool(asked, savedSet, top, today, config.adventure)
        fun resting(days: Long) = old.shown.filterValues { it > today.minusDays(days).toString() && it != today.toString() }.keys
        fun choose(rest: Set<String>, not: Set<String>) = NuvioCConciergeEngine.five(p, rest, not).takeIf { it.size == 5 } ?: NuvioCConciergeEngine.five(p, resting(3), not)
        // round 119: the bar has been showing these since morning, so the day keeps them
        val kept = if (NuvioCFeatures.CONCIERGE_READY_119 && old.rules == RULES && old.day != today.toString())
            promised(before, show, profile, today).mapNotNull { k -> factMap()[k.key]?.takeIf(::fine)?.let { Pick(k.key, Role.entries.firstOrNull { r -> r.name == k.role } ?: Role.NEXT) } } else emptyList()
        val five = if (kept.size < 3) choose(resting(21), emptySet()) else (kept + choose(resting(21) + kept.map { it.key }, kept.map { it.key }.toSet())).take(BAR)
        // the day's later sets; they rest for four days, so tomorrow's row is not today's in another order
        val used = five.map { it.key }.toMutableSet()
        val more = ArrayList<Pick>()
        val restMore = resting(7) + old.shownMore.filterValues { it > today.minusDays(4).toString() && it != today.toString() }.keys
        for (n in 2..SETS) {
            val next = NuvioCConciergeEngine.five(p, restMore, used, one).takeIf { it.size == 5 } ?: NuvioCConciergeEngine.five(p, resting(3), used, one)
            if (next.size < 5) break
            more += next
            used += next.map { it.key }
        }
        progress(0.8f)
        val rows = rows(show, me, signals, liked, scored, relatedOf, used, usual, today, now, net, themes, old, seeds, config, ::fine)
        progress(0.95f)
        // round 119: the next two days' fives, from what is here already
        val next = ArrayList<Pick>()
        if (NuvioCFeatures.CONCIERGE_READY_119) repeat(2) {
            val out = used + next.map { it.key }
            next += NuvioCConciergeEngine.five(p, resting(21) + out, out).takeIf { it.size == 5 } ?: NuvioCConciergeEngine.five(p, resting(3) + out, out)
        }
        dress((five + more + next).mapNotNull { factMap()[it.key] }, net)
        val here = scored.map { it.fact.key }.toSet()
        SavedSide(
            five = five.map { SavedPick(it.key, it.role.name) }, rows = rows,
            pool = scored.map { s -> SavedCard(s.fact.key, s.score, s.evidence.map { SavedEvidence(it.kind.name, it.title, it.score, it.detail) }) } +
                before.pool.filter { c -> c.key !in here && kept.any { it.key == c.key } }, // round 119: why a kept pick is there
            saved = savedSet.toList(), usual = top.toList(), more = more.map { SavedPick(it.key, it.role.name) }, next = next.map { SavedPick(it.key, it.role.name) }
        )
    }

    private fun evidence(e: SavedEvidence) = Evidence(Kind.entries.firstOrNull { it.name == e.kind } ?: Kind.CLOSE, e.title, e.score, e.detail)

    /** The picks wear your own meta add-on's artwork and text, like everything else on Home; its rating is kept as the second opinion. */
    private suspend fun dress(list: List<Fact>, net: Net) = coroutineScope {
        val silent = java.util.concurrent.atomic.AtomicInteger(0) // an add-on that doesn't answer is not asked for all of them
        list.map { f ->
            async {
                val imdb = f.imdb ?: return@async
                val r = net.run { if (silent.get() >= 4) null else withTimeoutOrNull(6_000) { metaRepository.getMetaFromPrimaryAddon(f.type, imdb).first { it !is NetworkResult.Loading } } }
                if (r == null) silent.incrementAndGet() else silent.set(0)
                val m = (r as? NetworkResult.Success)?.data ?: return@async
                factMap()[f.key] = f.copy(
                    name = m.name.takeIf { it.isNotBlank() } ?: f.name, backdrop = m.background?.takeIf { it.isNotBlank() } ?: f.backdrop,
                    logo = m.logo?.takeIf { it.isNotBlank() } ?: f.logo, poster = m.poster?.takeIf { it.isNotBlank() } ?: f.poster,
                    overview = m.description?.takeIf { it.isNotBlank() } ?: f.overview, alt = m.imdbRating?.toDouble() ?: f.alt ?: 0.0
                )
            }
        }.awaitAll()
    }

    // ---- rows ----------------------------------------------------------------------------------------------

    /** One side's rows while they are being made: what is used, and the ways to fill one. Round 124: apart from rows(), which had grown past what Android compiles. */
    private inner class Shelf(
        val show: Boolean, val me: Mine, val scored: List<Scored>, five: Set<String>, val today: LocalDate, val now: Long, val net: Net, val old: DayFile, val fine: (Fact) -> Boolean
    ) {
        val type = if (show) "tv" else "movie"
        val used = HashSet(five)
        val out = ArrayList<SavedRow>()
        private val rank = scored.associate { it.fact.key to it.score }
        private val v119 = NuvioCFeatures.CONCIERGE_ROWS_119
        fun byFit(l: List<Fact>) = l.sortedByDescending { (rank[it.key] ?: -0.5) + 0.6 * (NuvioCConciergeEngine.quality(it) - 6.8) }

        /** [set]: the film series the row is about, if any. */
        fun add(id: String, title: String, list: List<Fact>, min: Int = 8, why: String? = null, max: Int = ROW_MAX, set: Int? = null, note: String = ""): Boolean {
            val open = list.filter { it.key !in used }.distinctBy { it.key }.let { l ->
                // round 140: anime in a row about as often as you watch it; a row built on one has as many as it likes
                if (!NuvioCFeatures.CONCIERGE_PICKS_140 || id in ALREADY_YOURS || id.startsWith("because") || id == NuvioCConciergeRows124.BEHIND) l
                else NuvioCConcierge140.thin(l, NuvioCConcierge140.animeIn(me.anime(show), max, NuvioCConciergeEngine.dayPush(me.who + "anime|$id", today) / 0.7 + 0.5)) { it }
            }
            // round 119: a title that stood in a row lately lets others go first
            val own = id == "left" || id == "sets" || id == NuvioCConciergeRows124.AGAIN
            val turned = if (v119 && !own) NuvioCConciergeRows119.rested(open, old.inRows, today) { it.key } else open
            val shaped = if (!NuvioCFeatures.CONCIERGE_ROWS_124 || own) turned else {
                val late = turned.count { NuvioCConciergeRows119.rests(it.key, old.inRows, today) }
                NuvioCConciergeRows124.shaped(turned.dropLast(late), set) + turned.takeLast(late)
            }
            val keep = shaped.ifTooFew(min, turned).take(max)
            if (keep.size < min) return false
            used += keep.map { it.key }
            out += SavedRow(id, title, keep.map { it.key }, why = why, note = note)
            return true
        }

        private fun List<Fact>.ifTooFew(min: Int, other: List<Fact>) = if (size < min) other else this

        suspend fun of(l: List<Light>, max: Int = 18, all: Boolean = false): List<Fact> =
            facts(show, l.asSequence().filter { NuvioCConciergeEngine.keyOf(show, it.id) !in used }.distinctBy { it.id }.take(max).map { it.id }.toList(), net, now) {}.filter(fine)
                .filter { all || NuvioCConciergeEngine.worthy(it, today) }

        /** Round 110: moods as rows, from what is already here (no request). Films and shows share them on the page. */
        fun mood(id: String, title: String, max: Int = 10, ok: (Fact) -> Boolean) =
            add(id, title, scored.map { it.fact }.filter { it.key !in used && NuvioCConciergeEngine.worthy(it, today) && ok(it) }.let { if (v119) it else it.take(max) }, min = 4, max = max)
    }

    private fun moods(shelf: Shelf): Unit = with(shelf) {
        val v119 = NuvioCFeatures.CONCIERGE_ROWS_119
        // round 119: the two moods of the day choose first, so theirs are the best of each
        if (v119) NuvioCConciergeRows119.moods(today).forEach { m ->
            when (m) {
                "new" -> mood("new", "New at home") { NuvioCConciergeEngine.isNew(it, today) }
                "best" -> mood("best", "Loved by nearly everyone") { NuvioCConciergeEngine.quality(it) >= 7.6 }
                "dark" -> mood("dark", "Something darker") { NuvioCConciergeEngine.passes(it, setOf(Steer.DARKER), today.year) }
                "odd" -> mood("odd", "A little stranger") { NuvioCConciergeEngine.passes(it, setOf(Steer.STRANGER), today.year) }
                "old" -> mood("old", "Older, and still great") { NuvioCConciergeEngine.passes(it, setOf(Steer.OLDER), today.year) }
                "light" -> mood("light", "Something lighter") { NuvioCConciergeEngine.passes(it, setOf(Steer.LIGHTER), today.year) }
                "gems" -> mood("gems", "Hidden gems", 12) { NuvioCConciergeEngine.gemAgreed(it) }
            }
        }
        if (v119) {
            if (!show) mood("short", "Under 100 minutes", 14) { NuvioCConciergeEngine.passes(it, setOf(Steer.SHORTER), today.year) } // the evening asks for it every day
        } else {
        mood("gems", "Hidden gems", 12) { NuvioCConciergeEngine.gemAgreed(it) }
        if (!show) mood("short", "Under 100 minutes", 14) { NuvioCConciergeEngine.passes(it, setOf(Steer.SHORTER), today.year) }
        mood("light", "Something lighter") { NuvioCConciergeEngine.passes(it, setOf(Steer.LIGHTER), today.year) }
        }
        Unit
    }

    /** Round 119: one favourite, drawn from everything you liked and then rested for 30 days; only titles truly tied to it. */
    private suspend fun because(shelf: Shelf, signals: List<Signal>, liked: List<Signal>, seeds: MutableMap<String, String>, id: String = "because"): Unit = with(shelf) {
        val v124 = NuvioCFeatures.CONCIERGE_ROWS_124
        val v140 = NuvioCFeatures.CONCIERGE_PICKS_140
        val order = if (v140) NuvioCConcierge140.seedOrder(liked, old.seeds, today, now, me.who).filter { seeds[it.key] != today.toString() || id == "because" }.take(6) else NuvioCConciergeRows119.seedOrder(liked, old.seeds, today, now, me.who).take(4)
        for (s in order) {
            val rel = (relatedList(s.key, net, now) + if (v140) relatedList(s.key, net, now, 2) else emptyList()).distinctBy { it.id }.filter { it.votes >= 40 }
            if (rel.size < 6 && !v124) continue
            val seed = fact(show, s.key.substringAfter(':').toInt(), net, now) ?: continue
            val rankOf = rel.withIndex().associate { (i, x) -> NuvioCConciergeEngine.keyOf(show, x.id) to i }
            // round 124: also what its closest neighbours' fans like, and titles about the same rare subjects
            val further = if (v124) wider(this, seed, rel) else emptyList()
            val tied = (of(rel, 18) + of(further, 14)).filter { NuvioCConciergeRows119.tied(seed, it, rankOf[it.key] ?: 99) && !(v124 && NuvioCConciergeRows124.offTopic(seed, it)) }
            val lean = if (v124) NuvioCConciergeEngine.leaning(tied, signals) else emptyMap()
            val l = tied.filter { (lean[it.key] ?: 0.0) > LEANS_AWAY }.let { if (it.size >= 6) it else tied }
            if (add(id, if (s.score != null) "Because you gave ${s.name} " + (if (s.score == 8 || s.score == 11) "an ${s.score}" else "a ${s.score}") else "Because you watched ${s.name}", byFit(l), min = 6, set = seed.setId)) { seeds[s.key] = today.toString(); break }
        }
        Unit
    }

    /** Round 140: a list from one of its first three pages, when today's page lies past its end. */
    private suspend fun nearer(name: String, show: Boolean, ids: List<Int>, plain: String, today: LocalDate, profile: Int, net: Net, now: Long): List<Light> {
        val page = NuvioCConcierge140.page(today, profile, 3).toString()
        val type = if (show) "tv" else "movie"
        val q = when (name) {
            "gem", "gem2" -> mapOf("vote_count.gte" to if (show) "60" else "150", "vote_count.lte" to if (show) "300" else "900", "vote_average.gte" to if (show) "7.5" else "7.0",
                "with_genres" to ids.joinToString("|"), "without_genres" to plain, "sort_by" to if (name == "gem") "vote_average.desc" else "popularity.desc", "page" to page)
            "wild" -> mapOf("vote_count.gte" to if (show) "300" else "1200", "without_genres" to (ids.joinToString(",") + "," + plain).trim(','), "sort_by" to "vote_average.desc", "page" to page)
            else -> mapOf("vote_count.gte" to if (show) "500" else "2500", "with_genres" to ids.joinToString("|"), "without_genres" to plain, "sort_by" to "vote_average.desc", "page" to page)
        }
        return discover("$type|$name|near|$page|${ids.joinToString("|")}", type, q, net, now)
    }

    /** Round 140: what your best scores share, and praised titles you missed by people whose work you like. Films one day, shows the next for the second. */
    private suspend fun insight(shelf: Shelf, signals: List<Signal>, liked: List<Signal>, seeds: MutableMap<String, String>): Unit = with(shelf) {
        val rated = signals.filter { it.rated }
        if (rated.size >= 15) {
            val ask = (rated.sortedByDescending { it.z }.take(36) + rated.sortedBy { it.z }.take(24)).distinctBy { it.key }
            facts(show, ask.map { it.key.substringAfter(':').toInt() }, net, now) {}
            val known = rated.mapNotNull { s -> factMap()[s.key]?.let { s to it } }
            val mark = NuvioCConcierge140.PATTERN + type + "|"
            val used = old.seeds.filterKeys { it.startsWith(mark) }.mapKeys { NuvioCConcierge140.PATTERN + it.key.removePrefix(mark) }
            for (p in NuvioCConcierge140.turn(NuvioCConcierge140.patterns(known), used, today).take(3)) {
                val page = NuvioCConcierge140.page(today, 0, 2)
                val l = discover("pattern|$type|${p.key}|$page", type, buildMap {
                    put("vote_count.gte", if (show) "60" else "250"); put("vote_average.gte", "6.6"); put("sort_by", "vote_average.desc"); put("page", page.toString())
                    put("without_genres", if (show) "10763,10764,10766,10767" else "99,10770")
                    p.word?.let { put("with_keywords", it.toString()) }
                    p.genre?.let { g -> genreId(g, show)?.let { put("with_genres", it.toString()) } }
                    p.decade?.let { d -> (if (show) "first_air_date" else "primary_release_date").let { n -> put("$n.gte", "$d-01-01"); put("$n.lte", "${d + 9}-12-31") } }
                }, net, now)
                if (add("pattern", p.title, byFit(of(l, 20)), min = 6, note = p.note)) { seeds[mark + p.key] = today.toString(); break }
            }
        }
        if ((today.toEpochDay() + if (show) 1 else 0).mod(2L) != 0L) return@with
        val people = liked.flatMap { s -> s.makers.map { it.id to s.z } }.groupBy({ it.first }, { it.second }).mapValues { it.value.sum() }.entries
            .sortedByDescending { it.value + 2 * NuvioCConciergeEngine.dayPush(me.who + "blind${it.key}", today) }.take(14).map { it.key }
        val praised = people.flatMap { id ->
            madeBy(id, show, net, now).filter { it.votes >= (if (show) 250 else 1_000) && NuvioCConciergeEngine.quality(it.vote, it.votes, show) >= (if (show) 7.6 else 7.3) && NuvioCConciergeEngine.keyOf(show, it.id) !in me.seen }
                .sortedByDescending { NuvioCConciergeEngine.quality(it.vote, it.votes, show) }.take(3)
        }
        add("blind", "Blind spots", of(praised, 24).sortedByDescending { NuvioCConciergeEngine.quality(it) + NuvioCConciergeEngine.dayPush(me.who + it.key, today) }, min = 5, note = if (show) "Highly praised, by creators you like" else "Highly praised, by directors you like")
        Unit
    }

    private suspend fun wider(shelf: Shelf, seed: Fact, rel: List<Light>): List<Light> = with(shelf) {
        val near = rel.take(3).flatMap { relatedList(NuvioCConciergeEngine.keyOf(show, it.id), net, now).take(10) }
        val common = HashMap<Int, Int>()
        factMap().values.forEach { f -> f.keywords.forEach { if (it in seed.keywords) common.merge(it, 1, Int::plus) } }
        val telling = seed.keywords.filter { (common[it] ?: 0) in 2..60 }.sortedBy { common[it] }.take(4)
        val about = if (telling.isEmpty()) emptyList() else discover("near|${seed.key}", type, mapOf(
            "with_keywords" to telling.joinToString("|"), "vote_count.gte" to if (show) "60" else "200", "vote_average.gte" to "6.5", "sort_by" to "vote_average.desc"
        ), net, now)
        val have = rel.map { it.id }.toSet() + seed.tmdb
        about.take(10).zip(near) { a, b -> listOf(a, b) }.flatten().plus(near).plus(about).filter { it.id !in have && it.votes >= 40 }.distinctBy { it.id }
    }

    /** Round 124: "From the people behind Heat": more by the director and the leads of one favourite. Films one day, shows the next. */
    private suspend fun behind(shelf: Shelf, liked: List<Signal>, seeds: MutableMap<String, String>): Unit = with(shelf) {
        if ((today.toEpochDay() + if (show) 1 else 0).mod(2L) != 0L) return@with
        val mark = NuvioCConciergeRows124.BEHIND + "|"
        val before = old.seeds.filterKeys { it.startsWith(mark) }.mapKeys { it.key.removePrefix(mark) }
        for (s in NuvioCConciergeRows119.seedOrder(liked, before, today, now, me.who + mark).filter { seeds[it.key] != today.toString() }.take(3)) {
            val seed = fact(show, s.key.substringAfter(':').toInt(), net, now) ?: continue
            val floor = if (show) 60 else 200
            fun best(l: List<Light>, max: Int) = l.filter { it.votes >= floor && it.vote >= 6.3 && it.id != seed.tmdb }.sortedByDescending { NuvioCConciergeEngine.quality(it.vote, it.votes, show) }.take(max)
            val made = seed.makers.take(2).map { best(madeBy(it.id, show, net, now), 10) }
            val led = seed.cast.take(3).map { best(ledBy(it.id, show, net, now), 7) }
            val people = made + led
            // one of each person in turn
            val mix = (0 until (people.maxOfOrNull { it.size } ?: 0)).flatMap { i -> people.mapNotNull { it.getOrNull(i) } }
            val l = of(mix, 24).filter { !NuvioCConciergeRows124.offTopic(seed, it) }
            if (add(NuvioCConciergeRows124.BEHIND, "From the people behind ${s.name}", l, min = 6, set = seed.setId)) { seeds[mark + s.key] = today.toString(); break }
        }
        Unit
    }

    /** Round 124: titles you liked, seen long enough ago. */
    private suspend fun again(shelf: Shelf, signals: List<Signal>, config: NuvioCConciergeConfig): Boolean = with(shelf) {
        val l = NuvioCConciergeRows124.again(signals, now) { NuvioCConciergeEngine.dayPush(me.who + it, today) }.filter { (old.hidden[it.key] ?: 0L) < now && !NuvioCConcierge140.rests(old.memory[it.key], today) }.take(14)
        val open = facts(show, l.map { it.key.substringAfter(':').toInt() }, net, now) {}.filter { f -> f.poster != null && f.backdrop != null && f.genres.none { it.lowercase() in config.leaveOut } }
        add(NuvioCConciergeRows124.AGAIN, "Watch it again", open, min = 4, why = "It has been a while", max = 10)
    }

    private suspend fun rows(
        show: Boolean, me: Mine, signals: List<Signal>, liked: List<Signal>, scored: List<Scored>, relatedOf: Map<String, List<Light>>, five: Set<String>,
        usual: List<String>, today: LocalDate, now: Long, net: Net, themes: MutableMap<String, String>, old: DayFile, seeds: MutableMap<String, String>, config: NuvioCConciergeConfig, fine: (Fact) -> Boolean
    ): List<SavedRow> {
        val v119 = NuvioCFeatures.CONCIERGE_ROWS_119
        val shelf = Shelf(show, me, scored, five, today, now, net, old, fine)
        val type = shelf.type
        val rated = signals.any { it.rated }
        val verb = if (rated) "loved" else "watched"
        val out = shelf.out
        fun byFit(l: List<Fact>) = shelf.byFit(l)
        fun add(id: String, title: String, list: List<Fact>, min: Int = 8, why: String? = null) = shelf.add(id, title, list, min, why)
        suspend fun of(l: List<Light>, max: Int = 18, all: Boolean = false) = shelf.of(l, max, all)
        moods(shelf)
        val moods = out.toList()
        out.clear()

        // something you found middling lately: the same thing, done better
        if (rated) signals.filter { it.rated && abs(it.z) < NuvioCConciergeEngine.LOVED_Z && now - it.at < 30 * DAY_MS }.maxByOrNull { it.at }?.let { s ->
            val own = me.source.titles.values.firstOrNull { it.isShow == show && it.tmdbId == s.key.substringAfter(':').toInt() }?.vote ?: 0.0
            val l = relatedList(s.key, net, now).filter { it.vote > maxOf(own, 6.8) && it.votes >= 150 }
            if (l.size >= 8) add("mild", "Like ${s.name}, but better loved", byFit(of(l)))
        }
        if (v119) because(shelf, signals, liked, seeds)
        if (NuvioCFeatures.CONCIERGE_PICKS_140) { because(shelf, signals, liked, seeds, "because_b"); insight(shelf, signals, liked, seeds) }
        if (NuvioCFeatures.CONCIERGE_ROWS_124) behind(shelf, liked, seeds)
        // two favourites, in turn
        val pairs = if (v119) emptyList() else pairsOf(liked, relatedOf, today)
        if (pairs.isNotEmpty()) {
            val l = pairs.flatMap { relatedOf[it.key].orEmpty() }.filter { it.votes >= 40 }
            val both = pairs.joinToString(" and ") { it.name }
            add("because", "Because you $verb " + if (both.length <= 46) both else pairs[0].name, byFit(of(if (both.length <= 46) l else relatedOf[pairs[0].key].orEmpty(), 26)))
        }
        // a season, crossed with what you like; else the subject of the day
        suspend fun season(): Boolean {
            val s = NuvioCConciergeThemes.season(today)?.takeIf { !show } ?: return false
            val cross = usual.firstOrNull { it in NuvioCConciergeThemes.CROSS && it != "drama" }
            suspend fun ask(genre: Int?) = discover("season|${s.id}|$genre", type, buildMap {
                put("with_keywords", s.words); put("vote_count.gte", "150"); put("sort_by", "vote_average.desc"); genre?.let { put("with_genres", it.toString()) }
            }, net, now)
            if (cross != null && add("season", s.crossed.format(cross), byFit(of(ask(NuvioCConciergeThemes.CROSS[cross]))))) return true
            return add("season", s.plain, byFit(of(ask(null))))
        }
        suspend fun theme(skip: Int): Boolean {
            val t = NuvioCConciergeThemes.ofDay(today, show, usual, themes.filterKeys { it.startsWith(type) }.map { it.key.substringAfter('|') }.toSet(), skip) ?: return false
            val l = discover("theme|$type|${t.id}", type, buildMap {
                put("with_keywords", t.words); put("vote_count.gte", if (show) "60" else "200"); put("sort_by", "vote_average.desc"); put("without_genres", if (show) "10763,10764,10766,10767" else "99,10770")
                t.genres?.let { put("with_genres", it) }
            }, net, now)
            if (!add("theme", t.title, byFit(of(l, 20)))) return false
            themes["$type|${t.id}"] = today.toString()
            return true
        }
        if (!v119) { if (!season()) { if (!theme(0)) { if (!theme(1)) theme(2) } } }
        if (show && (!v119 || today.toEpochDay() % 3 == 0L)) add("mini", "One season and done", byFit(of(discover("mini", type, mapOf("with_type" to "2", "with_status" to "3", "vote_count.gte" to "200", "vote_average.gte" to "7.4",
            "sort_by" to "vote_average.desc", "page" to (1 + today.toEpochDay().mod(4)).toString()), net, now, "mini|" + today.toEpochDay().mod(4)), 20)))
        // people behind your favourites
        val makers = makersOf(liked, today, me.who)
        if (makers.size >= 2) {
            val l = makers.flatMap { madeBy(it, show, net, now).filter { x -> x.votes >= (if (show) 40 else 120) && x.vote >= 6.4 }.sortedByDescending { x -> NuvioCConciergeEngine.quality(x.vote, x.votes, show) }.take(6) }
            add("makers", if (show) "From the makers of shows you " + (if (rated) "love" else "watch") else if (rated) "More from directors you love" else "Directors you keep coming back to", byFit(of(l, 24)))
        }
        if (!show) {
            val next = nextInSets(me, today)
            if (next.size >= 5) add("sets", "The next film in sets you started", of(next, all = true), min = 5)
        } else if (me.left.size >= 4) {
            val left = facts(true, me.left.filter { !NuvioCConcierge140.rests(old.memory[it], today) }.take(16).map { it.substringAfter(':').toInt() }, net, now) {}.filter { it.poster != null }
            add("left", "Shows you started and left", left, min = 4, why = "You started this and stopped early on")
        }
        if (NuvioCFeatures.CONCIERGE_ROWS_124) again(shelf, signals, config)
        val fillers = listOf<Triple<String, String, (Scored) -> Boolean>>(
            Triple("new", "New at home", { NuvioCConciergeEngine.isNew(it.fact, today) }),
            Triple("best", "Loved by nearly everyone", { NuvioCConciergeEngine.quality(it.fact) >= 7.6 })
        )
        for ((id, title, ok) in fillers) if (!v119 && out.size < ROWS) add(id, title, scored.filter(ok).map { it.fact })
        val cut = out.take(if (NuvioCFeatures.CONCIERGE_PICKS_140) ROWS + 3 else ROWS).toMutableList()
        // watched a lot, rated little: the fastest way to better picks
        if (signals.count { it.rated } < 10) {
            val ask = me.unrated.filter { it.startsWith(if (show) "tv:" else "movie:") }.take(12)
            if (ask.size >= 4) {
                facts(show, ask.map { it.substringAfter(':').toInt() }, net, now) {}
                cut.add(1.coerceAtMost(cut.size), SavedRow("rate", "You watched these. How were they?", ask.filter { factMap()[it]?.poster != null }, rate = true, why = "You watched this. How was it?"))
            }
        }
        out.clear()
        if (v119) return moods + cut
        shelf.mood("dark", "Something darker") { NuvioCConciergeEngine.passes(it, setOf(Steer.DARKER), today.year) }
        shelf.mood("odd", "A little stranger") { NuvioCConciergeEngine.passes(it, setOf(Steer.STRANGER), today.year) }
        shelf.mood("old", "Older, and still great") { NuvioCConciergeEngine.passes(it, setOf(Steer.OLDER), today.year) }
        return moods + cut + out
    }

    // [fork] round 119: apart from rows(), which would otherwise pass Android's 10,000 instructions
    private fun makersOf(liked: List<Signal>, today: LocalDate, who: String): List<Int> = liked.flatMap { s -> s.makers.map { it to s.z } }.groupBy({ it.first.id }, { it.second }).mapValues { it.value.sum() }.entries
        .sortedByDescending { it.value + NuvioCConciergeEngine.dayPush(who + "maker${it.key}", today) }.take(5).map { it.key }

    private fun nextInSets(me: Mine, today: LocalDate): List<Light> = me.source.collections.values.mapNotNull { c ->
        val seen = c.parts.indices.filter { NuvioCConciergeEngine.keyOf(false, c.parts[it].first) in me.seen }
        if (seen.isEmpty()) null else c.parts.drop(seen.max() + 1).firstOrNull() ?: c.parts.filterIndexed { i, _ -> i !in seen }.firstOrNull()
    }.map { Light(it.first) }.sortedByDescending { NuvioCConciergeEngine.dayPush(me.who + "set${it.id}", today) }

    private fun pairsOf(liked: List<Signal>, relatedOf: Map<String, List<Light>>, today: LocalDate): List<Signal> =
        liked.filter { relatedOf[it.key].orEmpty().size >= 8 }.sortedByDescending { NuvioCConciergeEngine.dayPush("because" + it.key, today) + 0.1 * it.z }.take(2)

    // ---- round 119: the day's subjects ---------------------------------------------------------------------

    /** Adds a row for each of today's subjects to both sides. One that finds too little gives way to the next in line. */
    private suspend fun subjects(
        films: SavedSide, shows: SavedSide, me: Mine, old: DayFile, today: LocalDate, now: Long, config: NuvioCConciergeConfig, net: Net, rowsShown: MutableMap<String, String>
    ): Pair<SavedSide, SavedSide> {
        val rain = runCatching { if (today.isAfter(today())) NuvioCWeather90.rainTomorrow(context) else NuvioCWeather90.rainToday(context) }.getOrDefault(false)
        val used = (films.keys() - films.next.map { it.key }.toSet() + (shows.keys() - shows.next.map { it.key }.toSet())).toHashSet()
        val f = ArrayList<SavedRow>(); val s = ArrayList<SavedRow>()
        var made = 0
        for (spec in NuvioCConciergeRows119.choose(today, old.rowsShown, films.usual.ifEmpty { shows.usual }, rain, me.who)) {
            if (made == NuvioCConciergeRows119.ROWS_A_DAY) break
            val a = subject(spec, false, me, old, today, now, config, net, used)
            val b = subject(spec, true, me, old, today, now, config, net, used)
            if (a.size + b.size < 6) continue
            made++
            used += a; used += b
            rowsShown[spec.key] = today.toString()
            val name = NuvioCConciergeRows119.name(spec, today)
            if (a.isNotEmpty()) f += SavedRow(spec.id, name, a)
            if (b.isNotEmpty()) s += SavedRow(spec.id, name, b)
        }
        return films.copy(rows = films.rows + f) to shows.copy(rows = shows.rows + s)
    }

    /** One side of one subject: what TMDB lists for it, best for this profile first. Two pages at most, the details of 16 titles. */
    private suspend fun subject(
        spec: NuvioCConciergeRows119.Spec, show: Boolean, me: Mine, old: DayFile, today: LocalDate, now: Long, config: NuvioCConciergeConfig, net: Net, used: Set<String>
    ): List<String> {
        val type = if (show) "tv" else "movie"
        val looks = spec.looks(show)
        if (looks.isEmpty()) return emptyList()
        val found = LinkedHashMap<Int, Light>()
        fun open(l: Light) = NuvioCConciergeEngine.keyOf(show, l.id).let { it !in used && it !in me.seen && (old.hidden[it] ?: 0L) < now && !NuvioCConcierge140.rests(old.memory[it], today) }
        for (level in 0..1) {
            for ((i, look) in looks.withIndex()) {
                val ids = if (look.words.isEmpty()) emptyList() else look.words.mapNotNull { word(it, net) }
                if (look.words.isNotEmpty() && ids.isEmpty()) continue
                // round 140: a subject that comes back is read further down its list
                val first = if (NuvioCFeatures.CONCIERGE_PICKS_140 && level == 0) NuvioCConcierge140.page(today, me.who.hashCode().mod(7), 3, i) else 1
                for (page in first..(if (looks.size > 1) first else first + 1)) {
                    val key = "ctx|$type|${spec.key}|$i|$level|$page" + if (spec.key == "decade") "|${NuvioCConciergeRows119.decade(today)}" else ""
                    discover(key, type, NuvioCConciergeRows119.query(spec, look, show, level, page, today, ids), net, now).forEach { found.putIfAbsent(it.id, it) }
                }
            }
            if (found.values.count(::open) >= 14) break
        }
        val order = found.values.filter(::open).sortedByDescending { NuvioCConciergeEngine.quality(it.vote, it.votes, show) + NuvioCConciergeEngine.dayPush(me.who + NuvioCConciergeEngine.keyOf(show, it.id), today) }
        val pick = NuvioCConciergeRows119.rested(order, old.inRows, today) { NuvioCConciergeEngine.keyOf(show, it.id) }.take(16)
        val facts = facts(show, pick.map { it.id }, net, now) {}.filter { f ->
            f.poster != null && f.backdrop != null && (f.imdb == null || f.imdb !in me.seenImdb) && f.genres.none { it.lowercase() in config.leaveOut } &&
                NuvioCConciergeEngine.isOut(f, today) && !NuvioCConciergeEngine.isTvMovie(f) && !(NuvioCFeatures.CONCIERGE_PICKS_140 && me.anime(show) == 0.0 && NuvioCConcierge140.isAnime(f)) && !(NuvioCFeatures.CONCIERGE_NO_SHORTS_124 && NuvioCConciergeRows124.isShort(f)) && (if (spec.fewVotes) f.vote >= spec.floor else f.votes >= 10 && f.vote >= spec.floor - 0.4)
        }
        if (facts.size < 3) return emptyList()
        val signals = if (show) me.shows else me.films
        val related = if (NuvioCFeatures.CONCIERGE_PICKS_140) fans(show, signals) else emptyMap() // round 140: what people who like the same things liked
        val fit = NuvioCConciergeEngine.score(facts, if (related.isEmpty()) signals else signals.map { NuvioCConcierge140.recent(it, now) }, related, signals.count { it.rated }).map { it.fact }
            .let { l -> if (related.isEmpty()) l else NuvioCConcierge140.thin(l, NuvioCConcierge140.animeIn(me.anime(show), 12, NuvioCConciergeEngine.dayPush(me.who + "anime|${spec.key}", today) / 0.7 + 0.5)) { it } }
        return fit.let { if (NuvioCFeatures.CONCIERGE_ROWS_124) NuvioCConciergeRows124.shaped(it) else it }.map { it.key }.take(12)
    }

    /** Round 140: the "people also liked" lists that are on the TV already, as the scoring wants them (no request). */
    private fun fans(show: Boolean, signals: List<Signal>): Map<String, Map<String, Double>> {
        val mine = signals.mapTo(HashSet()) { it.key }
        val out = HashMap<String, HashMap<String, Double>>()
        listMap().forEach { (k, l) ->
            val key = k.removePrefix("rel|")
            if (key !== k && key in mine) l.items.forEachIndexed { i, x -> out.getOrPut(NuvioCConciergeEngine.keyOf(show, x.id)) { HashMap() }[key] = 1.0 - i / 25.0 }
        }
        return out
    }

    /** Round 124: films that opened in cinemas on this date, one question a year for the years it fell on a day films open. */
    private suspend fun onThisDay(films: SavedSide, me: Mine, old: DayFile, today: LocalDate, now: Long, config: NuvioCConciergeConfig, net: Net): SavedSide = coroutineScope {
        val used = films.keys().toSet()
        val found = NuvioCConciergeRows124.years(today).map { year ->
            async {
                val date = NuvioCConciergeRows124.anniversary(today, year).toString()
                discover("otd|$date", "movie", mapOf(
                    "region" to "US", "with_release_type" to "2|3", "release_date.gte" to date, "release_date.lte" to date, "vote_count.gte" to "300", "sort_by" to "vote_count.desc", "without_genres" to "99,10770"
                ), net, now).filter { it.date?.take(4)?.toIntOrNull() in (year - 1)..year } // not a film that came back to cinemas
            }
        }.awaitAll().flatten().distinctBy { it.id }
        val open = found.filter { l -> NuvioCConciergeEngine.keyOf(false, l.id).let { it !in used && it !in me.seen && (old.hidden[it] ?: 0L) < now } }
            .sortedByDescending { NuvioCConciergeEngine.quality(it.vote, it.votes, false) }.take(22)
        val facts = facts(false, open.map { it.id }, net, now) {}.filter { f ->
            f.poster != null && f.backdrop != null && (f.imdb == null || f.imdb !in me.seenImdb) && f.genres.none { it.lowercase() in config.leaveOut } &&
                NuvioCConciergeEngine.isOut(f, today) && !(NuvioCFeatures.CONCIERGE_PICKS_140 && me.anime(false) == 0.0 && NuvioCConcierge140.isAnime(f)) && !(NuvioCFeatures.CONCIERGE_NO_SHORTS_124 && NuvioCConciergeRows124.isShort(f)) && NuvioCConciergeEngine.quality(f) >= 6.0
        }
        if (facts.size < 5) return@coroutineScope films
        val best = NuvioCConciergeEngine.score(facts, me.films, emptyMap(), me.films.count { it.rated }).map { it.fact }
        films.copy(rows = films.rows + SavedRow(NuvioCConciergeRows124.ON_THIS_DAY, NuvioCConciergeRows124.onThisDay(today), NuvioCConciergeRows124.shaped(best).take(12).map { it.key }))
    }

    /** TMDB's id of a keyword, kept for good; 0 = it has none. */
    private suspend fun word(name: String, net: Net): Int? {
        val prefs = context.getSharedPreferences("nuvio_c_concierge_words", Context.MODE_PRIVATE)
        prefs.getInt(name, -1).takeIf { it >= 0 }?.let { return it.takeIf { id -> id > 0 } }
        val list = net.read { q -> api.keyword(q - "language" + ("query" to name)) }?.array("results") ?: return null
        val id = (list.firstOrNull { it.text("name").equals(name, true) } ?: list.firstOrNull())?.number("id") ?: 0
        prefs.edit().putInt(name, id).apply()
        return id.takeIf { it > 0 }
    }

    private fun genreId(name: String, show: Boolean): Int? = when (name) {
        "sci-fi" -> if (show) 10765 else 878
        "action" -> if (show) 10759 else 28
        "adventure" -> if (show) 10759 else 12
        "war" -> if (show) 10768 else 10752
        "fantasy" -> if (show) 10765 else 14
        "animation" -> 16
        "comedy" -> 35
        "crime" -> 80
        "drama" -> 18
        "family" -> 10751
        "mystery" -> 9648
        "western" -> 37
        "history" -> if (show) null else 36
        "horror" -> if (show) null else 27
        "music" -> if (show) null else 10402
        "romance" -> if (show) null else 10749
        "thriller" -> if (show) null else 53
        else -> null
    }

    // ---- TMDB ----------------------------------------------------------------------------------------------

    /** Requests of one build: a few at a time, and none while a film plays when it runs [quiet]ly. */
    private inner class Net(private val gate: Semaphore, private val quiet: Boolean, /** Round 124: the profile change it belongs to; null = it doesn't matter. */ private val move: Int? = null) {
        /** Round 124: behind Home two at a time; all of [gate] as soon as the page is open and waiting. */
        private val narrow = Semaphore(2)

        suspend fun <T> run(block: suspend () -> T?): T? = gate.withPermit { if (move != null && quiet && !pageOpen) narrow.withPermit { ask(block) } else ask(block) }

        private suspend fun <T> ask(block: suspend () -> T?): T? {
            if (quiet && NuvioCPlayback.active) NuvioCPlayback.state.first { !it }
            if (move != null && move != moves.get()) throw Moved()
            return try { withTimeoutOrNull(12_000) { block() } } catch (e: CancellationException) { throw e } catch (e: Exception) { null }
        }

        suspend fun read(call: suspend (Map<String, String>) -> Response<ResponseBody>): JsonObject? = run {
            val body = call(mapOf("api_key" to tmdbService.apiKey(), "language" to "en-US")).takeIf { it.isSuccessful }?.body()?.use { it.string() }
            body?.let { json.parseToJsonElement(it).jsonObject }
        }
    }

    private fun JsonObject.text(k: String) = (this[k] as? JsonPrimitive)?.contentOrNull?.takeIf { it.isNotBlank() && it != "null" }
    private fun JsonObject.number(k: String) = (this[k] as? JsonPrimitive)?.intOrNull
    private fun JsonObject.real(k: String) = (this[k] as? JsonPrimitive)?.doubleOrNull
    private fun JsonObject.array(k: String) = (this[k] as? JsonArray).orEmpty().mapNotNull { it as? JsonObject }

    private fun light(o: JsonObject): Light? {
        val id = o.number("id") ?: return null
        if (o.text("poster_path") == null) return null
        return Light(id, o.real("vote_average") ?: 0.0, o.number("vote_count") ?: 0, (o["genre_ids"] as? JsonArray).orEmpty().mapNotNull { (it as? JsonPrimitive)?.intOrNull }, o.text("release_date") ?: o.text("first_air_date"))
    }

    private suspend fun cached(key: String, days: Long, now: Long, read: suspend () -> List<Light>?): List<Light> {
        val map = listMap()
        map[key]?.takeIf { now - it.at < days * DAY_MS }?.let { return it.items }
        val fresh = read() ?: return map[key]?.items.orEmpty()
        map[key] = LightList(now, fresh)
        return fresh
    }

    private suspend fun relatedList(key: String, net: Net, now: Long, page: Int = 1): List<Light> = cached(if (page == 1) "rel|$key" else "rel$page|$key", 14, now) {
        val type = key.substringBefore(':')
        net.read { q -> api.related(type, key.substringAfter(':').toInt(), if (page == 1) q else q + ("page" to page.toString())) }?.array("results")?.mapNotNull(::light)
    }

    private suspend fun discover(key: String, type: String, query: Map<String, String>, net: Net, now: Long, cacheKey: String = key): List<Light> = cached("dis|$cacheKey", 3, now) {
        net.read { q -> api.discover(type, q + query.filterValues { it.isNotBlank() } + ("include_adult" to "false")) }?.array("results")?.mapNotNull(::light)
    }

    /** What a director (films) or a creator (shows) made. */
    private suspend fun madeBy(person: Int, show: Boolean, net: Net, now: Long): List<Light> = cached("by|$show|$person", 30, now) {
        net.read { q -> api.credits(person, if (show) "tv_credits" else "movie_credits", q) }?.array("crew")
            ?.filter { it.text("job") in (if (show) setOf("Creator", "Executive Producer") else setOf("Director")) }?.mapNotNull(::light)?.distinctBy { it.id }
    }

    /** Round 124: what an actor led. Of a show only those with a real part, not a visit to a talk show. */
    private suspend fun ledBy(person: Int, show: Boolean, net: Net, now: Long): List<Light> = cached("led|$show|$person", 30, now) {
        net.read { q -> api.credits(person, if (show) "tv_credits" else "movie_credits", q) }?.array("cast")
            ?.filter { if (show) (it.number("episode_count") ?: 0) >= 6 else (it.number("order") ?: 99) < 5 }?.mapNotNull(::light)
            ?.filter { l -> l.genres.none { it == 10763 || it == 10764 || it == 10767 || it == 99 } }?.distinctBy { it.id }
    }

    private suspend fun facts(show: Boolean, ids: List<Int>, net: Net, now: Long, step: (Float) -> Unit): List<Fact> = coroutineScope {
        val done = java.util.concurrent.atomic.AtomicInteger(0)
        ids.distinct().map { id -> async { fact(show, id, net, now).also { step(done.incrementAndGet().toFloat() / ids.size.coerceAtLeast(1)) } } }.awaitAll().filterNotNull()
    }

    private suspend fun fact(show: Boolean, id: Int, net: Net, now: Long): Fact? {
        val key = NuvioCConciergeEngine.keyOf(show, id)
        val map = factMap()
        val have = map[key]
        // a title whose home release was still ahead is read again sooner
        val open = have != null && !show && have.homeAt != null && have.homeAt > LocalDate.now().toString()
        // round 140: a title read before it has no subjects in words yet
        val wordless = NuvioCFeatures.CONCIERGE_PICKS_140 && have != null && have.keywords.isNotEmpty() && have.subjects.isEmpty()
        if (have != null && !wordless && now - have.at < (if (open) 5 else 60) * DAY_MS) return have
        val o = net.read { q ->
            api.details(if (show) "tv" else "movie", id, q + mapOf(
                "append_to_response" to if (show) "credits,keywords,images,external_ids" else "credits,keywords,images,release_dates",
                "include_image_language" to "en,null"
            ))
        } ?: return have
        return parse(show, id, o, now).let { f -> if (wordless) f.copy(alt = have?.alt, logo = have?.logo ?: f.logo, backdrop = have?.backdrop ?: f.backdrop, poster = have?.poster ?: f.poster, name = have?.name ?: f.name, overview = have?.overview ?: f.overview) else f }.also { map[key] = it }
    }

    private fun parse(show: Boolean, id: Int, o: JsonObject, now: Long): Fact {
        val credits = o["credits"] as? JsonObject
        val crew = credits?.array("crew").orEmpty()
        fun named(x: JsonObject) = x.number("id")?.let { i -> x.text("name")?.let { Named(i, it) } }
        val date = o.text(if (show) "first_air_date" else "release_date")
        val words = (o["keywords"] as? JsonObject)?.let { k -> k.array("keywords").ifEmpty { k.array("results") } }.orEmpty()
        val logo = (o["images"] as? JsonObject)?.array("logos").orEmpty().filter { it.text("file_path")?.endsWith(".png") == true }
            .maxWithOrNull(compareBy<JsonObject>({ if (it.text("iso_639_1") == "en") 1 else 0 }, { it.real("vote_average") ?: 0.0 }))?.text("file_path")
        return Fact(
            tmdb = id, show = show, name = o.text(if (show) "name" else "title").orEmpty(),
            imdb = (o.text("imdb_id") ?: (o["external_ids"] as? JsonObject)?.text("imdb_id"))?.takeIf { it.startsWith("tt") },
            year = date?.take(4)?.toIntOrNull(),
            genres = o.array("genres").mapNotNull { it.text("name") }.map(::tidyGenre).distinct(),
            makers = if (show) o.array("created_by").take(3).mapNotNull(::named) else crew.filter { it.text("job") == "Director" }.take(2).mapNotNull(::named),
            crew = crew.filter { it.text("job") in CREW }.mapNotNull { it.number("id") }.distinct().take(6),
            cast = credits?.array("cast").orEmpty().take(6).mapNotNull(::named),
            keywords = words.mapNotNull { it.number("id") }.filter { it !in EMPTY_WORDS }.take(20),
            subjects = words.filter { w -> w.number("id").let { it != null && it !in EMPTY_WORDS } }.take(20).map { it.text("name").orEmpty() }, // round 140
            runtime = if (show) (o["episode_run_time"] as? JsonArray)?.firstNotNullOfOrNull { (it as? JsonPrimitive)?.intOrNull } else o.number("runtime")?.takeIf { it > 0 },
            episodes = o.number("number_of_episodes"), seasons = o.number("number_of_seasons"),
            ended = o.text("status")?.lowercase() in setOf("ended", "canceled", "cancelled"),
            vote = o.real("vote_average") ?: 0.0, votes = o.number("vote_count") ?: 0, lang = o.text("original_language"),
            poster = o.text("poster_path")?.let { "https://image.tmdb.org/t/p/w342$it" },
            backdrop = o.text("backdrop_path")?.let { "https://image.tmdb.org/t/p/w1280$it" },
            logo = logo?.let { "https://image.tmdb.org/t/p/w500$it" },
            overview = o.text("overview"),
            setId = (o["belongs_to_collection"] as? JsonObject)?.number("id"), setName = (o["belongs_to_collection"] as? JsonObject)?.text("name"),
            homeAt = if (show) date else homeDate(o, date), at = now
        )
    }

    /** The first digital or disc release anywhere; a film without one counts as out four months after its premiere. */
    private fun homeDate(o: JsonObject, premiere: String?): String? {
        val dates = (o["release_dates"] as? JsonObject)?.array("results").orEmpty().flatMap { it.array("release_dates") }
            .filter { it.number("type") in 4..6 }.mapNotNull { it.text("release_date")?.take(10) }
        return dates.minOrNull() ?: premiere?.let { runCatching { LocalDate.parse(it.take(10)).plusDays(120).toString() }.getOrNull() }
    }

    // ---- files ---------------------------------------------------------------------------------------------

    private fun factMap(): ConcurrentHashMap<String, Fact> = facts ?: synchronized(fileLock) {
        facts ?: ConcurrentHashMap(runCatching { factsFile.takeIf { it.exists() }?.readText()?.let { json.decodeFromString<List<Fact>>(it) } }.getOrNull().orEmpty().associateBy { it.key }).also { facts = it }
    }

    private fun listMap(): ConcurrentHashMap<String, LightList> = lists ?: synchronized(fileLock) {
        lists ?: ConcurrentHashMap(runCatching { listsFile.takeIf { it.exists() }?.readText()?.let { json.decodeFromString<Map<String, LightList>>(it) } }.getOrNull().orEmpty()).also { lists = it }
    }

    private fun write(file: File, text: String) = runCatching {
        val tmp = File(file.path + ".tmp")
        tmp.writeText(text)
        if (!tmp.renameTo(file)) { file.writeText(text); tmp.delete() }
    }

    private fun saveFacts(keep: Set<String> = emptySet()) = synchronized(fileLock) {
        val map = facts ?: return@synchronized
        // the newest 2,400 titles are enough for a few profiles; the rest is read again if it ever comes up
        if (map.size > FACTS_MAX) map.values.let { all -> val stay = if (NuvioCFeatures.CONCIERGE_FIVE_129) keep + held() else keep; all.filter { it.key !in stay } }.sortedBy { it.at }.take(map.size - FACTS_MAX).forEach { map.remove(it.key) }
        write(factsFile, json.encodeToString(map.values.toList()))
    }

    /** Round 129: every title that stands on a page kept on this TV, whoever's it is: those stay when room is made. */
    private fun held(): Set<String> = context.filesDir.listFiles { f -> HELD_FILES.matches(f.name) }.orEmpty().flatMap { file ->
        runCatching { json.decodeFromString<DayFile>(file.readText()).let { it.films.keys() + it.shows.keys() } }.getOrDefault(emptyList())
    }.toSet()

    private fun saveLists(now: Long) = synchronized(fileLock) {
        val map = lists ?: return@synchronized
        map.entries.filter { now - it.value.at > 30 * DAY_MS }.forEach { map.remove(it.key) }
        write(listsFile, json.encodeToString<Map<String, LightList>>(HashMap(map)))
    }

    private fun day(profile: Int): DayFile = kept?.takeIf { it.first == profile }?.second ?: synchronized(fileLock) {
        val f = runCatching { dayFile(profile).takeIf { it.exists() }?.readText()?.let { json.decodeFromString<DayFile>(it) } }.getOrNull()?.takeIf { it.v == VERSION } ?: DayFile()
        kept = profile to f
        f
    }

    private fun save(profile: Int, f: DayFile) {
        kept = profile to f
        synchronized(fileLock) { write(dayFile(profile), json.encodeToString(f)) }
    }

    // ---- showing -------------------------------------------------------------------------------------------

    private fun show(profile: Int, f: DayFile, filling: Boolean) {
        if (profiles.activeProfileId.value == profile) _state.value = NuvioCConciergeState(profile, NuvioCConciergeStage.READY, view(f.films), view(f.shows), progress = if (filling && _state.value.profile == profile) _state.value.progress else 0f, filling = filling)
    }

    private fun publish(profile: Int, f: DayFile) {
        if (profiles.activeProfileId.value != profile) return
        val films = view(f.films)
        val shows = view(f.shows)
        _state.value = NuvioCConciergeState(profile, NuvioCConciergeStage.READY, films, shows)
        if (NuvioCFeatures.CONCIERGE_READY_119) { bars(profile, f, films, shows); return }
        val side = films.five.ifEmpty { shows.five }
        val name = profiles.profiles.value.firstOrNull { it.id == profile }?.name
        val seed = f.day.hashCode()
        val strip = NuvioCConciergeStrip(
            NuvioCConciergeEngine.barName(name),
            side.mapNotNull { c ->
                val role = c.role ?: return@mapNotNull null
                NuvioCConciergeStripItem(c.fact.key, c.fact.name, c.fact.backdrop, c.fact.logo, role.name, 
                    if (NuvioCFeatures.CONCIERGE_HERO_112) NuvioCConciergeWords112.sentence(role, c.fact, c.evidence.firstOrNull(), runCatching { LocalDate.parse(f.day) }.getOrDefault(today()), seed = role.ordinal * 7 + c.fact.tmdb)
                    else NuvioCConciergeEngine.sentence(role, c.fact, c.evidence.firstOrNull(), seed + c.fact.tmdb),
                    if (NuvioCFeatures.CONCIERGE_HERO_112) NuvioCConciergeWords112.facts(c.fact) else "")
            },
            shows = films.five.isEmpty()
        )
        if (saved.value != profile to strip) {
            saved.value = profile to strip
            synchronized(fileLock) { write(stripFile(profile), json.encodeToString(strip)) }
        }
    }

    /** Round 119: the bar of the day, left alone while its picks are the same, and the bars of the next two days. */
    private fun bars(profile: Int, f: DayFile, films: NuvioCConciergeSide, shows: NuvioCConciergeSide) {
        val day = runCatching { LocalDate.parse(f.day) }.getOrNull() ?: return
        val title = NuvioCConciergeEngine.barName(profiles.profiles.value.firstOrNull { it.id == profile }?.name)
        val onShows = films.five.isEmpty()
        fun item(c: NuvioCConciergeCard, on: LocalDate) = stripItem(c, on)
        val side = if (onShows) f.shows else f.films
        val ahead = view(side.copy(five = side.next, more = emptyList(), rows = emptyList())).five.mapIndexedNotNull { i, c -> item(c, day.plusDays(1L + i / BAR)) }
        synchronized(fileLock) { write(nextFile(profile), json.encodeToString(NuvioCConciergeStrip(title, ahead, onShows))) }
        if (f.day != today().toString()) return
        val strip = NuvioCConciergeStrip(title, (if (onShows) shows else films).let { s -> if (NuvioCFeatures.CONCIERGE_FIVE_129) (s.five + s.more).distinctBy { it.fact.key }.take(BAR) else s.five }.mapNotNull { item(it, day) }, onShows, f.day) // round 129: always five
        val now = saved.value.takeIf { it.first == profile }?.second
        if (now != null && now.day == strip.day && now.title == strip.title && now.items.map { it.key } == strip.items.map { it.key }) return
        saved.value = profile to strip
        synchronized(fileLock) { write(stripFile(profile), json.encodeToString(strip)) }
    }

    private fun stripItem(c: NuvioCConciergeCard, on: LocalDate): NuvioCConciergeStripItem? {
        val role = c.role ?: return null
        return NuvioCConciergeStripItem(
            c.fact.key, c.fact.name, c.fact.backdrop, c.fact.logo, role.name, NuvioCConciergeWords112.sentence(role, c.fact, c.evidence.firstOrNull(), on, seed = role.ordinal * 7 + c.fact.tmdb),
            NuvioCConciergeWords112.facts(c.fact), if (c.fact.show) "" else c.fact.imdb.orEmpty()
        )
    }

    private fun view(s: SavedSide): NuvioCConciergeSide {
        val ev = s.pool.associateBy({ it.key }, { c -> c.ev.map(::evidence) })
        fun card(key: String, role: Role?, why: String?): NuvioCConciergeCard? {
            val f = factMap()[key] ?: return null
            val e = ev[key].orEmpty()
            return NuvioCConciergeCard(f, role, why ?: if (role != null || e.isNotEmpty()) (if (NuvioCFeatures.CONCIERGE_PICKS_140) NuvioCConcierge140.reason(role ?: Role.NEXT, f, e) else NuvioCConciergeEngine.reason(role ?: Role.NEXT, f, e.firstOrNull())) else null, e)
        }
        return NuvioCConciergeSide(
            s.five.mapNotNull { p -> card(p.key, Role.entries.firstOrNull { it.name == p.role } ?: Role.NEXT, null) },
            s.rows.map { r -> NuvioCConciergeRow(r.id, r.title, r.keys.mapNotNull { card(it, null, r.why) }, r.rate, r.note) }.filter { it.cards.isNotEmpty() },
            s.more.mapNotNull { p -> card(p.key, Role.entries.firstOrNull { it.name == p.role } ?: Role.NEXT, null) }
        )
    }

    /** The active profile's name when it is a real one ("Charles"), else null. */
    fun profileName(): String? = NuvioCConciergeEngine.barName(profiles.profiles.value.firstOrNull { it.id == profiles.activeProfileId.value }?.name).removePrefix("Handpicked for ").takeIf { it != "you" }

    // ---- what the page asks --------------------------------------------------------------------------------

    /** "Not today" ([days] = 30) or "Not for me" (null): it leaves the page and the next best takes its place in the five. */
    suspend fun hide(key: String, days: Int?) = drop(key) { it.copy(hidden = it.hidden + (key to (days?.let { d -> System.currentTimeMillis() + d * DAY_MS } ?: FOREVER))) }

    /** Your score: to every service you're signed in to; kept here for a profile without one. True = saved. */
    suspend fun rate(fact: Fact, score: Int, stays: Boolean): Boolean {
        val on = runCatching { ratings.connected() }.getOrDefault(emptyList()).toSet()
        val target = NuvioCRatingTarget(fact.show, fact.imdb, fact.tmdb)
        val ok = if (on.isEmpty()) true else ratings.send(target, score, on).size < on.size
        if (!ok) return false
        val own: (DayFile) -> DayFile = { f -> if (on.isNotEmpty()) f else f.copy(scores = f.scores.filter { it.key != target.key } + MyScore(target.key, score, System.currentTimeMillis())) }
        if (stays) change(own) else drop(fact.key, own)
        return true
    }

    /** Round 118: rated elsewhere (the trackers have the score): only takes the card out of its row. */
    suspend fun rated(fact: Fact) { drop(fact.key) { it } }

    /** First visit: five favourites give it somewhere to start. */
    suspend fun startFrom(loved: List<Fact>) {
        val now = System.currentTimeMillis()
        change { f -> f.copy(day = "", skipped = loved.isEmpty(), scores = f.scores + loved.map { MyScore((if (it.show) "show:" else "movie:") + "tmdb" + it.tmdb, 9, now) }) }
        _state.value = NuvioCConciergeState(profile = profiles.activeProfileId.value)
        ensure(quiet = false, force = true)
    }

    /** Well-known titles for the first visit: ten films and six shows. */
    suspend fun wellKnown(): List<Fact> = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val net = Net(Semaphore(5), quiet = false)
        val films = discover("known|movie", "movie", mapOf("sort_by" to "vote_count.desc", "vote_average.gte" to "7.8"), net, now)
        val shows = discover("known|tv", "tv", mapOf("sort_by" to "vote_count.desc", "vote_average.gte" to "8.0"), net, now)
        val f = facts(false, films.take(14).map { it.id }, net, now) {}.distinctBy { it.setId ?: -it.tmdb }.take(10)
        val s = facts(true, shows.take(6).map { it.id }, net, now) {}
        (f.chunked(5).zip(s.chunked(3)) { a, b -> a + b }).flatten()
    }

    /** Forgets what was shown and hidden (not your ratings) and chooses again. */
    suspend fun reset() {
        change { it.copy(day = "", rules = 0, shown = emptyMap(), shownMore = emptyMap(), hidden = emptyMap(), themes = emptyMap(), rowsShown = emptyMap(), inRows = emptyMap(), seeds = emptyMap(), memory = emptyMap()) }
        ensure(quiet = true, force = true)
        if (!pageOpen) release()
    }

    /** A setting that changes the choice: the next look chooses again (kept lists, so quick). */
    suspend fun chooseAgain() { change { it.copy(day = "", rules = 0) }; ensure(quiet = true, force = true); if (!pageOpen) release() }

    private suspend fun change(f: (DayFile) -> DayFile) = withContext(Dispatchers.IO) {
        val p = profiles.activeProfileId.value
        val n = f(day(p))
        save(p, if (NuvioCFeatures.CONCIERGE_AHEAD_124) n.copy(redo = true) else n)
        if (n.day.isEmpty()) runCatching { aheadFile(p).delete() } // round 124: chosen by what no longer holds
    }

    /** [f] without title [key]; in the five, the next best takes its place. */
    private fun without(f: DayFile, key: String): DayFile {
        fun fix(s: SavedSide): SavedSide {
            val i = s.five.indexOfFirst { it.key == key }
            val rows = s.rows.map { r -> r.copy(keys = r.keys - key) }.filter { it.keys.isNotEmpty() }
            val pool = s.pool.filter { it.key != key }
            val more = s.more.filter { it.key != key }
            val ahead = s.next.filter { it.key != key }
            if (i < 0) return s.copy(rows = rows, pool = pool, more = more, next = ahead)
            val taken = (s.five + more).map { it.key }.toSet() + rows.flatMap { it.keys }
            val next = pool.firstOrNull { it.key !in taken && it.ev.isNotEmpty() } ?: pool.firstOrNull { it.key !in taken }
            val five = s.five.toMutableList().also { l -> if (next != null) l[i] = SavedPick(next.key, if (i == 0) Role.SURE.name else Role.NEXT.name) else l.removeAt(i) }
            return s.copy(five = five, rows = rows, pool = pool, more = more, next = ahead)
        }
        return if (key.startsWith("tv:")) f.copy(shows = fix(f.shows)) else f.copy(films = fix(f.films))
    }

    private suspend fun drop(key: String, also: (DayFile) -> DayFile) = withContext(Dispatchers.IO) {
        val p = profiles.activeProfileId.value
        val n = without(also(day(p)), key).let { if (NuvioCFeatures.CONCIERGE_AHEAD_124) it.copy(redo = true) else it }
        dropped += key
        save(p, n)
        val part = partial?.takeIf { it.first == p && it.second.day == today().toString() }?.second // round 124: the rows that are there already stay
        if (part != null) {
            val f = without(also(part), key)
            partial = p to f
            show(p, f, filling = true)
            return@withContext
        }
        val early = early(n, p, today()) // round 119: today's rows are still being made
        if (early != null) show(p, early, _state.value.filling) else publish(p, n)
    }

    /** How well it knows you: your own ratings hidden and guessed. First = films, second = shows; null = too few ratings. */
    suspend fun report(): Pair<NuvioCConciergeEngine.Report?, NuvioCConciergeEngine.Report?> = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val me = mine(day(profiles.activeProfileId.value), Net(Semaphore(2), quiet = true), now)
        val titles = me.source.titles.values.associateBy { NuvioCConciergeEngine.keyOf(it.isShow, it.tmdbId) }
        fun one(show: Boolean): NuvioCConciergeEngine.Report? {
            val signals = if (show) me.shows else me.films
            val rated = signals.filter { it.rated }.sortedByDescending { it.at }.take(240).mapNotNull { s ->
                val f = factMap()[s.key] ?: titles[s.key]?.let { t ->
                    Fact(t.tmdbId, t.isShow, t.name, t.imdbId, t.year, t.genres.distinct(), t.directors.map { Named(it.id, it.name) }, emptyList(), t.cast.map { Named(it.id, it.name) },
                        vote = t.vote ?: 0.0, votes = t.votes, setId = t.collectionId)
                }
                f?.let { s to it }
            }
            val related = HashMap<String, HashMap<String, Double>>()
            listMap().forEach { (k, l) ->
                if (k.startsWith("rel|" + if (show) "tv:" else "movie:")) l.items.forEachIndexed { i, x -> related.getOrPut(NuvioCConciergeEngine.keyOf(show, x.id)) { HashMap() }[k.removePrefix("rel|")] = 1.0 - i / 25.0 }
            }
            return NuvioCConciergeEngine.report(rated, signals.filter { !it.rated }, related)
        }
        val r = withContext(Dispatchers.Default) { one(false) to one(true) }
        saveFacts()
        if (!pageOpen) release()
        r
    }

    companion object {
        private const val TAG = "NuvioCConcierge"
        private const val VERSION = 1
        private const val DAY_MS = 24L * 60 * 60 * 1000
        private const val FOREVER = Long.MAX_VALUE
        private val ROWS = if (NuvioCFeatures.CONCIERGE_ROWS_119) 9 else 5
        /** How many picks the bar on Home has. */
        private const val BAR = 5
        /** Round 110: sets of five a day for each side, and the number of the rules they are chosen by. */
        private const val SETS = 4
        private val RULES = if (NuvioCFeatures.CONCIERGE_PICKS_140) 140 else 124
        /** Rows of titles you have seen or begun. */
        private val ALREADY_YOURS = setOf("left", "sets", NuvioCConciergeRows124.AGAIN)
        /** Round 124: how many days a page made ahead can wait for its day, and how far a title may lean to what you didn't like. */
        private const val AHEAD_KEEPS = 10L
        private const val LEANS_AWAY = -0.3
        private const val ROW_MAX = 16
        private const val FACTS_MAX = 2_400
        private val HELD_FILES = Regex("nuvio_c_concierge_(ahead_)?p\\d+\\.json")
        private val CREW = setOf("Writer", "Screenplay", "Director of Photography", "Original Music Composer")
        /** Words that say nothing about a story: based on a novel, woman director, credits scenes, sequel, independent film. */
        private val EMPTY_WORDS = setOf(818, 187056, 179430, 179431, 9663, 10183)
    }
}

/** What the bar on Home shows now, handed to Home without a dependency on the rest. */
object NuvioCConciergeBar {
    val strip = MutableStateFlow<NuvioCConciergeStrip?>(null)
}
