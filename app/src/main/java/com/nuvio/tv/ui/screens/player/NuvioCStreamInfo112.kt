package com.nuvio.tv.ui.screens.player

// [fork] Nuvio C round 112 STREAM_INFO_112 / HUD_LOOK_112. "Simple": what official's stream info page shows, said in five
// rows on a Modern panel. "Stats for nerds": the lines of the stats panel, unchanged, in a calmer layout.

import android.content.Context
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.content.edit
import androidx.tv.material3.Border
import androidx.tv.material3.Button
import androidx.tv.material3.ButtonDefaults
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.nuvio.tv.NuvioCFeatures
import com.nuvio.tv.R
import com.nuvio.tv.ui.components.NuvioCSidebarStyle
import com.nuvio.tv.ui.screens.detail.requestFocusAfterFrames
import com.nuvio.tv.ui.theme.NuvioTheme
import com.nuvio.tv.ui.util.keepLtr
import com.nuvio.tv.ui.util.languageCodeToName
import kotlinx.coroutines.delay
import java.util.Locale
import kotlin.math.roundToInt

/** Whether the plain page is open. One player at a time, so one flag. */
internal object NuvioCSimpleInfo112 {
    var open by mutableStateOf(false)
    const val KEY = "info_nerds"
    private fun prefs(c: Context) = c.applicationContext.getSharedPreferences(NuvioCSidebarStyle.PREFS, Context.MODE_PRIVATE)
    /** The setting "Info button opens": true = Stats for nerds. Per profile, travels with it. */
    fun nerdsFirst(c: Context): Boolean = prefs(c).getBoolean(KEY, false)
    fun setNerdsFirst(c: Context, on: Boolean) = prefs(c).edit { putBoolean(KEY, on) }
}

/** The Info button of the Modern player: closes the stats when they are up, else opens what the setting says. */
internal fun PlayerViewModel.nuvioCInfoPressed112(context: Context, state: PlayerUiState) {
    val statsUp = state.playerStatsHudEnabled && state.playerStatsHudButtonAvailable
    if (!NuvioCFeatures.STREAM_INFO_112 || statsUp || NuvioCSimpleInfo112.nerdsFirst(context)) nuvioCToggleHud(state)
    else NuvioCSimpleInfo112.open = true
}

internal data class NuvioCSimpleRow112(val label: Int, val main: String, val detail: String)

