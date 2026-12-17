package com.nuvio.tv.ui.screens.explore

// [fork] Nuvio C round 85 EXPLORE: the filter rows (start screen and All filters), All filters (L2 / L3), a range
// popup for the start screen, the keyword / people / studio search, Saved filters (L4), a name prompt and Recent
// spins. All in Roulette's Refine dialog look (NuvioDialog, rows 46 dp); changes apply as they're made.

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Card
import androidx.tv.material3.CardDefaults
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.nuvio.tv.R
import com.nuvio.tv.data.nuvioc.NuvioCExploreFilterId
import com.nuvio.tv.data.nuvioc.NuvioCExploreFilters
import com.nuvio.tv.data.nuvioc.NuvioCExploreNamed
import com.nuvio.tv.data.nuvioc.NuvioCExploreRegion
import com.nuvio.tv.data.nuvioc.NuvioCExploreSaved
import com.nuvio.tv.data.nuvioc.NuvioCExploreType
import com.nuvio.tv.data.nuvioc.NuvioCSpinEntry77
import com.nuvio.tv.data.nuvioc.NuvioCSpinOutcome77
import com.nuvio.tv.ui.components.NuvioDialog
import com.nuvio.tv.ui.screens.detail.requestFocusAfterFrames
import com.nuvio.tv.ui.theme.NuvioTheme
import kotlinx.coroutines.delay

/**
 * One filter row. A list row opens its list; a range row moves with Left / Right in place ([inlineRange], All
 * filters) or opens the range popup (start screen); a switch row flips on OK. A row for the other type is greyed.
 */
@Composable
internal fun ExploreFilterRow(
    id: NuvioCExploreFilterId,
    filters: NuvioCExploreFilters,
    type: NuvioCExploreType,
    region: NuvioCExploreRegion,
    compact: Boolean,
    inlineRange: Boolean,
    onChange: (NuvioCExploreFilters) -> Unit,
    onSearch: (String) -> Unit,
    onOpenRange: (NuvioCExploreFilterId) -> Unit,
    modifier: Modifier = Modifier,
    accentValue: Boolean = false
) {
    val applies = id.applies(type)
    val set = filters.isSet(id) && applies
    when (exploreEditOf(id)) {
        ExploreEdit.RANGE -> if (inlineRange) {
            ExploreRangeRow(id, filters, type, onChange, modifier)
        } else ExploreFilterRowShell(
            label = exploreFilterName(id), value = exploreValue(id, filters, type), set = set, compact = compact,
            onClick = { onOpenRange(id) }, modifier = modifier, accentValue = accentValue
        )
        ExploreEdit.TOGGLE -> ExploreFilterRowShell(
            label = exploreFilterName(id), value = exploreValue(id, filters, type), set = set, compact = compact,
            enabled = applies, hint = exploreHint(id, filters, region), chevronRight = true,
            onClick = { onChange(if (filters.isSet(id)) filters.without(id) else when (id) {
                NuvioCExploreFilterId.AT_HOME -> filters.copy(atHome = true)
                else -> filters.copy(hideLibrary = true)
            }) },
            modifier = modifier
        )
        ExploreEdit.LIST -> {
            var expanded by remember { mutableStateOf(false) }
            var size by remember { mutableStateOf(IntSize.Zero) }
            Box(modifier) {
                ExploreFilterRowShell(
                    label = exploreFilterName(id), value = exploreValue(id, filters, type), set = set, compact = compact,
                    enabled = applies, hint = exploreHint(id, filters, region), accentValue = accentValue,
                    onClick = { expanded = true }, onSize = { size = it }
                )
                if (applies) ExploreMenu(
                    expanded = expanded,
                    options = exploreOptions(id, filters, type, onChange) { what -> expanded = false; onSearch(what) },
                    minWidth = with(LocalDensity.current) { maxOf(size.width.toDp(), 260.dp) },
                    onDismiss = { expanded = false }
                )
            }
        }
    }
}

