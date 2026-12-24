package com.nuvio.tv.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.tv.material3.MaterialTheme
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.nuvio.tv.R
import com.nuvio.tv.ui.theme.NuvioPrimitives
import com.nuvio.tv.ui.theme.NuvioTheme
import com.nuvio.tv.ui.theme.brandWordmarkResource

@Composable
fun StartupSplashScreen(
    profileColorHex: String?,
    profileBackgroundUrl: String?,
    backgroundCacheKey: String? = null,
    skipGradient: Boolean = false,
    brandWordmarkRes: Int? = null,
    modifier: Modifier = Modifier
) {
    val avatarColor = remember(profileColorHex) {
        profileColorHex?.let {
            runCatching { Color(android.graphics.Color.parseColor(it)) }.getOrNull()
        } ?: NuvioPrimitives.blue500
    }

    Box(modifier = modifier.fillMaxSize().background(Color.Black)) {
        if (!profileBackgroundUrl.isNullOrBlank()) {
            val context = LocalContext.current
            val imageRequest = remember(context, profileBackgroundUrl, backgroundCacheKey) {
                val imageData: Any = if (profileBackgroundUrl.startsWith("file:")) {
                    java.io.File(java.net.URI(profileBackgroundUrl))
                } else {
                    NuvioCProfileBg.model(context, profileBackgroundUrl) // [fork] profile_bg_preload (was the link)
                }
                val request = ImageRequest.Builder(context)
                    .data(imageData)
                    .crossfade(false)
                val nuvioCKey = NuvioCProfileBg.cacheKey(profileBackgroundUrl) ?: backgroundCacheKey // [fork] profile_bg_preload
                if (nuvioCKey != null) {
                    request.memoryCacheKey(nuvioCKey)
                        .diskCacheKey(nuvioCKey)
                        .placeholderMemoryCacheKey(nuvioCKey)
                }
                request.build()
            }
            if (com.nuvio.tv.NuvioCFeatures.PROFILE_BG_V66 && com.nuvio.tv.NuvioCFeatures.PROFILE_BG_WHOLE && com.nuvio.tv.ui.screens.profile.nuvioCProfileLeft()) {
                // [fork] round 66 profile_bg_v66: the profile screen's own box, left fade and shade, so the hand-over shows no change
                Box(Modifier.fillMaxSize().background(com.nuvio.tv.ui.screens.profile.NUVIO_C_PROFILE_BG_BASE)) {
                    Box(Modifier.align(Alignment.CenterEnd).let { with(com.nuvio.tv.ui.screens.profile.NuvioCProfileBgBox) { it.box() } }) {
                        AsyncImage(model = imageRequest, contentDescription = null, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                        com.nuvio.tv.ui.screens.profile.NuvioCProfileShade()
                    }
                    // [fork] round 70 SPLASH_LOGO_GENRES: the background title's logo and genres at the bottom right, as on the profile screen
                    NuvioCTrendingBg.entryForUrl(profileBackgroundUrl)?.let { e -> NuvioCSplashTitle70(e, Modifier.align(Alignment.BottomEnd)) }
                }
            } else
            AsyncImage(
                model = imageRequest,
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
        } else if (!skipGradient) {
            val (verticalBrush, horizontalBrush) = remember(avatarColor) {
                val baseBg = Color(0xFF121212)
                val baseBgElevated = NuvioPrimitives.neutral875
                val gradientTop = lerp(baseBgElevated, avatarColor, 0.3f)
                val gradientMid = lerp(baseBg, avatarColor, 0.14f)
                val halfFadeStrong = avatarColor.copy(alpha = 0.26f)
                val halfFadeSoft = avatarColor.copy(alpha = 0.08f)
                Brush.verticalGradient(
                    colorStops = arrayOf(
                        0f to gradientTop,
                        0.42f to gradientMid,
                        1f to baseBg
                    )
                ) to Brush.horizontalGradient(
                    colorStops = arrayOf(
                        0f to halfFadeStrong,
                        0.45f to halfFadeSoft,
                        0.72f to Color.Transparent,
                        1f to Color.Transparent
                    )
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                    .background(brush = verticalBrush)
                    .background(brush = horizontalBrush)
            )
        }

        if (com.nuvio.tv.NuvioCFeatures.STARTUP_STATIC) { // [fork] round 27 startup_static: still logo, nothing animated
            NuvioCStartupStatic(
                logoRes = brandWordmarkRes ?: NuvioTheme.currentTheme.brandWordmarkResource,
                contentDescription = stringResource(R.string.cd_nuvio_logo),
                modifier = Modifier.fillMaxSize()
            )
        } else
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            BrandWordmark(
                modifier = Modifier.height(48.dp),
                contentDescription = stringResource(R.string.cd_nuvio_logo),
                drawableOverride = brandWordmarkRes
            )
            Spacer(modifier = Modifier.height(NuvioTheme.spacing.xxl))
            LoadingIndicator(modifier = Modifier.size(NuvioTheme.spacing.xxxl))
        }
    }
}


/** [fork] round 70 SPLASH_LOGO_GENRES: the profile screen's title block (logo or title, then the year · genres line). */
@Composable
private fun NuvioCSplashTitle70(entry: NuvioCTrendingBg.Entry, modifier: Modifier) {
    val still = com.nuvio.tv.NuvioCFeatures.PROFILE_STILL_121 && com.nuvio.tv.NuvioCFeatures.PROFILE_TITLE_120
    if (still && remember(entry.id) { com.nuvio.tv.ui.screens.profile.NuvioCTitleUp121.id != entry.id }) { // [fork] round 121
        com.nuvio.tv.ui.screens.profile.NuvioCProfileTitle120(entry, modifier)
        return
    }
    val context = LocalContext.current
    androidx.compose.foundation.layout.Column(
        modifier = modifier.padding(end = if (com.nuvio.tv.NuvioCFeatures.PROFILE_TITLE_EDGE_90) 28.dp else 40.dp, bottom = 30.dp) /* [fork] round 90 */.widthIn(max = 320.dp),
        horizontalAlignment = Alignment.End,
        verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(4.dp)
    ) {
        if (entry.logo != null) AsyncImage(
            model = ImageRequest.Builder(context).data(entry.logo).size(500, 200).build(),
            contentDescription = entry.title, contentScale = ContentScale.Fit, alignment = Alignment.BottomEnd,
            modifier = Modifier.width(200.dp).height(64.dp)
        ) else androidx.tv.material3.Text(entry.title, style = MaterialTheme.typography.titleLarge, fontWeight = androidx.compose.ui.text.font.FontWeight.ExtraBold, color = Color.White, maxLines = 2)
        val line = entry.line.ifBlank { entry.meta }
        if (line.isNotBlank() || still) androidx.tv.material3.Text(line.ifBlank { " " }, style = MaterialTheme.typography.labelMedium, color = Color.White.copy(alpha = 0.82f), maxLines = 1)
    }
}
