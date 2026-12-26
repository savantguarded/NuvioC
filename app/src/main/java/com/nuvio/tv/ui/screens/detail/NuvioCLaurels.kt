package com.nuvio.tv.ui.screens.detail

// [fork] Nuvio C laurels build (DETAIL_LAURELS, 2026-12-16; canvas "Nuvio C: Details top area", C2 artboards).
// Award laurels in the details page's top-right corner, over a soft radial shade from that corner. Data: the award list
// the Information Awards line already loads (NuvioCDetailInfoStore), so no new lookup and no wait on the page opening.
// A layer of its own: it fades in (300 ms) when the awards arrive, nothing else moves. It fades out and rises 7 dp over
// the first 96 dp of page scroll (read at draw time, no recomposition), dims with the hero block over a background
// trailer and is gone during a full-screen trailer. Never focusable. Rules in core/nuvioc/NuvioCLaurelRules.kt.

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.blur
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.nuvio.tv.core.nuvioc.NuvioCLaurelRules
import com.nuvio.tv.domain.model.ContentType
import com.nuvio.tv.domain.model.Meta
import kotlin.math.sqrt

private val SHADE_W = 490.dp
private val SHADE_H = 150.dp
private val ROW_TOP = 30.dp
private val ROW_END = 48.dp
private val LAUREL_GAP = 14.dp
private val BRANCH_H = 28.dp
private val BRANCH_W = 14.dp // the artboard's 24 x 48 branch at 28 dp tall
private val BRANCH_TEXT_GAP = 2.dp
private val TEXT_MIN_W = 59.dp
private const val FADE_MS = 300

/** Laurels and their shade, top right of the details page. Call inside the page's full-screen Box. */
@Composable
internal fun BoxScope.NuvioCDetailLaurels(
    meta: Meta,
    listState: LazyListState,
    fullScreenTrailer: Boolean,
    backgroundTrailer: Boolean
) {
    if (!com.nuvio.tv.NuvioCFeatures.DETAIL_LAURELS) return
    val info by NuvioCDetailInfoStore.current.collectAsState()
    val isShow = meta.type == ContentType.SERIES || meta.type == ContentType.TV ||
        meta.apiType.equals("series", ignoreCase = true) || meta.apiType.equals("tv", ignoreCase = true)
    val awards = info?.takeIf { it.metaId == meta.id }?.awards
    val laurels = remember(meta.id, awards, isShow) { NuvioCLaurelRules.laurels(awards, isShow) }
    if (laurels.isEmpty()) return

    // fade in once the awards are there (and back after a full-screen trailer); one level with the hero over a trailer
    val shown = remember(meta.id) { Animatable(0f) }
    LaunchedEffect(meta.id, fullScreenTrailer) {
        if (fullScreenTrailer) shown.snapTo(0f) else shown.animateTo(1f, tween(FADE_MS))
    }
    val trailerDim by animateFloatAsState(
        targetValue = if (backgroundTrailer) NUVIO_C_BLOCK_ALPHA_61 else 1f,
        animationSpec = tween(FADE_MS),
        label = "nuvioCLaurelDim"
    )
    if (fullScreenTrailer && shown.value == 0f) return

    Box(
        modifier = Modifier
            .align(Alignment.TopEnd)
            .graphicsLayer {
                val p = NuvioCLaurelRules.scrollProgress(listState.firstVisibleItemIndex, listState.firstVisibleItemScrollOffset, density)
                alpha = NuvioCLaurelRules.scrollAlpha(p) * shown.value * trailerDim
                translationY = -NuvioCLaurelRules.RISE_DP * density * p
            }
    ) {
        Box(Modifier.size(SHADE_W, SHADE_H).align(Alignment.TopEnd).drawBehind { cornerShade() })
        Row(
            modifier = Modifier.align(Alignment.TopEnd).padding(top = ROW_TOP, end = ROW_END),
            horizontalArrangement = Arrangement.spacedBy(LAUREL_GAP),
            verticalAlignment = Alignment.CenterVertically
        ) {
            laurels.forEach { LaurelItem(it) }
        }
    }
}

/** Radial black from the top-right corner: 62% there, clear at 70% of the CSS ellipse (farthest corner). */
private fun DrawScope.cornerShade() {
    val w = size.width
    val h = size.height
    if (w <= 0f || h <= 0f) return
    val r = h * sqrt(2f)
    withTransform({ scale(scaleX = w / h, scaleY = 1f, pivot = Offset(w, 0f)) }) {
        drawRect(
            brush = Brush.radialGradient(
                0f to Color.Black.copy(alpha = if (com.nuvio.tv.NuvioCFeatures.LAURELS_LEGIBLE) 0.72f else 0.62f), // [fork] laurels b: darker over bright backdrops
                0.7f to Color.Transparent,
                1f to Color.Transparent,
                center = Offset(w, 0f),
                radius = r
            ),
            topLeft = Offset(w - h, 0f),
            size = Size(h, h)
        )
    }
}