/** Year / Rating / Runtime: Left / Right one step (held: bigger steps), OK switches the end, ends can't cross. */
@Composable
internal fun ExploreRangeRow(
    id: NuvioCExploreFilterId,
    filters: NuvioCExploreFilters,
    type: NuvioCExploreType,
    onChange: (NuvioCExploreFilters) -> Unit,
    modifier: Modifier = Modifier
) {
    val range = exploreRangeOf(id, filters, type)
    var active by remember { mutableStateOf(0) }
    var focused by remember { mutableStateOf(false) }
    Box(modifier.onFocusChanged { focused = it.hasFocus }) {
        ExploreFilterRowShell(
            label = exploreFilterName(id),
            value = "",
            set = filters.isSet(id),
            compact = false,
            onClick = { active = 1 - active },
            chevronRight = true,
            onKey = { n ->
                if (n.action != android.view.KeyEvent.ACTION_DOWN) return@ExploreFilterRowShell false
                val dir = when (n.keyCode) {
                    android.view.KeyEvent.KEYCODE_DPAD_LEFT -> -1
                    android.view.KeyEvent.KEYCODE_DPAD_RIGHT -> 1
                    else -> return@ExploreFilterRowShell false
                }
                val step = if (n.repeatCount > 0) (if (id == NuvioCExploreFilterId.YEAR) 5 else 2) else 1
                val next = if (active == 0) range.copy(from = (range.from + dir * step).coerceIn(0, range.to))
                    else range.copy(to = (range.to + dir * step).coerceIn(range.from, range.stops.lastIndex))
                if (next != range) onChange(exploreApplyRange(id, filters, next))
                true // the row keeps Left / Right, so a held key stops at the ends
            },
            trailing = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    ExploreSliderTrack(range.frac(range.from), range.frac(range.to), active, focused, Modifier.width(150.dp))
                    Spacer(Modifier.width(10.dp))
                    Text(
                        when (id) {
                            NuvioCExploreFilterId.YEAR -> exploreYearValue(filters)
                            NuvioCExploreFilterId.RATING -> exploreRatingValue(filters)
                            else -> exploreRuntimeValue(filters)
                        },
                        style = MaterialTheme.typography.titleSmall,
                        color = if (filters.isSet(id)) NuvioTheme.colors.TextPrimary else NuvioTheme.colors.TextSecondary,
                        maxLines = 1, softWrap = false, modifier = Modifier.width(118.dp)
                    )
                }
            }
        )
    }
}

/** Start screen: OK on Year / Rating / Runtime opens this one-row popup. */
@Composable
internal fun ExploreRangeDialog(
    id: NuvioCExploreFilterId,
    filters: NuvioCExploreFilters,
    type: NuvioCExploreType,
    onChange: (NuvioCExploreFilters) -> Unit,
    onDismiss: () -> Unit
) {
    val first = remember { FocusRequester() }
    LaunchedEffect(Unit) { first.requestFocusAfterFrames() }
    NuvioDialog(onDismiss = onDismiss, title = exploreFilterName(id), subtitle = stringResource(R.string.nuvio_c_explore_range_hint), width = 560.dp, contentSpacing = 10.dp) {
        ExploreRangeRow(id, filters, type, onChange, Modifier.focusRequester(first))
        Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.End)) {
            ExploreDialogButton(stringResource(R.string.nuvio_c_explore_any)) { onChange(filters.without(id)) }
            ExploreDialogButton(stringResource(R.string.nuvio_c_refine_done), primary = true) { onDismiss() }
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
internal fun ExploreDialogButton(label: String, primary: Boolean = false, modifier: Modifier = Modifier, onClick: () -> Unit) {
    androidx.tv.material3.Button(
        onClick = onClick,
        modifier = modifier,
        colors = androidx.tv.material3.ButtonDefaults.colors(
            containerColor = if (primary) Color.White.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.1f),
            contentColor = Color.White,
            focusedContainerColor = Color.White,
            focusedContentColor = Color.Black
        )
    ) { Text(label) }
}

/**
 * All filters (L2 / L3): every filter, start-screen ones included, in plan order. Footer: live match count,
 * Clear all, Done. Back keeps everything.
 */
