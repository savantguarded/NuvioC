package com.nuvio.tv.ui.screens.player

// [fork] Nuvio C round 120 QUEUE_120: the queue while something plays. Which title the player is on, the minute after which a
// queue made in another title is over, the next one's sources looked up in the last minutes, and the card at the end, in place
// of the recommendations (film) or before the next episode (show). Off during a Watch Party.

import android.os.SystemClock
import android.util.Log
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Border
import androidx.tv.material3.Button
import androidx.tv.material3.ButtonDefaults
import androidx.tv.material3.Text
import coil3.compose.AsyncImage
import com.nuvio.tv.NuvioCFeatures
import com.nuvio.tv.R
import com.nuvio.tv.core.network.NetworkResult
import com.nuvio.tv.core.nuvioc.NuvioCQueueItem
import com.nuvio.tv.core.nuvioc.NuvioCQueueRules
import com.nuvio.tv.data.nuvioc.NuvioCQueue
import com.nuvio.tv.ui.theme.NuvioTheme
import java.util.WeakHashMap
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/** [holds]: a title waits in line, so nothing else may follow this one. [card]: it is time to show it. */
internal data class NuvioCQueueEnd120(val holds: Boolean = false, val card: NuvioCQueueItem? = null)

internal const val NUVIO_C_QUEUE_COUNT_120 = 15
private const val MINUTE_MS = 60_000L
private const val LOOK_UP_MS = 4 * 60_000L
private val CREDITS = setOf("outro", "ed", "mixed-ed", "credits", "ending", "movie-credits")

private class Watch(val videoId: String?) {
    var since = 0L
    var played = 0L
    var settled = false
    var lookedUp: String? = null
    var notNow = false
    var named = false
    private var ids: Set<String> = emptySet()
    private var idsAt = 0L
    /** The title's names, worked out again every ten seconds at most (its details may still arrive). */
    fun names(now: Long, find: () -> Set<String>): Set<String> {
        if (idsAt == 0L || now - idsAt > 10_000L) { ids = find(); idsAt = now }
        return ids
    }
}

private val watches = WeakHashMap<PlayerRuntimeController, Watch>()

/** Every name the title on screen goes by; for an episode, its show's. The first one is the one written down. */
internal fun PlayerRuntimeController.nuvioCTitleIds120(): Set<String> {
    val id = contentId?.trim()?.takeIf { it.isNotEmpty() } ?: return emptySet()
    if (contentType.equals("cloud", true)) return emptySet()
    val meta = contentType?.let { metaRepository.getCachedMeta(it, id) }
    val fromVideo = currentVideoId?.substringBefore(':')?.takeIf { it.startsWith("tt") }
    return linkedSetOf(id).apply {
        listOfNotNull(meta?.id, meta?.imdbId, fromVideo).forEach { if (it.isNotBlank()) add(it) }
        synchronized(otherNames) { otherNames[this@nuvioCTitleIds120] }?.takeIf { it.first == id }?.let { addAll(it.second) }
    }
}

/** Round 128: the title's IMDb and TMDB ids, looked up once, with the title they are for. */
private val otherNames = WeakHashMap<PlayerRuntimeController, Pair<String, Set<String>>>()

/**
 * Round 128 QUEUE_KEPT_128: a title resumed from Continue Watching can come under another id than the one its queue was made
 * under, and its details are only in memory, so after a restart nothing joined the two. Both ids are looked up instead.
 */
