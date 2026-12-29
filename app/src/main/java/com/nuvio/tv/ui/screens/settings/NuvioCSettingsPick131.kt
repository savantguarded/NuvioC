package com.nuvio.tv.ui.screens.settings

// [fork] Nuvio C round 131 SETTINGS_MAP_131: the new Settings shows official's own sections and ours, unchanged, in new places.
// A page names a section and which of its rows it takes (NuvioCSettingsMap131.kt); the shared row composables ask here whether
// they are wanted and draw nothing if not. Nothing about how a setting is stored or synced is touched.

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.Measured
import androidx.compose.ui.layout.VerticalAlignmentLine
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Text
import com.nuvio.tv.NuvioCFeatures
import com.nuvio.tv.ui.screens.detail.requestFocusAfterFrames
import com.nuvio.tv.ui.theme.NuvioTheme

/**
 * Which rows of a section the page around it shows: [only] these, or all but [not]. With [cards] the names in [only] are cards,
 * shown whole. [flow]: the page scrolls, so what is in it doesn't.
 */
internal class Pick131(val only: Set<String>? = null, val not: Set<String> = emptySet(), val cards: Boolean = false, val flow: Boolean = true) {
    fun shows(text: String) = if (only != null) text in only else text !in not
}

/** Null outside the new pages: Essential mode and the screens that still open on their own draw everything. */
internal val LocalPick131 = compositionLocalOf<Pick131?> { null }

/** Names of rows that are new, and of those this TV keeps for itself. */
internal class Marks131(val new: Set<String> = emptySet(), val local: Set<String> = emptySet())
internal val LocalMarks131 = compositionLocalOf { Marks131() }

/** The row a search result points at: it takes the focus once. */
internal class Target131(val title: String, val done: () -> Unit) { /** Round 133: the row is there. */ var reached = false }
internal val LocalTarget131 = compositionLocalOf<Target131?> { null }

/** The row that led out of Settings and what asks for the focus on the way back. */
internal val LocalReturn131 = compositionLocalOf<Pair<String, FocusRequester>?> { null }

/** Opens another page of the new Settings by its id. */
internal val LocalOpen131 = compositionLocalOf<(String) -> Unit> { {} }

@Composable
@ReadOnlyComposable
internal fun nuvioCShows131(text: String): Boolean = LocalPick131.current?.shows(text) ?: true

/** For what has no name to go by (pictures, cards to choose from): only where the section is at home. */
@Composable
@ReadOnlyComposable
internal fun nuvioCWhole131(): Boolean = LocalPick131.current?.only == null

@Composable
@ReadOnlyComposable
internal fun nuvioCFlow131(): Boolean = LocalPick131.current?.flow == true

/** The one new look of rows, pages and windows; official's Zen and Horizon keep their own. */
@Composable
@ReadOnlyComposable
internal fun nuvioCLook131(): Boolean = NuvioCFeatures.SETTINGS_LOOK_131 && !isFlatSettingsStyle()

@Composable
internal fun Modifier.nuvioCTarget131(title: String): Modifier {
    val row = this.nuvioCPanelRow132() // round 132
    val back = LocalReturn131.current
    if (back != null && back.first == title) return row.focusRequester(back.second)
    val target = LocalTarget131.current
    if (target == null || target.title != title) return row
    val here = remember { FocusRequester() }
    LaunchedEffect(target) { target.reached = true; here.requestFocusAfterFrames(); target.done() }
    return row.focusRequester(here)
}

