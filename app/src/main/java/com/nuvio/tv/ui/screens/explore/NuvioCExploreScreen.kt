package com.nuvio.tv.ui.screens.explore

// [fork] Nuvio C round 85 EXPLORE: the Explore page (replaces Roulette). Start screen (L1: shuffle card left,
// filters right), spin (L5), result (L6), See all (L7, NuvioCExploreGrid.kt), No matches (L8) and the other states
// (L9). Roulette's looks: card, fan, chips, pills, reel, result column, blurred backdrop. No glows.

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.ViewModule
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.nuvio.tv.NuvioCFeatures
import com.nuvio.tv.R
import com.nuvio.tv.data.nuvioc.NuvioCExploreFilterId
import com.nuvio.tv.data.nuvioc.NuvioCExploreFilters
import com.nuvio.tv.data.nuvioc.NuvioCExploreGenre
import com.nuvio.tv.data.nuvioc.NuvioCExploreNamed
import com.nuvio.tv.data.nuvioc.NuvioCExplorePick
import com.nuvio.tv.data.nuvioc.NuvioCExploreQuickPick
import com.nuvio.tv.data.nuvioc.NuvioCExploreRules
import com.nuvio.tv.data.nuvioc.NuvioCExploreTitle
import com.nuvio.tv.data.nuvioc.NuvioCExploreType
import com.nuvio.tv.data.nuvioc.NuvioCSpinOutcome77
import com.nuvio.tv.data.nuvioc.NuvioCWatchFilter
import com.nuvio.tv.ui.components.NuvioCHoldDir
import com.nuvio.tv.ui.components.NuvioCPosterReel
import com.nuvio.tv.ui.components.nuvioCHoldStops
import com.nuvio.tv.ui.screens.detail.requestFocusAfterFrames
import com.nuvio.tv.ui.theme.NuvioTheme

private val EDGE get() = com.nuvio.tv.ui.components.nuvioCPageSide105 // [fork] round 105 (was 48 dp)

@Composable
fun NuvioCExploreScreen(
    onOpenTitle: (id: String, type: String) -> Unit,
    onPlay: (pick: NuvioCExplorePick) -> Unit,
    viewModel: NuvioCExploreViewModel = hiltViewModel()
) {
    val ui by viewModel.ui.collectAsState()
    LaunchedEffect(Unit) { viewModel.onScreenShown() }
    if (NuvioCFeatures.EXPLORE_FAN_STEADY_128) androidx.compose.runtime.DisposableEffect(Unit) { onDispose { viewModel.onScreenHidden() } } // [fork] round 128
    BackHandler(enabled = ui.phase == NuvioCExplorePhase.SPIN || ui.phase == NuvioCExplorePhase.RESULT) { viewModel.backFromResult() }
    BackHandler(enabled = ui.phase == NuvioCExplorePhase.GRID) { viewModel.backFromGrid() }
    var allFilters by remember { mutableStateOf(false) }
    var savedOpen by remember { mutableStateOf(false) }
    var historyOpen by remember { mutableStateOf(false) }
    var rangeFor by remember { mutableStateOf<NuvioCExploreFilterId?>(null) }
    var searchFor by remember { mutableStateOf<String?>(null) }
    val openTitle: (String, String) -> Unit = { id, type ->
        viewModel.onOpenTitle()
        viewModel.markSpin(id, NuvioCSpinOutcome77.OPENED)
        onOpenTitle(id, type)
    }

    Box(Modifier.fillMaxSize().background(NuvioTheme.colors.Background)) {
        when (ui.phase) {
            NuvioCExplorePhase.START -> ExploreStart(
                ui = ui,
                vm = viewModel,
                onOpenFilters = { allFilters = true },
                onOpenSaved = { savedOpen = true; viewModel.refreshSavedCounts() },
                onOpenHistory = { historyOpen = true },
                onOpenRange = { rangeFor = it },
                onSearch = { searchFor = it },
                dialogOpen = allFilters || savedOpen || historyOpen || rangeFor != null || searchFor != null
            )
            NuvioCExplorePhase.GRID -> ExploreGrid(
                ui = ui,
                vm = viewModel,
                onOpenFilters = { allFilters = true },
                onOpen = { t -> viewModel.onOpenTitle(); onOpenTitle(t.item.id, t.item.type) }
            )
            else -> ExploreStage(
                ui = ui,
                vm = viewModel,
                onOpenFilters = { allFilters = true },
                onOpenHistory = { historyOpen = true },
                onOpen = { ui.pick?.let { openTitle(it.item.id, it.item.type) } },
                onPlay = {
                    val p = ui.pick ?: return@ExploreStage
                    viewModel.onOpenTitle()
                    viewModel.markSpin(p.item.id, NuvioCSpinOutcome77.PLAYED)
                    onPlay(p)
                }
            )
        }
        ExploreNotices(ui, viewModel, Modifier.align(Alignment.BottomCenter))
    }

    if (allFilters && NuvioCFeatures.EXPLORE_ALL_FILTERS) ExploreAllFiltersPage(
        filters = ui.filters, type = ui.type, region = ui.region,
        undoClear = ui.undo?.kind == NuvioCExploreUndo.Kind.CLEARED,
        onChange = viewModel::setFilters,
        onClearAll = viewModel::clearAll,
        onUndo = viewModel::undo,
        countFor = { viewModel.countFor(it) },
        onSearch = { searchFor = it },
        onOpenPanel = { rangeFor = it },
        onDismiss = { allFilters = false }
    )
    // [fork] round 86: Genres opens its panel, Year / Rating / Runtime the range popup (start screen and All filters)
    rangeFor?.let { id ->
        if (id == NuvioCExploreFilterId.GENRES) ExploreGenresPanel(ui.filters, ui.type, viewModel::setFilters, { viewModel.countFor(it) }) { rangeFor = null }
        else ExploreRangePanel(id, ui.filters, ui.type, viewModel::setFilters, { viewModel.countFor(it) }) { rangeFor = null }
    }
    searchFor?.let { what ->
        val picked = when (what) { "person" -> ui.filters.people; "company" -> ui.filters.companies; else -> ui.filters.keywords }
        ExploreSearchDialog(
            what = what,
            picked = picked,
            search = { w, t -> viewModel.search(w, t) },
            onToggle = { n -> viewModel.setFilters(toggleNamed(ui.filters, what, n)) },
            onDismiss = { searchFor = null }
        )
    }
    if (savedOpen && NuvioCFeatures.EXPLORE_SAVED) {
        val any = stringResource(R.string.nuvio_c_explore_no_filters)
        ExploreSavedDialog(
            saved = ui.saved,
            inUse = ui.inUse,
            counts = ui.savedCounts,
            currentSummary = exploreSummary(ui.filters, ui.type, any),
            summaryOf = { exploreSummary(it, ui.type, any) },
            onSave = { viewModel.saveCurrent(it); viewModel.refreshSavedCounts() },
            onLoad = { savedOpen = false; viewModel.loadSaved(it) },
            onRename = viewModel::renameSaved,
            onUpdate = { viewModel.updateSaved(it); viewModel.refreshSavedCounts() },
            onDelete = viewModel::deleteSaved,
            onDismiss = { savedOpen = false },
            deleted = ui.undo?.takeIf { it.kind == NuvioCExploreUndo.Kind.SAVED_DELETED }?.name,
            onUndo = viewModel::undo
        )
    }
    if (historyOpen) {
        var entries by remember { mutableStateOf(viewModel.spinHistory()) }
        ExploreHistoryDialog(
            entries = entries,
            onOpen = { e -> historyOpen = false; openTitle(e.id, e.type) },
            onClear = { viewModel.clearSpinHistory(); entries = emptyList() },
            onDismiss = { historyOpen = false }
        )
    }
}

