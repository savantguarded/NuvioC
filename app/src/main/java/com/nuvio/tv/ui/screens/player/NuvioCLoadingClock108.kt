package com.nuvio.tv.ui.screens.player

// [fork] Nuvio C round 108 LOADING_SLIDE_108: one clock for the loading picture.
//
// Finding a source and starting the player are two screens that draw the same picture. Each ran its own animation, so the
// logo's breathing started over at the hand-over, and it leapt whenever the TV was too busy to draw for a moment (starting a
// player does that). The clock lives outside both screens and moves by at most two frames at a time: a busy moment makes the
// breathing pause and carry on, never jump.

import android.os.SystemClock
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import com.nuvio.tv.core.nuvioc.NuvioCRound108Rules

internal object NuvioCLoadingClock108 {
    private var ms = 0f
    private var seenAt = 0L

    /** Milliseconds into the picture; carries on when it was on screen a moment ago. */
    @Composable
    fun rememberMs(): State<Float> {
        val state = remember {
            if (SystemClock.uptimeMillis() - seenAt > KEEP_MS) ms = 0f
            seenAt = SystemClock.uptimeMillis()
            mutableFloatStateOf(ms)
        }
        LaunchedEffect(Unit) {
            var last = withFrameNanos { it }
            while (true) {
                val now = withFrameNanos { it }
                val step = NuvioCRound108Rules.frameStep((now - last) / 1_000_000f)
                last = now
                // both screens are up for a moment while one fades into the other: the later value counts
                ms = maxOf(ms, state.floatValue + step)
                seenAt = SystemClock.uptimeMillis()
                state.floatValue = ms
            }
        }
        return state
    }

    private const val KEEP_MS = 2_500L
}

/** 0 to 1 over [durationMs] once [run] is true, by the same rule: a busy moment slows it, nothing is skipped. */
@Composable
internal fun rememberNuvioCSteadyProgress108(run: Boolean, durationMs: Float): State<Float> {
    val state = remember { mutableFloatStateOf(0f) }
    LaunchedEffect(run) {
        if (!run) return@LaunchedEffect
        var last = withFrameNanos { it }
        while (state.floatValue < 1f) {
            val now = withFrameNanos { it }
            state.floatValue = (state.floatValue + NuvioCRound108Rules.frameStep((now - last) / 1_000_000f) / durationMs).coerceAtMost(1f)
            last = now
        }
    }
    return state
}
