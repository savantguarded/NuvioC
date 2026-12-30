package com.nuvio.tv.ui.screens.home

// [fork] Nuvio C round 134 FEATURED_WHOLE_134: from Featured to Continue Watching with a background colour. The carousel is a ground
// over the whole width, a picture over the right 91 percent and fades on top. Each was made see-through by itself, so where three lay on
// each other less showed through than where one did: a hard upright edge at the picture's left, in another colour. The moving carousel is
// now finished first and then faded as one, and its foot melts away as it lifts instead of ending in a line. At rest nothing changes.

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection

/** Wider by [inset] on the sidebar's side, without moving anything: a finished picture ends at its box, and the ground reaches under the sidebar. */
internal fun Modifier.nuvioCWiden134(inset: Dp): Modifier = layout { measurable, constraints ->
    val more = inset.roundToPx()
    val placeable = measurable.measure(constraints.copy(minWidth = constraints.minWidth + more, maxWidth = constraints.maxWidth + more))
    layout(placeable.width - more, placeable.height) { placeable.placeRelative(-more, 0) }
}

/** Takes the lowest third away softly; only while the carousel is drawn as one picture ([gone] above 0). */
internal fun Modifier.nuvioCFoot134(gone: () -> Float, inset: Dp): Modifier = drawBehind {
    val by = gone()
    if (by <= 0f) return@drawBehind
    val more = inset.toPx()
    drawRect(
        // round 137: soft at the very foot from the first moment and growing upwards, so there is no line and nothing shows behind the text while it leaves
        if (com.nuvio.tv.NuvioCFeatures.FEATURED_STILL_137) Brush.verticalGradient(com.nuvio.tv.core.nuvioc.NuvioCRound137Rules.footFrom(by) to Color.Black, 1f to Color.Transparent, endY = size.height)
        else Brush.verticalGradient(0.66f to Color.Black, 1f to Color.Black.copy(alpha = 1f - by), endY = size.height),
        topLeft = Offset(if (layoutDirection == LayoutDirection.Rtl) 0f else -more, 0f), size = Size(size.width + more, size.height), blendMode = BlendMode.DstIn
    )
}
