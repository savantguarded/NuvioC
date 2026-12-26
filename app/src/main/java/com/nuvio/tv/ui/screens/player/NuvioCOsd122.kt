package com.nuvio.tv.ui.screens.player

// [fork] Nuvio C round 122: small parts of the Modern player. The loading page's one line (LOADING_FILE_122), the queue's count
// on its button (QUEUE_COUNT_122), the rows a tab shows while it loads (QUEUE_WAIT_122), and the Diagnostics line that says how
// long the slowest frame took when the controls or a panel opened (OSD_TRACE_122).

import android.os.SystemClock
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.nuvio.tv.NuvioCFeatures
import com.nuvio.tv.core.nuvioc.NuvioCRound108Rules
import com.nuvio.tv.core.nuvioc.NuvioCRound122Rules
import com.nuvio.tv.data.nuvioc.NuvioCQueue
import com.nuvio.tv.ui.components.NuvioCWaitBox119
import com.nuvio.tv.ui.components.NuvioCWaitGroup119
import com.nuvio.tv.ui.theme.NuvioTheme
import kotlinx.coroutines.delay

// ---- loading page ----

/** Nothing but the file's name along the bottom, coming in slowly once it is known; a note (a skipped source) above it. */
@Composable
internal fun NuvioCLoadingFile122(filename: String?, note: String?) {
    val small = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, lineHeight = 14.sp, letterSpacing = 0.15.sp, fontWeight = FontWeight.Normal, fontFeatureSettings = "tnum")
    Box(Modifier.fillMaxSize()) {
        Column(Modifier.align(Alignment.BottomCenter).padding(bottom = 22.dp).widthIn(max = 720.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(3.dp)) {
            if (note != null) key(note) { Coming(note, small, 300f, 0.66f, TextOverflow.Ellipsis) }
            if (filename != null) key(filename) { Coming(filename, small, 800f, 0.62f, TextOverflow.MiddleEllipsis) }
        }
    }
}

@Composable
private fun Coming(text: String, style: TextStyle, ms: Float, strength: Float, over: TextOverflow) {
    val at = rememberNuvioCSteadyProgress108(true, ms)
    Text(text, Modifier.graphicsLayer { alpha = NuvioCRound108Rules.ease(at.value) }, style = style, color = Color.White.copy(alpha = strength), maxLines = 1, softWrap = false, overflow = over)
}

// ---- queue ----

/** How many titles wait behind the one on screen; 0 hides the mark. */
@Composable
internal fun nuvioCQueueCount122(viewModel: PlayerViewModel): Int {
    if (!NuvioCFeatures.QUEUE_COUNT_122 || !NuvioCFeatures.QUEUE_120) return 0
    val context = LocalContext.current
    val turn by NuvioCQueue.turn.collectAsState()
    return remember(turn, viewModel) { if (NuvioCQueue.empty(context)) 0 else NuvioCQueue.items(context, viewModel.controller.nuvioCTitleIds120()).size }
}

/** [button] with [count] on its corner. It takes no room of its own, so the row stays as it is. */
@Composable
internal fun NuvioCQueueCounted122(count: Int, button: @Composable () -> Unit) {
    Box {
        button()
        if (count > 0) Box(Modifier.align(Alignment.TopEnd).offset(x = 3.dp, y = (-3).dp).size(15.dp).background(nuvioCOsd(NuvioTheme.colors.Secondary), CircleShape), contentAlignment = Alignment.Center) {
            Text(count.toString(), fontSize = 9.sp, lineHeight = 11.sp, fontWeight = FontWeight.Bold, color = NuvioTheme.colors.OnSecondary, maxLines = 1, softWrap = false)
        }
    }
}

/** Round 125 QUEUE_COUNT_125: a number the button inside draws beside its icon; 0 = none. */
internal val LocalNuvioCCount125 = androidx.compose.runtime.staticCompositionLocalOf { 0 }

/** How much wider a button gets for [count]. */
internal fun nuvioCCountRoom125(count: Int): Dp = if (count <= 0) 0.dp else (6 + 8 * count.toString().length).dp

private val WAIT_BOX = Color(0xFF1B1C22)

/** The rows' places with a light passing over them; a quick answer never shows them. [wide]: an episode's picture, else a poster. */
@Composable
internal fun NuvioCQueueWaiting122(wide: Boolean, row: Dp) {
    if (!NuvioCFeatures.QUEUE_WAIT_122) return
    var late by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { delay(150); late = true }
    if (!late) return
    val at = rememberNuvioCSteadyProgress108(true, 260f)
    NuvioCWaitGroup119 {
        Column(
            Modifier.fillMaxWidth().graphicsLayer { alpha = at.value }.padding(vertical = NuvioCPanels70.LIST_PAD, horizontal = NuvioCPanels70.ROOM),
            verticalArrangement = Arrangement.spacedBy(NuvioCPanels70.GAP)
        ) {
            listOf(128.dp, 100.dp, 144.dp).forEach { words ->
                Row(Modifier.fillMaxWidth().height(row).background(NuvioCPanels70.TILE, NuvioCPanels70.TILE_SHAPE).padding(start = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                    NuvioCWaitBox119(Modifier.size(if (wide) 85.dp else 32.dp, 48.dp), RoundedCornerShape(6.dp), WAIT_BOX)
                    Column(Modifier.padding(start = 10.dp)) {
                        NuvioCWaitBox119(Modifier.width(words).height(9.dp), RoundedCornerShape(5.dp), WAIT_BOX)
                        Spacer(Modifier.height(8.dp))
                        NuvioCWaitBox119(Modifier.width(34.dp).height(7.dp), RoundedCornerShape(4.dp), WAIT_BOX)
                    }
                }
            }
        }
    }
}

// ---- Diagnostics ----

/** The slowest frame of the 0.7 s after the controls or a panel opened, by name; the last opening of each counts. */
object NuvioCOsdTrace122 {
    private const val WATCH_MS = 700L
    @Volatile private var name: String? = null
    private var until = 0L
    private val worst = LinkedHashMap<String, Long>()

    val last: String? get() = synchronized(this) { NuvioCRound122Rules.slowest(worst) }

    fun opened(what: String) {
        if (!NuvioCFeatures.OSD_TRACE_122) return
        synchronized(this) { worst[what] = 0L; until = SystemClock.uptimeMillis() + WATCH_MS; name = what }
    }

    /** Every drawn frame, from JankStats; one check while nothing has just opened. */
    fun frame(nanos: Long) {
        val what = name ?: return
        synchronized(this) {
            if (SystemClock.uptimeMillis() > until) { name = null; return }
            worst[what] = maxOf(worst[what] ?: 0L, nanos / 1_000_000)
        }
    }
}

/** Notes each opening. */
@Composable
internal fun NuvioCOsdTraceEffect122(controls: Boolean, ui: PlayerUiState, infoOpen: Boolean) {
    if (!NuvioCFeatures.OSD_TRACE_122) return
    val panel = when {
        ui.showSourcesPanel -> "Sources"
        ui.showEpisodesPanel -> "Episodes"
        ui.showChaptersPanel -> "Chapters"
        ui.showSubtitleOverlay -> "Subtitles"
        ui.showAudioOverlay -> "Audio"
        nuvioCSideOpen120 -> "Queue"
        infoOpen -> "Info"
        else -> null
    }
    LaunchedEffect(controls) { if (controls) NuvioCOsdTrace122.opened("Controls") }
    LaunchedEffect(panel) { panel?.let(NuvioCOsdTrace122::opened) }
}
