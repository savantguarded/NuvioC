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
import androidx.compose.foundation.layout.size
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
import androidx.compose.ui.Alignment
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
import com.nuvio.tv.core.nuvioc.NuvioCApiKeys
import com.nuvio.tv.core.nuvioc.NuvioCPrefs
import com.nuvio.tv.core.nuvioc.NuvioCRound118Rules
import com.nuvio.tv.core.nuvioc.NuvioCRound130Rules
import com.nuvio.tv.core.nuvioc.NuvioCRound136Rules
import com.nuvio.tv.core.nuvioc.NuvioCSeekThumbRules
import com.nuvio.tv.core.nuvioc.NuvioCSeekThumbs
import com.nuvio.tv.core.nuvioc.NuvioCSeekThumbsNative
import com.nuvio.tv.core.nuvioc.NuvioCSeekr136
import kotlin.math.roundToInt
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.delay
import kotlinx.coroutines.withTimeoutOrNull

/** [fork] round 115: what the seek bar and the picture tell each other. One player at a time, so one of these. */
internal object NuvioCSeekThumbUi {
    /** A picture is on screen: the title block and chapter name step aside, the bar shows its knob and where you were. */
    var shown by mutableStateOf(false)
    var originMs by mutableLongStateOf(-1L)
    /** Round 117: pictures can be made for this file, so a held key may wait for OK. */
    @Volatile var ready = false
    /** Round 117: Back was pressed: the picture goes at once. */
    @Volatile var cancelled = false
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
    val plays = rememberUpdatedState(uiState.isPlaying) // a Watch Party plays on while you look
    // round 136: with a Seekr key there can be pictures where the TV can't make any (torrents, Usenet, playlists)
    val seekrKey = remember(url) { if (NuvioCFeatures.SEEKR_136 && url != null && !uiState.isLive) NuvioCApiKeys.seekr(context) else "" }
    val thumbs = remember(url, usable) {
        val makes = usable && NuvioCSeekThumbsNative.loaded
        if (url != null && NuvioCPrefs.seekThumbs(context) && (makes || seekrKey.isNotEmpty()))
            NuvioCSeekThumbs(context, url, viewModel.getCurrentHeaders(), makes, if (seekrKey.isEmpty()) null else nuvioCSeekr136(seekrKey, viewModel)) { plays.value } else null
    }
    val seen = remember(thumbs) { longArrayOf(0L, 0L) } // round 130: how far this film got, and its length
    DisposableEffect(thumbs) {
        thumbs?.start()
        onDispose {
            thumbs?.stop(finished = seen[1] > 0L && NuvioCRound130Rules.finished(seen[0], seen[1])) // round 130: its pictures go
            NuvioCSeekThumbUi.ready = false
            NuvioCSeekThumbUi.shown = false
            NuvioCSeekThumbUi.originMs = -1L
        }
    }
    if (thumbs == null) return
    val fast = NuvioCFeatures.SEEK_FAST_118
    // round 118: a hold before the index is read waits in the picture box; only a file that has no pictures seeks as before
    val able = if (fast) !thumbs.gaveUp else thumbs.usable
    LaunchedEffect(thumbs, able) {
        NuvioCSeekThumbUi.ready = able
        if (fast && !able) viewModel.controller.nuvioCEndLook117(play = true)
    }
    LaunchedEffect(uiState.pendingPreviewSeekPosition == null) { // round 117: something else moved the film while looking
        if (uiState.pendingPreviewSeekPosition == null && viewModel.controller.pendingPreviewSeekPosition == null) viewModel.controller.nuvioCEndLook117(play = false)
    }

    LaunchedEffect(thumbs, playing) {
        if (!playing) return@LaunchedEffect
        if (fast) withTimeoutOrNull(START_AT_MOST_MS) { // round 118: as soon as the film has some seconds in hand
            while (viewModel.playbackTimeline.value.let { it.bufferedPosition - it.currentPosition } < START_AHEAD_MS) delay(200)
        } else delay(INDEX_AFTER_MS) // late enough that reading the index never slows the start
        if (NuvioCFeatures.START_ORDER_131) nuvioCAfterSubtitles131(viewModel.controller) // round 131: never beside the film's own loading or the subtitle's
        thumbs.prepare()
        NuvioCStart131.mark("seek index asked")
    }