private fun toggleNamed(f: NuvioCExploreFilters, what: String, n: NuvioCExploreNamed): NuvioCExploreFilters = when (what) {
    "person" -> f.copy(people = if (f.people.any { it.id == n.id }) f.people.filter { it.id != n.id } else f.people + n)
    "company" -> f.copy(companies = if (f.companies.any { it.id == n.id }) f.companies.filter { it.id != n.id } else f.companies + n)
    else -> f.copy(keywords = if (f.keywords.any { it.id == n.id }) f.keywords.filter { it.id != n.id } else f.keywords + n)
}

/** "Crime or Thriller · Heist · 2000 to now · 7.0 and up" (the set filters' values), [none] when nothing is set. */
@Composable
internal fun exploreSummary(f: NuvioCExploreFilters, type: NuvioCExploreType, none: String): String {
    val parts = f.setIds(type).map { id ->
        when (id) {
            NuvioCExploreFilterId.POOL, NuvioCExploreFilterId.AT_HOME, NuvioCExploreFilterId.HIDE_LIBRARY -> exploreFilterName(id) + (if (id == NuvioCExploreFilterId.POOL) ": " + exploreValue(id, f, type) else "")
            NuvioCExploreFilterId.LEAVE_OUT -> "−" + exploreValue(id, f, type)
            else -> exploreValue(id, f, type)
        }
    }
    return if (parts.isEmpty()) none else parts.joinToString(" · ")
}

