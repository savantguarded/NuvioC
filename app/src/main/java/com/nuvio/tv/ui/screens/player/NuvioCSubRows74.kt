package com.nuvio.tv.ui.screens.player

// [fork] Nuvio C round 74 SUB_ROWS_74 (board P3): the Modern Subtitles panel's rows and sync footer.
// - Rows: the language first and largest; SDH / Forced / CC and the format (SRT, PGS, ASS) as small chips on the right of
//   line one; line two the add-on and the release (built-in: track number), one line, scrolling on focus. Same tile,
//   focus ring, grow and room as every round 70 panel row, so nothing clips.
// - Headings: BUILT IN / ADD-ONS, small caps, not focusable.
// - Footer: the auto sync status inside the card, saying what the subtitle was synced to (NuvioCSyncBy).

import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Card
import androidx.tv.material3.CardDefaults
import androidx.tv.material3.Icon
import androidx.tv.material3.Text
import com.nuvio.tv.R
import com.nuvio.tv.ui.screens.player.autosync.AutoSyncState
import com.nuvio.tv.ui.screens.player.autosync.AutoSyncStatusIndicator
import com.nuvio.tv.ui.screens.player.autosync.AutoSyncSyncedSubtitle
import com.nuvio.tv.ui.theme.NuvioTheme

/** A BUILT IN / ADD-ONS heading between the rows (not focusable). */
@Composable
internal fun NuvioCSubHeading74(text: String) {
    Text(
        text,
        style = com.nuvio.tv.ui.screens.player.nuvioCPanelHeadingStyle(),
        modifier = Modifier.padding(start = NuvioCPanels70.ROOM + 4.dp, top = 6.dp, bottom = 2.dp)
    )
}

/** One subtitle track: language and chips on line one, source / release on line two, the accent tick when chosen. */
@Composable
internal fun NuvioCSubTile74(
    language: String,
    chips: List<String>,
    detail: String?,
    selected: Boolean,
    focusRequester: FocusRequester?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    var focused by remember { mutableStateOf(false) }
    val ownRequester = remember { FocusRequester() }
    val dark = NuvioCPanels70.ink
    Card(
        onClick = onClick,
        modifier = modifier
            .padding(horizontal = if (NuvioCPanels70.accent) NuvioCPanels70.ROOM else 0.dp) // room for the grow and ring
            .fillMaxWidth()
            .focusRequester(focusRequester ?: ownRequester)
            .onFocusChanged { focused = it.isFocused },
        colors = CardDefaults.colors(containerColor = NuvioCPanels70.TILE, focusedContainerColor = NuvioCPanels70.focusFill),
        shape = CardDefaults.shape(NuvioCPanels70.TILE_SHAPE),
        border = CardDefaults.border(focusedBorder = NuvioCPanels70.focusBorder()),
        scale = CardDefaults.scale(focusedScale = NuvioCPanels70.GROW, pressedScale = NuvioCPanels70.GROW)
    ) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 7.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            val fg = if (focused) dark else Color.White
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    language, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = fg, maxLines = 1,
                    overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f)
                )
                chips.forEach { chip ->
                    Spacer(Modifier.width(4.dp))
                    Box(
                        Modifier
                            .background(if (focused && !NuvioCPanels70.accent) Color.Black.copy(alpha = 0.10f) else Color.White.copy(alpha = 0.14f), RoundedCornerShape(50))
                            .padding(horizontal = 6.dp, vertical = 1.dp)
                    ) {
                        Text(chip.uppercase(), fontSize = if (com.nuvio.tv.NuvioCFeatures.PANEL_TAGS_105) 10.sp else 8.sp, fontWeight = FontWeight.Bold, color = if (focused) dark.copy(alpha = 0.8f) else Color.White.copy(alpha = 0.85f), maxLines = 1)
                    }
                }
                if (selected) {
                    Spacer(Modifier.width(6.dp))
                    Icon(
                        Icons.Default.Check, contentDescription = null,
                        tint = if (focused && !NuvioCPanels70.accent) dark else if (NuvioCPanels70.accent) NuvioTheme.focusRing.solidColor else NuvioTheme.colors.Secondary,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
            if (!detail.isNullOrBlank()) Text(
                detail, fontSize = NuvioCPanels70.DETAIL_SP, color = if (focused) dark.copy(alpha = 0.62f) else Color.White.copy(alpha = 0.65f), maxLines = 1,
                overflow = if (focused) TextOverflow.Clip else TextOverflow.Ellipsis,
                modifier = if (focused) Modifier.basicMarquee(iterations = Int.MAX_VALUE) else Modifier
            )
        }
    }
}

