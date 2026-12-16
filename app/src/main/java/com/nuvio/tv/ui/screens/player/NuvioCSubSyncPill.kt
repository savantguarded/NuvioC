package com.nuvio.tv.ui.screens.player

// [fork] Nuvio C round 69 SUB_SYNC_PILL (board 9): a small, quiet text pill bottom-left while subtitles sync.
// - "Syncing subtitles…" (slowly turning amber icon) only if the sync is still running after 1.5 s, so quick syncs
//   show only their result; "Subtitles synced" (green tick, also for "not needed") 2.5 s then a 300 ms fade;
//   "Couldn't sync subtitles" (soft red) 3 s.
// - Rules from upstream PR #4929: once per subtitle (re-checks stay quiet unless one runs over 5 s), hidden while the
//   controls or a panel cover the corner (a waiting result keeps its full time), lifts above Skip Intro. 40 dp from
//   the edges, so never over the subtitles themselves.
// - Settings › Subtitles "Show sync status" (on by default).

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.PriorityHigh
import androidx.compose.material.icons.filled.Sync
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Icon
import androidx.tv.material3.Text
import com.nuvio.tv.R
import com.nuvio.tv.core.nuvioc.NuvioCRound69Rules
import com.nuvio.tv.core.nuvioc.NuvioCRound69Rules.SubSyncPhase
import com.nuvio.tv.ui.screens.player.autosync.AutoSyncState
import com.nuvio.tv.ui.screens.player.autosync.AutoSyncSyncedSubtitle
import kotlinx.coroutines.delay

// beta.7: PARTIAL counts as synced (official does the same); DISABLED = the viewer turned sync off, so no pill
private fun AutoSyncState.phase(): SubSyncPhase? = when (this) {
    AutoSyncState.IN_PROGRESS -> SubSyncPhase.SYNCING
    AutoSyncState.SYNCED, AutoSyncState.PARTIAL, AutoSyncState.NOT_NEEDED -> SubSyncPhase.SYNCED
    AutoSyncState.NO_FIT, AutoSyncState.NO_REFERENCE, AutoSyncState.FAILED -> SubSyncPhase.FAILED
    AutoSyncState.DISABLED -> null
}

/**
 * [allowed] = the corner is free (no controls, no panel). [lift] = extra bottom room while Skip Intro shows.
 */