// ---- L1 start screen --------------------------------------------------------------------------------------

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun ExploreStart(
    ui: NuvioCExploreUi,
    vm: NuvioCExploreViewModel,
    onOpenFilters: () -> Unit,
    onOpenSaved: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenRange: (NuvioCExploreFilterId) -> Unit,
    onSearch: (String) -> Unit,
    dialogOpen: Boolean = false
) {
    val shuffleFocus = remember { FocusRequester() }
    val secondFocus = remember { FocusRequester() }
    val count = ui.count
    val noMatch = count == 0 && !ui.counting && !ui.error
    LaunchedEffect(ui.focusTick, noMatch, ui.allSeen) {
        when {
            ui.focusTo == 2 || noMatch || ui.allSeen -> secondFocus.requestFocusAfterFrames()
            else -> shuffleFocus.requestFocusAfterFrames()
        }
    }
    var shuffleFocused by remember { mutableStateOf(false) }
    Box(Modifier.fillMaxSize()) {
        if (NuvioCFeatures.BACKDROP_SMOOTH) ExploreBlurBackdrop(ui.fan.getOrNull(1)?.item?.poster ?: ui.fan.firstOrNull()?.item?.poster)
        Column(Modifier.fillMaxSize().padding(start = EDGE, end = EDGE, top = 24.dp, bottom = 24.dp)) {
            // header: title, sub line, top-right chips
            var topIndex by remember { mutableStateOf(0) }
            // [fork] round 86 EXPLORE_START_TIGHT: no icon and no sub line, so everything sits higher and fits
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.height(36.dp)) {
                if (!NuvioCFeatures.EXPLORE_START_TIGHT) {
                    Icon(Icons.Default.Explore, contentDescription = null, tint = NuvioTheme.colors.TextPrimary, modifier = Modifier.size(30.dp))
                    Spacer(Modifier.width(12.dp))
                }
                Text(stringResource(R.string.nuvio_c_explore_title), style = MaterialTheme.typography.headlineMedium, color = NuvioTheme.colors.TextPrimary, maxLines = 1)
                Spacer(Modifier.weight(1f))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.nuvioCHoldStops { setOfNotNull(NuvioCHoldDir.LEFT.takeIf { topIndex == 0 }, NuvioCHoldDir.RIGHT.takeIf { topIndex == 2 }, NuvioCHoldDir.UP) }
                ) {
                    ExploreWatchChip(ui.watch, vm::setWatch, Modifier.onFocusChanged { if (it.hasFocus) topIndex = 0 })
                    if (NuvioCFeatures.EXPLORE_SAVED) ExploreToggleChip(
                        ui.inUse?.let { stringResource(R.string.nuvio_c_explore_saved_named, it) } ?: stringResource(R.string.nuvio_c_explore_saved), on = ui.inUse != null, onClick = onOpenSaved, plain = true,
                        modifier = Modifier.widthIn(max = 220.dp).onFocusChanged { if (it.isFocused) topIndex = 1 }
                    )
                    ExploreToggleChip(
                        stringResource(R.string.nuvio_c_spins_button), on = false, onClick = onOpenHistory, plain = true, icon = Icons.Default.History,
                        modifier = Modifier.onFocusChanged { if (it.isFocused) topIndex = 2 }
                    )
                }
            }
            if (!NuvioCFeatures.EXPLORE_START_TIGHT) Text(
                stringResource(R.string.nuvio_c_explore_sub),
                style = MaterialTheme.typography.bodyMedium, color = NuvioTheme.colors.TextSecondary, maxLines = 1,
                overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 4.dp)
            )
            Spacer(Modifier.height(if (NuvioCFeatures.EXPLORE_START_TIGHT) 12.dp else 16.dp))
            Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                // ---- shuffle card (left, where focus lands) ----
                val cardShape = RoundedCornerShape(24.dp)
                Column(
                    Modifier.weight(1f).widthIn(max = 564.dp).fillMaxHeight()
                        .background(Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.03f), Color.White.copy(alpha = 0.07f))), cardShape)
                        .border(1.dp, Color.White.copy(alpha = 0.07f), cardShape)
                        .padding(horizontal = 20.dp, vertical = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    var typeIndex by remember { mutableStateOf(0) }
                    val typeFocus = remember { FocusRequester() }
                    var btnIndex by remember { mutableStateOf(0) }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.nuvioCHoldStops { setOfNotNull(NuvioCHoldDir.LEFT.takeIf { typeIndex == 0 }, NuvioCHoldDir.RIGHT.takeIf { typeIndex == 1 }) }
                            // [fork] round 91 EXPLORE_DOWN_FROM_TYPE: Down goes back to the button Up came from (the fan is not focusable)
                            .focusProperties { if (NuvioCFeatures.EXPLORE_DOWN_FROM_TYPE) down = if (btnIndex == 1 || noMatch) secondFocus else shuffleFocus }
                    ) {
                        NuvioCExploreType.entries.forEachIndexed { i, t ->
                            ExploreToggleChip(exploreTypeLabel(t), on = ui.type == t, onClick = { vm.setType(t) },
                                modifier = Modifier.then(if (t == ui.type) Modifier.focusRequester(typeFocus) else Modifier).onFocusChanged { if (it.isFocused) typeIndex = i })
                        }
                    }
                    androidx.compose.foundation.layout.BoxWithConstraints(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                        val h = minOf(222.dp, maxHeight * 0.92f)
                        val spread by animateFloatAsState(if (shuffleFocused) 1f else 0f, tween(320), label = "fan")
                        val fanPx = with(LocalDensity.current) { (h * (2f / 3f)).roundToPx() to h.roundToPx() }
                        androidx.compose.runtime.SideEffect { vm.fanSize128 = fanPx }
                        ExploreFan(ui.fan.mapNotNull { it.item.poster }, width = h * (2f / 3f), height = h, spread = { spread }, grey = noMatch)
                    }
                    ExploreCountLines(ui, noMatch)
                    Spacer(Modifier.height(14.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        // [fork] round 86 EXPLORE_UP_TO_TYPE: Up from Shuffle / See all goes to Movies / Shows (the fan is not focusable)
                        modifier = Modifier.nuvioCHoldStops { setOfNotNull(NuvioCHoldDir.LEFT.takeIf { btnIndex == 0 }, NuvioCHoldDir.RIGHT.takeIf { btnIndex == 1 }, NuvioCHoldDir.DOWN) }
                            .focusProperties { if (NuvioCFeatures.EXPLORE_UP_TO_TYPE) up = typeFocus }
                    ) {
                        when {
                            ui.error && count == null -> ExplorePill(
                                stringResource(R.string.nuvio_c_explore_try_again), onClick = { vm.recount() }, iconVector = Icons.Default.Refresh,
                                modifier = Modifier.focusRequester(shuffleFocus).focusRequester(secondFocus)
                            )
                            ui.allSeen -> {
                                ExplorePill(stringResource(R.string.nuvio_c_explore_start_over), onClick = { vm.startOver() }, icon = painterResource(R.drawable.nuvio_c_ic_shuffle), sidePadding = 28.dp,
                                    modifier = Modifier.focusRequester(shuffleFocus).focusRequester(secondFocus).onFocusChanged { if (it.isFocused) btnIndex = 0 })
                                ui.limiting?.let { id ->
                                    ExplorePill(stringResource(R.string.nuvio_c_explore_loosen, exploreFilterName(id)), onClick = { vm.removeFilter(id) },
                                        modifier = Modifier.onFocusChanged { if (it.isFocused) btnIndex = 1 })
                                }
                            }
                            else -> {
                                ExplorePill(
                                    stringResource(R.string.nuvio_c_explore_shuffle), onClick = { vm.shuffle() },
                                    icon = painterResource(R.drawable.nuvio_c_ic_shuffle), sidePadding = 28.dp, enabled = !noMatch,
                                    modifier = Modifier.focusRequester(shuffleFocus).onFocusChanged { shuffleFocused = it.isFocused; if (it.isFocused) btnIndex = 0 }
                                        .focusProperties { canFocus = !noMatch }
                                )
                                val cut = ui.cutting
                                if (noMatch && cut != null) ExplorePill(
                                    stringResource(R.string.nuvio_c_explore_loosen, exploreFilterName(cut.first)), onClick = { vm.removeFilter(cut.first) },
                                    modifier = Modifier.focusRequester(secondFocus).onFocusChanged { if (it.isFocused) btnIndex = 1 }
                                ) else if (NuvioCFeatures.EXPLORE_RESULTS_GRID) ExplorePill(
                                    if (!NuvioCFeatures.EXPLORE_START_TIGHT && count != null && count > 0) stringResource(R.string.nuvio_c_explore_see_all_n, exploreNumber(count)) else stringResource(R.string.nuvio_c_explore_see_all),
                                    onClick = { if ((count ?: 0) > 0) vm.openGrid() },
                                    modifier = Modifier.focusRequester(secondFocus).onFocusChanged { if (it.isFocused) btnIndex = 1 }
                                )
                            }
                        }
                    }
                }
                // ---- filter list (right) ----
                if (NuvioCFeatures.EXPLORE_FILTERS_PAGE) ExploreFilterColumn(ui, vm, secondFocus, onOpenFilters, onOpenRange, onSearch, dialogOpen)
            }
        }
    }
}

