package com.nuvio.tv.ui.screens.activity

// [fork] Nuvio C round 84 ACTIVITY: the Activity page, built from Calendar's List view so it looks and moves the same:
// page margins and title, pill chips with Calendar's tab focus (Back from the list = the chips, Down = the list),
// 62 / 38 list and side card, Calendar's row card (focus ring, FocusBackground, no zoom on this TV), rows and buttons
// scrolled into view with 10 dp clear so rings are never cut, Right from a row = the side card's first button,
// hold OK / Menu = options, one-line text that ends in "…" or scrolls on focus like Calendar's rows.

import com.nuvio.tv.ui.components.nuvioCHeadFade124
import android.view.KeyEvent as AndroidKeyEvent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.tv.material3.Border
import com.nuvio.tv.ui.components.PopupButton134 as Button // [fork] round 134: keeps its width in pop-ups
import androidx.tv.material3.ButtonDefaults
import androidx.tv.material3.Card
import androidx.tv.material3.CardDefaults
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.nuvio.tv.ui.components.nuvioCGlow119
import com.nuvio.tv.NuvioCFeatures
import com.nuvio.tv.R
import com.nuvio.tv.core.calendar.CalendarWatchTarget
import com.nuvio.tv.core.nuvioc.NuvioCActivityDay
import com.nuvio.tv.core.nuvioc.NuvioCActivityEntry
import com.nuvio.tv.core.nuvioc.NuvioCActivityFilter
import com.nuvio.tv.core.nuvioc.NuvioCActivityRemove
import com.nuvio.tv.core.nuvioc.NuvioCActivityRules
import com.nuvio.tv.core.nuvioc.NuvioCActivitySource
import com.nuvio.tv.core.nuvioc.NuvioCActivityWeek
import com.nuvio.tv.data.nuvioc.NuvioCActivityArt
import com.nuvio.tv.ui.components.EmptyScreenState
import com.nuvio.tv.ui.components.LoadingIndicator
import com.nuvio.tv.ui.components.NuvioDialog
import com.nuvio.tv.ui.screens.calendar.CalendarArtImage
import com.nuvio.tv.ui.screens.calendar.CalendarFormats
import com.nuvio.tv.ui.screens.calendar.CalendarLogo
import com.nuvio.tv.ui.screens.calendar.CalendarPanelAction
import com.nuvio.tv.ui.screens.calendar.CalendarPress
import com.nuvio.tv.ui.screens.calendar.LocalV2Appearance
import com.nuvio.tv.ui.screens.calendar.LocalVisualQuality
import com.nuvio.tv.ui.screens.calendar.NuvioCCalendar68
import com.nuvio.tv.ui.screens.calendar.NuvioCCalendarBackToTabs
import com.nuvio.tv.ui.screens.calendar.VisualQualityTier
import com.nuvio.tv.ui.screens.calendar.calendarArtScrim
import com.nuvio.tv.ui.screens.calendar.calendarMetrics
import com.nuvio.tv.ui.screens.calendar.calendarOptionsKeys
import com.nuvio.tv.ui.screens.calendar.nuvioCCalendarContent
import com.nuvio.tv.ui.screens.calendar.nuvioCCalendarTabs
import com.nuvio.tv.ui.screens.calendar.nuvioCFocusRoomInView
import com.nuvio.tv.ui.screens.calendar.nuvioCRightToPanel
import com.nuvio.tv.ui.screens.calendar.nuvioControlSurface
import com.nuvio.tv.ui.screens.calendar.rememberCalendarFormats
import com.nuvio.tv.ui.screens.detail.requestFocusAfterFrames
import com.nuvio.tv.ui.screens.player.LoadingOverlay
import com.nuvio.tv.ui.screens.settings.SettingsPickerOption
import com.nuvio.tv.ui.screens.settings.SettingsSingleChoiceDialog
import com.nuvio.tv.ui.theme.NuvioTheme
import com.nuvio.tv.ui.util.nuvioCListGate
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import java.time.ZoneId
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.launch

private const val TMDB_IMG = "https://image.tmdb.org/t/p/"
private fun tmdbImage(path: String?, size: String): String? = path?.takeIf { it.isNotBlank() }?.let { TMDB_IMG + size + it }

/** What a button press asks the page to do. */
sealed interface NuvioCActivityGo {
    data class Watch(val target: CalendarWatchTarget, val fromStart: Boolean) : NuvioCActivityGo
    data class Open(val id: String, val type: String, val season: Int?, val episode: Int?) : NuvioCActivityGo
}

