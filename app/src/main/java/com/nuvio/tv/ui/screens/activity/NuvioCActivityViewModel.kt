package com.nuvio.tv.ui.screens.activity

// [fork] Nuvio C round 84 ACTIVITY: the Activity page's state. Strictly per profile: a profile switch clears
// everything and loads again. Trakt profiles load a month at a time (the current one from the TV's cache first);
// other profiles read the tracker's / Nuvio Sync's watched items already in the app.

import android.content.Context
import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nuvio.tv.NuvioCFeatures
import com.nuvio.tv.core.calendar.CalendarWatchTarget
import com.nuvio.tv.core.calendar.calendarEpisodeTarget
import com.nuvio.tv.core.calendar.withMeta
import com.nuvio.tv.core.nuvioc.NuvioCActivityDay
import com.nuvio.tv.core.nuvioc.NuvioCActivityEntry
import com.nuvio.tv.core.nuvioc.NuvioCActivityFilter
import com.nuvio.tv.core.nuvioc.NuvioCActivityRemove
import com.nuvio.tv.core.nuvioc.NuvioCActivityRules
import com.nuvio.tv.core.nuvioc.NuvioCActivityWeek
import com.nuvio.tv.core.nuvioc.NuvioCPlayRecord
import com.nuvio.tv.core.profile.ProfileManager
import com.nuvio.tv.data.nuvioc.NuvioCActivityArt
import com.nuvio.tv.data.nuvioc.NuvioCActivityPlayLog
import com.nuvio.tv.data.nuvioc.NuvioCActivityPrefs
import com.nuvio.tv.data.nuvioc.NuvioCActivityRepository
import com.nuvio.tv.domain.model.Meta
import com.nuvio.tv.domain.repository.MetaRepository
import com.nuvio.tv.core.network.NetworkResult
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

/** One line of the list: a day heading or a play. */
@Immutable
sealed interface NuvioCActivityItem {
    val key: String
    data class Day(val day: NuvioCActivityDay) : NuvioCActivityItem { override val key = "d|${day.date}" }
    data class Row(val entry: NuvioCActivityEntry) : NuvioCActivityItem { override val key = entry.key }
}

enum class NuvioCActivityPhase { LOADING, READY, EMPTY, FAILED }

@Immutable
data class NuvioCActivityUi(
    val phase: NuvioCActivityPhase = NuvioCActivityPhase.LOADING,
    val items: List<NuvioCActivityItem> = emptyList(),
    val week: NuvioCActivityWeek = NuvioCActivityWeek(0, 0, 0),
    val filter: NuvioCActivityFilter = NuvioCActivityFilter.Everything,
    val topMonth: YearMonth = YearMonth.now(),
    val months: List<YearMonth> = emptyList(),
    val loadingOlder: Boolean = false,
    val noOlder: Boolean = false,
    /** Trakt or the tracker could not be reached; cached rows still show. */
    val offline: Boolean = false,
    val today: LocalDate = LocalDate.now(),
    val zone: ZoneId = ZoneId.systemDefault(),
    /** Every loaded play (for the One show list). */
    val titles: List<Pair<String, String>> = emptyList(),
    /** The row just hidden, for Undo (6 s). */
    val undo: NuvioCActivityEntry? = null,
    /** A short line after Remove ("S2 E7 removed from your watch history" / failure). */
    val message: String? = null
)