private fun PlayerRuntimeController.lookUpNames128(w: Watch) {
    if (w.named || !NuvioCFeatures.QUEUE_KEPT_128) return
    w.named = true
    val id = contentId?.trim()?.takeIf { it.isNotEmpty() } ?: return
    val ids = nuvioCTitleIds120().ifEmpty { return }
    val kind = if (resolvePostPlayContentType(contentType) == com.nuvio.tv.domain.model.ContentType.SERIES) "series" else "movie"
    scope.launch {
        val found = try {
            val tt = ids.firstOrNull { it.startsWith("tt") }
            val tmdb = ids.firstOrNull { it.startsWith("tmdb:") }?.removePrefix("tmdb:")?.toIntOrNull()
            listOfNotNull(
                if (tmdb == null && tt != null) tmdbService.imdbToTmdb(tt, kind)?.let { "tmdb:$it" } else null,
                if (tt == null && tmdb != null) tmdbService.tmdbToImdb(tmdb, kind)?.takeIf { it.startsWith("tt") } else null
            ).toSet()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w("NuvioCQueue", "names: ${e.message}")
            emptySet()
        }
        if (contentId?.trim() != id) return@launch
        synchronized(otherNames) { otherNames[this@lookUpNames128] = id to found }
        NuvioCQueue.learn(context, nuvioCTitleIds120())
        nuvioCLoadIntro120()
        if (NuvioCFeatures.AUTO_SKIP_SURE_138 && playerSettingsInitialized && !skipIntroEnabled && nuvioCAutoIntro113.value == true) { // round 138: found late, so the times were never asked for
            skipIntroEnabled = true
            fetchSkipIntervals(contentId, currentSeason, currentEpisode)
        }
    }
}

/** AUTO_SKIP_KEPT_120: the choice made in an earlier sitting of this title. */
internal fun PlayerRuntimeController.nuvioCLoadIntro120() {
    if (!NuvioCFeatures.AUTO_SKIP_KEPT_120 || nuvioCAutoIntro113.value != null) return
    NuvioCQueue.introFor(context, nuvioCTitleIds120())?.let { nuvioCAutoIntro113.value = it }
}

internal fun PlayerRuntimeController.nuvioCQueueFirst120(): NuvioCQueueItem? = NuvioCQueue.items(context, nuvioCTitleIds120()).firstOrNull()

/** From the check that runs on every position update. True = the queue plays next, so no next episode and no recommendations. */
internal fun PlayerRuntimeController.nuvioCQueueTick120(positionMs: Long, durationMs: Long): Boolean {
    if (!NuvioCFeatures.QUEUE_120 && !NuvioCFeatures.AUTO_SKIP_KEPT_120) return false
    val w = synchronized(watches) { watches[this]?.takeIf { it.videoId == currentVideoId } ?: Watch(currentVideoId).also { watches[this] = it } }
    lookUpNames128(w)
    val ui = _uiState.value
    val now = SystemClock.elapsedRealtime()
    if (!w.settled) {
        if (ui.isPlaying && !ui.isBuffering) {
            if (w.since > 0L) w.played += (now - w.since).coerceIn(0L, 5_000L)
            w.since = now
        } else w.since = 0L
        if (w.played >= MINUTE_MS) {
            w.settled = true
            nuvioCTitleIds120().takeIf { it.isNotEmpty() }?.let { NuvioCQueue.playedAMinute(context, it, currentSeason, currentEpisode) }
        }
    }
    if (!NuvioCFeatures.QUEUE_120) return false
    val next = if (w.notNow || NuvioCQueue.empty(context) || party.state.value.party != null) null
        else NuvioCQueue.items(context, w.names(now) { nuvioCTitleIds120() }).firstOrNull()
    if (next == null) { nuvioCQueueEnd120.value = NuvioCQueueEnd120(); return false }
    val creditsAt = if (NuvioCFeatures.ENDING_MARKS_139 || skipIntervals.any { it.type == "post-credits" }) null else skipIntervals.filter { it.type in CREDITS }.minOfOrNull { (it.startTime * 1000).toLong() }
    val left = durationMs - positionMs
    if (durationMs > 0L && w.lookedUp != next.key && w.played >= 5_000L && (left <= LOOK_UP_MS || (creditsAt != null && creditsAt - positionMs <= LOOK_UP_MS))) {
        w.lookedUp = next.key
        lookUp(next)
    }
    val series = resolvePostPlayContentType(contentType) == com.nuvio.tv.domain.model.ContentType.SERIES
    val over = NuvioCQueueRules.over(positionMs, durationMs, creditsAt.takeIf { endDetectionArmed && !series }, NUVIO_C_QUEUE_COUNT_120) ||
        (series && endDetectionArmed && nuvioCNextCard139(
            positionMs = positionMs, durationMs = durationMs, skipIntervals = skipIntervals, thresholdMode = nextEpisodeThresholdModeSetting,
            thresholdPercent = nextEpisodeThresholdPercentSetting, thresholdMinutesBeforeEnd = nextEpisodeThresholdMinutesBeforeEndSetting
        ))
    nuvioCQueueEnd120.value = NuvioCQueueEnd120(true, next.takeIf { over && ui.error.isNullOrBlank() && !isPlayingDiscExtra() })
    return true
}

