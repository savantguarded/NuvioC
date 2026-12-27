@file:androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)

package com.nuvio.tv.ui.screens.livetv

// [fork] Nuvio C round 111 LIVE_TV_111: a small player for live channels, one per picture. It closes the old connection before
// opening the next, waits out providers that count streams slowly, and moves on by itself when a channel drops.

import android.content.Context
import android.util.Log
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.Format
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.Tracks
import androidx.media3.datasource.HttpDataSource
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.mediacodec.MediaCodecSelector
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.exoplayer.upstream.DefaultLoadErrorHandlingPolicy
import androidx.media3.exoplayer.video.VideoFrameMetadataListener
import androidx.media3.extractor.DefaultExtractorsFactory
import androidx.media3.extractor.ts.DefaultTsPayloadReaderFactory
import com.nuvio.tv.core.nuvioc.live.LiveChannel
import com.nuvio.tv.core.nuvioc.live.LiveFail
import com.nuvio.tv.core.nuvioc.live.LiveFailure
import com.nuvio.tv.core.nuvioc.live.LiveTry
import com.nuvio.tv.core.nuvioc.live.NuvioCLiveRules
import com.nuvio.tv.data.nuvioc.live.NuvioCLiveNet
import com.nuvio.tv.data.nuvioc.live.NuvioCLivePrefs
import com.nuvio.tv.data.nuvioc.live.NuvioCLiveRepo
import com.nuvio.tv.ui.screens.player.AudioDelayMediaSource
import com.nuvio.tv.ui.screens.player.NuvioCPassthrough
import com.nuvio.tv.ui.screens.settings.MemoryBudget
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/** [dropped] = it was playing and is being brought back; [version] = the place in the channel's own list of versions. */
data class NuvioCLiveState(
    val channel: LiveChannel? = null, val version: Int = 0, val playing: Boolean = false, val dropped: Boolean = false, val fail: LiveFail? = null,
    val height: Int = 0, val ratio: Float = 0f, val fps: Float = 0f,
    /** Round 116: with [fail], the server's or player's code in words, and how many tries it took. */
    val code: String = "", val tried: Int = 0,
    /** Round 129: it plays, but nothing has arrived for a moment: the picture stands still. */
    val stalled: Boolean = false
)

data class NuvioCLiveTrack(val label: String, val detail: String, val on: Boolean, internal val group: Tracks.Group, internal val index: Int)

class NuvioCLiveEngine(private val context: Context, private val repo: NuvioCLiveRepo, private val scope: CoroutineScope, private val pane: Boolean) {
    private val _state = MutableStateFlow(NuvioCLiveState())
    val state: StateFlow<NuvioCLiveState> = _state.asStateFlow()
    @Volatile var soundDelayMs: Int = 0
        private set

    private var tries: List<NuvioCLiveRules.Try> = emptyList()
    private var at = 0
    private var flipped = false
    private var limitWaited = false
    private val seen = ArrayList<LiveTry>() // round 116: every reason since it last played, so the most telling one is shown, not the last
    private var goodSince = 0L
    private var job: Job? = null
    private var watch: Job? = null
    private val frames = ArrayList<Long>(48)
    private var released = false

    internal val stats = NuvioCLiveStats129()
    /** Round 129: the kind of stream being read, for Stream info. */
    var hls = false
        private set
    /** Round 129 LIVE_HOLD_129: tells the view to keep its last picture (or not) before the stream under it goes. */
    var onHold: ((Boolean) -> Unit)? = null
    private val http = OkHttpDataSource.Factory(NuvioCLiveNet.client(context)).setTransferListener(stats)

