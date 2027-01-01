package com.nuvio.tv.ui.screens.concierge

// [fork] Nuvio C round 109 CONCIERGE_109, round 110: the Concierge page's state. The day's picks come from NuvioCConcierge,
// NuvioCConciergeLines puts them in rows, and this remembers where you were while a title is open.

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nuvio.tv.NuvioCFeatures
import com.nuvio.tv.core.nuvioc.NuvioCConciergeEngine
import com.nuvio.tv.core.nuvioc.NuvioCConciergeEngine.Fact
import com.nuvio.tv.core.nuvioc.NuvioCConciergeWords112
import com.nuvio.tv.core.nuvioc.NuvioCRound130Rules
import com.nuvio.tv.data.local.WatchedSeriesStateHolder
import com.nuvio.tv.data.nuvioc.NuvioCConcierge
import com.nuvio.tv.data.nuvioc.NuvioCConciergeFront
import com.nuvio.tv.data.nuvioc.NuvioCConciergeLine
import com.nuvio.tv.data.nuvioc.NuvioCConciergeLines
import com.nuvio.tv.data.nuvioc.NuvioCConciergeStage
import com.nuvio.tv.data.nuvioc.NuvioCConciergeState
import com.nuvio.tv.domain.model.LibraryEntryInput
import com.nuvio.tv.domain.repository.LibraryRepository
import com.nuvio.tv.domain.repository.WatchProgressRepository
import dagger.hilt.android.lifecycle.HiltViewModel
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
import java.time.LocalTime
import javax.inject.Inject

/** How the page was reached: from the bar on Home (Back returns there) or the sidebar. */
object NuvioCConciergeVisit {
    @Volatile var fromHome = false
    fun home() { fromHome = true }
    fun sidebar() { fromHome = false }
}

@Immutable
data class NuvioCConciergeUi(
    val stage: NuvioCConciergeStage = NuvioCConciergeStage.LOADING,
    val progress: Float = 0f,
    val lines: List<NuvioCConciergeLine> = emptyList(),
    /** Round 112: the top of the page, and its two lines of words. */
    val front: NuvioCConciergeFront? = null,
    val hello: String = "",
    val under: String = "",
    /** Round 119: the rows are still being made. */
    val filling: Boolean = false,
    /** First visit: well-known titles to pick from. */
    val known: List<Fact> = emptyList(),
    val message: String? = null
)

/** Where focus is on the page: the row, the title, and how far along every row you were. Read by focus, never drawn. */
class NuvioCConciergeSpot {
    var line: String? = null
    var title: String? = null
    val along = HashMap<String, Int>()
    val rows = HashMap<String, LazyListState>()
    val column = LazyListState()
}

