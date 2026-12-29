package com.nuvio.tv.ui.screens.player

// [fork] Nuvio C round 131 START_ORDER_131: at the start of a film one thing follows the other: the film itself, then the matching
// of the chosen subtitle, then the index for the seek pictures. Before, the index was read after four seconds at the latest,
// while the film was still loading its first stretch. Asking for a picture (a held key) still reads it at once.

import android.os.SystemClock
import com.nuvio.tv.core.nuvioc.NuvioCRound116Rules
import kotlinx.coroutines.delay

/** Settings, Diagnostics: "Last film start", until the app restarts. */
internal object NuvioCStart131 {
    @Volatile var last: String? = null
        private set
    private var pictureAt = 0L

    @Synchronized fun picture(clickMs: Long) {
        pictureAt = SystemClock.elapsedRealtime()
        last = "picture " + if (clickMs >= 0) seconds(clickMs) else "shown"
    }

    /** Only the first of each kind counts, and only within two minutes of the picture. */
    @Synchronized fun mark(what: String) {
        val now = last ?: return
        val since = SystemClock.elapsedRealtime() - pictureAt
        if (what in now || since > 120_000L) return
        last = "$now, $what +${seconds(since)}"
    }

    private fun seconds(ms: Long) = "${ms / 1000}.${ms % 1000 / 100} s"
}

/** Returns once the film has a good stretch loaded and no subtitle is being looked for or matched; a minute at most. */
internal suspend fun nuvioCAfterSubtitles131(runtime: PlayerRuntimeController) {
    val url = runtime.currentStreamUrl
    val from = SystemClock.elapsedRealtime()
    fun left() = SystemClock.elapsedRealtime() - from < 60_000L && runtime.currentStreamUrl == url
    while (left()) {
        val p = runtime._exoPlayer ?: break // mpv: as before
        if (p.totalBufferedDuration >= NuvioCRound116Rules.CALM_AHEAD_MS || !p.isLoading) break
        delay(300)
    }
    delay(1_500) // the matching starts on the same signal
    while (left() && (NuvioCStart116.matching || runtime._uiState.value.isLoadingAddonSubtitles)) delay(400)
}
