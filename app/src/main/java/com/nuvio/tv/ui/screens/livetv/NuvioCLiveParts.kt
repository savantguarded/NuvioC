package com.nuvio.tv.ui.screens.livetv

// [fork] Nuvio C round 111 LIVE_TV_111: small pieces shared by Live TV's pages.

import android.view.KeyEvent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nuvio.tv.ui.components.PopupButton134 as Button // [fork] round 134: keeps its width in pop-ups
import androidx.tv.material3.ButtonDefaults
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import coil3.compose.AsyncImage
import com.nuvio.tv.core.nuvioc.live.LiveChannel
import com.nuvio.tv.core.nuvioc.live.LiveProgram
import com.nuvio.tv.data.nuvioc.live.LiveTeam
import com.nuvio.tv.ui.components.NuvioDialog
import com.nuvio.tv.ui.screens.detail.requestFocusAfterFrames
import com.nuvio.tv.ui.theme.NuvioTheme
import kotlinx.coroutines.flow.collectLatest
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.floor
import kotlin.math.roundToInt

internal object NuvioCLiveTime { var h24 = false }

private val H12 = DateTimeFormatter.ofPattern("h:mm a", Locale.ENGLISH)
private val H12_BARE = DateTimeFormatter.ofPattern("h:mm", Locale.ENGLISH)
private val H24 = DateTimeFormatter.ofPattern("HH:mm", Locale.ENGLISH)
internal fun nuvioCLiveClock(ms: Long): String = Instant.ofEpochMilli(ms).atZone(ZoneId.systemDefault()).format(if (NuvioCLiveTime.h24) H24 else H12)
/** "" today, "Tomorrow ", the weekday after that, and with its date from a week on. */
internal fun nuvioCLiveDay(ms: Long): String {
    val d = Instant.ofEpochMilli(ms).atZone(ZoneId.systemDefault()).toLocalDate(); val today = java.time.LocalDate.now()
    return when (d) { today -> ""; today.plusDays(1) -> "Tomorrow "; else -> d.format(DateTimeFormatter.ofPattern(if (d < today.plusDays(7)) "EEEE" else "EEEE d MMMM", Locale.ENGLISH)) + " " }
}
internal fun nuvioCLiveRange(p: LiveProgram): String =
    (if (NuvioCLiveTime.h24) nuvioCLiveClock(p.start) else Instant.ofEpochMilli(p.start).atZone(ZoneId.systemDefault()).format(H12_BARE)) + " \u2013 " + nuvioCLiveClock(p.end)
internal fun nuvioCLiveLeft(end: Long, now: Long): String = ((end - now + 59_999) / 60_000).coerceAtLeast(0).let { m -> if (m >= 60) "${m / 60}h ${m % 60}m left" else "${m}m left" }
internal fun nuvioCLiveDone(p: LiveProgram, now: Long): Float = ((now - p.start).toFloat() / (p.end - p.start).coerceAtLeast(1)).coerceIn(0f, 1f)

internal fun live(size: Int, weight: FontWeight = FontWeight.Normal, line: Int = (size * 1.3f).roundToInt()) = TextStyle(fontSize = size.sp, lineHeight = line.sp, fontWeight = weight)

/** One line, cut with an ellipsis. */
@Composable
internal fun Line(text: String, style: TextStyle, color: Color, modifier: Modifier = Modifier, align: TextAlign? = null) =
    Text(text, modifier, style = MaterialTheme.typography.bodyMedium.merge(style), color = color, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis, textAlign = align)

/** The app's focus ring, drawn just outside; what sits on top must be opaque. */
@Composable
internal fun Modifier.liveRing(on: Boolean, radius: Dp): Modifier {
    if (!on) return this
    val brush = NuvioTheme.focusRing.brush()
    return drawBehind {
        val o = 2.5.dp.toPx(); val r = radius.toPx() + o
        drawRoundRect(brush, Offset(-o, -o), Size(size.width + 2 * o, size.height + 2 * o), CornerRadius(r, r))
    }
}

@Composable
internal fun Modifier.liveCard(on: Boolean, radius: Dp, fill: Color): Modifier = liveRing(on, radius).clip(RoundedCornerShape(radius)).background(fill)

