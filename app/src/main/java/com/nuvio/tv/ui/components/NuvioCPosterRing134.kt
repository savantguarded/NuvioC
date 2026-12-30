package com.nuvio.tv.ui.components

// [fork] Nuvio C round 134 POSTER_RING_134: the highlighted poster is easy to find on any picture and any background colour: the ring is 3
// wide instead of 2, on the card's edge. No poster changes its size or place. (A dark line inside it looked like a second frame: gone.)

import androidx.compose.foundation.BorderStroke
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.nuvio.tv.NuvioCFeatures

internal val POSTER_INWARD_134 = 2.dp

/** The ring, from 2 outside the edge to 1 inside. [inward] moves it in: 2 for a picture inside a card, which cuts what stands outside it. */
internal fun DrawScope.posterRing134(shape: Shape, brush: Brush, width: Float = size.width, height: Float = size.height, inward: Dp = 0.dp) {
    val at = (inward - 0.5.dp).toPx()
    translate(at, at) {
        val outline = shape.createOutline(Size((width - 2 * at).coerceAtLeast(0f), (height - 2 * at).coerceAtLeast(0f)), layoutDirection, this)
        drawOutline(outline, brush, style = Stroke(3.dp.toPx()))
    }
}

/** The ring on a focused picture inside a card (Continue Watching with text under it). */
internal fun Modifier.nuvioCPosterRing134(shape: Shape, border: BorderStroke): Modifier = drawWithContent { drawContent(); posterRing134(shape, border.brush, inward = POSTER_INWARD_134) }

/** The ring's width on the plain tiles that stand among posters (See all). */
internal fun posterRingWidth134(theirs: Dp): Dp = if (NuvioCFeatures.POSTER_RING_134) 3.dp else theirs

/** Round 135 POSTER_GROW_135: the small growth of the highlighted poster that More like this, See all and Collections always had. */
internal val POSTER_GROW = if (NuvioCFeatures.POSTER_GROW_135) 1.02f else 1f
