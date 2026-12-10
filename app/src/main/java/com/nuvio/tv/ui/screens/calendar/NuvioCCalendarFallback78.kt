package com.nuvio.tv.ui.screens.calendar

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Text
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.nuvio.tv.ui.theme.NuvioTheme

// [fork] round 78 ART_FALLBACK_78: what the Calendar draws when a title has no picture. A title card in the accent
// colour (kind and year small on top, the name big at the bottom), a poster tile for portrait slots, and a poster
// shown whole over a blurred copy of itself when the poster is the only picture.

/** The accent-tinted gradient every fallback uses, so they read as one family in any theme. */
@Composable
internal fun nuvioCFallbackBrush(): Brush {
    val accent = NuvioTheme.focusRing.solidColor
    val card = NuvioTheme.colors.BackgroundCard
    return remember(accent, card) {
        Brush.linearGradient(
            colors = listOf(lerp(card, accent, 0.42f), lerp(card, accent, 0.16f), card),
            start = Offset(0f, 0f),
            end = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY)
        )
    }
}

/** Landscape title card: side card, day panel tiles, list rows, Upcoming cards. */
@Composable
internal fun NuvioCTitleCard78(name: String?, caption: String?, modifier: Modifier = Modifier) {
    BoxWithConstraints(modifier.fillMaxSize().background(nuvioCFallbackBrush())) {
        val small = maxWidth < 140.dp
        val pad = if (small) 6.dp else 12.dp
        caption?.takeIf { it.isNotBlank() && !small }?.let {
            Text(
                text = it.uppercase(),
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp,
                color = Color.White.copy(alpha = 0.72f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.align(Alignment.TopStart).padding(start = pad, top = pad, end = pad)
            )
        }
        Text(
            text = name?.takeIf(String::isNotBlank) ?: "",
            fontSize = when {
                maxWidth < 140.dp -> 11.sp
                maxWidth < 260.dp -> 16.sp
                else -> 22.sp
            },
            lineHeight = when {
                maxWidth < 140.dp -> 13.sp
                maxWidth < 260.dp -> 19.sp
                else -> 26.sp
            },
            fontWeight = FontWeight.ExtraBold,
            color = Color.White,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.align(Alignment.BottomStart).fillMaxWidth().padding(start = pad, end = pad, bottom = pad)
        )
    }
}

/** Portrait tile: pop-up rows and posters. Very small tiles (month cells) show the first letter only. */
@Composable
internal fun NuvioCPosterTile78(name: String?, modifier: Modifier = Modifier) {
    BoxWithConstraints(modifier.fillMaxSize().background(nuvioCFallbackBrush())) {
        val initial = name?.trim()?.firstOrNull { it.isLetterOrDigit() }?.uppercaseChar()?.toString().orEmpty()
        if (maxWidth < 34.dp) {
            Text(
                text = initial,
                fontSize = 11.sp,
                fontWeight = FontWeight.ExtraBold,
                color = Color.White.copy(alpha = 0.9f),
                maxLines = 1,
                modifier = Modifier.align(Alignment.Center)
            )
        } else {
            Text(
                text = name.orEmpty(),
                fontSize = if (maxWidth < 70.dp) 8.sp else 12.sp,
                lineHeight = if (maxWidth < 70.dp) 10.sp else 15.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                maxLines = if (maxWidth < 70.dp) 3 else 4,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.align(Alignment.BottomStart).padding(horizontal = 4.dp, vertical = 5.dp)
            )
        }
    }
}

/** A portrait poster in a landscape slot: shown whole on the right, over a dimmed, blurred copy of itself. */
@Composable
internal fun NuvioCPosterOnBlur78(url: String, modifier: Modifier = Modifier, onSuccess: () -> Unit = {}, onError: () -> Unit = {}) {
    val context = LocalContext.current
    val request = remember(url) { ImageRequest.Builder(context).data(url).crossfade(false).build() }
    Box(modifier.fillMaxSize().background(NuvioTheme.colors.BackgroundCard)) {
        AsyncImage(
            model = request,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            alpha = 0.55f,
            modifier = Modifier.fillMaxSize().then(if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) Modifier.blur(16.dp) else Modifier)
        )
        Box(
            Modifier.fillMaxSize().background(
                Brush.horizontalGradient(listOf(Color.Black.copy(alpha = 0.7f), Color.Black.copy(alpha = 0.15f)))
            )
        )
        AsyncImage(
            model = request,
            contentDescription = null,
            contentScale = ContentScale.Fit,
            onSuccess = { onSuccess() },
            onError = { onError() },
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .fillMaxHeight()
                .padding(vertical = 10.dp, horizontal = 12.dp)
                .aspectRatio(2f / 3f)
                .clip(RoundedCornerShape(6.dp))
        )
    }
}

/** "Film · 2027" / "Series · 2027": the small line on top of a title card. */
@Composable
internal fun nuvioCFallbackCaption(row: CalendarRow): String {
    val kind = androidx.compose.ui.res.stringResource(
        if (row.isFilm) com.nuvio.tv.R.string.nuvio_c_fallback_film else com.nuvio.tv.R.string.nuvio_c_fallback_series
    )
    return row.date?.year?.let { "$kind · $it" } ?: kind
}

/** [fork] round 78: a title with no logo and no backdrop is asked for again at most once a day (per app run). */
internal object NuvioCArtRetry {
    private const val DAY_MS = 24L * 60 * 60 * 1000
    private val last = java.util.concurrent.ConcurrentHashMap<String, Long>()

    fun due(key: String, nowMs: Long = System.currentTimeMillis()): Boolean {
        val before = last[key]
        if (before != null && nowMs - before < DAY_MS) return false
        last[key] = nowMs
        return true
    }
}
