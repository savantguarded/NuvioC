package com.nuvio.tv.ui.screens.player

// [fork] Nuvio C round 120, the loading page: the length for its line of facts, and the line that says a source was left.

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import com.nuvio.tv.NuvioCFeatures
import com.nuvio.tv.core.nuvioc.NuvioCRound120Rules
import com.nuvio.tv.ui.util.nuvioCRuntimeMinutes
import com.nuvio.tv.ui.util.nuvioCRuntimeText

/** "2h 28m", of the episode or the film; null when unknown. */
internal fun PlayerRuntimeController.nuvioCLength120(season: Int?, episode: Int?): String? {
    if (!NuvioCFeatures.LOADING_SMALL_120) return null
    val minutes = if (season != null && episode != null) metaVideos.firstOrNull { it.season == season && it.episode == episode }?.runtime else nuvioCRuntimeMinutes(nuvioCMetaRuntime)
    return minutes?.takeIf { it > 0 }?.let(::nuvioCRuntimeText)
}

/** One line above the file name while the next source opens; gone with the loading page. */
internal object NuvioCSkippedNote120 {
    private var text by mutableStateOf<String?>(null)
    private var count = 0

    fun skipped(message: String) {
        count++
        text = NuvioCRound120Rules.skipped(count, message)
    }

    @Composable
    fun shown(): String? {
        DisposableEffect(Unit) { onDispose { text = null; count = 0 } }
        return text
    }
}

/** The ratings at three quarters: logos of 12 dp, numbers of 10.5 sp. */
@Composable
internal fun NuvioCSmallRatings120(content: @Composable () -> Unit) {
    if (!NuvioCFeatures.LOADING_SMALL_120) return content()
    val now = LocalDensity.current
    CompositionLocalProvider(LocalDensity provides remember(now) { Density(now.density * 0.75f, now.fontScale * (10.5f / 12f) / 0.75f) }, content = content)
}
