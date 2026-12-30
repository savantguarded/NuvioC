package com.nuvio.tv.ui.components

// [fork] Nuvio C round 106 FOCUS_GLIDE_106 (drawn our own way): "Focus movement", Fixed or
// Gliding, per profile and synced. Fixed is what Home always did: the focus stays on the left and the row slides under it.
// Gliding: the ring and its glow travel to the next poster, and the row moves only when that poster is past its edge.
//
// How it is drawn: the newly focused card draws its own ring and glow, starting where the last card's ring was and arriving
// on itself in 180 ms. The two cards scroll together, so the ring needs no knowledge of the row's scrolling; at the edge the
// row's move has the same length and easing, so the ring looks still while the posters pass under it. Everything is read
// while drawing: no composition, no layout. A held key shortens the glide to the time between two steps.

import android.content.Context
import android.os.SystemClock
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.util.lerp
import androidx.compose.ui.zIndex
import androidx.core.content.edit
import com.nuvio.tv.NuvioCFeatures
import kotlin.math.abs
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** The setting: false = Fixed (default), true = Gliding. Lives in nuvio_c_prefs, which travels with the profile. */
object NuvioCFocusMove106 {
    const val KEY = "focus_glide"
    private val _gliding = MutableStateFlow(false)
    val gliding: StateFlow<Boolean> = _gliding.asStateFlow()

    private fun prefs(context: Context) = context.applicationContext.getSharedPreferences(NuvioCSidebarStyle.PREFS, Context.MODE_PRIVATE)

    fun reload(context: Context) { _gliding.value = NuvioCFeatures.FOCUS_GLIDE_106 && prefs(context).getBoolean(KEY, false) }

    fun set(context: Context, gliding: Boolean) {
        prefs(context).edit { putBoolean(KEY, gliding) }
        reload(context)
    }
}

internal const val GLIDE_MS_106 = 180
private const val GLIDE_MIN_MS = 32
private const val STEP_MS_110 = 34f

/** One per row. Null in [LocalNuvioCGlide106] = the focus is drawn on the card itself, as always. */
internal class NuvioCGlide106(private val scope: CoroutineScope, private val steady: Boolean = false, private val upDown: Boolean = false) { // [fork] round 119: upDown = also from one line to the next
    private var run: Job? = null
    private val progress = Animatable(1f)
    private var fromX = 0f
    private var fromY = 0f
    private var fromWidth = 0f
    private var last: LayoutCoordinates? = null
    private var landedAt = 0L

    /** Focus left the row: the next card focused here simply shows its ring. */
    fun clear() { last = null }

    /** A card took focus. [here] = that card. */
    fun land(here: LayoutCoordinates) {
        val before = last
        last = here
        val now = SystemClock.uptimeMillis()
        val gap = now - landedAt
        landedAt = now
        val at = if (before == null || before === here || !before.isAttached || !here.isAttached) null
            else runCatching { here.localPositionOf(before, Offset(offsetX(), offsetY())) }.getOrNull()
        if (before == null || at == null || (!upDown && abs(at.y) > 2f)) {
            fromX = 0f; fromY = 0f
            run?.cancel()
            scope.launch(start = CoroutineStart.UNDISPATCHED) { progress.snapTo(1f) }
            return
        }
        fromWidth = width(before.size.width.toFloat())
        fromX = at.x
        fromY = if (upDown) at.y else 0f
        val spec = if (gap < GLIDE_MS_106) tween<Float>(gap.toInt().coerceAtLeast(GLIDE_MIN_MS), easing = LinearEasing)
            else tween(GLIDE_MS_106, easing = LinearOutSlowInEasing)
        if (steady) { // [fork] round 110: a frame that took long to prepare moves it on by one step, not past the end
            val ms = if (gap < GLIDE_MS_106) gap.toFloat().coerceAtLeast(GLIDE_MIN_MS.toFloat()) else GLIDE_MS_106.toFloat()
            val easing = if (gap < GLIDE_MS_106) LinearEasing else LinearOutSlowInEasing
            run?.cancel()
            run = scope.launch(start = CoroutineStart.UNDISPATCHED) {
                progress.snapTo(0f)
                var done = 0f
                var before = 0L
                while (done < ms) {
                    val at2 = withFrameNanos { it }
                    if (before != 0L) done += ((at2 - before) / 1_000_000f).coerceAtMost(STEP_MS_110)
                    before = at2
                    progress.snapTo(easing.transform((done / ms).coerceAtMost(1f)))
                }
            }
            return
        }
        scope.launch(start = CoroutineStart.UNDISPATCHED) {
            progress.snapTo(0f)
            progress.animateTo(1f, spec)
        }
    }

