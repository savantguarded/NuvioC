package com.nuvio.tv.ui.screens.player

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.nuvio.tv.NuvioCFeatures
import com.nuvio.tv.R
import com.nuvio.tv.core.nuvioc.NuvioCPrefs
import com.nuvio.tv.core.nuvioc.NuvioCSeekThumbRules
import com.nuvio.tv.core.nuvioc.NuvioCSeekThumbs
import com.nuvio.tv.core.nuvioc.NuvioCSeekThumbsNative
import kotlin.math.roundToInt
import kotlinx.coroutines.delay

/** [fork] round 115: what the seek bar and the picture tell each other. One player at a time, so one of these. */
internal object NuvioCSeekThumbUi {
    /** A picture is on screen: the title block and chapter name step aside, the bar shows its knob and where you were. */
    var shown by mutableStateOf(false)
    var originMs by mutableLongStateOf(-1L)
    /** The seek bar on screen (window px). */
    var barLeft by mutableFloatStateOf(0f)
    var barTop by mutableFloatStateOf(0f)
    var barWidth by mutableFloatStateOf(0f)
}

/** Seek bar: says where it is. */
internal fun Modifier.nuvioCSeekThumbBar(): Modifier =
    if (!NuvioCFeatures.SEEK_THUMBS_115) this
    else onGloballyPositioned { c ->
        val at = c.positionInWindow()
        NuvioCSeekThumbUi.barLeft = at.x
        NuvioCSeekThumbUi.barTop = at.y
        NuvioCSeekThumbUi.barWidth = c.size.width.toFloat()
    }

/** Seek bar: a small white mark where you were when you started seeking. */
internal fun DrawScope.nuvioCSeekThumbMark(durationMs: Long, color: Color) {
    val from = NuvioCSeekThumbUi.originMs
    if (!NuvioCSeekThumbUi.shown || from < 0L || durationMs <= 0L) return
    val w = 2.dp.toPx()
    val h = 10.dp.toPx()
    val x = size.width * (from.toFloat() / durationMs).coerceIn(0f, 1f)
    drawRect(color, Offset(x - w / 2f, (size.height - h) / 2f), Size(w, h))
}

/** Hidden, not removed, while a picture is up: nothing moves and the subtitles stay where they are. */
internal fun Modifier.nuvioCAsideForSeekThumb(): Modifier =
    if (!NuvioCFeatures.SEEK_THUMBS_115) this else graphicsLayer { alpha = if (NuvioCSeekThumbUi.shown) 0f else 1f }

/** With the controls hidden: the controls' own bottom shade behind the bar, only while a picture is up. */
@Composable
internal fun NuvioCSeekThumbShade(visible: Boolean, modifier: Modifier = Modifier) {
    if (!NuvioCFeatures.SEEK_THUMBS_115) return
    AnimatedVisibility(visible && NuvioCSeekThumbUi.shown, modifier, enter = fadeIn(tween(150)), exit = fadeOut(tween(150))) {
        Box(Modifier.fillMaxWidth().height(NUVIO_C_OSD_BOTTOM_SHADE_HEIGHT).background(nuvioCOsdBottomBrush()))
    }
}

/**
 * The picture above the seek bar while Left or Right is held, with the chapter and the jump under it. Drawn over the
 * player's own layers and measured by none of them. A single tap shows nothing and asks for nothing.
 */