@Composable
internal fun ExploreAllFiltersDialog(
    filters: NuvioCExploreFilters,
    type: NuvioCExploreType,
    region: NuvioCExploreRegion,
    onChange: (NuvioCExploreFilters) -> Unit,
    onClearAll: () -> Unit,
    countFor: suspend (NuvioCExploreFilters) -> Int?,
    onSearch: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val first = remember { FocusRequester() }
    LaunchedEffect(Unit) { first.requestFocusAfterFrames() }
    var count by remember { mutableStateOf<Int?>(null) }
    var counting by remember { mutableStateOf(false) }
    LaunchedEffect(filters, type) {
        counting = true
        delay(400)
        count = runCatching { countFor(filters) }.getOrNull()
        counting = false
    }
    NuvioDialog(
        onDismiss = onDismiss,
        title = stringResource(R.string.nuvio_c_explore_all_filters),
        subtitle = stringResource(if (type.movie) R.string.nuvio_c_explore_all_filters_sub_films else R.string.nuvio_c_explore_all_filters_sub_shows),
        width = 620.dp,
        contentSpacing = 10.dp
    ) {
        val ids = NuvioCExploreFilterId.entries
        Column(
            Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()).padding(vertical = 2.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ids.forEachIndexed { i, id ->
                ExploreFilterRow(
                    id = id, filters = filters, type = type, region = region, compact = false, inlineRange = true,
                    onChange = onChange, onSearch = onSearch, onOpenRange = {},
                    modifier = if (i == 0) Modifier.focusRequester(first) else Modifier
                )
            }
        }
        Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.End), verticalAlignment = Alignment.CenterVertically) {
            val n = count
            Text(
                text = when {
                    counting && n == null -> stringResource(R.string.nuvio_c_refine_matches_counting)
                    n == null -> ""
                    n == 0 -> stringResource(R.string.nuvio_c_refine_matches_none)
                    else -> stringResource(R.string.nuvio_c_refine_matches, exploreNumber(n))
                },
                style = MaterialTheme.typography.bodySmall,
                color = NuvioTheme.colors.TextTertiary,
                maxLines = 1,
                modifier = Modifier.weight(1f)
            )
            ExploreDialogButton(stringResource(R.string.nuvio_c_refine_clear_all)) { onClearAll() }
            ExploreDialogButton(stringResource(R.string.nuvio_c_refine_done), primary = true) { onDismiss() }
        }
    }
}

/**
 * Search any keyword / People / Studio: type a name (on-screen keyboard), results after a 400 ms pause (cached);
 * OK on a result ticks it. [what] = keyword, person or company.
 */
@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
internal fun ExploreSearchDialog(
    what: String,
    picked: List<NuvioCExploreNamed>,
    search: suspend (String, String) -> List<NuvioCExploreNamed>,
    onToggle: (NuvioCExploreNamed) -> Unit,
    onDismiss: () -> Unit
) {
    val input = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    var text by remember { mutableStateOf("") }
    var results by remember { mutableStateOf<List<NuvioCExploreNamed>>(emptyList()) }
    var busy by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { input.requestFocusAfterFrames() }
    LaunchedEffect(text) {
        if (text.trim().length < 2) { results = emptyList(); return@LaunchedEffect }
        busy = true
        delay(400)
        results = runCatching { search(what, text) }.getOrDefault(emptyList())
        busy = false
    }
    val title = stringResource(when (what) {
        "person" -> R.string.nuvio_c_explore_search_people
        "company" -> R.string.nuvio_c_explore_search_studio
        else -> R.string.nuvio_c_explore_search_keyword
    })
    NuvioDialog(onDismiss = onDismiss, title = title, subtitle = stringResource(R.string.nuvio_c_explore_search_sub), width = 560.dp, contentSpacing = 10.dp) {
        val shape = RoundedCornerShape(14.dp)
        Card(
            onClick = { keyboard?.show() },
            modifier = Modifier.fillMaxWidth().height(46.dp),
            shape = CardDefaults.shape(shape),
            colors = CardDefaults.colors(containerColor = NuvioTheme.colors.BackgroundCard, focusedContainerColor = NuvioTheme.colors.FocusBackground),
            border = CardDefaults.border(
                border = androidx.tv.material3.Border(BorderStroke(NuvioTheme.spacing.hairline, NuvioTheme.colors.Border), shape = shape),
                focusedBorder = androidx.tv.material3.Border(NuvioTheme.focusRing.border(2.dp), shape = shape)
            ),
            scale = CardDefaults.scale(focusedScale = 1f)
        ) {
            Box(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp)) {
                BasicTextField(
                    value = text,
                    onValueChange = { text = it },
                    modifier = Modifier.fillMaxWidth().focusRequester(input),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { keyboard?.hide() }),
                    textStyle = MaterialTheme.typography.bodyMedium.copy(color = NuvioTheme.colors.TextPrimary),
                    cursorBrush = SolidColor(NuvioTheme.colors.Primary),
                    decorationBox = { inner ->
                        if (text.isEmpty()) Text(stringResource(R.string.nuvio_c_explore_type_a_name), style = MaterialTheme.typography.bodyMedium, color = NuvioTheme.colors.TextTertiary)
                        inner()
                    }
                )
            }
        }
        Column(
            Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (busy && results.isEmpty()) Text(stringResource(R.string.nuvio_c_refine_matches_counting), style = MaterialTheme.typography.bodySmall, color = NuvioTheme.colors.TextTertiary)
            results.forEach { r ->
                val on = picked.any { it.id == r.id }
                ExploreFilterRowShell(
                    label = r.name, value = "", set = on, compact = false, onClick = { onToggle(r) },
                    trailing = { if (on) Icon(Icons.Default.Check, contentDescription = null, tint = NuvioTheme.focusRing.solidColor, modifier = Modifier.size(18.dp)) },
                    chevronRight = true
                )
            }
        }
        Row(Modifier.fillMaxWidth().padding(top = 6.dp), horizontalArrangement = Arrangement.End) {
            ExploreDialogButton(stringResource(R.string.nuvio_c_refine_done), primary = true) { onDismiss() }
        }
    }
}