    /** Where the ring is, from the focused card's left edge. Read while drawing. */
    fun offsetX(): Float = fromX * (1f - progress.value)

    /** From its top edge; always 0 in a row. */
    fun offsetY(): Float = if (fromY == 0f) 0f else fromY * (1f - progress.value)

    /** The ring's width on its way to a card [own] wide. */
    fun width(own: Float): Float = progress.value.let { if (it >= 1f) own else lerp(fromWidth, own, it) }
}

internal val LocalNuvioCGlide106 = staticCompositionLocalOf<NuvioCGlide106?> { null }

@Composable
internal fun rememberNuvioCGlide106(steady: Boolean = false, upDown: Boolean = false): NuvioCGlide106? {
    if (!NuvioCFeatures.FOCUS_GLIDE_106) return null
    val gliding by NuvioCFocusMove106.gliding.collectAsState()
    val scope = rememberCoroutineScope()
    return remember(gliding, scope) { if (gliding) NuvioCGlide106(scope, steady, upDown) else null }
}

/** The ring of a card whose artwork has text under it (Continue Watching), drawn outside the artwork's clip so it can travel. */
internal fun Modifier.nuvioCGlideRing106(glide: NuvioCGlide106, focused: Boolean, border: androidx.compose.foundation.BorderStroke, shape: Shape, poster: androidx.compose.ui.unit.Dp? = null): Modifier = // [poster] round 134: the poster ring, moved in by that much
    if (!focused) this else drawWithContent {
        drawContent()
        glidingRing(glide, border, shape, poster)
    }

/**
 * [fork] round 112 LOGO_RING_112: a ring that stands [gap] clear of the card, so nothing of a white card shows past the
 * ring's corners. Travels in a gliding row, stays on the card in a fixed one. [shape] is the ring's own shape.
 */
@Composable
internal fun Modifier.nuvioCRingOutside112(border: androidx.compose.foundation.BorderStroke, shape: Shape, gap: androidx.compose.ui.unit.Dp): Modifier {
    val glide = LocalNuvioCGlide106.current?.takeIf { NuvioCFeatures.GLIDE_REST_108 }
    val focused = remember { androidx.compose.runtime.mutableStateOf(false) }
    val place = remember { arrayOfNulls<LayoutCoordinates>(1) }
    return this
        .onGloballyPositioned { place[0] = it }
        .onFocusChanged { state ->
            val now = state.hasFocus
            if (now && !focused.value) place[0]?.takeIf { it.isAttached }?.let { glide?.land(it) }
            focused.value = now
        }
        .then(if (focused.value) Modifier.zIndex(1f) else Modifier)
        .drawWithContent {
            drawContent()
            if (focused.value) {
                val stroke = border.width.toPx()
                val out = gap.toPx() + stroke / 2f
                val outline = shape.createOutline(Size(size.width + out * 2f, size.height + out * 2f), layoutDirection, this)
                translate((glide?.offsetX() ?: 0f) - out, -out) { drawOutline(outline, border.brush, style = Stroke(stroke)) }
            }
        }
}

private fun DrawScope.glidingRing(glide: NuvioCGlide106, border: androidx.compose.foundation.BorderStroke, shape: Shape, poster: androidx.compose.ui.unit.Dp? = null) {
    if (poster != null && NuvioCFeatures.POSTER_RING_134) { translate(glide.offsetX(), glide.offsetY()) { posterRing134(shape, border.brush, inward = poster) }; return }
    val stroke = border.width.toPx()
    val outline = shape.createOutline(Size((size.width - stroke).coerceAtLeast(0f), (size.height - stroke).coerceAtLeast(0f)), layoutDirection, this)
    translate(glide.offsetX() + stroke / 2f, glide.offsetY() + stroke / 2f) { drawOutline(outline, border.brush, style = Stroke(stroke)) }
}