/** The search the source list would make, a little earlier: the app's own cache of recent searches keeps the answer. */
private fun PlayerRuntimeController.lookUp(next: NuvioCQueueItem) {
    scope.launch {
        try {
            var video = next.id; var season: Int? = null; var episode: Int? = null
            if (next.single) {
                video = next.video ?: "${next.id}:${next.season}:${next.episode}"; season = next.season; episode = next.episode
            } else if (next.series) {
                val meta = (metaRepository.getMetaFromAllAddons(type = next.type, id = next.id).first { it !is NetworkResult.Loading } as? NetworkResult.Success)?.data ?: return@launch
                val seen = watchProgressRepository.getAllEpisodeProgress(next.id).first()
                val all = meta.videos.filter { (it.season ?: 0) > 0 && it.episode != null }.sortedWith(compareBy({ it.season }, { it.episode }))
                val last = all.indexOfLast { seen[(it.season ?: 0) to (it.episode ?: 0)] != null }
                val pick = when {
                    last < 0 -> all.firstOrNull()
                    seen[(all[last].season ?: 0) to (all[last].episode ?: 0)]?.isCompleted() == true -> all.getOrNull(last + 1)
                    else -> all[last]
                } ?: return@launch
                video = pick.id; season = pick.season; episode = pick.episode
            }
            streamRepository.getStreamsFromAllAddons(type = next.type, videoId = video, season = season, episode = episode, contentId = next.id).collect { }
            Log.i("NuvioCQueue", "Looked up sources for the next in line")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w("NuvioCQueue", "look-up: ${e.message}")
        }
    }
}

/** Not now: this episode or film ends the way it would without a queue; the line stays. True = there was a card to send away. */
internal fun PlayerRuntimeController.nuvioCQueueNotNow120(): Boolean {
    if (nuvioCQueueEnd120.value.card == null) return false
    synchronized(watches) { watches[this]?.notNow = true }
    nuvioCQueueEnd120.value = NuvioCQueueEnd120()
    return true
}

