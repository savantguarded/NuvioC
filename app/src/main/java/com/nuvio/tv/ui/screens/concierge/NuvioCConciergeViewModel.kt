package com.nuvio.tv.ui.screens.concierge

// [fork] Nuvio C round 109 CONCIERGE_109: the Concierge page's state. The day's set comes from NuvioCConcierge; this
// turns it into Home rows, keeps the sets Another five walks round, and fills the focused title in from your meta add-on.

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nuvio.tv.core.network.NetworkResult
import com.nuvio.tv.core.nuvioc.NuvioCConciergeEngine
import com.nuvio.tv.core.nuvioc.NuvioCConciergeEngine.Fact
import com.nuvio.tv.core.nuvioc.NuvioCConciergeEngine.Role
import com.nuvio.tv.core.nuvioc.NuvioCConciergeEngine.Steer
import com.nuvio.tv.data.local.WatchedSeriesStateHolder
import com.nuvio.tv.data.nuvioc.NuvioCConcierge
import com.nuvio.tv.data.nuvioc.NuvioCConciergeCard
import com.nuvio.tv.data.nuvioc.NuvioCConciergeStage
import com.nuvio.tv.data.nuvioc.NuvioCConciergeState
import com.nuvio.tv.domain.model.ContentType
import com.nuvio.tv.domain.model.LibraryEntryInput
import com.nuvio.tv.domain.model.Meta
import com.nuvio.tv.domain.model.MetaPreview
import com.nuvio.tv.domain.model.PosterShape
import com.nuvio.tv.domain.repository.LibraryRepository
import com.nuvio.tv.domain.repository.MetaRepository
import com.nuvio.tv.domain.repository.WatchProgressRepository
import com.nuvio.tv.ui.screens.home.HeroCarouselRow
import com.nuvio.tv.ui.screens.home.HeroPreview
import com.nuvio.tv.ui.screens.home.HomeScreenFocusState
import com.nuvio.tv.ui.screens.home.ModernCarouselItem
import com.nuvio.tv.ui.screens.home.ModernHomePresentationState
import com.nuvio.tv.ui.screens.home.ModernPayload
import com.nuvio.tv.ui.screens.home.NUVIO_C_CONCIERGE_FIVE
import com.nuvio.tv.ui.screens.home.NuvioCHomeLook109
import com.nuvio.tv.ui.screens.home.buildCarouselRowLookups
import com.nuvio.tv.ui.screens.home.nuvioCRoleName
import com.nuvio.tv.ui.util.asStable
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.time.LocalDate
import javax.inject.Inject

/** How the page was reached: from the bar on Home (Back returns there, and the lit pick is focused) or the sidebar. */
object NuvioCConciergeVisit {
    @Volatile var fromHome = false
    @Volatile var pick: String? = null
    fun home(key: String) { fromHome = true; pick = key }
    fun sidebar() { fromHome = false; pick = null }
}

@Immutable
data class NuvioCConciergeUi(
    val stage: NuvioCConciergeStage = NuvioCConciergeStage.LOADING,
    val progress: Float = 0f,
    val shows: Boolean = false,
    val steer: Set<Steer> = emptySet(),
    /** 1..4: which of today's sets is on screen. */
    val set: Int = 1,
    val presentation: ModernHomePresentationState = ModernHomePresentationState(),
    /** Changes when the rows themselves change, so the list starts fresh instead of looking for a row that is gone. */
    val version: String = "",
    val focus: HomeScreenFocusState = HomeScreenFocusState(),
    /** First visit: well-known titles to pick from. */
    val known: List<Fact> = emptyList(),
    val message: String? = null
)