@Composable
private fun ExploreFilterColumn(
    ui: NuvioCExploreUi,
    vm: NuvioCExploreViewModel,
    leftTarget: FocusRequester,
    onOpenFilters: () -> Unit,
    onOpenRange: (NuvioCExploreFilterId) -> Unit,
    onSearch: (String) -> Unit,
    dialogOpen: Boolean
) {
    var rowIndex by remember { mutableStateOf(-1) }
    val rows = NuvioCExploreFilterId.START
    val lastIndex = rows.size // More filters
    Column(
        Modifier.width(292.dp).fillMaxHeight()
            .nuvioCHoldStops { setOfNotNull(NuvioCHoldDir.UP.takeIf { rowIndex == 0 }, NuvioCHoldDir.DOWN.takeIf { rowIndex == lastIndex }, NuvioCHoldDir.RIGHT, NuvioCHoldDir.LEFT) },
        // [fork] round 94 EXPLORE_START_ALIGN_94 (S-A): header on the card top, More filters on the card bottom
        verticalArrangement = if (NuvioCFeatures.EXPLORE_START_ALIGN_94) Arrangement.SpaceBetween else Arrangement.spacedBy(4.dp)
    ) {
        val undo = ui.undo?.takeIf { (it.kind == NuvioCExploreUndo.Kind.CLEARED || it.kind == NuvioCExploreUndo.Kind.REMOVED) && it.where == NuvioCExplorePhase.START }
        val undoFocus = remember { FocusRequester() }
        LaunchedEffect(undo?.token, dialogOpen) { if (undo != null && !dialogOpen) undoFocus.requestFocusAfterFrames() }
        Row(Modifier.fillMaxWidth().height(32.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(
                (if (undo?.kind == NuvioCExploreUndo.Kind.CLEARED) stringResource(R.string.nuvio_c_explore_filters_cleared_cap) else stringResource(R.string.nuvio_c_explore_filters_n_set, ui.setCount)).uppercase(),
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp),
                color = NuvioTheme.colors.TextTertiary, maxLines = 1, modifier = Modifier.weight(1f)
            )
            // [fork] round 86 EXPLORE_INLINE_UNDO: Undo sits where Clear all was (focus lands on it), not in a toast
            if (undo != null) ExploreToggleChip(
                if (undo.kind == NuvioCExploreUndo.Kind.CLEARED) stringResource(R.string.nuvio_c_explore_undo_clear) else stringResource(R.string.nuvio_c_activity_undo),
                on = false, onClick = vm::undo, plain = true, icon = Icons.AutoMirrored.Filled.Undo,
                modifier = Modifier.focusRequester(undoFocus).onFocusChanged { if (it.isFocused) rowIndex = -1 }
            ) else if (ui.setCount > 0) ExploreToggleChip(stringResource(R.string.nuvio_c_refine_clear_all), on = false, onClick = vm::clearAll, plain = true,
                modifier = Modifier.onFocusChanged { if (it.isFocused) rowIndex = -1 })
        }
        val cutId = ui.cutting?.first.takeIf { ui.count == 0 }
        rows.forEachIndexed { i, id ->
            ExploreFilterRow(
                id = id, filters = ui.filters, type = ui.type, region = ui.region, compact = true, inlineRange = false,
                onChange = vm::setFilters, onSearch = onSearch, onOpenRange = onOpenRange,
                accentValue = id == cutId,
                modifier = Modifier.onFocusChanged { if (it.hasFocus) rowIndex = i }.focusProperties { left = leftTarget }
            )
        }
        val more = ui.filters.moreSetCount(ui.type)
        ExploreFilterRowShell(
            label = stringResource(R.string.nuvio_c_explore_more_filters),
            value = if (more > 0) stringResource(R.string.nuvio_c_explore_n_set, more) else stringResource(R.string.nuvio_c_explore_none_set),
            set = more > 0, compact = true, chevronRight = true, onClick = onOpenFilters,
            modifier = Modifier.onFocusChanged { if (it.isFocused) rowIndex = lastIndex }.focusProperties { left = leftTarget }
        )
    }
}