/**
 * The auto sync status of the chosen add-on subtitle as the card's last line: what it was synced to when it is synced,
 * official's status line (syncing, no reference, no fit…) otherwise. Nothing for a built-in track or no status.
 */
@Composable
internal fun NuvioCSubSyncFooter74(subtitleUrl: String?, divider: Boolean = true) { // [fork] beta.7: no divider in the Sync panel
    val status by AutoSyncSyncedSubtitle.status.collectAsState()
    val st = status?.takeIf { subtitleUrl != null && it.url == subtitleUrl } ?: return
    Column(Modifier.fillMaxWidth().padding(horizontal = NuvioCPanels70.ROOM)) {
        if (divider) Box(Modifier.fillMaxWidth().height(1.dp).background(Color.White.copy(alpha = 0.08f)))
        Box(Modifier.padding(start = 4.dp, top = if (divider) 7.dp else 2.dp, bottom = 2.dp)) {
            if (st.state == AutoSyncState.SYNCED) {
                val text = when (NuvioCSyncBy.sourceOf(st)) {
                    NuvioCSyncBy.Source.AUDIO -> R.string.nuvio_c_sub_status_audio
                    NuvioCSyncBy.Source.SAVED -> if (NuvioCSyncMemory.savedFromAudio) R.string.nuvio_c_sub_status_saved_audio else R.string.nuvio_c_sub_status_saved // [fork] round 120
                    else -> R.string.nuvio_c_sub_status_embedded
                }
                val green = NuvioTheme.colors.Success
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(16.dp).background(green.copy(alpha = 0.18f), CircleShape), contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.Check, contentDescription = null, tint = green, modifier = Modifier.size(11.dp))
                    }
                    Text(stringResource(text), fontSize = 11.sp, lineHeight = 14.sp, color = green, maxLines = if (com.nuvio.tv.NuvioCFeatures.SYNC_FOOTER_FIT_82) 2 else 1, overflow = TextOverflow.Ellipsis) // [fork] round 82: wraps rather than cut
                }
            } else AutoSyncStatusIndicator(subtitleUrl)
        }
    }
}

/**
 * [fork] round 82 SYNC_FOOTER_FIT_82: card width the footer's longest "Synced to …" line needs on one line
 * (text + check circle + gaps + the footer's and card's padding). The caller keeps it inside the panel's range.
 */
@Composable
internal fun rememberNuvioCSyncFooterWidth82(maxWidth: androidx.compose.ui.unit.Dp): androidx.compose.ui.unit.Dp {
    val labels = listOf(
        stringResource(R.string.nuvio_c_sub_status_embedded),
        stringResource(R.string.nuvio_c_sub_status_audio),
        stringResource(R.string.nuvio_c_sub_status_saved)
    )
    val measurer = androidx.compose.ui.text.rememberTextMeasurer(cacheSize = 4)
    val density = androidx.compose.ui.platform.LocalDensity.current
    return remember(labels, maxWidth) {
        val style = androidx.compose.ui.text.TextStyle(fontSize = 11.sp)
        val textPx = labels.maxOf { measurer.measure(it, style, maxLines = 1).size.width }
        val textDp = with(density) { textPx.toDp() }
        textDp + 4.dp + 16.dp + 6.dp + NuvioCPanels70.ROOM * 2 + NuvioCPanels70.pad(maxWidth) * 2 + 2.dp
    }
}
