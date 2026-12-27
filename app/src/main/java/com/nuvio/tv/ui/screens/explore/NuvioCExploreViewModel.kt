package com.nuvio.tv.ui.screens.explore

// [fork] Nuvio C round 85 EXPLORE (plan claude/explore-build-plan.md): state of the Explore page.
// Start (L1) -> spin (L5) -> result (L6), or See all (L7). Counts are debounced (400 ms), one in flight, cancelled
// by any change and cached per filter set for the visit; personal filters (watched, library, Trakt hidden) run on
// ids built once per visit. Filters live in NuvioCExplorePrefs (per profile, synced) so they stay set.

import android.content.Context
import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import coil3.imageLoader
import coil3.request.CachePolicy
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.nuvio.tv.NuvioCFeatures
import com.nuvio.tv.data.nuvioc.NuvioCExploreCount
import com.nuvio.tv.data.nuvioc.NuvioCExploreFilterId
import com.nuvio.tv.data.nuvioc.NuvioCExploreFilters
import com.nuvio.tv.data.nuvioc.NuvioCExplorePersonal
import com.nuvio.tv.data.nuvioc.NuvioCExplorePick
import com.nuvio.tv.data.nuvioc.NuvioCExplorePrefs
import com.nuvio.tv.data.nuvioc.NuvioCExploreQuery
import com.nuvio.tv.data.nuvioc.NuvioCExploreRegion
import com.nuvio.tv.data.nuvioc.NuvioCExploreRepository
import com.nuvio.tv.data.nuvioc.NuvioCExploreRules
import com.nuvio.tv.data.nuvioc.NuvioCExploreSaved
import com.nuvio.tv.data.nuvioc.NuvioCExploreTitle
import com.nuvio.tv.data.nuvioc.NuvioCExploreType
import com.nuvio.tv.data.nuvioc.NuvioCSpinHistory77
import com.nuvio.tv.data.nuvioc.NuvioCSpinOutcome77
import com.nuvio.tv.data.nuvioc.NuvioCWatchFilter
import com.nuvio.tv.ui.components.NuvioCReelSpin
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class NuvioCExplorePhase { START, SPIN, RESULT, GRID }

/** What an Undo puts back (6 s): filters (Clear all, a grid pill) or a deleted saved set. */
data class NuvioCExploreUndo(
    val kind: Kind,
    val filters: NuvioCExploreFilters? = null,
    val saved: List<NuvioCExploreSaved>? = null,
    val token: Int,
    /** [fork] round 86: the deleted set's name, and the screen the Undo belongs to (shown inline there). */
    val name: String? = null,
    val where: NuvioCExplorePhase = NuvioCExplorePhase.START
) {
    enum class Kind { CLEARED, REMOVED, SAVED_DELETED }
}

@Immutable
data class NuvioCExploreUi(
    val phase: NuvioCExplorePhase = NuvioCExplorePhase.START,
    val type: NuvioCExploreType = NuvioCExploreType.MOVIES,
    val watch: NuvioCWatchFilter = NuvioCWatchFilter.UNWATCHED,
    val filters: NuvioCExploreFilters = NuvioCExploreFilters(),
    val region: NuvioCExploreRegion = NuvioCExploreRegion(NuvioCExploreRegion.DEFAULT),
    val saved: List<NuvioCExploreSaved> = emptyList(),
    val inUse: String? = null,
    /** TMDB matches per type (null = not known yet). */
    val counts: Map<NuvioCExploreType, Int?> = emptyMap(),
    val counting: Boolean = false,
    /** Personal filters still being checked (counts read "about N"). */
    val syncing: Boolean = true,
    val fan: List<NuvioCExploreTitle> = emptyList(),
    val error: Boolean = false,
    /** L8: the filter cutting the most and the matches without it. */
    val cutting: Pair<NuvioCExploreFilterId, Int>? = null,
    /** L9: every match was shown; the filter that limits the most (may be null). */
    val allSeen: Boolean = false,
    val limiting: NuvioCExploreFilterId? = null,
    // spin / result
    val pick: NuvioCExplorePick? = null,
    val spin: NuvioCReelSpin? = null,
    val reelMs: Int = REEL_FIRST_MS,
    val landed: Boolean = false,
    val changed: Boolean = false,
    val spunWith: NuvioCExploreFilters? = null,
    val ratings: com.nuvio.tv.domain.model.MDBListRatings? = null,
    val ratingsFor: String? = null,
    val ratingOrder: List<String> = com.nuvio.tv.domain.model.MDBListSettings.DEFAULT_RATING_ORDER,
    val starring: String? = null,
    val extrasFor: String? = null,
    // See all
    val grid: List<NuvioCExploreTitle> = emptyList(),
    val gridTotal: Int = 0,
    val gridLoading: Boolean = false,
    val gridEnd: Boolean = false,
    val gridError: Boolean = false,
    val sort: NuvioCExploreQuery.Sort = NuvioCExploreQuery.Sort.POPULAR,
    val gridFocus: Int = 0,
    val library: Set<String> = emptySet(),
    /** [fork] round 94 EXPLORE_GRID_MARKERS_94: See all titles (keys) that get the watched tick (films only). */
    val gridWatched: Set<String> = emptySet(),
    // misc
    val undo: NuvioCExploreUndo? = null,
    /** Saved filters: matches per set (refreshed when the dialog opens). */
    val savedCounts: Map<String, Int?> = emptyMap(),
    /** Filters of a loaded saved set that no longer exist. */
    val dropped: Int = 0,
    /** Bumped to send focus to a place on L1: 1 = Shuffle, 2 = See all. */
    val focusTo: Int = 0,
    val focusTick: Int = 0
) {
    val count: Int? get() = counts[type]
    /** Personal filters change what TMDB counted. */
    val about: Boolean get() = syncing || watch != NuvioCWatchFilter.ALL || filters.hideLibrary
    val setCount: Int get() = filters.setIds(type).size

    companion object {
        const val REEL_FIRST_MS = 1800
        const val REEL_QUICK_MS = 700
    }
}