    if (NuvioCFeatures.SEEK_KEEP_130) LaunchedEffect(thumbs, playing) {
        if (!playing) return@LaunchedEffect
        var told = false
        viewModel.playbackTimeline.collect { t ->
            if (t.duration <= 60_000L || t.currentPosition <= 0L) return@collect
            seen[0] = t.currentPosition
            seen[1] = t.duration
            if (!told) (viewModel.controller.currentVideoId ?: viewModel.controller.contentId)?.let { told = true; thumbs.keep(it, t.duration) }
        }
    }

    val pending = uiState.pendingPreviewSeekPosition
    // round 130: paused, nobody looking, enough of the film loaded: a few pictures, the next chapter's first
    val resting = NuvioCFeatures.SEEK_PAUSED_130 && playing && pending == null && !uiState.isPlaying && !uiState.isBuffering && !uiState.playbackEnded
    LaunchedEffect(thumbs, resting) {
        if (!resting) return@LaunchedEffect
        try {
            delay(REST_MS)
            while (viewModel.playbackTimeline.value.let { it.bufferedPosition - it.currentPosition } < START_AHEAD_MS) delay(1_000)
            val at = viewModel.playbackTimeline.value
            val chapters = uiState.chapters
            thumbs.whilePaused(NuvioCRound130Rules.whilePaused(at.currentPosition, at.duration, PlayerChapters.nextStartMs(chapters, at.currentPosition), PlayerChapters.previousStartMs(chapters, at.currentPosition)))
            awaitCancellation()
        } finally { thumbs.whilePaused(emptyList()) }
    }
    var holding by remember(thumbs) { mutableStateOf(false) }
    var early by remember(thumbs) { mutableStateOf(false) } // round 118: longer than a tap: the download starts before the box shows
    var pointer by remember(thumbs) { mutableLongStateOf(0L) }
    LaunchedEffect(thumbs, pending != null) {
        if (pending != null) {
            NuvioCSeekThumbUi.originMs = viewModel.controller.currentPlaybackPositionMs() ?: -1L
            NuvioCSeekThumbUi.cancelled = false
            if (fast) { thumbs.prepare(); delay(EARLY_MS); early = true; delay(HOLD_MS - EARLY_MS) } else delay(HOLD_MS)
            holding = true
        } else if (holding) {
            if (!NuvioCSeekThumbUi.cancelled) delay(LINGER_MS) // the film needs a moment to arrive at the same picture
            holding = false
        }
        if (pending == null) { if (early && !holding) thumbs.clear(); early = false }
    }
    LaunchedEffect(thumbs, pending, holding || early) {
        if (pending != null) pointer = pending
        if ((holding || early) && pending != null) thumbs.want(pending)
    }
    val looking = NuvioCFeatures.SEEK_OK_117 && able && pending != null
    val shown = holding && barVisible && (thumbs.picture != null || looking) // round 117: a box with a spinner until the first one is there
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
    // round 130: no spinner while a picture from close by stands in
    val stands = NuvioCFeatures.SEEK_NEAR_130 && pending != null && thumbs.picture?.let { NuvioCRound130Rules.near(it.timeMs, pending) } == true
    val waiting = NuvioCFeatures.SEEK_OK_117 && thumbs.loading && !stands
    val clear by animateFloatAsState(if (waiting) 0.35f else 1f, tween(if (waiting) 400 else 120), label = "seekThumbWaits")
    val timeAtRight = rememberUpdatedState(uiState.showControls)