@Composable
internal fun ChannelTile(ch: LiveChannel, width: Dp, height: Dp, modifier: Modifier = Modifier) {
    var shown by remember(ch.logo) { mutableStateOf(false) }
    Box(modifier.size(width, height).clip(RoundedCornerShape(6.dp)).background(Color(0xFF1D2530)), contentAlignment = Alignment.Center) {
        if (!shown) {
            val short = remember(ch.name) { com.nuvio.tv.core.nuvioc.NuvioCRound117Rules.initials(ch.name) }
            Text(short, style = MaterialTheme.typography.bodyMedium.merge(live((height.value * 0.3f).roundToInt().coerceIn(7, 20), FontWeight.SemiBold)), color = Color(0xFFC9D0DA), maxLines = 1)
        }
        if (ch.logo.isNotEmpty()) AsyncImage(model = ch.logo, contentDescription = null, contentScale = ContentScale.Fit, onSuccess = { shown = true }, modifier = Modifier.fillMaxSize().padding(horizontal = 5.dp, vertical = 3.dp))
    }
}

@Composable
internal fun TeamDisc(t: LiveTeam, size: Dp) {
    var shown by remember(t.logo) { mutableStateOf(false) }
    val fill = remember(t.colour) { t.colour.toLongOrNull(16)?.let { Color(0xFF000000 or it) } ?: Color(0xFF2B3442) }
    Box(Modifier.size(size), contentAlignment = Alignment.Center) {
        if (!shown) Box(Modifier.fillMaxSize().clip(CircleShape).background(fill), contentAlignment = Alignment.Center) {
            Line(t.abbr.take(3), live((size.value * 0.3f).roundToInt().coerceAtLeast(7), FontWeight.Bold), if (fill.red * 0.3f + fill.green * 0.59f + fill.blue * 0.11f > 0.6f) Color.Black else Color.White)
        }
        if (t.logo.isNotEmpty()) AsyncImage(model = t.logo, contentDescription = null, contentScale = ContentScale.Fit, onSuccess = { shown = true }, modifier = Modifier.fillMaxSize())
    }
}

@Composable
internal fun LiveTag(text: String, fill: Color = Color(0x24FFFFFF), color: Color = Color(0xFFE3E7EC)) =
    Text(text, Modifier.clip(RoundedCornerShape(3.dp)).background(fill).padding(horizontal = 5.dp, vertical = 0.5.dp), style = MaterialTheme.typography.bodyMedium.merge(live(10, FontWeight.SemiBold, 13)), color = color, maxLines = 1)

@Composable
internal fun LiveBar(done: Float, modifier: Modifier = Modifier, thick: Dp = 3.dp) = Box(modifier.height(thick).clip(CircleShape).background(Color(0x2EFFFFFF))) {
    Box(Modifier.fillMaxHeight().fillMaxWidth(done).clip(CircleShape).background(NuvioTheme.colors.Secondary))
}

/**
 * A list that draws only what is on screen and keeps the highlighted row near the middle. It takes no focus of its own: the page
 * holds one place, so rows can come and go without the highlight ever getting lost.
 */