/** Official's fields in plain words; a row with nothing known is left out. Pure, for tests. [visual] = the picture badge's tag. */
internal fun nuvioCSimpleInfo112(d: StreamInfoData, visual: String?, playedWith: (String) -> String, fromAddon: String?, language: (String) -> String): List<NuvioCSimpleRow112> {
    fun line(vararg parts: String?) = parts.filter { !it.isNullOrBlank() }.joinToString(" \u00B7 ")
    val w = d.videoWidth; val h = d.videoHeight
    val size = if (w == null || h == null || w <= 0 || h <= 0) null else formatResolution(w, h).substringAfterLast('(').removeSuffix(")")
    val hdr = when (visual) { null, "", "SDR" -> null; "DV" -> "Dolby Vision"; else -> visual }
    val rate = (d.videoBitrate ?: d.fileBitrate)?.takeIf { it > 0 }?.let { String.format(Locale.US, "%.1f Mbps", it / 1_000_000.0) }
    val picture = listOfNotNull(size, hdr).joinToString(" ").ifEmpty { d.videoCodec.orEmpty() }
    val sound = nuvioCSoundName112(d.audioCodec)
    val rows = ArrayList<NuvioCSimpleRow112>()
    if (picture.isNotEmpty()) rows += NuvioCSimpleRow112(R.string.nuvio_c_info112_picture, picture, line(
        if (w != null && h != null && w > 0 && h > 0) "$w \u00D7 $h" else null, d.videoFrameRate?.takeIf { it > 0f }?.let { "${it.roundToInt()} fps" }, rate, d.videoCodec?.takeIf { it != picture }, d.videoDolbyVisionInfo
    ))
    val mainSound = listOfNotNull(sound, d.audioChannels).joinToString(" ")
    if (mainSound.isNotEmpty()) rows += NuvioCSimpleRow112(R.string.nuvio_c_info112_sound, mainSound, line(
        d.audioLanguage?.takeIf { it.isNotBlank() && it != "und" }?.let(language), d.audioCodec?.takeIf { it != sound }, d.audioSampleRate?.takeIf { it > 0 }?.let { if (it % 1000 == 0) "${it / 1000} kHz" else String.format(Locale.US, "%.1f kHz", it / 1000.0) }
    ))
    val sub = d.subtitleLanguage?.takeIf { it.isNotBlank() && it != "und" }?.let(language) ?: d.subtitleName
    if (!sub.isNullOrBlank()) rows += NuvioCSimpleRow112(R.string.nuvio_c_info112_subtitles, sub, line(d.subtitleName?.takeIf { it != sub && it != d.subtitleLanguage }, d.subtitleCodec, fromAddon))
    val bytes = d.fileSize?.takeIf { it > 0 }?.let { NuvioCOsdBadges.sizeLabel(it) }
    if (bytes != null || !d.filename.isNullOrBlank()) rows += NuvioCSimpleRow112(R.string.nuvio_c_info112_file, bytes ?: d.filename.orEmpty(), if (bytes != null) d.filename.orEmpty() else "")
    val source = d.addonName?.takeIf { it.isNotBlank() } ?: d.streamName?.replace("\n", " \u00B7 ")
    if (!source.isNullOrBlank()) rows += NuvioCSimpleRow112(R.string.nuvio_c_info112_source, source, line(d.streamName?.replace("\n", " \u00B7 ")?.takeIf { it != source }, d.playerEngine?.let(playedWith), d.serverPlayback))
    return rows
}

/** The name people know a sound format by. */
internal fun nuvioCSoundName112(codec: String?): String? {
    val c = codec?.trim()?.takeIf { it.isNotEmpty() } ?: return null
    val l = c.lowercase(Locale.US)
    return when {
        "atmos" in l || "joc" in l -> "Dolby Atmos"
        "truehd" in l -> "Dolby TrueHD"
        "e-ac-3" in l || "e-ac3" in l || "eac3" in l || "dd+" in l || "ddp" in l || "digital plus" in l -> "Dolby Digital Plus"
        "ac-3" in l || "ac3" in l -> "Dolby Digital"
        "dts:x" in l || "dts-x" in l -> "DTS:X"
        "dts-hd" in l || "dts hd" in l -> "DTS-HD"
        else -> c
    }
}