// ---- [fork] round 107 FOCUS_GLIDE_MORE_107: the same movement outside Home ----

@Composable
private fun rememberNuvioCGlide107(steady: Boolean = false): NuvioCGlide106? {
    val glide = rememberNuvioCGlide106(steady)
    return if (NuvioCFeatures.FOCUS_GLIDE_MORE_107) glide else null
}

/**
 * A row of cards with [margin] on both sides: with Gliding on, the ring travels and the row moves only when the next card is
 * past its edge. Put [nuvioCGlideExit107] on the row itself. With Fixed, nothing changes.
 */
@kotlin.OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
internal fun NuvioCGlideRow107(margin: androidx.compose.ui.unit.Dp, steady: Boolean = false, content: @Composable () -> Unit) {
    val glide = rememberNuvioCGlide107(steady)
    val spec = rememberNuvioCRowSpec107(margin)
    androidx.compose.runtime.CompositionLocalProvider(
        androidx.compose.foundation.gestures.LocalBringIntoViewSpec provides spec,
        LocalNuvioCGlide106 provides glide,
        content = content
    )
}

/** How such a row scrolls to the card that takes focus: the page's own rule with Fixed, only past its edges with Gliding. */
@kotlin.OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
internal fun rememberNuvioCRowSpec107(margin: androidx.compose.ui.unit.Dp): androidx.compose.foundation.gestures.BringIntoViewSpec {
    val gliding = NuvioCFeatures.FOCUS_GLIDE_106 && NuvioCFeatures.FOCUS_GLIDE_MORE_107 && NuvioCFocusMove106.gliding.collectAsState().value
    val official = androidx.compose.foundation.gestures.LocalBringIntoViewSpec.current
    val density = androidx.compose.ui.platform.LocalDensity.current
    val rtl = androidx.compose.ui.platform.LocalLayoutDirection.current == androidx.compose.ui.unit.LayoutDirection.Rtl
    return remember(gliding, official, density, margin, rtl) {
        if (!gliding) official else {
            val side = with(density) { margin.toPx() }
            @Suppress("DEPRECATION", "OVERRIDE_DEPRECATION")
            object : androidx.compose.foundation.gestures.BringIntoViewSpec {
                override val scrollAnimationSpec: androidx.compose.animation.core.AnimationSpec<Float> = tween(GLIDE_MS_106, easing = LinearOutSlowInEasing)
                override fun calculateScrollDistance(offset: Float, size: Float, containerSize: Float): Float =
                    com.nuvio.tv.core.nuvioc.NuvioCRound106Rules.glideScroll(offset, abs(size), containerSize, side, rtl)
            }
        }
    }
}

// ---- [fork] round 108 GLIDE_REST_108: rows whose cards are TV cards of their own (Cast, Reviews, Companies) ----

/** [NuvioCGlideRow107] for the rows added in round 108; the row as it was when that is off. */
@Composable
internal fun NuvioCGlideRow108(margin: androidx.compose.ui.unit.Dp, content: @Composable () -> Unit) {
    if (NuvioCFeatures.GLIDE_REST_108) NuvioCGlideRow107(margin, steady = NuvioCFeatures.GLIDE_STEADY_110, content = content) else content()
}

/** [fork] round 112 CAST_FIXED_112: Cast always moves the Fixed way; a held key could leave the travelling ring behind on circles. */
@Composable
internal fun NuvioCCastRow112(margin: androidx.compose.ui.unit.Dp, content: @Composable () -> Unit) {
    if (NuvioCFeatures.CAST_FIXED_112) androidx.compose.runtime.CompositionLocalProvider(LocalNuvioCGlide106 provides null, content = content)
    else NuvioCGlideRow108(margin, content)
}

