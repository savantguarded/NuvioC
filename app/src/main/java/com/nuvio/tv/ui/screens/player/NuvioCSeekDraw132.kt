package com.nuvio.tv.ui.screens.player

// [fork] Nuvio C round 132 SEEK_DRAW_132: the seek bar's fill as a value that only drawing reads.

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import kotlinx.coroutines.flow.collectLatest

internal object NuvioCSeekFill132 {
    /** [position] of [duration], 0 to 1. */
    fun share(position: Long, duration: Long): Float = if (duration > 0) (position.toFloat() / duration.toFloat()).coerceIn(0f, 1f) else 0f
}

/** Follows [part] of the time in [ms] steps, as the bar did before. */
@Composable
internal fun rememberNuvioCFill132(ms: Int, time: State<PlaybackTimelineState>, part: (PlaybackTimelineState) -> Long): State<Float> {
    fun now() = NuvioCSeekFill132.share(part(time.value), time.value.duration)
    val fill = remember(time) { Animatable(now()) }
    LaunchedEffect(time) { snapshotFlow { now() }.collectLatest { fill.animateTo(it, tween(ms)) } }
    return remember(fill) { fill.asState() }
}