/** The plain page: its own window over the picture, in the frame and place of the other Modern panels. */
@Composable
internal fun NuvioCSimpleInfoPanel112(viewModel: PlayerViewModel, hdrDim: Boolean, onNerds: () -> Unit, onClosed: () -> Unit) {
    if (!NuvioCSimpleInfo112.open) return
    var data by remember { mutableStateOf<StreamInfoData?>(null) }
    var visual by remember { mutableStateOf<String?>(null) }
    var untouched by remember { mutableStateOf(false) } // round 119: read from the sink's own state, never asked of the player
    LaunchedEffect(Unit) {
        while (true) {
            data = runCatching { viewModel.controller.buildStreamInfoData() }.getOrNull() ?: data
            visual = runCatching { nuvioCVisualTag(viewModel.controller, viewModel.controller.uiState.value) }.getOrNull()
            untouched = viewModel.controller.playbackSpeedAwareAudioSink?.nuvioCPassthrough == true && data?.audioCodec?.contains("PCM", true) != true
            delay(2_000)
        }
    }
    val close = { NuvioCSimpleInfo112.open = false; onClosed() }
    Dialog(onDismissRequest = close, properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        val window = (LocalView.current.parent as? DialogWindowProvider)?.window
        SideEffect { window?.setWindowAnimations(0); window?.setDimAmount(0f) }
        val shown = remember { MutableTransitionState(false).apply { targetState = true } }
        val first = remember { FocusRequester() }
        LaunchedEffect(Unit) { first.requestFocusAfterFrames() }
        Box(
            Modifier.fillMaxSize().onPreviewKeyEvent { e -> // the remote's Info key closes what it opened
                (e.nativeKeyEvent.keyCode == android.view.KeyEvent.KEYCODE_INFO).also { if (it && e.nativeKeyEvent.action == android.view.KeyEvent.ACTION_DOWN && e.nativeKeyEvent.repeatCount == 0) close() }
            }
        ) {
            AnimatedVisibility(visibleState = shown, enter = NuvioCPanelMotion74.enter(false), modifier = Modifier.align(Alignment.BottomEnd)) {
                NuvioCPanelContent {
                    Column(
                        Modifier.padding(bottom = NuvioCPanels69.real((if (NuvioCFeatures.STREAM_INFO_119) NUVIO_C_INFO_FOOT_119 else NuvioCPanels70.BOTTOM) - NuvioCPanels69.EDGE)).nuvioCHdrDim(hdrDim, isolated = true).then(if (NuvioCFeatures.STREAM_INFO_119) Modifier.nuvioCPanel70(if (NuvioCFeatures.STREAM_INFO_120) NUVIO_C_INFO_WIDTH_120 else NUVIO_C_INFO_WIDTH_119, frame = false) else if (NuvioCFeatures.STREAM_INFO_118) Modifier.nuvioCPanel70(NUVIO_C_INFO_WIDTH_118, frame = false) else if (NuvioCFeatures.STREAM_INFO_TILES_114) Modifier.nuvioCPanel70(370.dp, frame = false) else Modifier.nuvioCPanel70(NuvioCPanels69.WIDE)),
                        verticalArrangement = Arrangement.spacedBy(if (NuvioCFeatures.STREAM_INFO_118) 9.dp else 7.dp)
                    ) {
                        Row(Modifier.fillMaxWidth().height(38.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(stringResource(R.string.cd_stream_info), Modifier.weight(1f).padding(start = 4.dp), fontSize = 18.sp, fontWeight = FontWeight.SemiBold, color = Color.White, maxLines = 1)
                            Button(
                                onClick = { NuvioCSimpleInfo112.open = false; onNerds(); onClosed() }, modifier = Modifier.height(33.dp).focusRequester(first),
                                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 14.dp),
                                scale = ButtonDefaults.scale(focusedScale = 1f),
                                colors = ButtonDefaults.colors(containerColor = NuvioCPanels70.TILE, contentColor = Color.White, focusedContainerColor = NuvioCPanels70.focusFill, focusedContentColor = NuvioCPanels70.ink),
                                border = ButtonDefaults.border(focusedBorder = if (NuvioCPanels70.accent) Border(NuvioTheme.focusRing.border(2.dp), shape = RoundedCornerShape(50)) else Border.None),
                                shape = ButtonDefaults.shape(RoundedCornerShape(50))
                            ) { Text(stringResource(R.string.nuvio_c_info112_nerds), fontSize = 13.5.sp, fontWeight = FontWeight.Medium, maxLines = 1) }
                        }
                        if (NuvioCFeatures.STREAM_INFO_119) { Rows119(data, visual, untouched); return@Column }
                        if (NuvioCFeatures.STREAM_INFO_118) { Blocks118(data, visual); return@Column }
                        val with = stringResource(R.string.nuvio_c_info112_played_with)
                        val addon = stringResource(R.string.nuvio_c_info112_sub_addon); val inside = stringResource(R.string.nuvio_c_info112_sub_inside)
                        val embedded = stringResource(R.string.stream_info_subtitle_source_embedded)
                        val rows = data?.let { d -> nuvioCSimpleInfo112(d, visual, { String.format(with, it) }, d.subtitleSource?.let { if (it == embedded) inside else addon }, { languageCodeToName(it) }) }.orEmpty()
                        if (NuvioCFeatures.STREAM_INFO_TILES_114) SimpleTiles114(rows) else rows.forEach { row -> SimpleRow(row) }
                    }
                }
            }
        }
    }
}

