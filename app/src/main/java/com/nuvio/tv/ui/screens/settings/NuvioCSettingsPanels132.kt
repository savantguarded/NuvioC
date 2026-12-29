package com.nuvio.tv.ui.screens.settings

// [fork] Nuvio C round 132 SETTINGS_PANELS_132 (canvas "Nuvio C: Round 132", boards 1 and 2): the rows of a Settings page stand in
// panels with a line between them, in slightly smaller type. The rows stay official's and ours, each where it is drawn: a row tells
// its page where it stands, and the page draws one panel behind every run of rows that follow each other.

import androidx.compose.foundation.gestures.ScrollableState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.ParentDataModifier
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.MaterialTheme
import com.nuvio.tv.NuvioCFeatures
import com.nuvio.tv.core.nuvioc.NuvioCRound132Rules
import com.nuvio.tv.ui.theme.NuvioTheme

/** Where the rows of a page stand, from the page's top, in px. */
internal class Panels132 {
    val rows = mutableStateMapOf<Any, Pair<Float, Float>>()
    var page: LayoutCoordinates? = null
}

/** Null outside the new pages: a row is a card of its own there. */
internal val LocalPanels132 = staticCompositionLocalOf<Panels132?> { null }

@Composable
@ReadOnlyComposable
internal fun nuvioCPanels132(): Boolean = LocalPanels132.current != null

/** On a row: tells the page where it stands, and its column that it may touch its neighbours. */
@Composable
internal fun Modifier.nuvioCPanelRow132(): Modifier {
    val panels = LocalPanels132.current ?: return this
    val key = remember { Any() }
    DisposableEffect(panels) { onDispose { panels.rows.remove(key) } }
    return this.then(ROW_JOINS).onGloballyPositioned { row ->
        val page = panels.page ?: return@onGloballyPositioned
        if (!page.isAttached || !row.isAttached) return@onGloballyPositioned
        val top = runCatching { page.localPositionOf(row, Offset.Zero).y }.getOrNull() ?: return@onGloballyPositioned // a row in a window of its own
        val now = top to top + row.size.height
        if (panels.rows[key] != now) panels.rows[key] = now
    }
}

private val ROW_JOINS = Joins132(true, true)

/** On what holds the rows, inside its scrolling: draws the panels and the lines. */
@Composable
internal fun Modifier.nuvioCPanelGround132(panels: Panels132?, own: androidx.compose.ui.graphics.Color? = null): Modifier { // [own] round 133: an open section's
    if (panels == null) return this
    val fill = own ?: NuvioTheme.colors.BackgroundElevated
    val edge = NuvioTheme.colors.Border
    return this.onGloballyPositioned { panels.page = it }.drawBehind {
        val room = 3.dp.toPx()
        val radius = CornerRadius(14.dp.toPx())
        val hair = 1.dp.toPx()
        val side = 18.dp.toPx()
        NuvioCRound132Rules.panels(panels.rows.values.toList(), 13.dp.toPx()).forEach { run ->
            val top = run.first().first - room
            val size = Size(size.width - 2 * hair, run.last().second + room - top)
            drawRoundRect(fill, Offset(hair, top), size, radius)
            drawRoundRect(edge, Offset(hair, top), size, radius, style = Stroke(hair))
            for (i in 1 until run.size) {
                val y = (run[i - 1].second + run[i].first) / 2
                drawLine(edge, Offset(side, y), Offset(this.size.width - side, y), hair)
            }
        }
    }
}

/** What a [PickColumn131] knows of a child: whether a row stands at its top and at its foot. */
internal class Joins132(var first: Boolean = false, var last: Boolean = false) : ParentDataModifier {
    override fun Density.modifyParentData(parentData: Any?): Any? = parentData ?: this@Joins132
}

// ---- type ----

@Composable
@ReadOnlyComposable
internal fun nuvioCRowTitle132(): TextStyle = MaterialTheme.typography.bodyLarge.let { if (nuvioCSmaller132()) it.copy(fontSize = 14.sp, lineHeight = 18.sp) else it }

@Composable
@ReadOnlyComposable
internal fun nuvioCRowText132(): TextStyle = MaterialTheme.typography.bodySmall.let { if (nuvioCSmaller132()) it.copy(fontSize = 11.sp, lineHeight = 15.sp) else it }

@Composable
@ReadOnlyComposable
internal fun nuvioCRowValue132(): TextStyle = MaterialTheme.typography.labelLarge.let { if (nuvioCSmaller132()) it.copy(fontSize = 12.5.sp, lineHeight = 17.sp) else it }

@Composable
@ReadOnlyComposable
internal fun nuvioCSmaller132(): Boolean = NuvioCFeatures.SETTINGS_PANELS_132 && nuvioCLook131()

// ---- edges ----

/** A fade where more follows, in place of official's arrows, which stood on the words. */
@Composable
internal fun BoxScope.NuvioCFades132(state: ScrollableState) {
    val ground = NuvioTheme.colors.Background
    val up by remember(state) { derivedStateOf { state.canScrollBackward } }
    val down by remember(state) { derivedStateOf { state.canScrollForward } }
    if (up) Box(Modifier.align(Alignment.TopCenter).fillMaxWidth().height(20.dp).background(Brush.verticalGradient(listOf(ground, ground.copy(alpha = 0f)))))
    if (down) Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(26.dp).background(Brush.verticalGradient(listOf(ground.copy(alpha = 0f), ground))))
}
