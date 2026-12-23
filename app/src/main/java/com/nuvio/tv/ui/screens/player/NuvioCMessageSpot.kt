package com.nuvio.tv.ui.screens.player

// [fork] Nuvio C round 70 OSD_MESSAGE_SPOT (player board): one message spot for the player's short notes. The
// subtitle sync status and the night mode note share one place at top centre and one pill (60% black, 13 sp, a small
// icon). They queue and never overlap: night mode first, then the sync result once it has faded. The spot dims with
// HDR like the rest of the OSD. Replaces round 69b's sync pill over the seek bar and the separate night toast.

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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bedtime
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
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Icon
import androidx.tv.material3.Text
import com.nuvio.tv.core.nuvioc.NuvioCRound70Rules
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update

internal object NuvioCMessageSpot {
    enum class Icon { NIGHT, SYNCING, OK, FAIL }

    /** One note. [durationMs] 0 = stays until a newer note of the same kind replaces it (Syncing…). */
    data class Msg(val night: Boolean, val icon: Icon, val text: String, val durationMs: Long, val seq: Long = 0)

    val on: Boolean get() = com.nuvio.tv.NuvioCFeatures.OSD_MESSAGE_SPOT

    private var seq = 0L
    private val pending = MutableStateFlow<List<Msg>>(emptyList())

    @Volatile var cancelSync = false

    fun post(m: Msg) {
        if (!m.night) cancelSync = false
        val withSeq = m.copy(seq = ++seq)
        pending.update { NuvioCRound70Rules.enqueueMessage(it, withSeq, isNight = { x -> x.night }) }
    }

    /** Drop any waiting sync note (e.g. the subtitle changed and its "Syncing…" no longer applies). */
    fun dropSync() { pending.update { q -> q.filter { it.night } }; cancelSync = true }

    internal suspend fun take(): Msg {
        while (true) {
            val q = pending.first { it.isNotEmpty() }
            val next = NuvioCRound70Rules.nextMessage(q, isNight = { it.night }) ?: continue
            pending.update { cur -> cur.filterNot { it.seq == next.seq } }
            return next
        }
    }

    /** A waiting sync note that should replace the sync note on screen at once (a newer status). */
    internal fun takeSyncReplacement(): Msg? {
        val r = pending.value.lastOrNull { !it.night } ?: return null
        pending.update { cur -> cur.filterNot { it.seq == r.seq } }
        return r
    }

    fun reset() { pending.value = emptyList() }
}

/** The spot itself: top centre, drawn by PlayerScreen. [free] = nothing covers it (loading / pause screens). */
@Composable
internal fun NuvioCMessageSpotView(free: Boolean, hdrDim: Boolean, modifier: Modifier = Modifier) {
    if (!NuvioCMessageSpot.on) return
    var current by remember { mutableStateOf<NuvioCMessageSpot.Msg?>(null) }
    var visible by remember { mutableStateOf(false) }
    val isFree by rememberUpdatedState(free)
    LaunchedEffect(Unit) {
        NuvioCMessageSpot.reset()
        while (true) {
            var msg = NuvioCMessageSpot.take()
            current = msg; visible = true
            var left = msg.durationMs
            while (true) {
                delay(100)
                if (!msg.night) NuvioCMessageSpot.takeSyncReplacement()?.let { r -> msg = r; current = r; left = r.durationMs }
                if (msg.durationMs <= 0L) { if (NuvioCMessageSpot.cancelSync) { NuvioCMessageSpot.cancelSync = false; break }; continue }
                if (isFree) left -= 100 // a hidden note keeps its full time
                if (left <= 0L) break
            }
            visible = false
            delay(320)
        }
    }
    val soft = com.nuvio.tv.NuvioCFeatures.SYNC_NOTE_SOFT_106 // [fork] round 106: fainter, and it waits a moment so the HDR reading is in before it shows
    val iconAlpha = if (soft) 0.62f else 1f
    AnimatedVisibility(visible = visible && free && current != null, enter = if (soft) fadeIn(tween(280, delayMillis = 220)) else fadeIn(tween(200)), exit = fadeOut(tween(300)), modifier = modifier.nuvioCHdrDim(hdrDim)) {
        val m = current ?: return@AnimatedVisibility
        Row(
            modifier = Modifier
                .height(if (soft) 26.dp else 28.dp)
                .background(Color.Black.copy(alpha = if (soft) 0.36f else 0.60f), RoundedCornerShape(50))
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            when (m.icon) {
                NuvioCMessageSpot.Icon.NIGHT -> Icon(Icons.Filled.Bedtime, null, tint = Color.White.copy(alpha = if (soft) iconAlpha else 0.85f), modifier = Modifier.size(14.dp))
                NuvioCMessageSpot.Icon.SYNCING -> {
                    val turn by rememberInfiniteTransition(label = "spotSync").animateFloat(0f, 360f, infiniteRepeatable(tween(2400, easing = LinearEasing)), label = "spotTurn")
                    Icon(Icons.Default.Sync, null, tint = Color(0xFFFFB74D).copy(alpha = iconAlpha), modifier = Modifier.size(14.dp).graphicsLayer { rotationZ = -turn })
                }
                NuvioCMessageSpot.Icon.OK -> Icon(Icons.Default.Check, null, tint = Color(0xFF66BB6A).copy(alpha = iconAlpha), modifier = Modifier.size(14.dp))
                NuvioCMessageSpot.Icon.FAIL -> Icon(Icons.Default.PriorityHigh, null, tint = Color(0xFFEF7A7A).copy(alpha = iconAlpha), modifier = Modifier.size(14.dp))
            }
            Text(m.text, style = TextStyle(fontSize = if (soft) 12.sp else 13.sp, lineHeight = 16.sp, fontWeight = if (soft) FontWeight.Normal else FontWeight.Medium), color = Color.White.copy(alpha = if (soft) 0.64f else 0.92f), maxLines = 1)
        }
    }
}

/** [fork] round 99 PARTY_NAMES_99: whether the Watch Party pill is on screen (set by the pill itself). */
internal object NuvioCPartyPillSpot99 {
    var shown by mutableStateOf(false)
}

/** Top padding of the message spot: under the party pill (28 dp + 40 dp pill + 8 dp gap) only while it shows, else top centre. */
@Composable
internal fun nuvioCSpotTop99(): androidx.compose.ui.unit.Dp {
    val under = com.nuvio.tv.NuvioCFeatures.PARTY_NAMES_99 && com.nuvio.tv.NuvioCFeatures.PARTY_PILL_89 && NuvioCPartyPillSpot99.shown
    val top by androidx.compose.animation.core.animateDpAsState(if (under) 76.dp else 28.dp, tween(220), label = "spotTop99")
    return top
}
