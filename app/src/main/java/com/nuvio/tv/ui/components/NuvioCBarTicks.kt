package com.nuvio.tv.ui.components

// [fork] Nuvio C round 69 BAR_TICKS_V69 (board 11): bar chart labels in their own row, each centred exactly on its
// bar's centre (the same spacing rule as the bar row above: weight 1 per bar, [gap] between), allowed to be wider than
// the bar, thinned so neighbours never touch, never pushed inwards at the ends. Used by the Taste bar pages and the
// Series ratings graph.

import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nuvio.tv.core.nuvioc.NuvioCRound69Rules

@Composable
fun NuvioCBarTicks(
    labels: List<String>,
    gap: Dp,
    color: Color,
    modifier: Modifier = Modifier,
    highlight: Int? = null,
    highlightColor: Color = Color.White
) {
    val style = TextStyle(fontSize = 8.sp, lineHeight = 10.sp, fontFeatureSettings = "tnum")
    Layout(
        modifier = modifier,
        content = {
            labels.forEachIndexed { i, label ->
                BasicText(label, style = style.copy(color = if (i == highlight) highlightColor else color), maxLines = 1, softWrap = false)
            }
        }
    ) { measurables, constraints ->
        val loose = Constraints()
        val placeables = measurables.map { it.measure(loose) }
        val width = constraints.maxWidth.toFloat()
        val gapPx = gap.toPx()
        val n = labels.size
        val widths = placeables.mapIndexed { i, p -> if (labels[i].isBlank()) 0f else p.width.toFloat() }
        val shown = NuvioCRound69Rules.visibleTicks(widths, n, width, gapPx, 4.dp.toPx()).toSet()
        val h = placeables.maxOfOrNull { it.height } ?: 0
        layout(constraints.maxWidth, h.coerceIn(constraints.minHeight, constraints.maxHeight)) {
            placeables.forEachIndexed { i, p ->
                if (i !in shown) return@forEachIndexed
                val c = NuvioCRound69Rules.barCentre(i, n, width, gapPx)
                p.place((c - p.width / 2f).toInt(), 0)
            }
        }
    }
}
