@file:androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)

package com.nuvio.tv.ui.screens.livetv

// [fork] Nuvio C round 129: Stream info of Live TV, in the film player's look (LIVE_INFO_129), the clock over the picture
// (LIVE_CLOCK_129) and the small line while a stream is being waited for (LIVE_HOLD_129).

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.media3.common.Format
import androidx.media3.common.MimeTypes
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.TransferListener
import androidx.media3.exoplayer.analytics.AnalyticsListener
import com.nuvio.tv.core.nuvioc.NuvioCRound129Rules
import com.nuvio.tv.ui.components.LoadingIndicator
import com.nuvio.tv.ui.screens.player.DebugStatSeverity
import com.nuvio.tv.ui.screens.player.NuvioCPanels69
import com.nuvio.tv.ui.screens.player.NuvioCStatsRow
import com.nuvio.tv.ui.screens.player.NuvioCStatsSection
import com.nuvio.tv.ui.screens.player.NuvioCStreamInfoLook121
import kotlinx.coroutines.delay
import java.util.concurrent.atomic.AtomicLong

/** Counts what one player does. Costs a few additions while it plays; the panel reads it once a second. */
internal class NuvioCLiveStats129 : AnalyticsListener, TransferListener {
    private val bytes = AtomicLong()
    @Volatile var videoDecoder = ""; private set
    @Volatile var audioDecoder = ""; private set
    @Volatile var dropped = 0; private set
    @Volatile var reconnects = 0
    @Volatile var since = 0L
    private var readBytes = 0L
    private var readAt = 0L

    fun fresh() { videoDecoder = ""; audioDecoder = ""; dropped = 0; reconnects = 0; since = 0L }

    /** Since the last call. */
    fun speed(): String {
        val b = bytes.get(); val t = android.os.SystemClock.elapsedRealtime()
        val s = if (readAt == 0L) "\u2014" else NuvioCRound129Rules.speed(b - readBytes, t - readAt)
        readBytes = b; readAt = t
        return s
    }
    fun rest() { readAt = 0L }

    override fun onTransferInitializing(source: DataSource, dataSpec: DataSpec, isNetwork: Boolean) = Unit
    override fun onTransferStart(source: DataSource, dataSpec: DataSpec, isNetwork: Boolean) = Unit
    override fun onBytesTransferred(source: DataSource, dataSpec: DataSpec, isNetwork: Boolean, bytesTransferred: Int) { bytes.addAndGet(bytesTransferred.toLong()) }
    override fun onTransferEnd(source: DataSource, dataSpec: DataSpec, isNetwork: Boolean) = Unit

    override fun onVideoDecoderInitialized(eventTime: AnalyticsListener.EventTime, decoderName: String, initializedTimestampMs: Long, initializationDurationMs: Long) { videoDecoder = decoderName }
    override fun onAudioDecoderInitialized(eventTime: AnalyticsListener.EventTime, decoderName: String, initializedTimestampMs: Long, initializationDurationMs: Long) { audioDecoder = decoderName }
    override fun onDroppedVideoFrames(eventTime: AnalyticsListener.EventTime, droppedFrames: Int, elapsedMs: Long) { dropped += droppedFrames }
}

private const val NONE = "\u2014"
private fun codec(f: Format?): String = when (f?.sampleMimeType) {
    null -> NONE
    MimeTypes.VIDEO_H264 -> "H.264"; MimeTypes.VIDEO_H265 -> "H.265"; MimeTypes.VIDEO_MPEG2 -> "MPEG-2"; MimeTypes.VIDEO_AV1 -> "AV1"
    MimeTypes.AUDIO_AC3 -> "Dolby Digital"; MimeTypes.AUDIO_E_AC3, MimeTypes.AUDIO_E_AC3_JOC -> "Dolby Digital Plus"; MimeTypes.AUDIO_AAC -> "AAC"
    MimeTypes.AUDIO_MPEG, MimeTypes.AUDIO_MPEG_L2 -> "MPEG"
    else -> f.sampleMimeType.orEmpty().substringAfter('/').uppercase()
}

