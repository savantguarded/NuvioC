package com.nuvio.tv.ui.screens.player

// [fork] Nuvio C round 119 STREAM_INFO_119: the Stream info page as five rows: name, one large value, the rest small at the
// right, and the file's name under them. Every fact stands there once, and a row keeps its place with a dash until its fact is
// known, so nothing moves while the panel is open. A line too long for its place slides by itself.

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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Text
import com.nuvio.tv.R
import com.nuvio.tv.core.nuvioc.NuvioCRound119Rules
import com.nuvio.tv.ui.util.keepLtr
import java.util.Locale
import kotlin.math.roundToInt

internal val NUVIO_C_INFO_WIDTH_119 = 430.dp
/** The panel's foot stands this far above the screen's, over a two-line subtitle. */
internal val NUVIO_C_INFO_FOOT_119 = 124.dp

internal data class NuvioCInfoRow119(val label: Int, val main: String, val rest: String)

private const val DASH = "\u2013"
private val EXTRA_SUB = Regex("\\b(SDH|CC|Forced|Signs)\\b", RegexOption.IGNORE_CASE)

/** Always the same five rows. Pure, for tests. [untouched]: the sound goes out as it is in the file. */
internal fun nuvioCInfoRows119(
    d: StreamInfoData, visual: String?, untouched: Boolean, off: String, addon: String, inside: String, embedded: String, passthrough: String, language: (String) -> String
): List<NuvioCInfoRow119> {
    fun line(vararg parts: String?) = parts.mapNotNull { p -> p?.replace("\n", " \u00B7 ")?.trim()?.takeIf { it.isNotEmpty() } }.distinct().joinToString(" \u00B7 ")
    fun spoken(code: String?) = code?.takeIf { it.isNotBlank() && it != "und" }?.let(language)
    val w = d.videoWidth ?: 0; val h = d.videoHeight ?: 0
    val size = if (w <= 0 || h <= 0) null else formatResolution(w, h).substringAfterLast('(').removeSuffix(")")
    val hdr = when (visual) { null, "", "SDR" -> null; "DV" -> "Dolby Vision"; else -> visual }
    val rate = (d.videoBitrate ?: d.fileBitrate)?.takeIf { it > 0 }?.let { String.format(Locale.US, "%.1f Mbps", it / 1_000_000.0) }
    val picture = listOfNotNull(size, hdr).joinToString(" ")
    val sound = nuvioCSoundName112(d.audioCodec)
    val khz = d.audioSampleRate?.takeIf { it > 0 }?.let { if (it % 1000 == 0) "${it / 1000} kHz" else String.format(Locale.US, "%.1f kHz", it / 1000.0) }
    val spokenSub = spoken(d.subtitleLanguage)
    val sub = spokenSub?.let { s -> d.subtitleName?.let { EXTRA_SUB.find(it)?.value }?.let { "$s ${if (it.length <= 3) it.uppercase() else it.lowercase()}" } ?: s } ?: d.subtitleName?.takeIf { it.isNotBlank() }
    val release = NuvioCRound119Rules.release(d.filename)
    val from = d.addonName?.trim()?.takeIf { n -> n.count { it.isLetter() } >= 2 }
    val bytes = d.fileSize?.takeIf { it > 0 }?.let { NuvioCOsdBadges.sizeLabel(it) }
    val name = d.streamName?.lineSequence()?.firstOrNull { l -> l.count { it.isLetter() } >= 3 && "bps" !in l }?.trim()
    return listOf(
        NuvioCInfoRow119(R.string.nuvio_c_info112_picture, picture.ifEmpty { d.videoCodec?.takeIf { it.isNotBlank() } ?: DASH }, line(d.videoFrameRate?.takeIf { it > 0f }?.let { "${it.roundToInt()} fps" }, rate, d.videoCodec?.takeIf { picture.isNotEmpty() })),
        NuvioCInfoRow119(R.string.nuvio_c_info112_sound, listOfNotNull(sound, d.audioChannels).joinToString(" ").ifEmpty { DASH }, line(spoken(d.audioLanguage), if (untouched) passthrough else khz)),
        NuvioCInfoRow119(R.string.nuvio_c_info112_subtitles, sub ?: off, if (sub == null) "" else line(d.subtitleCodec, d.subtitleSource?.let { if (it == embedded) inside else addon })),
        NuvioCInfoRow119(R.string.nuvio_c_info112_source, release?.words ?: name ?: from ?: DASH, line(release?.group, bytes)),
        NuvioCInfoRow119(R.string.nuvio_c_info118_player, d.playerEngine?.takeIf { it.isNotBlank() } ?: DASH, line(d.videoDolbyVisionInfo, d.serverPlayback, from.takeIf { release != null || name != null }))
    )
}

/** Slides when it is cut, after a moment to read its beginning. */
private val SLIDE = Modifier.basicMarquee(iterations = Int.MAX_VALUE, initialDelayMillis = 2_000, repeatDelayMillis = 2_500, velocity = 24.dp)
private val HAIR = Color.White.copy(alpha = 0.10f)

@Composable
internal fun NuvioCInfoRows119(rows: List<NuvioCInfoRow119>, filename: String?) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 4.dp)) {
        rows.forEach { r ->
            Box(Modifier.fillMaxWidth().height(1.dp).background(HAIR))
            Row(Modifier.fillMaxWidth().height(42.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(stringResource(r.label), Modifier.width(76.dp), fontSize = 14.sp, lineHeight = 19.sp, color = Color.White.copy(alpha = 0.66f), maxLines = 1)
                Text(r.main.keepLtr(), Modifier.weight(1f).then(SLIDE), fontSize = 18.5.sp, lineHeight = 24.sp, fontWeight = FontWeight.SemiBold, color = Color.White.copy(alpha = if (r.main == DASH) 0.45f else 1f), maxLines = 1, softWrap = false)
                if (r.rest.isNotEmpty()) Text(r.rest.keepLtr(), Modifier.widthIn(max = 220.dp).then(SLIDE), fontSize = 14.sp, lineHeight = 19.sp, color = Color.White.copy(alpha = 0.84f), maxLines = 1, softWrap = false, textAlign = TextAlign.End)
            }
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(HAIR))
        Text((filename?.takeIf { it.isNotBlank() } ?: DASH).keepLtr(), Modifier.fillMaxWidth().padding(top = 11.dp).then(SLIDE), fontSize = 13.sp, lineHeight = 18.sp, color = Color.White.copy(alpha = 0.74f), maxLines = 1, softWrap = false)
    }
}
