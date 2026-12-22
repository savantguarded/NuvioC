// [fork] Nuvio C round 105 PRISM_GLASS_DRAW_105: the Modern (Prism) sidebar's glass morph read in layout and draw. The
// size, corner, inset and fade of the glass used to be worked out in composition, so every frame of an open / close
// rebuilt the whole menu block; here the block is composed once and only laid out and drawn again while it moves.
package com.nuvio.tv

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import com.nuvio.tv.sidebar.render.SidebarGpuMaterial
import com.nuvio.tv.sidebar.render.sidebarGpuBackdrop

/** Where the glass is right now, in the sidebar's reference units. Every function reads the running animation. */
@Stable
internal class PrismGlass105(
    private val expand: () -> Float,
    private val pill: () -> Float,
    private val circle: () -> Float,
    private val material: () -> Float,
    private val scaleProgress: () -> Float,
    private val pillWidth: Float,
    private val expandedHeight: Float,
    val unit: Float
) {
    fun progress() = expand().coerceIn(0f, 1f)
    fun pillOpacity() = pill().coerceIn(0f, 1f)
    fun circleProgress() = circle()
    fun materialOpacity() = material().coerceIn(0f, 1f)
    fun scale() = 0.8f + 0.2f * scaleProgress().coerceIn(0f, 1f)
    fun inset() = PRISM_PILL_INSET - 24f * progress()
    fun indicatorWidth() = prismCompactIndicatorWidth(pillWidth, circle())
    fun width() = prismSurfaceWidth(progress(), pillOpacity(), indicatorWidth())
    fun height() = PRISM_COMPACT_HEIGHT + (expandedHeight - PRISM_COMPACT_HEIGHT) * progress()
    fun corner() = PRISM_COMPACT_HEIGHT / 2f + 22f * progress()
}

/** Insets and sizes the glass in the layout pass. */
internal fun Modifier.prismGlassBounds105(glass: PrismGlass105): Modifier = layout { measurable, constraints ->
    val inset = (glass.inset() * glass.unit).dp.roundToPx()
    val w = (glass.width() * glass.unit).dp.roundToPx().coerceIn(0, (constraints.maxWidth - inset).coerceAtLeast(0))
    val h = (glass.height() * glass.unit).dp.roundToPx().coerceIn(0, (constraints.maxHeight - inset).coerceAtLeast(0))
    val placeable = measurable.measure(Constraints.fixed(w, h))
    layout(w + inset, h + inset) { placeable.placeRelative(inset, inset) }
}

internal fun Modifier.prismGlassClip105(glass: PrismGlass105): Modifier = graphicsLayer {
    shape = RoundedCornerShape((glass.corner() * glass.unit).dp.toPx())
    clip = true
}

@Composable
internal fun PrismGlassSurface105(
    glass: PrismGlass105,
    restingExpanded: Boolean,
    material: SidebarGpuMaterial?,
    translucentFallback: Boolean,
    shadow: Boolean,
    modifier: Modifier = Modifier
) {
    val tint = Color(0xFF363638).copy(alpha = if (translucentFallback) 0.95f else 1f)
    val rim = Color.White.copy(alpha = 0.08f)
    val shade = Color.Black.copy(alpha = 0.4f)
    Box(
        modifier = modifier
            .graphicsLayer {
                alpha = glass.materialOpacity()
                scaleX = glass.scale()
                scaleY = scaleX
                transformOrigin = TransformOrigin.Center
            }
            // the shadow is only there at rest, so its corner is one of the two resting ones
            .then(
                if (!shadow) Modifier else Modifier.shadow(
                    (48 * glass.unit).dp,
                    RoundedCornerShape(((PRISM_COMPACT_HEIGHT / 2f + if (restingExpanded) 22f else 0f) * glass.unit).dp),
                    clip = false, ambientColor = shade, spotColor = shade
                )
            )
            .prismGlassClip105(glass)
            .drawBehind { drawRect(tint) }
            .sidebarGpuBackdrop(material)
            .drawWithContent {
                drawContent()
                val stroke = glass.unit.dp.toPx()
                val corner = ((glass.corner() * glass.unit).dp.toPx() - stroke / 2f).coerceAtLeast(0f)
                drawRoundRect(
                    color = rim,
                    topLeft = Offset(stroke / 2f, stroke / 2f),
                    size = Size((size.width - stroke).coerceAtLeast(0f), (size.height - stroke).coerceAtLeast(0f)),
                    cornerRadius = CornerRadius(corner, corner),
                    style = Stroke(stroke)
                )
            }
    )
}

/** The pill's arrow in its own scope: only this small drawing follows the animation. */
@Composable
internal fun BoxScope.PrismChevron105(glass: PrismGlass105) {
    PrismPillChevron(
        referenceScale = glass.unit,
        pillOpacity = glass.pillOpacity(),
        expansionProgress = glass.progress(),
        circleProgress = glass.circleProgress()
    )
}

/** The pill's icon and name in their own scope, for the same reason. */
@Composable
internal fun BoxScope.PrismCompact105(
    glass: PrismGlass105,
    item: DrawerItem,
    contentFade: () -> Float,
    rtl: Boolean,
    interactive: Boolean,
    onExpand: () -> Unit
) {
    val offset = ((PRISM_PILL_INSET - glass.inset()) * glass.unit).dp
    PrismCompactContent(
        item = item,
        referenceScale = glass.unit,
        opacity = glass.pillOpacity(),
        contentFade = contentFade(),
        circleProgress = glass.circleProgress(),
        scale = glass.scale(),
        pivotX = if (rtl) 1f else 0f,
        pivotY = (glass.height() / PRISM_COMPACT_HEIGHT * 0.5f).coerceAtLeast(0f),
        modifier = Modifier.align(Alignment.TopStart)
            .offset(x = offset, y = offset)
            .requiredWidth((glass.indicatorWidth() * glass.unit).dp),
        interactive = interactive,
        onExpand = onExpand
    )
}
