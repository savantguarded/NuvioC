package com.nuvio.tv.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layout
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Text
import com.nuvio.tv.NuvioCFeatures
import kotlin.math.min
import kotlin.math.roundToInt

// [fork] Nuvio C round 77 (canvas "Nuvio C: Round 77"): Starring line under hero synopses (STARRING_77),
// logo growing into free height (LOGO_GROW_77) and the Search query on the focused row title (SEARCH_ROW_QUERY_77).

object NuvioCStarring77 {
    const val NAMES = 3

    /** "A, B, C" from cast names (blank and repeated names dropped), or null when there is nothing to show. */
    fun line(names: List<String>?): String? {
        if (!NuvioCFeatures.STARRING_77 || names.isNullOrEmpty()) return null
        val picked = names.asSequence().map { it.trim() }.filter { it.isNotEmpty() }.distinct().take(NAMES).toList()
        return picked.takeIf { it.isNotEmpty() }?.joinToString(", ")
    }

    /** Row-title suffix for Modern Search, or null (unit-tested). */
    fun searchSuffix(query: String?): String? {
        if (!NuvioCFeatures.SEARCH_ROW_QUERY_77) return null
        val q = query?.trim()?.replace(Regex("\\s+"), " ")?.takeIf { it.isNotEmpty() } ?: return null
        val shown = if (q.length > 40) q.take(39).trimEnd() + "…" else q
        return "· results for “$shown”"
    }
}

/** The Search query shown after the focused row's title; null outside Modern Search. */
val LocalNuvioCSearchQuery77 = compositionLocalOf<String?> { null }

/** The line's text for [names] ("A, B, C"). */
private fun nuvioCStarringText(names: String): AnnotatedString =
    if (NuvioCFeatures.STARRING_E_79 && NuvioCFeatures.STARRING_GREY_80) {
        // [fork] round 80 STARRING_GREY_80: same label, names smaller and grey, split by commas
        // (STARRING_NAMES_LIFT_80: names at 65% so they stand apart from the 45% label)
        buildAnnotatedString {
            withStyle(SpanStyle(color = Color.White.copy(alpha = 0.45f), fontWeight = FontWeight.Medium, fontSize = 10.sp, letterSpacing = 1.4.sp)) { append("STARRING") }
            append("  ")
            withStyle(SpanStyle(color = Color.White.copy(alpha = if (NuvioCFeatures.STARRING_NAMES_LIFT_80) 0.65f else 0.55f), fontSize = 10.5.sp)) { append(names) }
        }
    } else if (NuvioCFeatures.STARRING_E_79) {
        // [fork] round 79 STARRING_E_79 (option E): small capitals label, brighter names split by faint dots
        buildAnnotatedString {
            withStyle(SpanStyle(color = Color.White.copy(alpha = 0.45f), fontWeight = FontWeight.Medium, fontSize = 10.sp, letterSpacing = 1.4.sp)) { append("STARRING") }
            append("  ")
            names.split(", ").forEachIndexed { i, n ->
                if (i > 0) withStyle(SpanStyle(color = Color.White.copy(alpha = 0.30f))) { append("  ·  ") }
                withStyle(SpanStyle(color = Color.White.copy(alpha = 0.88f), fontSize = 11.5.sp)) { append(n) }
            }
        }
    } else buildAnnotatedString {
        withStyle(SpanStyle(color = Color.White.copy(alpha = 0.45f), fontWeight = FontWeight.Medium)) { append("Starring ") }
        withStyle(SpanStyle(color = Color.White.copy(alpha = 0.66f))) { append(names) }
    }

/** Round 80 STARRING_WHOLE_NAMES_80: the most names (from the front) whose line width fits [maxWidth]; at least 1 (unit-tested). */
internal fun nuvioCStarringFitCount(widths: List<Int>, maxWidth: Int): Int {
    for (n in widths.size downTo 2) if (widths[n - 1] <= maxWidth) return n
    return 1
}