/** [fork] round 86c EXPLORE_FRESH_VISIT: set by the sidebar when it opens Explore, read once when Explore shows. */
object NuvioCExploreVisit {
    @Volatile private var fresh = false
    fun markFresh() { fresh = true }
    internal fun takeFresh(): Boolean = fresh.also { fresh = false }
}

/** [fork] round 85: a one-shot starting point handed over by the Taste page ("Spin my taste", a genre / decade). */
object NuvioCExplorePreset {
    data class Preset(val genre: String? = null, val yearFrom: Int? = null, val yearTo: Int? = null)

    @Volatile private var pending: Preset? = null
    fun set(preset: Preset) { pending = preset }
    internal fun take(): Preset? = pending.also { pending = null }

    /** The Explore genre for a Taste genre name. */
    fun genreFor(name: String?): String? = when (name?.lowercase()) {
        "action" -> "action"; "adventure" -> "adventure"; "animation" -> "animation"; "comedy" -> "comedy"
        "crime" -> "crime"; "documentary" -> "documentary"; "drama" -> "drama"; "family" -> "family"
        "fantasy" -> "fantasy"; "history" -> "history"; "horror" -> "horror"; "music" -> "music"
        "mystery" -> "mystery"; "romance" -> "romance"; "sci-fi", "science fiction" -> "sci_fi"
        "thriller" -> "thriller"; "war" -> "war"; "western" -> "western"
        else -> null
    }
}

internal fun exploreBackdropRequest(context: Context, url: String): ImageRequest =
    ImageRequest.Builder(context.applicationContext)
        .data(url)
        .size(1280, 720)
        .memoryCacheKey("nuvioc_shuffle_bd_$url")
        .diskCacheKey(url)
        .memoryCachePolicy(CachePolicy.ENABLED)
        .diskCachePolicy(CachePolicy.ENABLED)
        .crossfade(false)
        .build()