@Composable
private fun Rows119(data: StreamInfoData?, visual: String?, untouched: Boolean) {
    val off = stringResource(R.string.nuvio_c_info118_off); val pass = stringResource(R.string.nuvio_c_info119_passthrough)
    val addon = stringResource(R.string.nuvio_c_info118_addon); val inside = stringResource(R.string.nuvio_c_info112_sub_inside)
    val embedded = stringResource(R.string.stream_info_subtitle_source_embedded)
    if (NuvioCFeatures.STREAM_INFO_120) { // [fork] round 120
        val decoded = stringResource(R.string.nuvio_c_info120_decoded)
        NuvioCInfoRows120(remember(data, visual, untouched) { nuvioCInfoRows120(data ?: StreamInfoData(), visual, untouched, off, inside, embedded, pass, decoded) { languageCodeToName(it) } }, data?.filename)
        return
    }
    val rows = remember(data, visual, untouched) { nuvioCInfoRows119(data ?: StreamInfoData(), visual, untouched, off, addon, inside, embedded, pass) { languageCodeToName(it) } }
    NuvioCInfoRows119(rows, data?.filename)
}

@Composable
private fun Blocks118(data: StreamInfoData?, visual: String?) {
    val none = stringResource(R.string.nuvio_c_info118_off)
    val addon = stringResource(R.string.nuvio_c_info118_addon); val inside = stringResource(R.string.nuvio_c_info112_sub_inside)
    val embedded = stringResource(R.string.stream_info_subtitle_source_embedded)
    val blocks = remember(data, visual) { nuvioCInfoBlocks118(data ?: StreamInfoData(), visual, none, addon, inside, embedded) { languageCodeToName(it) } }
    NuvioCInfoBlocks118(blocks, data?.filename)
}

/** [fork] round 114 STREAM_INFO_TILES_114: two a row, the file (its name is long) across the whole panel; an odd one out is wide too. */
@Composable
private fun SimpleTiles114(rows: List<NuvioCSimpleRow112>) {
    val file = rows.filter { it.label == R.string.nuvio_c_info112_file }
    (rows - file.toSet()).chunked(2).forEach { pair ->
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp)) { pair.forEach { SimpleTile114(it, Modifier.weight(1f)) } }
    }
    file.forEach { SimpleTile114(it, Modifier.fillMaxWidth(), long = true) }
}

@Composable
private fun SimpleTile114(row: NuvioCSimpleRow112, modifier: Modifier, long: Boolean = false) = Column(
    modifier.background(NuvioCPanels70.TILE, NuvioCPanels70.TILE_SHAPE).padding(horizontal = 14.dp, vertical = 10.dp)
) {
    val slide = Modifier.basicMarquee(iterations = Int.MAX_VALUE, initialDelayMillis = 2_000, repeatDelayMillis = 2_500, velocity = 24.dp)
    Text(stringResource(row.label), fontSize = 13.5.sp, lineHeight = 17.5.sp, color = Color.White.copy(alpha = 0.66f), maxLines = 1)
    Text(row.main.keepLtr(), if (long) Modifier else slide, fontSize = 19.sp, lineHeight = 24.5.sp, fontWeight = FontWeight.SemiBold, color = Color.White, maxLines = 1, softWrap = false, overflow = if (long) TextOverflow.Ellipsis else TextOverflow.Clip)
    val small = Color.White.copy(alpha = 0.74f)
    if (long) { if (row.detail.isNotEmpty()) Text(row.detail.keepLtr(), fontSize = 14.sp, lineHeight = 18.5.sp, color = small, maxLines = 3, overflow = TextOverflow.Ellipsis) }
    else Text(row.detail.keepLtr(), slide, fontSize = 14.sp, lineHeight = 18.5.sp, color = small, maxLines = 1, softWrap = false) // keeps its line when empty: the panel never changes height under you
}

