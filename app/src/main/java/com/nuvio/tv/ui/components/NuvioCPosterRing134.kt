package com.nuvio.tv.ui.components

// [fork] Nuvio C round 134 POSTER_RING_134: the highlighted poster is easy to find on any picture and any background colour. The ring is
// 3 wide instead of 2 and a thin dark line parts it from the poster. Drawn over the card's edge: no poster changes its size or place.

import androidx.compose.foundation.BorderStroke
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.nuvio.tv.NuvioCFeatures

internal val POSTER_INWARD_134 = 2.dp
private val DARK = Color(0xF00A0A0C)

/**
 * The ring from 2 outside the edge to 1 inside, the dark line on to 2.5 inside. The dark one reaches under the ring, so no corner shows a gap.
 * [inward] moves both in: 2 for a picture inside a card, which cuts what stands outside it.
 */
internal fun DrawScope.posterRing134(shape: Shape, brush: Brush, width: Float = size.width, height: Float = size.height, inward: Dp = 0.dp) {
    fun line(inside: Float, wide: Float, paint: Brush?) = translate(inside, inside) {
        val outline = shape.createOutline(Size((width - 2 * inside).coerceAtLeast(0f), (height - 2 * inside).coerceAtLeast(0f)), layoutDirection, this)
        if (paint == null) drawOutline(outline, DARK, style = Stroke(wide)) else drawOutline(outline, paint, style = Stroke(wide))
    }
    line((0.75.dp + inward).toPx(), 3.5.dp.toPx(), null)
    line((inward - 0.5.dp).toPx(), 3.dp.toPx(), brush)
}

/** The ring on a focused picture inside a card (Continue Watching with text under it). */
internal fun Modifier.nuvioCPosterRing134(shape: Shape, border: BorderStroke): Modifier = drawWithContent { drawContent(); posterRing134(shape, border.brush, inward = POSTER_INWARD_134) }

/** The ring's width on the plain tiles that stand among posters (See all). */
internal fun posterRingWidth134(theirs: Dp): Dp = if (NuvioCFeatures.POSTER_RING_134) 3.dp else theirs
