package com.nuvio.tv.ui.screens.player

// [fork] Nuvio C round 70 SYNC_REMEMBER: the final subtitle sync is remembered across resumes.
// - Saved per profile, per title or episode, per subtitle and per file (file name + size): the timing of every cue as
//   shown at the end (AutoSync's re-timed copy, or the audio sync's result), saved when AutoSync finishes, when the
//   viewer changes the delay or presses Sync to audio, and when playback stops.
// - On resume with the same file and subtitle the saved timing is applied at once and AutoSync isn't run again. A
//   different file runs sync fresh. ExoPlayer's sidecar path only (mpv and libass run as before).
// - Files under filesDir/nuvio_c_sync/<profile>/, the 40 newest kept. Never touches decoder selection.

import android.content.Context
import android.util.Log
import androidx.media3.common.C
import androidx.media3.extractor.text.CuesWithTiming
import com.nuvio.tv.core.nuvioc.NuvioCRound70Rules
import com.nuvio.tv.domain.model.Subtitle
import com.nuvio.tv.ui.screens.player.autosync.AutoSyncState
import com.nuvio.tv.ui.screens.player.autosync.AutoSyncCandidateScope
import com.nuvio.tv.ui.screens.player.autosync.AutoSyncSyncedSubtitle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

internal object NuvioCSyncMemory {
    private const val TAG = "NuvioCSyncMemory"
    private const val KEEP = 40
    private val ioScope = kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.SupervisorJob() + Dispatchers.IO)
    val on: Boolean get() = com.nuvio.tv.NuvioCFeatures.SYNC_REMEMBER

    /** Keys whose timing a manual action changed this session (saved even without an AutoSync result). */
    private val manual = java.util.Collections.synchronizedSet(HashSet<String>())

    private fun dir(context: Context): File =
        File(context.filesDir, "nuvio_c_sync/" + com.nuvio.tv.core.nuvioc.NuvioCActiveProfile.id()).apply { mkdirs() }

    private fun keyOf(runtime: PlayerRuntimeController, subtitleUrl: String): String? =
        NuvioCRound70Rules.syncMemoryKey(
            profile = com.nuvio.tv.core.nuvioc.NuvioCActiveProfile.id(),
            contentId = runtime.contentId,
            videoId = runtime.currentVideoId,
            subtitleUrl = subtitleUrl,
            fileName = runtime.currentFilename,
            fileSize = runtime.currentVideoSize
        )

    private fun fileFor(context: Context, key: String): File = File(dir(context), NuvioCRound70Rules.syncMemoryFileName(key))

    /** Save the cues as shown now for the selected add-on subtitle (when AutoSync or the viewer settled them). */
    fun save(runtime: PlayerRuntimeController, force: Boolean = false) {
        if (!on) return
        val subtitle = runtime._uiState.value.selectedAddonSubtitle ?: return
        if (runtime.isUsingMpvEngine()) return
        val shownKey = runtime.activeSidecarSubtitleKey ?: return
        if (shownKey != subtitle.url) return
        val cues = runtime.sidecarTimedCues
        if (cues.isEmpty()) return
        val key = keyOf(runtime, subtitle.url) ?: return
        val st = AutoSyncSyncedSubtitle.status.value
        val settled = st != null && st.url == subtitle.url && (st.state == AutoSyncState.SYNCED || st.state == AutoSyncState.NOT_NEEDED)
        if (!force && !settled && key !in manual) return
        val starts = LongArray(cues.size) { cues[it].startTimeUs }
        val durations = LongArray(cues.size) { cues[it].durationUs }
        val body = NuvioCRound70Rules.encodeSyncTiming(key, starts, durations)
        val context = runtime.context
        ioScope.launch {
            runCatching {
                fileFor(context, key).writeText(body)
                dir(context).listFiles()?.sortedByDescending { it.lastModified() }?.drop(KEEP)?.forEach { it.delete() }
            }.onFailure { Log.w(TAG, "save failed: ${it.message}") }
        }
    }

    /** The viewer changed the delay or pressed Sync to audio: this becomes the remembered result. */
    fun manualChange(runtime: PlayerRuntimeController) {
        if (!on) return
        val subtitle = runtime._uiState.value.selectedAddonSubtitle ?: return
        keyOf(runtime, subtitle.url)?.let { manual += it }
        save(runtime, force = true)
    }

    /** AutoSync finished: save once its cues are in place. */
    fun saveSoon(runtime: PlayerRuntimeController) {
        if (!on) return
        runtime.scope.launch { delay(600); save(runtime) }
    }

    /**
     * Resume: the same file and subtitle were synced before. Start the subtitle on the sidecar, put the saved timing
     * on its cues and mark it synced. True = handled (AutoSync is not run); false = nothing saved, run as before.
     */
    fun restore(runtime: PlayerRuntimeController, subtitle: Subtitle): Boolean {
        if (!on || runtime.isUsingMpvEngine()) return false
        val key = keyOf(runtime, subtitle.url) ?: return false
        val file = fileFor(runtime.context, key)
        if (!file.exists()) return false
        val saved = runCatching { NuvioCRound70Rules.decodeSyncTiming(file.readText()) }.getOrNull()?.takeIf { it.key == key } ?: return false
        if (!runtime.startSidecarAddonSubtitle(subtitle)) return false
        runtime._exoPlayer?.let { p ->
            p.trackSelectionParameters = p.trackSelectionParameters.buildUpon().setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true).build()
        }
        val run = AutoSyncSyncedSubtitle.start(subtitle.url)
        runtime.scope.launch {
            var waited = 0L
            while (runtime.activeSidecarSubtitleKey == subtitle.url && runtime.sidecarTimedCues.isEmpty() && waited < 8_000L) { delay(50); waited += 50 }
            val original = runtime.sidecarTimedCues
            val generation = runtime.currentSidecarGenerationFor(subtitle.url)
            if (original.isEmpty() || generation == null || original.size != saved.starts.size) {
                Log.d(TAG, "saved timing doesn't fit (${original.size} vs ${saved.starts.size}); syncing fresh")
                AutoSyncSyncedSubtitle.end(run)
                withContext(Dispatchers.IO) { runCatching { file.delete() } }
                runtime.maybeRunAutomaticSubtitleSync(subtitle, AutoSyncCandidateScope.SELECTED_ONLY)
                return@launch
            }
            val retimed = original.mapIndexed { i, c -> CuesWithTiming(c.cues, saved.starts[i], saved.durations[i]) }
            val ok = runtime.commitPreparedSidecarSubtitle(subtitle.url, subtitle.url, retimed, generation)
            if (ok) { AutoSyncSyncedSubtitle.mark(subtitle.url, AutoSyncState.SYNCED); NuvioCSyncBy.noteSaved() } else AutoSyncSyncedSubtitle.end(run) // [fork] round 74: source noted
            Log.d(TAG, "restored saved timing for ${subtitle.url}: $ok")
        }
        return true
    }
}
