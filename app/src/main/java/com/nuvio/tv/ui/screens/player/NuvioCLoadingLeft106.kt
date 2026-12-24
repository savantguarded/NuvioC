package com.nuvio.tv.ui.screens.player

// [fork] Nuvio C round 106 LOADING_LEFT_106 (canvas "Nuvio C: Round 106", Loading A): the loading screen as one column on
// the left, where the details page keeps its logo, so opening a title doesn't throw the eye across the screen. Only the logo
// moves: one slow breath (full, half, full in 2.6 s) read while drawing. The words are small and quiet and stand still; they
// come from NuvioCLoadingText106. The same picture is used while a source is being found, so the hand-over doesn't jump.

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.nuvio.tv.R
import com.nuvio.tv.core.nuvioc.NuvioCRound108Rules
import com.nuvio.tv.core.nuvioc.NuvioCRound119Rules
import com.nuvio.tv.ui.components.LoadingIndicator
import com.nuvio.tv.ui.components.MDBListRatingsRow
import com.nuvio.tv.ui.util.isRtlLayout

private val LEFT = 40.dp
private val BOLD get() = com.nuvio.tv.NuvioCFeatures.LOADING_BOLD_107 // [fork] round 107
private val SLIDE get() = BOLD && com.nuvio.tv.NuvioCFeatures.LOADING_SLIDE_108 // [fork] round 108
/** [fork] round 118 LOADING_CENTRE_118: the logo breathes in the middle again, the words stand under it, the file name along the bottom. */
private val CENTRE get() = SLIDE && com.nuvio.tv.NuvioCFeatures.LOADING_CENTRE_118
/** The middle of the logo sits this much above the middle of the screen, so logo and words together are centred. */
private val LIFT_118 = 40.dp
/** [fork] round 119 LOADING_COMPACT_119: one compact block: the logo stands on a line, one line of facts with the ratings at its end right under it. */
private val COMPACT get() = CENTRE && com.nuvio.tv.NuvioCFeatures.LOADING_COMPACT_119
private val FOOT_119 = 276.dp
private val LOGO_W get() = if (COMPACT) 280.dp else if (BOLD) 320.dp else 225.dp
private val LOGO_H get() = if (COMPACT) 90.dp else if (BOLD) 142.dp else 100.dp
/** Where the words start; the logo stands on the line 12 dp above. */
private val WORDS_TOP = 284.dp
private val BREATH_MS get() = if (BOLD) 1_100 else 1_300 // half a breath
private val BREATH_EASE = CubicBezierEasing(0.45f, 0f, 0.55f, 1f)