@Composable
internal fun LiveList(index: () -> Int, count: Int, pitch: Dp, visible: Int, modifier: Modifier = Modifier, across: Boolean = false, top: Dp = 4.dp, id: (Int) -> Any = { it }, ring: LiveRing? = null, clip: Boolean = false, row: @Composable BoxScope.(Int) -> Unit) {
    if (com.nuvio.tv.NuvioCFeatures.LIVE_MOTION_133) { // [fork] round 133
        val total by rememberUpdatedState(count)
        val fits by rememberUpdatedState(visible)
        val motion = rememberLiveMotion133({ com.nuvio.tv.core.nuvioc.NuvioCRound133Rules.aim(false, 0f, index(), count, visible) }, { fits.toFloat() }, { ring?.spot?.invoke() }) { gliding, now -> com.nuvio.tv.core.nuvioc.NuvioCRound133Rules.aim(gliding, now, index(), total, fits) }
        val first by remember { derivedStateOf { floor(motion.at).toInt() } }
        val density = androidx.compose.ui.platform.LocalDensity.current.density
        val lit = if (ring == null) modifier else modifier.liveHighlight({ motion.ring() }, ring.radius) { line -> (line * pitch.value + top.value) * density }
        Box(if (clip) lit.clipToBounds() else lit) {
            for (i in maxOf(0, first - 1)..minOf(count - 1, first + visible + 1)) key(id(i)) {
                Box(Modifier.offset { ((i - motion.at) * pitch.toPx() + top.toPx()).roundToInt().let { if (across) IntOffset(it, 0) else IntOffset(0, it) } }) { row(i) }
            }
        }
        return
    }
    val where by rememberUpdatedState(index)
    val total by rememberUpdatedState(count)
    val fits by rememberUpdatedState(visible)
    val at = remember { Animatable((index() - visible / 2).coerceIn(0, maxOf(0, count - visible)).toFloat()) }
    // round 112: one movement that keeps its speed while the target moves on, instead of a new eased one for every step
    LaunchedEffect(Unit) {
        snapshotFlow { (where() - fits / 2).coerceIn(0, maxOf(0, total - fits)).toFloat() }.collectLatest { target ->
            if (kotlin.math.abs(at.value - target) > fits) at.snapTo(target) else at.animateTo(target, spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 420f, visibilityThreshold = 0.004f))
        }
    }
    val first by remember { derivedStateOf { floor(at.value).toInt() } }
    val density = androidx.compose.ui.platform.LocalDensity.current
    // round 119: the highlight is drawn by the list, outside the edge its lines are cut at
    val lit = if (ring == null) modifier else { val spot = rememberLiveSpot(ring); modifier.liveHighlight(spot, ring.radius) { line -> (line - at.value) * pitch.value * density.density + top.value * density.density } }
    Box(if (clip) lit.clipToBounds() else lit) {
        for (i in maxOf(0, first - 1)..minOf(count - 1, first + visible + 1)) key(id(i)) {
            Box(Modifier.offset { ((i - at.value) * pitch.toPx() + top.toPx()).roundToInt().let { if (across) IntOffset(it, 0) else IntOffset(0, it) } }) { row(i) }
        }
    }
}

// ---- the menu every "hold OK" and player button opens ----

internal data class LiveOption(val name: String, val detail: String = "", val current: Boolean = false, val keepOpen: Boolean = false, val run: () -> Unit)

