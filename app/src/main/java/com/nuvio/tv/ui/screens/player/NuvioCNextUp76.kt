package com.nuvio.tv.ui.screens.player

import android.os.SystemClock
import android.util.Log
import com.nuvio.tv.NuvioCFeatures
import com.nuvio.tv.core.network.NetworkResult
import com.nuvio.tv.core.player.StreamAutoPlaySelector
import com.nuvio.tv.data.local.PlayerSettings
import com.nuvio.tv.data.local.StreamAutoPlayMode
import com.nuvio.tv.domain.model.AddonStreams
import com.nuvio.tv.domain.model.Stream
import com.nuvio.tv.domain.model.Video
import com.nuvio.tv.domain.model.scraperIdFromPluginBingeGroup
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.WeakHashMap
import java.util.concurrent.TimeUnit

// [fork] Nuvio C round 76 NEXT_EARLY_76: the next episode is ready long before you press Next.
// About 1 min into smooth playback the next episode's sources are searched once and the list is kept for the
// whole episode (the shared search cache forgets after 15 min). The stream Next would pick (same release group /
// next file name first, as official's auto-play) is then unlocked ahead: a direct-debrid link through the
// resolver (its own 15 min cache, re-warmed every 12 min), an add-on link with one 1-byte request so the add-on and
// debrid service do their work now. Near the end a list older than 30 min is searched again quietly; the kept list
// stays the fallback. playNextEpisode / the episode list read the kept list instead of searching again.

private const val START_AFTER_MS = 60_000L
private const val REWARM_EVERY_MS = 12 * 60_000L
private const val REFRESH_IF_OLDER_MS = 30 * 60_000L
private const val REFRESH_LAST_MS = 3 * 60_000L

private class NuvioCNextState(val nextVideoId: String) {
    var playingSinceMs: Long = 0L
    var playedMs: Long = 0L
    var searchJob: Job? = null
    var warmJob: Job? = null
    var data: List<AddonStreams>? = null
    var dataAtMs: Long = 0L
    var refreshed: Boolean = false
    var lastWarmMs: Long = 0L
}

private val nuvioCNextStates = WeakHashMap<PlayerRuntimeController, NuvioCNextState>()

