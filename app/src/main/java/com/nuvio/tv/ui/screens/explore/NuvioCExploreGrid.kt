package com.nuvio.tv.ui.screens.explore

// [fork] Nuvio C round 85 EXPLORE_RESULTS_GRID / EXPLORE_GRID_PILLS: See all (L7, L7b). Header with the count
// ("About 48,000 films match · first 10,000 shown" past TMDB's limit), Shuffle these, Sort, Filters; set filters
// as pills (OK removes one, Undo 6 s); an info line for the focused poster; a 7-wide grid in the Library's poster
// card (bookmark on titles in the library). Pages of 20 load as you scroll; images are decoded at display size.

import com.nuvio.tv.ui.components.nuvioCHeadFade124
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed as gridItemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Tune
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.layout
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import com.nuvio.tv.ui.components.nuvioCGlideItem107
import com.nuvio.tv.ui.components.nuvioCGlideExit107
import com.nuvio.tv.NuvioCFeatures
import com.nuvio.tv.R
import com.nuvio.tv.data.nuvioc.NuvioCExploreFilterId
import com.nuvio.tv.data.nuvioc.NuvioCExploreQuery
import com.nuvio.tv.data.nuvioc.NuvioCExploreTitle
import com.nuvio.tv.domain.model.ContentType
import com.nuvio.tv.domain.model.MetaPreview
import com.nuvio.tv.domain.model.PosterShape
import com.nuvio.tv.ui.components.GridContentCard
import com.nuvio.tv.ui.components.NuvioCHoldDir
import com.nuvio.tv.ui.components.PosterCardStyle
import com.nuvio.tv.ui.components.nuvioCHoldStops
import com.nuvio.tv.ui.screens.detail.requestFocusAfterFrames
import com.nuvio.tv.ui.theme.NuvioTheme
import kotlinx.coroutines.launch

