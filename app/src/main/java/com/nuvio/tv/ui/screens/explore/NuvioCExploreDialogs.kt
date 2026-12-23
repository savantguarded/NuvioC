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
import androidx.compose.material.icons.automirrored.filled.Undo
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
 * One filter row. A list row opens its list; Genres opens its panel and Year / Rating / Runtime their range popup
 * (round 86, everywhere, through [onOpenRange]); a switch row flips on OK. A row for the other type is greyed.
 * [fork] round 86 EXPLORE_HOLD_CLEAR: hold OK on a set row clears just that filter.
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
    accentValue: Boolean = false,
    height: androidx.compose.ui.unit.Dp? = null // [fork] round 94: All filters rows
) {
    val applies = id.applies(type)
    val set = filters.isSet(id) && applies
    val clear: (() -> Unit)? = if (com.nuvio.tv.NuvioCFeatures.EXPLORE_HOLD_CLEAR && set) ({ onChange(filters.without(id)) }) else null
    val panel = exploreEditOf(id) == ExploreEdit.RANGE || (id == NuvioCExploreFilterId.GENRES && com.nuvio.tv.NuvioCFeatures.EXPLORE_GENRES_PANEL)
    when {
        panel -> ExploreFilterRowShell(
            label = exploreFilterName(id), value = exploreValue(id, filters, type), set = set, compact = compact, height = height,
            enabled = applies, onClick = { if (applies) onOpenRange(id) }, onLongClick = clear, modifier = modifier,
            accentValue = accentValue, chevronRight = true
        )
        exploreEditOf(id) == ExploreEdit.TOGGLE -> {
            val on = filters.isSet(id)
            ExploreFilterRowShell(
                label = exploreFilterName(id), value = exploreValue(id, filters, type), set = set, compact = compact, height = height,
                enabled = applies, hint = exploreHint(id, filters, region), showChevron = false,
                onClick = { onChange(if (filters.isSet(id)) filters.without(id) else when (id) {
                    NuvioCExploreFilterId.AT_HOME -> filters.copy(atHome = true)
                    else -> filters.copy(hideLibrary = true)
                }) },
                trailing = { ExploreSwitch(on) },
                modifier = modifier
            )
        }
        else -> {
            var expanded by remember { mutableStateOf(false) }
            var size by remember { mutableStateOf(IntSize.Zero) }
            Box(modifier) {
                ExploreFilterRowShell(
                    label = exploreFilterName(id), value = exploreValue(id, filters, type), set = set, compact = compact, height = height,
                    enabled = applies, hint = exploreHint(id, filters, region), accentValue = accentValue,
                    onClick = { expanded = true }, onLongClick = clear, onSize = { size = it }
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

/** [fork] round 86: the on / off switch of a switch row (accent when on). */
@Composable
internal fun ExploreSwitch(on: Boolean) {
    Box(
        Modifier.size(width = 36.dp, height = 20.dp)
            .background(if (on) NuvioTheme.colors.Secondary else Color.White.copy(alpha = 0.2f), RoundedCornerShape(50))
            .padding(2.dp),
        contentAlignment = if (on) Alignment.CenterEnd else Alignment.CenterStart
    ) { Box(Modifier.size(16.dp).background(Color.White, RoundedCornerShape(50))) }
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
    NuvioDialog(usePlatformDefaultWidth = false, onDismiss = onDismiss, title = title, subtitle = stringResource(R.string.nuvio_c_explore_search_sub), width = 560.dp, contentSpacing = 10.dp) {
        val shape = RoundedCornerShape(16.dp)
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
            Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()).padding(horizontal = 3.dp, vertical = 6.dp), // [fork] round 86: room for the focus ring
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (busy && results.isEmpty()) Text(stringResource(R.string.nuvio_c_refine_matches_counting), style = MaterialTheme.typography.bodySmall, color = NuvioTheme.colors.TextTertiary)
            results.forEach { r ->
                val on = picked.any { it.id == r.id }
                ExploreFilterRowShell(
                    label = r.name, value = "", set = on, compact = false, onClick = { onToggle(r) }, showChevron = false,
                    trailing = { Box(Modifier.size(18.dp)) { if (on) Icon(Icons.Default.Check, contentDescription = null, tint = NuvioTheme.focusRing.solidColor, modifier = Modifier.size(18.dp)) } }
                )
            }
        }
        Row(Modifier.fillMaxWidth().padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(
                if (picked.isEmpty()) "" else stringResource(R.string.nuvio_c_explore_picked_n, picked.size) + ": " + picked.joinToString(", ") { it.name },
                style = MaterialTheme.typography.bodySmall, color = NuvioTheme.colors.TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f)
            )
            ExploreDialogButton(stringResource(R.string.nuvio_c_explore_done), primary = true) { onDismiss() }
        }
    }
}

private val SAVED_COUNT_W = 72.dp

/** A name for a filter set (Save, Rename). */
@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
internal fun ExploreNameDialog(title: String, initial: String, onDone: (String) -> Unit, onDismiss: () -> Unit) {
    val input = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    var text by remember { mutableStateOf(initial) }
    LaunchedEffect(Unit) { input.requestFocusAfterFrames(); keyboard?.show() }
    NuvioDialog(usePlatformDefaultWidth = false, onDismiss = onDismiss, title = title, width = 520.dp, contentSpacing = 10.dp) {
        val shape = RoundedCornerShape(16.dp)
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
    onDismiss: () -> Unit,
    deleted: String? = null,
    onUndo: () -> Unit = {}
) {
    val first = remember { FocusRequester() }
    val undoFocus = remember { FocusRequester() }
    LaunchedEffect(deleted) { if (deleted != null) undoFocus.requestFocusAfterFrames() }
    LaunchedEffect(Unit) { first.requestFocusAfterFrames() }
    var naming by remember { mutableStateOf(false) }
    var actionsFor by remember { mutableStateOf<String?>(null) }
    var renaming by remember { mutableStateOf<String?>(null) }
    val accent = NuvioTheme.focusRing.solidColor
    // [fork] round 86b EXPLORE_SAVED_V86: the panel look of Genres / range (captions, two-line rows, footer hint),
    // wide enough that nothing is cut; the summary is each row's second line, the count a fixed right-hand column.
    NuvioDialog(usePlatformDefaultWidth = false, onDismiss = onDismiss, title = stringResource(R.string.nuvio_c_explore_saved_title), width = 680.dp, contentSpacing = 10.dp) {
        Column(
            Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()).padding(horizontal = 3.dp, vertical = 4.dp), // room for the focus ring
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ExploreCaption(stringResource(R.string.nuvio_c_explore_save_sec))
            ExploreFilterRowShell(
                label = stringResource(R.string.nuvio_c_explore_save_current),
                hint = currentSummary,
                value = "", set = false, compact = false, height = 58.dp, showChevron = false,
                onClick = { naming = true },
                modifier = Modifier.focusRequester(first),
                trailing = { Icon(Icons.Default.Add, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp)) }
            )
            ExploreCaption(stringResource(R.string.nuvio_c_explore_your_sets_n, saved.size), Modifier.padding(top = 6.dp))
            if (deleted != null) ExploreFilterRowShell(
                label = stringResource(R.string.nuvio_c_explore_undo_deleted, deleted), value = "", set = false, compact = false,
                onClick = onUndo, modifier = Modifier.focusRequester(undoFocus), showChevron = false,
                trailing = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.AutoMirrored.Filled.Undo, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.nuvio_c_activity_undo), style = MaterialTheme.typography.titleSmall, color = accent, maxLines = 1)
                    }
                }
            )
            if (saved.isEmpty() && deleted == null) Text(
                stringResource(R.string.nuvio_c_explore_no_sets), style = MaterialTheme.typography.bodyMedium, color = NuvioTheme.colors.TextTertiary,
                modifier = Modifier.padding(start = 4.dp, top = 2.dp, bottom = 4.dp)
            )
            saved.forEach { s ->
                ExploreFilterRowShell(
                    label = s.name, hint = summaryOf(s.filters), value = "", set = s.name == inUse, compact = false, height = 58.dp, chevronRight = true,
                    onClick = { onLoad(s.name) },
                    onLongClick = { actionsFor = s.name }, // hold OK: the set's actions
                    trailing = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (s.name == inUse) Text(
                                stringResource(R.string.nuvio_c_explore_in_use), style = MaterialTheme.typography.labelSmall, color = NuvioTheme.colors.OnSecondary,
                                maxLines = 1, modifier = Modifier.padding(end = 10.dp).background(accent, RoundedCornerShape(6.dp)).padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                            Text(counts[s.name]?.let { exploreNumber(it) } ?: "…", style = MaterialTheme.typography.titleSmall, color = accent, maxLines = 1,
                                textAlign = androidx.compose.ui.text.style.TextAlign.End, modifier = Modifier.width(SAVED_COUNT_W))
                        }
                    }
                )
            }
        }
        Row(Modifier.fillMaxWidth().padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.nuvio_c_explore_saved_sub), style = MaterialTheme.typography.bodySmall, color = NuvioTheme.colors.TextTertiary, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
            ExploreDialogButton(stringResource(R.string.nuvio_c_explore_done), primary = true) { onDismiss() }
        }
    }
    if (naming) ExploreNameDialog(stringResource(R.string.nuvio_c_explore_save_current), "", onDone = { naming = false; onSave(it) }, onDismiss = { naming = false })
    renaming?.let { name ->
        ExploreNameDialog(stringResource(R.string.nuvio_c_explore_rename), name, onDone = { renaming = null; onRename(name, it) }, onDismiss = { renaming = null })
    }
    actionsFor?.let { name ->
        val button = remember { FocusRequester() }
        LaunchedEffect(name) { button.requestFocusAfterFrames() }
        NuvioDialog(usePlatformDefaultWidth = false, onDismiss = { actionsFor = null }, title = name, width = 520.dp, contentSpacing = 10.dp) {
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
        usePlatformDefaultWidth = false, // [fork] round 86b: the platform's default width capped Explore's popups (~440 dp), cutting text
        onDismiss = onDismiss,
        title = stringResource(R.string.nuvio_c_spins_title),
        subtitle = stringResource(if (entries.isEmpty()) R.string.nuvio_c_spins_empty else R.string.nuvio_c_spins_sub),
        width = 540.dp,
        contentSpacing = 8.dp
    ) {
        Column(
            Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()).padding(horizontal = 3.dp, vertical = 6.dp), // [fork] round 86: room for the focus ring
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            entries.forEachIndexed { i, e ->
                val shape = RoundedCornerShape(16.dp)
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
                            maxLines = 1, textAlign = androidx.compose.ui.text.style.TextAlign.End, modifier = Modifier.width(96.dp)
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