/** "New", and "This TV only", after a row's name. */
@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
internal fun RowMarks131(title: String) {
    val marks = LocalMarks131.current
    if (title in marks.new) Text(
        "New", Modifier.padding(start = 8.dp).background(NuvioTheme.colors.Secondary, RoundedCornerShape(4.dp)).padding(horizontal = 6.dp, vertical = 1.dp),
        fontSize = 10.sp, lineHeight = 13.sp, fontWeight = FontWeight.SemiBold, color = NuvioTheme.colors.OnSecondary, maxLines = 1
    )
    if (title in marks.local) Text("This TV only", Modifier.padding(start = 9.dp), fontSize = 11.sp, lineHeight = 14.sp, color = NuvioTheme.colors.TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
}

// ---- what a page is laid out with ----

private object InColumn131 : ColumnScope {
    override fun Modifier.weight(weight: Float, fill: Boolean): Modifier = this
    override fun Modifier.align(alignment: Alignment.Horizontal): Modifier = this
    override fun Modifier.alignBy(alignmentLine: VerticalAlignmentLine): Modifier = this
    override fun Modifier.alignBy(alignmentLineBlock: (Measured) -> Int): Modifier = this
}

/** One under the other, with [gap] only between things that have a height: a card none of whose rows are wanted leaves no hole. */
@Composable
internal fun PickColumn131(modifier: Modifier = Modifier, gap: Dp = 5.dp, content: @Composable ColumnScope.() -> Unit) {
    val panels = nuvioCPanels132()
    val own = remember { Joins132() } // round 132: what this column looks like from the one around it
    Layout(content = { InColumn131.content() }, modifier = if (panels) own.then(modifier) else modifier) { list, constraints ->
        val inner = constraints.copy(minWidth = 0, minHeight = 0, maxHeight = Constraints.Infinity)
        val placed = list.map { it.measure(inner) }
        val space = gap.roundToPx()
        val wide = 14.dp.roundToPx()
        var y = 0
        var above: Joins132? = null
        var some = false
        val tops = placed.mapIndexed { i, p ->
            if (p.height == 0) y else {
                val here = list[i].parentData as? Joins132
                // round 132: rows close together, so that their panel holds; more room round anything else
                if (some) y += if (!panels || above?.last == true && here?.first == true) space else wide
                if (!some) own.first = here?.first == true
                own.last = here?.last == true
                above = here; some = true
                y.also { y += p.height }
            }
        }
        val width = if (constraints.hasBoundedWidth) constraints.maxWidth else placed.maxOfOrNull { it.width } ?: 0
        layout(width, y.coerceIn(constraints.minHeight, constraints.maxHeight)) { placed.forEachIndexed { i, p -> p.placeRelative(0, tops[i]) } }
    }
}

/** A settings pane's own scrolling, left out where the page scrolls. */
@Composable
internal fun Modifier.nuvioCPaneScroll131(state: ScrollState): Modifier = if (nuvioCFlow131()) this else this.verticalScroll(state)

internal class PaneScope131 {
    internal val parts = ArrayList<Pair<Any?, @Composable () -> Unit>>()
    fun item(key: Any? = null, content: @Composable () -> Unit) { parts += key to content }
}

/** A settings pane's list: a LazyColumn as it was, or its items one under the other where the page scrolls. */
@Composable
internal fun NuvioCPane131(
    state: LazyListState, modifier: Modifier = Modifier, contentPadding: PaddingValues = PaddingValues(0.dp),
    verticalArrangement: Arrangement.Vertical = Arrangement.Top, content: PaneScope131.() -> Unit
) {
    val parts = PaneScope131().apply(content).parts
    if (nuvioCFlow131()) PickColumn131 { parts.forEach { (_, part) -> part() } }
    else {
        // [fork] round 133: the row a search result points at may be further down, not drawn yet
        val target = LocalTarget131.current
        if (NuvioCFeatures.SETTINGS_ORIGINAL_133) LaunchedEffect(target) {
            if (target != null) for (i in parts.indices) { if (i > 0) state.scrollToItem(i); kotlinx.coroutines.delay(60); if (target.reached) break }
        }
        LazyColumn(state = state, modifier = modifier, contentPadding = contentPadding, verticalArrangement = verticalArrangement) {
        parts.forEach { (key, part) -> item(key = key) { part() } }
        }
    }
}

/** A card of a section inside a new page: its rows without a box around them, its name as a heading, or nothing at all. */
@Composable
internal fun GroupInPage131(pick: Pick131, title: String?, modifier: Modifier, content: @Composable ColumnScope.() -> Unit) {
    val named = !title.isNullOrBlank()
    if (named && pick.only == null && title in pick.not) return
    val whole = named && pick.only != null && title in pick.only
    if (named && pick.cards && !whole) return
    PickColumn131(if (pick.flow) Modifier else modifier) {
        if (named && pick.only == null) SettingsSectionLabel(text = title.orEmpty())
        if (whole) androidx.compose.runtime.CompositionLocalProvider(LocalPick131 provides Pick131(not = pick.not, flow = pick.flow)) { content() }
        else content()
    }
}

/** The Appearance pane's column: in a page without gaps for the cards that are not wanted. */
@Composable
internal fun NuvioCThemeColumn131(modifier: Modifier, verticalArrangement: Arrangement.Vertical, content: @Composable ColumnScope.() -> Unit) {
    if (nuvioCFlow131()) PickColumn131(content = content)
    else androidx.compose.foundation.layout.Column(modifier, verticalArrangement = verticalArrangement, content = content)
}

/** What stands behind a focused row or button in the new look. */
@Composable
@ReadOnlyComposable
internal fun nuvioCFocusFill131(): Color = if (NuvioTheme.colors.BackgroundElevated == Color.Black) Color(0xFF1C1F24) else androidx.compose.ui.graphics.lerp(NuvioTheme.colors.BackgroundElevated, Color.White, 0.07f)
