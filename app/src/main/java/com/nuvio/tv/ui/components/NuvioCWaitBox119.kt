package com.nuvio.tv.ui.components

// [fork] Nuvio C round 119 WAIT_SHIMMER_119: the plain boxes that hold a place while something loads, with the same soft light
// passing over them as the cards on Home. All boxes of a [NuvioCWaitGroup119] share one light, and it stands still while none of
// them is on screen: rows built ahead below the page cost nothing.

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import com.nuvio.tv.NuvioCFeatures
import com.nuvio.tv.ui.theme.NuvioTheme
import kotlinx.coroutines.delay

private const val PASS_MS = 1_600f
private const val UNSEEN_MS = 250L

private class Light119 {
    /** -1..2 across the box. */
    val at = mutableFloatStateOf(-1f)
    var seen = true
}

private val LocalLight119 = staticCompositionLocalOf<Light119?> { null }

@Composable
private fun rememberLight119(): Light119 {
    val light = remember { Light119() }
    LaunchedEffect(light) {
        var start = 0L
        while (true) {
            light.seen = false
            withFrameNanos { now ->
                if (start == 0L) start = now
                light.at.floatValue = -1f + 3f * (((now - start) / 1_000_000f) % PASS_MS / PASS_MS)
            }
            withFrameNanos { }
            if (!light.seen) delay(UNSEEN_MS)
        }
    }
    return light
}

/** One light for every box in [content]. */
@Composable
internal fun NuvioCWaitGroup119(content: @Composable () -> Unit) {
    if (!NuvioCFeatures.WAIT_SHIMMER_119) { content(); return }
    CompositionLocalProvider(LocalLight119 provides rememberLight119(), content = content)
}

/** The box itself; [modifier] gives its size. */
@Composable
internal fun NuvioCWaitBox119(modifier: Modifier, shape: Shape, color: Color = NuvioTheme.colors.BackgroundCard) {
    val light = if (NuvioCFeatures.WAIT_SHIMMER_119) LocalLight119.current ?: rememberLight119() else null
    Box(
        modifier.clip(shape).then(
            if (light == null) Modifier.drawBehind { drawRect(color) }
            else Modifier.drawBehind { light.seen = true }.placeholderCardShimmer(light.at, color)
        )
    )
}