@HiltViewModel
class NuvioCExploreViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val repo: NuvioCExploreRepository,
    private val prefs: NuvioCExplorePrefs,
    private val profiles: com.nuvio.tv.core.profile.ProfileManager,
    private val mdbList: com.nuvio.tv.data.repository.MDBListRepository,
    private val tmdbMetadata: com.nuvio.tv.core.tmdb.TmdbMetadataService,
    private val tmdbService: com.nuvio.tv.core.tmdb.TmdbService
) : ViewModel() {

    private val _ui = MutableStateFlow(fromPrefs(NuvioCExploreUi()))
    val ui: StateFlow<NuvioCExploreUi> = _ui.asStateFlow()

    private var personalJob: Deferred<NuvioCExplorePersonal>? = null
    private var countJob: Job? = null
    private var rollJob: Job? = null
    private var gridJob: Job? = null
    private var ratingsJob: Job? = null
    private var extrasJob: Job? = null
    private var undoJob: Job? = null
    private var token = 0
    private var undoToken = 0
    private var titleOpened = false
    private val rejected = HashSet<String>()
    private val countCache = HashMap<String, NuvioCExploreCount>()
    private var pager: NuvioCExploreRepository.Pager? = null
    private var lastStrip: List<String> = emptyList()
    /** [fork] round 86: new fan picks each visit. */
    private var fanSeed: Long = System.nanoTime()
    /** [fork] round 86 EXPLORE_BACK_TO_GRID: the spin came from See all (Shuffle these), so Back returns there. */
    private var fromGrid = false

    init {
        // Another profile (or a sync from another TV) changed what is stored: take it, reload for the new profile.
        viewModelScope.launch {
            profiles.activeProfileId.drop(1).collect {
                personalJob?.cancel(); personalJob = null
                countCache.clear(); rejected.clear()
                fanJob?.cancel(); aheadJob?.cancel(); nextFan = null
                rollJob?.cancel(); gridJob?.cancel()
                _ui.value = fromPrefs(NuvioCExploreUi())
                startPersonal()
                recount()
            }
        }
        viewModelScope.launch {
            prefs.config.drop(1).collect { c ->
                val u = _ui.value
                if (c.filters != u.filters || c.type != u.type || c.watch != u.watch || c.region != u.region.code ||
                    c.saved != u.saved || c.inUse != u.inUse) {
                    val filtersMoved = c.filters != u.filters || c.type != u.type || c.watch != u.watch || c.region != u.region.code
                    _ui.update { fromPrefs(it) }
                    if (filtersMoved) { markChanged(); recount() }
                }
            }
        }
    }

    private fun fromPrefs(ui: NuvioCExploreUi): NuvioCExploreUi {
        val c = prefs.config.value
        return ui.copy(type = c.type, watch = c.watch, filters = c.filters, region = NuvioCExploreRegion(c.region), saved = c.saved, inUse = c.inUse)
    }

    // ---- visits ------------------------------------------------------------------------------------

    /** Each time the page comes into view. Back from details keeps the result or grid; otherwise L1. */
    fun onScreenShown() {
        if (NuvioCExploreVisit.takeFresh()) openFresh() // [fork] round 86c: entered from the sidebar
        if (titleOpened) {
            titleOpened = false
            return
        }
        rollJob?.cancel()
        token++
        rejected.clear()
        if (!NuvioCFeatures.EXPLORE_FAN_STEADY_128) fanSeed = System.nanoTime() // round 128: onScreenHidden has set it with the posters
        fromGrid = false
        personalJob?.cancel(); personalJob = null
        _ui.update { fromPrefs(it).copy(phase = NuvioCExplorePhase.START, pick = null, spin = null, landed = false, allSeen = false, changed = false, focusTo = 1, focusTick = it.focusTick + 1) }
        startPersonal()
        val preset = NuvioCExplorePreset.take()
        if (preset != null) {
            val f = _ui.value.filters.cleared().let { base ->
                (preset.genre?.let { base.withGenres(listOf(it), all = false) } ?: base).copy(yearFrom = preset.yearFrom, yearTo = preset.yearTo)
            }
            prefs.setFilters(f)
            _ui.update { it.copy(filters = f, inUse = null) }
            recount()
            shuffle()
        } else recount()
    }

    /**
     * [fork] round 86b EXPLORE_FRESH_VISIT (owner's pick: screen and filters): entering Explore from the sidebar is a
     * fresh visit: start screen, every filter back to Any (Pool kept since round 94; type and the watched chip kept), no loaded
     * set. Back from a title's details still keeps the result or the grid. Saved filters is how a set is kept.
     */
    fun openFresh() {
        titleOpened = false
        if (!NuvioCFeatures.EXPLORE_FRESH_VISIT) return
        rollJob?.cancel(); gridJob?.cancel(); undoJob?.cancel()
        fromGrid = false
        val f = _ui.value.filters.cleared().let { c -> if (NuvioCFeatures.EXPLORE_KEEP_POOL_94) c.copy(pool = _ui.value.filters.pool) else c } // [fork] round 94
        if (f != _ui.value.filters) prefs.setFilters(f)
        _ui.update { it.copy(filters = f, inUse = prefs.config.value.inUse, undo = null, dropped = 0, allSeen = false, grid = emptyList(), pick = null, spin = null, landed = false, phase = NuvioCExplorePhase.START) }
    }

    // ---- [fork] round 128 EXPLORE_FAN_STEADY_128: the next visit's three posters, ready before it starts ----
    /** The fan's size on screen, so the pictures are loaded once, at the size they are drawn. */
    @Volatile var fanSize128: Pair<Int, Int> = 296 to 444
    private var fanJob: Job? = null
    private var aheadJob: Job? = null
    private var nextFan: Pair<Long, List<NuvioCExploreTitle>>? = null

    /** The page has left the screen, and not for a title: the next visit finds the start screen with its own three posters on it. */
    fun onScreenHidden() {
        if (titleOpened) return
        val next = nextFan
        nextFan = null
        fanJob?.cancel(); rollJob?.cancel()
        token++
        next?.let { fanSeed = it.first }
        _ui.update { it.copy(phase = NuvioCExplorePhase.START, pick = null, spin = null, landed = false, fan = next?.second ?: it.fan) }
    }

    private suspend fun loadPosters(titles: List<NuvioCExploreTitle>) = kotlinx.coroutines.coroutineScope {
        val (w, h) = fanSize128
        titles.mapNotNull { it.item.poster }.map { url ->
            async { runCatching { context.imageLoader.execute(ImageRequest.Builder(context).data(url).size(w, h).build()) } }
        }.forEach { it.await() }
    }

    private suspend fun fanOf(c: NuvioCExploreCount, key: String, seed: Long, p: NuvioCExplorePersonal?): List<NuvioCExploreTitle> {
        val kept = ArrayList<NuvioCExploreTitle>()
        val pool = if (NuvioCFeatures.EXPLORE_FAN_RANDOM) c.fan.shuffled(java.util.Random(seed xor key.hashCode().toLong())) else c.fan
        for (t in pool) {
            if (kept.size >= 3) break
            if (p == null || keeps(t, p, _ui.value, spin = false)) kept += t
        }
        if (kept.isEmpty() && pool.isNotEmpty()) kept += pool.take(3)
        return kept
    }

    /** One change: once your watched titles are known (4 s at most) and the pictures are loaded (3 s at most). */
    private fun steadyFan(given: NuvioCExploreCount?) {
        fanJob?.cancel()
        val u = _ui.value
        val key = cacheKey(u.filters, u.type, u.region)
        fanJob = viewModelScope.launch {
            val p = kotlinx.coroutines.withTimeoutOrNull(4_000L) { personal() }
            val c = given ?: countCache[key] ?: return@launch
            val kept = fanOf(c, key, fanSeed, p)
            if (kept.map { it.key } != _ui.value.fan.map { it.key }) {
                kotlinx.coroutines.withTimeoutOrNull(3_000L) { loadPosters(kept) }
                _ui.update { if (it.filters == u.filters && it.type == u.type) it.copy(fan = kept) else it }
            }
            if (p != null) prepareNext(p)
        }
    }

    /** A sidebar visit starts with every filter but Pool on Any, so its posters come from that set. */
    private fun prepareNext(p: NuvioCExplorePersonal) {
        val u = _ui.value
        val f = if (!NuvioCFeatures.EXPLORE_FRESH_VISIT) u.filters
            else u.filters.cleared().let { c -> if (NuvioCFeatures.EXPLORE_KEEP_POOL_94) c.copy(pool = u.filters.pool) else c }
        val key = cacheKey(f, u.type, u.region)
        aheadJob?.cancel()
        nextFan = null
        aheadJob = viewModelScope.launch {
            delay(1_500L)
            val c = countCache[key] ?: return@launch // only from what is already here, no request of its own
            val seed = System.nanoTime()
            val kept = fanOf(c, key, seed, p)
            loadPosters(kept)
            nextFan = seed to kept
        }
    }

    /** Sidebar pressed again while here: back to the start screen. */
    fun backToStart() {
        fromGrid = false
        rollJob?.cancel()
        gridJob?.cancel()
        token++
        _ui.update { it.copy(phase = NuvioCExplorePhase.START, landed = false, spin = null, changed = false, focusTo = 1, focusTick = it.focusTick + 1) }
    }

    /** Back from the grid: L1 with focus on See all. */
    fun backFromGrid() {
        gridJob?.cancel()
        _ui.update { it.copy(phase = NuvioCExplorePhase.START, focusTo = 2, focusTick = it.focusTick + 1) }
    }

    fun onOpenTitle() { titleOpened = true }

    private fun startPersonal() {
        _ui.update { it.copy(syncing = true) }
        val job = viewModelScope.async { runCatching { repo.personal() }.getOrDefault(NuvioCExplorePersonal.EMPTY) }
        personalJob = job
        viewModelScope.launch {
            val p = job.await()
            if (personalJob === job) _ui.update { it.copy(syncing = false, library = p.library) }
            // the fan follows the personal filters once they are known
            if (personalJob === job) refreshFan()
        }
    }

    private suspend fun personal(): NuvioCExplorePersonal =
        (personalJob ?: viewModelScope.async { repo.personal() }.also { personalJob = it }).await()

    /** The personal filters (and, for a spin, the seen memory) for one title. */
    private suspend fun keeps(t: NuvioCExploreTitle, p: NuvioCExplorePersonal, u: NuvioCExploreUi, spin: Boolean): Boolean {
        if (!NuvioCFeatures.EXPLORE_PERSONAL_FILTERS) return !spin || (t.item.identity !in rejected && !repo.seenRecently(t.item))
        if (p.hidden(t)) return false
        if (u.filters.hideLibrary && p.inLibrary(t)) return false
        if (spin && (t.item.identity in rejected || repo.seenRecently(t.item))) return false
        return when (u.watch) {
            NuvioCWatchFilter.UNWATCHED -> !repo.isWatched(t, p)
            NuvioCWatchFilter.WATCHED -> repo.isWatched(t, p)
            NuvioCWatchFilter.ALL -> true
        }
    }

    // ---- filters -----------------------------------------------------------------------------------

    private fun markChanged() {
        val u = _ui.value
        if (u.phase == NuvioCExplorePhase.RESULT || u.phase == NuvioCExplorePhase.SPIN) _ui.update { it.copy(changed = it.spunWith != null && it.spunWith != it.filters) }
    }

    fun setFilters(f: NuvioCExploreFilters) {
        if (f == _ui.value.filters) return
        prefs.setFilters(f)
        _ui.update { it.copy(filters = f, inUse = prefs.config.value.inUse, allSeen = false, dropped = 0) }
        markChanged()
        recount()
        if (_ui.value.phase == NuvioCExplorePhase.GRID) openGrid()
    }

    fun setType(type: NuvioCExploreType) {
        if (type == _ui.value.type) return
        prefs.setType(type)
        _ui.update { it.copy(type = type, allSeen = false, changed = it.phase == NuvioCExplorePhase.RESULT) }
        recount()
        if (_ui.value.phase == NuvioCExplorePhase.GRID) openGrid()
    }

    fun setWatch(w: NuvioCWatchFilter) {
        if (w == _ui.value.watch) return
        prefs.setWatch(w)
        _ui.update { it.copy(watch = w, allSeen = false, changed = it.phase == NuvioCExplorePhase.RESULT) }
        refreshFan()
        if (_ui.value.phase == NuvioCExplorePhase.GRID) openGrid()
    }

    /** Clear all: every filter to Any, Pool to Wide; type and the Unwatched chip kept. Undo for 6 s. */
    fun clearAll() {
        val before = _ui.value.filters
        if (before == before.cleared()) return
        setFilters(before.cleared())
        offerUndo(NuvioCExploreUndo(NuvioCExploreUndo.Kind.CLEARED, filters = before, token = ++undoToken))
    }

    /** One filter back to Any (a grid pill, Loosen). [undo] = offer Undo. */
    fun removeFilter(id: NuvioCExploreFilterId, undo: Boolean = true) {
        val before = _ui.value.filters
        setFilters(before.without(id))
        if (undo) offerUndo(NuvioCExploreUndo(NuvioCExploreUndo.Kind.REMOVED, filters = before, token = ++undoToken, name = id.name))
    }

    private fun offerUndo(given: NuvioCExploreUndo) {
        undoJob?.cancel()
        val u = given.copy(where = _ui.value.phase)
        _ui.update { it.copy(undo = u) }
        undoJob = viewModelScope.launch {
            delay(UNDO_MS)
            _ui.update { if (it.undo?.token == u.token) it.copy(undo = null) else it }
        }
    }

    fun undo() {
        val u = _ui.value.undo ?: return
        _ui.update { it.copy(undo = null) }
        when (u.kind) {
            NuvioCExploreUndo.Kind.CLEARED, NuvioCExploreUndo.Kind.REMOVED -> u.filters?.let { setFilters(it) }
            NuvioCExploreUndo.Kind.SAVED_DELETED -> u.saved?.let { prefs.restoreSaved(it) }
        }
    }

    fun dismissUndo() = _ui.update { it.copy(undo = null) }

    // ---- counting (plan A3 Counting, L8) -------------------------------------------------------------

    private fun cacheKey(f: NuvioCExploreFilters, type: NuvioCExploreType, region: NuvioCExploreRegion) = "${type.key}|${region.code}|${f.encode()}"

    fun recount() {
        countJob?.cancel()
        val u = _ui.value
        _ui.update { it.copy(counting = true, cutting = null, error = false) }
        countJob = viewModelScope.launch {
            delay(COUNT_PAUSE_MS)
            val key = cacheKey(u.filters, u.type, u.region)
            val c = countCache[key] ?: repo.count(u.filters, u.type, u.region)?.also { countCache[key] = it }
            if (c == null) {
                _ui.update { it.copy(counting = false, error = it.counts[u.type] == null) }
                return@launch
            }
            lastStrip = c.fan.mapNotNull { it.item.poster }
            _ui.update { it.copy(counts = it.counts + (u.type to c.total), counting = false, error = false) }
            refreshFan(c)
            // L8: one count per set filter with that filter removed, only at 0
            if (c.total == 0 && NuvioCFeatures.EXPLORE_NO_MATCH_HINT) {
                val without = HashMap<NuvioCExploreFilterId, Int>()
                for (id in NuvioCExploreRules.countable(u.filters, u.type)) {
                    repo.total(u.filters.without(id), u.type, u.region)?.let { without[id] = it }
                }
                val cut = NuvioCExploreRules.cuttingMost(without)
                _ui.update { if (it.filters == u.filters && it.type == u.type) it.copy(cutting = cut) else it }
            }
        }
    }

    /** The fan: the first 3 of page 1 that pass the personal filters (no extra request). */
    private fun refreshFan(given: NuvioCExploreCount? = null) {
        if (!NuvioCFeatures.EXPLORE_LIVE_FAN) return
        if (NuvioCFeatures.EXPLORE_FAN_STEADY_128) { steadyFan(given); return }
        val u = _ui.value
        val c = given ?: countCache[cacheKey(u.filters, u.type, u.region)] ?: return
        viewModelScope.launch {
            val done = personalJob?.isCompleted == true
            val p = if (done) personal() else null
            val kept = ArrayList<NuvioCExploreTitle>()
            // [fork] round 86 EXPLORE_FAN_RANDOM: three random matches (seeded per visit, so stable while you look)
            val pool = if (NuvioCFeatures.EXPLORE_FAN_RANDOM) c.fan.shuffled(java.util.Random(fanSeed xor cacheKey(u.filters, u.type, u.region).hashCode().toLong())) else c.fan
            for (t in pool) {
                if (kept.size >= 3) break
                if (p == null || keeps(t, p, _ui.value, spin = false)) kept += t
            }
            if (kept.isEmpty() && pool.isNotEmpty()) kept += pool.take(3)
            _ui.update { if (it.filters == u.filters && it.type == u.type) it.copy(fan = kept) else it }
        }
    }

    // ---- shuffling -----------------------------------------------------------------------------------

    /** Shuffle (L1) or Shuffle again (L6, always the short re-spin). */
    fun shuffle() {
        rollJob?.cancel()
        val u = _ui.value
        if (u.count == 0) return
        if (u.phase == NuvioCExplorePhase.START) fromGrid = false
        val quick = NuvioCFeatures.EXPLORE_QUICK_RESPIN && u.phase == NuvioCExplorePhase.RESULT
        val myToken = ++token
        val from = u.pick?.item?.poster ?: u.fan.getOrNull(1)?.item?.poster ?: u.fan.firstOrNull()?.item?.poster
        val fillers = (listOf(from) + lastStrip + u.fan.mapNotNull { it.item.poster }).filter { !it.isNullOrBlank() }.distinct().take(16)
        _ui.update {
            it.copy(
                phase = NuvioCExplorePhase.SPIN, landed = false, allSeen = false, changed = false, spunWith = it.filters,
                spin = com.nuvio.tv.ui.components.nuvioCReelPending(myToken, fillers),
                reelMs = if (quick) NuvioCExploreUi.REEL_QUICK_MS else NuvioCExploreUi.REEL_FIRST_MS
            )
        }
        u.pick?.let { NuvioCSpinHistory77.mark(context, it.item.id, NuvioCSpinOutcome77.SHUFFLED_PAST) }
        val since = android.os.SystemClock.elapsedRealtime()
        rollJob = viewModelScope.launch {
            val pick = pickOne(u)
            land(myToken, pick, since, quick, u)
        }
    }

    private suspend fun pickOne(u: NuvioCExploreUi): NuvioCExplorePick? {
        val p = personal()
        val watched = if (u.watch == NuvioCWatchFilter.UNWATCHED) p.watched else emptySet()
        repeat(PICK_TRIES) {
            val t = repo.draw(u.filters, u.type, u.region) { c -> keeps(c, p, u, spin = true) } ?: return null
            val checked = runCatching { repo.check(t, watched, u.region) }.getOrNull()
            if (checked != null) {
                repo.markSeen(t.item)
                if (checked.item.identity != t.item.identity) repo.markSeen(checked.item)
                return checked
            }
            rejected += t.item.identity
        }
        return null
    }

    private suspend fun land(myToken: Int, pick: NuvioCExplorePick?, since: Long, quick: Boolean, u: NuvioCExploreUi) {
        if (token != myToken) return
        if (pick == null) {
            // L9 (or nothing at all): back to the start screen with the reason
            var limiting: NuvioCExploreFilterId? = null
            if (NuvioCFeatures.EXPLORE_NO_MATCH_HINT) {
                val without = HashMap<NuvioCExploreFilterId, Int>()
                for (id in NuvioCExploreRules.countable(u.filters, u.type)) repo.total(u.filters.without(id), u.type, u.region)?.let { without[id] = it }
                limiting = NuvioCExploreRules.cuttingMost(without)?.first
            }
            _ui.update { it.copy(phase = NuvioCExplorePhase.START, spin = null, pick = null, allSeen = true, limiting = limiting, focusTo = 1, focusTick = it.focusTick + 1) }
            return
        }
        pick.item.background?.let { context.imageLoader.enqueue(exploreBackdropRequest(context, it)) }
        val minPending = if (quick) 250L else 600L
        val shown = android.os.SystemClock.elapsedRealtime() - since
        if (shown < minPending) delay(minPending - shown)
        val strip = (lastStrip + u.fan.mapNotNull { it.item.poster }).filter { it != pick.item.poster }.distinct().shuffled().take(16)
        _ui.update { if (token != myToken) it else it.copy(pick = pick, spin = com.nuvio.tv.ui.components.nuvioCReelLanding(myToken, pick.item.poster, strip)) }
        NuvioCSpinHistory77.add(context, pick.item, spinLabel(u))
        loadRatings(pick)
        loadStarring(pick)
    }

    /** Short label of the spin for Recent spins (type and how many filters). */
    private fun spinLabel(u: NuvioCExploreUi): String = u.filters.setIds(u.type).size.takeIf { it > 0 }?.let { "filters:$it" } ?: ""

    fun onLanded(spinToken: Int) {
        if (spinToken != token) return
        _ui.update { it.copy(phase = NuvioCExplorePhase.RESULT, landed = true) }
    }

    /** Back from the reel or the result: L1, focus on Shuffle (or See all, on the same poster, after Shuffle these). */
    fun backFromResult() {
        rollJob?.cancel()
        token++
        if (fromGrid && NuvioCFeatures.EXPLORE_BACK_TO_GRID && _ui.value.grid.isNotEmpty()) {
            fromGrid = false
            _ui.update { it.copy(phase = NuvioCExplorePhase.GRID, landed = false, spin = null, changed = false) }
            return
        }
        fromGrid = false
        _ui.update { it.copy(phase = NuvioCExplorePhase.START, landed = false, spin = null, changed = false, focusTo = 1, focusTick = it.focusTick + 1) }
    }

    /** Start over (L9): this profile's seen titles are forgotten; Recent spins stay. */
    fun startOver() {
        repo.clearSeen()
        rejected.clear()
        _ui.update { it.copy(allSeen = false) }
        shuffle()
    }

    /** Spin similar: one of TMDB's recommendations for the pick that passes the personal filters. */
    fun spinSimilar() {
        val current = _ui.value.pick?.item ?: return
        if (current.tmdbId == null) return shuffle()
        rollJob?.cancel()
        val u = _ui.value
        val myToken = ++token
        val fillers = (listOf(current.poster) + lastStrip).filter { !it.isNullOrBlank() }.distinct().take(16)
        _ui.update { it.copy(phase = NuvioCExplorePhase.SPIN, landed = false, spin = com.nuvio.tv.ui.components.nuvioCReelPending(myToken, fillers), reelMs = NuvioCExploreUi.REEL_QUICK_MS) }
        val since = android.os.SystemClock.elapsedRealtime()
        rollJob = viewModelScope.launch {
            val p = personal()
            val recent = NuvioCSpinHistory77.ids(context) + current.id
            val watched = if (u.watch == NuvioCWatchFilter.UNWATCHED) p.watched else emptySet()
            var found: NuvioCExplorePick? = null
            for (t in repo.similar(current).filter { it.item.id !in recent }.shuffled().take(8)) {
                if (!keeps(t, p, u, spin = false)) continue
                found = runCatching { repo.check(t, watched, u.region) }.getOrNull() ?: continue
                break
            }
            land(myToken, found ?: pickOne(u), since, true, u)
        }
    }

    // MDBList ratings for the landed title only (same call and cache as the details page)
    private fun loadRatings(pick: NuvioCExplorePick) {
        ratingsJob?.cancel()
        val item = pick.item
        val key = item.imdbId?.takeIf { it.isNotBlank() } ?: item.tmdbId?.let { "tmdb:$it" } ?: item.id
        _ui.update { it.copy(ratings = null, ratingsFor = key) }
        ratingsJob = viewModelScope.launch {
            val ratings = runCatching { mdbList.nuvioCRatingsForItem(key, item.type) }.getOrNull()?.takeUnless { it.isEmpty() }
            val order = runCatching { mdbList.nuvioCRatingOrder() }.getOrNull()?.takeIf { it.isNotEmpty() }
            _ui.update { if (it.ratingsFor != key) it else it.copy(ratings = ratings, ratingOrder = order ?: it.ratingOrder) }
        }
    }

    private fun loadStarring(pick: NuvioCExplorePick) {
        extrasJob?.cancel()
        val item = pick.item
        _ui.update { it.copy(starring = null, extrasFor = item.id) }
        extrasJob = viewModelScope.launch {
            val id = item.tmdbId?.toString()
                ?: item.imdbId?.takeIf { it.startsWith("tt") }?.let { imdb -> runCatching { tmdbService.ensureTmdbId(imdb, if (item.isShow) "series" else "movie") }.getOrNull() }
                ?: return@launch
            val type = if (item.isShow) com.nuvio.tv.domain.model.ContentType.SERIES else com.nuvio.tv.domain.model.ContentType.MOVIE
            val e = runCatching { tmdbMetadata.fetchEnrichment(id, type) }.getOrNull()
            val starring = com.nuvio.tv.ui.components.NuvioCStarring77.line(e?.castMembers?.map { it.name })
            _ui.update { if (it.extrasFor != item.id) it else it.copy(starring = starring) }
        }
    }

    // ---- Recent spins -------------------------------------------------------------------------------

    fun spinHistory() = NuvioCSpinHistory77.list(context)
    fun clearSpinHistory() = NuvioCSpinHistory77.clear(context)
    fun markSpin(id: String, outcome: NuvioCSpinOutcome77) = NuvioCSpinHistory77.mark(context, id, outcome)

    // ---- See all (L7, L7b) -----------------------------------------------------------------------------

    fun openGrid() {
        if (!NuvioCFeatures.EXPLORE_RESULTS_GRID) return
        gridJob?.cancel()
        val u = _ui.value
        pager = repo.pager(u.filters, u.type, u.region, u.sort)
        _ui.update { it.copy(phase = NuvioCExplorePhase.GRID, grid = emptyList(), gridWatched = emptySet(), gridTotal = it.count ?: 0, gridEnd = false, gridError = false, gridLoading = false, gridFocus = 0) }
        loadMore()
    }

    fun setSort(sort: NuvioCExploreQuery.Sort) {
        if (sort == _ui.value.sort) return
        _ui.update { it.copy(sort = sort) }
        openGrid()
    }

    fun onGridFocused(index: Int) {
        _ui.update { it.copy(gridFocus = index) }
        val u = _ui.value
        if (index >= u.grid.size - GRID_PREFETCH) loadMore()
    }

    /** The next page; personal filters run per page and a short page fetches the next so the grid has no gaps. */
    fun loadMore() {
        val u = _ui.value
        val pg = pager ?: return
        if (u.gridLoading || u.gridEnd) return
        _ui.update { it.copy(gridLoading = true, gridError = false) }
        gridJob = viewModelScope.launch {
            val p = personal()
            val out = ArrayList<NuvioCExploreTitle>()
            var end = false
            var error = false
            var pages = 0
            while (out.size < NuvioCExploreQuery.PAGE_SIZE && pages < GRID_REFILL_PAGES) {
                val page = pg.next()
                pages++
                if (page == null) { error = true; break }
                if (page.isEmpty()) { end = true; break }
                for (t in page) if (keeps(t, p, u, spin = false)) out += t
            }
            // [fork] round 94 EXPLORE_GRID_MARKERS_94: watched tick on films (a started show is not "watched");
            // with the Watched chip every kept film is watched; with All titles they are looked up after the page shows
            val ticked = if (NuvioCFeatures.EXPLORE_GRID_MARKERS_94 && u.watch == NuvioCWatchFilter.WATCHED) out.filter { !it.item.isShow }.map { it.key } else emptyList()
            if (pager !== pg) return@launch
            _ui.update {
                val seen = it.grid.map { g -> g.key }.toHashSet()
                it.copy(
                    grid = it.grid + out.filter { t -> seen.add(t.key) },
                    gridWatched = if (ticked.isEmpty()) it.gridWatched else it.gridWatched + ticked,
                    gridTotal = pg.total.takeIf { n -> n > 0 } ?: it.gridTotal,
                    gridLoading = false, gridEnd = end, gridError = error
                )
            }
            if (NuvioCFeatures.EXPLORE_GRID_MARKERS_94 && u.watch == NuvioCWatchFilter.ALL) for (t in out) {
                if (t.item.isShow || pager !== pg) continue
                if (runCatching { repo.isWatched(t, p) }.getOrDefault(false)) _ui.update { it.copy(gridWatched = it.gridWatched + t.key) }
            }
        }
    }

    /** Shuffle these: a spin over exactly this result set (the same filters, type and chips). */
    fun shuffleThese() {
        fromGrid = true
        shuffle()
    }

    // ---- Saved filters (L4) ------------------------------------------------------------------------

    fun refreshSavedCounts() {
        val u = _ui.value
        viewModelScope.launch {
            for (s in u.saved) {
                val key = cacheKey(s.filters, u.type, u.region)
                val n = countCache[key]?.total ?: repo.total(s.filters, u.type, u.region)
                _ui.update { it.copy(savedCounts = it.savedCounts + (s.name to n)) }
            }
        }
    }

    fun loadSaved(name: String) {
        val set = _ui.value.saved.firstOrNull { it.name == name } ?: return
        val f = set.filters
        val dropped = (f.genres.size - f.genreValues.size) + (f.themes.size - f.themeValues.size) +
            (f.languages.size - f.languageValues.size) + (f.origins.size - f.originValues.size)
        prefs.loadSaved(name)
        _ui.update { it.copy(filters = prefs.config.value.filters, inUse = name, dropped = dropped, allSeen = false) }
        markChanged()
        recount()
    }

    fun clearDropped() = _ui.update { it.copy(dropped = 0) }

    fun saveCurrent(name: String) { if (name.isNotBlank()) prefs.saveCurrent(name) }
    fun renameSaved(from: String, to: String) = prefs.renameSaved(from, to)
    fun updateSaved(name: String) = prefs.updateSaved(name)

    fun deleteSaved(name: String) {
        val before = _ui.value.saved
        prefs.deleteSaved(name)
        offerUndo(NuvioCExploreUndo(NuvioCExploreUndo.Kind.SAVED_DELETED, saved = before, token = ++undoToken, name = name))
    }

    // ---- searches for the All filters dialog ---------------------------------------------------------

    suspend fun search(what: String, text: String) = repo.searchNamed(what, text)

    /** Live count for the All filters footer (same cache as the start screen). */
    suspend fun countFor(f: NuvioCExploreFilters): Int? {
        val u = _ui.value
        countCache[cacheKey(f, u.type, u.region)]?.let { return it.total }
        return repo.total(f, u.type, u.region)
    }

    companion object {
        private const val COUNT_PAUSE_MS = 400L
        private const val UNDO_MS = 6_000L
        private const val PICK_TRIES = 4
        private const val GRID_PREFETCH = 14
        private const val GRID_REFILL_PAGES = 4
    }
}
