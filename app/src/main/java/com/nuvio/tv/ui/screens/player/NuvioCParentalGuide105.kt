package com.nuvio.tv.ui.screens.player

// [fork] Nuvio C round 105 PARENTAL_GUIDE_105 (canvas "Nuvio C: Round 105", option A): the content warnings stay 10 s,
// a little larger, on a soft shade in the corner so they read on bright pictures.
// The shade and the bar come in together, the lines follow one by one, and it all runs backwards on the way out.
// Cost: one clock, read only while drawing. While it holds nothing changes, so nothing redraws; before and after, it is
// not in the tree at all. The shade is one gradient, built once.

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Text
import com.nuvio.tv.core.nuvioc.NuvioCRound139Rules
import com.nuvio.tv.ui.theme.NuvioTheme
import com.nuvio.tv.ui.theme.accentBrush
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull

private const val BAR_MS = 400f
private const val LINE_START_MS = 220f
private const val LINE_STEP_MS = 90f
private const val LINE_MS = 220f
private const val HOLD_MS = 10_000L
private const val QUICK_MS = 200
private const val CONTROLS_WAIT_MS = 15_000L
private const val BACK_MIN_MS_108 = 3_000L

/** [onScreen] is true only while something is drawn: the top-left logo waits for exactly that. */
@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
internal fun NuvioCParentalGuide105(
    warnings: List<ParentalWarning>,
    isVisible: Boolean,
    controlsVisible: Boolean,
    onScreen: MutableState<Boolean>?,
    onDone: () -> Unit,
    modifier: Modifier = Modifier,
    beforeShow: suspend () -> Unit = {}
) {
    val totalMs = LINE_START_MS + LINE_STEP_MS * (warnings.size - 1).coerceAtLeast(0) + LINE_MS
    val clock = remember { Animatable(0f) } // ms into the entrance
    val gone = remember { Animatable(1f) } // the quick fade when the controls open
    var drawn by remember { mutableStateOf(false) }
    val controls by rememberUpdatedState(controlsVisible)
    val done by rememberUpdatedState(onDone)

    LaunchedEffect(isVisible) {
        if (!isVisible) return@LaunchedEffect
        try {
            beforeShow() // the TV's own HDR badge goes first (round 82)
            if (withTimeoutOrNull(CONTROLS_WAIT_MS) { snapshotFlow { controls }.first { !it } } != null) {
                clock.snapTo(0f)
                gone.snapTo(1f)
                drawn = true
                onScreen?.value = true
                clock.animateTo(totalMs, tween(totalMs.toInt(), easing = LinearEasing))
                val holdFrom108 = android.os.SystemClock.uptimeMillis()
                val short = com.nuvio.tv.NuvioCFeatures.PARENTAL_SHORT_139 // [fork] round 139
                val hold = if (short) (NuvioCRound139Rules.WARNINGS_MS - totalMs.toLong()).coerceAtLeast(NuvioCRound139Rules.WARNINGS_BACK_MS) else HOLD_MS
                var opened = withTimeoutOrNull(hold) { snapshotFlow { controls }.first { it } } == true
                if (com.nuvio.tv.NuvioCFeatures.PARENTAL_RETURN_108) {
                    // [fork] round 108 PARENTAL_RETURN_108: hidden while something is over the picture, then simply back for the
                    // time that was left (three seconds at least, so it can be read)
                    var left = hold
                    var since = holdFrom108
                    while (opened) {
                        left = (left - (android.os.SystemClock.uptimeMillis() - since)).let { if (short) NuvioCRound139Rules.warningsBack(it) else it.coerceAtLeast(BACK_MIN_MS_108) }
                        gone.animateTo(0f, tween(QUICK_MS))
                        onScreen?.value = false
                        if (short && left == 0L) break // as good as read
                        snapshotFlow { controls }.first { !it }
                        onScreen?.value = true
                        gone.animateTo(1f, tween(QUICK_MS))
                        since = android.os.SystemClock.uptimeMillis()
                        opened = withTimeoutOrNull(left) { snapshotFlow { controls }.first { it } } == true
                    }
                }
                if (opened) gone.animateTo(0f, tween(QUICK_MS)) else clock.animateTo(0f, tween(totalMs.toInt(), easing = LinearEasing))
            }
        } finally {
            drawn = false
            onScreen?.value = false
        }
        done() // only at its own end: a stream change has already reset the guide
    }
    if (!drawn || warnings.isEmpty()) return

    val severities = remember(warnings) { warnings.map { it.severity } }
    val bar = nuvioCWorstBarBrush81(severities) ?: NuvioTheme.palette.accentBrush()
    Box(
        modifier = modifier
            .size(width = 440.dp, height = 300.dp)
            .graphicsLayer { alpha = gone.value; compositingStrategy = CompositingStrategy.ModulateAlpha }
            .drawWithCache {
                // an ellipse out of the corner: a circle, squashed to the box
                val shade = Brush.radialGradient(
                    0f to Color.Black.copy(alpha = 0.66f),
                    0.35f to Color.Black.copy(alpha = 0.46f),
                    0.65f to Color.Black.copy(alpha = 0.18f),
                    0.85f to Color.Black.copy(alpha = 0.05f),
                    1f to Color.Transparent,
                    center = Offset.Zero,
                    radius = size.width
                )
                val squash = size.height / size.width
                onDrawBehind {
                    drawContext.canvas.save()
                    drawContext.transform.scale(1f, squash, Offset.Zero)
                    drawRect(shade, size = Size(size.width, size.width), alpha = FastOutSlowInEasing.transform((clock.value / BAR_MS).coerceIn(0f, 1f)))
                    drawContext.canvas.restore()
                }
            }
    ) {
        Row(Modifier.padding(start = NuvioTheme.spacing.xxl, top = NuvioTheme.spacing.xl)) {
            Column(
                modifier = Modifier
                    .drawBehind {
                        val grown = FastOutSlowInEasing.transform((clock.value / BAR_MS).coerceIn(0f, 1f))
                        val w = 3.dp.toPx()
                        if (grown > 0f) drawRoundRect(bar, size = Size(w, size.height * grown), cornerRadius = CornerRadius(w / 2, w / 2))
                    }
                    .padding(start = 13.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                warnings.forEachIndexed { i, warning ->
                    Row(
                        modifier = Modifier
                            .height(21.dp)
                            .graphicsLayer {
                                alpha = ((clock.value - LINE_START_MS - i * LINE_STEP_MS) / LINE_MS).coerceIn(0f, 1f)
                                compositingStrategy = CompositingStrategy.ModulateAlpha
                            },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(warning.label, fontSize = 13.sp, color = Color.White, fontWeight = FontWeight.SemiBold)
                        Text(" · ", fontSize = 13.sp, color = Color.White.copy(alpha = 0.6f))
                        Text(warning.severity, fontSize = 13.sp, color = nuvioCSeverityColor(warning.severity) ?: Color.White.copy(alpha = 0.75f), fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}
