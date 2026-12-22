package com.nuvio.tv.ui.screens.explore

// [fork] Nuvio C round 86 Explore polish (canvas "Nuvio C: Explore", P4 to P6): the Genres panel, the range popup
// for Year / Rating / Runtime (two end boxes, a track, quick picks, live count) and the full-screen All filters
// page (three columns in sections). Rows and chips are the ones in NuvioCExploreControls.kt.

import android.view.KeyEvent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.nuvio.tv.R
import com.nuvio.tv.data.nuvioc.NuvioCExploreFilterId
import com.nuvio.tv.data.nuvioc.NuvioCExploreFilters
import com.nuvio.tv.data.nuvioc.NuvioCExploreGenre
import com.nuvio.tv.data.nuvioc.NuvioCExploreQuickPick
import com.nuvio.tv.data.nuvioc.NuvioCExploreRegion
import com.nuvio.tv.data.nuvioc.NuvioCExploreType
import com.nuvio.tv.ui.components.NuvioDialog
import com.nuvio.tv.ui.screens.detail.requestFocusAfterFrames
import com.nuvio.tv.ui.theme.NuvioTheme
import kotlinx.coroutines.delay

/** Live count after a 400 ms pause, for a panel's footer ("3,812 films match"). */
@Composable
private fun rememberPanelCount(filters: NuvioCExploreFilters, type: NuvioCExploreType, countFor: suspend (NuvioCExploreFilters) -> Int?): Int? {
    var count by remember { mutableStateOf<Int?>(null) }
    LaunchedEffect(filters, type) {
        delay(400)
        count = runCatching { countFor(filters) }.getOrNull()
    }
    return count
}

@Composable
private fun PanelCountText(count: Int?, type: NuvioCExploreType, modifier: Modifier = Modifier) {
    val accent = NuvioTheme.focusRing.solidColor
    Text(
        if (count == null) buildAnnotatedString { append(stringResource(R.string.nuvio_c_refine_matches_counting)) }
        else buildAnnotatedString {
            withStyle(SpanStyle(color = accent, fontWeight = FontWeight.Bold, fontSize = 17.sp)) { append(exploreNumber(count)) }
            append(" " + if (count == 1) stringResource(R.string.nuvio_c_explore_match_line_short_one, exploreNoun(type, 1)) else stringResource(R.string.nuvio_c_explore_match_line_short, exploreNoun(type)))
        },
        style = MaterialTheme.typography.bodyMedium, color = NuvioTheme.colors.TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis,
        modifier = modifier
    )
}

