package com.nuvio.tv.ui.screens.taste

// [fork] Nuvio C round 39 `taste_page`: Insights (Taste in the code): what the page keeps for a visit, and its entry point.
// The tabs are drawn in NuvioCTasteRound53.kt, the pages the cards open in NuvioCTastePages65.kt.

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nuvio.tv.core.profile.ProfileManager
import com.nuvio.tv.data.nuvioc.NuvioCTasteRepository
import com.nuvio.tv.data.nuvioc.NuvioCTasteState
import com.nuvio.tv.data.nuvioc.NuvioCTasteStats
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class NuvioCTasteViewModel @Inject constructor(
    private val repository: NuvioCTasteRepository,
    private val profiles: ProfileManager
) : ViewModel() {
    val state: StateFlow<NuvioCTasteState> = repository.state

    val accent: Color
        get() = runCatching { Color(android.graphics.Color.parseColor(profiles.activeProfile?.avatarColorHex ?: "")) }
            .getOrDefault(Color(0xFF6FA8FF))

    // ---- [fork] round 52 taste_tabs -------------------------------------------------------------------------
    var tasteTab by mutableStateOf(0)
    private val _wrappedYears = MutableStateFlow<List<Int>>(emptyList())
    val wrappedYears: StateFlow<List<Int>> = _wrappedYears.asStateFlow()
    /** [fork] round 57 taste_v3: the Wrapped years have been read at least once this visit (so the tab list is final). */
    private val _yearsLoaded = MutableStateFlow(false)
    val yearsLoaded: StateFlow<Boolean> = _yearsLoaded.asStateFlow()

    // ---- [fork] round 53 taste_tabs_v2 -----------------------------------------------------------------------
    private val _year = MutableStateFlow<com.nuvio.tv.data.nuvioc.NuvioCTasteYear?>(null)
    val year: StateFlow<com.nuvio.tv.data.nuvioc.NuvioCTasteYear?> = _year.asStateFlow()
    var tasteYear by mutableStateOf<Int?>(null)
    /** The Discover item last opened, so Back lands on it again. */
    var discoverFocusKey: String? = null
    /** [fork] round 106 INSIGHTS_106: the Picks for you page is open over the tabs (kept across a title opened from it). */
    var discoverOpen by mutableStateOf(false)
    var discoverListState = androidx.compose.foundation.lazy.LazyListState()

    // ---- [fork] round 53b taste_scope: "all", "y:2026" or "m:2026-11", shared by Overview / Discover / Stats ----
    var tasteScopeKey by mutableStateOf(nuvioCDefaultScope())
    /** [fork] round 58: Taste opens on this month (Month first, All time last). */
    fun nuvioCDefaultScope(): String = if (com.nuvio.tv.NuvioCFeatures.TASTE_V58) "m:" + java.time.YearMonth.now() else "all"
    fun nuvioCOpenFresh() { NuvioCTasteReturn.key = null; closeTasteCard(); discoverOpen = false; if (com.nuvio.tv.NuvioCFeatures.TASTE_V58) { tasteScopeKey = nuvioCDefaultScope(); discoverFocusKey = null } } // [fork] round 63: a fresh entry forgets the return row
    private val _scope = MutableStateFlow<com.nuvio.tv.data.nuvioc.NuvioCTasteScopeData?>(null)
    val scope: StateFlow<com.nuvio.tv.data.nuvioc.NuvioCTasteScopeData?> = _scope.asStateFlow()
    private var scopeJob: kotlinx.coroutines.Job? = null

    // ---- [fork] round 65 TASTE_CARDS_OPEN: the page a card opens (kept across a title opened from it) ----
    data class NuvioCCardOpen(val card: com.nuvio.tv.data.nuvioc.NuvioCTasteCard, val hint: String?, val crumb: String, val scopeLabel: String, val returnKey: String, /** [fork] round 107: "December 2026" */ val rangeName: String = scopeLabel)
    var openCard by mutableStateOf<NuvioCCardOpen?>(null)
    private val _cardPage = MutableStateFlow<com.nuvio.tv.data.nuvioc.NuvioCTasteCardPage?>(null)
    val cardPage: StateFlow<com.nuvio.tv.data.nuvioc.NuvioCTasteCardPage?> = _cardPage.asStateFlow()
    private var cardJob: kotlinx.coroutines.Job? = null

    /** Opens [card] over the page's scope (Wrapped: its year). [returnKey] is the card / line focus lands on after Back. */
    fun openTasteCard(card: com.nuvio.tv.data.nuvioc.NuvioCTasteCard, hint: String?, crumb: String, wrapped: Boolean, scopeLabel: String, returnKey: String, wrappedYear: Int? = null, rangeName: String = scopeLabel) {
        openCard = NuvioCCardOpen(card, hint, crumb, scopeLabel, returnKey, rangeName)
        _cardPage.value = null
        cardJob?.cancel()
        val key = if (wrapped && com.nuvio.tv.NuvioCFeatures.TASTE_V66) nuvioCWrappedKey(wrappedYear, _year.value?.year, tasteYear, java.time.Year.now().value) // [fork] round 66: never All time
            else if (wrapped) tasteYear?.let { "y:$it" } ?: "all" else tasteScopeKey
        cardJob = viewModelScope.launch { _cardPage.value = repository.cardPage(card, hint, nuvioCWindow(key)) }
    }

    fun closeTasteCard() { cardJob?.cancel(); openCard = null; _cardPage.value = null }

    private fun nuvioCWindow(key: String): LongRange? {
        val zone = java.time.ZoneId.systemDefault()
        return when {
            key.startsWith("y:") -> key.drop(2).toIntOrNull()?.let { y ->
                java.time.LocalDate.of(y, 1, 1).atStartOfDay(zone).toInstant().toEpochMilli()..
                    (java.time.LocalDate.of(y + 1, 1, 1).atStartOfDay(zone).toInstant().toEpochMilli() - 1)
            }
            key.startsWith("m:") -> runCatching { java.time.YearMonth.parse(key.drop(2)) }.getOrNull()?.let { com.nuvio.tv.data.nuvioc.tasteMonthWindow(it, zone) }
            else -> null
        }
    }

    fun loadScope(key: String) {
        scopeJob?.cancel()
        scopeJob = viewModelScope.launch {
            val zone = java.time.ZoneId.systemDefault()
            val window = when {
                key.startsWith("y:") -> key.drop(2).toIntOrNull()?.let { y ->
                    java.time.LocalDate.of(y, 1, 1).atStartOfDay(zone).toInstant().toEpochMilli()..
                        (java.time.LocalDate.of(y + 1, 1, 1).atStartOfDay(zone).toInstant().toEpochMilli() - 1)
                }
                key.startsWith("m:") -> runCatching { java.time.YearMonth.parse(key.drop(2)) }.getOrNull()?.let { com.nuvio.tv.data.nuvioc.tasteMonthWindow(it, zone) }
                else -> null
            }
            _scope.value = repository.scope(window)
        }
    }

    fun loadYear(year: Int?) {
        viewModelScope.launch {
            val years = repository.wrappedYears()
            _wrappedYears.value = years
            _yearsLoaded.value = true
            val y = year?.takeIf { it in years } ?: years.firstOrNull()
            _year.value = y?.let { repository.year(it) }
        }
    }

    fun open() {
        // [fork] round 42 taste_profile_strict: nothing from another profile's visit is reused on this page
        val profileNow = profiles.activeProfileId.value
        if (com.nuvio.tv.NuvioCFeatures.TASTE_PROFILE_STRICT && openedProfile != profileNow) {
            if (openedProfile != null) {
                opened = false
                _rows.value = emptyList()
                _wrappedYears.value = emptyList(); _yearsLoaded.value = false; tasteTab = 0 // [fork] round 52
                _year.value = null; _scope.value = null; tasteScopeKey = nuvioCDefaultScope(); tasteYear = null
                discoverFocusKey = null; discoverOpen = false; discoverListState = androidx.compose.foundation.lazy.LazyListState() // [fork] round 53, 106
            }
            openedProfile = profileNow
        }
        viewModelScope.launch { repository.open() }
        // [fork] round 40: a new visit gets new rows
        if (!opened) {
            opened = true
            seed = System.nanoTime()
            rowsFor = -1L
        }
    }

    private var opened = false
    private var openedProfile: Int? = null
    private var seed = System.nanoTime()
    private val _rows = MutableStateFlow<List<com.nuvio.tv.data.nuvioc.NuvioCTasteRow>>(emptyList())
    val rows: StateFlow<List<com.nuvio.tv.data.nuvioc.NuvioCTasteRow>> = _rows.asStateFlow()
    private var rowsFor = -1L

    fun loadRows(stats: NuvioCTasteStats, builtAt: Long) {
        if (!com.nuvio.tv.NuvioCFeatures.TASTE_ROWS || builtAt == rowsFor || stats.titles == 0) return
        rowsFor = builtAt
        val mySeed = seed
        viewModelScope.launch {
            val list = runCatching { repository.rows(stats, mySeed) }.getOrDefault(emptyList())
            if (mySeed == seed) {
                _rows.value = list
            }
        }
    }
}