    CompositionLocalProvider(LocalNuvioCHdrDim provides hdrDim, LocalLayoutDirection provides LayoutDirection.Ltr) {
        AnimatedVisibility(shown, Modifier.fillMaxSize(), enter = fadeIn(tween(120)), exit = fadeOut(tween(FADE_MS))) {
            val image = if (pending == null || thumbs.picture != null) last?.image else null // never one from an earlier hold
            // round 118: the film's own shape from the first moment: the file's index, else the player, else 16:9
            val ratio = if (fast) thumbs.shape ?: NuvioCRound118Rules.ratio(viewModel.controller.currentVideoWidth, viewModel.controller.currentVideoHeight) else null
            // round 137: with a Seekr key smaller, whichever source a picture is from, so the box never changes size
            val tall = if (NuvioCFeatures.SEEK_OK_117) com.nuvio.tv.core.nuvioc.NuvioCRound137Rules.seekPictureHeight(NuvioCFeatures.SEEKR_SIZE_137 && seekrKey.isNotEmpty()).dp else 135.dp
            Box(Modifier.fillMaxSize()) {
                val shape = RoundedCornerShape(10.dp)
                Box(
                    Modifier
                        .layout { measurable, constraints ->
                            val ui = NuvioCSeekThumbUi
                            val w = ratio ?: (image?.width ?: 16).toFloat()
                            val h = if (ratio != null) 1f else (image?.height ?: 9).toFloat()
                            val scale = minOf((tall * (16f / 9f)).toPx() / w, tall.toPx() / h)
                            val p = measurable.measure(Constraints.fixed((w * scale).roundToInt(), (h * scale).roundToInt()))
                            layout(constraints.maxWidth, constraints.maxHeight) {
                                val x = NuvioCSeekThumbRules.place(ui.barLeft + ui.barWidth * fraction, p.width.toFloat(), ui.barLeft, ui.barLeft + ui.barWidth)
                                p.place(x.roundToInt(), (ui.barTop - 38.dp.toPx()).roundToInt() - p.height)
                            }
                        }
                        .clip(shape)
                        .background(Color(0xFF14161A))
                        .border(2.dp, nuvioCOsd(Color.White.copy(alpha = 0.9f)), shape),
                    contentAlignment = Alignment.Center
                ) {
                    if (image != null) Image(
                        bitmap = image, contentDescription = null, contentScale = ContentScale.Fit, colorFilter = nuvioCOsdColorFilter(),
                        modifier = Modifier.fillMaxSize().graphicsLayer { alpha = clear }
                    )
                    // round 117: the old picture dims while the one for this place is on its way
                    if (waiting && clear < 0.5f) com.nuvio.tv.ui.components.LoadingIndicator(Modifier.size(28.dp))
                }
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

/** Round 136: Seekr for the film on screen: its names, length, place and shape are read when they are needed. */
private fun nuvioCSeekr136(key: String, viewModel: PlayerViewModel): NuvioCSeekr136 {
    val c = viewModel.controller
    return NuvioCSeekr136(
        key = key,
        title = {
            val series = resolvePostPlayContentType(c.contentType) == com.nuvio.tv.domain.model.ContentType.SERIES || (c.currentSeason != null && c.currentEpisode != null)
            if (c.contentType.equals("cloud", true)) null
            else NuvioCRound136Rules.title(c.currentVideoId, c.nuvioCTitleIds120(), series, c.currentSeason, c.currentEpisode)
        },
        lengthMs = { viewModel.playbackTimeline.value.duration },
        atMs = { viewModel.playbackTimeline.value.currentPosition },
        ratio = { NuvioCRound118Rules.ratio(c.currentVideoWidth, c.currentVideoHeight) }
    )
}

private const val INDEX_AFTER_MS = 5_000L
private const val START_AHEAD_MS = 8_000L
private const val START_AT_MOST_MS = 4_000L
private const val EARLY_MS = 150L
/** Round 130: a short pause makes nothing. */
private const val REST_MS = 2_000L
/** A tap is about 100 ms and a remote repeats from about 400 ms, so this is a held key. */
private const val HOLD_MS = 250L
private const val LINGER_MS = 700L
private const val FADE_MS = 150
private val TIME_ROOM = 160.dp