@Composable
private fun SimpleRow(row: NuvioCSimpleRow112) = Row(
    Modifier.fillMaxWidth().height(52.dp).background(NuvioCPanels70.TILE, NuvioCPanels70.TILE_SHAPE).padding(horizontal = 14.dp),
    verticalAlignment = Alignment.CenterVertically
) {
    Text(stringResource(row.label), Modifier.width(82.dp), fontSize = 13.5.sp, color = Color.White.copy(alpha = 0.66f), maxLines = 1)
    Column(Modifier.weight(1f)) {
        Text(row.main.keepLtr(), fontSize = 17.sp, lineHeight = 21.sp, fontWeight = FontWeight.SemiBold, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
        if (row.detail.isNotEmpty()) Text(
            row.detail.keepLtr(), Modifier.basicMarquee(iterations = Int.MAX_VALUE, initialDelayMillis = 2_000, repeatDelayMillis = 2_500, velocity = 24.dp),
            fontSize = 12.5.sp, lineHeight = 16.sp, color = Color.White.copy(alpha = 0.7f), maxLines = 1, softWrap = false
        )
    }
}

/** Stats for nerds: section names down the left, a hair line between them, bigger type; a line is amber or red only on a warning. */
@Composable
internal fun NuvioCHudLook112(lines: List<NuvioCStatsSection>, modifier: Modifier) {
    val accent = NuvioTheme.colors.FocusRing
    val style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.5.sp, lineHeight = 16.sp, letterSpacing = 0.sp, fontFeatureSettings = "tnum")
    Column(
        modifier.width(NuvioCPanels69.WIDE).clip(NuvioCPanels69.SHAPE).background(NuvioCPanels69.FILL).border(1.dp, NuvioCPanels69.BORDER, NuvioCPanels69.SHAPE).padding(horizontal = 14.dp, vertical = 10.dp)
    ) {
        lines.forEachIndexed { i, section ->
            if (i > 0) Box(Modifier.padding(vertical = 4.dp).fillMaxWidth().height(1.dp).background(Color.White.copy(alpha = 0.09f)))
            Row {
                Text(section.header.lowercase(Locale.ENGLISH).replaceFirstChar { it.uppercase() }, Modifier.width(64.dp), style = style.copy(fontWeight = FontWeight.SemiBold), color = accent, maxLines = 1)
                Column(Modifier.weight(1f)) {
                    section.rows.forEach { row ->
                        Row {
                            Text(row.label, Modifier.width(62.dp), style = style, color = Color.White.copy(alpha = 0.66f), maxLines = 1)
                            Text(
                                row.value, style = style.copy(fontWeight = if (row.severity == DebugStatSeverity.NORMAL) FontWeight.Normal else FontWeight.SemiBold),
                                color = when (row.severity) { DebugStatSeverity.DANGER -> Color(0xFFFF6B5E); DebugStatSeverity.WARNING -> Color(0xFFFFC14D); DebugStatSeverity.NORMAL -> if (row.value == "\u2014") Color.White.copy(alpha = 0.45f) else Color(0xFFF5F5F5) },
                                maxLines = 1, softWrap = false, overflow = if (row.label == "File") TextOverflow.Clip else TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f).then(if (row.label == "File") Modifier.basicMarquee(iterations = Int.MAX_VALUE, velocity = 24.dp, initialDelayMillis = 1_500, repeatDelayMillis = 2_500) else Modifier)
                            )
                        }
                    }
                }
            }
        }
    }
}
