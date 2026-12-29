package com.nuvio.tv.ui.screens.livetv

// [fork] Nuvio C round 133 LIVE_MOTION_133: a list and its highlight on one clock. Before, the list followed a spring and the ring a
// timer of its own, so with a held key they drifted apart, and Fixed looked the same as Gliding. Now Focus movement decides:
// Fixed = the ring stands still and the list moves under it; Gliding = the ring travels and the list moves only past its edge.
// The clock counts frames, not time: a slow frame moves both on by one step instead of a leap. All of it is read while drawing.

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.lerp
import com.nuvio.tv.core.nuvioc.NuvioCRound133Rules
import com.nuvio.tv.ui.components.NuvioCFocusMove106
import kotlinx.coroutines.flow.collectLatest
import kotlin.math.abs

internal class LiveMotion133(start: Float) {
    /** How far the list has moved, in its own measure (lines, or dp where lines differ in height). */
    var at by mutableFloatStateOf(start); private set
    /** Where it is going. */
    var aim = start; private set
    private var from by mutableStateOf<LiveSpot?>(null)
    private var to by mutableStateOf<LiveSpot?>(null)
    private var way by mutableFloatStateOf(1f)
    private var landedAt = 0L

    /** The ring as it stands on the screen: its [LiveSpot.line] counts from the top edge of the list. */
    fun ring(): LiveSpot? {
        val t = to ?: return null
        val f = from ?: return t
        val p = way
        return if (p >= 1f) t else LiveSpot(f.line + (t.line - f.line) * p, lerp(f.x, t.x, p), lerp(f.w, t.w, p), lerp(f.h, t.h, p))
    }

    /** [far] = a leap longer than this is not travelled. */
    suspend fun go(target: Float, spot: LiveSpot?, gliding: Boolean, far: Float) {
        val here = ring()
        val there = spot?.let { it.copy(line = it.line - target) }
        val time = android.os.SystemClock.uptimeMillis()
        val gap = time - landedAt
        landedAt = time
        val start = at
        val leap = abs(start - target) > far
        val travels = gliding && here != null && there != null && !leap
        aim = target
        way = 0f; from = if (travels) here else null; to = there
        if (leap || start == target && !travels) { at = target; way = 1f; return }
        val ms = NuvioCRound133Rules.stepMs(gap)
        val easing = if (gap < NuvioCRound133Rules.STEP_MS) LinearEasing else LinearOutSlowInEasing
        var done = 0f
        var before = 0L
        while (done < ms) {
            val frame = withFrameNanos { it }
            if (before != 0L) done += ((frame - before) / 1_000_000f).coerceAtMost(NuvioCRound133Rules.FRAME_MS)
            before = frame
            val p = easing.transform((done / ms).coerceAtMost(1f))
            at = if (p >= 1f) target else start + (target - start) * p
            way = p
        }
    }
}

/** [aim] gets the setting and where the list stands or is going; [spot] is the highlight's place in the list, null without it. */
@Composable
internal fun rememberLiveMotion133(start: () -> Float, far: () -> Float, spot: () -> LiveSpot?, aim: (gliding: Boolean, now: Float) -> Float): LiveMotion133 {
    val motion = remember { LiveMotion133(start()) }
    val where by rememberUpdatedState(aim)
    val lit by rememberUpdatedState(spot)
    val limit by rememberUpdatedState(far)
    val context = LocalContext.current
    LaunchedEffect(Unit) { NuvioCFocusMove106.reload(context) }
    LaunchedEffect(Unit) {
        snapshotFlow { where(NuvioCFocusMove106.gliding.value, motion.aim) to lit() }.collectLatest { (target, s) -> motion.go(target, s, NuvioCFocusMove106.gliding.value, limit()) }
    }
    return motion
}