    val player: ExoPlayer = run {
        val lowRam = MemoryBudget.isLowRamTier
        val big = NuvioCLivePrefs.config.value.bigBuffer && !pane
        val bytes = when { pane -> if (lowRam) 12 else 20; lowRam -> if (big) 48 else 32; else -> if (big) 96 else 48 } * 1024 * 1024
        val control = DefaultLoadControl.Builder()
            .setBufferDurationsMs(if (big) 40_000 else 15_000, if (big) 90_000 else 30_000, if (big) 3_000 else 1_000, if (big) 5_000 else 2_000)
            .setTargetBufferBytes(bytes).setPrioritizeTimeOverSizeThresholds(false).setBackBuffer(0, false).build()
        val renderers = DefaultRenderersFactory(context).setEnableDecoderFallback(true)
            .setExtensionRendererMode(DefaultRenderersFactory.EXTENSION_RENDERER_MODE_ON)
            .setMediaCodecSelector(NuvioCPassthrough.codecSelector(context, MediaCodecSelector.DEFAULT))
        ExoPlayer.Builder(context, renderers).setLoadControl(control).setReleaseTimeoutMs(1_500).build().apply {
            setAudioAttributes(AudioAttributes.Builder().setUsage(C.USAGE_MEDIA).setContentType(C.AUDIO_CONTENT_TYPE_MOVIE).build(), !pane)
            setHandleAudioBecomingNoisy(!pane)
            trackSelectionParameters = trackSelectionParameters.buildUpon()
                .apply { if (pane) setMaxVideoSize(1280, 720) }
                .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true).build()
        }
    }

    private val listener = object : Player.Listener {
        override fun onPlayerError(error: PlaybackException) = failed(error)
        override fun onPlaybackStateChanged(state: Int) { if (state == Player.STATE_ENDED) next(LiveFail.ENDED) }
        override fun onRenderedFirstFrame() = started()
        override fun onIsPlayingChanged(isPlaying: Boolean) { if (isPlaying && player.videoFormat == null) started() } // radio
        override fun onVideoSizeChanged(size: androidx.media3.common.VideoSize) {
            if (size.height > 0) _state.value = _state.value.copy(height = size.height, ratio = size.width * size.pixelWidthHeightRatio / size.height)
        }
    }

    init {
        player.addListener(listener)
        player.addAnalyticsListener(stats)
        watch = scope.launch {
            var stuck = 0; var last = -1L
            while (isActive) {
                delay(1_000)
                val pos = player.currentPosition
                val waiting = player.playWhenReady && (player.playbackState == Player.STATE_BUFFERING || (player.playbackState == Player.STATE_READY && pos == last))
                stuck = if (waiting) stuck + 1 else 0
                last = pos
                val still = com.nuvio.tv.NuvioCFeatures.LIVE_HOLD_129 && stuck >= 2 && _state.value.playing
                if (still != _state.value.stalled) _state.value = _state.value.copy(stalled = still)
                if (stuck >= 12) { stuck = 0; next(LiveFail.SLOW) }
                if (goodSince > 0 && System.currentTimeMillis() - goodSince > 20_000 && at > 0) replan() // steady again: a later drop starts from what works
            }
        }
    }

    private fun replan() {
        val s = _state.value; val ch = s.channel ?: return
        val p = NuvioCLivePrefs.providers.value.firstOrNull { it.id == ch.pid }
        tries = NuvioCLiveRules.tries(s.version, ch.versions.size, !p?.backup.isNullOrBlank(), p?.kind == com.nuvio.tv.core.nuvioc.live.LiveKind.XTREAM && p.format == "auto")
        at = 0; flipped = false; limitWaited = false
    }

    /** Puts [channel] on, in [version] or the best one for the chosen quality. */
    fun tune(channel: LiveChannel, version: Int? = null) {
        if (released) return
        val prefer = NuvioCLivePrefs.config.value.prefer.let { if (pane && it == NuvioCLiveRules.Prefer.BEST) NuvioCLiveRules.Prefer.UP_TO_1080 else it }
        val v = version ?: NuvioCLivePrefs.note(context, "version", channel.key).let { l -> channel.versions.indexOfFirst { it.label == l && l.isNotEmpty() } }.takeIf { it >= 0 && !pane }
            ?: channel.versions.indexOf(NuvioCLiveRules.order(channel.versions, prefer).first())
        _state.value = NuvioCLiveState(channel, v)
        soundDelayMs = NuvioCLivePrefs.note(context, "delay", channel.key).toIntOrNull() ?: 0
        goodSince = 0
        seen.clear()
        stats.fresh()
        replan()
        open()
    }

    fun retry() { _state.value.channel?.let { tune(it, _state.value.version) } }

    private fun open(wait: Long = 0) {
        job?.cancel()
        // round 129: a stream being brought back keeps its last picture: the view holds it, and the decoder stays with its surface
        val hold = com.nuvio.tv.NuvioCFeatures.LIVE_HOLD_129 && _state.value.dropped
        onHold?.invoke(hold)
        player.setForegroundMode(hold)
        player.stop(); player.clearMediaItems() // the old connection goes first: many providers allow only one
        synchronized(frames) { frames.clear() }
        val t = tries.getOrNull(at) ?: return
        val ch = _state.value.channel ?: return
        _state.value = _state.value.copy(version = t.version, playing = false, stalled = false, fail = null, fps = 0f)
        job = scope.launch {
            delay(maxOf(wait, t.waitMs))
            val link = try { repo.link(ch, ch.versions[t.version], t.backup, t.hls, flipped) } catch (e: CancellationException) { throw e
            } catch (e: LiveFailure) { return@launch next(e.why) } catch (_: Exception) { return@launch next(LiveFail.NETWORK) }
            if (link == null) return@launch next(LiveFail.NETWORK)
            val (url, headers, hls) = link
            this@NuvioCLiveEngine.hls = hls
            http.setDefaultRequestProperties(headers.filterKeys { !it.equals("User-Agent", true) }).setUserAgent(headers["User-Agent"])
            val item = MediaItem.Builder().setUri(url).apply { if (hls) setMimeType(MimeTypes.APPLICATION_M3U8) else if (".mpd" in url.lowercase()) setMimeType(MimeTypes.APPLICATION_MPD) }.build()
            val source = try {
                DefaultMediaSourceFactory(http, DefaultExtractorsFactory().setTsExtractorFlags(DefaultTsPayloadReaderFactory.FLAG_ALLOW_NON_IDR_KEYFRAMES))
                    .setLoadErrorHandlingPolicy(DefaultLoadErrorHandlingPolicy(1)).createMediaSource(item)
            } catch (_: Exception) { return@launch next(LiveFail.FORMAT) }
            player.setVideoFrameMetadataListener(if (pane) VideoFrameMetadataListener { _, _, _, _ -> } else VideoFrameMetadataListener { us, _, f, _ -> frame(us, f) })
            player.setMediaSource(AudioDelayMediaSource(source) { -soundDelayMs * 1000L })
            player.prepare()
            player.play()
        }
    }

    /** On the player's thread: works out the frame rate from the first two seconds, since live streams rarely say. */
    private fun frame(us: Long, format: Format) {
        val times = synchronized(frames) { if (frames.size >= 48) return; frames.add(us); if (frames.size < 48) return; frames.toList() }
        val fps = format.frameRate.takeIf { it > 0f } ?: NuvioCLiveRules.frameRate(times) ?: return
        scope.launch { _state.value = _state.value.copy(fps = fps) }
    }

    private fun started() {
        if (goodSince == 0L) goodSince = System.currentTimeMillis()
        if (stats.since == 0L) stats.since = System.currentTimeMillis()
        seen.clear()
        _state.value = _state.value.copy(playing = true, dropped = false, fail = null)
    }

    private fun failed(e: PlaybackException) {
        val code = generateSequence(e as Throwable?) { it.cause }.filterIsInstance<HttpDataSource.InvalidResponseCodeException>().firstOrNull()?.responseCode
        Log.w("NuvioCLive", "stream error ${e.errorCodeName} http=${code ?: "-"}") // no address: it holds the login
        when {
            code != null -> next(NuvioCLiveRules.fail(code), "error $code")
            e.errorCode == PlaybackException.ERROR_CODE_BEHIND_LIVE_WINDOW -> { player.seekToDefaultPosition(); player.prepare() }
            // a playlist where a plain stream was expected, or the other way round: read it as the other kind, once
            e.errorCode in 3000..3999 && !flipped -> { flipped = true; open() }
            e.errorCode in 3000..3999 -> next(LiveFail.JUNK, "code ${e.errorCode}")
            e.errorCode in 4000..4999 -> next(LiveFail.FORMAT, "code ${e.errorCode}")
            else -> next(LiveFail.NETWORK, "code ${e.errorCode}")
        }
    }

    private fun online(): Boolean = runCatching {
        (context.getSystemService(Context.CONNECTIVITY_SERVICE) as android.net.ConnectivityManager).activeNetwork != null
    }.getOrDefault(true)

    private fun next(why: LiveFail, code: String = "") {
        if (released || _state.value.channel == null || _state.value.fail != null) return
        tries.getOrNull(at).let { t -> seen += LiveTry(why, code, side = t != null && (t.backup || t.hls)) }
        val was = _state.value
        if (was.playing) { _state.value = was.copy(playing = false, dropped = true, stalled = false); goodSince = 0; stats.reconnects++ }
        if ((why == LiveFail.LIMIT || why == LiveFail.REFUSED) && !limitWaited) { limitWaited = true; return open(wait = 1_800) } // the channel just left may still be counted
        val end = why == LiveFail.LOGIN || why == LiveFail.EXPIRED || ((why == LiveFail.LIMIT || why == LiveFail.REFUSED) && was.channel?.versions?.size == 1) || (pane && why == LiveFail.FORMAT)
        at++
        if (why == LiveFail.FORMAT || why == LiveFail.LIMIT || why == LiveFail.REFUSED) while (at < tries.size && tries[at].version == was.version && !tries[at].hls) at++ // asking again for the same one changes nothing
        if (end || at >= tries.size) {
            job?.cancel(); onHold?.invoke(false); player.setForegroundMode(false); player.stop(); player.clearMediaItems()
            val top = NuvioCLiveRules.telling(seen) ?: LiveTry(why, code)
            _state.value = _state.value.copy(playing = false, dropped = false, fail = if (online()) top.fail else LiveFail.OFFLINE, code = if (online()) top.code else "", tried = seen.size)
        } else open()
    }

    // ---- while it plays ----

    /** Off also stops decoding it, so a soundbar getting Dolby untouched goes quiet too. */
    fun sound(on: Boolean) {
        player.volume = if (on) 1f else 0f
        player.trackSelectionParameters = player.trackSelectionParameters.buildUpon().setTrackTypeDisabled(C.TRACK_TYPE_AUDIO, !on).build()
    }

    fun setDelay(ms: Int) {
        soundDelayMs = ms
        _state.value.channel?.let { NuvioCLivePrefs.setNote(context, "delay", it.key, if (ms == 0) "" else ms.toString()) }
    }

    fun tracks(type: Int): List<NuvioCLiveTrack> = player.currentTracks.groups.filter { it.type == type }.flatMap { g ->
        (0 until g.length).filter { g.isTrackSupported(it) }.map { i ->
            val f = g.getTrackFormat(i)
            val lang = f.language?.let { l -> java.util.Locale.forLanguageTag(l).getDisplayLanguage(java.util.Locale.ENGLISH).takeIf { it.isNotBlank() && !it.equals("und", true) } }
            NuvioCLiveTrack(f.label ?: lang ?: "", kind(f), g.isTrackSelected(i), g, i)
        }
    }.mapIndexed { n, t -> if (t.label.isEmpty()) t.copy(label = "Track ${n + 1}") else t }

    private fun kind(f: Format): String {
        val name = when (f.sampleMimeType) {
            MimeTypes.AUDIO_AC3 -> "Dolby Digital"; MimeTypes.AUDIO_E_AC3, MimeTypes.AUDIO_E_AC3_JOC -> "Dolby Digital Plus"; MimeTypes.AUDIO_AAC -> "AAC"
            MimeTypes.AUDIO_MPEG, MimeTypes.AUDIO_MPEG_L2 -> "MPEG"; MimeTypes.APPLICATION_CEA608, MimeTypes.APPLICATION_CEA708 -> "Closed captions"; else -> ""
        }
        val ch = when (f.channelCount) { 1 -> "Mono"; 2 -> "Stereo"; 6 -> "5.1"; 8 -> "7.1"; else -> "" }
        return listOf(name, ch).filter { it.isNotEmpty() }.joinToString(" ")
    }

    /** Null = off. */
    fun pick(type: Int, t: NuvioCLiveTrack?) {
        player.trackSelectionParameters = player.trackSelectionParameters.buildUpon().clearOverridesOfType(type).setTrackTypeDisabled(type, t == null)
            .apply { if (t != null) setOverrideForType(TrackSelectionOverride(t.group.mediaTrackGroup, t.index)) }.build()
    }

    fun stop() { job?.cancel(); onHold?.invoke(false); player.setForegroundMode(false); player.stop(); player.clearMediaItems(); _state.value = NuvioCLiveState() }

    fun release() {
        if (released) return
        released = true
        onHold = null
        job?.cancel(); watch?.cancel()
        player.removeListener(listener)
        player.release()
    }
}