@Composable
internal fun NuvioCLoadingLeft106(backdropUrl: String?, logoUrl: String?, title: String?, message: String?, progress: Float?) {
    val context = LocalContext.current
    val rtl = isRtlLayout()
    var logoFailed by remember(logoUrl) { mutableStateOf(false) }
    val showLogo = !logoUrl.isNullOrBlank() && !logoFailed
    val appear = remember { Animatable(0f) }
    LaunchedEffect(Unit) { appear.animateTo(1f, tween(320)) }
    val breath = rememberInfiniteTransition(label = "loadingBreath106").animateFloat(
        initialValue = 1f, targetValue = if (BOLD) 0.32f else 0.5f,
        animationSpec = infiniteRepeatable(tween(BREATH_MS, easing = BREATH_EASE), RepeatMode.Reverse), label = "breath"
    )
    val clock108 = if (SLIDE) NuvioCLoadingClock108.rememberMs() else null // [fork] round 108: one clock for both loading screens
    val shade = remember(rtl) {
        val stops = listOf(0f to Color.Black.copy(alpha = 0.88f), 0.38f to Color.Black.copy(alpha = 0.64f), 0.74f to Color.Black.copy(alpha = 0.16f), 1f to Color.Black.copy(alpha = 0.10f))
        val across = Brush.horizontalGradient(*(if (rtl) stops.map { (at, c) -> 1f - at to c }.reversed() else stops).toTypedArray())
        val up = Brush.verticalGradient(0f to Color.Black.copy(alpha = 0.16f), 0.70f to Color.Transparent, 1f to Color.Black.copy(alpha = 0.72f))
        if (CENTRE) Brush.verticalGradient(0f to Color.Black.copy(alpha = 0.52f), 0.45f to Color.Black.copy(alpha = 0.60f), 1f to Color.Black.copy(alpha = 0.86f)) to Brush.radialGradient(0f to Color.Black.copy(alpha = 0.34f), 1f to Color.Transparent)
        else across to up
    }
    Box(Modifier.fillMaxSize().background(Color.Black)) {
        if (!backdropUrl.isNullOrBlank()) {
            val request = remember(backdropUrl) { ImageRequest.Builder(context).data(backdropUrl).crossfade(true).build() }
            AsyncImage(model = request, contentDescription = stringResource(R.string.cd_loading_backdrop), modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop, alignment = Alignment.TopEnd)
        }
        if (COMPACT) Box(Modifier.fillMaxSize().drawWithCache { // round 119: dark where the words are, the picture stays a picture
            val spot = Brush.radialGradient(0f to Color.Black.copy(alpha = 0.82f), 0.5f to Color.Black.copy(alpha = 0.62f), 1f to Color.Black.copy(alpha = 0.36f),
                center = androidx.compose.ui.geometry.Offset(size.width / 2f, size.height * 0.52f), radius = size.width * 0.56f)
            val foot = Brush.verticalGradient(0.70f to Color.Transparent, 1f to Color.Black.copy(alpha = 0.80f))
            onDrawBehind { drawRect(spot); drawRect(foot) }
        }) else Box(Modifier.fillMaxSize().drawBehind { drawRect(shade.first); drawRect(shade.second) })

        val foot118 = if (COMPACT) Alignment.BottomCenter else if (CENTRE) Alignment.Center else Alignment.BottomStart
        val from118 = if (CENTRE) androidx.compose.ui.graphics.TransformOrigin.Center else androidx.compose.ui.graphics.TransformOrigin(if (rtl) 1f else 0f, 1f)
        Box(if (COMPACT) Modifier.fillMaxWidth().height(FOOT_119) else if (CENTRE) Modifier.fillMaxSize().padding(bottom = LIFT_118 * 2) else Modifier.padding(start = LEFT).height(WORDS_TOP - 12.dp), contentAlignment = foot118) {
            val pulse = if (clock108 != null) Modifier.graphicsLayer {
                val ms = clock108.value
                val buffering = progress != null && showLogo
                alpha = if (buffering) 0.25f * NuvioCRound108Rules.breath(ms.coerceAtMost(420f)) else NuvioCRound108Rules.breath(ms)
                val s = if (buffering) 1f else NuvioCRound108Rules.swell(ms)
                scaleX = s; scaleY = s
                transformOrigin = from118
            } else Modifier.graphicsLayer {
                alpha = appear.value * (if (progress != null && showLogo) 0.25f else breath.value)
                if (BOLD && progress == null) { // round 107: it also swells a little as it brightens, from its left foot, so its edge stays on the text's line
                    val s = 1f + 0.03f * ((breath.value - 0.32f) / 0.68f).coerceIn(0f, 1f)
                    scaleX = s; scaleY = s
                    transformOrigin = androidx.compose.ui.graphics.TransformOrigin(if (rtl) 1f else 0f, 1f)
                }
            }
            when {
                showLogo -> Box(Modifier.size(LOGO_W, LOGO_H)) {
                    val request = remember(logoUrl) { ImageRequest.Builder(context).data(logoUrl).build() }
                    AsyncImage(model = request, contentDescription = stringResource(R.string.cd_loading_logo), onError = { logoFailed = true },
                        modifier = Modifier.fillMaxSize().then(pulse), contentScale = ContentScale.Fit, alignment = foot118)
                    if (progress != null) { // official's "fill the logo as it buffers", when that is on
                        val fill by animateFloatAsState(progress.coerceIn(0f, 1f), tween(if (progress >= 0.999f) 160 else 400, easing = LinearEasing), label = "loadingFill106")
                        AsyncImage(model = request, contentDescription = null, contentScale = ContentScale.Fit, alignment = foot118,
                            modifier = Modifier.fillMaxSize().drawWithContent {
                                val w = size.width * fill
                                if (w > 0f) clipRect(right = w) { this@drawWithContent.drawContent() }
                            })
                    }
                }
                !title.isNullOrBlank() -> Text(title, style = MaterialTheme.typography.headlineMedium.copy(fontSize = 25.sp, lineHeight = 30.sp), fontWeight = FontWeight.SemiBold,
                    color = Color.White.copy(alpha = 0.92f), maxLines = 2, overflow = TextOverflow.Ellipsis, textAlign = if (CENTRE) TextAlign.Center else null, modifier = Modifier.widthIn(max = 400.dp).then(pulse))
                else -> LoadingIndicator()
            }
        }
        if (!message.isNullOrBlank()) Text(
            message, style = MaterialTheme.typography.labelMedium.copy(fontSize = 11.5.sp, lineHeight = 16.sp, fontWeight = FontWeight.Normal),
            color = Color.White.copy(alpha = 0.55f), maxLines = 2, overflow = TextOverflow.Ellipsis,
            modifier = (if (CENTRE) Modifier.align(Alignment.BottomCenter).padding(bottom = 26.dp) else if (SLIDE) Modifier.align(Alignment.BottomStart).padding(start = LEFT, bottom = 26.dp) else Modifier.padding(start = LEFT, top = WORDS_TOP)).widthIn(max = 400.dp)
        )
    }
}

