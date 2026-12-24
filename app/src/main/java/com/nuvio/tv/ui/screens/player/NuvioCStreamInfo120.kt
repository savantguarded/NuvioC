package com.nuvio.tv.ui.screens.player

// [fork] Nuvio C round 120 STREAM_INFO_120: Stream info as eight low rows, one idea each, the value right beside its name, and the
// file's name under them. The add-on's row is the add-on's name only. A row keeps its place with a dash until its fact is known.

import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Text
import com.nuvio.tv.R
import com.nuvio.tv.core.nuvioc.NuvioCRound119Rules
import com.nuvio.tv.ui.util.keepLtr
import java.util.Locale
import kotlin.math.roundToInt

internal val NUVIO_C_INFO_WIDTH_120 = 320.dp

internal data class NuvioCInfoRow120(val label: Int, val value: String)

private const val DASH = "\u2013"
private val EXTRA_SUB = Regex("\\b(SDH|CC|Forced|Signs)\\b", RegexOption.IGNORE_CASE)

/** Always the same eight rows. Pure, for tests. [untouched]: the sound goes out as it is in the file. */
internal fun nuvioCInfoRows120(
    d: StreamInfoData, visual: String?, untouched: Boolean, off: String, inside: String, embedded: String, passthrough: String, decoded: String, language: (String) -> String
): List<NuvioCInfoRow120> {
    fun line(vararg parts: String?) = parts.mapNotNull { p -> p?.replace("\n", " \u00B7 ")?.trim()?.takeIf { it.isNotEmpty() } }.distinct().joinToString(" \u00B7 ").ifEmpty { DASH }
    fun spoken(code: String?) = code?.takeIf { it.isNotBlank() && it != "und" }?.let(language)
    val w = d.videoWidth ?: 0; val h = d.videoHeight ?: 0
    val size = if (w <= 0 || h <= 0) null else formatResolution(w, h).substringAfterLast('(').removeSuffix(")")
    val hdr = when (visual) { null, "", "SDR" -> null; "DV" -> "Dolby Vision"; else -> visual }
    val rate = (d.videoBitrate ?: d.fileBitrate)?.takeIf { it > 0 }?.let { String.format(Locale.US, "%.1f Mbps", it / 1_000_000.0) }
    val khz = d.audioSampleRate?.takeIf { it > 0 }?.let { if (it % 1000 == 0) "${it / 1000} kHz" else String.format(Locale.US, "%.1f kHz", it / 1000.0) }
    val sub = spoken(d.subtitleLanguage)?.let { s -> d.subtitleName?.let { EXTRA_SUB.find(it)?.value }?.let { "$s ${if (it.length <= 3) it.uppercase() else it.lowercase()}" } ?: s } ?: d.subtitleName?.takeIf { it.isNotBlank() }
    val release = NuvioCRound119Rules.release(d.filename)
    return listOf(
        NuvioCInfoRow120(R.string.nuvio_c_info112_picture, line(listOfNotNull(size, hdr).joinToString(" "), d.videoFrameRate?.takeIf { it > 0f }?.let { "${it.roundToInt()} fps" })),
        NuvioCInfoRow120(R.string.nuvio_c_info120_video, line(d.videoCodec, rate, d.videoDolbyVisionInfo)),
        NuvioCInfoRow120(R.string.nuvio_c_info112_sound, line(listOfNotNull(nuvioCSoundName112(d.audioCodec), d.audioChannels).joinToString(" "), spoken(d.audioLanguage))),
        NuvioCInfoRow120(R.string.nuvio_c_info120_output, if (untouched) passthrough else if (d.audioCodec.isNullOrBlank()) DASH else line(decoded, khz)),
        NuvioCInfoRow120(R.string.nuvio_c_info112_subtitles, if (sub == null) off else line(sub, d.subtitleCodec, inside.takeIf { d.subtitleSource == embedded })),
        NuvioCInfoRow120(R.string.nuvio_c_info118_release, line(release?.words, release?.group, d.fileSize?.takeIf { it > 0 }?.let { NuvioCOsdBadges.sizeLabel(it) })),
        NuvioCInfoRow120(R.string.nuvio_c_info118_addon, line(d.addonName)),
        NuvioCInfoRow120(R.string.nuvio_c_info118_player, line(d.playerEngine, d.serverPlayback))
    )
}

/** Slides when it is cut, after a moment to read its beginning. */
private val SLIDE = Modifier.basicMarquee(iterations = Int.MAX_VALUE, initialDelayMillis = 2_000, repeatDelayMillis = 2_500, velocity = 24.dp)
private val HAIR = Color.White.copy(alpha = 0.10f)

@Composable
internal fun NuvioCInfoRows120(rows: List<NuvioCInfoRow120>, filename: String?) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 4.dp)) {
        rows.forEach { r ->
            Box(Modifier.fillMaxWidth().height(1.dp).background(HAIR))
            Row(Modifier.fillMaxWidth().height(29.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(r.label), Modifier.width(LABEL), fontSize = 11.5.sp, lineHeight = 16.sp, color = Color.White.copy(alpha = 0.62f), maxLines = 1, softWrap = false)
                Text(r.value.keepLtr(), Modifier.weight(1f).then(SLIDE), fontSize = 13.sp, lineHeight = 18.sp, fontWeight = FontWeight.Medium, color = Color.White.copy(alpha = if (r.value == DASH) 0.45f else 0.96f), maxLines = 1, softWrap = false)
            }
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(HAIR))
        Text((filename?.takeIf { it.isNotBlank() } ?: DASH).keepLtr(), Modifier.fillMaxWidth().padding(top = 8.dp).then(SLIDE), fontSize = 11.5.sp, lineHeight = 16.sp, color = Color.White.copy(alpha = 0.70f), maxLines = 1, softWrap = false)
    }
}

/** Room for "Subtitles", the longest of the names. */
private val LABEL = 56.dp