@HiltViewModel
class NuvioCActivityViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val repo: NuvioCActivityRepository,
    private val profiles: ProfileManager,
    private val metaRepository: MetaRepository
) : ViewModel() {
    private val _ui = MutableStateFlow(NuvioCActivityUi())
    val ui: StateFlow<NuvioCActivityUi> = _ui.asStateFlow()

    private val _art = MutableStateFlow<Map<String, NuvioCActivityArt?>>(emptyMap())
    /** TMDB art per row key (null = asked, nothing found). */
    val art: StateFlow<Map<String, NuvioCActivityArt?>> = _art.asStateFlow()

    private val _logos = MutableStateFlow<Map<String, String>>(emptyMap())
    /** Round 84b: the clearlogo per row key from the meta add-on ("" = it has none). */
    val logos: StateFlow<Map<String, String>> = _logos.asStateFlow()
    private val logoAsked = HashSet<String>()

    private val _focused = MutableStateFlow<NuvioCActivityEntry?>(null)
    val focused: StateFlow<NuvioCActivityEntry?> = _focused.asStateFlow()

    /** The row to land on when the page comes back (restored after details / player). */
    var lastFocusedKey: String? = null
        private set

    // loaded data (one profile)
    private var profile = -1
    private var trakt = false
    private var stamp: String? = null
    private var oldest: YearMonth? = null
    private val traktMonths = LinkedHashMap<YearMonth, List<NuvioCActivityEntry>>()
    private var oldestLoaded: YearMonth? = null
    private var other: List<NuvioCActivityEntry> = emptyList()
    private var unfinished: List<NuvioCActivityEntry> = emptyList()
    private var log: List<NuvioCPlayRecord> = emptyList()
    private var showPlays: List<NuvioCActivityEntry>? = null
    private var hidden: Set<String> = emptySet()
    private var loadJob: Job? = null
    private var olderJob: Job? = null
    private var undoJob: Job? = null
    private val artAsked = HashSet<String>()
    private var rebuildJob: Job? = null
    // round 84c ACTIVITY_SMOOTH_84C
    private var focusJob: Job? = null
    /** Bumped by every rebuild; a background rebuild that finishes after a newer one is thrown away. */
    private var generation = 0

    // after every field above: the profile flow starts loading at once
    init {
        viewModelScope.launch {
            profiles.activeProfileId.collectLatest { p ->
                NuvioCActivityPrefs.reload(context, p)
                start(p)
            }
        }
        viewModelScope.launch { NuvioCActivityPrefs.hidden.collect { hidden = it; rebuild() } }
    }


    /** The page is shown again: re-reads the play log and refreshes the newest month if Trakt changed. */
    fun onScreenShown() {
        if (profile < 0) return
        viewModelScope.launch {
            log = NuvioCActivityPlayLog.read(context, profile)
            if (trakt) {
                val s = repo.traktStamp()
                if (s != null && s != stamp) { stamp = s; reloadTraktTop() } else rebuild()
            } else rebuild()
        }
    }

    private fun start(p: Int) {
        loadJob?.cancel(); olderJob?.cancel()
        profile = p
        traktMonths.clear(); oldestLoaded = null; other = emptyList(); unfinished = emptyList(); showPlays = null
        stamp = null; oldest = null
        artAsked.clear(); _art.value = emptyMap(); logoAsked.clear(); _logos.value = emptyMap(); _focused.value = null; lastFocusedKey = null
        val zone = repo.zone()
        _ui.value = NuvioCActivityUi(topMonth = YearMonth.now(zone), today = LocalDate.now(zone), zone = zone)
        loadJob = viewModelScope.launch {
            log = NuvioCActivityPlayLog.read(context, p)
            trakt = repo.usesTrakt()
            launch { repo.unfinished().collect { unfinished = it; rebuild() } }
            if (trakt) startTrakt(p, zone) else repo.otherHistory().collect { list ->
                other = list
                oldest = list.minOfOrNull { it.atMs }?.let { NuvioCActivityRules.month(it, zone) }
                _ui.update { it.copy(noOlder = true) }
                rebuild(loaded = true)
            }
        }
    }

    private suspend fun startTrakt(p: Int, zone: ZoneId) {
        val top = _ui.value.topMonth
        // the newest month and the one before (the week line can reach back into it) open from the TV's cache at once
        listOf(top, top.minusMonths(1)).forEach { m -> repo.cachedMonth(p, m)?.let { traktMonths[m] = it; oldestLoaded = m } }
        if (traktMonths.isNotEmpty()) rebuild(loaded = true)
        stamp = repo.traktStamp()
        oldest = repo.traktOldestMonth(p, zone, stamp)
        var failed = false
        for (m in listOf(top, top.minusMonths(1))) {
            if (oldest != null && m.isBefore(oldest)) break
            val month = repo.traktMonth(p, m, zone, stamp)
            failed = failed || month.failed
            traktMonths[m] = month.entries
            if (oldestLoaded == null || m.isBefore(oldestLoaded)) oldestLoaded = m
        }
        _ui.update { it.copy(offline = failed, noOlder = oldest?.let { o -> oldestLoaded?.let { !it.isAfter(o) } } ?: failed) }
        rebuild(loaded = true)
        topUpIfShort()
        // round 84b ACTIVITY_PREFETCH_84B: one month ahead is loaded at once, so the first scroll never waits
        if (NuvioCFeatures.ACTIVITY_PREFETCH_84B) loadOlder()
    }

    private suspend fun reloadTraktTop() {
        val zone = _ui.value.zone
        val top = _ui.value.topMonth
        oldest = repo.traktOldestMonth(profile, zone, stamp)
        val month = repo.traktMonth(profile, top, zone, stamp)
        traktMonths[top] = month.entries
        rebuild(loaded = true)
    }

    /** Loads the next older month (scrolling near the end of the list). */
    fun loadOlder() {
        if (!trakt || showPlays != null || olderJob?.isActive == true || _ui.value.noOlder) return
        olderJob = viewModelScope.launch {
            // round 84b: no "Loading older" line while prefetching ahead (it made the list's end jump)
            if (!NuvioCFeatures.ACTIVITY_PREFETCH_84B) _ui.update { it.copy(loadingOlder = true) }
            loadOneOlder()
            _ui.update { it.copy(loadingOlder = false) }
            topUpIfShort()
        }
    }

    private suspend fun loadOneOlder(): Boolean {
        val from = oldestLoaded ?: _ui.value.topMonth.plusMonths(1)
        val next = from.minusMonths(1)
        val o = oldest
        if (o != null && next.isBefore(o)) { _ui.update { it.copy(noOlder = true) }; return false }
        val month = repo.traktMonth(profile, next, _ui.value.zone, stamp)
        if (month.failed) { _ui.update { it.copy(offline = true) }; return false }
        traktMonths[next] = month.entries
        oldestLoaded = next
        if (o == null && month.entries.isEmpty()) _ui.update { it.copy(noOlder = true) }
        else if (o != null && !next.isAfter(o)) _ui.update { it.copy(noOlder = true) }
        rebuild(loaded = true)
        return true
    }

    /** Empty months and filters can leave a short list: keep loading older months (up to 24) until it is long enough. */
    private suspend fun topUpIfShort() {
        var tries = 0
        while (trakt && showPlays == null && !_ui.value.noOlder && rowCount() < 12 && tries < 24) {
            if (!loadOneOlder()) break
            tries++
        }
    }

    private fun rowCount() = _ui.value.items.count { it is NuvioCActivityItem.Row }

    fun setFilter(f: NuvioCActivityFilter) {
        showPlays = null
        _ui.update { it.copy(filter = f) }
        if (f is NuvioCActivityFilter.OneShow && trakt) {
            val sample = allFinished().firstOrNull { NuvioCActivityRules.titleKey(it) == f.titleKey }
            val tid = sample?.traktId
            if (sample != null && tid != null) {
                viewModelScope.launch {
                    _ui.update { it.copy(loadingOlder = true) }
                    showPlays = repo.traktPlaysOf(sample.isFilm, tid)
                    _ui.update { it.copy(loadingOlder = false) }
                    rebuild()
                }
                return
            }
        }
        rebuild()
        viewModelScope.launch { topUpIfShort() }
    }

    /** Month jump: the list starts at [m] (the current month = back to today). */
    fun jumpTo(m: YearMonth) {
        olderJob?.cancel()
        _ui.update { it.copy(topMonth = m, noOlder = false) }
        lastFocusedKey = null
        if (!trakt) { _ui.update { it.copy(noOlder = true) }; rebuild(); return }
        olderJob = viewModelScope.launch {
            _ui.update { it.copy(loadingOlder = true) }
            if (!traktMonths.containsKey(m)) {
                val month = repo.traktMonth(profile, m, _ui.value.zone, stamp)
                traktMonths[m] = month.entries
                if (month.failed) _ui.update { it.copy(offline = true) }
            }
            oldestLoaded = traktMonths.keys.filter { !it.isAfter(m) }.minOrNull() ?: m
            // months between the jump and what's loaded are filled in as the list scrolls
            val gap = traktMonths.keys.filter { !it.isAfter(m) }.sortedDescending()
            oldestLoaded = gap.zipWithNext().firstOrNull { (a, b) -> b != a.minusMonths(1) }?.first ?: gap.lastOrNull() ?: m
            _ui.update { it.copy(loadingOlder = false, noOlder = oldest?.let { o -> !oldestLoaded!!.isAfter(o) } ?: false) }
            rebuild(loaded = true)
            topUpIfShort()
        }
    }

    fun onRowFocused(e: NuvioCActivityEntry) {
        lastFocusedKey = e.key
        if (NuvioCFeatures.ACTIVITY_SMOOTH_84C) {
            // round 84c: like Calendar's details, the side card (big still, logo) follows only once focus rests 120 ms,
            // so holding Down does not load a card for every row passed
            focusJob?.cancel()
            if (_focused.value?.key == e.key) return
            focusJob = viewModelScope.launch {
                delay(FOCUS_REST_MS)
                _focused.value = e
                requestArt(e)
                requestLogo(e)
            }
            return
        }
        _focused.value = e
        requestArt(e)
        if (NuvioCFeatures.ACTIVITY_CARD_84B) requestLogo(e)
    }

    /**
     * Round 84b: the title's clearlogo, the same one Calendar shows: the meta add-on's details (cached ones at once,
     * else one fetch shared by every play of the title), else the logo the row already carries.
     */
    private fun requestLogo(e: NuvioCActivityEntry) {
        val titleKey = repo.appContentId(e)
        _logos.value[titleKey]?.let { l -> _logos.update { it + (e.key to l) }; return }
        if (!logoAsked.add(titleKey)) return
        viewModelScope.launch {
            val type = if (e.isFilm) "movie" else "series"
            val meta = metaRepository.getCachedMeta(type, titleKey) ?: fetchMeta(type, titleKey)
            val logo = meta?.logo?.takeIf { it.isNotBlank() } ?: e.logo?.takeIf { it.isNotBlank() } ?: ""
            // every row of this title gets it (keyed by title too, so later rows reuse it)
            val rows = _ui.value.items.filterIsInstance<NuvioCActivityItem.Row>().filter { repo.appContentId(it.entry) == titleKey }
            _logos.update { m -> m + (titleKey to logo) + (e.key to logo) + rows.associate { it.key to logo } }
        }
    }

    /** Asks TMDB once per row; season / film calls are shared and cached in the repository. */
    fun requestArt(e: NuvioCActivityEntry, prefetch: Boolean = false) {
        if (!artAsked.add(e.key)) return
        viewModelScope.launch {
            val a = runCatching { repo.art(e) }.getOrNull()
            // round 84b: rows fetched ahead also warm the TV's image cache with the row's still
            if (prefetch && NuvioCFeatures.ACTIVITY_PREFETCH_84B) repo.warmStill(a, e)
            _art.update { it + (e.key to a) }
            if (a?.runtimeMin != null) rebuildSoon()
        }
    }

    /** Runtimes arrive one row at a time: totals are rebuilt at most every 400 ms. */
    private fun rebuildSoon() {
        if (rebuildJob?.isActive == true) return
        rebuildJob = viewModelScope.launch {
            delay(400)
            if (!NuvioCFeatures.ACTIVITY_SMOOTH_84C) { rebuild(); return@launch }
            // round 84c: the sorting / grouping runs off the main thread; a newer rebuild meanwhile wins
            val snap = snapshot()
            val gen = ++generation
            val built = withContext(Dispatchers.Default) { build(snap) }
            val ui = _ui.value
            if (gen == generation && ui.topMonth == snap.ui.topMonth && ui.filter == snap.ui.filter) applyBuilt(built, loaded = false)
        }
    }

    private fun allFinished(): List<NuvioCActivityEntry> =
        if (trakt) traktMonths.values.flatten() else other

    /** Everything a rebuild reads, copied so it can be worked on off the main thread (round 84c). */
    private class Snapshot(
        val ui: NuvioCActivityUi,
        val all: List<NuvioCActivityEntry>,
        val showPlays: List<NuvioCActivityEntry>?,
        val unfinished: List<NuvioCActivityEntry>,
        val log: List<NuvioCPlayRecord>,
        val arts: Map<String, NuvioCActivityArt?>,
        val hidden: Set<String>,
        val startMs: Long?,
        val oldest: YearMonth?
    )

    private class Built(
        val items: List<NuvioCActivityItem>,
        val week: NuvioCActivityWeek,
        val months: List<YearMonth>,
        val titles: List<Pair<String, String>>,
        val anyFinished: Boolean
    )

    private fun snapshot() = Snapshot(
        ui = _ui.value,
        all = allFinished().toList(),
        showPlays = showPlays,
        unfinished = unfinished,
        log = log,
        arts = _art.value,
        hidden = hidden,
        startMs = if (trakt && showPlays == null) (oldestLoaded?.let { NuvioCActivityRules.monthRange(it, _ui.value.zone).first.toEpochMilli() } ?: Long.MAX_VALUE) else null,
        oldest = oldest
    )

    // round 103 ACTIVITY_FAST_103: indexed merge / pairing (see NuvioCActivityRules.mergeFast)
    private fun mergeRows(f: List<NuvioCActivityEntry>, u: List<NuvioCActivityEntry>) =
        if (NuvioCFeatures.ACTIVITY_FAST_103) NuvioCActivityRules.mergeFast(f, u) else NuvioCActivityRules.merge(f, u)
    private fun pairRows(e: List<NuvioCActivityEntry>, log: List<NuvioCPlayRecord>) =
        if (NuvioCFeatures.ACTIVITY_FAST_103) NuvioCActivityRules.pairPlayLogFast(e, log) else NuvioCActivityRules.pairPlayLog(e, log)

    private fun build(s: Snapshot): Built {
        val zone = s.ui.zone
        val end = NuvioCActivityRules.monthRange(s.ui.topMonth, zone).second.toEpochMilli()
        val start = s.startMs?.let { if (it == Long.MAX_VALUE) end else it } ?: Long.MIN_VALUE
        val finished = (s.showPlays ?: s.all).filter { it.atMs < end && it.atMs >= start }
        val open = s.unfinished.filter { it.atMs < end && it.atMs >= start }
        val merged = pairRows(mergeRows(finished, open), s.log).map { e ->
            val a = s.arts[e.key]
            if (a == null) e else e.copy(
                runtimeMin = a.runtimeMin ?: e.runtimeMin,
                title = if (e.title == e.contentId || IMDB_ID.matches(e.title)) a.name ?: e.title else e.title,
                episodeTitle = e.episodeTitle ?: a.episodeTitle
            )
        }
        val shown = NuvioCActivityRules.filter(merged, s.ui.filter, s.hidden)
        val days = NuvioCActivityRules.days(shown, zone)
        val items = ArrayList<NuvioCActivityItem>(shown.size + days.size)
        days.forEach { d -> items += NuvioCActivityItem.Day(d); d.entries.forEach { items += NuvioCActivityItem.Row(it) } }
        val now = System.currentTimeMillis()
        val all = mergeRows(s.all, s.unfinished)
        val weekSource = all.filter { NuvioCActivityRules.hideKey(it) !in s.hidden }
        val weekRuntime = pairRows(weekSource, s.log).map { e -> s.arts[e.key]?.runtimeMin?.let { e.copy(runtimeMin = it) } ?: e }
        val newest = YearMonth.now(zone)
        return Built(
            items = items,
            week = NuvioCActivityRules.week(weekRuntime, now, zone),
            months = NuvioCActivityRules.monthsBetween(newest, s.oldest ?: newest),
            titles = NuvioCActivityRules.titles(all),
            anyFinished = s.all.isNotEmpty()
        )
    }

    private fun rebuild(loaded: Boolean = false) {
        generation++
        applyBuilt(build(snapshot()), loaded)
    }

    private fun applyBuilt(b: Built, loaded: Boolean) {
        val ui = _ui.value
        val items = b.items
        val stillLoading = ui.phase == NuvioCActivityPhase.LOADING && !loaded
        _ui.value = ui.copy(
            phase = when {
                stillLoading -> NuvioCActivityPhase.LOADING
                items.isNotEmpty() -> NuvioCActivityPhase.READY
                ui.offline && !b.anyFinished -> NuvioCActivityPhase.FAILED
                else -> NuvioCActivityPhase.EMPTY
            },
            items = items,
            week = b.week,
            months = b.months,
            titles = b.titles,
            today = LocalDate.now(ui.zone)
        )
        if (_focused.value == null || items.none { it.key == _focused.value?.key }) {
            _focused.value = (items.firstOrNull { it.key == lastFocusedKey } as? NuvioCActivityItem.Row)?.entry
                ?: (items.firstOrNull { it is NuvioCActivityItem.Row } as? NuvioCActivityItem.Row)?.entry
            _focused.value?.let(::requestArt)
        } else {
            _focused.value = (items.firstOrNull { it.key == _focused.value?.key } as? NuvioCActivityItem.Row)?.entry ?: _focused.value
        }
    }

    // ---- Hide / remove ---------------------------------------------------------------------------------------------

    fun hide(e: NuvioCActivityEntry) {
        // focus goes to the row that takes its place (the next one, else the one before) once Undo is gone
        val rows = _ui.value.items.filterIsInstance<NuvioCActivityItem.Row>()
        val i = rows.indexOfFirst { it.key == e.key }
        lastFocusedKey = (rows.getOrNull(i + 1) ?: rows.getOrNull(i - 1))?.key
        NuvioCActivityPrefs.hide(context, NuvioCActivityRules.hideKey(e), profile)
        undoJob?.cancel()
        _ui.update { it.copy(undo = e) }
        undoJob = viewModelScope.launch { delay(UNDO_MS); _ui.update { it.copy(undo = null) } }
    }

    fun undoHide() {
        val e = _ui.value.undo ?: return
        undoJob?.cancel()
        NuvioCActivityPrefs.unhide(context, NuvioCActivityRules.hideKey(e), profile)
        lastFocusedKey = e.key
        _ui.update { it.copy(undo = null) }
    }

    fun dismissUndo() { undoJob?.cancel(); _ui.update { it.copy(undo = null) } }

    /** What Remove will do for [e] (a rewatch keeps its other plays). */
    fun removePlan(e: NuvioCActivityEntry): NuvioCActivityRemove = NuvioCActivityRules.removePlan(e, allFinished())

    fun remove(e: NuvioCActivityEntry, done: String, failed: String) {
        viewModelScope.launch {
            val plan = removePlan(e)
            val ok = when {
                plan == NuvioCActivityRemove.ONLY_THIS_TRAKT_PLAY && e.traktHistoryId != null -> repo.removeTraktPlay(e.traktHistoryId)
                else -> {
                    val everywhere = repo.removeEverywhere(e)
                    // the app's own path removes the whole episode from Trakt; this play goes too even if it lags
                    e.traktHistoryId?.let { repo.removeTraktPlay(it) }
                    everywhere
                }
            }
            if (ok) {
                if (trakt) {
                    val m = NuvioCActivityRules.month(e.atMs, _ui.value.zone)
                    traktMonths[m] = traktMonths[m].orEmpty().filterNot { it.key == e.key }
                    repo.forgetCached(profile, m, e.key)
                }
                showPlays = showPlays?.filterNot { it.key == e.key }
                other = other.filterNot { it.key == e.key }
                unfinished = unfinished.filterNot { NuvioCActivityRules.samePlayable(it, e) }
            }
            _ui.update { it.copy(message = if (ok) done else failed) }
            rebuild()
            delay(UNDO_MS)
            _ui.update { it.copy(message = null) }
        }
    }

    // ---- Play / open ----------------------------------------------------------------------------------------------

    /** The next episode after [e] (S·E), from TMDB's season list; null for films or the last episode known. */
    fun nextOf(e: NuvioCActivityEntry): Pair<Int, Int>? {
        if (e.isFilm) return null
        val s = e.season ?: return null
        val ep = e.episode ?: return null
        val a = _art.value[e.key] ?: return null
        return NuvioCActivityRules.nextEpisode(s, ep, a.seasonEpisodes, (a.seasons ?: s) > s)
    }

    /**
     * Where Next / Resume / Play again goes: the stream list for that episode / film when the addons know its video id,
     * else the details page on that episode.
     */
    suspend fun watchTarget(e: NuvioCActivityEntry, season: Int?, episode: Int?): CalendarWatchTarget {
        val type = if (e.isFilm) "movie" else "series"
        val id = repo.appContentId(e)
        val base = CalendarWatchTarget(
            contentId = id, contentType = type, name = e.title, poster = e.poster, backdrop = e.backdrop, logo = e.logo,
            videoId = null, season = season, episode = episode,
            episodeTitle = if (season == e.season && episode == e.episode) e.episodeTitle else null
        )
        val meta = metaRepository.getCachedMeta(type, id) ?: fetchMeta(type, id)
        if (e.isFilm) return base.withMeta(meta).copy(videoId = meta?.id ?: id)
        return meta?.let { calendarEpisodeTarget(base, it) } ?: base.withMeta(meta)
    }

    private suspend fun fetchMeta(type: String, id: String): Meta? = withTimeoutOrNull(8_000L) {
        try {
            val r = metaRepository.getMetaFromAllAddons(type, id).first { it !is NetworkResult.Loading }
            (r as? NetworkResult.Success)?.data
        } catch (c: CancellationException) { throw c } catch (_: Exception) { null }
    }

    private companion object {
        const val UNDO_MS = 6_000L
        const val FOCUS_REST_MS = 120L
        val IMDB_ID = Regex("tt\\d+")
    }
}