@Composable
private fun LaurelItem(laurel: NuvioCLaurelRules.Laurel) {
    val branch = Color.White.copy(alpha = 0.82f)
    Row(verticalAlignment = Alignment.CenterVertically) {
        LaurelBranch(branch, mirrored = false)
        Spacer(Modifier.size(if (com.nuvio.tv.NuvioCFeatures.LAURELS_CLOSE_123) BRANCH_TEXT_GAP + 1.dp else BRANCH_TEXT_GAP))
        Column(
            modifier = if (com.nuvio.tv.NuvioCFeatures.LAURELS_CLOSE_123) Modifier else Modifier.widthIn(min = TEXT_MIN_W), // [fork] round 123: as wide as its text
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = laurel.label,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 7.sp, lineHeight = 9.sp, letterSpacing = 0.16.em, shadow = laurelTextShadow()),
                fontWeight = FontWeight.SemiBold,
                color = Color.White.copy(alpha = 0.72f),
                maxLines = 1,
                softWrap = false,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(1.5.dp))
            Text(
                text = laurel.title,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, lineHeight = 12.sp, letterSpacing = 0.sp, shadow = laurelTextShadow()),
                fontWeight = FontWeight.SemiBold,
                color = Color.White.copy(alpha = 0.90f),
                maxLines = 1,
                softWrap = false,
                textAlign = TextAlign.Center
            )
        }
        Spacer(Modifier.size(if (com.nuvio.tv.NuvioCFeatures.LAURELS_CLOSE_123) BRANCH_TEXT_GAP + 1.dp else BRANCH_TEXT_GAP))
        LaurelBranch(branch, mirrored = true)
    }
}

// The artboard's branch in its 24 x 48 box: one stem curve and seven leaves (cx, cy, rotation).
private val LEAVES = listOf(
    Triple(12f, 6f, 20f), Triple(6.5f, 13f, -35f), Triple(13.5f, 15f, 40f), Triple(5f, 23f, -55f),
    Triple(12.5f, 25f, 50f), Triple(6.5f, 33f, -70f), Triple(14f, 34f, 60f)
)

/** [fork] laurels b LAURELS_LEGIBLE: soft dark shadow so the text holds over white backdrops. */
private fun laurelTextShadow(): androidx.compose.ui.graphics.Shadow? =
    if (com.nuvio.tv.NuvioCFeatures.LAURELS_LEGIBLE) androidx.compose.ui.graphics.Shadow(Color.Black.copy(alpha = 0.65f), Offset(0f, 1f), 6f) else null

@Composable
private fun LaurelBranch(color: Color, mirrored: Boolean) {
    if (!com.nuvio.tv.NuvioCFeatures.LAURELS_LEGIBLE) { LaurelBranchShape(color, mirrored, Modifier); return }
    Box(Modifier.size(BRANCH_W, BRANCH_H)) {
        // blurred dark copy just below the branch (blur needs Android 12+; older TVs get no shadow, branch unchanged)
        LaurelBranchShape(
            Color.Black.copy(alpha = 0.55f), mirrored,
            Modifier.offset(y = 0.5.dp).blur(2.dp, androidx.compose.ui.draw.BlurredEdgeTreatment.Unbounded)
        )
        LaurelBranchShape(color, mirrored, Modifier)
    }
}

@Composable
private fun LaurelBranchShape(color: Color, mirrored: Boolean, modifier: Modifier) {
    val stem = remember {
        Path().apply { moveTo(19f, 46f); cubicTo(7f, 38f, 4f, 20f, 12f, 3f) }
    }
    Canvas(modifier.size(BRANCH_W, BRANCH_H)) {
        val k = size.height / 48f
        withTransform({
            if (mirrored) scale(scaleX = -1f, scaleY = 1f, pivot = center)
            scale(scaleX = k, scaleY = k, pivot = Offset.Zero)
        }) {
            drawPath(stem, color, style = Stroke(width = 1.5f, cap = StrokeCap.Round))
            LEAVES.forEach { (cx, cy, deg) ->
                rotate(degrees = deg, pivot = Offset(cx, cy)) {
                    drawOval(color, topLeft = Offset(cx - 1.9f, cy - 4.4f), size = Size(3.8f, 8.8f))
                }
            }
        }
    }
}

/** [fork] laurels build BELL_HIDE_RELEASED: whether the details bell is drawn for this title (rule in NuvioCLaurelRules.bellShown). */
internal fun nuvioCBellShown(meta: Meta, bellOn: Boolean): Boolean {
    val isShow = meta.type == ContentType.SERIES || meta.type == ContentType.TV ||
        meta.apiType.equals("series", ignoreCase = true) || meta.apiType.equals("tv", ignoreCase = true)
    return NuvioCLaurelRules.bellShown(isShow, meta.released, meta.releaseInfo, bellOn, java.time.LocalDate.now())
}
