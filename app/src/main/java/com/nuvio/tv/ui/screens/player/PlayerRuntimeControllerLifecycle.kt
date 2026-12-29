package com.nuvio.tv.ui.screens.player

import android.content.Intent
import android.media.audiofx.AudioEffect
import kotlinx.coroutines.flow.update

/** [fork] round 64c: how long after leaving the player its decoders are released. */
private const val NUVIO_C_LATE_RELEASE_MS = 900L

internal fun PlayerRuntimeController.releasePlayer() {
    releasePlayer(flushPlaybackState = true)
}

// A rebuild on the same stream passes keepTorrentStream: currentStreamUrl is then the torrent
// engine's local url, which stops serving once the torrent stream is stopped.
internal fun PlayerRuntimeController.releasePlayer(
    flushPlaybackState: Boolean,
    keepTorrentStream: Boolean = false
) {
    if (flushPlaybackState) cancelStreamFallback()
    if (flushPlaybackState) runCatching { com.nuvio.tv.data.nuvioc.NuvioCActivityPlayLog.stop() } // [fork] round 84 ACTIVITY_PLAY_LOG: play stopped
    logScrobbleDiagnostic("release_player", "flushPlaybackState=$flushPlaybackState")

    // Preserve current subtitle selection across any rebuild. When the user explicitly
    // selected a track, persistedTrackPreference was nulled and the choice lives only
    // in the UI state. Capture it so applyPersistedTrackPreference restores it.
    if (persistedTrackPreference?.subtitle == null) {
        val basePreference = persistedTrackPreference ?: PlayerRuntimeController.TrackPreference()
        val currentSubIdx = _uiState.value.selectedSubtitleTrackIndex
        val currentAddon = _uiState.value.selectedAddonSubtitle
        val currentTracks = _uiState.value.subtitleTracks
        val currentSubTrack = currentTracks.getOrNull(currentSubIdx)
        if (currentSubTrack != null) {
            persistedTrackPreference = basePreference.copy(
                subtitle = PlayerRuntimeController.RememberedSubtitleSelection.Internal(
                    track = PlayerRuntimeController.RememberedTrackSelection(
                        language = currentSubTrack.language,
                        name = currentSubTrack.name,
                        indexHint = currentSubIdx,
                        isForcedHint = currentSubTrack.isForced
                    )
                )
            )
        } else if (currentAddon != null) {
            persistedTrackPreference = basePreference.copy(
                subtitle = PlayerRuntimeController.RememberedSubtitleSelection.Addon(
                    id = currentAddon.id,
                    url = currentAddon.url,
                    language = currentAddon.lang,
                    addonName = currentAddon.addonName
                )
            )
        }
    }
    if (persistedTrackPreference?.audio == null) {
        (rememberedTrackPreference ?: loadedTrackPreference)?.audio?.let { audio ->
            persistedTrackPreference =
                (persistedTrackPreference ?: PlayerRuntimeController.TrackPreference()).copy(audio = audio)
        }
    }

    isReleasingPlayer = true
    com.nuvio.tv.core.recommendations.TvRecommendationManager.isPlaybackActive.value = false
    if (flushPlaybackState) {
        if (!keepTorrentStream) stopTorrentStream()
        flushPlaybackSnapshotForSwitchOrExit()
    }

    notifyAudioSessionUpdate(false)
    unregisterAudioDelayRouteCallback()
    audioRouteChangeJob?.cancel()
    audioRouteChangeJob = null

    releaseMediaSession()
    progressJob?.cancel()
    exoChapterLoadJob?.cancel()
    exoChapterLoadJob = null
    mpvChaptersStreamUrl = null
    mpvTrackRefreshJob?.cancel()
    mpvTrackRefreshJob = null
    mpvTrackRefreshInProgress = false
    hideControlsJob?.cancel()
    watchProgressSaveJob?.cancel()
    seekProgressSyncJob?.cancel()
    seekSourceLogJob?.cancel()
    seekSourceLogJob = null
    frameRateProbeJob?.cancel()
    cancelAfrPreflight()
    hideStreamSourceIndicatorJob?.cancel()
    hideStreamSourceIndicatorJob = null
    _uiState.update {
        it.copy(showStreamSourceIndicator = false, isExoBufferingWithPlayIntent = false)
    }
    hidePlayerEngineSwitchInfoJob?.cancel()
    hideSubtitleDelayOverlayJob?.cancel()
    subtitleAutoSyncLoadJob?.cancel()
    invalidateAutomaticSubtitleSyncPlayback() // AutoSync hook
    com.nuvio.tv.ui.screens.player.audiosync.AudioSyncFallback.release(this)
    stopSidecarAddonSubtitle(clearView = true)
    subtitleTimingRefreshJob?.cancel()
    subtitleTimingRefreshJob = null
    playbackPreparationJob?.cancel()
    playbackPreparationJob = null
    traktMappingJob?.cancel()
    traktMappingJob = null
    delayMpvResumeSeekUntilVideoTrack = false
    mpvMediaLoadPrepared = false
    nextEpisodeAutoPlayJob?.cancel()
    nextEpisodeAutoPlayJob = null
    cancelNextEpisodePreload()
    debridResolveJob?.cancel()
    debridResolveJob = null
    stillWatchingPromptJob?.cancel()
    stillWatchingPromptJob = null
    errorRetryJob?.cancel()
    errorRetryJob = null
    stableProgressResetJob?.cancel()
    stableProgressResetJob = null
    mpvStableProgressResetJob?.cancel()
    mpvStableProgressResetJob = null
    releaseMpvPlayer()
    _exoPlayer?.let { player ->
        runCatching { player.playWhenReady = false }
        runCatching { player.pause() }
        runCatching { player.stop() }
        runCatching { player.clearMediaItems() }
        runCatching { player.clearVideoSurface() }
        runCatching { player.releaseAssHandlerCompat() }
        // [fork] round 64c player_exit_fast: on Back out of the player, ExoPlayer.release() blocked the key press while
        // the decoders shut down (~190 ms traced, longer for Dolby Vision). The player is already stopped and cut off
        // from the screen here, so the release itself waits until the details page has opened.
        if (com.nuvio.tv.NuvioCFeatures.PLAYER_EXIT_FAST && nuvioCExiting && com.nuvio.tv.NuvioCFeatures.FOCUS_RETURN_V69) {
            // [fork] round 69: wait until the details page's focus restore has landed, or 1.5 s, whichever is first
            val handler = android.os.Handler(android.os.Looper.getMainLooper())
            val exitAt = System.currentTimeMillis()
            val tick = object : Runnable {
                override fun run() {
                    val now = System.currentTimeMillis()
                    if (com.nuvio.tv.core.nuvioc.NuvioCRound69Rules.releaseNow(exitAt, now, com.nuvio.tv.ui.screens.detail.NuvioCFocusReturn69.landedSince(exitAt))) {
                        com.nuvio.tv.core.NuvioCPerf.section("player release (late)") { runCatching { player.release() } }
                    } else handler.postDelayed(this, 100L)
                }
            }
            handler.postDelayed(tick, 100L)
        } else if (com.nuvio.tv.NuvioCFeatures.PLAYER_EXIT_FAST && nuvioCExiting) {
            android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({
                com.nuvio.tv.core.NuvioCPerf.section("player release (late)") { runCatching { player.release() } }
            }, NUVIO_C_LATE_RELEASE_MS)
        } else {
            com.nuvio.tv.core.NuvioCPerf.section("player release") { runCatching { player.release() } }
        }
    }
    _exoPlayer = null
    activeAssVideoEffect = null
    _loadControl = null
    currentBitrateAwareLoadControl = null
    currentParallelChunkOverheadMb = 0
    ffmpegAudioRenderer = null
    updateAudioControlAvailability()
    playbackSpeedAwareAudioSink = null
    resetPlaybackTimeline()
    isReleasingPlayer = false
}

internal fun PlayerRuntimeController.notifyAudioSessionUpdate(active: Boolean) {
    _exoPlayer?.let { player ->
        try {
            val intent = Intent(
                if (active) AudioEffect.ACTION_OPEN_AUDIO_EFFECT_CONTROL_SESSION
                else AudioEffect.ACTION_CLOSE_AUDIO_EFFECT_CONTROL_SESSION
            )
            intent.putExtra(AudioEffect.EXTRA_AUDIO_SESSION, player.audioSessionId)
            intent.putExtra(AudioEffect.EXTRA_PACKAGE_NAME, context.packageName)
            if (active) {
                intent.putExtra(AudioEffect.EXTRA_CONTENT_TYPE, AudioEffect.CONTENT_TYPE_MOVIE)
            }
            context.sendBroadcast(intent)
        } catch (e: SecurityException) {
            e.printStackTrace()
        }
    }
}