/** Row of [n] equal cells; short rows are padded so every chip keeps its width. */
@Composable
private fun <T> ChipRows(items: List<T>, perRow: Int, cell: @Composable (T, Modifier) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        items.chunked(perRow).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { cell(it, Modifier.weight(1f)) }
                repeat(perRow - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

// ---- P4 Genres panel ---------------------------------------------------------------------------------------

@Composable
internal fun ExploreGenresPanel(
    filters: NuvioCExploreFilters,
    type: NuvioCExploreType,
    onChange: (NuvioCExploreFilters) -> Unit,
    countFor: suspend (NuvioCExploreFilters) -> Int?,
    onDismiss: () -> Unit
) {
    val first = remember { FocusRequester() }
    LaunchedEffect(Unit) { first.requestFocusAfterFrames() }
    val count = rememberPanelCount(filters, type, countFor)
    val genres = NuvioCExploreGenre.entries.filter { it.id(type.movie) != null }
    val firstFocus = genres.indexOfFirst { it.key in filters.genres }.takeIf { it >= 0 } ?: 0
    NuvioDialog(usePlatformDefaultWidth = false, onDismiss = onDismiss, title = exploreFilterName(NuvioCExploreFilterId.GENRES), width = 760.dp, contentSpacing = 10.dp) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(R.string.nuvio_c_explore_genres_with), style = MaterialTheme.typography.bodyMedium, color = NuvioTheme.colors.TextSecondary, maxLines = 1)
            Spacer(Modifier.width(4.dp))
            ExploreChoiceChip(stringResource(R.string.nuvio_c_explore_genres_any_of), picked = !filters.genresAll, onClick = { onChange(filters.copy(genresAll = false)) }, modifier = Modifier.width(140.dp))
            ExploreChoiceChip(stringResource(R.string.nuvio_c_explore_genres_all_of), picked = filters.genresAll, onClick = { onChange(filters.copy(genresAll = true)) }, modifier = Modifier.width(140.dp))
        }
        ExploreCaption(stringResource(R.string.nuvio_c_explore_quick_picks_fill), Modifier.padding(top = 4.dp))
        val quick = NuvioCExploreQuickPick.matching(filters.genres.toSet(), filters.genresAll)
        ChipRows(NuvioCExploreQuickPick.entries, 4) { q, m ->
            ExploreChoiceChip(exploreQuickPickLabel(q), picked = quick == q, onClick = { onChange(if (quick == q) filters.withGenres(emptyList(), all = false) else filters.withQuickPick(q)) }, modifier = m)
        }
        ExploreCaption(stringResource(R.string.nuvio_c_explore_genres_picked, filters.genres.size), Modifier.padding(top = 4.dp))
        val indexed = genres.withIndex().toList()
        ChipRows(indexed, 5) { (i, g), m ->
            val left = g.key in filters.leaveGenres
            ExploreChoiceChip(
                exploreGenreLabel(g), picked = g.key in filters.genres, enabled = !left,
                onClick = { onChange(filters.withGenres(if (g.key in filters.genres) filters.genres - g.key else filters.genres + g.key)) },
                modifier = if (i == firstFocus) m.focusRequester(first) else m
            )
        }
        Row(Modifier.fillMaxWidth().padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            PanelCountText(count, type, Modifier.weight(1f))
            ExploreDialogButton(stringResource(R.string.nuvio_c_explore_clear)) { onChange(filters.withGenres(emptyList(), all = false)) }
            ExploreDialogButton(stringResource(R.string.nuvio_c_explore_done), primary = true) { onDismiss() }
        }
    }
}

// ---- P5 range popup (Year, Rating, Runtime) -------------------------------------------------------------

private data class RangePreset(val label: String, val from: Float?, val to: Float?)

@Composable
private fun rangePresets(id: NuvioCExploreFilterId): List<RangePreset> {
    val y = java.time.LocalDate.now().year.toFloat()
    return when (id) {
        NuvioCExploreFilterId.YEAR -> listOf(
            RangePreset(stringResource(R.string.nuvio_c_explore_y_this), y, null),
            RangePreset(stringResource(R.string.nuvio_c_explore_y_last5), y - 4, null),
            RangePreset(stringResource(R.string.nuvio_c_explore_y_decade, 2010), 2010f, 2019f),
            RangePreset(stringResource(R.string.nuvio_c_explore_y_decade, 2000), 2000f, 2009f),
            RangePreset(stringResource(R.string.nuvio_c_explore_y_decade, 1990), 1990f, 1999f),
            RangePreset(stringResource(R.string.nuvio_c_explore_y_before80), null, 1979f)
        )
        NuvioCExploreFilterId.RATING -> listOf(
            RangePreset(stringResource(R.string.nuvio_c_explore_r_plus, "6.0"), 6f, null),
            RangePreset(stringResource(R.string.nuvio_c_explore_r_plus, "7.0"), 7f, null),
            RangePreset(stringResource(R.string.nuvio_c_explore_r_plus, "8.0"), 8f, null),
            RangePreset(stringResource(R.string.nuvio_c_explore_r_top), 8.5f, null)
        )
        else -> listOf(
            RangePreset(stringResource(R.string.nuvio_c_explore_rt_under90), null, 90f),
            RangePreset(stringResource(R.string.nuvio_c_explore_rt_90_120), 90f, 120f),
            RangePreset(stringResource(R.string.nuvio_c_explore_rt_over2), 120f, null)
        )
    }
}

private fun applyPreset(id: NuvioCExploreFilterId, f: NuvioCExploreFilters, p: RangePreset): NuvioCExploreFilters = when (id) {
    NuvioCExploreFilterId.YEAR -> f.copy(yearFrom = p.from?.toInt(), yearTo = p.to?.toInt())
    NuvioCExploreFilterId.RATING -> f.copy(ratingFrom = p.from, ratingTo = p.to)
    else -> f.copy(runtimeFrom = p.from?.toInt(), runtimeTo = p.to?.toInt())
}