@Composable
internal fun NuvioCQueueCard120(viewModel: PlayerViewModel, uiState: PlayerUiState, hdrDim: Boolean, onPlay: (PostPlayRecommendation) -> Unit, onGone: () -> Unit, modifier: Modifier) {
    if (!NuvioCFeatures.QUEUE_120 && !NuvioCFeatures.AUTO_SKIP_KEPT_120) return
    val context = LocalContext.current
    DisposableEffect(Unit) { NuvioCQueue.playerOpen(); onDispose { NuvioCQueue.playerClosed(context) } }
    val controller = viewModel.controller
    val end by controller.nuvioCQueueEnd120.collectAsState()
    val busy = uiState.blocksPostPlayRecommendation() || nuvioCSideOpen120 || !uiState.error.isNullOrBlank()
    val go by rememberUpdatedState<(NuvioCQueueItem) -> Unit> { next ->
        NuvioCQueue.movedOn(context, controller.nuvioCTitleIds120(), next)
        onPlay(
            PostPlayRecommendation(
                id = next.id, contentType = next.type, title = next.name, poster = next.poster, backdrop = null, logo = null, description = null,
                releaseInfo = next.year?.toString(), rating = null, genres = emptyList(), runtime = null, nuvioCEpisode = next.takeIf { it.single }
            )
        )
    }
    LaunchedEffect(uiState.playbackEnded, end.holds, busy) {
        if (uiState.playbackEnded && end.holds && !busy) controller.nuvioCQueueFirst120()?.let { go(it) }
    }
    val card = end.card
    var left by remember(card?.key) { mutableIntStateOf(NUVIO_C_QUEUE_COUNT_120) }
    LaunchedEffect(card?.key, busy, uiState.isPlaying) { // waits while the film is paused or a panel is open
        if (card == null || busy || !uiState.isPlaying) return@LaunchedEffect
        while (left > 0) { delay(1_000); left-- }
        go(card)
    }
    val up = card != null && !busy
    var shown by remember { mutableStateOf<NuvioCQueueItem?>(null) }
    if (card != null) shown = card
    val play = remember { FocusRequester() }
    val gone by rememberUpdatedState(onGone)
    LaunchedEffect(up, uiState.showControls) {
        if (up) { delay(320); runCatching { play.requestFocus() } }
    }
    val was = remember { booleanArrayOf(false) }
    LaunchedEffect(up) { if (was[0] && !up) gone(); was[0] = up }
    AnimatedVisibility(
        up, modifier.padding(end = 40.dp, bottom = if (uiState.showControls) 132.dp else 40.dp),
        enter = slideInHorizontally(tween(260)) { it / 2 } + fadeIn(tween(220)), exit = fadeOut(tween(160))
    ) {
        val item = shown ?: return@AnimatedVisibility
        Row(
            Modifier.nuvioCHdrDim(hdrDim, isolated = true).width(320.dp).clip(NuvioCPanels69.SHAPE).background(NuvioCPanels69.FILL).padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(15.dp), verticalAlignment = Alignment.CenterVertically
        ) {
            AsyncImage(NuvioCQueueRules.small(item.poster), item.name, Modifier.size(71.dp, 106.dp).clip(RoundedCornerShape(6.dp)).background(Color.White.copy(alpha = 0.08f)), contentScale = ContentScale.Crop)
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.nuvio_c_queue_next), fontSize = 11.sp, lineHeight = 15.sp, color = Color.White.copy(alpha = 0.76f), maxLines = 1)
                Text(if (item.single) item.name else item.title, fontSize = 16.sp, lineHeight = 21.sp, fontWeight = FontWeight.SemiBold, color = Color.White, maxLines = if (item.single) 1 else 2, overflow = TextOverflow.Ellipsis)
                if (item.single) Text(item.detail, fontSize = 12.sp, lineHeight = 16.sp, color = Color.White.copy(alpha = 0.76f), maxLines = 1, overflow = TextOverflow.Ellipsis) // [fork] round 121
                Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CardButton(stringResource(R.string.nuvio_c_queue_play, left), Modifier.focusRequester(play)) { go(item) }
                    CardButton(stringResource(R.string.nuvio_c_queue_not_now), Modifier) { controller.nuvioCQueueNotNow120() }
                }
            }
        }
    }
}

@Composable
private fun CardButton(text: String, modifier: Modifier, onClick: () -> Unit) = Button(
    onClick = onClick, modifier = modifier.height(30.dp), contentPadding = PaddingValues(horizontal = 13.dp), scale = ButtonDefaults.scale(focusedScale = 1f),
    colors = ButtonDefaults.colors(containerColor = Color.White.copy(alpha = 0.12f), contentColor = Color.White, focusedContainerColor = NuvioCPanels70.focusFill, focusedContentColor = NuvioCPanels70.ink),
    border = ButtonDefaults.border(focusedBorder = Border(NuvioTheme.focusRing.border(2.dp), shape = RoundedCornerShape(50))), shape = ButtonDefaults.shape(RoundedCornerShape(50))
) { Text(text, fontSize = 12.sp, fontWeight = FontWeight.Medium, maxLines = 1) }
