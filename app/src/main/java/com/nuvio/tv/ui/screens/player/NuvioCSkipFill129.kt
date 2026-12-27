package com.nuvio.tv.ui.screens.player

// [fork] Nuvio C round 129 SKIP_FILL_129: the countdown of Skip Intro (Recap, Credits) is the button itself filling up.
// Only drawing: the number is read here and nowhere else, so nothing is measured or built again while it runs.

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

/** [done] 0..1, or null while no countdown runs: then the button is one plain colour. */
internal fun Modifier.nuvioCSkipFill129(focused: Boolean, accent: Color, corner: Dp, done: () -> Float?): Modifier = drawWithCache {
    val ring = if (focused) 2.dp.toPx() else 0f
    val r = corner.toPx()
    val inside = Path().apply { addRoundRect(RoundRect(Rect(ring, ring, size.width - ring, size.height - ring), CornerRadius(r - ring, r - ring))) }
    val rest = if (focused) lerp(accent, Color.Black, 0.40f) else Color.Transparent
    val full = if (focused) accent else Color.White.copy(alpha = 0.18f)
    onDrawBehind {
        if (focused) drawRoundRect(Color.White, cornerRadius = CornerRadius(r, r))
        val part = done()
        if (part == null) { if (focused) drawPath(inside, accent); return@onDrawBehind }
        if (focused) drawPath(inside, rest)
        val wide = size.width * part
        if (wide > 0f) clipPath(inside) { drawRect(full, Offset(if (layoutDirection == LayoutDirection.Rtl) size.width - wide else 0f, 0f), Size(wide, size.height)) }
    }
}