private fun presetPicked(id: NuvioCExploreFilterId, f: NuvioCExploreFilters, p: RangePreset): Boolean = when (id) {
    NuvioCExploreFilterId.YEAR -> f.yearFrom == p.from?.toInt() && f.yearTo == p.to?.toInt()
    NuvioCExploreFilterId.RATING -> f.ratingFrom == p.from && f.ratingTo == p.to
    else -> f.runtimeFrom == p.from?.toInt() && f.runtimeTo == p.to?.toInt()
}

private fun stopText(id: NuvioCExploreFilterId, v: Float): String = when (id) {
    NuvioCExploreFilterId.YEAR -> v.toInt().toString()
    NuvioCExploreFilterId.RATING -> exploreRatingText(v)
    else -> "${v.toInt()} min"
}

@Composable
internal fun ExploreRangePanel(
    id: NuvioCExploreFilterId,
    filters: NuvioCExploreFilters,
    type: NuvioCExploreType,
    onChange: (NuvioCExploreFilters) -> Unit,
    countFor: suspend (NuvioCExploreFilters) -> Int?,
    onDismiss: () -> Unit
) {
    val ends = remember { FocusRequester() }
    LaunchedEffect(Unit) { ends.requestFocusAfterFrames() }
    val range = exploreRangeOf(id, filters, type)
    var active by remember { mutableStateOf(0) }
    var focused by remember { mutableStateOf(false) }
    val count = rememberPanelCount(filters, type, countFor)
    NuvioDialog(usePlatformDefaultWidth = false, onDismiss = onDismiss, title = exploreFilterName(id), subtitle = stringResource(R.string.nuvio_c_explore_range_keys), width = 580.dp, contentSpacing = 12.dp) {
        // the two ends: one focus stop; Left / Right moves the active end (held: bigger steps), OK switches ends
        Row(
            Modifier.fillMaxWidth().focusRequester(ends).onFocusChanged { focused = it.isFocused }
                .onPreviewKeyEvent { e ->
                    val n = e.nativeKeyEvent
                    if (n.action != KeyEvent.ACTION_DOWN) return@onPreviewKeyEvent false
                    when (n.keyCode) {
                        KeyEvent.KEYCODE_DPAD_LEFT, KeyEvent.KEYCODE_DPAD_RIGHT -> {
                            val dir = if (n.keyCode == KeyEvent.KEYCODE_DPAD_LEFT) -1 else 1
                            val step = if (n.repeatCount > 0) (if (id == NuvioCExploreFilterId.YEAR) 5 else 2) else 1
                            val next = if (active == 0) range.copy(from = (range.from + dir * step).coerceIn(0, range.to))
                                else range.copy(to = (range.to + dir * step).coerceIn(range.from, range.stops.lastIndex))
                            if (next != range) onChange(exploreApplyRange(id, filters, next))
                            true // held keys stop at the ends
                        }
                        KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER, KeyEvent.KEYCODE_NUMPAD_ENTER -> {
                            if (n.repeatCount == 0) active = 1 - active
                            true
                        }
                        else -> false
                    }
                }
                .focusable(),
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            RangeEnd(stringResource(R.string.nuvio_c_explore_from), if (range.from == 0) null else stopText(id, range.stops[range.from]), focused && active == 0, Modifier.weight(1f))
            RangeEnd(stringResource(R.string.nuvio_c_explore_to), if (range.to == range.stops.lastIndex) null else stopText(id, range.stops[range.to]), focused && active == 1, Modifier.weight(1f))
        }
        Column {
            ExploreSliderTrack(range.frac(range.from), range.frac(range.to), active, focused, Modifier.fillMaxWidth())
            Row(Modifier.fillMaxWidth().padding(top = 2.dp)) {
                // [fork] round 86b: just the two ends (the in-between stops read as odd numbers, e.g. 6.5)
                val last = range.stops.lastIndex
                Text(stopText(id, range.stops[0]), style = MaterialTheme.typography.labelSmall, color = NuvioTheme.colors.TextTertiary, maxLines = 1, modifier = Modifier.weight(1f))
                Text(stopText(id, range.stops[last]), style = MaterialTheme.typography.labelSmall, color = NuvioTheme.colors.TextTertiary, maxLines = 1)
            }
        }
        ExploreCaption(stringResource(R.string.nuvio_c_explore_quick_picks))
        val presets = rangePresets(id)
        ChipRows(presets, if (presets.size > 4) 3 else presets.size) { p, m ->
            val on = presetPicked(id, filters, p)
            ExploreChoiceChip(p.label, picked = on, onClick = { onChange(if (on) filters.without(id) else applyPreset(id, filters, p)) }, modifier = m)
        }
        Row(Modifier.fillMaxWidth().padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            PanelCountText(count, type, Modifier.weight(1f))
            ExploreDialogButton(stringResource(when (id) {
                NuvioCExploreFilterId.YEAR -> R.string.nuvio_c_explore_any_year
                NuvioCExploreFilterId.RATING -> R.string.nuvio_c_explore_any_rating
                else -> R.string.nuvio_c_explore_any_length
            })) { onChange(filters.without(id)) }
            ExploreDialogButton(stringResource(R.string.nuvio_c_explore_done), primary = true) { onDismiss() }
        }
    }
}