/** The words: year or episode and rating, the synopsis (three lines at most), and the file name along the bottom. */
@Composable
internal fun NuvioCLoadingText106(
    line: String,
    episodeRating: String?,
    filmRatings: com.nuvio.tv.domain.model.MDBListRatings?,
    order: List<String>,
    synopsis: String?,
    filename: String?,
    status: String?,
    alpha: () -> Float
) {
    if (COMPACT) { Words119(line, episodeRating, filmRatings?.takeIf(NuvioCRound119Rules::any), order, synopsis, filename, status, alpha); return }
    if (CENTRE) { Words118(line, episodeRating, filmRatings, order, synopsis, filename, status, alpha); return }
    // [fork] round 108 LOADING_SLIDE_108: everything sits bottom left, above the file name, and slides up into place together
    Box(Modifier.fillMaxSize().graphicsLayer {
        this.alpha = if (SLIDE) NuvioCRound108Rules.ease(alpha()) else if (BOLD) 1f else alpha() // round 107: the text is there at once
        if (SLIDE) translationY = (1f - NuvioCRound108Rules.settle(alpha())) * 34.dp.toPx()
    }) {
        val foot = 26.dp + 13.dp * listOfNotNull(status, filename).size + (if (status != null && filename != null) 3.dp else 0.dp) + (if (status != null || filename != null) 14.dp else 0.dp)
        Column((if (SLIDE) Modifier.align(Alignment.BottomStart).padding(start = LEFT, bottom = foot).width(460.dp) else Modifier.padding(start = LEFT, top = WORDS_TOP).width(410.dp)), verticalArrangement = Arrangement.spacedBy(7.dp)) {
            Row(Modifier.height(18.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                if (line.isNotBlank()) Text(
                    line, style = MaterialTheme.typography.labelMedium.copy(fontSize = 11.5.sp, lineHeight = 16.sp, fontWeight = FontWeight.Normal),
                    color = Color.White.copy(alpha = 0.66f), maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false)
                )
                Box(Modifier.graphicsLayer { this.alpha = 0.72f }) {
                    if (episodeRating != null) com.nuvio.tv.ui.components.NuvioCImdbRating(episodeRating)
                    else if (filmRatings != null) MDBListRatingsRow(ratings = filmRatings, order = order, maxItems = 3)
                }
            }
            if (!synopsis.isNullOrBlank()) Text(
                synopsis, style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp, lineHeight = 16.sp),
                color = Color.White.copy(alpha = 0.52f), maxLines = 3, overflow = TextOverflow.Ellipsis
            )
        }
        Column(Modifier.align(Alignment.BottomStart).padding(start = LEFT, end = LEFT, bottom = 26.dp).widthIn(max = 560.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            val small = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp, lineHeight = 13.sp, letterSpacing = 0.15.sp, fontWeight = FontWeight.Normal, fontFeatureSettings = "tnum")
            if (status != null) Text(status, style = small, color = Color.White.copy(alpha = 0.50f), maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (filename != null) Text(filename, style = small, color = Color.White.copy(alpha = 0.42f), maxLines = 1, softWrap = false, overflow = TextOverflow.MiddleEllipsis)
        }
    }
}

/**
 * Round 118: under the logo in the middle: the year or episode, then the ratings. A quick start shows no more than that; when
 * the film takes longer than [SLOW_MS_118] the synopsis fades in below, in room kept for it, so nothing moves. The file name
 * is one quiet line along the bottom.
 */