// [fork] round 86 EXPLORE_GRID_BIG: 6 bigger posters a row (was 7 at 112 x 168)
private val COLUMNS = if (NuvioCFeatures.EXPLORE_GRID_BIG) 6 else 7

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
internal fun ExploreGrid(
    ui: NuvioCExploreUi,
    vm: NuvioCExploreViewModel,
    onOpenFilters: () -> Unit,
    onOpen: (NuvioCExploreTitle) -> Unit
) {
    val gridState = rememberLazyGridState()
    val focus = remember { mutableMapOf<Int, FocusRequester>() }
    fun req(i: Int) = focus.getOrPut(i) { FocusRequester() }
    val headerFocus = remember { FocusRequester() }
    var pillFocused by remember { mutableStateOf<NuvioCExploreFilterId?>(null) }
    var posterFocused by remember { mutableStateOf<NuvioCExploreTitle?>(null) }
    // first visit: the first poster; back from details: the same poster
    var placed by remember { mutableStateOf(false) }
    // [fork] round 86b EXPLORE_GRID_BACK_TOP: Back from a poster below the first row goes to the top (grid back at
    // its start, focus on Shuffle these), the same from anywhere; a second Back leaves See all as before.
    var gridHasFocus by remember { mutableStateOf(false) }
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    androidx.activity.compose.BackHandler(enabled = NuvioCFeatures.EXPLORE_GRID_BACK_TOP && gridHasFocus && ui.gridFocus >= COLUMNS) {
        scope.launch {
            runCatching { gridState.scrollToItem(0) }
            headerFocus.requestFocusAfterFrames()
        }
    }
    LaunchedEffect(ui.grid.isNotEmpty()) {
        if (placed || ui.grid.isEmpty()) return@LaunchedEffect
        val i = ui.gridFocus.coerceIn(0, ui.grid.lastIndex)
        runCatching { gridState.scrollToItem(i) }
        req(i).requestFocusAfterFrames()
        placed = true
    }
    LaunchedEffect(ui.grid.isEmpty(), ui.gridLoading) { if (ui.grid.isEmpty() && !ui.gridLoading) headerFocus.requestFocusAfterFrames() }
    val noun = exploreNoun(ui.type)
    Column(Modifier.fillMaxSize().padding(start = com.nuvio.tv.ui.components.nuvioCPageSide105, end = com.nuvio.tv.ui.components.nuvioCPageSide105, top = if (NuvioCFeatures.GRID_HEADER_106) 23.dp else 28.dp)) {
        // header
        var chipIndex by remember { mutableStateOf(0) }
        // [fork] round 106 GRID_HEADER_106: the same header as Library (title and count, pills, then name left and buttons right)
        val same106 = NuvioCFeatures.GRID_HEADER_106 && NuvioCFeatures.EXPLORE_GRID_BIG
        val buttons: @Composable () -> Unit = {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.nuvioCHoldStops { setOfNotNull(NuvioCHoldDir.LEFT.takeIf { chipIndex == 0 }, NuvioCHoldDir.RIGHT.takeIf { chipIndex == 2 }, NuvioCHoldDir.UP.takeIf { !same106 }) }
            ) {
                ExploreToggleChip(
                    stringResource(R.string.nuvio_c_explore_shuffle_these), on = false, onClick = vm::shuffleThese, plain = true,
                    modifier = Modifier.focusRequester(headerFocus).onFocusChanged { if (it.isFocused) chipIndex = 0 }
                )
                ExploreDropdownChip(
                    value = exploreSortLabel(ui.sort),
                    options = NuvioCExploreQuery.Sort.entries.map { s -> ExploreOpt(exploreSortLabel(s), picked = s == ui.sort) { vm.setSort(s); placed = false } },
                    modifier = Modifier.onFocusChanged { if (it.hasFocus) chipIndex = 1 }
                )
                ExploreToggleChip(
                    if (ui.setCount > 0) stringResource(R.string.nuvio_c_explore_filters_n, ui.setCount) else stringResource(R.string.nuvio_c_explore_filters),
                    on = ui.setCount > 0, onClick = onOpenFilters, icon = Icons.Default.Tune, plain = true,
                    modifier = Modifier.onFocusChanged { if (it.isFocused) chipIndex = 2 }
                )
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically, modifier = if (same106) Modifier.height(36.dp) else Modifier) {
            if (!NuvioCFeatures.EXPLORE_START_TIGHT) {
                Icon(Icons.Default.Explore, contentDescription = null, tint = NuvioTheme.colors.TextPrimary, modifier = Modifier.size(26.dp))
                Spacer(Modifier.width(10.dp))
            }
            Text(stringResource(R.string.nuvio_c_explore_title), style = if (same106) MaterialTheme.typography.headlineMedium else MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold, color = NuvioTheme.colors.TextPrimary, modifier = if (NuvioCFeatures.SUBHEADS_131) Modifier.alignByBaseline() else Modifier)
            Spacer(Modifier.width(14.dp))
            val total = ui.gridTotal
            Text(
                when {
                    total > NuvioCExploreQuery.MAX_REACHABLE -> stringResource(R.string.nuvio_c_explore_grid_big, exploreNumber(total), noun, exploreNumber(NuvioCExploreQuery.MAX_REACHABLE))
                    ui.about -> stringResource(R.string.nuvio_c_explore_grid_about, exploreNumber(total), noun)
                    total == 1 -> stringResource(R.string.nuvio_c_explore_grid_count_one, exploreNumber(total), exploreNoun(ui.type, 1))
                    else -> stringResource(R.string.nuvio_c_explore_grid_count, exploreNumber(total), noun)
                },
                style = MaterialTheme.typography.bodyMedium, color = NuvioTheme.colors.TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f).then(if (NuvioCFeatures.SUBHEADS_131) Modifier.alignByBaseline() else Modifier)
            )
            if (!same106) buttons()
        }
        // set filters as pills (OK removes one)
        val ids = ui.filters.setIds(ui.type)
        // [fork] round 86 EXPLORE_INLINE_UNDO: after a pill is removed, Undo is the first pill (focus lands on it)
        val undo = ui.undo?.takeIf { NuvioCFeatures.EXPLORE_INLINE_UNDO && it.where == NuvioCExplorePhase.GRID }
        val undoFocus = remember { FocusRequester() }
        LaunchedEffect(undo?.token) { if (undo != null) undoFocus.requestFocusAfterFrames() }
        if (NuvioCFeatures.EXPLORE_GRID_PILLS && (ids.isNotEmpty() || undo != null)) {
            var pillIndex by remember { mutableStateOf(0) }
            val lastPill = ids.size - (if (undo == null) 1 else 0)
            val shift = if (undo != null) 1 else 0
            // [fork] round 106: Down from a pill goes to the buttons on the right, named because they aren't under it
            val down106 = if (same106) Modifier.focusProperties { down = headerFocus } else Modifier
            LazyRow(
                // [fork] round 86: the row reaches 8 dp into the margin with matching padding, so a focused pill's
                // 1.05 scale isn't clipped at the left edge
                Modifier.offset(x = (-8).dp).fillMaxWidth().padding(top = 10.dp)
                    .nuvioCHoldStops { setOfNotNull(NuvioCHoldDir.LEFT.takeIf { pillIndex == 0 }, NuvioCHoldDir.RIGHT.takeIf { pillIndex == lastPill }) },
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(vertical = 6.dp, horizontal = 8.dp)
            ) {
                if (undo != null) item(key = "undo") {
                    val removed = undo.name?.let { n -> NuvioCExploreFilterId.entries.firstOrNull { it.name == n } }
                    ExploreToggleChip(
                        if (removed != null) stringResource(R.string.nuvio_c_explore_undo_removed, exploreFilterName(removed)) else stringResource(R.string.nuvio_c_explore_undo_clear),
                        on = false, onClick = { vm.undo(); placed = false }, plain = true, icon = Icons.AutoMirrored.Filled.Undo,
                        modifier = down106.focusRequester(undoFocus).onFocusChanged { if (it.isFocused) pillIndex = 0 }
                    )
                }
                itemsIndexed(ids, key = { _, id -> id.name }) { i, id ->
                    val text = exploreFilterName(id) + ": " + exploreValue(id, ui.filters, ui.type)
                    Surface(
                        onClick = { vm.removeFilter(id); placed = false },
                        modifier = down106.height(30.dp).onFocusChanged { if (it.isFocused) { pillFocused = id; pillIndex = i + shift } else if (pillFocused == id) pillFocused = null },
                        shape = ClickableSurfaceDefaults.shape(RoundedCornerShape(50)),
                        scale = ClickableSurfaceDefaults.scale(focusedScale = 1.05f),
                        colors = ClickableSurfaceDefaults.colors(
                            containerColor = Color.White.copy(alpha = 0.12f), contentColor = Color.White,
                            focusedContainerColor = Color.White, focusedContentColor = Color.Black
                        )
                    ) {
                        Row(Modifier.padding(start = 12.dp, end = 8.dp).height(30.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(text, style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.widthIn(max = 260.dp))
                            Spacer(Modifier.width(6.dp))
                            Icon(Icons.Default.Close, contentDescription = null, modifier = Modifier.size(14.dp))
                        }
                    }
                }
            }
        }
        // info line
        val info = when {
            pillFocused != null -> stringResource(R.string.nuvio_c_explore_pill_hint)
            posterFocused != null -> posterFocused?.let { t ->
                listOfNotNull(
                    t.item.name.takeIf { !NuvioCFeatures.EXPLORE_GRID_BIG },
                    t.item.year,
                    t.item.genres.take(2).takeIf { it.isNotEmpty() }?.joinToString(", ") { g -> g.split(' ').joinToString(" ") { w -> w.replaceFirstChar(Char::uppercase) } },
                    t.item.score?.takeIf { it > 0f && !NuvioCFeatures.EXPLORE_GRID_NO_RATING }?.let { "★ " + String.format(java.util.Locale.US, "%.1f", it) }
                ).joinToString("  ·  ")
            }
            else -> null
        }
        if (same106) Row(Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 2.dp), verticalAlignment = Alignment.CenterVertically) {
            com.nuvio.tv.ui.screens.library.NuvioCFocusedTitle106(
                { if (pillFocused != null) info?.let { it to null } else posterFocused?.let { it.item.name to info } },
                Modifier.weight(1f).padding(end = 16.dp)
            )
            buttons()
        } else if (NuvioCFeatures.EXPLORE_GRID_BIG) Row(Modifier.padding(top = 6.dp, bottom = 2.dp), verticalAlignment = Alignment.Bottom) {
            // [fork] round 86: the focused poster's name large, then its details, one line
            val name = posterFocused?.item?.name.takeIf { pillFocused == null }
            if (name != null) Text(name, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = NuvioTheme.colors.TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.widthIn(max = 420.dp).padding(end = 12.dp))
            Text(info ?: " ", style = MaterialTheme.typography.bodyLarge, color = NuvioTheme.colors.TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(bottom = 2.dp))
        } else Text(info ?: " ", style = MaterialTheme.typography.bodyMedium, color = NuvioTheme.colors.TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 8.dp, bottom = 4.dp))
        // the grid
        // [fork] round 106 GRID_HEADER_106: posters fill their column, the same size as the Library's
        val cell106 = (androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp.dp - com.nuvio.tv.ui.components.nuvioCPageSide105 * 2 - 12.dp * (COLUMNS - 1)) / COLUMNS
        val style = remember(cell106) { if (same106) PosterCardStyle(width = cell106, height = cell106 * 1.5f) else if (NuvioCFeatures.EXPLORE_GRID_BIG) PosterCardStyle(width = 126.dp, height = 189.dp) else PosterCardStyle(width = 112.dp, height = 168.dp) }
        when {
            ui.grid.isEmpty() && ui.gridLoading -> Text(stringResource(R.string.nuvio_c_refine_matches_counting), style = MaterialTheme.typography.bodyMedium, color = NuvioTheme.colors.TextTertiary, modifier = Modifier.padding(top = 24.dp))
            ui.grid.isEmpty() && ui.gridError -> Row(Modifier.padding(top = 24.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(stringResource(R.string.nuvio_c_explore_offline), color = NuvioTheme.colors.TextSecondary)
                ExploreToggleChip(stringResource(R.string.nuvio_c_explore_try_again), on = false, onClick = vm::openGrid, plain = true)
            }
            ui.grid.isEmpty() -> Text(stringResource(R.string.nuvio_c_explore_no_match, noun), style = MaterialTheme.typography.bodyMedium, color = NuvioTheme.colors.TextTertiary, modifier = Modifier.padding(top = 24.dp))
            else -> {
                val last = ui.grid.lastIndex
                var focusedIndex by remember { mutableStateOf(0) }
                com.nuvio.tv.ui.components.NuvioCGlideGrid107 { // [fork] round 107 FOCUS_GLIDE_MORE_107
                LazyVerticalGrid(
                    columns = GridCells.Fixed(COLUMNS),
                    state = gridState,
                    // [fork] round 86: reaches 12 dp into the left margin (matching padding) and ends with room below the
                    // last row, so focused posters are never cut at the side or the bottom
                    modifier = (if (same106) Modifier.layout { measurable, constraints ->
                        // 12 dp of room on both sides for the focus ring, the posters themselves on the page's lines
                        val room = 12.dp.roundToPx()
                        val placeable = measurable.measure(constraints.copy(minWidth = constraints.maxWidth + 2 * room, maxWidth = constraints.maxWidth + 2 * room))
                        layout(constraints.maxWidth, placeable.height) { placeable.place(-room, 0) }
                    } else Modifier.offset(x = if (NuvioCFeatures.EXPLORE_GRID_BIG) (-12).dp else 0.dp)).fillMaxSize().nuvioCHeadFade124(gridState)
                        .nuvioCGlideExit107().onFocusChanged { gridHasFocus = it.hasFocus }.nuvioCHoldStops {
                        val col = focusedIndex % COLUMNS
                        setOfNotNull(
                            NuvioCHoldDir.LEFT.takeIf { col == 0 },
                            NuvioCHoldDir.RIGHT.takeIf { col == COLUMNS - 1 || focusedIndex == last },
                            NuvioCHoldDir.UP.takeIf { focusedIndex < COLUMNS },
                            NuvioCHoldDir.DOWN.takeIf { focusedIndex + COLUMNS > last && ui.gridEnd }
                        )
                    },
                    contentPadding = if (same106) PaddingValues(top = 12.dp, bottom = 56.dp, start = 12.dp, end = 12.dp) else if (NuvioCFeatures.EXPLORE_GRID_BIG) PaddingValues(top = 12.dp, bottom = 56.dp, start = 12.dp, end = 8.dp) else PaddingValues(top = 10.dp, bottom = 32.dp, start = 4.dp, end = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(if (same106) 12.dp else if (NuvioCFeatures.EXPLORE_GRID_BIG) 16.dp else 14.dp),
                    verticalArrangement = Arrangement.spacedBy(if (same106) 14.dp else if (NuvioCFeatures.EXPLORE_GRID_BIG) 20.dp else 16.dp)
                ) {
                    gridItemsIndexed(ui.grid, key = { _, t -> t.key }) { i, t ->
                        Box(Modifier.nuvioCGlideItem107()) {
                            val preview = remember(t.key) { t.toPreview() }
                            GridContentCard(
                                item = preview,
                                posterCardStyle = style,
                                showLabel = false,
                                // [fork] round 94 EXPLORE_GRID_MARKERS_94: official markers (watched tick first, else library bookmark)
                                isWatched = NuvioCFeatures.EXPLORE_GRID_MARKERS_94 && t.key in ui.gridWatched,
                                isInLibrary = NuvioCFeatures.EXPLORE_GRID_MARKERS_94 && t.item.ids().any { it in ui.library },
                                focusRequester = req(i),
                                onFocused = {
                                    focusedIndex = i
                                    posterFocused = t
                                    vm.onGridFocused(i)
                                },
                                onClick = { onOpen(t) }
                            )
                            if (!NuvioCFeatures.EXPLORE_GRID_MARKERS_94 && t.item.ids().any { it in ui.library }) Box(
                                Modifier.align(Alignment.TopEnd).padding(6.dp).size(22.dp).background(Color(0xCC141210), CircleShape),
                                contentAlignment = Alignment.Center
                            ) { Icon(Icons.Default.Bookmark, contentDescription = null, tint = NuvioTheme.focusRing.solidColor, modifier = Modifier.size(13.dp)) }
                        }
                    }
                }
                }
            }
        }
    }
}

private fun NuvioCExploreTitle.toPreview(): MetaPreview = MetaPreview(
    id = item.id,
    type = if (item.isShow) ContentType.SERIES else ContentType.MOVIE,
    name = item.name,
    poster = item.poster,
    posterShape = PosterShape.POSTER,
    background = item.background,
    logo = null,
    description = item.description,
    releaseInfo = item.year,
    imdbRating = item.score,
    genres = item.genres
)
