package com.nuvio.tv.ui.screens.library

// [fork] Nuvio C round 95 LIBRARY_SLIM_95 (canvas "Nuvio C: Library panel", L1): the Library page's title line and
// slim bar. Title line: "Library" with "<source> · <list>" beside it, Saved / Cloud (/ Servers) pills on the right.
// Bar: List pill first, then Type / Sort / Genre / Year / Watched pills (they scroll sideways in their own strip if a
// long value would not fit, never under the buttons), then round Random / Sync / Manage lists buttons that show their
// name while focused. The pickers are official's LibraryDropdownPicker in its compact face, so the popups and their
// focus rules are unchanged. Nothing grows on focus; every strip keeps room for the focus ring.

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Sync
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import com.nuvio.tv.R
import com.nuvio.tv.domain.model.LibraryListTab
import com.nuvio.tv.domain.model.LibrarySourceMode
import com.nuvio.tv.domain.model.localizedTitle
import com.nuvio.tv.ui.components.NuvioCHoldDir
import com.nuvio.tv.ui.components.nuvioCHoldStop
import com.nuvio.tv.ui.theme.NuvioTheme
import com.nuvio.tv.ui.util.localizedGenreLabel

internal val NUVIO_C_BAR_PILL_95 = 36.dp
internal val NUVIO_C_LIBRARY_YEAR_105 = Regex("""\b(19|20)\d{2}\b""")

