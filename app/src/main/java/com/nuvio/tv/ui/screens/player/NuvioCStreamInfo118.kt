package com.nuvio.tv.ui.screens.player

// [fork] Nuvio C round 118 STREAM_INFO_118: the Stream info page as four blocks and the file. Everything the tiles showed,
// each fact on its own line with its name in front, so nothing is strung together, cut or scrolling. A fact that is not known
// yet keeps its line with a dash, so the panel never changes height while it is open.

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Text
import com.nuvio.tv.R
import com.nuvio.tv.ui.util.keepLtr
import java.util.Locale
import kotlin.math.roundToInt

internal val NUVIO_C_INFO_WIDTH_118 = 560.dp

internal data class NuvioCInfoBlock118(val label: Int, val main: String, val facts: List<Pair<Int, String>>)

private const val DASH = "\u2013"

/** The four blocks, always all of them and always with the same lines. Pure, for tests. */
internal fun nuvioCInfoBlocks118(
    d: StreamInfoData, visual: String?, none: String, addon: String, inside: String, embedded: String, language: (String) -> String
): List<NuvioCInfoBlock118> {
    fun known(s: String?) = s?.replace("\n", " \u00B7 ")?.trim()?.takeIf { it.isNotEmpty() } ?: DASH
    fun spoken(code: String?) = code?.takeIf { it.isNotBlank() && it != "und" }?.let(language)
    val w = d.videoWidth ?: 0; val h = d.videoHeight ?: 0
    val size = if (w <= 0 || h <= 0) null else formatResolution(w, h).substringAfterLast('(').removeSuffix(")")
    val hdr = when (visual) { null, "", "SDR" -> null; "DV" -> "Dolby Vision"; else -> visual }
    val rate = (d.videoBitrate ?: d.fileBitrate)?.takeIf { it > 0 }?.let { String.format(Locale.US, "%.1f Mbps", it / 1_000_000.0) }
    val sound = nuvioCSoundName112(d.audioCodec)
    val sub = spoken(d.subtitleLanguage) ?: d.subtitleName?.takeIf { it.isNotBlank() }
    return listOf(
        NuvioCInfoBlock118(R.string.nuvio_c_info112_picture, known(listOfNotNull(size, hdr).joinToString(" ").ifEmpty { d.videoCodec }), listOfNotNull(
            R.string.nuvio_c_info118_size to if (w > 0 && h > 0) "$w \u00D7 $h" else DASH,
            R.string.nuvio_c_info118_frames to known(d.videoFrameRate?.takeIf { it > 0f }?.let { "${it.roundToInt()} fps" }),
            R.string.nuvio_c_info118_bitrate to known(rate),
            R.string.nuvio_c_info118_codec to known(listOfNotNull(d.videoCodec, d.videoDolbyVisionInfo).filter { it.isNotBlank() }.joinToString(", "))
        )),
        NuvioCInfoBlock118(R.string.nuvio_c_info112_sound, known(listOfNotNull(sound, d.audioChannels).joinToString(" ")), listOf(
            R.string.nuvio_c_info118_language to known(spoken(d.audioLanguage)),
            R.string.nuvio_c_info118_codec to known(d.audioCodec),
            R.string.nuvio_c_info118_channels to known(d.audioChannels),
            R.string.nuvio_c_info118_rate to known(d.audioSampleRate?.takeIf { it > 0 }?.let { if (it % 1000 == 0) "${it / 1000} kHz" else String.format(Locale.US, "%.1f kHz", it / 1000.0) })
        )),
        NuvioCInfoBlock118(R.string.nuvio_c_info112_subtitles, sub ?: none, listOf(
            R.string.nuvio_c_info118_track to known(d.subtitleName),
            R.string.nuvio_c_info118_format to known(d.subtitleCodec),
            R.string.nuvio_c_info118_from to known(d.subtitleSource?.let { if (it == embedded) inside else addon })
        )),
        NuvioCInfoBlock118(R.string.nuvio_c_info112_source, known(d.addonName?.takeIf { it.isNotBlank() } ?: d.streamName), listOf(
            R.string.nuvio_c_info118_release to known(d.streamName),
            R.string.nuvio_c_info118_player to known(listOfNotNull(d.playerEngine, d.serverPlayback).filter { it.isNotBlank() }.joinToString(", ")),
            R.string.nuvio_c_info118_filesize to known(d.fileSize?.takeIf { it > 0 }?.let { NuvioCOsdBadges.sizeLabel(it) })
        ))
    )
}

@Composable
internal fun NuvioCInfoBlocks118(blocks: List<NuvioCInfoBlock118>, filename: String?) {
    blocks.chunked(2).forEach { pair ->
        Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(9.dp)) {
            pair.forEach { Block(it, Modifier.weight(1f).fillMaxHeight()) }
        }
    }
    Column(Modifier.fillMaxWidth().background(NuvioCPanels70.TILE, NuvioCPanels70.TILE_SHAPE).padding(horizontal = 18.dp, vertical = 12.dp)) {
        Text(stringResource(R.string.nuvio_c_info112_file), fontSize = 13.5.sp, lineHeight = 18.sp, color = Color.White.copy(alpha = 0.62f), maxLines = 1)
        // a zero-width space after every dot lets a long name break between its parts instead of inside a word
        Text((filename?.takeIf { it.isNotBlank() }?.replace(".", ".\u200B") ?: DASH).keepLtr(), fontSize = 14.5.sp, lineHeight = 20.sp, color = Color.White.copy(alpha = 0.92f), minLines = 2, maxLines = 2, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun Block(b: NuvioCInfoBlock118, modifier: Modifier) = Column(
    modifier.background(NuvioCPanels70.TILE, NuvioCPanels70.TILE_SHAPE).padding(horizontal = 18.dp, vertical = 12.dp)
) {
    Text(stringResource(b.label), fontSize = 13.5.sp, lineHeight = 18.sp, color = Color.White.copy(alpha = 0.62f), maxLines = 1)
    Text(b.main.keepLtr(), Modifier.padding(bottom = 5.dp), fontSize = 20.sp, lineHeight = 26.sp, fontWeight = FontWeight.SemiBold, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
    b.facts.forEach { (name, value) ->
        Row(Modifier.fillMaxWidth().height(21.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(name), Modifier.width(92.dp), fontSize = 14.sp, lineHeight = 19.sp, color = Color.White.copy(alpha = 0.62f), maxLines = 1)
            Text(value.keepLtr(), Modifier.weight(1f), fontSize = 14.5.sp, lineHeight = 19.sp, color = Color.White.copy(alpha = if (value == DASH) 0.45f else 0.92f), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}