/** "STARRING A, B, C" on one line. With STARRING_WHOLE_NAMES_80 a name that doesn't fit is dropped whole instead of cut. */
@Composable
fun NuvioCStarringLine77(names: String, modifier: Modifier = Modifier) {
    // [fork] round 80c: start from the app text style so the line keeps the app font (80b fell back to the system font)
    val style = androidx.tv.material3.LocalTextStyle.current.copy(fontSize = 12.sp, lineHeight = 16.sp)
    if (NuvioCFeatures.STARRING_WHOLE_NAMES_80) {
        val measurer = rememberTextMeasurer()
        val candidates = remember(names) {
            val parts = names.split(", ").filter { it.isNotBlank() }
            parts.indices.map { nuvioCStarringText(parts.take(it + 1).joinToString(", ")) }
        }
        if (candidates.isEmpty()) return
        androidx.compose.foundation.layout.BoxWithConstraints(modifier) {
            val max = if (constraints.hasBoundedWidth) constraints.maxWidth else Int.MAX_VALUE
            val pick = remember(candidates, max) {
                val widths = candidates.map { measurer.measure(it, style, maxLines = 1, softWrap = false).size.width }
                candidates[nuvioCStarringFitCount(widths, max) - 1]
            }
            Text(text = pick, style = style, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
        }
        return
    }
    val text = remember(names) { nuvioCStarringText(names) }
    Text(
        text = text,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        maxLines = 1,
        softWrap = false,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier
    )
}

/**
 * Synopsis with the Starring line under it. The Starring line is measured first (it always keeps its one
 * line), the synopsis gets the height that is left, so it never pushes the line out. [starringWidth] = the
 * widest synopsis step, so a short synopsis doesn't cut the names early.
 */
@Composable
fun NuvioCSynopsisWithStarring77(
    gap: Dp,
    starringWidth: Dp?,
    synopsis: @Composable () -> Unit,
    starring: @Composable () -> Unit,
    modifier: Modifier = Modifier
) {
    Layout(contents = listOf(synopsis, starring), modifier = modifier) { (synM, starM), c ->
        val loose = c.copy(minWidth = 0, minHeight = 0)
        val starMax = starringWidth?.roundToPx()?.coerceAtMost(loose.maxWidth) ?: loose.maxWidth
        val star = starM.firstOrNull()?.measure(loose.copy(maxWidth = starMax))
        val gapPx = gap.roundToPx()
        val starH = star?.let { it.height + gapPx } ?: 0
        val synMaxH = if (c.hasBoundedHeight) (c.maxHeight - starH).coerceAtLeast(0) else Constraints.Infinity
        val syn = synM.firstOrNull()?.measure(loose.copy(maxHeight = synMaxH))
        val synH = syn?.height ?: 0
        val g = if (syn != null && synH > 0 && star != null) gapPx else 0
        val w = maxOf(syn?.width ?: 0, star?.width ?: 0).coerceIn(c.minWidth, c.maxWidth)
        val h = (synH + g + (star?.height ?: 0)).coerceIn(c.minHeight, c.maxHeight)
        layout(w, h) {
            syn?.place(0, 0)
            star?.place(0, synH + g)
        }
    }
}

object NuvioCLogoGrow77 {
    val MAX_HEIGHT: Dp = 120.dp
    val MAX_WIDTH: Dp = 320.dp
    const val MAX_SCALE = 1.4f

    /**
     * Pure rule (unit-tested): the logo box [baseW] x [baseH] grows to use [freeH] (the height the text
     * leaves), up to [maxH] tall, [maxW] wide and [maxScale] times; never smaller than the base box.
     */
    fun grow(baseW: Float, baseH: Float, freeH: Float, maxH: Float, maxW: Float, maxScale: Float = MAX_SCALE): Pair<Float, Float> {
        if (baseW <= 0f || baseH <= 0f) return baseW to baseH
        val capH = min(freeH, maxH)
        if (capH <= baseH) return baseW to baseH
        val s = min(min(capH / baseH, maxW / baseW), maxScale)
        if (s <= 1f) return baseW to baseH
        return baseW * s to baseH * s
    }
}

/** Home / Search logo: the area box ([NuvioCLogoSize.HOME]) grown into the free height (LOGO_GROW_77). */
fun Modifier.nuvioCLogoGrow77(aspect: Float?): Modifier = layout { m, c ->
    val base = NuvioCLogoSize.HOME.sizeFor(aspect)
    var w = base.width.toPx()
    var h = base.height.toPx()
    if (aspect != null && aspect.isFinite() && aspect > 0f && c.hasBoundedHeight) {
        val g = NuvioCLogoGrow77.grow(w, h, c.maxHeight.toFloat(), NuvioCLogoGrow77.MAX_HEIGHT.toPx(), NuvioCLogoGrow77.MAX_WIDTH.toPx())
        w = g.first; h = g.second
    }
    val cw = w.roundToInt().coerceIn(c.minWidth, c.maxWidth)
    val ch = h.roundToInt().coerceIn(c.minHeight, c.maxHeight)
    val p = m.measure(Constraints.fixed(cw, ch))
    layout(cw, ch) { p.place(0, 0) }
}