/** A name for a filter set (Save, Rename). */
@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
internal fun ExploreNameDialog(title: String, initial: String, onDone: (String) -> Unit, onDismiss: () -> Unit) {
    val input = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    var text by remember { mutableStateOf(initial) }
    LaunchedEffect(Unit) { input.requestFocusAfterFrames(); keyboard?.show() }
    NuvioDialog(onDismiss = onDismiss, title = title, width = 520.dp, contentSpacing = 10.dp) {
        val shape = RoundedCornerShape(14.dp)
        Box(
            Modifier.fillMaxWidth().height(46.dp).background(NuvioTheme.colors.BackgroundCard, shape)
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            BasicTextField(
                value = text,
                onValueChange = { text = it.take(40) },
                modifier = Modifier.fillMaxWidth().focusRequester(input),
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { keyboard?.hide(); if (text.isNotBlank()) onDone(text.trim()) }),
                textStyle = MaterialTheme.typography.bodyMedium.copy(color = NuvioTheme.colors.TextPrimary),
                cursorBrush = SolidColor(NuvioTheme.colors.Primary),
                decorationBox = { inner ->
                    if (text.isEmpty()) Text(stringResource(R.string.nuvio_c_explore_name_hint), style = MaterialTheme.typography.bodyMedium, color = NuvioTheme.colors.TextTertiary)
                    inner()
                }
            )
        }
        Row(Modifier.fillMaxWidth().padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.End)) {
            ExploreDialogButton(stringResource(R.string.nuvio_c_explore_cancel)) { onDismiss() }
            ExploreDialogButton(stringResource(R.string.nuvio_c_explore_save), primary = true) { if (text.isNotBlank()) onDone(text.trim()) }
        }
    }
}

/**
 * Saved filters (L4): "Save current filters" first (dashed, +, summary), then YOUR FILTER SETS with summary and
 * match count; the loaded one shows IN USE. OK loads a set; hold OK: Rename, Update with current filters, Delete.
 */