@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
internal fun NuvioCSeekThumbHost(
    viewModel: PlayerViewModel,
    uiState: PlayerUiState,
    barVisible: Boolean,
    playing: Boolean,
    hdrDim: Boolean
) {
    if (!NuvioCFeatures.SEEK_THUMBS_115) return
    val context = LocalContext.current
    val url = uiState.currentStreamUrl
    val usable = NuvioCSeekThumbRules.canUse(url, uiState.isLive, uiState.isTorrentStream)
    val thumbs = remember(url, usable) {
        if (usable && url != null && NuvioCPrefs.seekThumbs(context) && NuvioCSeekThumbsNative.loaded)
            NuvioCSeekThumbs(context, url, viewModel.getCurrentHeaders()) else null
    }
    DisposableEffect(thumbs) {
        thumbs?.start()
        onDispose {
            thumbs?.stop()
            NuvioCSeekThumbUi.shown = false
            NuvioCSeekThumbUi.originMs = -1L
        }
    }
    if (thumbs == null) return

    LaunchedEffect(thumbs, playing) {
        if (!playing) return@LaunchedEffect
        delay(INDEX_AFTER_MS) // late enough that reading the index never slows the start
        thumbs.prepare()
    }

    val pending = uiState.pendingPreviewSeekPosition
    var holding by remember(thumbs) { mutableStateOf(false) }
    var pointer by remember(thumbs) { mutableLongStateOf(0L) }
    LaunchedEffect(thumbs, pending != null) {
        if (pending != null) {
            NuvioCSeekThumbUi.originMs = viewModel.controller.currentPlaybackPositionMs() ?: -1L
            delay(HOLD_MS)
            holding = true
        } else if (holding) {
            delay(LINGER_MS) // the film needs a moment to arrive at the same picture
            holding = false
        }
    }
    LaunchedEffect(thumbs, pending, holding) {
        if (pending != null) pointer = pending
        if (holding && pending != null) thumbs.want(pending)
    }
    val shown = holding && barVisible && thumbs.picture != null
    LaunchedEffect(shown) { NuvioCSeekThumbUi.shown = shown }
    LaunchedEffect(thumbs, holding) {
        if (!holding) {
            delay(FADE_MS.toLong())
            thumbs.clear()
        }
    }

    val duration = viewModel.playbackTimeline.value.duration
    val fraction by animateFloatAsState(
        if (duration > 0) (pointer.toFloat() / duration).coerceIn(0f, 1f) else 0f, tween(100), label = "seekThumb"
    )
    // the fade out still needs the picture after `clear`
    var last by remember(thumbs) { mutableStateOf<NuvioCSeekThumbs.Picture?>(null) }
    thumbs.picture?.let { last = it }
    val timeAtRight = rememberUpdatedState(uiState.showControls)

    CompositionLocalProvider(LocalNuvioCHdrDim provides hdrDim, LocalLayoutDirection provides LayoutDirection.Ltr) {
        AnimatedVisibility(shown, Modifier.fillMaxSize(), enter = fadeIn(tween(120)), exit = fadeOut(tween(FADE_MS))) {
            val image = last?.image ?: return@AnimatedVisibility
            Box(Modifier.fillMaxSize()) {
                val shape = RoundedCornerShape(10.dp)
                Image(
                    bitmap = image, contentDescription = null, contentScale = ContentScale.Fit,
                    colorFilter = nuvioCOsdColorFilter(),
                    modifier = Modifier
                        .layout { measurable, constraints ->
                            val ui = NuvioCSeekThumbUi
                            val scale = minOf(240.dp.toPx() / image.width, 135.dp.toPx() / image.height)
                            val p = measurable.measure(Constraints.fixed((image.width * scale).roundToInt(), (image.height * scale).roundToInt()))
                            layout(constraints.maxWidth, constraints.maxHeight) {
                                val x = NuvioCSeekThumbRules.place(ui.barLeft + ui.barWidth * fraction, p.width.toFloat(), ui.barLeft, ui.barLeft + ui.barWidth)
                                p.place(x.roundToInt(), (ui.barTop - 38.dp.toPx()).roundToInt() - p.height)
                            }
                        }
                        .clip(shape)
                        .border(2.dp, nuvioCOsd(Color.White.copy(alpha = 0.9f)), shape)
                )
                val chapter = PlayerChapters.indexAt(uiState.chapters, pointer).takeIf { uiState.showChapterTitle && it >= 0 }
                    ?.let { uiState.chapters[it].title ?: stringResource(R.string.player_chapter_number, it + 1) }
                val jump = NuvioCSeekThumbRules.jump(NuvioCSeekThumbUi.originMs.coerceAtLeast(0L), pointer)
                Text(
                    text = if (chapter == null) jump else "$chapter \u00B7 $jump",
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold).nuvioCOsdShadow(),
                    color = nuvioCOsd(Color.White), maxLines = 1, overflow = TextOverflow.MiddleEllipsis,
                    modifier = Modifier
                        .layout { measurable, constraints ->
                            val ui = NuvioCSeekThumbUi
                            val p = measurable.measure(constraints.copy(minWidth = 0, minHeight = 0))
                            layout(constraints.maxWidth, constraints.maxHeight) {
                                // with the controls open the time sits at the right end of this line
                                val to = ui.barLeft + ui.barWidth - if (timeAtRight.value) TIME_ROOM.toPx() else 0f
                                val x = NuvioCSeekThumbRules.place(ui.barLeft + ui.barWidth * fraction, p.width.toFloat(), ui.barLeft, to)
                                p.place(x.roundToInt(), (ui.barTop - 10.dp.toPx()).roundToInt() - p.height)
                            }
                        }
                        .widthIn(max = 300.dp)
                )
            }
        }
    }
}

private const val INDEX_AFTER_MS = 5_000L
/** A tap is about 100 ms and a remote repeats from about 400 ms, so this is a held key. */
private const val HOLD_MS = 250L
private const val LINGER_MS = 700L
private const val FADE_MS = 150
private val TIME_ROOM = 160.dp
