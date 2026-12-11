package com.nuvio.tv.ui.screens.shuffle

// [fork] Nuvio C round 37 `roulette_chips` + `roulette_refine`: Roulette's chips say what they do.
//  - On / off choices (Unwatched) read as a toggle: a tick and the accent colour when on, plain when off.
//  - Choices with several values (type and mood on the result screen, every Refine row) open a dropdown
//    built like official's Library pickers, with focus landing on the current value.
//  - Refine opens the app's standard dialog (NuvioDialog); changes apply when it closes, one roll at most.

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MenuDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Card
import androidx.tv.material3.CardDefaults
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import com.nuvio.tv.R
import com.nuvio.tv.data.nuvioc.NuvioCRouletteAcclaim
import com.nuvio.tv.data.nuvioc.NuvioCRouletteDecade
import com.nuvio.tv.data.nuvioc.NuvioCRouletteLength
import com.nuvio.tv.data.nuvioc.NuvioCRoulettePool
import com.nuvio.tv.data.nuvioc.NuvioCRouletteRefine
import com.nuvio.tv.data.nuvioc.NuvioCRouletteRegion
import com.nuvio.tv.data.nuvioc.NuvioCShuffleKind
import com.nuvio.tv.ui.components.NuvioDialog
import com.nuvio.tv.ui.screens.detail.requestFocusAfterFrames
import com.nuvio.tv.ui.theme.NuvioTheme
import kotlinx.coroutines.delay

internal data class RouletteOption<T>(val label: String, val value: T, val header: String? = null) // [fork] round 77: header = a section title drawn above this option

private val CHIP_HEIGHT = 32.dp

/** A chip that is on or off. On: tick + accent; off: plain. Focus is white either way, the tick stays. */
@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
internal fun RouletteToggleChip(label: String, on: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier, leadingTune: Boolean = false, offLikeDropdown: Boolean = false) {
    Surface(
        onClick = onClick,
        modifier = modifier.height(CHIP_HEIGHT),
        shape = ClickableSurfaceDefaults.shape(RoundedCornerShape(50)),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1.05f),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = if (on) NuvioTheme.colors.Secondary else Color.White.copy(alpha = if (offLikeDropdown) 0.16f else 0.07f), // [fork] round 69: Refine off = dropdown pills
            contentColor = if (on) NuvioTheme.colors.OnSecondary else if (offLikeDropdown) Color.White else NuvioTheme.colors.TextSecondary,
            focusedContainerColor = Color.White,
            focusedContentColor = Color.Black
        )
    ) {
        Row(Modifier.fillMaxHeight().padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            when {
                leadingTune -> { Icon(Icons.Default.Tune, contentDescription = null, modifier = Modifier.size(16.dp)); Spacer(Modifier.width(6.dp)) }
                on -> { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp)); Spacer(Modifier.width(6.dp)) }
            }
            Text(text = label, style = MaterialTheme.typography.labelLarge, maxLines = 1)
        }
    }
}

