package com.nuvio.tv.ui.screens.player

// [fork] Nuvio C round 116: a source gets a second chance before auto play moves on (SOURCE_RETRY_116), and nothing else
// downloads from the video while its first seconds load (START_CALM_116).

import android.os.SystemClock
import android.util.Log
import android.widget.Toast
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.datasource.HttpDataSource
import com.nuvio.tv.NuvioCFeatures
import com.nuvio.tv.core.nuvioc.NuvioCRound116Rules
import com.nuvio.tv.core.nuvioc.NuvioCSync138Rules
import com.nuvio.tv.core.util.findCause
import com.nuvio.tv.ui.components.NuvioCMessage112
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

internal object NuvioCStart116 {
    /** The last source auto play gave up on, and why; for Diagnostics, until the app restarts. */
    @Volatile var lastSkipped: String? = null
    /** True while subtitle matching reads from the video, for the "Last rebuffer" line. */
    @Volatile var matching = false
}

/** Would auto play move on to the next source if this one failed now? */
private fun PlayerRuntimeController.nuvioCWouldFallBack116(): Boolean =
    streamAutoPlayFallbackActive && !autoSwitchInternalPlayerOnErrorEnabled && (!hasRenderedFirstFrame || tunneledFirstFrameAssumed) &&
        currentStreamUrl.isNotBlank() && currentStreamUrl == autoSelectedSourceUrl

/** Opens the same source once more. True = it is being opened, so nothing else may be tried yet. */
internal fun PlayerRuntimeController.nuvioCRetrySource116(error: PlaybackException, message: String): Boolean {
    if (!NuvioCFeatures.SOURCE_RETRY_116 || !nuvioCWouldFallBack116()) return false
    val http = error.findCause<HttpDataSource.InvalidResponseCodeException>()?.responseCode
    val url = currentStreamUrl
    if (!NuvioCRound116Rules.retrySource(nuvioCRetriedSource116 == url, http)) return false
    val player = _exoPlayer ?: return false
    nuvioCRetriedSource116 = url
    Log.w(PlayerRuntimeController.TAG, "SOURCE_RETRY same source once more (${error.errorCodeName}, http=${http ?: "-"})")
    errorRetryJob?.cancel()
    errorRetryJob = scope.launch {
        showRecoveryOverlay()
        delay(1_200)
        if (_exoPlayer !== player || currentStreamUrl != url) return@launch
        player.prepare()
        scheduleSourceStartupTimeout()
    }
    return true
}

/** Says on screen that a source was left, and keeps it for Diagnostics. */
internal fun PlayerRuntimeController.nuvioCSkipped116(message: String) {
    if (!NuvioCFeatures.SOURCE_RETRY_116) return
    val name = _uiState.value.currentStreamName?.lineSequence()?.firstOrNull()?.trim().orEmpty().take(40)
    val why = NuvioCRound116Rules.reason(message)
    NuvioCStart116.lastSkipped = (if (name.isEmpty()) "" else "$name: ") + why
    if (NuvioCFeatures.SOURCE_SKIPPED_120) NuvioCSkippedNote120.skipped(message) else // [fork] round 120: a line on the loading page
    NuvioCMessage112.makeText(context, "Source skipped: $why", Toast.LENGTH_LONG).show()
}

/** Returns once the video has a good stretch loaded (round 138: its picture is up and a few seconds are loaded), has all it wants, or has had long enough. */
internal suspend fun PlayerRuntimeController.nuvioCAwaitCalm116() {
    if (!NuvioCFeatures.START_CALM_116 || isUsingMpvEngine()) return
    val url = currentStreamUrl
    val from = SystemClock.elapsedRealtime()
    while (currentStreamUrl == url) {
        val p = _exoPlayer // null while the player is being made
        val ready = p?.playbackState == Player.STATE_READY
        val ahead = p?.totalBufferedDuration ?: 0L
        val loading = p?.isLoading ?: true
        val waited = SystemClock.elapsedRealtime() - from
        // [fork] round 138 SYNC_SOON_138: the picture is up and a few seconds are loaded
        if (if (NuvioCFeatures.SYNC_SOON_138) NuvioCSync138Rules.mayStart(hasRenderedFirstFrame || tunneledFirstFrameAssumed, ready, ahead, loading, waited)
            else NuvioCRound116Rules.calm(ready, ahead, loading, waited)) break
        delay(250)
    }
    Log.d(PlayerRuntimeController.TAG, "START_CALM waited ${SystemClock.elapsedRealtime() - from} ms, ${_exoPlayer?.totalBufferedDuration ?: 0} ms loaded")
}
