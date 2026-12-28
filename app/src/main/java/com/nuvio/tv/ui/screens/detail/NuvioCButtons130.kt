package com.nuvio.tv.ui.screens.detail

// [fork] Nuvio C round 130 BUTTONS_CALM_130: the round buttons beside Play on a page opened for the first time. Each is known at
// its own moment (library, watched, rating, bell, trailer), so they popped in and pushed each other. Now they are laid out
// unseen, fade in together once nothing changed for a moment, and one that comes later slides in.

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.imageLoader
import coil3.request.ImageRequest
import com.nuvio.tv.NuvioCFeatures
import com.nuvio.tv.R
import com.nuvio.tv.ui.components.nuvioCFade122
import kotlin.math.roundToInt
import kotlinx.coroutines.delay

/** Whether a button that joins now is a late one. Null outside the group. */
private class Group130 { var late = false }
private val LocalGroup130 = compositionLocalOf<Group130?> { null }

private const val STILL_MS = 140L
private const val AT_MOST_MS = 600L

/** [known]: all that decides which buttons there are and how they look. */
@Composable
internal fun NuvioCButtons130(id: String, known: List<Any?>, content: @Composable () -> Unit) {
    if (!NuvioCFeatures.BUTTONS_CALM_130) { content(); return }
    // kept while the page lives: scrolling back up or returning to it shows them at once
    var shown by rememberSaveable(id) { mutableStateOf(false) }
    val group = remember(id) { Group130() }
    LaunchedEffect(id, known) { if (!shown) { delay(STILL_MS); shown = true } }
    LaunchedEffect(id) { delay(AT_MOST_MS); shown = true }
    LaunchedEffect(id, shown) { if (shown) { withFrameNanos { }; group.late = true } }
    val strength = animateFloatAsState(if (shown) 1f else 0f, tween(200), label = "nuvioCButtons130")
    CompositionLocalProvider(LocalGroup130 provides group) {
        Row(
            Modifier
                .onFocusChanged { if (it.hasFocus) shown = true } // a quick Right is never on something unseen
                .layout { measurable, constraints -> // the first button's gap is the line's own, already there
                    val p = measurable.measure(constraints)
                    val gap = NuvioCHero123.BUTTON_GAP.roundToPx()
                    layout((p.width - gap).coerceAtLeast(0), p.height) { p.placeRelative(-gap, 0) }
                }
                .drawBehind { // until then their round grounds stand there, as on the placeholder before the page
                    val rest = 1f - strength.value
                    if (rest <= 0f) return@drawBehind
                    val gap = NuvioCHero123.BUTTON_GAP.toPx()
                    val r = NuvioCHero123.BUTTON.toPx() / 2f
                    repeat((size.width / (2 * r + gap)).roundToInt()) { i -> drawCircle(Color.White, r, Offset(gap + r + i * (2 * r + gap), size.height / 2f), alpha = 0.13f * rest) }
                }
                .nuvioCFade122 { strength.value },
            verticalAlignment = Alignment.CenterVertically
        ) { content() }
    }
}

/** For one button of the group: the gap before it, and, when it joins late, the room it takes growing from nothing. */
@Composable
internal fun nuvioCArrive130(): Modifier {
    val group = LocalGroup130.current ?: return Modifier
    val room = remember { Animatable(if (group.late) 0f else 1f) }
    LaunchedEffect(Unit) { if (room.value < 1f) room.animateTo(1f, tween(240, easing = FastOutSlowInEasing)) }
    return Modifier
        .layout { measurable, constraints ->
            val p = measurable.measure(constraints)
            val gap = NuvioCHero123.BUTTON_GAP.roundToPx()
            layout(((p.width + gap) * room.value).roundToInt(), p.height) { p.placeRelative(((gap + p.width) * room.value).roundToInt() - p.width, 0) }
        }
        .nuvioCFade122 { room.value }
}

private var marksWarm = false

/** The rating services' marks, read once per start before the first ratings come, so number and mark fade in as one. Same sizes as [com.nuvio.tv.ui.components.MDBListRatingsRow]'s small ones. */
@Composable
internal fun NuvioCWarmMarks130() {
    if (!NuvioCFeatures.BUTTONS_CALM_130) return
    val context = LocalContext.current
    val density = LocalDensity.current
    LaunchedEffect(Unit) {
        if (marksWarm) return@LaunchedEffect
        marksWarm = true
        fun read(res: Int, w: Dp, h: Dp) {
            val px = with(density) { w.roundToPx() to h.roundToPx() }
            context.imageLoader.enqueue(ImageRequest.Builder(context).data(res).size(px.first, px.second).build())
        }
        read(R.raw.imdb_logo_2016, 23.dp, 11.5.dp)
        listOf(
            R.raw.mdblist_trakt, R.raw.mdblist_tmdb, R.raw.mdblist_letterboxd, R.raw.mdblist_mal, R.raw.mdblist_tomatoes, R.raw.mdblist_tomatoes_certified, R.raw.mdblist_tomatoes_rotten,
            R.drawable.mdblist_metacritic, R.drawable.mdblist_audience, R.drawable.mdblist_audience_stale, R.drawable.mdblist_audience_verified_hot
        ).forEach { read(it, 14.dp, 14.dp) }
    }
}