/** A chip showing the current value with a chevron; OK opens the list (Library-picker focus handling). */
@OptIn(ExperimentalTvMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
internal fun <T> RouletteDropdownChip(
    value: String,
    options: List<RouletteOption<T>>,
    selected: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    highlight: Boolean = false // [fork] round 77: accent fill when the chip holds a choice (Tonight)
) {
    var expanded by remember { mutableStateOf(false) }
    Box(modifier) {
        Surface(
            onClick = { expanded = true },
            modifier = Modifier.height(CHIP_HEIGHT),
            shape = ClickableSurfaceDefaults.shape(RoundedCornerShape(50)),
            scale = ClickableSurfaceDefaults.scale(focusedScale = 1.05f),
            colors = ClickableSurfaceDefaults.colors(
                containerColor = if (highlight) NuvioTheme.focusRing.solidColor else Color.White.copy(alpha = 0.16f),
                contentColor = if (highlight) Color(0xFF141210) else Color.White,
                focusedContainerColor = Color.White,
                focusedContentColor = Color.Black
            )
        ) {
            Row(Modifier.fillMaxHeight().padding(start = 12.dp, end = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(text = value, style = MaterialTheme.typography.labelLarge, maxLines = 1)
                Spacer(Modifier.width(2.dp))
                Icon(Icons.Default.KeyboardArrowDown, contentDescription = null, modifier = Modifier.size(18.dp))
            }
        }
        RouletteMenu(expanded = expanded, options = options, selected = selected, minWidth = 180.dp,
            onDismiss = { expanded = false }, onSelect = { expanded = false; onSelect(it) })
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun <T> RouletteMenu(
    expanded: Boolean,
    options: List<RouletteOption<T>>,
    selected: T,
    minWidth: androidx.compose.ui.unit.Dp,
    onDismiss: () -> Unit,
    onSelect: (T) -> Unit,
    picked: Set<T>? = null // [fork] round 77 REFINE_V77: several picks (ticks), the list stays open
) {
    val selectedRequester = remember { FocusRequester() }
    val bring = remember { BringIntoViewRequester() }
    fun isPicked(v: T) = if (picked != null) v in picked else v == selected
    // multi: focus starts on the first pick (else the first option); it doesn't follow later ticks
    val focusTarget = remember(expanded) { if (picked != null) options.indexOfFirst { it.value in picked }.takeIf { it >= 0 } ?: 0 else options.indexOfFirst { it.value == selected } }
    var focusedIndex by remember(expanded) { mutableStateOf(focusTarget) }
    LaunchedEffect(expanded) {
        if (!expanded) return@LaunchedEffect
        var ok = selectedRequester.requestFocusAfterFrames(frames = 3)
        var attempt = 0
        while (!ok && attempt < 6) {
            delay(32)
            ok = runCatching { selectedRequester.requestFocus() }.getOrDefault(false)
            attempt++
        }
        if (ok) runCatching { bring.bringIntoView() }
        delay(48)
        if (runCatching { selectedRequester.requestFocus() }.getOrDefault(false)) runCatching { bring.bringIntoView() }
    }
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismiss,
        modifier = Modifier.widthIn(min = minWidth).heightIn(max = 340.dp),
        shape = RoundedCornerShape(14.dp),
        containerColor = NuvioTheme.colors.BackgroundCard,
        tonalElevation = NuvioTheme.spacing.none,
        shadowElevation = NuvioTheme.spacing.sm,
        border = BorderStroke(NuvioTheme.spacing.hairline, NuvioTheme.colors.Border)
    ) {
        options.forEachIndexed { index, option ->
            if (option.header != null) { // [fork] round 77: section title (not focusable)
                Text(
                    text = option.header.uppercase(),
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.Bold, letterSpacing = androidx.compose.ui.unit.TextUnit(1f, androidx.compose.ui.unit.TextUnitType.Sp)),
                    color = NuvioTheme.colors.TextTertiary,
                    modifier = Modifier.padding(start = 18.dp, end = 18.dp, top = 8.dp, bottom = 2.dp)
                )
            }
            val isSelected = isPicked(option.value)
            val isFocused = index == focusedIndex
            val textColor = if (isFocused) NuvioTheme.colors.OnSecondary else NuvioTheme.colors.TextPrimary
            DropdownMenuItem(
                modifier = Modifier
                    .then(if (index == focusTarget) Modifier.focusRequester(selectedRequester).bringIntoViewRequester(bring) else Modifier)
                    .padding(horizontal = 6.dp, vertical = NuvioTheme.spacing.xxs)
                    .background(
                        color = when {
                            isFocused -> NuvioTheme.colors.Secondary
                            isSelected -> NuvioTheme.colors.FocusBackground
                            else -> Color.Transparent
                        },
                        shape = RoundedCornerShape(10.dp)
                    )
                    .onFocusChanged { if (it.isFocused || it.hasFocus) focusedIndex = index else if (focusedIndex == index) focusedIndex = -1 },
                text = { Text(text = option.label, color = textColor, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                trailingIcon = if (isSelected) ({ Icon(Icons.Default.Check, contentDescription = null, tint = textColor, modifier = Modifier.size(18.dp)) }) else null,
                onClick = { onSelect(option.value) },
                colors = MenuDefaults.itemColors(textColor = textColor)
            )
        }
    }
}

// ---- Refine ---------------------------------------------------------------------------------------------

@Composable
internal fun RouletteRefineChip(refine: NuvioCRouletteRefine, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val n = refine.active
    RouletteToggleChip(
        label = if (n > 0) stringResource(R.string.nuvio_c_refine_chip_count, n) else stringResource(R.string.nuvio_c_refine_chip),
        on = n > 0,
        onClick = onClick,
        modifier = modifier,
        leadingTune = true,
        offLikeDropdown = com.nuvio.tv.NuvioCFeatures.ROULETTE_V69
    )
}

/** The Refine dialog. Changes are kept locally and handed back once, when it closes. */
@Composable
internal fun RouletteRefineDialog(
    kind: NuvioCShuffleKind,
    initial: NuvioCRouletteRefine,
    /** [fork] round 40 roulette_popularity: titles per popularity level for the current filters (shown with an Origin set). */
    popularityCounts: Map<NuvioCRoulettePool, Int> = emptyMap(),
    /** [fork] round 40: open with focus on the Popularity row (from the empty-spin message). */
    focusPopularity: Boolean = false,
    /** [fork] round 77 REFINE_V77: titles matching these choices, for the live count by Done (null = unknown). */
    countFor: (suspend (NuvioCRouletteRefine) -> Int?)? = null,
    onClose: (NuvioCRouletteRefine) -> Unit
) {
    var refine by remember { mutableStateOf(initial) }
    val v77 = com.nuvio.tv.NuvioCFeatures.REFINE_V77 && kind != NuvioCShuffleKind.EPISODES // [fork] round 77
    var matchCount by remember { mutableStateOf<Int?>(null) }
    var counting by remember { mutableStateOf(false) }
    if (v77 && countFor != null) LaunchedEffect(refine) {
        counting = true
        delay(350)
        matchCount = runCatching { countFor(refine) }.getOrNull()
        counting = false
    }
    val episodes = kind == NuvioCShuffleKind.EPISODES
    val filtersOn = com.nuvio.tv.NuvioCFeatures.ROULETTE_REFINE
    val firstRow = remember { FocusRequester() }
    val popularityRow = remember { FocusRequester() } // [fork] round 40
    LaunchedEffect(Unit) {
        if (focusPopularity && com.nuvio.tv.NuvioCFeatures.ROULETTE_POPULARITY && com.nuvio.tv.NuvioCFeatures.ROULETTE_POOL_SIZE && !episodes) popularityRow.requestFocusAfterFrames()
        else firstRow.requestFocusAfterFrames()
    }
    NuvioDialog(
        onDismiss = { onClose(refine) },
        title = stringResource(R.string.nuvio_c_refine_title),
        subtitle = stringResource(if (episodes) R.string.nuvio_c_refine_sub_episodes else R.string.nuvio_c_refine_sub),
        width = 540.dp,
        contentSpacing = 10.dp
    ) {
        // [fork] round 39: the rows scroll (focus brings each into view) and Clear all / Done stay in place.
        Column(
            Modifier.weight(1f, fill = false).verticalScroll(androidx.compose.foundation.rememberScrollState()).padding(vertical = 2.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
        if (filtersOn && v77) { // [fork] round 77 REFINE_V77: several picks per row, Language and Leave out
            RefineMultiRow77(
                label = stringResource(R.string.nuvio_c_refine_decade),
                anyOption = RouletteOption(decadeLabel(NuvioCRouletteDecade.ANY), null),
                options = NuvioCRouletteDecade.entries.filter { it != NuvioCRouletteDecade.ANY }.map { RouletteOption(decadeLabel(it), it) },
                picked = refine.decadePicks,
                onPicked = { refine = refine.withPicks(decades = it) },
                modifier = Modifier.focusRequester(firstRow)
            )
            val regionsHeader = stringResource(R.string.nuvio_c_refine_regions)
            val countriesHeader = stringResource(R.string.nuvio_c_refine_countries)
            val regionOptions = NuvioCRouletteRegion.entries.filter { it != NuvioCRouletteRegion.ANY }
                .sortedBy { if (it.isCountry) 1 else 0 }
            RefineMultiRow77(
                label = stringResource(R.string.nuvio_c_refine_origin),
                anyOption = RouletteOption(regionLabel(NuvioCRouletteRegion.ANY), null),
                options = regionOptions.mapIndexed { i, r ->
                    val header = when {
                        i == 0 -> regionsHeader
                        r.isCountry && !regionOptions[i - 1].isCountry -> countriesHeader
                        else -> null
                    }
                    RouletteOption(regionLabel(r), r, header)
                },
                picked = refine.regionPicks,
                onPicked = { refine = refine.withPicks(regions = it) }
            )
            RefineMultiRow77(
                label = stringResource(R.string.nuvio_c_refine_language),
                anyOption = RouletteOption(stringResource(R.string.nuvio_c_refine_any_language), null),
                options = com.nuvio.tv.data.nuvioc.NuvioCRouletteLanguage.entries.map { RouletteOption(languageLabel(it), it) },
                picked = refine.languages,
                onPicked = { refine = refine.withPicks(languages = it) },
                badgeNew = !com.nuvio.tv.NuvioCFeatures.REFINE_NO_NEW_80 // [fork] round 80
            )
            RefineMultiRow77(
                label = stringResource(R.string.nuvio_c_refine_leave_out),
                anyOption = RouletteOption(stringResource(R.string.nuvio_c_refine_nothing_left_out), null),
                options = com.nuvio.tv.data.nuvioc.NuvioCRouletteLeaveOut.entries
                    .filter { if (kind == NuvioCShuffleKind.MOVIES) it.movieGenre != null else if (kind == NuvioCShuffleKind.SHOWS) it.tvGenre != null else true }
                    .map { RouletteOption(leaveOutLabel(it), it) },
                picked = refine.leaveOut,
                onPicked = { refine = refine.withPicks(leaveOut = it) },
                badgeNew = !com.nuvio.tv.NuvioCFeatures.REFINE_NO_NEW_80 // [fork] round 80
            )
            RefineMultiRow77(
                label = stringResource(R.string.nuvio_c_refine_length),
                anyOption = RouletteOption(lengthLabel(NuvioCRouletteLength.ANY, kind), null),
                options = NuvioCRouletteLength.entries.filter { it != NuvioCRouletteLength.ANY }.map { RouletteOption(lengthLabel(it, kind), it) },
                picked = refine.lengthPicks,
                onPicked = { refine = refine.withPicks(lengths = it) }
            )
            RefineMultiRow77(
                label = stringResource(R.string.nuvio_c_refine_acclaim),
                anyOption = RouletteOption(acclaimLabel(NuvioCRouletteAcclaim.ANY), null),
                options = NuvioCRouletteAcclaim.entries.filter { it != NuvioCRouletteAcclaim.ANY }.map { RouletteOption(acclaimLabel(it), it) },
                picked = refine.acclaimPicks,
                onPicked = { refine = refine.withPicks(acclaims = it) }
            )
            if (com.nuvio.tv.NuvioCFeatures.ROULETTE_REFINE_MORE) {
                RefineMultiRow77(
                    label = stringResource(R.string.nuvio_c_refine_theme),
                    anyOption = RouletteOption(themeLabel(com.nuvio.tv.data.nuvioc.NuvioCRouletteTheme.ANY), null),
                    options = com.nuvio.tv.data.nuvioc.NuvioCRouletteTheme.entries.filter { it != com.nuvio.tv.data.nuvioc.NuvioCRouletteTheme.ANY }.map { RouletteOption(themeLabel(it), it) },
                    picked = refine.themePicks,
                    onPicked = { refine = refine.withPicks(themes = it) }
                )
                if (kind == NuvioCShuffleKind.MOVIES) RefineRow(
                    label = stringResource(R.string.nuvio_c_refine_audience),
                    options = com.nuvio.tv.data.nuvioc.NuvioCRouletteAudience.entries.map { RouletteOption(audienceLabel(it), it) },
                    selected = refine.audience,
                    onSelect = { refine = refine.copy(audience = it) }
                )
                if (kind == NuvioCShuffleKind.SHOWS) RefineRow(
                    label = stringResource(R.string.nuvio_c_refine_status),
                    options = com.nuvio.tv.data.nuvioc.NuvioCRouletteStatus.entries.map { RouletteOption(statusLabel(it), it) },
                    selected = refine.status,
                    onSelect = { refine = refine.copy(status = it) }
                )
            }
        } else if (filtersOn) {
            RefineRow(
                label = stringResource(R.string.nuvio_c_refine_decade),
                options = NuvioCRouletteDecade.entries.map { RouletteOption(decadeLabel(it), it) },
                selected = refine.decade,
                onSelect = { refine = refine.copy(decade = it) },
                modifier = Modifier.focusRequester(firstRow)
            )
            if (!episodes) RefineRow(
                label = stringResource(R.string.nuvio_c_refine_region),
                options = NuvioCRouletteRegion.entries.map { RouletteOption(regionLabel(it), it) },
                selected = refine.region,
                onSelect = { refine = refine.copy(region = it) }
            )
            RefineRow(
                label = stringResource(R.string.nuvio_c_refine_length),
                options = NuvioCRouletteLength.entries.map { RouletteOption(lengthLabel(it, kind), it) },
                selected = refine.length,
                onSelect = { refine = refine.copy(length = it) }
            )
            if (!episodes) RefineRow(
                label = stringResource(R.string.nuvio_c_refine_acclaim),
                options = NuvioCRouletteAcclaim.entries.map { RouletteOption(acclaimLabel(it), it) },
                selected = refine.acclaim,
                onSelect = { refine = refine.copy(acclaim = it) }
            )
            if (com.nuvio.tv.NuvioCFeatures.ROULETTE_REFINE_MORE && !episodes) { // [fork] round 39
                RefineRow(
                    label = stringResource(R.string.nuvio_c_refine_theme),
                    options = com.nuvio.tv.data.nuvioc.NuvioCRouletteTheme.entries.map { RouletteOption(themeLabel(it), it) },
                    selected = refine.theme,
                    onSelect = { refine = refine.copy(theme = it) }
                )
                if (kind == NuvioCShuffleKind.MOVIES) RefineRow(
                    label = stringResource(R.string.nuvio_c_refine_audience),
                    options = com.nuvio.tv.data.nuvioc.NuvioCRouletteAudience.entries.map { RouletteOption(audienceLabel(it), it) },
                    selected = refine.audience,
                    onSelect = { refine = refine.copy(audience = it) }
                )
                if (kind == NuvioCShuffleKind.SHOWS) RefineRow(
                    label = stringResource(R.string.nuvio_c_refine_status),
                    options = com.nuvio.tv.data.nuvioc.NuvioCRouletteStatus.entries.map { RouletteOption(statusLabel(it), it) },
                    selected = refine.status,
                    onSelect = { refine = refine.copy(status = it) }
                )
            }
        }
        if (com.nuvio.tv.NuvioCFeatures.ROULETTE_POOL_SIZE && !episodes) {
            if (filtersOn) Box(Modifier.fillMaxWidth().padding(vertical = 4.dp).height(1.dp).background(NuvioTheme.colors.Border))
            val pop = com.nuvio.tv.NuvioCFeatures.ROULETTE_POPULARITY
            // [fork] round 40 roulette_popularity: counts show only once the Origin is set and they've loaded
            val showCounts = pop && refine.regionPicks.isNotEmpty() && popularityCounts.isNotEmpty() && refine.copy(pool = initial.pool) == initial
            RefineRow(
                label = stringResource(if (pop) R.string.nuvio_c_refine_popularity else R.string.nuvio_c_refine_pool),
                hint = stringResource(
                    when (refine.pool) {
                        NuvioCRoulettePool.CURATED -> R.string.nuvio_c_refine_pool_curated_hint
                        NuvioCRoulettePool.WIDE -> R.string.nuvio_c_refine_pool_wide_hint
                        NuvioCRoulettePool.DEEP -> R.string.nuvio_c_refine_pool_deep_hint
                        NuvioCRoulettePool.CUTS -> R.string.nuvio_c_refine_pool_cuts_hint
                    }
                ),
                options = NuvioCRoulettePool.entries.filter { pop || it != NuvioCRoulettePool.CUTS }.map {
                    val label = poolLabel(it)
                    RouletteOption(if (showCounts) "$label · ${popularityCounts[it] ?: 0}" else label, it)
                },
                selected = refine.pool,
                onSelect = { refine = refine.copy(pool = it) },
                modifier = (if (!filtersOn) Modifier.focusRequester(firstRow) else Modifier).focusRequester(popularityRow)
            )
        }
        } // [fork] round 39 scroll column
        Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.End), verticalAlignment = Alignment.CenterVertically) {
            if (v77 && countFor != null) { // [fork] round 77: live match count
                val n = matchCount
                Text(
                    text = when {
                        counting && n == null -> stringResource(R.string.nuvio_c_refine_matches_counting)
                        n == null -> ""
                        n == 0 -> stringResource(R.string.nuvio_c_refine_matches_none)
                        else -> stringResource(R.string.nuvio_c_refine_matches, java.text.NumberFormat.getIntegerInstance().format(n))
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = NuvioTheme.colors.TextTertiary,
                    maxLines = 1,
                    modifier = Modifier.weight(1f)
                )
            }
            RefineButton(stringResource(if (com.nuvio.tv.NuvioCFeatures.ROULETTE_REFINE_MORE) R.string.nuvio_c_refine_clear_all else R.string.nuvio_c_refine_reset)) { refine = refine.cleared() } // [fork] round 77: Clear all keeps Popularity and Tonight
            RefineButton(stringResource(R.string.nuvio_c_refine_done), primary = true) { onClose(refine) }
        }
    }
}

/** One Refine row: label left, value right. OK opens the list; Left / Right step through the values. */
@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun <T> RefineRow(
    label: String,
    options: List<RouletteOption<T>>,
    selected: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    hint: String? = null
) {
    var expanded by remember { mutableStateOf(false) }
    var focused by remember { mutableStateOf(false) }
    var size by remember { mutableStateOf(IntSize.Zero) }
    val index = options.indexOfFirst { it.value == selected }.coerceAtLeast(0)
    val shape = RoundedCornerShape(14.dp)
    Box {
        Card(
            onClick = { expanded = true },
            modifier = modifier
                .fillMaxWidth()
                .onSizeChanged { size = it }
                .onFocusChanged { focused = it.isFocused }
                .onPreviewKeyEvent { e ->
                    val n = e.nativeKeyEvent
                    if (n.action != android.view.KeyEvent.ACTION_DOWN) return@onPreviewKeyEvent false
                    when (n.keyCode) {
                        android.view.KeyEvent.KEYCODE_DPAD_LEFT -> { onSelect(options[(index - 1).mod(options.size)].value); true }
                        android.view.KeyEvent.KEYCODE_DPAD_RIGHT -> { onSelect(options[(index + 1).mod(options.size)].value); true }
                        else -> false
                    }
                },
            shape = CardDefaults.shape(shape),
            colors = CardDefaults.colors(containerColor = NuvioTheme.colors.BackgroundCard, focusedContainerColor = NuvioTheme.colors.FocusBackground),
            border = CardDefaults.border(
                border = androidx.tv.material3.Border(BorderStroke(NuvioTheme.spacing.hairline, NuvioTheme.colors.Border), shape = shape),
                focusedBorder = androidx.tv.material3.Border(NuvioTheme.focusRing.border(NuvioTheme.spacing.xxs), shape = shape)
            ),
            scale = CardDefaults.scale(focusedScale = 1.0f, pressedScale = 1.0f)
        ) {
            Row(Modifier.fillMaxWidth().heightIn(min = 52.dp).padding(horizontal = 16.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(label, style = MaterialTheme.typography.titleSmall, color = NuvioTheme.colors.TextPrimary, maxLines = 1)
                    if (hint != null) Text(hint, style = MaterialTheme.typography.bodySmall, color = NuvioTheme.colors.TextTertiary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Spacer(Modifier.width(12.dp))
                val isDefault = index == 0
                Text(
                    text = options[index].label,
                    style = MaterialTheme.typography.titleSmall,
                    color = if (isDefault) NuvioTheme.colors.TextSecondary else NuvioTheme.colors.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.widthIn(max = 240.dp)
                )
                Icon(Icons.Default.KeyboardArrowDown, contentDescription = null, tint = if (focused) NuvioTheme.colors.FocusRing else NuvioTheme.colors.TextSecondary, modifier = Modifier.padding(start = 4.dp).size(20.dp))
            }
        }
        RouletteMenu(
            expanded = expanded, options = options, selected = selected,
            minWidth = with(LocalDensity.current) { size.width.toDp() },
            onDismiss = { expanded = false }, onSelect = { expanded = false; onSelect(it) }
        )
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun RefineButton(label: String, primary: Boolean = false, onClick: () -> Unit) {
    androidx.tv.material3.Button(
        onClick = onClick,
        colors = androidx.tv.material3.ButtonDefaults.colors(
            containerColor = if (primary) Color.White.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.1f),
            contentColor = Color.White,
            focusedContainerColor = Color.White,
            focusedContentColor = Color.Black
        )
    ) { Text(label) }
}

/**
 * [fork] round 40 roulette_empty: the message after an empty spin. It says what happened in plain terms and offers one
 * way forward, Open Refine (focus on Popularity when a lower level has titles). Back closes it.
 */
@Composable
internal fun RouletteEmptyDialog(
    empty: NuvioCRouletteEmpty,
    pool: NuvioCRoulettePool,
    onRefine: (focusPopularity: Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val button = remember { FocusRequester() }
    LaunchedEffect(Unit) { button.requestFocusAfterFrames() }
    val deeper = empty.deeper
    val title: String
    val body: String
    when {
        empty.current > 0 -> {
            title = stringResource(R.string.nuvio_c_empty_seen_title)
            body = stringResource(R.string.nuvio_c_empty_seen_body)
        }
        deeper != null -> {
            title = stringResource(R.string.nuvio_c_empty_pop_title)
            body = stringResource(R.string.nuvio_c_empty_pop_body, poolLabel(pool), poolLabel(deeper), empty.deeperCount)
        }
        else -> {
            title = stringResource(R.string.nuvio_c_empty_none_title)
            body = stringResource(R.string.nuvio_c_empty_none_body)
        }
    }
    NuvioDialog(onDismiss = onDismiss, title = title, subtitle = body, width = 480.dp, contentSpacing = 10.dp) {
        Row(Modifier.fillMaxWidth().padding(top = 6.dp), horizontalArrangement = Arrangement.End) {
            Box(Modifier.focusRequester(button)) {
                RefineButton(stringResource(R.string.nuvio_c_empty_open_refine), primary = true) { onRefine(deeper != null && empty.current == 0) }
            }
        }
    }
}

// ---- labels ---------------------------------------------------------------------------------------------

@Composable
internal fun decadeLabel(d: NuvioCRouletteDecade): String = when (d) {
    NuvioCRouletteDecade.ANY -> stringResource(R.string.nuvio_c_refine_any_decade)
    NuvioCRouletteDecade.EARLIER -> stringResource(R.string.nuvio_c_refine_before_1960)
    else -> d.key
}

@Composable
internal fun regionLabel(r: NuvioCRouletteRegion): String = stringResource(
    when (r) {
        NuvioCRouletteRegion.ANY -> R.string.nuvio_c_refine_anywhere
        NuvioCRouletteRegion.AFRICA -> R.string.nuvio_c_region_africa
        NuvioCRouletteRegion.EUROPE -> R.string.nuvio_c_region_europe
        NuvioCRouletteRegion.NORDIC -> R.string.nuvio_c_region_nordic
        NuvioCRouletteRegion.EAST_ASIA -> R.string.nuvio_c_region_east_asia
        NuvioCRouletteRegion.SOUTH_ASIA -> R.string.nuvio_c_region_south_asia
        NuvioCRouletteRegion.MIDDLE_EAST -> R.string.nuvio_c_region_middle_east
        NuvioCRouletteRegion.LATIN_AMERICA -> R.string.nuvio_c_region_latin_america
        NuvioCRouletteRegion.NORTH_AMERICA -> R.string.nuvio_c_region_north_america
        NuvioCRouletteRegion.OCEANIA -> R.string.nuvio_c_region_oceania
        NuvioCRouletteRegion.HOLLYWOOD -> R.string.nuvio_c_region_us
        NuvioCRouletteRegion.BRITISH -> R.string.nuvio_c_region_gb
        NuvioCRouletteRegion.FRENCH -> R.string.nuvio_c_region_fr
        NuvioCRouletteRegion.SPANISH -> R.string.nuvio_c_region_es
        NuvioCRouletteRegion.KOREAN -> R.string.nuvio_c_region_kr
        NuvioCRouletteRegion.JAPANESE -> R.string.nuvio_c_region_jp
        NuvioCRouletteRegion.INDIAN -> R.string.nuvio_c_region_in
        NuvioCRouletteRegion.NIGERIAN -> R.string.nuvio_c_region_ng
        NuvioCRouletteRegion.CHINESE -> R.string.nuvio_c_region_cn
        NuvioCRouletteRegion.GERMAN -> R.string.nuvio_c_region_de
        NuvioCRouletteRegion.ITALIAN -> R.string.nuvio_c_region_it
        NuvioCRouletteRegion.TURKISH -> R.string.nuvio_c_region_tr
        NuvioCRouletteRegion.BRAZILIAN -> R.string.nuvio_c_region_br
        NuvioCRouletteRegion.MEXICAN -> R.string.nuvio_c_region_mx
        NuvioCRouletteRegion.SOUTH_AFRICAN -> R.string.nuvio_c_region_za
    }
)

@Composable
internal fun themeLabel(t: com.nuvio.tv.data.nuvioc.NuvioCRouletteTheme): String = stringResource(
    when (t) {
        com.nuvio.tv.data.nuvioc.NuvioCRouletteTheme.ANY -> R.string.nuvio_c_theme_any
        com.nuvio.tv.data.nuvioc.NuvioCRouletteTheme.HEIST -> R.string.nuvio_c_theme_heist
        com.nuvio.tv.data.nuvioc.NuvioCRouletteTheme.REVENGE -> R.string.nuvio_c_theme_revenge
        com.nuvio.tv.data.nuvioc.NuvioCRouletteTheme.BOOK -> R.string.nuvio_c_theme_book
        com.nuvio.tv.data.nuvioc.NuvioCRouletteTheme.TIME_TRAVEL -> R.string.nuvio_c_theme_time_travel
        com.nuvio.tv.data.nuvioc.NuvioCRouletteTheme.SURVIVAL -> R.string.nuvio_c_theme_survival
        com.nuvio.tv.data.nuvioc.NuvioCRouletteTheme.COURTROOM -> R.string.nuvio_c_theme_courtroom
        com.nuvio.tv.data.nuvioc.NuvioCRouletteTheme.SPORTS -> R.string.nuvio_c_theme_sports
        com.nuvio.tv.data.nuvioc.NuvioCRouletteTheme.WAR -> R.string.nuvio_c_theme_war
        com.nuvio.tv.data.nuvioc.NuvioCRouletteTheme.SPACE -> R.string.nuvio_c_theme_space
        com.nuvio.tv.data.nuvioc.NuvioCRouletteTheme.DETECTIVE -> R.string.nuvio_c_theme_detective
        com.nuvio.tv.data.nuvioc.NuvioCRouletteTheme.COMING_OF_AGE -> R.string.nuvio_c_theme_coming_of_age
        com.nuvio.tv.data.nuvioc.NuvioCRouletteTheme.TRUE_STORY -> R.string.nuvio_c_theme_true_story
        com.nuvio.tv.data.nuvioc.NuvioCRouletteTheme.DYSTOPIA -> R.string.nuvio_c_theme_dystopia
        com.nuvio.tv.data.nuvioc.NuvioCRouletteTheme.TWIST -> R.string.nuvio_c_theme_twist
        com.nuvio.tv.data.nuvioc.NuvioCRouletteTheme.ROAD_TRIP -> R.string.nuvio_c_theme_road_trip
        com.nuvio.tv.data.nuvioc.NuvioCRouletteTheme.SMALL_TOWN -> R.string.nuvio_c_theme_small_town
    }
)

@Composable
internal fun audienceLabel(a: com.nuvio.tv.data.nuvioc.NuvioCRouletteAudience): String = stringResource(
    when (a) {
        com.nuvio.tv.data.nuvioc.NuvioCRouletteAudience.ANY -> R.string.nuvio_c_audience_any
        com.nuvio.tv.data.nuvioc.NuvioCRouletteAudience.FAMILY -> R.string.nuvio_c_audience_family
        com.nuvio.tv.data.nuvioc.NuvioCRouletteAudience.ADULTS -> R.string.nuvio_c_audience_adults
    }
)

@Composable
internal fun statusLabel(st: com.nuvio.tv.data.nuvioc.NuvioCRouletteStatus): String = stringResource(
    when (st) {
        com.nuvio.tv.data.nuvioc.NuvioCRouletteStatus.ANY -> R.string.nuvio_c_status_any
        com.nuvio.tv.data.nuvioc.NuvioCRouletteStatus.ONGOING -> R.string.nuvio_c_status_ongoing
        com.nuvio.tv.data.nuvioc.NuvioCRouletteStatus.ENDED -> R.string.nuvio_c_status_ended
        com.nuvio.tv.data.nuvioc.NuvioCRouletteStatus.MINISERIES -> R.string.nuvio_c_status_miniseries
    }
)

@Composable
internal fun lengthLabel(l: NuvioCRouletteLength, kind: NuvioCShuffleKind): String {
    val films = kind == NuvioCShuffleKind.MOVIES
    val tv = kind == NuvioCShuffleKind.SHOWS || kind == NuvioCShuffleKind.EPISODES
    val v77 = com.nuvio.tv.NuvioCFeatures.REFINE_V77 && kind != NuvioCShuffleKind.EPISODES // [fork] round 77: labels say the minutes
    return stringResource(
        when (l) {
            NuvioCRouletteLength.ANY -> R.string.nuvio_c_refine_any_length
            NuvioCRouletteLength.SHORT -> if (films) R.string.nuvio_c_length_film_short else if (tv) R.string.nuvio_c_length_tv_short else R.string.nuvio_c_length_short
            NuvioCRouletteLength.STANDARD -> if (films) (if (v77) R.string.nuvio_c_length_film_standard_77 else R.string.nuvio_c_length_film_standard) else if (tv) (if (v77) R.string.nuvio_c_length_tv_standard_77 else R.string.nuvio_c_length_tv_standard) else R.string.nuvio_c_length_standard
            NuvioCRouletteLength.LONG -> if (films) (if (v77) R.string.nuvio_c_length_film_long_77 else R.string.nuvio_c_length_film_long) else if (tv) R.string.nuvio_c_length_tv_long else R.string.nuvio_c_length_long
        }
    )
}

@Composable
internal fun acclaimLabel(a: NuvioCRouletteAcclaim): String = stringResource(
    when (a) {
        NuvioCRouletteAcclaim.ANY -> R.string.nuvio_c_refine_any_acclaim
        NuvioCRouletteAcclaim.CROWD -> R.string.nuvio_c_acclaim_crowd
        NuvioCRouletteAcclaim.TOP -> R.string.nuvio_c_acclaim_top
        NuvioCRouletteAcclaim.GEMS -> R.string.nuvio_c_acclaim_gems
        NuvioCRouletteAcclaim.CULT -> R.string.nuvio_c_acclaim_cult
    }
)

@Composable
internal fun poolLabel(p: NuvioCRoulettePool): String = stringResource(
    when (p) {
        // [fork] round 40 roulette_popularity: named by how well known the titles are
        NuvioCRoulettePool.CURATED -> if (com.nuvio.tv.NuvioCFeatures.ROULETTE_POPULARITY) R.string.nuvio_c_pop_well_known else R.string.nuvio_c_pool_curated
        NuvioCRoulettePool.WIDE -> if (com.nuvio.tv.NuvioCFeatures.ROULETTE_POPULARITY) R.string.nuvio_c_pop_standard else R.string.nuvio_c_pool_wide
        NuvioCRoulettePool.DEEP -> if (com.nuvio.tv.NuvioCFeatures.ROULETTE_POPULARITY) R.string.nuvio_c_pop_lesser else R.string.nuvio_c_pool_deep
        NuvioCRoulettePool.CUTS -> R.string.nuvio_c_pop_cuts
    }
)

// ---- [fork] round 77 REFINE_V77 ------------------------------------------------------------------------------

@Composable
internal fun languageLabel(l: com.nuvio.tv.data.nuvioc.NuvioCRouletteLanguage): String = stringResource(
    when (l) {
        com.nuvio.tv.data.nuvioc.NuvioCRouletteLanguage.ENGLISH -> R.string.nuvio_c_lang_en
        com.nuvio.tv.data.nuvioc.NuvioCRouletteLanguage.KOREAN -> R.string.nuvio_c_lang_ko
        com.nuvio.tv.data.nuvioc.NuvioCRouletteLanguage.JAPANESE -> R.string.nuvio_c_lang_ja
        com.nuvio.tv.data.nuvioc.NuvioCRouletteLanguage.SPANISH -> R.string.nuvio_c_lang_es
        com.nuvio.tv.data.nuvioc.NuvioCRouletteLanguage.FRENCH -> R.string.nuvio_c_lang_fr
        com.nuvio.tv.data.nuvioc.NuvioCRouletteLanguage.HINDI -> R.string.nuvio_c_lang_hi
        com.nuvio.tv.data.nuvioc.NuvioCRouletteLanguage.YORUBA -> R.string.nuvio_c_lang_yo
        com.nuvio.tv.data.nuvioc.NuvioCRouletteLanguage.MANDARIN -> R.string.nuvio_c_lang_zh
        com.nuvio.tv.data.nuvioc.NuvioCRouletteLanguage.CANTONESE -> R.string.nuvio_c_lang_cn
        com.nuvio.tv.data.nuvioc.NuvioCRouletteLanguage.GERMAN -> R.string.nuvio_c_lang_de
        com.nuvio.tv.data.nuvioc.NuvioCRouletteLanguage.ITALIAN -> R.string.nuvio_c_lang_it
        com.nuvio.tv.data.nuvioc.NuvioCRouletteLanguage.PORTUGUESE -> R.string.nuvio_c_lang_pt
        com.nuvio.tv.data.nuvioc.NuvioCRouletteLanguage.TURKISH -> R.string.nuvio_c_lang_tr
        com.nuvio.tv.data.nuvioc.NuvioCRouletteLanguage.ARABIC -> R.string.nuvio_c_lang_ar
        com.nuvio.tv.data.nuvioc.NuvioCRouletteLanguage.RUSSIAN -> R.string.nuvio_c_lang_ru
        com.nuvio.tv.data.nuvioc.NuvioCRouletteLanguage.DANISH -> R.string.nuvio_c_lang_da
        com.nuvio.tv.data.nuvioc.NuvioCRouletteLanguage.SWEDISH -> R.string.nuvio_c_lang_sv
        com.nuvio.tv.data.nuvioc.NuvioCRouletteLanguage.NORWEGIAN -> R.string.nuvio_c_lang_no
        com.nuvio.tv.data.nuvioc.NuvioCRouletteLanguage.TAMIL -> R.string.nuvio_c_lang_ta
        com.nuvio.tv.data.nuvioc.NuvioCRouletteLanguage.TELUGU -> R.string.nuvio_c_lang_te
        com.nuvio.tv.data.nuvioc.NuvioCRouletteLanguage.THAI -> R.string.nuvio_c_lang_th
        com.nuvio.tv.data.nuvioc.NuvioCRouletteLanguage.INDONESIAN -> R.string.nuvio_c_lang_id
    }
)

@Composable
internal fun leaveOutLabel(l: com.nuvio.tv.data.nuvioc.NuvioCRouletteLeaveOut): String = stringResource(
    when (l) {
        com.nuvio.tv.data.nuvioc.NuvioCRouletteLeaveOut.ANIMATION -> R.string.nuvio_c_leave_animation
        com.nuvio.tv.data.nuvioc.NuvioCRouletteLeaveOut.DOCUMENTARY -> R.string.nuvio_c_leave_documentary
        com.nuvio.tv.data.nuvioc.NuvioCRouletteLeaveOut.HORROR -> R.string.nuvio_c_leave_horror
        com.nuvio.tv.data.nuvioc.NuvioCRouletteLeaveOut.REALITY -> R.string.nuvio_c_leave_reality
        com.nuvio.tv.data.nuvioc.NuvioCRouletteLeaveOut.MUSICAL -> R.string.nuvio_c_leave_musical
        com.nuvio.tv.data.nuvioc.NuvioCRouletteLeaveOut.ROMANCE -> R.string.nuvio_c_leave_romance
    }
)

/** Pure (unit-tested): "A, B" for two picks, "A, B +1" for three, [none] for none. */
internal fun nuvioCPicksText77(labels: List<String>, none: String, more: (String, Int) -> String): String = when {
    labels.isEmpty() -> none
    labels.size <= 2 -> labels.joinToString(", ")
    else -> more(labels.take(2).joinToString(", "), labels.size - 2)
}

/**
 * One Refine row with several picks (same row look as [RefineRow]): OK opens the list, OK on an option ticks or
 * unticks it and the list stays open, Back closes it. The first option (Any …) clears the picks. Left / Right still
 * step one value at a time and replace the picks. The value is cut neatly on one line ("Korean, Japanese +1").
 */
@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
internal fun <T> RefineMultiRow77(
    label: String,
    anyOption: RouletteOption<T?>,
    options: List<RouletteOption<T>>,
    picked: Set<T>,
    onPicked: (Set<T>) -> Unit,
    modifier: Modifier = Modifier,
    badgeNew: Boolean = false
) {
    var expanded by remember { mutableStateOf(false) }
    var focused by remember { mutableStateOf(false) }
    var size by remember { mutableStateOf(IntSize.Zero) }
    val shape = RoundedCornerShape(14.dp)
    val all: List<RouletteOption<T?>> = remember(options, anyOption) { listOf(anyOption) + options.map { RouletteOption<T?>(it.label, it.value, it.header) } }
    val pickedLabels = options.filter { it.value in picked }.map { it.label }
    val value = if (pickedLabels.size > 2) stringResource(R.string.nuvio_c_refine_more, pickedLabels.take(2).joinToString(", "), pickedLabels.size - 2)
        else nuvioCPicksText77(pickedLabels, anyOption.label) { first, n -> "$first +$n" }
    val single = picked.singleOrNull()
    val stepIndex = if (picked.isEmpty()) 0 else if (single != null) all.indexOfFirst { it.value == single } else 0
    Box {
        Card(
            onClick = { expanded = true },
            modifier = modifier
                .fillMaxWidth()
                .onSizeChanged { size = it }
                .onFocusChanged { focused = it.isFocused }
                .onPreviewKeyEvent { e ->
                    val n = e.nativeKeyEvent
                    if (n.action != android.view.KeyEvent.ACTION_DOWN) return@onPreviewKeyEvent false
                    fun step(d: Int) { val v = all[(stepIndex + d).mod(all.size)].value; onPicked(if (v == null) emptySet() else setOf(v)) }
                    when (n.keyCode) {
                        android.view.KeyEvent.KEYCODE_DPAD_LEFT -> { step(-1); true }
                        android.view.KeyEvent.KEYCODE_DPAD_RIGHT -> { step(1); true }
                        else -> false
                    }
                },
            shape = CardDefaults.shape(shape),
            colors = CardDefaults.colors(containerColor = NuvioTheme.colors.BackgroundCard, focusedContainerColor = NuvioTheme.colors.FocusBackground),
            border = CardDefaults.border(
                border = androidx.tv.material3.Border(BorderStroke(NuvioTheme.spacing.hairline, NuvioTheme.colors.Border), shape = shape),
                focusedBorder = androidx.tv.material3.Border(NuvioTheme.focusRing.border(NuvioTheme.spacing.xxs), shape = shape)
            ),
            scale = CardDefaults.scale(focusedScale = 1.0f, pressedScale = 1.0f)
        ) {
            Row(Modifier.fillMaxWidth().heightIn(min = 52.dp).padding(horizontal = 16.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                    Text(label, style = MaterialTheme.typography.titleSmall, color = NuvioTheme.colors.TextPrimary, maxLines = 1)
                    if (badgeNew && picked.isEmpty()) Text(
                        "NEW", style = MaterialTheme.typography.labelSmall.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.Bold),
                        color = NuvioTheme.focusRing.solidColor, modifier = Modifier.padding(start = 6.dp)
                    )
                }
                Spacer(Modifier.width(12.dp))
                Text(
                    text = value,
                    style = MaterialTheme.typography.titleSmall,
                    color = if (picked.isEmpty()) NuvioTheme.colors.TextSecondary else NuvioTheme.colors.TextPrimary,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.widthIn(max = 260.dp)
                )
                Icon(Icons.Default.KeyboardArrowDown, contentDescription = null, tint = if (focused) NuvioTheme.colors.FocusRing else NuvioTheme.colors.TextSecondary, modifier = Modifier.padding(start = 4.dp).size(20.dp))
            }
        }
        RouletteMenu(
            expanded = expanded, options = all, selected = null,
            picked = if (picked.isEmpty()) setOf(null) else picked.map<T, T?> { it }.toSet(),
            minWidth = with(LocalDensity.current) { size.width.toDp() },
            onDismiss = { expanded = false },
            onSelect = { v -> onPicked(if (v == null) emptySet() else if (v in picked) picked - v else picked + v) }
        )
    }
}

/** [fork] round 77 ROULETTE_EXTRAS_77: the Tonight chip (time you have); Any time = off. */
@Composable
internal fun RouletteTonightChip77(minutes: Int, onSelect: (Int) -> Unit) {
    val options = com.nuvio.tv.data.nuvioc.NuvioCRouletteRefine.TONIGHT_CHOICES.map { m ->
        RouletteOption(if (m == 0) stringResource(R.string.nuvio_c_tonight_any) else com.nuvio.tv.data.nuvioc.NuvioCRouletteTonight77.duration(m), m)
    }
    RouletteDropdownChip(
        value = if (minutes == 0) stringResource(R.string.nuvio_c_tonight_chip) else stringResource(R.string.nuvio_c_tonight_value, com.nuvio.tv.data.nuvioc.NuvioCRouletteTonight77.duration(minutes)),
        options = options,
        selected = minutes,
        onSelect = onSelect,
        highlight = minutes > 0
    )
}

/** [fork] round 77: a round button like the details hero's (44 dp), its name shown under it on focus. */
@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
internal fun RouletteRoundButton77(label: String, icon: androidx.compose.ui.graphics.painter.Painter, onClick: () -> Unit) {
    var focused by remember { mutableStateOf(false) }
    Column(Modifier.width(44.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Surface(
            onClick = onClick,
            modifier = Modifier.size(44.dp).onFocusChanged { focused = it.isFocused },
            shape = ClickableSurfaceDefaults.shape(androidx.compose.foundation.shape.CircleShape),
            scale = ClickableSurfaceDefaults.scale(focusedScale = 1.05f),
            colors = ClickableSurfaceDefaults.colors(
                containerColor = Color.White.copy(alpha = 0.16f),
                contentColor = Color.White,
                focusedContainerColor = Color.White,
                focusedContentColor = Color(0xFF141210)
            )
        ) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Icon(icon, contentDescription = label, modifier = Modifier.size(20.dp))
            }
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold),
            color = Color.White,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.wrapContentWidth(unbounded = true).padding(top = 6.dp).graphicsLayer { alpha = if (focused) 1f else 0f }
        )
    }
}

/** [fork] round 77: Recent spins, the last 20 picks on this profile; OK opens the title. */
@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
internal fun RouletteHistoryDialog77(
    entries: List<com.nuvio.tv.data.nuvioc.NuvioCSpinEntry77>,
    moodName: @Composable (String) -> String,
    onOpen: (com.nuvio.tv.data.nuvioc.NuvioCSpinEntry77) -> Unit,
    onClear: () -> Unit,
    onDismiss: () -> Unit
) {
    val first = remember { FocusRequester() }
    LaunchedEffect(Unit) { first.requestFocusAfterFrames() }
    val context = androidx.compose.ui.platform.LocalContext.current
    NuvioDialog(
        onDismiss = onDismiss,
        title = stringResource(R.string.nuvio_c_spins_title),
        subtitle = stringResource(if (entries.isEmpty()) R.string.nuvio_c_spins_empty else R.string.nuvio_c_spins_sub),
        width = 540.dp,
        contentSpacing = 8.dp
    ) {
        Column(
            Modifier.weight(1f, fill = false).verticalScroll(androidx.compose.foundation.rememberScrollState()).padding(vertical = 2.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            entries.forEachIndexed { i, e ->
                val shape = RoundedCornerShape(14.dp)
                Card(
                    onClick = { onOpen(e) },
                    modifier = Modifier.fillMaxWidth().then(if (i == 0) Modifier.focusRequester(first) else Modifier),
                    shape = CardDefaults.shape(shape),
                    colors = CardDefaults.colors(containerColor = NuvioTheme.colors.BackgroundCard, focusedContainerColor = NuvioTheme.colors.FocusBackground),
                    border = CardDefaults.border(
                        border = androidx.tv.material3.Border(BorderStroke(NuvioTheme.spacing.hairline, NuvioTheme.colors.Border), shape = shape),
                        focusedBorder = androidx.tv.material3.Border(NuvioTheme.focusRing.border(NuvioTheme.spacing.xxs), shape = shape)
                    ),
                    scale = CardDefaults.scale(focusedScale = 1.0f, pressedScale = 1.0f)
                ) {
                    Row(Modifier.fillMaxWidth().height(52.dp).padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                        coil3.compose.AsyncImage(
                            model = e.poster, contentDescription = null, contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                            modifier = Modifier.size(width = 28.dp, height = 42.dp).background(Color.White.copy(alpha = 0.06f), RoundedCornerShape(4.dp))
                                .then(Modifier.graphicsLayer { clip = true; this.shape = RoundedCornerShape(4.dp) })
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(e.name, style = MaterialTheme.typography.titleSmall, color = NuvioTheme.colors.TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            val mood = runCatching { com.nuvio.tv.data.nuvioc.NuvioCShuffleMood.valueOf(e.mood) }.getOrNull()
                            val moodText = if (mood == null || mood == com.nuvio.tv.data.nuvioc.NuvioCShuffleMood.ANY) null else moodName(e.mood)
                            Text(
                                listOfNotNull(nuvioCSpinWhen77(context, e.at), moodText).joinToString(" · "),
                                style = MaterialTheme.typography.bodySmall, color = NuvioTheme.colors.TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        val played = e.outcome == com.nuvio.tv.data.nuvioc.NuvioCSpinOutcome77.PLAYED
                        Text(
                            stringResource(when (e.outcome) {
                                com.nuvio.tv.data.nuvioc.NuvioCSpinOutcome77.PLAYED -> R.string.nuvio_c_spins_played
                                com.nuvio.tv.data.nuvioc.NuvioCSpinOutcome77.OPENED -> R.string.nuvio_c_spins_opened
                                com.nuvio.tv.data.nuvioc.NuvioCSpinOutcome77.SHUFFLED_PAST -> R.string.nuvio_c_spins_past
                            }),
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = if (played) androidx.compose.ui.text.font.FontWeight.SemiBold else androidx.compose.ui.text.font.FontWeight.Normal),
                            color = if (played) NuvioTheme.focusRing.solidColor else NuvioTheme.colors.TextTertiary,
                            maxLines = 1
                        )
                    }
                }
            }
        }
        Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.End)) {
            if (entries.isNotEmpty()) RefineButton(stringResource(R.string.nuvio_c_spins_clear)) { onClear() }
            Box(if (entries.isEmpty()) Modifier.focusRequester(first) else Modifier) {
                RefineButton(stringResource(R.string.nuvio_c_spins_close), primary = true) { onDismiss() }
            }
        }
    }
}

/** "Today 20:41" / "Yesterday 22:06" / "Sat 22:10" / "3 Dec 22:10". */
private fun nuvioCSpinWhen77(context: android.content.Context, at: Long): String {
    val time = android.text.format.DateFormat.getTimeFormat(context).format(java.util.Date(at))
    val zone = java.time.ZoneId.systemDefault()
    val day = java.time.Instant.ofEpochMilli(at).atZone(zone).toLocalDate()
    val today = java.time.LocalDate.now(zone)
    val dayText = when {
        day == today -> context.getString(R.string.nuvio_c_spins_today)
        day == today.minusDays(1) -> context.getString(R.string.nuvio_c_spins_yesterday)
        day.isAfter(today.minusDays(7)) -> day.dayOfWeek.getDisplayName(java.time.format.TextStyle.SHORT, java.util.Locale.getDefault())
        else -> "${day.dayOfMonth} " + day.month.getDisplayName(java.time.format.TextStyle.SHORT, java.util.Locale.getDefault())
    }
    return "$dayText $time"
}