@Composable
private fun RangeEnd(caption: String, value: String?, ring: Boolean, modifier: Modifier) {
    val shape = RoundedCornerShape(14.dp)
    Column(
        modifier.height(76.dp)
            .background(if (ring) NuvioTheme.colors.FocusBackground else Color.White.copy(alpha = 0.06f), shape)
            .then(if (ring) Modifier.border(NuvioTheme.focusRing.border(2.dp), shape) else Modifier.border(NuvioTheme.spacing.hairline, NuvioTheme.colors.Border, shape))
            .padding(horizontal = 18.dp),
        verticalArrangement = Arrangement.Center
    ) {
        ExploreCaption(caption)
        Text(
            value ?: stringResource(R.string.nuvio_c_explore_no_limit),
            style = if (value != null) MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold) else MaterialTheme.typography.titleMedium,
            color = if (value != null) NuvioTheme.colors.TextPrimary else NuvioTheme.colors.TextSecondary,
            maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 2.dp)
        )
    }
}

// ---- P6 All filters: full screen, three columns -------------------------------------------------------------

@Composable
internal fun ExploreAllFiltersPage(
    filters: NuvioCExploreFilters,
    type: NuvioCExploreType,
    region: NuvioCExploreRegion,
    undoClear: Boolean,
    onChange: (NuvioCExploreFilters) -> Unit,
    onClearAll: () -> Unit,
    onUndo: () -> Unit,
    countFor: suspend (NuvioCExploreFilters) -> Int?,
    onSearch: (String) -> Unit,
    onOpenPanel: (NuvioCExploreFilterId) -> Unit,
    onDismiss: () -> Unit
) {
    val first = remember { FocusRequester() }
    val undoFocus = remember { FocusRequester() }
    LaunchedEffect(Unit) { first.requestFocusAfterFrames() }
    LaunchedEffect(undoClear) { if (undoClear) undoFocus.requestFocusAfterFrames() }
    val count = rememberPanelCount(filters, type, countFor)
    var ready by remember { mutableStateOf(false) }
    val a94 = com.nuvio.tv.NuvioCFeatures.EXPLORE_ALL_ALIGN_94
    val rowH = if (a94) 48.dp else null
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Box(
            Modifier.fillMaxSize().background(NuvioTheme.colors.Background.copy(alpha = if (a94) 1f else 0.97f)) // [fork] round 94: solid, nothing shows through
                .onPreviewKeyEvent { e ->
                    // the OK that opened this page must not also press the first row (NuvioDialog's gate)
                    val n = e.nativeKeyEvent
                    val select = n.keyCode == KeyEvent.KEYCODE_DPAD_CENTER || n.keyCode == KeyEvent.KEYCODE_ENTER || n.keyCode == KeyEvent.KEYCODE_NUMPAD_ENTER
                    if (select && n.action == KeyEvent.ACTION_DOWN && n.repeatCount == 0) ready = true
                    select && !ready
                }
        ) {
            Column(Modifier.fillMaxSize().padding(start = com.nuvio.tv.ui.components.nuvioCPageSide105, end = com.nuvio.tv.ui.components.nuvioCPageSide105, top = 26.dp, bottom = 22.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    Text(stringResource(R.string.nuvio_c_explore_all_filters), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = NuvioTheme.colors.TextPrimary, maxLines = 1)
                    Text(stringResource(R.string.nuvio_c_explore_changes_apply), style = MaterialTheme.typography.bodyMedium, color = NuvioTheme.colors.TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                    PanelCountText(count, type)
                }
                Spacer(Modifier.height(10.dp))
                // [fork] round 97 EXPLORE_ALL_BANDS_97 (F1): two bands, so every heading sits on one line
                if (com.nuvio.tv.NuvioCFeatures.EXPLORE_ALL_BANDS_97) {
                    val row: @Composable ColumnScope.(NuvioCExploreFilterId, Boolean) -> Unit = { id, isFirst ->
                        ExploreFilterRow(
                            id = id, filters = filters, type = type, region = region, compact = true, inlineRange = false,
                            onChange = onChange, onSearch = onSearch, onOpenRange = onOpenPanel,
                            modifier = if (isFirst) Modifier.focusRequester(first) else Modifier, height = 48.dp
                        )
                    }
                    val colMod = Modifier.fillMaxHeight()
                    Row(Modifier.fillMaxWidth().height(androidx.compose.foundation.layout.IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        Column(Modifier.weight(1f).then(colMod), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Section(stringResource(R.string.nuvio_c_explore_sec_what))
                            row(NuvioCExploreFilterId.POOL, true); row(NuvioCExploreFilterId.GENRES, false); row(NuvioCExploreFilterId.THEME, false); row(NuvioCExploreFilterId.LEAVE_OUT, false)
                        }
                        Column(Modifier.weight(1f).then(colMod), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Section(stringResource(R.string.nuvio_c_explore_sec_when))
                            row(NuvioCExploreFilterId.YEAR, false); row(NuvioCExploreFilterId.RATING, false); row(NuvioCExploreFilterId.RUNTIME, false); row(NuvioCExploreFilterId.AGE, false)
                        }
                        Column(Modifier.weight(1f).then(colMod), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Section(stringResource(R.string.nuvio_c_explore_sec_availability))
                            row(NuvioCExploreFilterId.WHERE, false); row(NuvioCExploreFilterId.AT_HOME, false); row(NuvioCExploreFilterId.HIDE_LIBRARY, false); row(NuvioCExploreFilterId.STATUS, false)
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(Modifier.fillMaxWidth().height(androidx.compose.foundation.layout.IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        Column(Modifier.weight(1f).then(colMod), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Section(stringResource(R.string.nuvio_c_explore_sec_where_from))
                            row(NuvioCExploreFilterId.LANGUAGE, false); row(NuvioCExploreFilterId.ORIGIN, false)
                        }
                        Column(Modifier.weight(1f).then(colMod), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Section(stringResource(R.string.nuvio_c_explore_sec_who))
                            row(NuvioCExploreFilterId.PEOPLE, false); row(NuvioCExploreFilterId.STUDIO, false)
                        }
                        Column(Modifier.weight(1f).then(colMod), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Section(" ") // keeps the box level with the rows beside it
                            val set = filters.setIds(type).size
                            Column(
                                Modifier.fillMaxWidth().weight(1f)
                                    .border(NuvioTheme.spacing.hairline, NuvioTheme.colors.Border, RoundedCornerShape(12.dp))
                                    .padding(horizontal = 14.dp, vertical = 12.dp)
                            ) {
                                ExploreCaption(stringResource(R.string.nuvio_c_explore_now_set, set))
                                Text(
                                    if (set == 0) stringResource(R.string.nuvio_c_explore_nothing_set) else exploreSummary(filters, type, ""),
                                    style = MaterialTheme.typography.bodyMedium, color = NuvioTheme.colors.TextSecondary,
                                    maxLines = 3, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 6.dp)
                                )
                            }
                        }
                    }
                } else
                // [fork] round 94 EXPLORE_ALL_ALIGN_94: the three columns share top and bottom (intrinsic height)
                Row(
                    if (a94) Modifier.fillMaxWidth().height(androidx.compose.foundation.layout.IntrinsicSize.Min) else Modifier.fillMaxWidth().weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    val row: @Composable ColumnScope.(NuvioCExploreFilterId, Boolean) -> Unit = { id, isFirst ->
                        ExploreFilterRow(
                            id = id, filters = filters, type = type, region = region, compact = true, inlineRange = false,
                            onChange = onChange, onSearch = onSearch, onOpenRange = onOpenPanel,
                            modifier = if (isFirst) Modifier.focusRequester(first) else Modifier, height = rowH
                        )
                    }
                    Column(Modifier.weight(1f).then(if (a94) Modifier.fillMaxHeight() else Modifier), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Section(stringResource(R.string.nuvio_c_explore_sec_what))
                        row(NuvioCExploreFilterId.POOL, true); row(NuvioCExploreFilterId.GENRES, false); row(NuvioCExploreFilterId.THEME, false); row(NuvioCExploreFilterId.LEAVE_OUT, false)
                        Section(stringResource(R.string.nuvio_c_explore_sec_where_from))
                        row(NuvioCExploreFilterId.LANGUAGE, false); row(NuvioCExploreFilterId.ORIGIN, false)
                    }
                    Column(Modifier.weight(1f).then(if (a94) Modifier.fillMaxHeight() else Modifier), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Section(stringResource(R.string.nuvio_c_explore_sec_when))
                        row(NuvioCExploreFilterId.YEAR, false); row(NuvioCExploreFilterId.RATING, false); row(NuvioCExploreFilterId.RUNTIME, false)
                        Section(stringResource(R.string.nuvio_c_explore_sec_who))
                        row(NuvioCExploreFilterId.PEOPLE, false); row(NuvioCExploreFilterId.STUDIO, false); row(NuvioCExploreFilterId.AGE, false)
                    }
                    val colMod = if (a94) Modifier.fillMaxHeight() else Modifier
                    Column(Modifier.weight(1f).then(colMod), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Section(stringResource(R.string.nuvio_c_explore_sec_availability))
                        if (a94) {
                            row(NuvioCExploreFilterId.WHERE, false); row(NuvioCExploreFilterId.AT_HOME, false); row(NuvioCExploreFilterId.HIDE_LIBRARY, false)
                            Section(stringResource(R.string.nuvio_c_explore_sec_shows_only))
                            row(NuvioCExploreFilterId.STATUS, false)
                        } else {
                            row(NuvioCExploreFilterId.STATUS, false); row(NuvioCExploreFilterId.WHERE, false); row(NuvioCExploreFilterId.AT_HOME, false); row(NuvioCExploreFilterId.HIDE_LIBRARY, false)
                        }
                        // what is set now, in words
                        val set = filters.setIds(type).size
                        val dash = NuvioTheme.colors.Border
                        Column(
                            Modifier.fillMaxWidth().then(if (a94) Modifier.padding(top = 6.dp).weight(1f) else Modifier.padding(top = 10.dp))
                                .border(NuvioTheme.spacing.hairline, dash, RoundedCornerShape(12.dp))
                                .padding(horizontal = 14.dp, vertical = 12.dp)
                        ) {
                            ExploreCaption(stringResource(R.string.nuvio_c_explore_now_set, set))
                            Text(
                                if (set == 0) stringResource(R.string.nuvio_c_explore_nothing_set) else exploreSummary(filters, type, ""),
                                style = MaterialTheme.typography.bodyMedium, color = NuvioTheme.colors.TextSecondary,
                                maxLines = 4, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 6.dp)
                            )
                        }
                    }
                }
                if (a94 || com.nuvio.tv.NuvioCFeatures.EXPLORE_ALL_BANDS_97) Spacer(Modifier.weight(1f))
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(stringResource(R.string.nuvio_c_explore_hold_clears), style = MaterialTheme.typography.bodySmall, color = NuvioTheme.colors.TextTertiary, maxLines = 1, modifier = Modifier.weight(1f))
                    if (undoClear) ExploreDialogButton(stringResource(R.string.nuvio_c_explore_undo_clear), modifier = Modifier.focusRequester(undoFocus)) { onUndo() }
                    else ExploreDialogButton(stringResource(R.string.nuvio_c_refine_clear_all)) { onClearAll() }
                    ExploreDialogButton(stringResource(R.string.nuvio_c_explore_done), primary = true) { onDismiss() }
                }
            }
        }
    }
}

@Composable
private fun Section(text: String) {
    ExploreCaption(text, Modifier.padding(top = 6.dp, bottom = 2.dp))
}