/** Count lines under the fan: "412 films match your filters" (L1), L8, L9, offline. */
@Composable
private fun ExploreCountLines(ui: NuvioCExploreUi, noMatch: Boolean) {
    val accent = NuvioTheme.focusRing.solidColor
    val noun = exploreNoun(ui.type)
    val count = ui.count
    // [fork] round 86 EXPLORE_COUNT_HOLD: the last number stays (dimmed) while a new count loads, no "Counting…" flash
    var last by remember { mutableStateOf<Int?>(null) }
    if (count != null) last = count
    val shown = if (NuvioCFeatures.EXPLORE_COUNT_HOLD) last else null
    val dim = NuvioCFeatures.EXPLORE_COUNT_HOLD && (ui.counting || count == null) && shown != null
    val main: androidx.compose.ui.text.AnnotatedString
    var sub: String? = null
    var subAccent: String? = null
    when {
        ui.error && count == null -> main = buildAnnotatedString { append(stringResource(R.string.nuvio_c_explore_offline)) }
        ui.allSeen -> {
            main = buildAnnotatedString { append(stringResource(R.string.nuvio_c_explore_all_seen)) }
            sub = stringResource(R.string.nuvio_c_explore_all_seen_sub, exploreNumber(count ?: 0))
        }
        noMatch -> {
            main = buildAnnotatedString { append(stringResource(R.string.nuvio_c_explore_no_match, noun)) }
            ui.cutting?.let { (id, n) ->
                subAccent = exploreFilterName(id)
                sub = stringResource(R.string.nuvio_c_explore_cutting, exploreNumber(n), noun)
            }
        }
        count == null && shown == null -> main = buildAnnotatedString { append(stringResource(R.string.nuvio_c_refine_matches_counting)) }
        count == null -> main = buildAnnotatedString {
            withStyle(SpanStyle(color = accent, fontSize = 22.sp, fontWeight = FontWeight.Bold)) { append(exploreNumber(shown!!)) }
            append(" " + stringResource(R.string.nuvio_c_explore_match_line, noun))
        }
        else -> {
            val about = if (ui.about) stringResource(R.string.nuvio_c_explore_about) + " " else ""
            main = buildAnnotatedString {
                append(about)
                withStyle(SpanStyle(color = accent, fontSize = 22.sp, fontWeight = FontWeight.Bold)) { append(exploreNumber(count)) }
                append(" " + if (count == 1) stringResource(R.string.nuvio_c_explore_match_line_one, exploreNoun(ui.type, 1)) else stringResource(R.string.nuvio_c_explore_match_line, noun))
            }
        }
    }
    Text(main, style = MaterialTheme.typography.titleMedium, color = NuvioTheme.colors.TextPrimary, maxLines = 1, textAlign = TextAlign.Center,
        modifier = Modifier.graphicsLayer { alpha = if (dim) 0.5f else 1f })
    val s = sub
    if (s != null) {
        val line = if (subAccent != null) buildAnnotatedString {
            withStyle(SpanStyle(color = accent)) { append(subAccent!!) }
            append(" ")
            append(s)
        } else buildAnnotatedString { append(s) }
        Text(line, style = MaterialTheme.typography.bodySmall, color = NuvioTheme.colors.TextSecondary, maxLines = 2, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 4.dp))
    }
}

@Composable
internal fun ExploreWatchChip(w: NuvioCWatchFilter, onSelect: (NuvioCWatchFilter) -> Unit, modifier: Modifier = Modifier, solid: Boolean = false) {
    val labels = NuvioCWatchFilter.entries.associateWith { exploreWatchLabel(it) }
    ExploreDropdownChip(
        value = labels.getValue(w),
        options = NuvioCWatchFilter.entries.map { f -> ExploreOpt(labels.getValue(f), picked = f == w) { onSelect(f) } },
        modifier = modifier, solid = solid
    )
}

/** Three posters fanned out (Roulette's card fan), greyed in L8. */
@Composable
private fun ExploreFan(posters: List<String>, width: Dp, height: Dp, spread: () -> Float, grey: Boolean) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val wPx = with(density) { width.roundToPx() }
    val hPx = with(density) { height.roundToPx() }
    val shape = RoundedCornerShape(10.dp)
    val greyFilter = remember { androidx.compose.ui.graphics.ColorFilter.colorMatrix(androidx.compose.ui.graphics.ColorMatrix().apply { setToSaturation(0f) }) }
    Box(Modifier.size(width * 2.2f, height), contentAlignment = Alignment.BottomCenter) {
        // [fork] round 86b EXPLORE_FAN_FIT: with one or two matches only those posters show (no blank cards);
        // one sits alone in the middle, two fan out to the sides
        val slots = when {
            !NuvioCFeatures.EXPLORE_FAN_FIT || posters.size >= 3 -> listOf(0 to -1f, 2 to 1f, 1 to 0f)
            posters.size == 2 -> listOf(0 to -0.6f, 1 to 0.6f)
            posters.size == 1 -> listOf(0 to 0f)
            else -> listOf(0 to -1f, 2 to 1f, 1 to 0f)
        }
        // [fork] round 128: the first three of a start fade in together; loaded pictures have no fade of their own
        val up = animateFloatAsState(if (posters.isEmpty() && NuvioCFeatures.EXPLORE_FAN_STEADY_128) 0f else 1f, tween(240), label = "fanUp")
        slots.forEach { (index, side) ->
            val url = posters.getOrNull(index)
            val request = remember(url, wPx, hPx) { url?.let { ImageRequest.Builder(context).data(it).size(wPx, hPx).crossfade(180).build() } }
            Box(
                Modifier.size(width, height).graphicsLayer {
                    val s = spread()
                    translationX = side * width.toPx() * (0.46f + 0.10f * s)
                    translationY = if (side == 0f) -(4.dp.toPx() + 4.dp.toPx() * s) else 0f
                    rotationZ = side * (7f + 2f * s)
                    val scale = if (side == 0f) 1f + 0.03f * s else if (kotlin.math.abs(side) < 1f) 0.95f + 0.02f * s else 0.88f + 0.02f * s
                    scaleX = scale; scaleY = scale
                    transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0.5f, 1f)
                    shadowElevation = 12.dp.toPx()
                    this.shape = shape
                    clip = true
                    alpha = if (grey) 0.45f else 1f
                }.background(NuvioTheme.colors.BackgroundCard)
            ) {
                if (request != null) AsyncImage(
                    model = request, contentDescription = null, contentScale = ContentScale.Crop,
                    colorFilter = if (grey) greyFilter else null, modifier = Modifier.fillMaxSize().graphicsLayer { alpha = up.value }
                )
            }
        }
    }
}

