// [fork] Nuvio C round 105 PRISM_GLASS_DRAW_105: the Modern (Prism) sidebar's glass morph read in layout and draw. The
// size, corner, inset and fade of the glass used to be worked out in composition, so every frame of an open / close
// rebuilt the whole menu block; here the block is composed once and only laid out and drawn again while it moves.
package com.nuvio.tv

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp as lerpFloat
import androidx.tv.material3.Icon
import com.nuvio.tv.sidebar.render.SidebarGpuMaterial
import com.nuvio.tv.sidebar.render.sidebarGpuBackdrop
import com.nuvio.tv.ui.util.rememberRawSvgPainter

/** Round 106: the resting icon, in the same units (2 = 1 dp on a 960 x 540 dp screen): 22 dp, 9 dp from the edge, centred on the page titles (41 dp down). */
internal val PRISM_MARGIN_SIZE_106 get() = if (com.nuvio.tv.NuvioCFeatures.PILL_HIGHER_107) 54f else 44f // round 107: 27 dp, higher (board B)
internal val PRISM_MARGIN_X_106 get() = if (com.nuvio.tv.NuvioCFeatures.PILL_HIGHER_107) 13f else 18f
internal val PRISM_MARGIN_TOP_106 get() = if (com.nuvio.tv.NuvioCFeatures.PILL_HIGHER_107) 31f else 60f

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
    val unit: Float,
    // [fork] round 106 PILL_MARGIN_106: 1 = the small icon in the side margin, 0 = the pill's place (only "Switch profile" uses it then)
    private val margin: () -> Float = { 0f },
    private val marginTop: () -> Float = { PRISM_MARGIN_TOP_106 }
) {
    fun marginAmount() = margin().coerceIn(0f, 1f)
    fun compactSize() = lerpFloat(PRISM_COMPACT_HEIGHT, PRISM_MARGIN_SIZE_106, marginAmount())
    fun compactX() = lerpFloat(PRISM_PILL_INSET, PRISM_MARGIN_X_106, marginAmount())
    fun compactY() = lerpFloat(PRISM_PILL_INSET, marginTop(), marginAmount())
    fun progress() = expand().coerceIn(0f, 1f)
    fun pillOpacity() = pill().coerceIn(0f, 1f)
    fun circleProgress() = circle()
    fun materialOpacity() = material().coerceIn(0f, 1f)
    fun scale() = 0.8f + 0.2f * scaleProgress().coerceIn(0f, 1f)
    fun inset() = lerpFloat(compactX(), PRISM_PILL_INSET - 24f, progress())
    fun insetY() = lerpFloat(compactY(), PRISM_PILL_INSET - 24f, progress())
    fun indicatorWidth() = lerpFloat(pillWidth, compactSize(), circle().coerceIn(0f, 1f))
    fun width() = prismSurfaceWidth(progress(), pillOpacity(), indicatorWidth())
    fun height() = lerpFloat(compactSize(), expandedHeight, progress())
    fun corner() = lerpFloat(compactSize() / 2f, PRISM_COMPACT_HEIGHT / 2f + 22f, progress())
}

/** Insets and sizes the glass in the layout pass. */
internal fun Modifier.prismGlassBounds105(glass: PrismGlass105): Modifier = layout { measurable, constraints ->
    val inset = (glass.inset() * glass.unit).dp.roundToPx()
    val insetY = (glass.insetY() * glass.unit).dp.roundToPx()
    val w = (glass.width() * glass.unit).dp.roundToPx().coerceIn(0, (constraints.maxWidth - inset).coerceAtLeast(0))
    val h = (glass.height() * glass.unit).dp.roundToPx().coerceIn(0, (constraints.maxHeight - insetY).coerceAtLeast(0))
    val placeable = measurable.measure(Constraints.fixed(w, h))
    layout(w + inset, h + insetY) { placeable.placeRelative(inset, insetY) }
}

internal fun Modifier.prismGlassClip105(glass: PrismGlass105): Modifier = graphicsLayer {
    shape = RoundedCornerShape((glass.corner() * glass.unit).dp.toPx())
    clip = true
}

/**
 * [fork] round 110 PILL_SMOOTH_110: the small icon at rest. A layer's own clip leaves its edge in steps on some TVs, and on a
 * 27 dp circle that shows. There the glass is drawn into its own small layer and everything outside the circle is rubbed out
 * with a smooth edge; while it opens, and as the menu, the layer's clip does it as before (a full-size layer would cost too much).
 */