/** True when the card should leave its own ring and zoom out: [nuvioCGlideCard108] draws the travelling ring. */
internal val nuvioCGlideCards108: Boolean
    @Composable get() = NuvioCFeatures.GLIDE_REST_108 && LocalNuvioCGlide106.current != null

/** Goes first on such a card: reports where focus landed and draws the ring on its way there. Nothing outside a gliding row. */
@Composable
internal fun Modifier.nuvioCGlideCard108(border: androidx.compose.foundation.BorderStroke, shape: Shape, glow: Boolean = false, poster: androidx.compose.ui.unit.Dp? = null): Modifier {
    val glide = LocalNuvioCGlide106.current
    val accent = com.nuvio.tv.ui.theme.NuvioTheme.colors.FocusRing
    val halo = glow && NuvioCFeatures.GLOW_MORE_119 && NuvioCFeatures.POSTER_GLOW
    val density = androidx.compose.ui.platform.LocalDensity.current
    val paint = remember(accent, density) { density.nuvioCGlowPaint119(accent) }
    if (glide == null || !NuvioCFeatures.GLIDE_REST_108) return this
    val focused = remember { androidx.compose.runtime.mutableStateOf(false) }
    val place = remember { arrayOfNulls<LayoutCoordinates>(1) }
    return this
        .onGloballyPositioned { place[0] = it }
        .onFocusChanged { state ->
            val now = state.hasFocus
            if (now && !focused.value) place[0]?.takeIf { it.isAttached }?.let { glide.land(it) }
            focused.value = now
        }
        .then(if (focused.value) Modifier.zIndex(1f) else Modifier)
        .then(
            // [fork] round 110: always there and deciding while drawing, so the ring is on screen in the first frame after the key
            if (NuvioCFeatures.GLIDE_STEADY_110) Modifier.drawWithContent {
                if (focused.value && halo) nuvioCDrawGlow119(shape.createOutline(Size(glide.width(size.width), size.height), layoutDirection, this), paint, glide.offsetX(), glide.offsetY()) // [fork] round 119
                drawContent()
                if (focused.value) glidingRing(glide, border, shape, poster)
            } else Modifier.nuvioCGlideRing106(glide, focused.value, border, shape, poster)
        )
}

/** [fork] round 119 GLIDE_MORE_119: a column or grid whose cards all have one height; the ring travels up and down too. */
@Composable
internal fun NuvioCGlideBlock119(content: @Composable () -> Unit) {
    val glide = rememberNuvioCGlide106(NuvioCFeatures.GLIDE_STEADY_110, upDown = true)
    androidx.compose.runtime.CompositionLocalProvider(LocalNuvioCGlide106 provides glide.takeIf { NuvioCFeatures.GLIDE_MORE_119 }, content = content)
}

/** A poster grid: the ring travels along a row of it; from one row to the next it simply lands (the page scrolls there). */
@Composable
internal fun NuvioCGlideGrid107(enabled: Boolean = true, content: @Composable () -> Unit) {
    val glide = rememberNuvioCGlide107()
    androidx.compose.runtime.CompositionLocalProvider(LocalNuvioCGlide106 provides glide.takeIf { enabled }, content = content)
}

/** On a row / grid item that holds more than the card (a year under it): the focused one is drawn above its neighbours. */
@Composable
internal fun Modifier.nuvioCGlideItem107(): Modifier {
    if (LocalNuvioCGlide106.current == null || !NuvioCFeatures.FOCUS_GLIDE_MORE_107) return this
    val focused = remember { androidx.compose.runtime.mutableStateOf(false) }
    return this.onFocusChanged { focused.value = it.hasFocus }.then(if (focused.value) Modifier.zIndex(1f) else Modifier)
}

/** On the row or grid inside the two above: focus coming in from elsewhere lands without travelling. */
@Composable
internal fun Modifier.nuvioCGlideExit107(): Modifier {
    val glide = LocalNuvioCGlide106.current ?: return this
    if (!NuvioCFeatures.FOCUS_GLIDE_MORE_107) return this
    return this.onFocusChanged { if (!it.hasFocus) glide.clear() }
}