/** Roulette's blurred poster backdrop (BACKDROP_SMOOTH): the centre poster, small, blurred and darkened. */
@Composable
internal fun ExploreBlurBackdrop(url: String?) {
    val context = LocalContext.current
    androidx.compose.animation.Crossfade(targetState = url, animationSpec = tween(500), label = "exploreBackdrop") { u ->
        if (u != null) {
            val request = remember(u) { ImageRequest.Builder(context).data(u).size(160, 240).memoryCacheKey("nuvioc_roulette_bg2_$u").crossfade(false).build() }
            AsyncImage(
                model = request, contentDescription = null, contentScale = ContentScale.Crop,
                filterQuality = androidx.compose.ui.graphics.FilterQuality.High,
                modifier = Modifier.fillMaxSize()
                    .then(if (android.os.Build.VERSION.SDK_INT >= 31) Modifier.blur(28.dp, androidx.compose.ui.draw.BlurredEdgeTreatment.Rectangle) else Modifier)
                    .graphicsLayer { alpha = 0.32f }
            )
        }
    }
    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(NuvioTheme.colors.Background.copy(alpha = 0.55f), NuvioTheme.colors.Background.copy(alpha = 0.92f)))))
}

/** Undo pill (6 s) and the "filter couldn't be loaded" line. */
@Composable
private fun ExploreNotices(ui: NuvioCExploreUi, vm: NuvioCExploreViewModel, modifier: Modifier) {
    val undo = ui.undo.takeIf { !NuvioCFeatures.EXPLORE_INLINE_UNDO }
    val dropped = ui.dropped
    if (undo == null && dropped == 0) return
    val undoFocus = remember { FocusRequester() }
    LaunchedEffect(undo?.token) { if (undo != null) undoFocus.requestFocusAfterFrames() }
    if (dropped > 0) LaunchedEffect(dropped) { kotlinx.coroutines.delay(5_000); vm.clearDropped() }
    Row(
        modifier.padding(bottom = 22.dp).background(NuvioTheme.colors.BackgroundElevated, RoundedCornerShape(50)).padding(start = 18.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            when {
                undo == null -> androidx.compose.ui.res.pluralStringResource(R.plurals.nuvio_c_explore_dropped, dropped, dropped)
                undo.kind == NuvioCExploreUndo.Kind.CLEARED -> stringResource(R.string.nuvio_c_explore_cleared)
                undo.kind == NuvioCExploreUndo.Kind.REMOVED -> stringResource(R.string.nuvio_c_explore_removed)
                else -> stringResource(R.string.nuvio_c_explore_set_deleted)
            },
            style = MaterialTheme.typography.bodyMedium, color = NuvioTheme.colors.TextSecondary, maxLines = 1
        )
        if (undo != null) Box(Modifier.height(36.dp)) {
            ExploreToggleChip(stringResource(R.string.nuvio_c_activity_undo), on = false, onClick = vm::undo, plain = true, modifier = Modifier.focusRequester(undoFocus))
        }
    }
}