internal fun Modifier.prismGlassEdge110(glass: PrismGlass105): Modifier {
    if (!com.nuvio.tv.NuvioCFeatures.PILL_SMOOTH_110) return prismGlassClip105(glass)
    fun small() = glass.marginAmount() >= 1f && glass.progress() <= 0f
    return graphicsLayer {
        val rest = small()
        shape = RoundedCornerShape((glass.corner() * glass.unit).dp.toPx())
        clip = !rest
        compositingStrategy = if (rest) CompositingStrategy.Offscreen else CompositingStrategy.Auto
    }.drawWithContent {
        drawContent()
        if (small()) {
            val r = (glass.corner() * glass.unit).dp.toPx()
            val outside = Path().apply {
                fillType = PathFillType.EvenOdd
                addRect(Rect(-1f, -1f, size.width + 1f, size.height + 1f))
                addRoundRect(RoundRect(0f, 0f, size.width, size.height, CornerRadius(r, r)))
            }
            drawPath(outside, Color.Black, blendMode = BlendMode.DstOut)
        }
    }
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
    // [fork] round 107 PILL_HIGHER_107: the small icon is see-through with a slightly lighter edge; both turn into the menu's as it opens
    fun resting() = if (com.nuvio.tv.NuvioCFeatures.PILL_HIGHER_107) glass.marginAmount() * (1f - glass.progress()) else 0f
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
            .prismGlassEdge110(glass)
            .drawBehind { drawRect(tint.copy(alpha = lerpFloat(tint.alpha, 0.55f, resting()))) }
            .sidebarGpuBackdrop(material)
            .then(if (LocalPrismLightGlass.current && !translucentFallback) Modifier.drawBehind { drawRect(PRISM_LIGHT_VEIL) } else Modifier)
            .drawWithContent {
                drawContent()
                val stroke = glass.unit.dp.toPx()
                val corner = ((glass.corner() * glass.unit).dp.toPx() - stroke / 2f).coerceAtLeast(0f)
                drawRoundRect(
                    color = rim.copy(alpha = lerpFloat(rim.alpha, 0.16f, resting())),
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
    val offset = ((glass.compactX() - glass.inset()) * glass.unit).dp
    val offsetY = ((glass.compactY() - glass.insetY()) * glass.unit).dp // [fork] round 106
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
            .offset(x = offset, y = offsetY)
            .requiredWidth((glass.indicatorWidth() * glass.unit).dp),
        interactive = interactive,
        onExpand = onExpand
    )
}

/** [fork] round 106 PILL_MARGIN_106: the page's icon inside the small glass. It rides in the glass's corner and fades out as
 * the menu fades in; going to another page fades one icon into the next. Alpha is read while drawing only. */
@Composable
internal fun BoxScope.PrismMarginIcon106(
    glass: PrismGlass105,
    item: DrawerItem,
    interactive: Boolean,
    onExpand: () -> Unit
) {
    Box(
        modifier = Modifier.align(Alignment.TopStart)
            .size((PRISM_MARGIN_SIZE_106 * glass.unit).dp)
            .graphicsLayer {
                // gone by 40% of the way open, so it never sits over the menu's first row
                alpha = glass.marginAmount() * glass.materialOpacity() * (1f - glass.progress() * 2.5f).coerceIn(0f, 1f)
            }
            .focusProperties { canFocus = false }
            .clickable(enabled = interactive, onClick = onExpand)
            .semantics { contentDescription = item.label },
        contentAlignment = Alignment.Center
    ) {
        Crossfade(targetState = item, animationSpec = tween(180), label = "marginIcon") { shown ->
            val iconModifier = Modifier.size(((if (com.nuvio.tv.NuvioCFeatures.PILL_HIGHER_107) 30f else 25f) * glass.unit).dp)
            if (shown.icon != null) {
                Icon(imageVector = shown.icon, contentDescription = null, tint = Color.White.copy(alpha = 0.92f), modifier = iconModifier)
            } else if (shown.iconRes != null) {
                Icon(painter = rememberRawSvgPainter(shown.iconRes), contentDescription = null, tint = Color.White.copy(alpha = 0.92f), modifier = iconModifier)
            }
        }
    }
}