/** Never the address: it holds the login. */
internal fun NuvioCLiveEngine.info129(provider: String): List<NuvioCStatsSection> {
    val s = state.value
    val v = player.videoFormat; val a = player.audioFormat
    val ahead = player.totalBufferedDuration
    fun row(label: String, value: String, bad: Boolean = false) = NuvioCStatsRow(label, value.ifBlank { NONE }, if (bad) DebugStatSeverity.WARNING else DebugStatSeverity.NORMAL)
    val on = if (stats.since > 0) ((System.currentTimeMillis() - stats.since) / 60_000L).let { m -> if (m < 1) "On for less than a minute" else if (m < 60) "On for $m min" else "On for ${m / 60} h ${m % 60} min" } else "Connecting"
    return listOf(
        NuvioCStatsSection("PLAYBACK", listOf(row("", on))),
        NuvioCStatsSection("CHANNEL", listOf(row("Provider", provider), row("Version", s.channel?.versions?.getOrNull(s.version)?.label.orEmpty().ifEmpty { "Standard" }), row("Stream", if (hls) "HLS" else "TS"))),
        NuvioCStatsSection("VIDEO", listOf(
            row("Picture", if (v != null && v.height > 0) "${v.width} \u00D7 ${v.height}" + (if (s.fps > 0f) ", ${"%.2f".format(java.util.Locale.US, s.fps).trimEnd('0').trimEnd('.')} fps" else "") else NONE),
            row("Codec", codec(v)), row("Decoder", stats.videoDecoder), row("Dropped", "${stats.dropped} frames", stats.dropped > 100)
        )),
        NuvioCStatsSection("AUDIO", listOf(row("Codec", codec(a) + when (a?.channelCount) { 1 -> ", mono"; 2 -> ", stereo"; 6 -> ", 5.1"; 8 -> ", 7.1"; else -> "" }), row("Decoder", if (a != null && stats.audioDecoder.isEmpty()) "Sent as it is" else stats.audioDecoder))),
        NuvioCStatsSection("NETWORK", listOf(row("Arriving", stats.speed()), row("Loaded", "%.1f s ahead".format(java.util.Locale.US, ahead / 1000f), s.playing && ahead < 1_000), row("Dropouts", stats.reconnects.toString(), stats.reconnects > 0)))
    )
}

@Composable
internal fun LiveInfo129(engine: NuvioCLiveEngine, provider: String, modifier: Modifier) {
    var lines by remember(engine) { mutableStateOf(engine.info129(provider)) }
    LaunchedEffect(engine, provider) { engine.stats.rest(); while (true) { lines = engine.info129(provider); delay(1_000) } }
    Box(modifier.padding(20.dp).width(NuvioCPanels69.WIDE).height(320.dp).clip(NuvioCPanels69.SHAPE).background(NuvioCPanels69.FILL).border(1.dp, NuvioCPanels69.BORDER, NuvioCPanels69.SHAPE).padding(14.dp)) {
        NuvioCStreamInfoLook121(lines, Modifier)
    }
}

/** The time, and when the sleep timer stops, on a soft dark corner. */
@Composable
internal fun LiveClock129(sleepAt: Long, modifier: Modifier) {
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) { while (true) { now = System.currentTimeMillis(); delay(60_000L - now % 60_000L + 20L) } }
    Box(modifier.size(400.dp, 150.dp).drawBehind { drawRect(Brush.radialGradient(listOf(Color(0xB8000000), Color.Transparent), center = Offset(size.width, 0f), radius = size.width * 0.8f)) }, contentAlignment = Alignment.TopEnd) {
        Column(Modifier.padding(top = 22.dp, end = 40.dp), horizontalAlignment = Alignment.End) {
            Line(nuvioCLiveClock(now), live(15, FontWeight.SemiBold, 19), Color.White)
            if (sleepAt > 0) Line("Stops at ${nuvioCLiveClock(sleepAt)}", live(11, line = 15), Color(0xFFDFE3E8))
        }
    }
}

/** One small line under the picture that is standing still. */
@Composable
internal fun LiveWait129(text: String, modifier: Modifier) = Row(
    modifier.height(36.dp).clip(RoundedCornerShape(50)).background(Color(0xF01C1D21)).padding(start = 15.dp, end = 19.dp),
    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)
) {
    LoadingIndicator(Modifier.size(16.dp))
    Line(text, live(14, FontWeight.Medium, 19), Color.White)
}