@Composable
fun NuvioCActivityScreen(
    viewModel: NuvioCActivityViewModel = hiltViewModel(),
    onGo: (NuvioCActivityGo) -> Unit
) {
    val ui by viewModel.ui.collectAsState()
    val art by viewModel.art.collectAsState()
    val focused by viewModel.focused.collectAsState()
    val formats = rememberCalendarFormats()
    val performance = LocalVisualQuality.current.tier == VisualQualityTier.PERFORMANCE
    val scope = rememberCoroutineScope()
    val chipRequester = remember { FocusRequester() }
    val content = remember { FocusRequester() }
    var contentFocused by remember { mutableStateOf(false) }
    var options by remember { mutableStateOf<NuvioCActivityEntry?>(null) }
    var confirm by remember { mutableStateOf<NuvioCActivityEntry?>(null) }
    var picker by remember { mutableStateOf<String?>(null) } // "filter", "show", "month"
    var finding by remember { mutableStateOf<NuvioCActivityEntry?>(null) }
    LaunchedEffect(Unit) { viewModel.onScreenShown() }
    BackHandler(enabled = finding != null) { finding = null }
    NuvioCCalendarBackToTabs(contentFocused, finding != null, chipRequester)

    val go: (NuvioCActivityEntry, Int?, Int?, Boolean) -> Unit = { e, s, ep, fromStart ->
        finding = e
        scope.launch {
            val target = viewModel.watchTarget(e, s, ep)
            if (finding?.key != e.key) return@launch
            finding = null
            onGo(NuvioCActivityGo.Watch(target, fromStart))
        }
    }
    val open: (NuvioCActivityEntry) -> Unit = { e ->
        onGo(NuvioCActivityGo.Open(e.imdb?.takeIf { it.startsWith("tt") } ?: e.tmdb?.let { "tmdb:$it" } ?: e.contentId,
            if (e.isFilm) "movie" else "series", e.season, e.episode))
    }

    Box(Modifier.fillMaxSize().background(NuvioTheme.colors.Background)) {
        Column(
            Modifier.fillMaxSize().padding(start = com.nuvio.tv.ui.components.nuvioCListPageStart, end = com.nuvio.tv.ui.components.nuvioCListPageEnd, top = NuvioTheme.spacing.xl) // round 84b
        ) {
            Box(Modifier.padding(start = com.nuvio.tv.ui.components.nuvioCListHeadingInset)) { // round 84b: heading on the 40 dp line
                ActivityHeader(ui, formats, chipRequester, content, onFilter = { picker = "filter" }, onMonth = { picker = "month" })
            }
            Spacer(Modifier.height(NuvioTheme.spacing.lg))
            Box(Modifier.fillMaxWidth().weight(1f).nuvioCCalendarContent(content) { contentFocused = it }) {
                when (ui.phase) {
                    NuvioCActivityPhase.LOADING -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { LoadingIndicator() }
                    NuvioCActivityPhase.FAILED -> ActivityFailed(onRetry = { viewModel.onScreenShown() }, chipRequester)
                    NuvioCActivityPhase.EMPTY -> {
                        LaunchedEffect(Unit) { chipRequester.requestFocusAfterFrames() }
                        val now = YearMonth.now(ui.zone)
                        EmptyScreenState(
                            title = when {
                                ui.filter != NuvioCActivityFilter.Everything -> stringResource(R.string.nuvio_c_activity_empty_filter)
                                ui.topMonth != now -> stringResource(R.string.nuvio_c_activity_empty_month, formats.month(ui.topMonth))
                                else -> stringResource(R.string.nuvio_c_activity_empty)
                            },
                            subtitle = stringResource(R.string.nuvio_c_activity_empty_sub).takeIf { ui.filter == NuvioCActivityFilter.Everything && ui.topMonth == now },
                            icon = Icons.Default.History,
                            height = 320.dp
                        )
                    }
                    NuvioCActivityPhase.READY -> ActivityListView(
                        viewModel = viewModel, ui = ui, art = art, focused = focused, formats = formats, performance = performance,
                        onOpen = open, onOptions = { if (NuvioCFeatures.ACTIVITY_REMOVE) options = it else open(it) },
                        onWatch = go
                    )
                }
            }
        }
        finding?.let { e ->
            LoadingOverlay(
                visible = true,
                backdropUrl = tmdbImage(art[e.key]?.backdrop, "w780") ?: e.backdrop,
                logoUrl = e.logo,
                title = e.title,
                message = stringResource(R.string.nuvio_c_activity_finding),
                modifier = Modifier.fillMaxSize()
            )
        }
    }

    options?.let { e ->
        ActivityOptionsDialog(
            entry = e,
            onDismiss = { options = null },
            onOpen = { options = null; open(e) },
            onPlayAgain = { options = null; go(e, e.season, e.episode, true) },
            onHide = { options = null; viewModel.hide(e) },
            onRemove = { options = null; confirm = e }
        )
    }
    confirm?.let { e ->
        val code = entryCode(e)
        val doneText = stringResource(R.string.nuvio_c_activity_removed, code)
        val failText = stringResource(R.string.nuvio_c_activity_remove_failed, code)
        ActivityRemoveDialog(
            entry = e,
            onePlay = viewModel.removePlan(e) == NuvioCActivityRemove.ONLY_THIS_TRAKT_PLAY,
            onDismiss = { confirm = null },
            onConfirm = { confirm = null; viewModel.remove(e, doneText, failText) }
        )
    }
    when (picker) {
        "filter" -> {
            val opts = listOf(
                "all" to stringResource(R.string.nuvio_c_activity_filter_everything),
                "eps" to stringResource(R.string.nuvio_c_activity_filter_episodes),
                "films" to stringResource(R.string.nuvio_c_activity_filter_films),
                "open" to stringResource(R.string.nuvio_c_activity_filter_unfinished),
                "show" to stringResource(R.string.nuvio_c_activity_filter_one_show)
            )
            SettingsSingleChoiceDialog(
                title = stringResource(R.string.nuvio_c_activity_filter_title),
                options = opts.map { SettingsPickerOption(value = it.first, title = it.second) },
                selectedValue = filterKey(ui.filter),
                onOptionSelected = { k ->
                    picker = null
                    when (k) {
                        "all" -> viewModel.setFilter(NuvioCActivityFilter.Everything)
                        "eps" -> viewModel.setFilter(NuvioCActivityFilter.Episodes)
                        "films" -> viewModel.setFilter(NuvioCActivityFilter.Films)
                        "open" -> viewModel.setFilter(NuvioCActivityFilter.NotFinished)
                        "show" -> picker = "show"
                    }
                },
                onDismiss = { picker = null }
            )
        }
        "show" -> SettingsSingleChoiceDialog(
            title = stringResource(R.string.nuvio_c_activity_pick_show),
            options = ui.titles.map { SettingsPickerOption(value = it.first, title = it.second) },
            selectedValue = (ui.filter as? NuvioCActivityFilter.OneShow)?.titleKey ?: "",
            onOptionSelected = { k ->
                picker = null
                val name = ui.titles.firstOrNull { it.first == k }?.second ?: k
                viewModel.setFilter(NuvioCActivityFilter.OneShow(k, name))
            },
            onDismiss = { picker = null },
            maxHeight = 400.dp
        )
        "month" -> SettingsSingleChoiceDialog(
            title = stringResource(R.string.nuvio_c_activity_month_title),
            options = ui.months.map { SettingsPickerOption(value = it.toString(), title = formats.month(it)) },
            selectedValue = ui.topMonth.toString(),
            onOptionSelected = { k -> picker = null; runCatching { YearMonth.parse(k) }.getOrNull()?.let(viewModel::jumpTo) },
            onDismiss = { picker = null },
            maxHeight = 400.dp
        )
    }
}

private fun filterKey(f: NuvioCActivityFilter): String = when (f) {
    NuvioCActivityFilter.Everything -> "all"
    NuvioCActivityFilter.Episodes -> "eps"
    NuvioCActivityFilter.Films -> "films"
    NuvioCActivityFilter.NotFinished -> "open"
    is NuvioCActivityFilter.OneShow -> "show"
}

