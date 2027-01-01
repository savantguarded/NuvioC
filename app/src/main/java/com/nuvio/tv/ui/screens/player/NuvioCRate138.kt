package com.nuvio.tv.ui.screens.player

// [fork] Nuvio C round 138 RATE_KEPT_138: frame rate matching reads a few megabytes of the file before the film may start. A rate
// known from before is kept on the TV, and the next episode's is read while this one plays with plenty loaded.

import android.net.Uri
import android.util.Log
import androidx.media3.common.Player
import com.nuvio.tv.NuvioCFeatures
import com.nuvio.tv.core.nuvioc.NuvioCRates138
import com.nuvio.tv.core.nuvioc.NuvioCRound138Rules
import com.nuvio.tv.core.nuvioc.NuvioCSync138Rules
import com.nuvio.tv.core.player.FrameRateUtils
import com.nuvio.tv.data.local.FrameRateMatchingMode
import com.nuvio.tv.domain.model.Stream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

private fun rateKey(url: String, filename: String?, size: Long?): String? =
    NuvioCRound138Rules.rateKey(filename, size, runCatching { Uri.parse(url).host }.getOrNull())

/** The rate of a file played before, or null. */
internal suspend fun PlayerRuntimeController.nuvioCKnownRate138(url: String, filename: String?, size: Long?): FrameRateUtils.FrameRateDetection? {
    if (!NuvioCFeatures.RATE_KEPT_138) return null
    val key = rateKey(url, filename, size) ?: return null
    return withContext(Dispatchers.IO) { runCatching { NuvioCRates138.read(context, key) }.getOrNull() }
}

internal suspend fun PlayerRuntimeController.nuvioCKeepRate138(url: String, filename: String?, size: Long?, rate: FrameRateUtils.FrameRateDetection) {
    if (!NuvioCFeatures.RATE_KEPT_138) return
    val key = rateKey(url, filename, size) ?: return
    withContext(Dispatchers.IO) { runCatching { NuvioCRates138.keep(context, key, rate) } }
}

/** Reads the rate of the next episode's readied link, once, and only while this episode has plenty loaded. */
internal suspend fun PlayerRuntimeController.nuvioCNextRate138(pick: Stream) {
    if (!NuvioCFeatures.RATE_KEPT_138 || _uiState.value.frameRateMatchingMode == FrameRateMatchingMode.OFF) return
    val raw = pick.getStreamUrl()?.takeIf { it.startsWith("https://") || it.startsWith("http://") } ?: return
    val request = PlayerMediaSourceFactory.normalizePlaybackRequest(raw, pick.behaviorHints?.proxyHeaders?.request)
    val filename = pick.behaviorHints?.filename ?: streamFilenameFromUrl(request.url)
    val size = pick.behaviorHints?.videoSize
    if (FrameRateUtils.getCachedFrameRate(request.url, request.headers, filename) != null) return
    nuvioCKnownRate138(request.url, filename, size)?.let { FrameRateUtils.cacheFrameRate(request.url, request.headers, it, filename); return }
    var calm = false
    for (i in 0 until 120) {
        calm = if (isUsingMpvEngine()) (mpvView?.demuxerCacheDurationSec() ?: 0.0) * 1000.0 >= NuvioCSync138Rules.NEXT_AHEAD_MS
            else (_exoPlayer ?: return).let { NuvioCSync138Rules.mayReadNext(it.playbackState == Player.STATE_READY, it.totalBufferedDuration, it.isLoading) }
        if (calm) break
        delay(500)
    }
    if (!calm) return
    val rate = withTimeoutOrNull(AFR_PREFLIGHT_OKHTTP_TIMEOUT_MS) {
        withContext(Dispatchers.IO) {
            val job = coroutineContext[Job]
            FrameRateUtils.detectFrameRateWithOkHttpProbe(
                context = context, sourceUrl = request.url, headers = FrameRateUtils.streamHeadersForAfrProbe(request.headers),
                filename = filename, isCancelled = { job?.isActive != true }
            )
        }
    }
    Log.i("NuvioCNextUp", "Next episode's frame rate: ${rate?.snapped ?: "not read"}")
    if (rate == null) return
    FrameRateUtils.cacheFrameRate(request.url, request.headers, rate, filename)
    nuvioCKeepRate138(request.url, filename, size, rate)
}