@Composable
internal fun LiveMenu(title: String, subtitle: String?, options: List<LiveOption>, onDismiss: () -> Unit, width: Dp = 380.dp, head: (@Composable () -> Unit)? = null) {
    val first = remember { FocusRequester() }
    val start = remember { options.indexOfFirst { it.current }.coerceAtLeast(0) }
    val list = rememberLazyListState(maxOf(0, start - 2))
    LaunchedEffect(Unit) { first.requestFocusAfterFrames() }
    NuvioDialog(onDismiss = onDismiss, title = title, subtitle = subtitle, width = width, contentSpacing = NuvioTheme.spacing.sm) {
        head?.invoke()
        LazyColumn(state = list, modifier = Modifier.fillMaxWidth().heightIn(max = 340.dp), verticalArrangement = Arrangement.spacedBy(6.dp), contentPadding = androidx.compose.foundation.layout.PaddingValues(vertical = 4.dp)) {
            itemsIndexed(options) { i, o ->
                Button(
                    onClick = { if (!o.keepOpen) onDismiss(); o.run() }, modifier = Modifier.fillMaxWidth().then(if (i == start) Modifier.focusRequester(first) else Modifier),
                    shape = ButtonDefaults.shape(RoundedCornerShape(10.dp)), scale = ButtonDefaults.scale(focusedScale = 1f),
                    colors = ButtonDefaults.colors(containerColor = NuvioTheme.colors.BackgroundCard, contentColor = NuvioTheme.colors.TextPrimary)
                ) {
                    androidx.compose.foundation.layout.Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) { Column(Modifier.weight(1f)) {
                        Text(o.name, style = MaterialTheme.typography.bodyMedium, fontWeight = if (o.current) FontWeight.SemiBold else FontWeight.Normal, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        if (o.detail.isNotEmpty()) Text(o.detail, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                        if (o.current) androidx.tv.material3.Icon(NuvioCLiveIcons.tick, null, Modifier.padding(start = 10.dp).size(17.dp), tint = NuvioTheme.colors.Secondary) // round 116
                    }
                }
            }
        }
    }
}

// ---- keys ----

private const val HELD_STEP_MS = 75L

/** [value] once it has stood still for [ms]; the first one at once. For what is slow to draw beside a list that is running. */
@Composable
internal fun <T> rested(ms: Long = 170L, value: () -> T): T {
    val now by rememberUpdatedState(value)
    var shown by remember { mutableStateOf(value()) }
    LaunchedEffect(Unit) { snapshotFlow { now() }.collectLatest { v -> if (v != shown) { kotlinx.coroutines.delay(ms); shown = v } } }
    return shown
}

/** Tells a press of OK from a hold, and ignores a key let go here that was pressed on the page before. */
internal class LiveKeys(private val tall: () -> Boolean = { false }) { // [tall] round 133: rows as high as posters, at Home's pace
    private var steppedAt = 0L
    /** Round 112: a held key moves at one steady pace, whatever the remote sends. */
    private fun step(e: KeyEvent, held: Boolean, go: () -> Boolean): Boolean {
        if (held && e.eventTime - steppedAt < if (tall()) (if (e.keyCode == KeyEvent.KEYCODE_DPAD_UP || e.keyCode == KeyEvent.KEYCODE_DPAD_DOWN) 112L else 80L) else HELD_STEP_MS.toLong()) return true
        steppedAt = e.eventTime
        return go()
    }
    private var down = false
    private var done = false

    fun on(e: KeyEvent, move: (dx: Int, dy: Int, held: Boolean) -> Boolean, ok: () -> Unit, hold: () -> Unit, other: (Int) -> Boolean = { false }): Boolean {
        val held = e.repeatCount > 0
        when (e.keyCode) {
            KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER, KeyEvent.KEYCODE_NUMPAD_ENTER -> {
                if (e.action == KeyEvent.ACTION_DOWN) {
                    if (!held) { down = true; done = false } else if (down && !done && e.eventTime - e.downTime >= 500) { done = true; hold() }
                } else if (e.action == KeyEvent.ACTION_UP) { if (down && !done) ok(); down = false }
                return true
            }
        }
        if (e.action != KeyEvent.ACTION_DOWN) return false
        return when (e.keyCode) {
            KeyEvent.KEYCODE_DPAD_LEFT -> step(e, held) { move(-1, 0, held) }
            KeyEvent.KEYCODE_DPAD_RIGHT -> step(e, held) { move(1, 0, held) }
            KeyEvent.KEYCODE_DPAD_UP -> step(e, held) { move(0, -1, held) }
            KeyEvent.KEYCODE_DPAD_DOWN -> step(e, held) { move(0, 1, held) }
            KeyEvent.KEYCODE_MENU -> { if (!held) hold(); true }
            else -> if (held) false else other(e.keyCode)
        }
    }
}

// ---- icons ----

internal object NuvioCLiveIcons {
    private fun make(name: String, strokes: List<String> = emptyList(), fills: List<String> = emptyList()): ImageVector =
        ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f).apply {
            strokes.forEach { addPath(PathParser().parsePathString(it).toNodes(), stroke = SolidColor(Color.Black), strokeLineWidth = 2f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) }
            fills.forEach { addPath(PathParser().parsePathString(it).toNodes(), fill = SolidColor(Color.Black)) }
        }.build()

    /** The sidebar's: a set with its aerial, filled like the others. */
    val tv by lazy { make("NuvioCLive", listOf("M8,3l4,4l4,-4"), listOf("M4.5,7h15a2,2 0 0 1 2,2v9a2,2 0 0 1 -2,2h-15a2,2 0 0 1 -2,-2v-9a2,2 0 0 1 2,-2z")) }
    /** Round 132: Sports in the sidebar. */
    val ball by lazy { make("ball", listOf("M12,3a9,9 0 1 1 0,18a9,9 0 1 1 0,-18zM12,3v4.5M12,7.5l4.3,3.1l-1.6,5.1h-5.4l-1.6,-5.1zM16.3,10.6l4.2,-1.4M14.7,15.7l2.7,3.6M9.3,15.7l-2.7,3.6M7.7,10.6l-4.2,-1.4")) }
    val list by lazy { make("list", listOf("M8,6h13M8,12h13M8,18h13M3.5,6h0.01M3.5,12h0.01M3.5,18h0.01")) }
    /** Round 125: three bars, the channel that is playing. */
    val playing by lazy { make("playing", fills = listOf("M4.5,11h1a1.5,1.5 0 0 1 1.5,1.5v7a1.5,1.5 0 0 1 -1.5,1.5h-1a1.5,1.5 0 0 1 -1.5,-1.5v-7a1.5,1.5 0 0 1 1.5,-1.5zM11.5,4h1a1.5,1.5 0 0 1 1.5,1.5v14a1.5,1.5 0 0 1 -1.5,1.5h-1a1.5,1.5 0 0 1 -1.5,-1.5v-14a1.5,1.5 0 0 1 1.5,-1.5zM18.5,8h1a1.5,1.5 0 0 1 1.5,1.5v10a1.5,1.5 0 0 1 -1.5,1.5h-1a1.5,1.5 0 0 1 -1.5,-1.5v-10a1.5,1.5 0 0 1 1.5,-1.5z")) }
    val tick by lazy { make("tick", listOf("M5,12.5l4.5,4.5l9.5,-9.5")) }
    val down by lazy { make("down", listOf("M6,9l6,6l6,-6")) }
    val search by lazy { make("search", listOf("M11,4.5a6.5,6.5 0 1 1 0,13a6.5,6.5 0 1 1 0,-13zM16,16l4.5,4.5")) }
    val playlist by lazy { make("playlist", listOf("M4,6h16M4,12h10M4,18h7M17,13v7M14,17l3,3l3,-3")) }
    val grid by lazy { make("grid", listOf("M5,4h14a2,2 0 0 1 2,2v12a2,2 0 0 1 -2,2h-14a2,2 0 0 1 -2,-2v-12a2,2 0 0 1 2,-2zM3,10h18M9,10v10")) }
    val multi by lazy { make("multi", listOf("M4,4h6v6h-6zM14,4h6v6h-6zM4,14h6v6h-6zM14,14h6v6h-6z")) }
    val versions by lazy { make("versions", listOf("M12,3l9,5l-9,5l-9,-5zM3,13l9,5l9,-5")) }
    val audio by lazy { make("audio", listOf("M4,9v6h4l5,4v-14l-5,4zM17,9a4,4 0 0 1 0,6")) }
    val captions by lazy { make("captions", listOf("M5,5h14a2,2 0 0 1 2,2v10a2,2 0 0 1 -2,2h-14a2,2 0 0 1 -2,-2v-10a2,2 0 0 1 2,-2zM7,15h5M15,15h2M7,11h2M12,11h5")) }
    val shape by lazy { make("shape", listOf("M3,9v-4h4M21,9v-4h-4M3,15v4h4M21,15v4h-4")) }
    val sleep by lazy { make("sleep", listOf("M20,14.5a8,8 0 1 1 -10.5,-10.5a6.5,6.5 0 0 0 10.5,10.5z")) }
    private const val STAR = "M12,3l2.7,5.9l6.3,0.7l-4.7,4.3l1.3,6.3l-5.6,-3.2l-5.6,3.2l1.3,-6.3l-4.7,-4.3l6.3,-0.7z"
    val star by lazy { make("star", listOf(STAR)) }
    val starOn by lazy { make("starOn", listOf(STAR), listOf(STAR)) }
    val info by lazy { make("info", listOf("M12,3a9,9 0 1 1 0,18a9,9 0 1 1 0,-18zM12,11v5.5M12,7.6h0.01")) }
    val bell by lazy { make("bell", fills = listOf("M12,22a2.2,2.2 0 0 0 2.2,-2.2h-4.4a2.2,2.2 0 0 0 2.2,2.2zM18.5,16v-5a6.5,6.5 0 0 0 -5,-6.3v-0.7a1.5,1.5 0 0 0 -3,0v0.7a6.5,6.5 0 0 0 -5,6.3v5l-2,2v1h17v-1z")) }
}