@Composable
private fun weekLine(w: NuvioCActivityWeek): String {
    if (w.episodes == 0 && w.films == 0) return stringResource(R.string.nuvio_c_activity_week_none)
    val eps = pluralStringResource(R.plurals.nuvio_c_activity_episodes, w.episodes, w.episodes)
    val films = pluralStringResource(R.plurals.nuvio_c_activity_films, w.films, w.films)
    val what = when {
        w.films == 0 -> eps
        w.episodes == 0 -> films
        else -> stringResource(R.string.nuvio_c_activity_and, eps, films)
    }
    return stringResource(R.string.nuvio_c_activity_week, what, NuvioCActivityRules.duration(w.minutes))
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun ActivityHeader(
    ui: NuvioCActivityUi,
    formats: CalendarFormats,
    chipRequester: FocusRequester,
    content: FocusRequester,
    onFilter: () -> Unit,
    onMonth: () -> Unit
) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.nuvio_c_activity),
                style = MaterialTheme.typography.headlineMedium,
                color = NuvioTheme.colors.TextPrimary,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = com.nuvio.tv.ui.components.nuvioCPageTitleSpacing107 // [fork] round 107
            )
            Text(
                text = if (ui.offline) stringResource(R.string.nuvio_c_activity_offline) else weekLine(ui.week),
                style = MaterialTheme.typography.bodySmall,
                color = NuvioTheme.colors.TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        val filterText = when (val f = ui.filter) {
            NuvioCActivityFilter.Everything -> stringResource(R.string.nuvio_c_activity_filter_everything)
            NuvioCActivityFilter.Episodes -> stringResource(R.string.nuvio_c_activity_filter_episodes)
            NuvioCActivityFilter.Films -> stringResource(R.string.nuvio_c_activity_filter_films)
            NuvioCActivityFilter.NotFinished -> stringResource(R.string.nuvio_c_activity_filter_unfinished)
            is NuvioCActivityFilter.OneShow -> f.name
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(NuvioTheme.spacing.md),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.nuvioCCalendarTabs(chipRequester, content)
        ) {
            ActivityChip(filterText, Modifier.focusRequester(chipRequester), onFilter)
            ActivityChip(formats.month(ui.topMonth), Modifier, onMonth)
        }
    }
}