/** Face of a compact LibraryDropdownPicker: "Type  All ⌄" on one line. */
@Composable
internal fun ColumnScope.NuvioCCompactPickerFace95(title: String, value: String, expanded: Boolean, focused: Boolean, slim: Boolean = false) {
    val style = MaterialTheme.typography.labelLarge.let { if (slim) it.copy(fontSize = 12.sp) else it }
    Row(
        modifier = Modifier.height(if (slim) 28.dp else NUVIO_C_BAR_PILL_95).padding(start = if (slim) 11.dp else 16.dp, end = if (slim) 7.dp else 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(title, style = style, color = NuvioTheme.colors.TextTertiary, maxLines = 1)
        Text(
            value,
            style = style,
            fontWeight = FontWeight.SemiBold,
            color = NuvioTheme.colors.TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.widthIn(max = 170.dp)
        )
        Icon(
            imageVector = if (expanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
            contentDescription = null,
            tint = if (focused) NuvioTheme.colors.FocusRing else NuvioTheme.colors.TextSecondary,
            modifier = Modifier.size(18.dp)
        )
    }
}

/** Source name for the title line ("MDBList", "Trakt", …). */
@Composable
internal fun nuvioCLibrarySourceName95(mode: LibrarySourceMode, isNuvioAccount: Boolean): String = when (mode) {
    LibrarySourceMode.TRAKT -> stringResource(R.string.trakt_name)
    LibrarySourceMode.SIMKL -> stringResource(R.string.simkl_name)
    LibrarySourceMode.MDBLIST -> stringResource(R.string.mdblist_name)
    LibrarySourceMode.LOCAL -> if (isNuvioAccount) "Nuvio" else stringResource(R.string.library_source_local)
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
internal fun NuvioCLibraryHeader95(
    showTitle: Boolean,
    subtitle: String,
    modes: List<LibraryViewMode>,
    selectedMode: LibraryViewMode,
    primaryFocusRequester: FocusRequester,
    onSelected: (LibraryViewMode) -> Unit,
    trailing: (@Composable () -> Unit)?
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = if (com.nuvio.tv.NuvioCFeatures.GRID_HEADER_106) 0.dp else 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // [fork] round 105: both texts stand on one line of writing (they were centred one by one, so the small one floated)
        val nuvioCLine = if (com.nuvio.tv.NuvioCFeatures.LIBRARY_TITLE_105) Modifier.alignByBaseline() else Modifier
        Text(
            text = stringResource(R.string.library_title),
            modifier = nuvioCLine,
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.SemiBold,
            color = if (showTitle) NuvioTheme.colors.TextPrimary else Color.Transparent
        )
        Spacer(Modifier.width(16.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyLarge,
            color = if (showTitle) NuvioTheme.colors.TextSecondary else Color.Transparent,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = nuvioCLine.weight(1f)
        )
        trailing?.let { it(); Spacer(Modifier.width(12.dp)) }
        if (modes.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .background(NuvioTheme.colors.BackgroundCard, RoundedCornerShape(50))
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                modes.forEachIndexed { index, mode ->
                    val selected = mode == selectedMode
                    Surface(
                        onClick = { onSelected(mode) },
                        modifier = Modifier
                            .height(34.dp)
                            .then(if (selected) Modifier.focusRequester(primaryFocusRequester) else Modifier)
                            .nuvioCHoldStop(NuvioCHoldDir.RIGHT) { index == modes.lastIndex }
                            .nuvioCHoldStop(NuvioCHoldDir.UP) { true }
                            .semantics { role = Role.Tab; this.selected = selected },
                        shape = ClickableSurfaceDefaults.shape(RoundedCornerShape(50)),
                        scale = ClickableSurfaceDefaults.scale(focusedScale = 1f),
                        colors = ClickableSurfaceDefaults.colors(
                            containerColor = if (selected) Color.White.copy(alpha = 0.92f) else Color.Transparent,
                            contentColor = if (selected) Color.Black else NuvioTheme.colors.TextPrimary,
                            focusedContainerColor = Color.White,
                            focusedContentColor = Color.Black
                        ),
                        border = ClickableSurfaceDefaults.border(
                            focusedBorder = androidx.tv.material3.Border(
                                border = NuvioTheme.focusRing.border(2.dp),
                                shape = RoundedCornerShape(50)
                            )
                        )
                    ) {
                        Box(Modifier.height(34.dp).padding(horizontal = 18.dp), contentAlignment = Alignment.Center) {
                            Text(
                                text = when (mode) {
                                    LibraryViewMode.Saved -> stringResource(R.string.library_source_saved)
                                    LibraryViewMode.Cloud -> stringResource(R.string.library_source_cloud)
                                    LibraryViewMode.Servers -> stringResource(R.string.library_source_servers)
                                },
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
internal fun NuvioCLibrarySlimBar95(
    listTabs: List<LibraryListTab>,
    typeTabs: List<LibraryTypeTab>,
    sortOptions: List<LibrarySortOption>,
    genres: List<FilterOption>,
    years: List<FilterOption>,
    selectedListKey: String?,
    selectedTypeTab: LibraryTypeTab?,
    selectedSortOption: LibrarySortOption,
    selectedGenre: String?,
    selectedYear: String?,
    selectedWatchedFilter: LibraryWatchedFilter,
    primaryFocusRequester: FocusRequester,
    upFocusRequester: FocusRequester,
    expandedPicker: String?,
    onExpandedChange: (String, Boolean) -> Unit,
    onSelectList: (String) -> Unit,
    onSelectType: (LibraryTypeTab) -> Unit,
    onSelectSort: (LibrarySortOption) -> Unit,
    onSelectGenre: (String?) -> Unit,
    onSelectYear: (String?) -> Unit,
    onSelectWatchedFilter: (LibraryWatchedFilter) -> Unit,
    showRandom: Boolean,
    onRandom: () -> Unit,
    showSync: Boolean,
    isSyncing: Boolean,
    pending: Boolean,
    onSync: () -> Unit,
    showManageLists: Boolean,
    onManageLists: () -> Unit,
    modifier: Modifier = Modifier,
    actionsBelow: Boolean = false, // [fork] round 97 LIBRARY_STATIC_97: buttons on their own row, labelled
    lastRowModifier: Modifier = Modifier, // [fork] round 97: Down from the last row goes to the first poster
    focusedTitle: (() -> Pair<String, String?>?)? = null // [fork] round 105 LIBRARY_TITLE_105: name and year at the end of the buttons row
) {
    val allLabel = stringResource(R.string.library_type_all)
    val selectedListLabel = listTabs.firstOrNull { it.key == selectedListKey }?.localizedTitle()
        ?: stringResource(R.string.action_select)
    val selectedTypeLabel = selectedTypeTab?.let {
        if (it.key == LibraryTypeTab.ALL_KEY) allLabel else localizedTypeLabel(it.key)
    } ?: allLabel
    val actions = buildList {
        if (showRandom) add(0)
        if (showSync) add(1)
        if (showManageLists) add(2)
    }
    val stripScroll = rememberScrollState()
    // [fork] round 106 GRID_HEADER_106: the buttons sit on the right, so Down from a pill is sent to them by name
    val firstAction = remember { FocusRequester() }
    val left106 = com.nuvio.tv.NuvioCFeatures.GRID_HEADER_106 && actionsBelow && focusedTitle != null

    // Pickers: their own sideways strip, padded so a focus ring at either end is never cut.
    val pickersRow: @Composable (Modifier) -> Unit = { stripMod ->
        Row(
            modifier = stripMod
                .horizontalScroll(stripScroll)
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val up = Modifier.nuvioCHoldStop(NuvioCHoldDir.UP) { true }
                .then(if (left106 && actions.isNotEmpty()) Modifier.focusProperties { down = firstAction } else Modifier)
            LibraryDropdownPicker(
                modifier = up.focusRequester(primaryFocusRequester).nuvioCHoldStop(NuvioCHoldDir.LEFT) { true },
                compact = true,
                upFocusRequester = upFocusRequester,
                title = stringResource(R.string.library_filter_list),
                value = selectedListLabel,
                selectedValue = selectedListKey,
                expanded = expandedPicker == "list",
                options = listTabs.map { LibraryOption(it.localizedTitle(), it.key) },
                onExpandedChange = { onExpandedChange("list", it) },
                onSelect = { onSelectList(it.value) }
            )
            Box(Modifier.width(1.dp).height(22.dp).background(NuvioTheme.colors.Border))
            LibraryDropdownPicker(
                modifier = up,
                compact = true,
                upFocusRequester = upFocusRequester,
                title = stringResource(R.string.library_filter_type),
                value = selectedTypeLabel,
                selectedValue = selectedTypeTab?.key,
                expanded = expandedPicker == "type",
                options = typeTabs.map {
                    val label = if (it.key == LibraryTypeTab.ALL_KEY) it.label else {
                        val countPart = it.label.substringAfterLast("(", "").removeSuffix(")")
                        val name = localizedTypeLabel(it.key)
                        if (countPart.isNotBlank()) "$name ($countPart)" else name
                    }
                    LibraryOption(label, it.key)
                },
                onExpandedChange = { onExpandedChange("type", it) },
                onSelect = { option -> typeTabs.firstOrNull { it.key == option.value }?.let(onSelectType) }
            )
            if (sortOptions.isNotEmpty()) {
                LibraryDropdownPicker(
                    modifier = up,
                    compact = true,
                    upFocusRequester = upFocusRequester,
                    title = stringResource(R.string.library_filter_sort),
                    value = stringResource(selectedSortOption.labelResId),
                    selectedValue = selectedSortOption.key,
                    expanded = expandedPicker == "sort",
                    options = sortOptions.map { LibraryOption(stringResource(it.labelResId), it.key) },
                    onExpandedChange = { onExpandedChange("sort", it) },
                    onSelect = { option -> sortOptions.firstOrNull { it.key == option.value }?.let(onSelectSort) }
                )
            }
            if (genres.isNotEmpty()) {
                LibraryDropdownPicker(
                    modifier = up,
                    compact = true,
                    upFocusRequester = upFocusRequester,
                    title = stringResource(R.string.library_filter_genre),
                    value = selectedGenre?.let { localizedGenreLabel(it) } ?: allLabel,
                    selectedValue = selectedGenre ?: "__all__",
                    expanded = expandedPicker == "genre",
                    options = listOf(LibraryOption(allLabel, "__all__")) +
                        genres.map { LibraryOption("${localizedGenreLabel(it.label)} (${it.count})", it.key) },
                    onExpandedChange = { onExpandedChange("genre", it) },
                    onSelect = { option -> onSelectGenre(if (option.value == "__all__") null else option.value) }
                )
            }
            if (years.isNotEmpty()) {
                LibraryDropdownPicker(
                    modifier = up,
                    compact = true,
                    upFocusRequester = upFocusRequester,
                    title = stringResource(R.string.library_filter_year),
                    value = selectedYear ?: allLabel,
                    selectedValue = selectedYear ?: "__all__",
                    expanded = expandedPicker == "year",
                    options = listOf(LibraryOption(allLabel, "__all__")) +
                        years.map { LibraryOption("${it.label} (${it.count})", it.key) },
                    onExpandedChange = { onExpandedChange("year", it) },
                    onSelect = { option -> onSelectYear(if (option.value == "__all__") null else option.value) }
                )
            }
            LibraryDropdownPicker(
                modifier = up.nuvioCHoldStop(NuvioCHoldDir.RIGHT) { actions.isEmpty() || actionsBelow },
                compact = true,
                upFocusRequester = upFocusRequester,
                title = stringResource(R.string.library_filter_watched),
                value = stringResource(selectedWatchedFilter.labelResId),
                selectedValue = selectedWatchedFilter.key,
                expanded = expandedPicker == "watched",
                options = LibraryWatchedFilter.entries.map { LibraryOption(stringResource(it.labelResId), it.key) },
                onExpandedChange = { onExpandedChange("watched", it) },
                onSelect = { option -> LibraryWatchedFilter.entries.firstOrNull { it.key == option.value }?.let(onSelectWatchedFilter) }
            )
        }
    }
    val actionsRow: @Composable (Modifier) -> Unit = { rowMod ->
        if (actions.isNotEmpty()) {
            Row(
                modifier = rowMod.padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                actions.forEachIndexed { i, action ->
                    val last = i == actions.lastIndex
                    val mod = (if (actionsBelow) Modifier else Modifier
                        .focusProperties { up = upFocusRequester }
                        .nuvioCHoldStop(NuvioCHoldDir.UP) { true })
                        .nuvioCHoldStop(NuvioCHoldDir.RIGHT) { last }
                        .nuvioCHoldStop(NuvioCHoldDir.LEFT) { actionsBelow && i == 0 }
                        .then(if (left106 && i == 0) Modifier.focusRequester(firstAction) else Modifier)
                    when (action) {
                        0 -> NuvioCRoundAction95(
                            painter = painterResource(R.drawable.nuvio_c_ic_shuffle),
                            label = stringResource(R.string.nuvio_c_random_pick),
                            enabled = true,
                            onClick = onRandom,
                            modifier = mod,
                            alwaysLabel = actionsBelow
                        )
                        1 -> NuvioCRoundAction95(
                            painter = rememberVectorPainter(Icons.Default.Sync),
                            label = if (isSyncing) stringResource(R.string.library_syncing_btn) else stringResource(R.string.library_sync_btn),
                            enabled = !pending && !isSyncing,
                            onClick = onSync,
                            modifier = mod,
                            alwaysLabel = actionsBelow
                        )
                        else -> NuvioCRoundAction95(
                            painter = rememberVectorPainter(Icons.Default.EditNote),
                            label = stringResource(R.string.library_manage_lists),
                            enabled = !pending && !isSyncing,
                            onClick = onManageLists,
                            modifier = mod,
                            alwaysLabel = actionsBelow
                        )
                    }
                }
            }
        }
    }
    if (actionsBelow) {
        androidx.compose.foundation.layout.Column(
            modifier = modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            // [fork] round 105: the strips keep 4 dp of room for the focus ring; drawn 4 dp earlier so the pills start on the page's line
            val onLine = if (com.nuvio.tv.NuvioCFeatures.LIBRARY_TITLE_105) Modifier.offset(x = (-4).dp) else Modifier
            pickersRow(onLine.fillMaxWidth().then(if (actions.isEmpty()) lastRowModifier else Modifier))
            if (focusedTitle == null) actionsRow(lastRowModifier) else Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (left106) { // [fork] round 106: the name on the left, where the eye starts, and the buttons on the right
                    NuvioCFocusedTitle106({ focusedTitle() }, Modifier.weight(1f).padding(end = 16.dp))
                    actionsRow(Modifier.offset(x = 4.dp).then(lastRowModifier))
                    return@Row
                }
                actionsRow(onLine.then(lastRowModifier))
                NuvioCLibraryFocusedTitle105(focusedTitle, Modifier.weight(1f).padding(start = 16.dp))
            }
        }
    } else {
        Row(
            modifier = modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            pickersRow(Modifier.weight(1f))
            if (actions.isNotEmpty()) {
                Spacer(Modifier.width(8.dp))
                actionsRow(Modifier)
            }
        }
    }
}

/** [fork] round 106 GRID_HEADER_106: the focused title large with its details small beside it, one line, always the same height
 * (Library, Explore See all and the filmography share it). In its own scope, so moving along a grid redraws this line only. */
@Composable
internal fun NuvioCFocusedTitle106(title: () -> Pair<String, String?>?, modifier: Modifier = Modifier) {
    val current = title()
    Row(modifier.height(NUVIO_C_BAR_PILL_95 - 6.dp), verticalAlignment = Alignment.CenterVertically) {
        if (current != null) {
            Text(
                current.first, style = MaterialTheme.typography.titleLarge.copy(fontSize = 19.sp), fontWeight = FontWeight.SemiBold,
                color = NuvioTheme.colors.TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false).alignByBaseline()
            )
            current.second?.takeIf { it.isNotBlank() }?.let {
                Text(it, style = MaterialTheme.typography.bodyMedium, color = NuvioTheme.colors.TextSecondary, maxLines = 1,
                    modifier = Modifier.padding(start = 12.dp).alignByBaseline())
            }
        }
    }
}

/** [fork] round 105 LIBRARY_TITLE_105: the focused poster's name and year, right-aligned. In its own scope, so moving along
 * the grid redraws this line only. The name gives way first when space runs out. */
@Composable
private fun NuvioCLibraryFocusedTitle105(title: () -> Pair<String, String?>?, modifier: Modifier) {
    val current = title()
    Row(modifier, horizontalArrangement = Arrangement.End) {
        if (current != null) {
            Text(
                current.first, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold,
                color = NuvioTheme.colors.TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false).alignByBaseline()
            )
            current.second?.let {
                Text(it, style = MaterialTheme.typography.titleMedium, color = NuvioTheme.colors.TextSecondary, maxLines = 1,
                    modifier = Modifier.padding(start = 10.dp).alignByBaseline())
            }
        }
    }
}

/** Round icon button; shows its name beside the icon while focused (the bar's end moves left, nothing clips). */
@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
internal fun NuvioCRoundAction95(
    painter: Painter,
    label: String,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    alwaysLabel: Boolean = false // [fork] round 97: labelled button under the pills
) {
    var focused by remember { mutableStateOf(false) }
    Surface(
        onClick = { if (enabled) onClick() },
        modifier = modifier
            .height(NUVIO_C_BAR_PILL_95)
            .onFocusChanged { focused = it.isFocused }
            .semantics { contentDescription = label },
        shape = ClickableSurfaceDefaults.shape(RoundedCornerShape(50)),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1f),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = NuvioTheme.colors.BackgroundCard,
            contentColor = NuvioTheme.colors.TextPrimary.copy(alpha = if (enabled) 1f else 0.4f),
            focusedContainerColor = Color.White,
            focusedContentColor = Color.Black
        ),
        border = ClickableSurfaceDefaults.border(
            focusedBorder = androidx.tv.material3.Border(border = NuvioTheme.focusRing.border(2.dp), shape = RoundedCornerShape(50))
        )
    ) {
        Row(
            modifier = Modifier
                .height(NUVIO_C_BAR_PILL_95)
                .padding(horizontal = if (focused || alwaysLabel) 14.dp else 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(painter = painter, contentDescription = null, modifier = Modifier.size(18.dp))
            if (focused || alwaysLabel) {
                Text(label, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, maxLines = 1)
            }
        }
    }
}

/** True when a held [keyCode] on the poster at [index] must stop at the grid's edge (LIBRARY_SLIM_95). */
internal fun nuvioCLibraryHeldStops95(keyCode: Int, index: Int, count: Int, columns: Int): Boolean {
    val edge = when (keyCode) {
        android.view.KeyEvent.KEYCODE_DPAD_LEFT -> com.nuvio.tv.core.nuvioc.NuvioCRound95Rules.Edge.LEFT
        android.view.KeyEvent.KEYCODE_DPAD_RIGHT -> com.nuvio.tv.core.nuvioc.NuvioCRound95Rules.Edge.RIGHT
        android.view.KeyEvent.KEYCODE_DPAD_UP -> com.nuvio.tv.core.nuvioc.NuvioCRound95Rules.Edge.UP
        android.view.KeyEvent.KEYCODE_DPAD_DOWN -> com.nuvio.tv.core.nuvioc.NuvioCRound95Rules.Edge.DOWN
        else -> return false
    }
    return edge in com.nuvio.tv.core.nuvioc.NuvioCRound95Rules.gridEdges(index, count, columns)
}
