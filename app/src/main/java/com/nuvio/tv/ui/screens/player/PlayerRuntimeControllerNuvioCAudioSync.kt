package com.nuvio.tv.ui.screens.player

// [fork] Nuvio C round 66 SYNC_AUDIO_NOW: "Sync to audio now" in the Modern subtitles panel. Runs official beta.4's
// audio-based sync (AudioSyncFallback) for the add-on subtitle on screen, this episode only, without waiting for
// automatic sync to give up first. Automatic sync is left exactly as official ships it.

import com.nuvio.tv.ui.screens.player.audiosync.AudioSamplingMode
import com.nuvio.tv.ui.screens.player.audiosync.AudioSyncFallback
import com.nuvio.tv.ui.screens.player.audiosync.AudioSyncSettings

/** Why the button can or can't run now. */
internal enum class NuvioCAudioSyncNow { STARTED, NO_ADDON_SUBTITLE, SETTING_OFF, MPV_SAMPLING_OFF, UNAVAILABLE, ALREADY_SYNCED /* [fork] round 70 */ }

/** Pure, for tests: what the button does with these facts. */
internal fun nuvioCAudioSyncNowCheck(hasAddonSubtitle: Boolean, settingOn: Boolean, mpv: Boolean, samplingOff: Boolean): NuvioCAudioSyncNow = when {
    !hasAddonSubtitle -> NuvioCAudioSyncNow.NO_ADDON_SUBTITLE
    !settingOn -> NuvioCAudioSyncNow.SETTING_OFF
    mpv && samplingOff -> NuvioCAudioSyncNow.MPV_SAMPLING_OFF
    else -> NuvioCAudioSyncNow.STARTED
}

internal fun PlayerRuntimeController.nuvioCSyncToAudioNow(): NuvioCAudioSyncNow {
    val subtitle = _uiState.value.selectedAddonSubtitle
    val check = nuvioCAudioSyncNowCheck(
        hasAddonSubtitle = subtitle != null,
        settingOn = AudioSyncSettings.fallbackEnabled.value,
        mpv = isUsingMpvEngine(),
        samplingOff = AudioSyncSettings.samplingMode.value == AudioSamplingMode.OFF
    )
    if (check != NuvioCAudioSyncNow.STARTED || subtitle == null) return check
    // [fork] round 70 SYNC_AUDIO_V70: the subtitle actually on screen (AutoSync's re-timed copy has its own sidecar key;
    // asking for the original address failed silently until the subtitle was switched). Already synced: say so first;
    // a second press while that note shows forces the audio sync.
    val v70 = com.nuvio.tv.NuvioCFeatures.SYNC_AUDIO_V70
    if (v70) {
        val st = com.nuvio.tv.ui.screens.player.autosync.AutoSyncSyncedSubtitle.status.value
        val synced = st != null && (st.url == subtitle.url || st.url == activeSidecarSubtitleKey) &&
            (st.state == com.nuvio.tv.ui.screens.player.autosync.AutoSyncState.SYNCED || st.state == com.nuvio.tv.ui.screens.player.autosync.AutoSyncState.NOT_NEEDED)
        val now = android.os.SystemClock.uptimeMillis()
        if (com.nuvio.tv.core.nuvioc.NuvioCRound70Rules.syncPressAction(synced, now, NuvioCAudioSyncHook.alreadyNoteUntil) == com.nuvio.tv.core.nuvioc.NuvioCRound70Rules.SyncPress.SAY_ALREADY) {
            NuvioCAudioSyncHook.alreadyNoteUntil = now + com.nuvio.tv.core.nuvioc.NuvioCRound70Rules.ALREADY_NOTE_MS
            // [fork] round 74 SYNC_NOTE_EMBEDDED_74: say what it was synced to; after an embedded-subtitle sync, offer the audio
            val nuvioCNote = if (com.nuvio.tv.NuvioCFeatures.SYNC_NOTE_EMBEDDED_74 && NuvioCSyncBy.current() == NuvioCSyncBy.Source.EMBEDDED)
                com.nuvio.tv.R.string.nuvio_c_sub_synced_embedded_press else com.nuvio.tv.R.string.nuvio_c_sub_already_synced
            NuvioCMessageSpot.post(NuvioCMessageSpot.Msg(false, NuvioCMessageSpot.Icon.OK, context.getString(nuvioCNote), com.nuvio.tv.core.nuvioc.NuvioCRound70Rules.ALREADY_NOTE_MS))
            return NuvioCAudioSyncNow.ALREADY_SYNCED
        }
        NuvioCAudioSyncHook.alreadyNoteUntil = 0L
    }
    val fallback = AudioSyncFallback.of(this) ?: return NuvioCAudioSyncNow.UNAVAILABLE
    fallback.arm()
    val key = if (v70 && !isUsingMpvEngine()) activeSidecarSubtitleKey ?: subtitle.url else subtitle.url
    if (v70) NuvioCSubSyncAnnounced.forget(key) // a press always shows its result
    val started = fallback.takeOver(key)
    if (started && com.nuvio.tv.NuvioCFeatures.SYNC_AUDIO_KEPT_120) NuvioCSyncMemory.forget(this, subtitle.url) // [fork] round 120: the result is saved when the audio confirms it, not the old timing now
    else if (started && v70) NuvioCSyncMemory.manualChange(this) // [fork] round 70 SYNC_REMEMBER: a press replaces the saved result
    return if (started) NuvioCAudioSyncNow.STARTED else NuvioCAudioSyncNow.UNAVAILABLE
}

/** The panel reaches the running player through this (set by PlayerScreen while it is shown). */
internal object NuvioCAudioSyncHook {
    @Volatile var run: (() -> NuvioCAudioSyncNow)? = null
    /** [fork] round 70: until when the "Subtitles already synced" note shows (a press then forces the sync). */
    @Volatile var alreadyNoteUntil = 0L
}

/** [fork] round 70: subtitles whose sync result was already shown (the spot stays quiet on re-checks). */
internal object NuvioCSubSyncAnnounced {
    private val keys = java.util.Collections.synchronizedSet(HashSet<String>())
    fun seen(key: String) = key in keys
    fun add(key: String) { keys += key }
    fun forget(key: String) { keys -= key }
}

/**
 * [fork] round 74: what the add-on subtitle on screen was last synced against. The audio sync and the saved-result restore
 * note the status they set; any other SYNCED status came from official auto sync, which lines the subtitle up with the
 * file's embedded subtitles.
 */
internal object NuvioCSyncBy {
    enum class Source { EMBEDDED, AUDIO, SAVED }
    @Volatile private var audio: Any? = null
    @Volatile private var saved: Any? = null
    fun noteAudio() { audio = com.nuvio.tv.ui.screens.player.autosync.AutoSyncSyncedSubtitle.status.value }
    fun noteSaved() { saved = com.nuvio.tv.ui.screens.player.autosync.AutoSyncSyncedSubtitle.status.value }
    /** For the status on screen now; null when it isn't a finished sync. */
    fun current(): Source? = sourceOf(com.nuvio.tv.ui.screens.player.autosync.AutoSyncSyncedSubtitle.status.value)
    fun sourceOf(status: com.nuvio.tv.ui.screens.player.autosync.AutoSyncSyncedSubtitle.Status?): Source? = when {
        status == null || status.state != com.nuvio.tv.ui.screens.player.autosync.AutoSyncState.SYNCED -> null
        status === audio -> Source.AUDIO
        status === saved -> Source.SAVED
        else -> Source.EMBEDDED
    }
}