@HiltViewModel
class NuvioCConciergeViewModel @Inject constructor(
    private val concierge: NuvioCConcierge,
    private val metaRepository: MetaRepository,
    private val library: LibraryRepository,
    watchProgress: WatchProgressRepository,
    watchedSeries: WatchedSeriesStateHolder
) : ViewModel() {
    private val _ui = MutableStateFlow(NuvioCConciergeUi())
    val ui: StateFlow<NuvioCConciergeUi> = _ui.asStateFlow()

    val watchedFilms: StateFlow<Set<String>> = watchProgress.observeWatchedMovieIds().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptySet())
    val watchedShows: StateFlow<Set<String>> = watchedSeries.fullyWatchedSeriesIds

    /** Titles whose hero shows what Concierge itself knows (the add-on is late, or has nothing). */
    private val _plain = MutableStateFlow<Set<String>>(emptySet())
    val plain: StateFlow<Set<String>> = _plain.asStateFlow()
    private val fetching = java.util.concurrent.ConcurrentHashMap<String, Job>()
    private val _enriched = MutableStateFlow<Map<String, MetaPreview>>(emptyMap())
    val enriched: StateFlow<Map<String, MetaPreview>> = _enriched.asStateFlow()

    private class Ring(val sets: MutableList<List<NuvioCConciergeCard>>, var at: Int = 0, var full: Boolean = false)
    private val rings = HashMap<String, Ring>()
    private var state = NuvioCConciergeState()
    private val cards = HashMap<String, NuvioCConciergeCard>()
    private var focusedRow: String? = null
    private var wantPick: String? = null
    private var messageJob: Job? = null
    private var holdJob: Job? = null
    private var aheadJob: Job? = null

    init {
        viewModelScope.launch {
            concierge.state.collect { s ->
                if (s.profile != state.profile) rings.clear()
                val old = state.side(_ui.value.shows)
                state = s
                if (s.stage == NuvioCConciergeStage.READY) {
                    // today's first five changed (a new day, a pick set aside): the walk starts from it again
                    if (old.five.map { it.fact.key } != s.side(_ui.value.shows).five.map { it.fact.key }) rings.clear()
                    if (_ui.value.stage != NuvioCConciergeStage.READY && s.films.five.isEmpty() && s.shows.five.isNotEmpty()) _ui.update { it.copy(shows = true) }
                    show()
                } else {
                    _ui.update { it.copy(stage = s.stage, progress = s.progress) }
                    if (s.stage == NuvioCConciergeStage.FIRST_VISIT && _ui.value.known.isEmpty()) {
                        val known = runCatching { concierge.wellKnown() }.getOrDefault(emptyList())
                        _ui.update { it.copy(known = known, stage = if (known.isEmpty()) NuvioCConciergeStage.FAILED else it.stage) }
                    }
                }
            }
        }
    }

    /** The page is on screen (also after a title was opened from it). Runs while composing, so it only takes notes. */
    fun onEnter() {
        NuvioCConciergeVisit.pick?.let { key ->
            NuvioCConciergeVisit.pick = null
            wantPick = key
            val shows = key.startsWith("tv:")
            _ui.update { it.copy(shows = shows, steer = emptySet()) }
            if (state.stage == NuvioCConciergeStage.READY) { rings.values.forEach { it.at = 0 }; show() }
        }
    }

    fun leave() = concierge.leave()

    fun open() { viewModelScope.launch { concierge.open() } }

    override fun onCleared() { concierge.close() }

    // ---- today's sets --------------------------------------------------------------------------------------

    private fun ring(): Ring {
        val u = _ui.value
        return rings.getOrPut((if (u.shows) "s" else "f") + u.steer.map { it.ordinal }.sorted()) { Ring(mutableListOf(state.side(u.shows).five)) }
    }

    fun setSide(shows: Boolean) {
        if (_ui.value.shows == shows) return
        if (state.side(shows).five.isEmpty()) { say(if (shows) "No shows to suggest yet" else "No films to suggest yet"); return }
        _ui.update { it.copy(shows = shows, steer = emptySet(), focus = HomeScreenFocusState()) }
        show()
    }

    fun toggle(s: Steer) {
        val now = _ui.value.steer
        val next = if (s in now) now - s else now + s - setOfNotNull(NuvioCConciergeEngine.opposite(s))
        val shows = _ui.value.shows
        val key = (if (shows) "s" else "f") + next.map { it.ordinal }.sorted()
        if (next.isEmpty() || key in rings) { _ui.update { it.copy(steer = next) }; show(); return }
        viewModelScope.launch {
            val five = concierge.pick(shows, next, emptySet())
            if (five.isEmpty()) { say("Nothing matches that today"); return@launch }
            rings[key] = Ring(mutableListOf(five))
            _ui.update { it.copy(steer = next) }
            show()
            val year = LocalDate.now().year
            if (five.size < 5 || five.any { !NuvioCConciergeEngine.passes(it.fact, next, year) }) say("Not many match all of that. These are the closest.")
        }
    }

    /** Another five: up to four sets a day for each side and mix of pills, then round again. */
    fun another() {
        val r = ring()
        if (r.at < r.sets.lastIndex || r.full || r.sets.size >= SETS) { r.at = (r.at + 1) % r.sets.size; show(); return }
        val u = _ui.value
        viewModelScope.launch {
            val five = concierge.pick(u.shows, u.steer, r.sets.flatten().map { it.fact.key }.toSet())
            if (five.size < 5) { r.full = true; r.at = 0; if (r.sets.size == 1) say("That is everything that matches today") }
            else { r.sets += five; r.at = r.sets.lastIndex; concierge.markShown(five.map { it.fact.key }) }
            show()
        }
    }

    // ---- into Home rows ------------------------------------------------------------------------------------

    private fun show() {
        val u = _ui.value
        val side = state.side(u.shows)
        val r = ring()
        val five = r.sets[r.at.coerceIn(0, r.sets.lastIndex)]
        val on = five.map { it.fact.key }.toSet()
        val p = if (u.shows) "s" else "f"
        cards.clear()
        val wide = NuvioCHomeLook109.look.modernLandscapePostersEnabled
        val fiveRow = "nuvio_c_c_${p}_five"
        val rows = ArrayList<HeroCarouselRow>(6)
        rows += HeroCarouselRow(key = fiveRow, title = "", globalRowIndex = 0, items = five.mapIndexed { i, c -> fiveItem(i, c, u.steer.isNotEmpty()) }.asStable())
        side.rows.forEach { row ->
            // a title in the five is not shown again further down
            val left = if (row.rate) row.cards else row.cards.filter { it.fact.key !in on }
            if (left.isNotEmpty()) rows += HeroCarouselRow(
                key = "nuvio_c_c_${p}_${row.id}", title = row.title, globalRowIndex = rows.size,
                items = left.map { c -> item("nuvio_c_c_${p}_${row.id}_${c.fact.key}", c, c.fact.name, null, if (wide) c.fact.backdrop ?: c.fact.poster else c.fact.poster) }.asStable()
            )
        }
        fetchAhead(five)
        val focus = wantPick?.let { key ->
            wantPick = null
            five.indexOfFirst { it.fact.key == key }.takeIf { it >= 0 }?.let { i ->
                HomeScreenFocusState(focusedRowKey = fiveRow, focusedItemKeyByRow = mapOf(fiveRow to "$NUVIO_C_CONCIERGE_FIVE$i"), focusedItemIndex = i, hasSavedFocus = true)
            }
        }
        _ui.update {
            it.copy(
                stage = NuvioCConciergeStage.READY, set = r.at + 1, presentation = ModernHomePresentationState(rows.asStable(), buildCarouselRowLookups(rows)),
                version = rows.joinToString("|") { r2 -> r2.key }, focus = focus ?: it.focus
            )
        }
    }

    private fun fiveItem(i: Int, c: NuvioCConciergeCard, steered: Boolean): ModernCarouselItem {
        val role = c.role ?: Role.NEXT
        val sub = if (steered) length(c.fact) else when (role) {
            Role.SURE -> "Your best match today"
            Role.DEEP -> "Loved, but few have seen it"
            Role.WILD -> "Not your usual, on purpose"
            Role.NEW -> "New at home"
            Role.SAVED -> "Saved, never started"
            Role.NEXT -> "Another strong match"
        }
        return item("$NUVIO_C_CONCIERGE_FIVE$i", c, nuvioCRoleName(role), sub, c.fact.backdrop ?: c.fact.poster)
    }

    private fun length(f: Fact): String? = when {
        !f.show -> f.runtime?.let(::hours)
        (f.seasons ?: 1) <= 1 -> f.episodes?.let { if (it == 1) "1 episode" else "$it episodes" }
        else -> "${f.seasons} seasons"
    }

    private fun hours(m: Int) = if (m < 60) "${m}m" else "${m / 60}h" + (if (m % 60 > 0) " ${m % 60}m" else "")

    private fun item(key: String, c: NuvioCConciergeCard, title: String, sub: String?, image: String?): ModernCarouselItem {
        val f = c.fact
        cards[f.id] = c
        val meta = preview(f)
        return ModernCarouselItem(
            key = key, title = title, subtitle = sub, imageUrl = image,
            heroPreview = HeroPreview(
                title = f.name, logo = f.logo, description = f.overview, contentTypeText = null, isSeries = f.show, yearText = f.year?.toString(), runtimeText = length(f), imdbText = null,
                genres = f.genres.take(3).asStable(), poster = f.poster, backdrop = f.backdrop, imageUrl = image, frozenBackdropUrl = f.backdrop, frozenLogoUrl = f.logo,
                nuvioCStarring = com.nuvio.tv.ui.components.NuvioCStarring77.line(meta.nuvioCCast), nuvioCRole = c.role?.let(::nuvioCRoleName), nuvioCReason = c.reason
            ),
            payload = ModernPayload.Catalog(focusKey = "$key::${f.id}", itemId = f.id, itemType = f.type, addonBaseUrl = "", trailerTitle = f.name, trailerReleaseInfo = f.year?.toString(), trailerApiType = f.type),
            metaPreview = meta
        )
    }

    private fun preview(f: Fact) = MetaPreview(
        id = f.id, type = if (f.show) ContentType.SERIES else ContentType.MOVIE, name = f.name, poster = f.poster, posterShape = PosterShape.POSTER,
        background = f.backdrop, logo = f.logo, description = f.overview, releaseInfo = f.year?.toString(), imdbRating = null, genres = f.genres,
        runtime = length(f), imdbId = f.imdb, nuvioCCast = f.cast.take(3).map { it.name }
    )

    // ---- the focused title ---------------------------------------------------------------------------------

    fun onRowFocused(key: String?) { focusedRow = key }
    val rating: Boolean get() = focusedRow?.endsWith("_rate") == true
    fun card(id: String): NuvioCConciergeCard? = cards[id]

    /**
     * Your meta add-on's text and rating for the focused title, as on Home. The hero text waits for it 0.8 s at most, then
     * shows what is known; a title the add-on doesn't answer for shows that at once.
     */
    fun onFocus(item: MetaPreview) {
        if (item.id in _enriched.value) return
        if (!item.id.startsWith("tt")) { _plain.update { it + item.id }; return }
        metaRepository.getCachedMeta(item.apiType, item.id)?.let { publish(item, it); return }
        fetch(item)
        holdJob?.cancel()
        holdJob = viewModelScope.launch { delay(HOLD_MS); _plain.update { it + item.id } }
    }

    private fun fetch(item: MetaPreview): Job = fetching.getOrPut(item.id) {
        viewModelScope.launch {
            val r = withContext(Dispatchers.IO) {
                runCatching { withTimeoutOrNull(8_000) { metaRepository.getMetaFromPrimaryAddon(item.apiType, item.id).first { it !is NetworkResult.Loading } } }.getOrNull()
            }
            val meta = (r as? NetworkResult.Success)?.data
            if (meta != null) publish(item, meta) else _plain.update { it + item.id }
        }.also { job -> job.invokeOnCompletion { fetching.remove(item.id, job) } }
    }

    /** The five are fetched one after another when they come on screen, so moving along them doesn't wait. */
    private fun fetchAhead(five: List<NuvioCConciergeCard>) {
        aheadJob?.cancel()
        aheadJob = viewModelScope.launch {
            five.map { preview(it.fact) }.filter { it.id.startsWith("tt") && it.id !in _enriched.value }.forEach { fetch(it).join() }
        }
    }

    private fun publish(item: MetaPreview, m: Meta) {
        val full = item.copy(
            name = m.name.ifBlank { item.name }, logo = m.logo?.takeIf { it.isNotBlank() } ?: item.logo, background = m.background?.takeIf { it.isNotBlank() } ?: item.background,
            description = m.description?.takeIf { it.isNotBlank() } ?: item.description, imdbRating = m.imdbRating, ageRating = m.ageRating,
            genres = m.genres.ifEmpty { item.genres }, nuvioCCast = m.cast.take(3).ifEmpty { item.nuvioCCast }
        )
        _enriched.update { (if (it.size > 120) emptyMap() else it) + (item.id to full) }
    }

    fun saveFocus(version: String, f: HomeScreenFocusState) { if (version == _ui.value.version) _ui.update { it.copy(focus = f) } }

    // ---- what you can do with a pick -----------------------------------------------------------------------

    fun notToday(f: Fact) { viewModelScope.launch { concierge.hide(f.key, 30); say("Resting for 30 days") } }
    fun notForMe(f: Fact) { viewModelScope.launch { concierge.hide(f.key, null); say("Got it. You\u2019ll see fewer like this.") } }

    fun rate(f: Fact, score: Int) {
        viewModelScope.launch {
            if (concierge.rate(f, score, stays = false)) say("Saved your $score. Tomorrow\u2019s picks will use it.") else say("Couldn\u2019t save your score. Try again in a moment.")
        }
    }

    suspend fun inLibrary(f: Fact): Boolean = runCatching { library.isInLibrary(f.id, f.type).first() }.getOrDefault(false)

    fun addToLibrary(f: Fact) {
        viewModelScope.launch {
            val ok = runCatching {
                library.toggleDefault(
                    LibraryEntryInput(
                        itemId = f.id, itemType = f.type, title = f.name, year = f.year, imdbId = f.imdb, tmdbId = f.tmdb, poster = f.poster, background = f.backdrop,
                        logo = f.logo, description = f.overview, releaseInfo = f.year?.toString(), genres = f.genres
                    )
                )
            }.isSuccess
            say(if (ok) "Added to Library" else "Couldn\u2019t add it. Try again in a moment.")
        }
    }

    fun startFrom(loved: List<Fact>) { viewModelScope.launch { concierge.startFrom(loved) } }
    fun retry() { _ui.update { it.copy(stage = NuvioCConciergeStage.LOADING, progress = 0f) }; open() }

    private fun say(text: String) {
        messageJob?.cancel()
        _ui.update { it.copy(message = text) }
        messageJob = viewModelScope.launch { delay(2_800); _ui.update { it.copy(message = null) } }
    }

    private companion object {
        const val SETS = 4
        const val HOLD_MS = 800L
    }
}