// ---- L5 spin / L6 result ----------------------------------------------------------------------------------

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun ExploreStage(
    ui: NuvioCExploreUi,
    vm: NuvioCExploreViewModel,
    onOpenFilters: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpen: () -> Unit,
    onPlay: () -> Unit
) {
    val context = LocalContext.current
    val reelFocus = remember { FocusRequester() }
    val playFocus = remember { FocusRequester() }
    val landed = ui.landed && ui.pick != null
    val reveal by animateFloatAsState(if (landed) 1f else 0f, tween(if (landed) 520 else 200), label = "reveal")
    val bodyIn by animateFloatAsState(if (landed) 1f else 0f, tween(if (landed) 420 else 150, delayMillis = if (landed) 140 else 0), label = "body")
    LaunchedEffect(landed) { if (landed) playFocus.requestFocusAfterFrames() else reelFocus.requestFocusAfterFrames() }

    Box(Modifier.fillMaxSize()) {
        val background = ui.pick?.item?.background
        if (background != null) {
            val request = remember(background) { exploreBackdropRequest(context, background) }
            AsyncImage(model = request, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize().graphicsLayer { alpha = reveal })
        }
        val bg = NuvioTheme.colors.Background
        Box(Modifier.fillMaxSize().graphicsLayer { alpha = reveal }.background(Brush.horizontalGradient(0f to bg.copy(alpha = 0.94f), 0.34f to bg.copy(alpha = 0.72f), 0.66f to Color.Transparent)))
        Box(Modifier.fillMaxSize().graphicsLayer { alpha = reveal }.background(Brush.verticalGradient(0.55f to Color.Transparent, 1f to bg.copy(alpha = 0.85f))))

        val spin = ui.spin
        if (spin != null && (!landed || reveal < 1f)) {
            Box(Modifier.align(Alignment.Center).fillMaxWidth().graphicsLayer { alpha = 1f - reveal }.focusRequester(reelFocus).focusable()) {
                NuvioCPosterReel(
                    spin = spin, cardWidth = 150.dp, cardHeight = 225.dp, edgeColor = NuvioTheme.colors.Background,
                    modifier = Modifier.fillMaxWidth(), edgeFade = 160.dp, durationMs = ui.reelMs, onLanded = vm::onLanded
                )
            }
            // caption: "Spinning through N films…" + the active filters
            val n = ui.count
            Column(
                Modifier.align(Alignment.Center).padding(top = 300.dp).graphicsLayer { alpha = 1f - reveal },
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                val accent = NuvioTheme.focusRing.solidColor
                val noun = exploreNoun(ui.type)
                Text(
                    if (n != null && n > 0) buildAnnotatedString {
                        append(stringResource(R.string.nuvio_c_explore_spinning_1) + " ")
                        withStyle(SpanStyle(color = accent)) { append(exploreNumber(n)) }
                        append(" " + stringResource(R.string.nuvio_c_explore_spinning_2, noun))
                    } else buildAnnotatedString { append(stringResource(R.string.nuvio_c_shuffle_finding)) },
                    style = MaterialTheme.typography.bodyMedium, color = NuvioTheme.colors.TextSecondary, maxLines = 1
                )
                val line = exploreSummary(ui.filters, ui.type, "") .let { s ->
                    listOfNotNull(s.takeIf { it.isNotBlank() }, exploreWatchLabel(ui.watch).takeIf { ui.watch != NuvioCWatchFilter.ALL }).joinToString(" · ")
                }
                if (line.isNotBlank()) Text(line, style = MaterialTheme.typography.bodySmall, color = NuvioTheme.colors.TextTertiary, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 4.dp).widthIn(max = 720.dp))
            }
        }

        // header: Explore + type, Unwatched, Filters (count); Recent spins on the right
        Row(
            Modifier.align(Alignment.TopStart).fillMaxWidth().padding(start = EDGE, top = 28.dp, end = EDGE),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (!NuvioCFeatures.EXPLORE_START_TIGHT) Icon(Icons.Default.Explore, contentDescription = null, tint = NuvioTheme.colors.TextPrimary, modifier = Modifier.size(26.dp))
            Text(stringResource(R.string.nuvio_c_explore_title), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold, color = NuvioTheme.colors.TextPrimary, modifier = Modifier.padding(end = 8.dp))
            ExploreDropdownChip(
                value = exploreTypeLabel(ui.type),
                options = NuvioCExploreType.entries.map { t -> ExploreOpt(exploreTypeLabel(t), picked = t == ui.type) { vm.setType(t) } }, solid = NuvioCFeatures.EXPLORE_SOLID_PILLS_128
            )
            ExploreWatchChip(ui.watch, vm::setWatch, solid = NuvioCFeatures.EXPLORE_SOLID_PILLS_128)
            ExploreToggleChip(
                if (ui.setCount > 0) stringResource(R.string.nuvio_c_explore_filters_n, ui.setCount) else stringResource(R.string.nuvio_c_explore_filters),
                on = ui.setCount > 0, onClick = onOpenFilters, icon = Icons.Default.Tune, plain = true, solid = NuvioCFeatures.EXPLORE_SOLID_PILLS_128
            )
            Spacer(Modifier.weight(1f))
            ExploreToggleChip(stringResource(R.string.nuvio_c_spins_button), on = false, onClick = onOpenHistory, plain = true, icon = Icons.Default.History, solid = NuvioCFeatures.EXPLORE_SOLID_PILLS_128)
        }

        val pick = ui.pick
        if (pick != null && (landed || bodyIn > 0f)) {
            val item = pick.item
            Column(
                Modifier.align(Alignment.TopStart).padding(start = EDGE, top = 100.dp).width(460.dp).graphicsLayer {
                    alpha = bodyIn
                    translationY = (1f - bodyIn) * 14.dp.toPx()
                    compositingStrategy = androidx.compose.ui.graphics.CompositingStrategy.ModulateAlpha
                },
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(exploreKicker(ui.filters), style = MaterialTheme.typography.labelMedium.copy(fontSize = 11.sp, letterSpacing = 1.6.sp, fontWeight = FontWeight.SemiBold), color = Color.White.copy(alpha = 0.72f), maxLines = 1)
                if (!item.logo.isNullOrBlank()) {
                    AsyncImage(model = item.logo, contentDescription = item.name, contentScale = ContentScale.Fit, alignment = Alignment.CenterStart, modifier = Modifier.height(88.dp).widthIn(max = 380.dp))
                } else {
                    Text(item.name, style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.Bold, color = Color.White, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
                val meta = listOfNotNull(
                    item.year,
                    com.nuvio.tv.ui.util.nuvioCRuntime(pick.runtime)?.takeIf { it.isNotBlank() },
                    item.genres.take(2).takeIf { it.isNotEmpty() }?.joinToString(" · ") { g -> g.split(' ').joinToString(" ") { it.replaceFirstChar(Char::uppercase) } }
                ).joinToString("  ·  ")
                if (meta.isNotBlank()) Text(meta, style = MaterialTheme.typography.bodyMedium, color = Color.White.copy(alpha = 0.8f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                item.description?.let {
                    val base = MaterialTheme.typography.bodyMedium
                    val style = if (com.nuvio.tv.ui.components.NuvioCHeroSpec.enabled) com.nuvio.tv.ui.components.NuvioCHeroSpec.detailSynopsisStyle(base) else base
                    Text(it, style = style, color = Color.White.copy(alpha = 0.66f), maxLines = 5, overflow = TextOverflow.Ellipsis)
                }
                if (ui.extrasFor == item.id) ui.starring?.let { com.nuvio.tv.ui.components.NuvioCStarringLine77(it, Modifier.fillMaxWidth()) }
                ui.ratings?.let { r -> com.nuvio.tv.ui.components.MDBListRatingsRow(ratings = r, order = ui.ratingOrder, fitOneLine = true, modifier = Modifier.fillMaxWidth()) }
                if (NuvioCFeatures.EXPLORE_MATCHED_LINE) ExploreMatchedLine(ui.spunWith ?: ui.filters, ui.type, pick.title)
                val nuvioCPill = com.nuvio.tv.ui.screens.detail.NuvioCHeroRow65.pillGap
                Row(Modifier.padding(top = 6.dp).wrapContentWidth(Alignment.Start, unbounded = true), horizontalArrangement = Arrangement.spacedBy(nuvioCPill), verticalAlignment = Alignment.Top) {
                    if (NuvioCFeatures.EXPLORE_AGAIN_FIRST_138) ExplorePill(stringResource(R.string.nuvio_c_shuffle_again), onClick = { if (landed) vm.shuffle() }, icon = painterResource(R.drawable.nuvio_c_ic_shuffle), sidePadding = 18.dp, dot = ui.changed, modifier = Modifier.focusRequester(playFocus)) // [fork] round 138
                    // [fork] round 86b: films say Play; shows keep Play episode (S1 E1)
                    ExplorePill(stringResource(if (item.isShow) R.string.nuvio_c_episode_play else R.string.nuvio_c_explore_play), onClick = { if (landed) onPlay() }, iconVector = Icons.Default.PlayArrow, sidePadding = 18.dp, modifier = if (NuvioCFeatures.EXPLORE_AGAIN_FIRST_138) Modifier else Modifier.focusRequester(playFocus))
                    ExplorePill(stringResource(R.string.nuvio_c_random_open), onClick = { if (landed) onOpen() }, iconVector = Icons.Default.Info, sidePadding = 18.dp)
                    if (!NuvioCFeatures.EXPLORE_AGAIN_FIRST_138) ExplorePill(stringResource(R.string.nuvio_c_shuffle_again), onClick = { if (landed) vm.shuffle() }, icon = painterResource(R.drawable.nuvio_c_ic_shuffle), sidePadding = 18.dp, dot = ui.changed)
                    val n = ui.count
                    if (NuvioCFeatures.EXPLORE_RESULTS_GRID && n != null && n > 0) ExplorePill(if (NuvioCFeatures.EXPLORE_START_TIGHT) stringResource(R.string.nuvio_c_explore_see_all) else stringResource(R.string.nuvio_c_explore_see_all_n, exploreNumber(n)), onClick = { if (landed) vm.openGrid() }, iconVector = Icons.Default.ViewModule, sidePadding = 18.dp)
                    if (item.tmdbId != null) ExploreRoundButton(stringResource(R.string.nuvio_c_spin_similar), painterResource(R.drawable.nuvio_c_ic_spin_similar)) { if (landed) vm.spinSimilar() }
                }
            }
        }
    }
}

/** MATCHED: small pills of the set filters this title meets (max 4, one line). */
@Composable
private fun ExploreMatchedLine(f: NuvioCExploreFilters, type: NuvioCExploreType, t: NuvioCExploreTitle) {
    val matches = NuvioCExploreRules.matched(f, type, t)
    if (matches.isEmpty()) return
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(stringResource(R.string.nuvio_c_explore_matched), style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp), color = NuvioTheme.colors.TextTertiary, maxLines = 1)
        matches.forEach { m ->
            val label = when (m) {
                is NuvioCExploreRules.Match.Genre -> exploreGenreLabel(m.genre)
                is NuvioCExploreRules.Match.Year -> m.year.toString()
                is NuvioCExploreRules.Match.Rating -> "★ " + String.format(java.util.Locale.US, "%.1f", m.score)
                is NuvioCExploreRules.Match.Language -> exploreLanguageLabel(m.language)
                is NuvioCExploreRules.Match.Origin -> exploreRegionLabel(m.region)
                is NuvioCExploreRules.Match.Filter -> exploreValue(m.id, f, type)
            }
            Text(
                label, style = MaterialTheme.typography.labelMedium, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis,
                modifier = Modifier.widthIn(max = 150.dp).background(Color.White.copy(alpha = 0.12f), RoundedCornerShape(50)).padding(horizontal = 10.dp, vertical = 3.dp)
            )
        }
    }
}

/** Small caps above the logo: a quick pick's own kicker when the genres are exactly it, else the time of day. */
@Composable
private fun exploreKicker(f: NuvioCExploreFilters): String {
    val hour = remember { java.time.LocalTime.now().hour }
    val genres = f.genres.toSet()
    val res = when {
        NuvioCExploreQuickPick.matching(genres, f.genresAll) == NuvioCExploreQuickPick.FEEL_GOOD -> R.string.nuvio_c_roulette_kick_feel_good
        genres == setOf(NuvioCExploreGenre.ROMANCE.key) -> R.string.nuvio_c_roulette_kick_romantic
        genres == setOf(NuvioCExploreGenre.FAMILY.key) -> R.string.nuvio_c_roulette_kick_family
        hour in 5..11 -> R.string.nuvio_c_roulette_kick_morning
        hour in 12..16 -> R.string.nuvio_c_roulette_kick_afternoon
        hour in 17..23 -> R.string.nuvio_c_roulette_kick_tonight
        else -> R.string.nuvio_c_roulette_kick_late
    }
    return stringResource(res)
}