/** Calendar's view-mode pill, unselected look (Calendar's tab focus ring, FocusBackground, 1.1 zoom). */
@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun ActivityChip(text: String, modifier: Modifier, onClick: () -> Unit) {
    val pill = RoundedCornerShape(NuvioTheme.radii.full)
    Button(
        onClick = onClick,
        shape = ButtonDefaults.shape(pill),
        scale = ButtonDefaults.scale(focusedScale = 1.1f),
        modifier = modifier.nuvioControlSurface(RoundedCornerShape(NuvioTheme.radii.md)).widthIn(max = 260.dp), // a long show name ends in "…"
        colors = ButtonDefaults.colors(
            containerColor = NuvioTheme.colors.BackgroundCard,
            contentColor = NuvioTheme.colors.TextPrimary,
            focusedContainerColor = NuvioTheme.colors.FocusBackground,
            focusedContentColor = NuvioTheme.colors.TextPrimary
        ),
        border = ButtonDefaults.border(focusedBorder = Border(NuvioTheme.focusRing.border(NuvioTheme.spacing.xxs), shape = pill))
    ) {
        Text(text + "  ▾", maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun ActivityFailed(onRetry: () -> Unit, chipRequester: FocusRequester) {
    val retry = remember { FocusRequester() }
    LaunchedEffect(Unit) { retry.requestFocusAfterFrames() }
    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Text(stringResource(R.string.nuvio_c_activity_failed), style = MaterialTheme.typography.titleMedium, color = NuvioTheme.colors.TextPrimary)
        Spacer(Modifier.height(NuvioTheme.spacing.md))
        Box(Modifier.nuvioCFocusRoomInView()) {
            CalendarPanelAction(stringResource(R.string.nuvio_c_activity_try_again), null, true, retry, onRetry)
        }
    }
}

@Composable
private fun ActivityListView(
    viewModel: NuvioCActivityViewModel,
    ui: NuvioCActivityUi,
    art: Map<String, NuvioCActivityArt?>,
    focused: NuvioCActivityEntry?,
    formats: CalendarFormats,
    performance: Boolean,
    onOpen: (NuvioCActivityEntry) -> Unit,
    onOptions: (NuvioCActivityEntry) -> Unit,
    onWatch: (NuvioCActivityEntry, Int?, Int?, Boolean) -> Unit
) {
    val listState = rememberLazyListState()
    val target = remember { FocusRequester() }
    val panelButtons = remember { FocusRequester() }
    val undoRequester = remember { FocusRequester() }
    var targetKey by remember { mutableStateOf<String?>(null) }
    var placedFor by remember { mutableStateOf<YearMonth?>(null) }
    var placedFilter by remember { mutableStateOf<NuvioCActivityFilter?>(null) } // round 84c
    val items = ui.items

    var undoShown by remember { mutableStateOf(false) }
    // Where focus lands: the row left last time, else the newest row. Again after a month jump, a filter change or Undo.
    LaunchedEffect(items, ui.topMonth, ui.filter, ui.undo) {
        if (ui.undo != null) { undoShown = true; return@LaunchedEffect } // the Undo pill has focus meanwhile
        val wanted = viewModel.lastFocusedKey?.takeIf { k -> items.any { it.key == k } }
            ?: items.firstOrNull { it is NuvioCActivityItem.Row }?.key ?: return@LaunchedEffect
        if (placedFor == ui.topMonth && targetKey == wanted && !undoShown) return@LaunchedEffect
        // round 84c ACTIVITY_SMOOTH_84C: like Calendar, focus is placed once; a rebuild (art, runtimes, an older month)
        // while you scroll no longer pulls focus back onto the row or scrolls. Only a month jump, a filter change,
        // Undo / Hide or the focused row vanishing (Remove) place it again.
        val focusedStillThere = viewModel.lastFocusedKey?.let { k -> items.any { it.key == k } } ?: true
        if (NuvioCFeatures.ACTIVITY_SMOOTH_84C && placedFor == ui.topMonth && placedFilter == ui.filter && !undoShown && targetKey != null && focusedStillThere) return@LaunchedEffect
        undoShown = false
        val index = items.indexOfFirst { it.key == wanted }
        withFrameNanos { }
        if (listState.layoutInfo.visibleItemsInfo.none { it.index == index }) listState.scrollToItem((index - 1).coerceAtLeast(0))
        targetKey = wanted
        placedFor = ui.topMonth
        placedFilter = ui.filter
        target.requestFocusAfterFrames(1)
    }
    // Older months load as the list nears its end.
    LaunchedEffect(listState, items.size) {
        // round 84b ACTIVITY_PREFETCH_84B: asked well before the end, so the next month is there before you reach it
        val ahead = if (NuvioCFeatures.ACTIVITY_PREFETCH_84B) NuvioCActivityRules.OLDER_AHEAD_84B else 6
        snapshotFlow { (listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0) >= items.size - ahead }
            .distinctUntilChanged()
            .collect { near -> if (near) viewModel.loadOlder() }
    }
    // round 84b: the art (and its stills) of the rows just below the screen is fetched before they scroll in
    if (NuvioCFeatures.ACTIVITY_PREFETCH_84B) LaunchedEffect(listState, items) {
        snapshotFlow { listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0 }
            .distinctUntilChanged()
            .collect { last ->
                items.subList((last + 1).coerceAtMost(items.size), (last + 1 + NuvioCActivityRules.ART_AHEAD_84B).coerceAtMost(items.size))
                    .forEach { if (it is NuvioCActivityItem.Row) viewModel.requestArt(it.entry, prefetch = true) }
            }
    }
    LaunchedEffect(ui.undo) { if (ui.undo != null) undoRequester.requestFocusAfterFrames() }

    Row(Modifier.fillMaxSize()) {
        Column(Modifier.weight(0.62f).fillMaxHeight()) {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxWidth().weight(1f).nuvioCHeadFade124(listState).focusRestorer().nuvioCListGate(),
                contentPadding = PaddingValues(start = NuvioTheme.spacing.sm, end = NuvioTheme.spacing.sm, top = NuvioTheme.spacing.sm, bottom = NuvioTheme.spacing.xxxl),
                verticalArrangement = Arrangement.spacedBy(NuvioTheme.spacing.xs)
            ) {
                items(items, key = { it.key }, contentType = { if (it is NuvioCActivityItem.Day) 0 else 1 }) { item ->
                    when (item) {
                        is NuvioCActivityItem.Day -> ActivityDayHeading(item.day, ui.today, formats)
                        is NuvioCActivityItem.Row -> {
                            LaunchedEffect(item.key) { viewModel.requestArt(item.entry) }
                            ActivityRow(
                                entry = item.entry,
                                art = art[item.key],
                                zone = ui.zone,
                                formats = formats,
                                performance = performance,
                                focusRequester = if (item.key == targetKey) target else null,
                                panelRequester = panelButtons,
                                onFocused = viewModel::onRowFocused,
                                onOpen = onOpen,
                                onOptions = onOptions
                            )
                        }
                    }
                }
                if (ui.loadingOlder) item(key = "older") {
                    Text(
                        text = stringResource(R.string.nuvio_c_activity_older),
                        style = MaterialTheme.typography.bodySmall,
                        color = NuvioTheme.colors.TextTertiary,
                        modifier = Modifier.padding(start = NuvioTheme.spacing.xs, top = NuvioTheme.spacing.sm)
                    )
                }
            }
            ActivityNotice(ui, undoRequester, onUndo = { viewModel.undoHide() }, onLeave = { viewModel.dismissUndo() })
        }
        Spacer(Modifier.width(NuvioTheme.spacing.xl))
        val logos by viewModel.logos.collectAsState()
        ActivitySideCard(
            entry = focused,
            art = focused?.let { art[it.key] },
            logo = focused?.let { f -> logos[f.key] },
            next = focused?.let { viewModel.nextOf(it) },
            today = ui.today,
            zone = ui.zone,
            formats = formats,
            performance = performance,
            onWatch = onWatch,
            onOpen = onOpen,
            buttonsRequester = panelButtons,
            modifier = Modifier.weight(0.38f).fillMaxHeight().padding(bottom = NuvioTheme.spacing.xxl)
        )
    }
}

/** The Undo pill for 6 s after Hide, or the line after Remove; same pill as the side card's buttons. */
@Composable
private fun ActivityNotice(ui: NuvioCActivityUi, undoRequester: FocusRequester, onUndo: () -> Unit, onLeave: () -> Unit) {
    val undo = ui.undo
    val text = when {
        undo != null -> stringResource(R.string.nuvio_c_activity_hidden)
        ui.message != null -> ui.message
        else -> return
    }
    Row(
        Modifier.fillMaxWidth().padding(start = NuvioTheme.spacing.sm, top = NuvioTheme.spacing.xs, bottom = NuvioTheme.spacing.md),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(NuvioTheme.spacing.md)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = NuvioTheme.colors.TextSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false)
        )
        if (undo != null) {
            Box(
                Modifier.onPreviewKeyEvent { ev ->
                    val n = ev.nativeKeyEvent
                    val leave = n.keyCode == AndroidKeyEvent.KEYCODE_DPAD_UP || n.keyCode == AndroidKeyEvent.KEYCODE_BACK
                    if (leave && n.action == AndroidKeyEvent.ACTION_UP) onLeave()
                    leave
                }
            ) {
                CalendarPanelAction(stringResource(R.string.nuvio_c_activity_undo), null, true, undoRequester, onUndo)
            }
        }
    }
}

