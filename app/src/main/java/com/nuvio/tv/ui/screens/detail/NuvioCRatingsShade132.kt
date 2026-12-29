package com.nuvio.tv.ui.screens.detail

// [fork] Nuvio C round 132 RATINGS_SHADE_132: with a background colour (Cinematic, Dominant Color) nothing darkens the foot of the
// picture, so the ratings could stand on white. A soft shade in their corner, only as dark as the picture there needs.

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.unit.LayoutDirection
import com.nuvio.tv.NuvioCFeatures
import com.nuvio.tv.core.nuvioc.NuvioCRound132Rules
import com.nuvio.tv.ui.components.artwork.ArtworkBackgroundPainter

/** What a trailer counts as: its picture changes all the time and is never read. */
private const val TRAILER = 0.40f

/** [alpha]: how much of the page's own shades is there; none while a trailer has the whole screen or the page is scrolled. */
@Composable
internal fun NuvioCRatingsShade132(painter: ArtworkBackgroundPainter?, trailer: Boolean, alpha: () -> Float) {
    if (painter == null || !NuvioCFeatures.RATINGS_SHADE_132) return
    val dark by animateFloatAsState(NuvioCRound132Rules.shade(if (trailer) TRAILER else painter.nuvioCCorner), tween(500), label = "ratingsShade")
    Spacer(Modifier.fillMaxSize().drawWithCache {
        val corner = Offset(if (layoutDirection == LayoutDirection.Rtl) 0f else size.width, size.height)
        val r = size.width * 0.56f
        val brush = Brush.radialGradient(
            0f to Color.Black, 0.35f to Color.Black.copy(alpha = 0.86f), 0.60f to Color.Black.copy(alpha = 0.50f), 0.82f to Color.Black.copy(alpha = 0.15f), 1f to Color.Transparent,
            center = corner, radius = r
        )
        onDrawBehind {
            val a = dark * alpha().coerceIn(0f, 1f)
            // flatter than it is wide: the buttons' line, not the whole corner of the picture
            if (a > 0f) scale(1f, 0.46f, pivot = corner) { drawRect(brush, topLeft = Offset(corner.x - if (corner.x > 0f) r else 0f, corner.y - r), size = androidx.compose.ui.geometry.Size(r, r), alpha = a) }
        }
    })
}