@Composable
fun NuvioCTasteScreen(
    onOpenTitle: (id: String, type: String) -> Unit,
    onOpenPerson: (id: Int, name: String, crew: Boolean) -> Unit,
    onOpenRoulette: () -> Unit,
    viewModel: NuvioCTasteViewModel = hiltViewModel()
) {
    // [fork] round 53: header row, Overview / Discover / Stats / Wrapped (older Taste layouts removed 2026-11-20)
    // [fork] round 53e taste_bold: weights that really draw bold (the app font is variable)
    // [fork] round 108 INSIGHTS_TITLE_108: page titles keep the app's own heading; the weighted font below drew them bolder than on other pages
    val title108 = androidx.tv.material3.MaterialTheme.typography.headlineMedium
    androidx.compose.runtime.CompositionLocalProvider(LocalTasteTitle108 provides title108.takeIf { com.nuvio.tv.NuvioCFeatures.INSIGHTS_TITLE_108 }) {
    if (com.nuvio.tv.NuvioCFeatures.TASTE_BOLD) com.nuvio.tv.ui.theme.NuvioCWeightedFont(calm = com.nuvio.tv.NuvioCFeatures.TASTE_TYPE_CALM) { NuvioCTasteTabsV2(viewModel, onOpenTitle, onOpenPerson, onOpenRoulette) }
    else NuvioCTasteTabsV2(viewModel, onOpenTitle, onOpenPerson, onOpenRoulette)
    }
}

/** [fork] round 108: the page title style of the rest of the app; null = Insights' own. */
internal val LocalTasteTitle108 = androidx.compose.runtime.staticCompositionLocalOf<androidx.compose.ui.text.TextStyle?> { null }

/** [fork] round 66 taste_v66: the window key for a card opened from Wrapped: the year on screen, else the loaded one, else the picked one, else this year. Never All time. Pure, for tests. */
internal fun nuvioCWrappedKey(shown: Int?, loaded: Int?, picked: Int?, thisYear: Int): String = "y:${shown ?: loaded ?: picked ?: thisYear}"
