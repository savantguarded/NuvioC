package com.nuvio.tv.ui.screens.player

// [fork] Nuvio C round 69 OSD_PANELS_V69 (boards 10, P1-P10): one card for every Modern player panel. Floating, 20 dp
// from the screen edges, 18 dp corners, rgba(14,15,19,.78), a 1 dp 10% white edge, no blur and no full-screen dark
// layer. Two widths: 298 dp (Subtitles, Audio, More and its choices, Chapters, Watch Party) and 400 dp (Sources,
// Episodes, Details). Each panel its own graphics layer. Only the OUTER card changes here: every list, tab, row and
// focus modifier inside a panel keeps its current code.

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity

internal object NuvioCPanels69 {
    val NARROW = 298.dp
    val WIDE = 400.dp
    val EDGE = 20.dp
    val RADIUS = 18.dp
    private val FILL_69 = Color(0xC70E0F13) // rgba(14,15,19,.78)
    private val FILL_74 = Color(0xE60E0F13) // [fork] round 74 PANEL_READABLE_74: rgba(14,15,19,.90), option B
    val FILL: Color get() = if (com.nuvio.tv.NuvioCFeatures.PANEL_READABLE_74) FILL_74 else FILL_69
    val BORDER = Color.White.copy(alpha = 0.10f)
    val SHAPE = RoundedCornerShape(RADIUS)

    /** The round 69 card applies: switch on and the Modern player style. */
    val active: Boolean get() = com.nuvio.tv.NuvioCFeatures.OSD_PANELS_V69 && NuvioCOsdStyle.style.value == NuvioCOsdStyle.CLEAN

    /** [fork] round 69b PANELS_V69B: More, Details, Episodes, Chapters and Sources draw their content at this scale (smaller type and rows, more text fits), the same for all five. */
    const val CONTENT_SCALE = 0.85f
    val scaled: Boolean get() = active && com.nuvio.tv.NuvioCFeatures.PANELS_V69B
    /** A size given in real dp, for use inside [NuvioCPanelContent] (undoes its scale). */
    fun real(d: Dp): Dp = if (scaled) d / CONTENT_SCALE else d

    /** Alpha of a panel's full-screen dark layer: none with the round 69 card. */
    fun scrim(default: Float): Float = if (active) 0f else default
}

/** A side panel's outer card (Sources, Episodes, Chapters, Party, Details): full height inside the 20 dp edge. */
internal fun Modifier.nuvioCSidePanel69(width: Dp, fullHeight: Boolean = true, maxHeight: Dp = Dp.Unspecified): Modifier = this
    .padding(NuvioCPanels69.real(NuvioCPanels69.EDGE))
    .then(if (fullHeight) Modifier.fillMaxHeight() else if (maxHeight != Dp.Unspecified) Modifier.heightIn(max = maxHeight) else Modifier)
    .width(NuvioCPanels69.real(width))
    .graphicsLayer { } // its own layer
    .clip(RoundedCornerShape(NuvioCPanels69.real(NuvioCPanels69.RADIUS)))
    .background(NuvioCPanels69.FILL)
    .border(NuvioCPanels69.real(1.dp), NuvioCPanels69.BORDER, RoundedCornerShape(NuvioCPanels69.real(NuvioCPanels69.RADIUS)))

/** [fork] round 69b: the panel's content at [NuvioCPanels69.CONTENT_SCALE] (sizes inside are scaled; use [NuvioCPanels69.real] for real ones). */
@Composable
internal fun NuvioCPanelContent(scaled: Boolean = true, content: @Composable () -> Unit) { // [fork] round 74: scaled = false draws at 1:1
    if (!NuvioCPanels69.scaled || !scaled) { content(); return }
    val d = LocalDensity.current
    CompositionLocalProvider(LocalDensity provides Density(d.density * NuvioCPanels69.CONTENT_SCALE, d.fontScale), LocalNuvioCPanelScaled provides true) { content() } // [fork] round 72: panels know they are scaled
}