@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
internal fun ExploreSavedDialog(
    saved: List<NuvioCExploreSaved>,
    inUse: String?,
    counts: Map<String, Int?>,
    currentSummary: String,
    summaryOf: @Composable (NuvioCExploreFilters) -> String,
    onSave: (String) -> Unit,
    onLoad: (String) -> Unit,
    onRename: (String, String) -> Unit,
    onUpdate: (String) -> Unit,
    onDelete: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val first = remember { FocusRequester() }
    LaunchedEffect(Unit) { first.requestFocusAfterFrames() }
    var naming by remember { mutableStateOf(false) }
    var actionsFor by remember { mutableStateOf<String?>(null) }
    var renaming by remember { mutableStateOf<String?>(null) }
    val accent = NuvioTheme.focusRing.solidColor
    NuvioDialog(onDismiss = onDismiss, title = stringResource(R.string.nuvio_c_explore_saved_title), subtitle = stringResource(R.string.nuvio_c_explore_saved_sub), width = 600.dp, contentSpacing = 10.dp) {
        Column(
            Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()).padding(vertical = 2.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val dashColor = NuvioTheme.colors.Border
            Box(Modifier.drawBehind {
                drawRoundRect(
                    color = dashColor, cornerRadius = CornerRadius(14.dp.toPx()),
                    style = Stroke(width = 1.5.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f)))
                )
            }) {
                ExploreFilterRowShell(
                    label = stringResource(R.string.nuvio_c_explore_save_current),
                    value = currentSummary,
                    set = false, compact = false, chevronRight = true,
                    onClick = { naming = true },
                    modifier = Modifier.focusRequester(first),
                    trailing = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(currentSummary, style = MaterialTheme.typography.bodySmall, color = NuvioTheme.colors.TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.width(250.dp))
                            Icon(Icons.Default.Add, contentDescription = null, tint = accent, modifier = Modifier.padding(start = 6.dp).size(18.dp))
                        }
                    }
                )
            }
            if (saved.isNotEmpty()) Text(
                stringResource(R.string.nuvio_c_explore_your_sets).uppercase(),
                style = MaterialTheme.typography.labelSmall, color = NuvioTheme.colors.TextTertiary,
                modifier = Modifier.padding(start = 4.dp, top = 6.dp)
            )
            saved.forEach { s ->
                ExploreFilterRowShell(
                    label = s.name, value = "", set = s.name == inUse, compact = false, chevronRight = true,
                    onClick = { onLoad(s.name) },
                    onLongClick = { actionsFor = s.name }, // hold OK: the set's actions
                    trailing = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (s.name == inUse) Text(
                                stringResource(R.string.nuvio_c_explore_in_use), style = MaterialTheme.typography.labelSmall, color = Color(0xFF141210),
                                modifier = Modifier.background(accent, RoundedCornerShape(6.dp)).padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(summaryOf(s.filters), style = MaterialTheme.typography.bodySmall, color = NuvioTheme.colors.TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.width(210.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(counts[s.name]?.let { exploreNumber(it) } ?: "…", style = MaterialTheme.typography.titleSmall, color = accent, maxLines = 1)
                        }
                    }
                )
            }
        }
        Row(Modifier.fillMaxWidth().padding(top = 6.dp), horizontalArrangement = Arrangement.End) {
            ExploreDialogButton(stringResource(R.string.nuvio_c_spins_close), primary = true) { onDismiss() }
        }
    }
    if (naming) ExploreNameDialog(stringResource(R.string.nuvio_c_explore_save_current), "", onDone = { naming = false; onSave(it) }, onDismiss = { naming = false })
    renaming?.let { name ->
        ExploreNameDialog(stringResource(R.string.nuvio_c_explore_rename), name, onDone = { renaming = null; onRename(name, it) }, onDismiss = { renaming = null })
    }
    actionsFor?.let { name ->
        val button = remember { FocusRequester() }
        LaunchedEffect(name) { button.requestFocusAfterFrames() }
        NuvioDialog(onDismiss = { actionsFor = null }, title = name, width = 520.dp, contentSpacing = 10.dp) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.End)) {
                ExploreDialogButton(stringResource(R.string.nuvio_c_explore_rename), modifier = Modifier.focusRequester(button)) { actionsFor = null; renaming = name }
                ExploreDialogButton(stringResource(R.string.nuvio_c_explore_update)) { actionsFor = null; onUpdate(name) }
                ExploreDialogButton(stringResource(R.string.nuvio_c_explore_delete)) { actionsFor = null; onDelete(name) }
            }
        }
    }
}

/** Recent spins: the last 20 picks on this profile; OK opens the title. */
@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
internal fun ExploreHistoryDialog(
    entries: List<NuvioCSpinEntry77>,
    onOpen: (NuvioCSpinEntry77) -> Unit,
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
            Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()).padding(vertical = 2.dp),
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
                            model = e.poster, contentDescription = null, contentScale = ContentScale.Crop,
                            modifier = Modifier.size(width = 28.dp, height = 42.dp).background(Color.White.copy(alpha = 0.06f), RoundedCornerShape(4.dp))
                                .graphicsLayer { clip = true; this.shape = RoundedCornerShape(4.dp) }
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(e.name, style = MaterialTheme.typography.titleSmall, color = NuvioTheme.colors.TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            val kind = stringResource(if (e.type == "series") R.string.nuvio_c_explore_show else R.string.nuvio_c_explore_film)
                            Text(
                                listOf(exploreSpinWhen(context, e.at), kind).joinToString(" · "),
                                style = MaterialTheme.typography.bodySmall, color = NuvioTheme.colors.TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        val played = e.outcome == NuvioCSpinOutcome77.PLAYED
                        Text(
                            stringResource(when (e.outcome) {
                                NuvioCSpinOutcome77.PLAYED -> R.string.nuvio_c_spins_played
                                NuvioCSpinOutcome77.OPENED -> R.string.nuvio_c_spins_opened
                                NuvioCSpinOutcome77.SHUFFLED_PAST -> R.string.nuvio_c_spins_past
                            }),
                            style = MaterialTheme.typography.labelMedium,
                            color = if (played) NuvioTheme.focusRing.solidColor else NuvioTheme.colors.TextTertiary,
                            maxLines = 1
                        )
                    }
                }
            }
        }
        Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.End)) {
            if (entries.isNotEmpty()) ExploreDialogButton(stringResource(R.string.nuvio_c_spins_clear)) { onClear() }
            ExploreDialogButton(stringResource(R.string.nuvio_c_spins_close), primary = true, modifier = if (entries.isEmpty()) Modifier.focusRequester(first) else Modifier) { onDismiss() }
        }
    }
}

/** "Today 20:41" / "Yesterday 22:06" / "Sat 22:10" / "3 Dec 22:10". */
private fun exploreSpinWhen(context: android.content.Context, at: Long): String {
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
