package com.nuvio.tv.ui.screens.player

// [fork] Nuvio C round 121 STREAM_INFO_121: the one Stream info of the Modern controls. The lines of the stats panel in the
// frame and place of the other panels, under a heading that also says where the film is. The film plays on behind it; Back,
// the Info button or opening the controls closes it. The look for the official controls (round 112) is at the end.

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewModelScope
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.nuvio.tv.NuvioCFeatures
import com.nuvio.tv.R
import com.nuvio.tv.ui.theme.NuvioTheme
import com.nuvio.tv.ui.util.keepLtr
import java.util.Locale
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

internal val nuvioCStreamInfo121: Boolean get() = NuvioCFeatures.STREAM_INFO_121 && NuvioCPanels70.on

private fun PlayerViewModel.setStreamInfo(on: Boolean) {
    viewModelScope.launch { controller.deviceLocalPlayerPreferences.setPlayerStatsHudActive(on) }
}

/** The Info button and the remote's Info key: opens it and lets the controls go, or closes it. */
internal fun PlayerViewModel.nuvioCInfoPressed121(state: PlayerUiState) {
    if (!nuvioCStreamInfo121) { nuvioCToggleHud(state); return }
    if (NuvioCFeatures.INFO_BACK_129 && state.playerStatsHudEnabled) { closeInfo129(); return }
    NuvioCInfoBack129.fromControls = state.showControls
    setStreamInfo(!state.playerStatsHudEnabled)
    if (!state.playerStatsHudEnabled) hideControls()
}

/** Round 129 INFO_BACK_129: where Stream info was opened from, and that the controls coming up now are its return. */
internal object NuvioCInfoBack129 {
    var fromControls = false
    val landing = androidx.compose.runtime.mutableStateOf(false)
}

private fun PlayerViewModel.closeInfo129() {
    setStreamInfo(false)
    if (!NuvioCInfoBack129.fromControls) return
    NuvioCInfoBack129.fromControls = false
    if (controller.uiState.value.showControls) return
    NuvioCInfoBack129.landing.value = true
    onEvent(PlayerEvent.OnToggleControls)
}

/** In the Modern controls: the focus goes to the button that opened it, or More opens again on its line, as after every other panel. */
@Composable
internal fun NuvioCInfoReturn129(memory: NuvioCFocusMemory?, button: () -> String, inMore: () -> Boolean, openMore: () -> Unit) {
    val landing = NuvioCInfoBack129.landing
    val name by rememberUpdatedState(button)
    val away by rememberUpdatedState(inMore)
    LaunchedEffect(landing.value) {
        if (!landing.value) return@LaunchedEffect
        delay(120) // the buttons have found their side by now; the controls give the focus back at 250 ms
        memory?.onClick(name())
        if (away() && NuvioCFeatures.MORE_RETURN) { delay(230); openMore() }
        landing.value = false
    }
}

/** Back while it is up with nothing over it closes it. True = there was something to close. */
internal fun PlayerViewModel.nuvioCInfoBack121(state: PlayerUiState): Boolean {
    if (!nuvioCStreamInfo121 || !state.playerStatsHudEnabled || state.showControls || !state.error.isNullOrBlank() || state.showLoadingOverlay || state.showPauseOverlay) return false
    if (NuvioCFeatures.INFO_BACK_129) closeInfo129() else setStreamInfo(false)
    return true
}

@Composable
internal fun NuvioCStreamInfoPanel121(viewModel: PlayerViewModel, uiState: PlayerUiState, covered: Boolean, hdrDim: Boolean, modifier: Modifier) {
    val on = uiState.playerStatsHudEnabled
    LaunchedEffect(on, uiState.showControls) { if (on && uiState.showControls) viewModel.setStreamInfo(false) }
    AnimatedVisibility(
        visible = on && !uiState.showControls && uiState.error == null && !uiState.showLoadingOverlay && !uiState.showPauseOverlay && !covered,
        modifier = modifier, enter = NuvioCPanelMotion74.enter(false), exit = NuvioCPanelMotion74.exit(false)
    ) {
        NuvioCStatsPanel(viewModel, Modifier.padding(bottom = NuvioCPanels69.real(NuvioCPanels70.BOTTOM - NuvioCPanels69.EDGE)).nuvioCHdrDim(hdrDim, isolated = true).nuvioCPanel70(NuvioCPanels69.WIDE))
    }
}

/** The heading and one line each for the rest: every line takes an equal share of the frame, so the last one is never cut. */
@Composable
internal fun NuvioCStreamInfoLook121(lines: List<NuvioCStatsSection>, modifier: Modifier) {
    val style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp, lineHeight = 13.sp, letterSpacing = 0.sp, fontFeatureSettings = "tnum")
    val (head, rest) = nuvioCInfoParts121(lines)
    Column(modifier) {
        Row(Modifier.fillMaxWidth().padding(start = 4.dp, end = 4.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.cd_stream_info).uppercase(), Modifier.weight(1f), style = nuvioCPanelHeadingStyle(), maxLines = 1)
            if (head != null) Text(head.value, style = style, color = colourOf(head, Color.White.copy(alpha = 0.66f)), maxLines = 1)
        }
        rest.forEachIndexed { i, section ->
            if (i > 0) Box(Modifier.padding(vertical = 2.5.dp).fillMaxWidth().height(1.dp).background(Color.White.copy(alpha = 0.09f)))
            section.rows.forEachIndexed { r, row -> Line121(if (r == 0) section.header else null, row, style) }
        }
    }
}

/** What stands beside the heading (the place in the film) and the sections under it. Pure, for tests. */
internal fun nuvioCInfoParts121(lines: List<NuvioCStatsSection>): Pair<NuvioCStatsRow?, List<NuvioCStatsSection>> =
    lines.firstOrNull { it.header == "PLAYBACK" }?.rows?.firstOrNull() to lines.filterNot { it.header == "PLAYBACK" }

private fun colourOf(row: NuvioCStatsRow, calm: Color) = when (row.severity) {
    DebugStatSeverity.DANGER -> Color(0xFFFF6B5E)
    DebugStatSeverity.WARNING -> Color(0xFFFFC14D)
    DebugStatSeverity.NORMAL -> calm
}

@Composable
private fun ColumnScope.Line121(section: String?, row: NuvioCStatsRow, style: TextStyle) {
    val file = row.label == "File"
    Row(Modifier.weight(1f).fillMaxWidth().padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(section.orEmpty().lowercase(Locale.ENGLISH).replaceFirstChar { it.uppercase() }, Modifier.width(60.dp), style = style.copy(fontWeight = FontWeight.SemiBold), color = NuvioTheme.focusRing.solidColor, maxLines = 1)
        Text(row.label, Modifier.width(61.dp), style = style, color = Color.White.copy(alpha = 0.66f), maxLines = 1)
        Text(
            row.value.keepLtr(), style = style.copy(fontWeight = if (row.severity == DebugStatSeverity.NORMAL) FontWeight.Normal else FontWeight.SemiBold),
            color = colourOf(row, if (row.value == "\u2014") Color.White.copy(alpha = 0.45f) else Color(0xFFF5F5F5)),
            maxLines = 1, softWrap = false, overflow = if (file) TextOverflow.Clip else TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f).then(if (file) Modifier.basicMarquee(iterations = Int.MAX_VALUE, velocity = 24.dp, initialDelayMillis = 1_500, repeatDelayMillis = 2_500) else Modifier)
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