@HiltViewModel
class NuvioCConciergeViewModel @Inject constructor(
    private val concierge: NuvioCConcierge,
    private val library: LibraryRepository,
    watchProgress: WatchProgressRepository,
    watchedSeries: WatchedSeriesStateHolder
) : ViewModel() {
    private val _ui = MutableStateFlow(NuvioCConciergeUi())
    val ui: StateFlow<NuvioCConciergeUi> = _ui.asStateFlow()

    /** Round 129: how far the rows still being made are; on its own, so a step redraws one line and not the page. */
    private val _made = MutableStateFlow(0f)
    val made: StateFlow<Float> = _made.asStateFlow()

    val watchedFilms: StateFlow<Set<String>> = watchProgress.observeWatchedMovieIds().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptySet())
    val watchedShows: StateFlow<Set<String>> = watchedSeries.fullyWatchedSeriesIds

    var spot = NuvioCConciergeSpot()
        private set
    private var away = false
    /** Round 130 CONCIERGE_MIX_130: the order every row has in this visit; a new visit mixes them again. */
    private val orders = HashMap<String, List<String>>()
    private val dice = kotlin.random.Random(System.nanoTime())
    private var visited = false

    @Synchronized private fun mixed(line: NuvioCConciergeLine): NuvioCConciergeLine {
        if (!NuvioCFeatures.CONCIERGE_MIX_130 || line.rate || !NuvioCRound130Rules.mixes(line.id)) return line
        val cards = line.cards.associateBy { it.fact.key }
        val order = NuvioCRound130Rules.visitOrder(line.cards.map { it.fact.key }.distinct(), orders[line.key], dice)
        orders[line.key] = order
        return line.copy(cards = order.mapNotNull { cards[it] })
    }
    @Synchronized private fun forget() = orders.clear()
    private var hour = LocalTime.now().hour
    private var messageJob: Job? = null

    init {
        viewModelScope.launch {
            var before: NuvioCConciergeState? = null
            concierge.state.collect { s ->
                _made.value = s.progress
                val step = NuvioCFeatures.CONCIERGE_BUILDING_129 && s.stage == NuvioCConciergeStage.READY && before?.copy(progress = s.progress) == s
                before = s
                if (step) Unit
                else if (s.stage == NuvioCConciergeStage.READY) _ui.update { arranged(it.copy(stage = s.stage, filling = s.filling), s, was = it.takeIf { u -> NuvioCFeatures.CONCIERGE_AHEAD_124 && u.filling }) }
                else {
                    _ui.update { it.copy(stage = s.stage, progress = s.progress, filling = false) }
                    if (s.stage == NuvioCConciergeStage.FIRST_VISIT && _ui.value.known.isEmpty()) {
                        val known = runCatching { concierge.wellKnown() }.getOrDefault(emptyList())
                        _ui.update { it.copy(known = known, stage = if (known.isEmpty()) NuvioCConciergeStage.FAILED else it.stage) }
                    }
                }
            }
        }
    }

    /** [was]: round 124, what stood there while the page was still being made; it stays where it is. */
    private fun arranged(ui: NuvioCConciergeUi, s: NuvioCConciergeState, was: NuvioCConciergeUi? = null): NuvioCConciergeUi {
        if (!NuvioCFeatures.CONCIERGE_FRONT_112) return ui.copy(lines = NuvioCConciergeLines.of(s.films, s.shows, hour))
        val day = NuvioCConciergeEngine.dayOf(System.currentTimeMillis(), java.time.ZoneId.systemDefault())
        val made = NuvioCConciergeLines.page(s.films, s.shows, hour, day, NuvioCFeatures.CONCIERGE_AHEAD_124 && s.filling).map(::mixed)
        val lines = if (was == null) made else NuvioCConciergeLines.steady(was.lines, made)
        val front = NuvioCConciergeLines.front(s.films, s.shows, lines, hour, day)
        return ui.copy(
            lines = lines, front = if (NuvioCFeatures.CONCIERGE_AHEAD_124) NuvioCConciergeLines.steady(was?.front, front, lines, s.filling) else front,
            hello = NuvioCConciergeWords112.greeting(hour, concierge.profileName()), under = NuvioCConciergeWords112.under(day)
        )
    }

    /** The page is on screen. Back from a title it opened, it is where you left it; otherwise it starts at the first card. */
    fun onEnter() {
        if (!away) {
            spot = NuvioCConciergeSpot()
            hour = LocalTime.now().hour
            if (visited) forget() // the first visit keeps the order its rows were just made in
            visited = true
            val s = concierge.state.value
            if (s.stage == NuvioCConciergeStage.READY) _ui.update { arranged(it, s) }
        }
        away = false
    }

    /** Round 140: card [at] of [line] is focused: it, the ones before it and the next ones have been in front of you. */
    fun looking(line: NuvioCConciergeLine, at: Int) {
        if (line.rate) return
        concierge.saw(line.cards.take(com.nuvio.tv.core.nuvioc.NuvioCConcierge140.looked(at, line.cards.size)).map { it.fact.key })
    }

    /** A title opens over the page. */
    fun onAway() { away = true }

    fun leave() = concierge.leave()

    fun open() { viewModelScope.launch { concierge.open() } }

    override fun onCleared() { concierge.close() }

    // ---- what you can do with a pick -----------------------------------------------------------------------

    fun notToday(f: Fact) { viewModelScope.launch { concierge.hide(f.key, 30); say("Resting for 30 days") } }
    fun notForMe(f: Fact) { viewModelScope.launch { concierge.hide(f.key, null); say("Got it. You\u2019ll see fewer like this.") } }

    /** Round 118: already saved by the app's rating panel; the card leaves the row. */
    fun rated(f: Fact, score: Int) { viewModelScope.launch { concierge.rated(f); say("Saved your $score. Tomorrow\u2019s picks will use it.") } }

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

}
