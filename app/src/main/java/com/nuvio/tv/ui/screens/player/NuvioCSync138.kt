package com.nuvio.tv.ui.screens.player

// [fork] Nuvio C round 138: subtitle sync. The built-in subtitle on screen while it is held (SUB_HOLD_SHOWN_138), and the next
// episode's subtitle index read ahead (SYNC_NEXT_138).

import android.util.Log
import androidx.media3.common.Player
import com.nuvio.tv.NuvioCFeatures
import com.nuvio.tv.core.nuvioc.NuvioCSync138Rules
import com.nuvio.tv.domain.model.Stream
import com.nuvio.tv.ui.screens.player.autosync.AutoSyncPreferences
import com.nuvio.tv.ui.screens.player.autosync.EmbeddedSubtitleTimelineLoader
import kotlinx.coroutines.delay

/** The built-in track kept on screen while the add-on subtitle gets ready, or null. */
internal fun PlayerRuntimeController.nuvioCHeldTrack138(): Int? =
    if (NuvioCFeatures.SUB_HOLD_SHOWN_138) nuvioCSubHold106?.builtInIndex else null

/** True when the player's own subtitle lines must stay off the screen because an add-on subtitle is drawn there. */
internal fun PlayerRuntimeController.nuvioCAddonDrawn138(): Boolean =
    NuvioCSync138Rules.addonOnScreen(isSidecarAddonSubtitleActive(), nuvioCHeldTrack138() != null)

/**
 * Reads the subtitle index of the next episode's readied link, so its matching starts with it in hand. Only while add-on subtitles
 * are in use and the running episode has plenty loaded; gives up quietly after a minute. Kept by link: another link, another read.
 */
internal suspend fun PlayerRuntimeController.nuvioCNextIndex138(pick: Stream) {
    if (!NuvioCFeatures.SYNC_NEXT_138 || !AutoSyncPreferences.isEnabled(context)) return
    if (isUsingMpvEngine() || _uiState.value.selectedAddonSubtitle == null) return
    val raw = pick.getStreamUrl()?.takeIf { it.startsWith("https://") || it.startsWith("http://") } ?: return
    val request = PlayerMediaSourceFactory.normalizePlaybackRequest(raw, pick.behaviorHints?.proxyHeaders?.request)
    repeat(120) {
        val p = _exoPlayer ?: return
        if (NuvioCSync138Rules.mayReadNext(p.playbackState == Player.STATE_READY, p.totalBufferedDuration, p.isLoading)) {
            val index = EmbeddedSubtitleTimelineLoader.load(request.url, request.headers)
            Log.i("NuvioCNextUp", "Next episode's subtitle index: ${index?.tracks?.size ?: "not read"}")
            return
        }
        delay(500)
    }
}
