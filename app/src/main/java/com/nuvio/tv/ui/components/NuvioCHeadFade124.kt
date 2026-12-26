package com.nuvio.tv.ui.components

// [fork] Nuvio C round 124 HEAD_FADE_124: a list under a fixed header melts into the page instead of being cut. The page's
// own colour is painted over the list's top edge, so there is no extra layer and nothing to blur; only for pages with a plain
// background. Read while drawing, so scrolling recomposes nothing. Nothing is drawn while the list stands at its top.

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.nuvio.tv.NuvioCFeatures
import com.nuvio.tv.core.nuvioc.NuvioCRound124Rules
import com.nuvio.tv.ui.theme.NuvioTheme

private val SPAN = 50.dp

@Composable
internal fun Modifier.nuvioCHeadFade124(state: LazyGridState): Modifier = headFade(NuvioTheme.colors.Background) { NuvioCRound124Rules.headFade(state.firstVisibleItemIndex, state.firstVisibleItemScrollOffset, it) }

@Composable
internal fun Modifier.nuvioCHeadFade124(state: LazyListState): Modifier = headFade(NuvioTheme.colors.Background) { NuvioCRound124Rules.headFade(state.firstVisibleItemIndex, state.firstVisibleItemScrollOffset, it) }

private fun Modifier.headFade(page: Color, strength: (Float) -> Float): Modifier = if (!NuvioCFeatures.HEAD_FADE_124) this else drawWithCache {
    val span = SPAN.toPx()
    // eased at both ends, so no line shows where it starts or stops
    val brush = Brush.verticalGradient(
        0f to page, 0.14f to page.copy(alpha = 0.93f), 0.32f to page.copy(alpha = 0.76f), 0.52f to page.copy(alpha = 0.5f), 0.72f to page.copy(alpha = 0.24f), 0.88f to page.copy(alpha = 0.07f), 1f to page.copy(alpha = 0f),
        startY = 0f, endY = span
    )
    onDrawWithContent {
        drawContent()
        val s = strength(span)
        if (s > 0f) drawRect(brush, size = Size(size.width, span), alpha = s)
    }
}
