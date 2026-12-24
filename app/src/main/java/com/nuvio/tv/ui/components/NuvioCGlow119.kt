package com.nuvio.tv.ui.components

// [fork] Nuvio C round 119 GLOW_MORE_119: the poster glow (NuvioCPosterGlow) for rows and cards that see through or draw their own
// ring. Only outside the shape, only on the focused one, and nothing is measured again.

import android.graphics.BlurMaskFilter
import android.graphics.Paint
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.nuvio.tv.NuvioCFeatures
import com.nuvio.tv.ui.theme.NuvioTheme

internal fun Density.nuvioCGlowPaint119(accent: Color): Paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
    color = accent.copy(alpha = 0.42f).toArgb()
    maskFilter = BlurMaskFilter(12.dp.toPx(), BlurMaskFilter.Blur.OUTER)
}

internal fun DrawScope.nuvioCDrawGlow119(outline: Outline, paint: Paint, dx: Float = 0f, dy: Float = 0f) = drawIntoCanvas { c ->
    val canvas = c.nativeCanvas
    val saved = canvas.save()
    canvas.translate(dx, dy)
    when (outline) {
        is Outline.Rectangle -> canvas.drawRect(0f, 0f, outline.rect.width, outline.rect.height, paint)
        is Outline.Rounded -> { val r = outline.roundRect; canvas.drawRoundRect(0f, 0f, r.width, r.height, r.topLeftCornerRadius.x, r.topLeftCornerRadius.y, paint) }
        is Outline.Generic -> canvas.drawPath(outline.path.asAndroidPath(), paint)
    }
    canvas.restoreToCount(saved)
}

/** Goes before the card's own background or clip. */
@Composable
internal fun Modifier.nuvioCGlow119(focused: Boolean, shape: Shape): Modifier {
    if (!focused || !NuvioCFeatures.GLOW_MORE_119 || !NuvioCFeatures.POSTER_GLOW) return this
    val accent = NuvioTheme.colors.FocusRing
    return drawWithCache {
        val paint = nuvioCGlowPaint119(accent)
        val outline = shape.createOutline(Size(size.width, size.height), layoutDirection, this)
        onDrawBehind { nuvioCDrawGlow119(outline, paint) }
    }
}
