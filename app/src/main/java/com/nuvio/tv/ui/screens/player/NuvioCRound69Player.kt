package com.nuvio.tv.ui.screens.player

// [fork] Nuvio C round 69 player pieces: logo while seeking (SEEK_LOGO, board 9).

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.nuvio.tv.ui.components.NuvioCLogoSize
import com.nuvio.tv.ui.theme.NuvioTheme
import com.nuvio.tv.ui.util.nuvioCLogoContrast

/**
 * Clearlogo top-left while the seek overlay shows (fast-forward / rewind with the controls hidden), in the OSD's own
 * box and position, over the OSD's top shade. Same request as the OSD logo (same data, decode size and contrast), so
 * Coil serves it from memory. Drawn inside the seek overlay's AnimatedVisibility, so it fades with it.
 */
@Composable
internal fun NuvioCSeekLogo(logo: String?, contentDescription: String?) {
    val url = logo?.takeIf { it.isNotBlank() } ?: return
    var failed by remember(url) { mutableStateOf(false) }
    Box(Modifier.fillMaxSize()) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(if (com.nuvio.tv.NuvioCFeatures.OSD_SHADE) NUVIO_C_OSD_TOP_SHADE_HEIGHT else 150.dp)
                .align(Alignment.TopCenter)
                .background(nuvioCOsdTopBrush())
        )
        if (failed) return@Box
        val context = LocalContext.current
        val request = remember(context, url) {
            ImageRequest.Builder(context)
                .data(url)
                .crossfade(false)
                .size(640, 200)
                .nuvioCLogoContrast()
                .build()
        }
        var aspect by remember(url) { mutableStateOf(NuvioCLogoSize.known(url)) }
        AsyncImage(
            model = request,
            contentDescription = contentDescription,
            contentScale = ContentScale.Fit,
            alignment = Alignment.TopStart,
            colorFilter = nuvioCOsdColorFilter(),
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(start = NuvioTheme.spacing.xxl, top = NuvioTheme.spacing.xl)
                .then(
                    if (NuvioCLogoSize.enabled) Modifier.size(NuvioCLogoSize.OSD.sizeFor(aspect))
                    else Modifier.size(width = 280.dp, height = 64.dp)
                ),
            onSuccess = { aspect = NuvioCLogoSize.aspectOf(it) },
            onError = { failed = true }
        )
    }
}
