package com.nuvio.tv.ui.screens.player

// [fork] Nuvio C round 117 SEEK_OK_117: a held Left / Right pauses and lets you look around the film; OK plays from the
// picture, Back returns. Only where seek pictures can be made; everywhere else letting go still jumps.

import android.view.KeyEvent
import com.nuvio.tv.NuvioCFeatures

/** While looking: every key belongs to it. */
internal val PlayerRuntimeController.nuvioCLooking117: Boolean
    get() = nuvioCLook117 && pendingPreviewSeekPosition != null

/** A second step without letting go is a held key. */
internal fun PlayerRuntimeController.nuvioCStartLook117() {
    if (pendingPreviewSeekPosition == null) { nuvioCLook117 = false; return } // the first press
    if (!NuvioCFeatures.SEEK_OK_117 || nuvioCLook117 || !NuvioCSeekThumbUi.ready) return
    nuvioCLook117 = true
    // a Watch Party plays on for everyone, so the film also plays on here
    nuvioCLookResumes117 = !isPartySynced && hasActivePlayIntent()
    if (nuvioCLookResumes117) setPlaybackPaused(true)
}

/** [play]: from the picture; otherwise back to where the film was. False when nobody was looking. */
internal fun PlayerRuntimeController.nuvioCEndLook117(play: Boolean): Boolean {
    if (!nuvioCLook117) return false
    val resumes = nuvioCLookResumes117
    nuvioCLook117 = false
    nuvioCLookResumes117 = false
    if (play && pendingPreviewSeekPosition != null) {
        onEvent(PlayerEvent.OnCommitPreviewSeek)
        if (resumes) setPlaybackPaused(false)
        else if (!isPartySynced && !hasActivePlayIntent()) onEvent(PlayerEvent.OnSetPlaybackPaused(paused = false), showPlaybackControls = false) // it was paused before
    } else {
        NuvioCSeekThumbUi.cancelled = true
        pendingPreviewSeekPosition = null
        updatePlaybackTimeline(currentPosition = currentPlaybackPositionMs() ?: 0L)
        if (resumes) setPlaybackPaused(false) else if (userPausedManually) schedulePauseOverlay()
        if (_uiState.value.showControls) showControlsTemporarily() else showSeekOverlayTemporarily()
    }
    return true
}

/** The keys while looking; Back comes in through the player's own Back. */
internal fun PlayerRuntimeController.nuvioCLookKey117(event: KeyEvent): Boolean {
    if (!nuvioCLooking117) return false
    val down = event.action == KeyEvent.ACTION_DOWN
    when (event.keyCode) {
        KeyEvent.KEYCODE_BACK, KeyEvent.KEYCODE_ESCAPE, KeyEvent.KEYCODE_VOLUME_UP, KeyEvent.KEYCODE_VOLUME_DOWN, KeyEvent.KEYCODE_VOLUME_MUTE -> return false
        KeyEvent.KEYCODE_DPAD_LEFT, KeyEvent.KEYCODE_MEDIA_REWIND, KeyEvent.KEYCODE_DPAD_RIGHT, KeyEvent.KEYCODE_MEDIA_FAST_FORWARD -> if (down) {
            val forward = event.keyCode == KeyEvent.KEYCODE_DPAD_RIGHT || event.keyCode == KeyEvent.KEYCODE_MEDIA_FAST_FORWARD
            onEvent(PlayerEvent.OnPreviewSeekBy(PlayerScrubRates.deltaMsForKeyRepeat(repeatCount = event.repeatCount, forward = forward)))
        }
        // [fork] round 119 SEEK_CHAPTERS_119: up = the next chapter, down = the one before
        KeyEvent.KEYCODE_DPAD_UP, KeyEvent.KEYCODE_DPAD_DOWN -> if (down && event.repeatCount == 0 && NuvioCFeatures.SEEK_CHAPTERS_119) {
            val at = pendingPreviewSeekPosition ?: return true
            val chapters = _uiState.value.chapters
            val to = if (event.keyCode == KeyEvent.KEYCODE_DPAD_UP) PlayerChapters.nextStartMs(chapters, at) else PlayerChapters.previousStartMs(chapters, at)
            if (to != null && to != at) onEvent(PlayerEvent.OnPreviewSeekBy(to - at))
        }
        KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER, KeyEvent.KEYCODE_NUMPAD_ENTER, KeyEvent.KEYCODE_MEDIA_PLAY, KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE ->
            if (down && event.repeatCount == 0) nuvioCEndLook117(play = true)
    }
    return true
}
