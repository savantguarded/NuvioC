@file:androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)

package com.nuvio.tv.ui.screens.player

// [fork] Nuvio C round 106 SUB_HOLD_106: with "Default source: Add-on", the built-in subtitle stays on screen while the add-on
// one downloads and syncs in the background, and the two change places in one step. Before, the built-in one was switched off
// the moment the add-on one was picked, which left a gap. If the add-on one can't be loaded or doesn't fit the film, the
// built-in one simply stays. Anything you pick yourself ends the hold at once. ExoPlayer only (mpv adds and selects in one go).

import android.os.SystemClock
import android.util.Log
import androidx.media3.common.C
import com.nuvio.tv.NuvioCFeatures
import com.nuvio.tv.core.nuvioc.NuvioCRound106Rules
import com.nuvio.tv.core.nuvioc.NuvioCRound106Rules.HoldStep
import com.nuvio.tv.core.nuvioc.NuvioCRound106Rules.HoldSync
import com.nuvio.tv.domain.model.Subtitle
import com.nuvio.tv.ui.screens.player.autosync.AutoSyncState
import com.nuvio.tv.ui.screens.player.autosync.AutoSyncSyncedSubtitle
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

internal class NuvioCSubHold106(val builtInIndex: Int, val streamUrl: String)

/** Picks [subtitle] by itself; a built-in subtitle in your language ([builtInIndex], or -1) stays on screen until it is ready. */
internal fun PlayerRuntimeController.nuvioCAutoPickAddon106(subtitle: Subtitle, builtInIndex: Int) {
    val player = _exoPlayer
    val hold = if (!NuvioCFeatures.SUB_HOLD_106 || builtInIndex < 0 || player == null || isUsingMpvEngine() || !canAttachAddonSubtitleViaSidecar(subtitle)) null
        else NuvioCSubHold106(builtInIndex, currentStreamUrl)
    if (hold != null && player != null) {
        val showing = _uiState.value.selectedAddonSubtitle == null && _uiState.value.selectedSubtitleTrackIndex == builtInIndex &&
            C.TRACK_TYPE_TEXT !in player.trackSelectionParameters.disabledTrackTypes
        if (!showing) selectSubtitleTrack(builtInIndex)
        nuvioCSubHold106 = hold
        nuvioCSubHoldArming106 = true
    }
    try {
        selectAddonSubtitle(subtitle)
    } finally {
        nuvioCSubHoldArming106 = false
    }
    maybeRunAutomaticSubtitleSync(subtitle) // AutoSync hook
    if (hold != null) nuvioCWatchHold106(hold)
}

private fun PlayerRuntimeController.nuvioCWatchHold106(hold: NuvioCSubHold106) {
    val startedAt = SystemClock.elapsedRealtime()
    scope.launch {
        while (nuvioCSubHold106 === hold) {
            delay(200)
            if (nuvioCSubHold106 !== hold) return@launch
            val selected = _uiState.value.selectedAddonSubtitle
            if (_exoPlayer == null || currentStreamUrl != hold.streamUrl || selected == null) {
                nuvioCSubHold106 = null
                return@launch
            }
            val sync = when (AutoSyncSyncedSubtitle.status.value?.takeIf { it.url == selected.url }?.state) {
                AutoSyncState.IN_PROGRESS -> HoldSync.RUNNING
                AutoSyncState.NO_FIT, AutoSyncState.FAILED -> HoldSync.BAD
                else -> HoldSync.NONE
            }
            when (NuvioCRound106Rules.holdStep(
                loaded = activeSidecarSubtitleKey != null && sidecarTimedCues.isNotEmpty(),
                loadFailed = activeSidecarSubtitleKey == null,
                sync = sync,
                elapsedMs = SystemClock.elapsedRealtime() - startedAt
            )) {
                HoldStep.WAIT -> Unit
                HoldStep.SHOW_ADDON -> { nuvioCReleaseHold106(); return@launch }
                HoldStep.KEEP_BUILT_IN -> {
                    Log.d(PlayerRuntimeController.TAG, "SUB_HOLD add-on subtitle not usable (sync=$sync); keeping the built-in one")
                    nuvioCSubHold106 = null
                    selectSubtitleTrack(hold.builtInIndex)
                    return@launch
                }
            }
        }
    }
}

/** The add-on subtitle takes over: the built-in track goes off and the add-on lines are drawn. */
internal fun PlayerRuntimeController.nuvioCReleaseHold106() {
    if (nuvioCSubHold106 == null) return
    nuvioCSubHold106 = null
    _exoPlayer?.let { p ->
        p.trackSelectionParameters = p.trackSelectionParameters.buildUpon().setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true).build()
    }
    lastSidecarCueSignature = null
    renderSidecarCuesAtCurrentPosition()
    // switching the track off clears the subtitle view a moment later; draw the current line again after that
    scope.launch {
        repeat(2) {
            delay(180)
            if (nuvioCSubHold106 != null) return@launch
            lastSidecarCueSignature = null
            renderSidecarCuesAtCurrentPosition()
        }
    }
}