@Composable
private fun ActivityDayHeading(day: NuvioCActivityDay, today: LocalDate, formats: CalendarFormats) {
    val (main, hint) = when (day.date) {
        today -> stringResource(R.string.nuvio_c_activity_today) to formats.shortDate(day.date)
        today.minusDays(1) -> stringResource(R.string.nuvio_c_activity_yesterday) to formats.shortDate(day.date)
        else -> (if (day.date.year != today.year) formats.yearDate(day.date) else formats.longDate(day.date)) to null
    }
    val total = if (NuvioCFeatures.ACTIVITY_LIST_84B) {
        // round 84b: "1 film, 2 episodes · 3h 23m" instead of "3 · 3h 23m"
        val (films, eps) = NuvioCActivityRules.dayKinds(day)
        val parts = listOfNotNull(
            pluralStringResource(R.plurals.nuvio_c_activity_films, films, films).takeIf { films > 0 },
            pluralStringResource(R.plurals.nuvio_c_activity_episodes, eps, eps).takeIf { eps > 0 }
        )
        stringResource(R.string.nuvio_c_activity_day_total, parts.joinToString(", "), NuvioCActivityRules.duration(day.minutes))
    } else stringResource(
        R.string.nuvio_c_activity_day_total,
        day.count.toString(),
        NuvioCActivityRules.duration(day.minutes)
    )
    Row(
        modifier = Modifier.fillMaxWidth().padding(start = NuvioTheme.spacing.xs, end = NuvioTheme.spacing.sm, top = NuvioTheme.spacing.md, bottom = NuvioTheme.spacing.xxs),
        horizontalArrangement = Arrangement.spacedBy(NuvioTheme.spacing.sm)
    ) {
        Text(main, modifier = Modifier.alignByBaseline(), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = NuvioTheme.colors.TextPrimary, maxLines = 1)
        hint?.let {
            Text(it, modifier = Modifier.alignByBaseline(), style = MaterialTheme.typography.bodySmall, color = NuvioTheme.colors.TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Spacer(Modifier.weight(1f))
        Text(total, modifier = Modifier.alignByBaseline(), style = MaterialTheme.typography.bodySmall, color = NuvioTheme.colors.TextSecondary, maxLines = 1)
    }
}

private fun localTime(ms: Long, zone: ZoneId): LocalTime = Instant.ofEpochMilli(ms).atZone(zone).toLocalTime()

@Composable
private fun entryCode(e: NuvioCActivityEntry): String =
    if (!e.isFilm && e.season != null && e.episode != null) stringResource(R.string.calendar_episode_code, e.season, e.episode) else e.title

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun ActivityRow(
    entry: NuvioCActivityEntry,
    art: NuvioCActivityArt?,
    zone: ZoneId,
    formats: CalendarFormats,
    performance: Boolean,
    focusRequester: FocusRequester?,
    panelRequester: FocusRequester,
    onFocused: (NuvioCActivityEntry) -> Unit,
    onOpen: (NuvioCActivityEntry) -> Unit,
    onOptions: (NuvioCActivityEntry) -> Unit
) {
    val v2 = LocalV2Appearance.current != null
    val metrics = calendarMetrics()
    val shape = RoundedCornerShape(if (v2) NuvioTheme.radii.md else NuvioTheme.radii.sm)
    var focused by remember { mutableStateOf(false) }
    val press = remember { CalendarPress() }
    Card(
        onClick = { press.click { onOpen(entry) } },
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = metrics.rowHeight)
            .then(if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier)
            .onFocusChanged {
                focused = it.isFocused
                if (it.isFocused) onFocused(entry)
            }
            .calendarOptionsKeys(press) { onOptions(entry) }
            .nuvioCRightToPanel(panelRequester)
            .nuvioCFocusRoomInView()
            .nuvioCGlow119(focused, shape), // [fork] round 119
        shape = CardDefaults.shape(shape),
        colors = CardDefaults.colors(containerColor = Color.Transparent, focusedContainerColor = NuvioTheme.colors.FocusBackground),
        border = CardDefaults.border(border = Border.None, focusedBorder = Border(NuvioTheme.focusRing.border(NuvioTheme.spacing.xxs), shape = shape)),
        scale = CardDefaults.scale(focusedScale = if (v2 || performance) 1f else 1.02f)
    ) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = metrics.rowHeight).padding(horizontal = NuvioTheme.spacing.sm, vertical = NuvioTheme.spacing.xxs),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // times on the left: finish time, then "from" the start when this TV played it
            Column(Modifier.width(if (NuvioCFeatures.ACTIVITY_LIST_84B) TIME_COLUMN_84B else TIME_COLUMN)) {
                Text(formats.time(localTime(entry.atMs, zone)), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = NuvioTheme.colors.TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                entry.startMs?.let {
                    Text(stringResource(R.string.nuvio_c_activity_from, formats.time(localTime(it, zone))), style = MaterialTheme.typography.bodySmall, color = NuvioTheme.colors.TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            Spacer(Modifier.width(NuvioTheme.spacing.sm))
            ActivityThumb(entry, art, Modifier.size(metrics.posterWidth, metrics.posterHeight))
            Spacer(Modifier.width(NuvioTheme.spacing.md))
            Column(Modifier.weight(1f)) {
                val code = if (!entry.isFilm && entry.season != null && entry.episode != null) stringResource(R.string.calendar_episode_code, entry.season, entry.episode) else null
                val line = when {
                    !entry.isFilm -> entry.episodeTitle ?: art?.episodeTitle
                    !entry.finished && entry.positionMs != null -> stringResource(R.string.nuvio_c_activity_film_stopped, NuvioCActivityRules.duration((entry.positionMs / 60_000L).toInt()))
                    else -> listOfNotNull(stringResource(R.string.nuvio_c_activity_film), art?.year).joinToString(" · ")
                }
                com.nuvio.tv.ui.components.NuvioCTurnMarqueeLead(
                    top = entry.title.ifBlank { stringResource(R.string.calendar_unknown_title) },
                    topStyle = MaterialTheme.typography.titleMedium,
                    topColor = NuvioTheme.colors.TextPrimary,
                    topWeight = FontWeight.SemiBold,
                    bottom = line?.ifBlank { null },
                    bottomStyle = MaterialTheme.typography.bodySmall,
                    bottomColor = NuvioTheme.colors.TextSecondary,
                    focused = focused,
                    bottomLead = code?.let { c -> {
                        Text(text = c, style = MaterialTheme.typography.labelMedium, color = NuvioTheme.colors.Secondary, maxLines = 1, softWrap = false)
                        Spacer(Modifier.width(NuvioTheme.spacing.sm))
                    } }
                )
            }
            // runtime, or % watched in the accent for an unfinished play
            val right = if (!entry.finished) stringResource(R.string.nuvio_c_activity_percent, ((entry.progress ?: 0f) * 100).toInt())
                else (art?.runtimeMin ?: entry.runtimeMin)?.let { NuvioCActivityRules.duration(it) }
            Box(Modifier.width(RIGHT_COLUMN).padding(start = NuvioTheme.spacing.sm), contentAlignment = Alignment.CenterEnd) {
                right?.let {
                    Text(it, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold,
                        color = if (entry.finished) NuvioTheme.colors.TextSecondary else NuvioTheme.colors.Secondary,
                        textAlign = TextAlign.End, maxLines = 1)
                }
            }
        }
    }
}

private val TIME_COLUMN = 76.dp
private val TIME_COLUMN_84B = 104.dp // round 84b: "from 10:24 PM" fits on one line
private val RIGHT_COLUMN = 64.dp

/** 16:9 still (w300), else the show's backdrop, else the poster; an unfinished play gets Calendar-style progress on it. */
@Composable
private fun ActivityThumb(entry: NuvioCActivityEntry, art: NuvioCActivityArt?, modifier: Modifier) {
    Box(modifier.clip(RoundedCornerShape(NuvioTheme.spacing.xs))) {
        CalendarArtImage(
            url = tmdbImage(art?.still, "w300"),
            alternate = tmdbImage(art?.backdrop, "w300") ?: entry.backdrop,
            fallback = entry.poster,
            modifier = Modifier.fillMaxSize()
        )
        entry.progress?.let { p ->
            Box(Modifier.align(Alignment.BottomStart).fillMaxWidth().height(3.dp).background(Color.Black.copy(alpha = 0.55f)))
            Box(Modifier.align(Alignment.BottomStart).fillMaxWidth(p.coerceIn(0.02f, 1f)).height(3.dp).background(NuvioTheme.colors.Secondary))
        }
    }
}

@Composable
private fun ActivitySideCard(
    entry: NuvioCActivityEntry?,
    art: NuvioCActivityArt?,
    logo: String?,
    next: Pair<Int, Int>?,
    today: LocalDate,
    zone: ZoneId,
    formats: CalendarFormats,
    performance: Boolean,
    onWatch: (NuvioCActivityEntry, Int?, Int?, Boolean) -> Unit,
    onOpen: (NuvioCActivityEntry) -> Unit,
    buttonsRequester: FocusRequester,
    modifier: Modifier
) {
    val e = entry ?: return
    if (NuvioCFeatures.ACTIVITY_CARD_84B) {
        ActivitySideCard84b(e, art, logo, next, today, zone, formats, performance, onWatch, onOpen, buttonsRequester, modifier)
        return
    }
    val shape = RoundedCornerShape(NuvioTheme.radii.md)
    val scroll = remember(e.key) { ScrollState(0) }
    Box(modifier.clip(shape).background(NuvioTheme.colors.BackgroundCard)) {
        Column(Modifier.fillMaxSize().verticalScroll(scroll)) {
            Box(Modifier.fillMaxWidth().height(calendarMetrics().panelArtHeight)) {
                CalendarArtImage(
                    url = tmdbImage(art?.still, "w780"),
                    alternate = tmdbImage(art?.backdrop, "w780") ?: e.backdrop,
                    fallback = e.poster,
                    alignment = Alignment.TopCenter,
                    modifier = Modifier.fillMaxSize()
                )
                Box(Modifier.fillMaxSize().background(calendarArtScrim()))
                CalendarLogo(
                    logo = e.logo, name = e.title, height = 36.dp, maxWidth = 220.dp,
                    textStyle = MaterialTheme.typography.headlineSmall,
                    modifier = Modifier.align(Alignment.BottomStart).padding(NuvioTheme.spacing.md)
                )
                e.progress?.let { p ->
                    Box(Modifier.align(Alignment.BottomStart).fillMaxWidth().height(3.dp).background(Color.Black.copy(alpha = 0.55f)))
                    Box(Modifier.align(Alignment.BottomStart).fillMaxWidth(p.coerceIn(0.02f, 1f)).height(3.dp).background(NuvioTheme.colors.Secondary))
                }
            }
            Column(
                Modifier.fillMaxWidth().padding(NuvioTheme.spacing.sidePanel.inner),
                verticalArrangement = Arrangement.spacedBy(NuvioCCalendar68.lineGap)
            ) {
                val date = Instant.ofEpochMilli(e.atMs).atZone(zone).toLocalDate()
                val day = when (date) {
                    today -> stringResource(R.string.nuvio_c_activity_today)
                    today.minusDays(1) -> stringResource(R.string.nuvio_c_activity_yesterday)
                    else -> if (date.year != today.year) formats.yearDate(date) else formats.longDate(date)
                }
                val time = formats.time(localTime(e.atMs, zone))
                Text(
                    text = stringResource(if (e.finished) R.string.nuvio_c_activity_watched_when else R.string.nuvio_c_activity_stopped_when, day, time).uppercase(),
                    style = MaterialTheme.typography.labelLarge.copy(fontSize = NuvioCCalendar68.whenSize),
                    color = NuvioTheme.colors.Secondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val code = if (!e.isFilm && e.season != null && e.episode != null) stringResource(R.string.calendar_episode_code, e.season, e.episode) else null
                val epTitle = e.episodeTitle ?: art?.episodeTitle
                val title = when {
                    code != null && epTitle != null -> stringResource(R.string.calendar_line_join, code, epTitle)
                    code != null -> code
                    else -> e.title
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge.copy(fontSize = NuvioCCalendar68.titleSize, fontWeight = FontWeight.SemiBold),
                    color = NuvioTheme.colors.TextPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                val where = when {
                    e.startMs != null -> stringResource(R.string.nuvio_c_activity_played_range, formats.time(localTime(e.startMs, zone)), time)
                    e.source == NuvioCActivitySource.TRAKT -> stringResource(R.string.nuvio_c_activity_from_trakt)
                    e.source == NuvioCActivitySource.TRACKER -> stringResource(R.string.nuvio_c_activity_from_tracker)
                    e.source == NuvioCActivitySource.NUVIO -> stringResource(R.string.nuvio_c_activity_from_nuvio)
                    else -> null
                }
                // round 84c ACTIVITY_INFO_SPLIT_84C: a play on this TV gets its own "From 5:35 PM on this TV" line below
                val split = NuvioCFeatures.ACTIVITY_INFO_SPLIT_84C && e.startMs != null
                val meta = listOfNotNull(
                    e.title.takeIf { !e.isFilm },
                    art?.year.takeIf { e.isFilm },
                    (art?.runtimeMin ?: e.runtimeMin)?.let { NuvioCActivityRules.duration(it) },
                    where.takeIf { !split }
                )
                if (meta.isNotEmpty()) {
                    Text(
                        text = meta.joinToString(" · "),
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = NuvioCCalendar68.metaSize),
                        color = NuvioTheme.colors.TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                art?.synopsis?.let {
                    Text(
                        text = it,
                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = NuvioCCalendar68.synopsisSize),
                        color = NuvioTheme.colors.TextSecondary,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.height(NuvioCCalendar68.aboveButtons - NuvioCCalendar68.lineGap))
                Box(Modifier.nuvioCFocusRoomInView()) {
                    Row(horizontalArrangement = Arrangement.spacedBy(NuvioTheme.spacing.sm), verticalAlignment = Alignment.CenterVertically) {
                        when {
                            !e.finished -> CalendarPanelAction(
                                stringResource(R.string.nuvio_c_activity_resume, NuvioCActivityRules.duration(((e.positionMs ?: 0L) / 60_000L).toInt())),
                                Icons.Default.PlayArrow, performance, buttonsRequester
                            ) { onWatch(e, e.season, e.episode, false) }
                            next != null -> CalendarPanelAction(
                                stringResource(R.string.nuvio_c_activity_next, stringResource(R.string.calendar_episode_code, next.first, next.second)),
                                Icons.Default.PlayArrow, performance, buttonsRequester
                            ) { onWatch(e, next.first, next.second, false) }
                            else -> CalendarPanelAction(
                                stringResource(R.string.nuvio_c_activity_play_again), Icons.Default.PlayArrow, performance, buttonsRequester
                            ) { onWatch(e, e.season, e.episode, true) }
                        }
                        CalendarPanelAction(
                            stringResource(if (e.isFilm) R.string.nuvio_c_activity_open_film else R.string.nuvio_c_activity_open_show),
                            null, performance
                        ) { onOpen(e) }
                    }
                }
            }
        }
    }
}

/**
 * Round 84b ACTIVITY_CARD_84B side card: clearlogo from the meta add-on, chosen once per row like Calendar's
 * (waits up to 300 ms, then the logo or the name; round 93: a logo that arrives later fades in over the name), the when line with a
 * short date, no repeated film name, and the buttons pinned to the bottom with the synopsis filling what's left
 * (it ends in "…" at the last line that fits).
 */
@Composable
private fun ActivitySideCard84b(
    e: NuvioCActivityEntry,
    art: NuvioCActivityArt?,
    logo: String?,
    next: Pair<Int, Int>?,
    today: LocalDate,
    zone: ZoneId,
    formats: CalendarFormats,
    performance: Boolean,
    onWatch: (NuvioCActivityEntry, Int?, Int?, Boolean) -> Unit,
    onOpen: (NuvioCActivityEntry) -> Unit,
    buttonsRequester: FocusRequester,
    modifier: Modifier
) {
    val shape = RoundedCornerShape(NuvioTheme.radii.md)
    Box(modifier.clip(shape).background(NuvioTheme.colors.BackgroundCard)) {
        Column(Modifier.fillMaxSize()) {
            Box(Modifier.fillMaxWidth().height(calendarMetrics().panelArtHeight)) {
                CalendarArtImage(
                    url = tmdbImage(art?.still, "w780"),
                    alternate = tmdbImage(art?.backdrop, "w780") ?: e.backdrop,
                    fallback = e.poster,
                    alignment = Alignment.TopCenter,
                    modifier = Modifier.fillMaxSize()
                )
                Box(Modifier.fillMaxSize().background(calendarArtScrim()))
                val latest by rememberUpdatedState(logo)
                var picked by remember(e.key) { mutableStateOf<String?>(null) }
                var decided by remember(e.key) { mutableStateOf(false) }
                LaunchedEffect(e.key) {
                    withTimeoutOrNull(NuvioCActivityRules.LOGO_WAIT_MS_84B) { snapshotFlow { latest }.first { it != null } }
                    picked = latest?.takeIf { it.isNotBlank() } ?: e.logo
                    decided = true
                    // round 93: a clearlogo that lands after the wait replaces the text title (fades in below)
                    if (NuvioCFeatures.ACTIVITY_LATE_LOGO_93 && picked.isNullOrBlank()) {
                        snapshotFlow { latest }.first { !it.isNullOrBlank() }?.let { picked = it }
                    }
                }
                if (decided) {
                    if (NuvioCFeatures.ACTIVITY_LATE_LOGO_93) {
                        androidx.compose.animation.Crossfade(
                            targetState = picked,
                            animationSpec = androidx.compose.animation.core.tween(220),
                            modifier = Modifier.align(Alignment.BottomStart).padding(NuvioTheme.spacing.md),
                            label = "activityLateLogo"
                        ) { shown ->
                            CalendarLogo(
                                logo = shown, name = e.title, height = 36.dp, maxWidth = 220.dp,
                                textStyle = MaterialTheme.typography.headlineSmall
                            )
                        }
                    } else {
                        CalendarLogo(
                            logo = picked, name = e.title, height = 36.dp, maxWidth = 220.dp,
                            textStyle = MaterialTheme.typography.headlineSmall,
                            modifier = Modifier.align(Alignment.BottomStart).padding(NuvioTheme.spacing.md)
                        )
                    }
                }
                e.progress?.let { p ->
                    Box(Modifier.align(Alignment.BottomStart).fillMaxWidth().height(3.dp).background(Color.Black.copy(alpha = 0.55f)))
                    Box(Modifier.align(Alignment.BottomStart).fillMaxWidth(p.coerceIn(0.02f, 1f)).height(3.dp).background(NuvioTheme.colors.Secondary))
                }
            }
            Column(
                Modifier.fillMaxWidth().weight(1f).padding(NuvioTheme.spacing.sidePanel.inner),
                verticalArrangement = Arrangement.spacedBy(NuvioCCalendar68.lineGap)
            ) {
                val date = Instant.ofEpochMilli(e.atMs).atZone(zone).toLocalDate()
                val day = when (date) {
                    today -> stringResource(R.string.nuvio_c_activity_today)
                    today.minusDays(1) -> stringResource(R.string.nuvio_c_activity_yesterday)
                    else -> if (date.year != today.year) formats.yearDate(date) else formats.shortDate(date)
                }
                val time = formats.time(localTime(e.atMs, zone))
                Text(
                    text = stringResource(if (e.finished) R.string.nuvio_c_activity_watched_when else R.string.nuvio_c_activity_stopped_when, day, time).uppercase(),
                    style = MaterialTheme.typography.labelLarge.copy(fontSize = NuvioCCalendar68.whenSize),
                    color = NuvioTheme.colors.Secondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                // episodes: "S1 E2 · Her and Him"; films: the logo (or name) above already says it
                if (!e.isFilm) {
                    val code = if (e.season != null && e.episode != null) stringResource(R.string.calendar_episode_code, e.season, e.episode) else null
                    val epTitle = e.episodeTitle ?: art?.episodeTitle
                    val title = when {
                        code != null && epTitle != null -> stringResource(R.string.calendar_line_join, code, epTitle)
                        code != null -> code
                        else -> epTitle
                    }
                    title?.let {
                        Text(
                            text = it,
                            style = MaterialTheme.typography.titleLarge.copy(fontSize = NuvioCCalendar68.titleSize, fontWeight = FontWeight.SemiBold),
                            color = NuvioTheme.colors.TextPrimary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                val where = when {
                    e.startMs != null -> stringResource(R.string.nuvio_c_activity_played_range, formats.time(localTime(e.startMs, zone)), time)
                    e.source == NuvioCActivitySource.TRAKT -> stringResource(R.string.nuvio_c_activity_from_trakt)
                    e.source == NuvioCActivitySource.TRACKER -> stringResource(R.string.nuvio_c_activity_from_tracker)
                    e.source == NuvioCActivitySource.NUVIO -> stringResource(R.string.nuvio_c_activity_from_nuvio)
                    else -> null
                }
                // round 84c ACTIVITY_INFO_SPLIT_84C: a play on this TV gets its own "From 5:35 PM on this TV" line below
                val split = NuvioCFeatures.ACTIVITY_INFO_SPLIT_84C && e.startMs != null
                val meta = listOfNotNull(
                    e.title.takeIf { !e.isFilm },
                    art?.year.takeIf { e.isFilm },
                    (art?.runtimeMin ?: e.runtimeMin)?.let { NuvioCActivityRules.duration(it) },
                    where.takeIf { !split }
                )
                if (meta.isNotEmpty()) {
                    Text(
                        text = meta.joinToString(" · "),
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = NuvioCCalendar68.metaSize),
                        color = NuvioTheme.colors.TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (split) {
                    Text(
                        text = stringResource(R.string.nuvio_c_activity_played_from, formats.time(localTime(e.startMs ?: e.atMs, zone))),
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = NuvioCCalendar68.metaSize),
                        color = NuvioTheme.colors.TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                // the synopsis takes every line between the text above and the buttons
                val synopsis = art?.synopsis
                if (synopsis != null) {
                    Text(
                        text = synopsis,
                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = NuvioCCalendar68.synopsisSize),
                        color = NuvioTheme.colors.TextSecondary,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f).fillMaxWidth()
                    )
                } else {
                    Spacer(Modifier.weight(1f))
                }
                Spacer(Modifier.height(NuvioCCalendar68.aboveButtons - NuvioCCalendar68.lineGap))
                Row(horizontalArrangement = Arrangement.spacedBy(NuvioTheme.spacing.sm), verticalAlignment = Alignment.CenterVertically) {
                    when {
                        !e.finished -> CalendarPanelAction(
                            stringResource(R.string.nuvio_c_activity_resume, NuvioCActivityRules.duration(((e.positionMs ?: 0L) / 60_000L).toInt())),
                            Icons.Default.PlayArrow, performance, buttonsRequester
                        ) { onWatch(e, e.season, e.episode, false) }
                        next != null -> CalendarPanelAction(
                            stringResource(R.string.nuvio_c_activity_next, stringResource(R.string.calendar_episode_code, next.first, next.second)),
                            Icons.Default.PlayArrow, performance, buttonsRequester
                        ) { onWatch(e, next.first, next.second, false) }
                        else -> CalendarPanelAction(
                            stringResource(R.string.nuvio_c_activity_play_again), Icons.Default.PlayArrow, performance, buttonsRequester
                        ) { onWatch(e, e.season, e.episode, true) }
                    }
                    CalendarPanelAction(
                        stringResource(if (e.isFilm) R.string.nuvio_c_activity_open_film else R.string.nuvio_c_activity_open_show),
                        null, performance
                    ) { onOpen(e) }
                }
            }
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun ActivityOptionsDialog(
    entry: NuvioCActivityEntry,
    onDismiss: () -> Unit,
    onOpen: () -> Unit,
    onPlayAgain: () -> Unit,
    onHide: () -> Unit,
    onRemove: () -> Unit
) {
    val first = remember { FocusRequester() }
    LaunchedEffect(Unit) { first.requestFocusAfterFrames() }
    val action: @Composable (String, () -> Unit, FocusRequester?) -> Unit = { label, onClick, requester ->
        Button(
            onClick = onClick,
            modifier = Modifier.fillMaxWidth().then(if (requester != null) Modifier.focusRequester(requester) else Modifier),
            colors = ButtonDefaults.colors(containerColor = NuvioTheme.colors.BackgroundCard, contentColor = NuvioTheme.colors.TextPrimary)
        ) { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) }
    }
    NuvioDialog(
        onDismiss = onDismiss,
        title = listOfNotNull(entry.title, entryCode(entry).takeIf { !entry.isFilm }).joinToString(" · "),
        subtitle = stringResource(R.string.nuvio_c_activity_options_sub)
    ) {
        action(stringResource(if (entry.isFilm) R.string.nuvio_c_activity_open_film else R.string.nuvio_c_activity_open_show), onOpen, null)
        action(stringResource(R.string.nuvio_c_activity_play_again), onPlayAgain, null)
        action(stringResource(R.string.nuvio_c_activity_hide), onHide, first) // the safe choice has focus
        action(stringResource(R.string.nuvio_c_activity_remove), onRemove, null)
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun ActivityRemoveDialog(entry: NuvioCActivityEntry, onePlay: Boolean, onDismiss: () -> Unit, onConfirm: () -> Unit) {
    val cancel = remember { FocusRequester() }
    LaunchedEffect(Unit) { cancel.requestFocusAfterFrames() }
    val code = entryCode(entry)
    NuvioDialog(
        onDismiss = onDismiss,
        title = stringResource(R.string.nuvio_c_activity_remove_title),
        subtitle = stringResource(if (onePlay) R.string.nuvio_c_activity_remove_one_play else R.string.nuvio_c_activity_remove_everywhere, code)
    ) {
        Button(
            onClick = onDismiss,
            modifier = Modifier.fillMaxWidth().focusRequester(cancel),
            colors = ButtonDefaults.colors(containerColor = NuvioTheme.colors.BackgroundCard, contentColor = NuvioTheme.colors.TextPrimary)
        ) { Text(stringResource(R.string.nuvio_c_activity_cancel)) }
        Button(
            onClick = onConfirm,
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.colors(containerColor = NuvioTheme.colors.BackgroundCard, contentColor = NuvioTheme.colors.TextPrimary)
        ) { Text(stringResource(R.string.nuvio_c_activity_remove_confirm)) }
    }
}
