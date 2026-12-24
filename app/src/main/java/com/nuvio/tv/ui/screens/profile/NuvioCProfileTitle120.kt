package com.nuvio.tv.ui.screens.profile

// [fork] Nuvio C round 120 PROFILE_TITLE_120: the logo and the line of the profile screen's picture, in a layer of their own. They
// were part of each picture, so while one picture faded over the other two logos stood on top of each other and the old
// one snapped away. Now the old title fades out, and the new one fades in once its logo is loaded.

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import coil3.SingletonImageLoader
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import com.nuvio.tv.NuvioCFeatures
import com.nuvio.tv.ui.components.NuvioCTrendingBg
import kotlinx.coroutines.withTimeoutOrNull

/** Round 121 PROFILE_STILL_121: the title standing whole on the profile screen; the start-up screen shows that one at once and fades any other in. */
internal object NuvioCTitleUp121 { @Volatile var id: String? = null }

private class Shown(val entry: NuvioCTrendingBg.Entry, val logo: ImageRequest?)

@Composable
internal fun NuvioCProfileTitle120(entry: NuvioCTrendingBg.Entry?, modifier: Modifier) {
    val context = LocalContext.current
    var shown by remember { mutableStateOf<Shown?>(null) }
    val alpha = remember { Animatable(0f) }
    LaunchedEffect(entry?.id) {
        NuvioCTitleUp121.id = null
        if (entry == null || shown?.entry?.id != entry.id) {
            if (alpha.value > 0f) alpha.animateTo(0f, tween(180))
            shown = null
            if (entry == null) return@LaunchedEffect
            val request = entry.logo?.let { ImageRequest.Builder(context).data(it).size(500, 200).build() }
            val loaded = request != null && withTimeoutOrNull(4_000L) { SingletonImageLoader.get(context).execute(request) } is SuccessResult
            shown = Shown(entry, request.takeIf { loaded })
        }
        alpha.animateTo(1f, tween(320))
        NuvioCTitleUp121.id = entry?.id
    }
    val now = shown ?: return
    Column(
        modifier.graphicsLayer { this.alpha = alpha.value }.padding(end = if (NuvioCFeatures.PROFILE_TITLE_EDGE_90) 28.dp else 40.dp, bottom = 30.dp).widthIn(max = 320.dp),
        horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        if (now.logo != null) Box(Modifier.width(200.dp).height(64.dp)) {
            AsyncImage(model = now.logo, contentDescription = now.entry.title, contentScale = ContentScale.Fit, alignment = Alignment.BottomEnd, modifier = Modifier.matchParentSize())
        } else Text(now.entry.title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold, color = Color.White, maxLines = 2, textAlign = TextAlign.End)
        Text(now.entry.line.ifBlank { now.entry.meta }.ifBlank { " " }, style = MaterialTheme.typography.labelMedium, color = Color.White.copy(alpha = 0.82f), maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}