private val warmClient by lazy {
    okhttp3.OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(8, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()
}

private fun PlayerRuntimeController.nextState(nextVideoId: String): NuvioCNextState = synchronized(nuvioCNextStates) {
    val existing = nuvioCNextStates[this]
    if (existing != null && existing.nextVideoId == nextVideoId) return existing
    existing?.searchJob?.cancel()
    existing?.warmJob?.cancel()
    NuvioCNextState(nextVideoId).also { nuvioCNextStates[this] = it }
}

/** Called from the next-episode check on every position update. Starts, refreshes and re-warms; never blocks. */
internal fun PlayerRuntimeController.nuvioCNextEarlyTick(positionMs: Long, durationMs: Long) {
    if (!NuvioCFeatures.NEXT_EARLY_76) return
    val nextVideo = nextEpisodeVideo ?: return
    val type = contentType?.takeIf { it.isNotBlank() } ?: return
    if (type.equals("cloud", ignoreCase = true)) return
    val ui = _uiState.value
    val nextInfo = ui.nextEpisode ?: return
    if (!nextInfo.hasAired) return
    val st = nextState(nextVideo.id)
    val now = SystemClock.elapsedRealtime()
    // Smooth playback time only: buffering, pauses and the first frames don't count.
    if (ui.isPlaying && !ui.isBuffering) {
        if (st.playingSinceMs > 0L) st.playedMs += (now - st.playingSinceMs).coerceIn(0L, 5_000L)
        st.playingSinceMs = now
    } else {
        st.playingSinceMs = 0L
    }
    val remaining = if (durationMs > 0L) durationMs - positionMs else Long.MAX_VALUE
    val nearEnd = remaining <= REFRESH_LAST_MS
    if (st.data == null && st.searchJob?.isActive != true && (st.playedMs >= START_AFTER_MS || nearEnd)) {
        st.searchJob = nuvioCNextSearch(st, nextVideo, type, forceRefresh = false)
        return
    }
    val data = st.data ?: return
    if (nearEnd && !st.refreshed && now - st.dataAtMs > REFRESH_IF_OLDER_MS && st.searchJob?.isActive != true) {
        st.refreshed = true
        st.searchJob = nuvioCNextSearch(st, nextVideo, type, forceRefresh = true)
        return
    }
    if (now - st.lastWarmMs > REWARM_EVERY_MS && st.warmJob?.isActive != true) nuvioCNextWarm(st, nextVideo, data)
}

private fun PlayerRuntimeController.nuvioCNextSearch(
    st: NuvioCNextState,
    nextVideo: Video,
    type: String,
    forceRefresh: Boolean
): Job = scope.launch {
    val continuingPlugin = scraperIdFromPluginBingeGroup(currentStreamBingeGroup) != null
    var last: List<AddonStreams>? = null
    runCatching {
        // Same request as official's next-episode preload and playNextEpisode, so the shared cache matches too.
        streamRepository.getStreamsFromAllAddons(
            type = type,
            videoId = nextVideo.id,
            season = nextVideo.season,
            episode = nextVideo.episode,
            forceRefresh = forceRefresh,
            priorityBingeGroup = currentStreamBingeGroup,
            preferredPluginOnly = continuingPlugin,
            continuePluginOnly = continuingPlugin,
            contentId = contentId
        ).collect { result -> if (result is NetworkResult.Success) last = result.data }
    }.onFailure { if (it is kotlinx.coroutines.CancellationException) throw it }
    val found = last?.takeIf { list -> list.any { it.streams.isNotEmpty() } } ?: return@launch
    st.data = found
    st.dataAtMs = SystemClock.elapsedRealtime()
    Log.i("NuvioCNextUp", "Kept ${found.sumOf { it.streams.size }} sources for S${nextVideo.season}E${nextVideo.episode}" + if (forceRefresh) " (refreshed)" else "")
    nuvioCNextWarm(st, nextVideo, found)
}

private fun PlayerRuntimeController.nuvioCNextWarm(st: NuvioCNextState, nextVideo: Video, data: List<AddonStreams>) {
    st.lastWarmMs = SystemClock.elapsedRealtime()
    st.warmJob = scope.launch {
        val settings = if (hasObservedPlayerSettings) currentPlayerSettingsForReport else playerSettingsDataStore.playerSettings.first()
        val pick = nuvioCPredictNextPick(nextVideo, data, settings) ?: return@launch
        if (pick.isUsenet() || pick.isExternal()) return@launch
        runCatching {
            if (directDebridResolver.shouldResolveToPlayableStream(pick)) {
                val unlocked = directDebridResolver.resolveToPlayableStream(pick, nextVideo.season, nextVideo.episode)
                Log.i("NuvioCNextUp", "Unlocked the next pick ahead (debrid)")
                (unlocked as? com.nuvio.tv.core.debrid.DirectDebridPlayableResult.Success)?.let { nuvioCNextRate138(it.stream); nuvioCNextIndex138(it.stream) } // [fork] round 138
            } else {
                val url = pick.getStreamUrl()?.takeIf { it.startsWith("https://") || it.startsWith("http://") } ?: return@runCatching
                withContext(Dispatchers.IO) {
                    val req = okhttp3.Request.Builder().url(url).header("Range", "bytes=0-0")
                    pick.behaviorHints?.proxyHeaders?.request?.forEach { (k, v) -> runCatching { req.header(k, v) } }
                    warmClient.newCall(req.build()).execute().close()
                }
                Log.i("NuvioCNextUp", "Unlocked the next pick ahead (add-on link)")
                nuvioCNextRate138(pick) // [fork] round 138
                nuvioCNextIndex138(pick) // [fork] round 138
            }
        }.onFailure { if (it is kotlinx.coroutines.CancellationException) throw it }
    }
}

/** What playNextEpisode would choose from [data] (same order: release group + next file name, release group, next file name, then the auto-play rule). */
private suspend fun PlayerRuntimeController.nuvioCPredictNextPick(nextVideo: Video, data: List<AddonStreams>, settings: PlayerSettings): Stream? {
    val installed = streamAddonsFor(nextVideo.id)
    val names = installed.map { it.displayName }.toSet()
    val ordered = StreamAutoPlaySelector.orderAddonStreams(
        data.withoutAddonsWhenContinuingPlugin(currentStreamBingeGroup),
        streamSourceOrder(installed),
        serverStreams.preferredSourceNames(contentType.orEmpty(), nextVideo.id)
    ).flatMap { it.streams }
    if (ordered.isEmpty()) return null
    val nextFilename = com.nuvio.tv.core.player.FilenameEpisodeMatcher.buildNextFilename(
        filename = currentFilename.orEmpty(),
        currentSeason = _uiState.value.currentSeason,
        currentEpisode = _uiState.value.currentEpisode ?: 0,
        nextSeason = nextVideo.season,
        nextEpisode = nextVideo.episode ?: 0
    ) ?: currentFilename?.takeIf { it.isNotBlank() }
    fun fileMatch(s: Stream) = nextFilename != null && !s.isExternal() &&
        com.nuvio.tv.core.player.FilenameEpisodeMatcher.matches(s.behaviorHints?.filename, nextFilename)
    val binge = currentStreamBingeGroup
    if (binge != null && settings.streamAutoPlayPreferBingeGroupForNextEpisode) {
        StreamAutoPlaySelector.selectEarlyBingeGroupMatch(ordered.filter(::fileMatch), binge)?.let { return it }
        StreamAutoPlaySelector.selectAutoPlayStream(
            streams = ordered, mode = settings.streamAutoPlayMode.takeIf { it != StreamAutoPlayMode.MANUAL } ?: StreamAutoPlayMode.FIRST_STREAM,
            regexPattern = settings.streamAutoPlayRegex, source = settings.streamAutoPlaySource, installedAddonNames = names,
            selectedAddons = settings.streamAutoPlaySelectedAddons, selectedPlugins = settings.streamAutoPlaySelectedPlugins,
            preferredBingeGroup = binge, preferBingeGroupInSelection = true, bingeGroupOnly = true
        )?.let { return it }
    }
    ordered.firstOrNull(::fileMatch)?.let { return it }
    if (settings.streamAutoPlayMode == StreamAutoPlayMode.MANUAL) return null
    return StreamAutoPlaySelector.selectAutoPlayStream(
        streams = ordered, mode = settings.streamAutoPlayMode, regexPattern = settings.streamAutoPlayRegex,
        source = settings.streamAutoPlaySource, installedAddonNames = names,
        selectedAddons = settings.streamAutoPlaySelectedAddons, selectedPlugins = settings.streamAutoPlaySelectedPlugins,
        preferredBingeGroup = if (settings.streamAutoPlayPreferBingeGroupForNextEpisode) binge else null,
        preferBingeGroupInSelection = settings.streamAutoPlayPreferBingeGroupForNextEpisode
    )
}

/** The kept list for [videoId] as a finished search, or null (then the normal search runs). */
internal fun PlayerRuntimeController.nuvioCKeptNextFlow(videoId: String): Flow<NetworkResult<List<AddonStreams>>>? {
    if (!NuvioCFeatures.NEXT_EARLY_76) return null
    val st = synchronized(nuvioCNextStates) { nuvioCNextStates[this] } ?: return null
    if (st.nextVideoId != videoId) return null
    val data = st.data ?: return null
    Log.i("NuvioCNextUp", "Next uses the kept list (${(SystemClock.elapsedRealtime() - st.dataAtMs) / 1000} s old)")
    return flowOf(NetworkResult.Success(data))
}

internal fun PlayerRuntimeController.nuvioCHasKeptNext(videoId: String): Boolean =
    NuvioCFeatures.NEXT_EARLY_76 && synchronized(nuvioCNextStates) { nuvioCNextStates[this] }?.let { it.nextVideoId == videoId && it.data != null } == true

/** Episode changed or player closing: drop the kept list and stop any work. */
internal fun PlayerRuntimeController.nuvioCNextReset() {
    synchronized(nuvioCNextStates) { nuvioCNextStates.remove(this) }?.let { it.searchJob?.cancel(); it.warmJob?.cancel() }
}
