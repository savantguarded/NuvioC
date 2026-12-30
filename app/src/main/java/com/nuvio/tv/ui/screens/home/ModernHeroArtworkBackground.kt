package com.nuvio.tv.ui.screens.home

import android.os.SystemClock
import androidx.compose.animation.core.TweenSpec
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import coil3.request.ImageRequest
import com.nuvio.tv.core.player.LocalBackgroundTrailerController
import com.nuvio.tv.domain.model.BackgroundMode
import com.nuvio.tv.ui.components.artwork.ArtworkBackgroundPainter
import com.nuvio.tv.ui.components.artwork.ArtworkBackgroundSpec
import com.nuvio.tv.ui.components.artwork.ArtworkPaletteLoader
import com.nuvio.tv.ui.theme.NuvioComponents
import com.nuvio.tv.ui.theme.NuvioLayout
import com.nuvio.tv.ui.theme.NuvioTheme
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first

private const val SIDE_FADE_FRACTION = 0.45f
private const val BOTTOM_FADE_FRACTION = 0.3f
private const val FULLSCREEN_SIDE_FADE_FRACTION = 0.9f
private const val FULLSCREEN_BOTTOM_FADE_FRACTION = 0.43f

internal object HeroArtworkState {
    var reachesUnderSidebar by mutableStateOf(false)
}

@Stable
internal class HeroArtworkSource {
    var url by mutableStateOf<String?>(null)
    var slots by mutableStateOf<HeroBackdropSlotController<ImageRequest>?>(null)
    var readyUrl by mutableStateOf<String?>(null)
    val loadedUrl: String? get() = slots?.loadedImageModel?.data as? String
    private val heroFade = MutableStateFlow<HeroFade?>(null)

    fun onHeroChanging() {
        heroFade.value = null
    }

    fun onHeroFading(model: ImageRequest, spec: TweenSpec<Float>) {
        heroFade.value = HeroFade(model.data, spec)
    }

    fun onHeroChanged(model: ImageRequest) {
        heroFade.compareAndSet(null, HeroFade(model.data, null))
    }

    suspend fun awaitHeroFade(url: String): TweenSpec<Float>? =
        heroFade.filterNotNull().first { it.url == url }.spec
}

private class HeroFade(val url: Any, val spec: TweenSpec<Float>?)

internal fun heroArtworkSpec(
    mode: BackgroundMode,
    fullScreen: Boolean,
    screenWidth: Dp,
    screenHeight: Dp,
    backdropHeight: Dp,
    startInset: Dp,
    isRtl: Boolean
): ArtworkBackgroundSpec? {
    if (mode == BackgroundMode.NORMAL) return null
    val contentWidth = screenWidth - startInset
    val mediaWidth = if (fullScreen) contentWidth else contentWidth * MODERN_HERO_MEDIA_WIDTH_FRACTION
    val overhang = if (fullScreen) NuvioTheme.spacing.none else NuvioTheme.spacing.huge
    return ArtworkBackgroundSpec(
        mode = mode,
        screenWidth = screenWidth.value,
        screenHeight = screenHeight.value,
        mediaLeft = if (isRtl) -overhang.value else (screenWidth + overhang - mediaWidth).value,
        mediaWidth = mediaWidth.value,
        mediaHeight = if (fullScreen) screenHeight.value else backdropHeight.value,
        sideFade = if (fullScreen) FULLSCREEN_SIDE_FADE_FRACTION else SIDE_FADE_FRACTION,
        bottomFade = if (fullScreen) FULLSCREEN_BOTTOM_FADE_FRACTION else BOTTOM_FADE_FRACTION,
        isRtl = isRtl
    )
}

internal fun Modifier.clipBesideSidebar(startInset: Dp): Modifier {
    if (startInset.value <= 0f) return this
    val overlap = NuvioComponents.tokens.sidebar.legacyCollapsedWidth - NuvioLayout.tokens.sidebarContentOffset
    return drawWithContent {
        val isRtl = layoutDirection == LayoutDirection.Rtl
        clipRect(
            left = if (isRtl) -size.width else overlap.toPx(),
            top = -size.height,
            right = if (isRtl) size.width - overlap.toPx() else size.width * 2,
            bottom = size.height * 2
        ) {
            this@drawWithContent.drawContent()
        }
    }
}

@Composable
internal fun ModernHeroArtworkBackground(
    source: HeroArtworkSource,
    spec: ArtworkBackgroundSpec,
    startInset: Dp,
    bgColor: Color,
    nuvioCAlpha: (() -> Float)? = null // [fork] round 132 FEATURED_GROUND_132: 0 while the carousel is up, whose own colours are behind the rows then
) {
    val context = LocalContext.current
    val loader = remember(context, spec, bgColor) { ArtworkPaletteLoader(context, spec, bgColor) }
    val painter = remember(loader) {
        ArtworkBackgroundPainter(spec, loader.cachedOrEmpty(HeroBackdropState.lastDisplayedUrl))
    }

    LaunchedEffect(painter) {
        snapshotFlow { source.url }
            .filterNotNull()
            .collectLatest { url ->
                val requestedAt = SystemClock.uptimeMillis()
                val palette = loader.load(url) { snapshotFlow { source.loadedUrl }.first { it == url } }
                source.readyUrl = url
                // [fork] round 133 FEATURED_SMOOTH_133: no colour change while the carousel is on the move; none to see while it is up
                if (nuvioCAlpha != null && com.nuvio.tv.NuvioCFeatures.FEATURED_SMOOTH_133) {
                    val at = snapshotFlow { nuvioCAlpha() }.first { it <= 0f || it >= 1f }
                    if (at <= 0f && painter.palette !== palette) { painter.fadeTo(palette, androidx.compose.animation.core.snap()); return@collectLatest }
                }
                if (painter.palette === palette) {
                    painter.smoothTextures()
                } else {
                    painter.fadeTo(palette, source.awaitHeroFade(url) ?: heroBackdropFadeSpec(requestedAt))
                }
            }
    }

    val trailerController = LocalBackgroundTrailerController.current
    if (trailerController != null) {
        DisposableEffect(trailerController, painter) {
            trailerController.registerSurround(painter)
            onDispose { trailerController.unregisterSurround(painter) }
        }
    }

    // [fork] round 133 FEATURED_SMOOTH_133: drawn once and faded as a finished picture, not drawn again for every frame of the move
    val nuvioCStill137 = LocalNuvioCStill137.current // [fork] round 137 FEATURED_STILL_137: stands still and is whole sooner
    if (nuvioCAlpha != null && com.nuvio.tv.NuvioCFeatures.FEATURED_SMOOTH_133) Spacer(
        Modifier.fillMaxSize().graphicsLayer {
            alpha = if (nuvioCStill137 != null) com.nuvio.tv.core.nuvioc.NuvioCRound137Rules.colours(nuvioCAlpha()) else (nuvioCAlpha() / 0.35f).coerceIn(0f, 1f)
            if (nuvioCStill137 != null) translationY = nuvioCStill137()
            compositingStrategy = androidx.compose.ui.graphics.CompositingStrategy.ModulateAlpha
        }.drawBehind { if (trailerController?.isDrawing(painter) != true) with(painter) { drawFrame(startInset = startInset.toPx(), over = true) } }
    ) else Spacer(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer()
            .drawBehind {
                if (trailerController?.isDrawing(painter) == true) return@drawBehind
                val nuvioCNow = nuvioCAlpha?.invoke() ?: 1f
                if (nuvioCNow > 0f) with(painter) { drawFrame(startInset = startInset.toPx(), alpha = nuvioCNow) }
            }
    )
}
