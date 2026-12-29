package com.nuvio.tv.ui.screens.home

// [fork] Nuvio C round 132 FEATURED_GROUND_132: official's background colours (Cinematic, Main colour) for the Featured carousel.
// Official paints them from the poster in focus, which with Featured is a row under the carousel: its colour stood below a black
// carousel with a hard line between. Now the picture on show gives the colour of the whole page, and the rows bring theirs as they come up.

import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import com.nuvio.tv.NuvioCFeatures
import com.nuvio.tv.domain.model.BackgroundMode
import com.nuvio.tv.ui.components.artwork.ArtworkBackgroundPainter
import com.nuvio.tv.ui.components.artwork.ArtworkBackgroundSpec
import com.nuvio.tv.ui.components.artwork.ArtworkPaletteLoader
import com.nuvio.tv.ui.theme.NuvioTheme
import com.nuvio.tv.ui.util.isRtlLayout
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull

/** The picture's share of the width; it stands at the end of the line. */
private const val PICTURE = 0.91f
private const val SIDE_FADE = 0.80f
private const val FOOT_FADE = 0.45f
private const val SLIDE_MS = 420

@Stable
internal class NuvioCGround132(val painter: ArtworkBackgroundPainter) {
    /** The picture that has come in. */
    var loaded by mutableStateOf<String?>(null)
}

/** Null with the plain background ([mode] null or Normal): the carousel then looks as it always did. [next] is read ahead, so a slide brings its colour along. */
@Composable
internal fun rememberNuvioCGround132(mode: BackgroundMode?, url: String?, next: String?, height: Dp, screenHeight: Dp): NuvioCGround132? {
    if (!NuvioCFeatures.FEATURED_GROUND_132 || !NuvioCFeatures.FEATURED_V66 || mode == null || mode == BackgroundMode.NORMAL) return null
    val context = LocalContext.current
    val page = NuvioTheme.colors.Background
    val rtl = isRtlLayout()
    val width = LocalConfiguration.current.screenWidthDp.toFloat()
    val spec = remember(mode, width, height, screenHeight, rtl) {
        ArtworkBackgroundSpec(
            mode = mode, screenWidth = width, screenHeight = screenHeight.value, mediaLeft = if (rtl) 0f else width * (1f - PICTURE), mediaWidth = width * PICTURE,
            mediaHeight = height.value, sideFade = SIDE_FADE, bottomFade = FOOT_FADE, isRtl = rtl
        )
    }
    val loader = remember(context, spec, page) { ArtworkPaletteLoader(context, spec, page) }
    val ground = remember(loader) { NuvioCGround132(ArtworkBackgroundPainter(spec, loader.cachedOrEmpty(url))) }
    val now by rememberUpdatedState(url)
    val after by rememberUpdatedState(next)
    LaunchedEffect(ground) {
        snapshotFlow { now }.collectLatest { shown ->
            if (shown.isNullOrBlank()) return@collectLatest
            val palette = loader.load(shown) { withTimeoutOrNull(3_000) { snapshotFlow { ground.loaded }.first { it == shown } } }
            if (ground.painter.palette === palette) ground.painter.smoothTextures() else ground.painter.fadeTo(palette, tween(SLIDE_MS))
            delay(2_000) // its picture is fetched ahead by the slide; the colour is read once that is likely here
            after?.takeIf { it.isNotBlank() && it != shown }?.let { loader.load(it) {} }
        }
    }
    return ground
}