@Composable
private fun Words118(
    line: String, episodeRating: String?, filmRatings: com.nuvio.tv.domain.model.MDBListRatings?, order: List<String>,
    synopsis: String?, filename: String?, status: String?, alpha: () -> Float
) {
    var slow by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { kotlinx.coroutines.delay(SLOW_MS_118); slow = true }
    val story = animateFloatAsState(if (slow) 1f else 0f, tween(700), label = "loadingStory118")
    val scores = animateFloatAsState(if (episodeRating != null || filmRatings != null) 0.85f else 0f, tween(300), label = "loadingScores118") // late ones fade in
    Box(Modifier.fillMaxSize().graphicsLayer {
        this.alpha = NuvioCRound108Rules.ease(alpha())
        translationY = (1f - NuvioCRound108Rules.settle(alpha())) * 18.dp.toPx()
    }) {
        // from the logo's foot: half the screen, less the lift, plus half the logo
        Column(
            Modifier.align(Alignment.TopCenter).padding(top = 270.dp - LIFT_118 + LOGO_H / 2 + 20.dp).width(560.dp),
            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            Text(
                line, style = MaterialTheme.typography.labelMedium.copy(fontSize = 13.sp, lineHeight = 18.sp, fontWeight = FontWeight.Medium),
                color = Color.White.copy(alpha = 0.80f), maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center
            )
            Box(Modifier.height(24.dp).graphicsLayer { this.alpha = scores.value }, contentAlignment = Alignment.Center) {
                if (episodeRating != null) com.nuvio.tv.ui.components.NuvioCImdbRating(episodeRating)
                else if (filmRatings != null) MDBListRatingsRow(ratings = filmRatings, order = order, maxItems = 3)
            }
            if (!synopsis.isNullOrBlank()) Text(
                synopsis, Modifier.padding(top = 5.dp).width(480.dp).graphicsLayer { this.alpha = story.value },
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp, lineHeight = 17.sp),
                color = Color.White.copy(alpha = 0.66f), maxLines = 3, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center
            )
        }
        Column(Modifier.align(Alignment.BottomCenter).padding(bottom = 22.dp).widthIn(max = 640.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(3.dp)) {
            val small = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp, lineHeight = 13.sp, letterSpacing = 0.15.sp, fontWeight = FontWeight.Normal, fontFeatureSettings = "tnum")
            if (status != null) Text(status, style = small, color = Color.White.copy(alpha = 0.55f), maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
            if (filename != null) Text(filename, style = small, color = Color.White.copy(alpha = 0.45f), maxLines = 1, softWrap = false, overflow = TextOverflow.MiddleEllipsis)
        }
    }
}

/**
 * Round 119: under the logo one line: the year or episode, and the ratings after it. Without ratings the line is only shorter;
 * late ones open their own room at its end. A slow start brings two lines of the story.
 */
@Composable
private fun Words119(
    line: String, episodeRating: String?, filmRatings: com.nuvio.tv.domain.model.MDBListRatings?, order: List<String>,
    synopsis: String?, filename: String?, status: String?, alpha: () -> Float
) {
    var slow by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { kotlinx.coroutines.delay(SLOW_MS_118); slow = true }
    val small120 = com.nuvio.tv.NuvioCFeatures.LOADING_SMALL_120 // [fork] round 120
    val story = animateFloatAsState(if (slow) 1f else 0f, tween(700), label = "loadingStory119")
    Box(Modifier.fillMaxSize().graphicsLayer {
        this.alpha = NuvioCRound108Rules.ease(alpha())
        translationY = (1f - NuvioCRound108Rules.settle(alpha())) * 14.dp.toPx()
    }) {
        Column(Modifier.align(Alignment.TopCenter).padding(top = FOOT_119 + 16.dp).widthIn(max = 640.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Row(Modifier.height(20.dp), verticalAlignment = Alignment.CenterVertically) {
                if (line.isNotBlank()) Text(
                    line, style = MaterialTheme.typography.labelMedium.copy(fontSize = if (small120) 10.5.sp else 13.sp, lineHeight = if (small120) 15.sp else 18.sp, fontWeight = FontWeight.Medium),
                    color = Color.White.copy(alpha = 0.92f), maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false)
                )
                androidx.compose.animation.AnimatedVisibility(
                    episodeRating != null || filmRatings != null,
                    enter = androidx.compose.animation.expandHorizontally(tween(280)) + androidx.compose.animation.fadeIn(tween(280)), exit = androidx.compose.animation.ExitTransition.None
                ) {
                    Box(Modifier.padding(start = if (line.isNotBlank()) 13.dp else 0.dp)) {
                        NuvioCSmallRatings120 {
                            if (episodeRating != null) com.nuvio.tv.ui.components.NuvioCImdbRating(episodeRating)
                            else if (filmRatings != null) MDBListRatingsRow(ratings = filmRatings, order = order, maxItems = 3)
                        }
                    }
                }
            }
            if (!synopsis.isNullOrBlank()) Text(
                synopsis, Modifier.padding(top = if (small120) 8.dp else 11.dp).width(410.dp).graphicsLayer { this.alpha = story.value },
                style = MaterialTheme.typography.bodySmall.copy(fontSize = if (small120) 10.5.sp else 12.5.sp, lineHeight = if (small120) 15.5.sp else 18.sp),
                color = Color.White.copy(alpha = 0.78f), maxLines = if (small120) 3 else 2, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center
            )
        }
        Column(Modifier.align(Alignment.BottomCenter).padding(bottom = 22.dp).widthIn(max = 720.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(3.dp)) {
            val small = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, lineHeight = 14.sp, letterSpacing = 0.15.sp, fontWeight = FontWeight.Normal, fontFeatureSettings = "tnum")
            if (status != null) Text(status, style = small, color = Color.White.copy(alpha = 0.66f), maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
            if (filename != null) Text(filename, style = small, color = Color.White.copy(alpha = 0.60f), maxLines = 1, softWrap = false, overflow = TextOverflow.MiddleEllipsis)
        }
    }
}

private const val SLOW_MS_118 = 4_000L