@Composable
internal fun NuvioCSubSyncPill(allowed: Boolean, lift: Dp, modifier: Modifier = Modifier, overBar: Boolean = false, barBottom: Dp = 0.dp) {
    if (!com.nuvio.tv.NuvioCFeatures.SUB_SYNC_PILL) return
    val context = LocalContext.current
    if (!remember { com.nuvio.tv.core.nuvioc.NuvioCPrefs.subSyncPill(context) }) return
    var shown by remember { mutableStateOf<SubSyncPhase?>(null) }
    val announced = remember { HashSet<String>() } // round 69; round 70 keeps them in NuvioCSubSyncAnnounced (a press forgets one)
    val free by rememberUpdatedState(allowed)
    val spot = NuvioCMessageSpot.on // [fork] round 70 OSD_MESSAGE_SPOT: the notes go to the shared top-centre spot
    LaunchedEffect(Unit) {
        var last: AutoSyncSyncedSubtitle.Status? = null
        AutoSyncSyncedSubtitle.status.collect { st ->
            if (st === last) return@collect
            last = st
            val phase = st?.state?.phase()
            if (st == null || phase == null) { if (shown == SubSyncPhase.SYNCING) { shown = null; if (spot) NuvioCMessageSpot.dropSync() }; return@collect }
            val seen = if (com.nuvio.tv.NuvioCFeatures.SYNC_AUDIO_V70) NuvioCSubSyncAnnounced.seen(st.url) else st.url in announced
            when (phase) {
                SubSyncPhase.SYNCING -> {
                    // collect runs each emission on its own; a newer status cancels nothing, so check freshness
                    delay(NuvioCRound69Rules.syncingQuietMs(seen))
                    if (AutoSyncSyncedSubtitle.status.value === st) {
                        shown = SubSyncPhase.SYNCING
                        if (spot) NuvioCMessageSpot.post(NuvioCMessageSpot.Msg(false, NuvioCMessageSpot.Icon.SYNCING, context.getString(R.string.nuvio_c_sub_syncing), 0))
                    }
                }
                else -> {
                    val wasSyncingShown = shown == SubSyncPhase.SYNCING
                    if (!NuvioCRound69Rules.announceResult(seen, wasSyncingShown)) { shown = null; if (spot) NuvioCMessageSpot.dropSync(); return@collect }
                    announced += st.url
                    NuvioCSubSyncAnnounced.add(st.url)
                    if (spot) {
                        shown = null
                        NuvioCMessageSpot.post(NuvioCMessageSpot.Msg(
                            false,
                            if (phase == SubSyncPhase.FAILED) NuvioCMessageSpot.Icon.FAIL else NuvioCMessageSpot.Icon.OK,
                            context.getString(if (phase == SubSyncPhase.FAILED) R.string.nuvio_c_sub_sync_failed else R.string.nuvio_c_sub_synced),
                            NuvioCRound69Rules.resultMs(phase)
                        ))
                        return@collect
                    }
                    shown = phase
                    var left = NuvioCRound69Rules.resultMs(phase)
                    while (left > 0) { delay(100); if (free) left -= 100 } // a hidden result keeps its full time
                    if (shown == phase) shown = null
                }
            }
        }
    }
    if (spot) return // drawn by NuvioCMessageSpotView
    Box(modifier.fillMaxSize()) {
        AnimatedVisibility(
            visible = shown != null && allowed,
            enter = fadeIn(tween(200)),
            exit = fadeOut(tween(300)),
            modifier = if (overBar) Modifier.align(Alignment.BottomCenter).padding(bottom = barBottom + 6.dp) // [fork] round 69b: centred just above the seek bar (title left, time right)
                else Modifier.align(Alignment.BottomStart).padding(start = 40.dp, bottom = 40.dp + lift)
        ) {
            val phase = shown ?: SubSyncPhase.SYNCED
            Row(
                modifier = Modifier
                    .height(22.dp)
                    .background(Color.Black.copy(alpha = 0.45f), RoundedCornerShape(50))
                    .padding(horizontal = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                when (phase) {
                    SubSyncPhase.SYNCING -> {
                        val turn by rememberInfiniteTransition(label = "subSync").animateFloat(
                            0f, 360f, infiniteRepeatable(tween(2400, easing = LinearEasing)), label = "subSyncTurn"
                        )
                        Icon(Icons.Default.Sync, null, tint = Color(0xFFFFB74D), modifier = Modifier.size(12.dp).graphicsLayer { rotationZ = -turn })
                    }
                    SubSyncPhase.SYNCED -> Icon(Icons.Default.Check, null, tint = Color(0xFF66BB6A), modifier = Modifier.size(12.dp))
                    SubSyncPhase.FAILED -> Icon(Icons.Default.PriorityHigh, null, tint = Color(0xFFEF7A7A), modifier = Modifier.size(12.dp))
                }
                Text(
                    text = stringResource(
                        when (phase) {
                            SubSyncPhase.SYNCING -> R.string.nuvio_c_sub_syncing
                            SubSyncPhase.SYNCED -> R.string.nuvio_c_sub_synced
                            SubSyncPhase.FAILED -> R.string.nuvio_c_sub_sync_failed
                        }
                    ),
                    style = TextStyle(fontSize = 11.sp, lineHeight = 13.sp, fontWeight = FontWeight.Medium),
                    color = Color.White.copy(alpha = 0.85f),
                    maxLines = 1
                )
            }
        }
    }
}
