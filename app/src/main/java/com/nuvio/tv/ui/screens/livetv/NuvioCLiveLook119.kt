package com.nuvio.tv.ui.screens.livetv

// [fork] Nuvio C round 119: Live TV's background, its travelling highlight, the larger game cards, the list of days and the one
// message at the bottom. Where the highlight goes is unchanged: NuvioCLiveNav.

import android.graphics.BlurMaskFilter
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import coil3.request.transformations
import com.nuvio.tv.NuvioCFeatures
import com.nuvio.tv.core.nuvioc.NuvioCRound118Rules
import com.nuvio.tv.core.nuvioc.NuvioCRound119Rules
import com.nuvio.tv.core.nuvioc.live.NuvioCLiveNav
import com.nuvio.tv.core.nuvioc.live.NuvioCLiveNav.Zone
import com.nuvio.tv.data.nuvioc.live.LiveGame
import com.nuvio.tv.data.nuvioc.live.LiveTeam
import com.nuvio.tv.data.nuvioc.live.NuvioCLiveSports
import com.nuvio.tv.ui.components.LoadingIndicator
import com.nuvio.tv.ui.components.NuvioCFocusMove106
import com.nuvio.tv.ui.components.NuvioCWaitBox119
import com.nuvio.tv.ui.components.NuvioCWaitGroup119
import com.nuvio.tv.ui.theme.NuvioTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest

// ---- the highlight ----

/** Where the highlight stands: the [line] of the list, and inside that line its left edge, width and height. */
internal data class LiveSpot(val line: Float, val x: Dp, val w: Dp, val h: Dp)

/** [spot] is null while the list does not have the highlight. [acrossOnly]: it travels along a line, never from one to the next. */
internal class LiveRing(val radius: Dp, val acrossOnly: Boolean = false, val spot: () -> LiveSpot?)

internal class LiveSpotState {
    private var from by mutableStateOf<LiveSpot?>(null)
    private var to by mutableStateOf<LiveSpot?>(null)
    private val way = Animatable(1f)
    private var landedAt = 0L

    /** Read while drawing. */
    fun now(): LiveSpot? {
        val t = to ?: return null
        val f = from ?: return t
        val p = way.value
        return if (p >= 1f) t else LiveSpot(f.line + (t.line - f.line) * p, lerp(f.x, t.x, p), lerp(f.w, t.w, p), lerp(f.h, t.h, p))
    }

    suspend fun go(target: LiveSpot?, travels: Boolean) {
        val here = now()
        val time = android.os.SystemClock.uptimeMillis()
        val gap = (time - landedAt).coerceAtMost(GLIDE)
        landedAt = time
        if (target == null || here == null || !travels) { from = null; to = target; way.snapTo(1f); return }
        way.snapTo(0f); from = here; to = target
        // a held key: the way takes as long as the time to the next step
        way.animateTo(1f, if (gap < GLIDE) tween(gap.toInt().coerceAtLeast(32), easing = LinearEasing) else tween(GLIDE.toInt(), easing = LinearOutSlowInEasing))
    }

    private companion object { const val GLIDE = 180L }
}

@Composable
internal fun rememberLiveSpot(ring: LiveRing): LiveSpotState {
    val state = remember { LiveSpotState() }
    val now by rememberUpdatedState(ring)
    val context = LocalContext.current
    LaunchedEffect(Unit) { NuvioCFocusMove106.reload(context) } // round 132: also when it was on, the profile may be another one
    LaunchedEffect(Unit) {
        snapshotFlow { now.spot() }.collectLatest { s -> state.go(s, NuvioCFocusMove106.gliding.value && (!now.acrossOnly || s?.line == state.now()?.line)) }
    }
    return state
}

/** The glow under the lines and the ring over them, both just outside the card. [top] = where a line stands now, in px. */
@Composable
internal fun Modifier.liveHighlight(state: LiveSpotState, radius: Dp, top: (Float) -> Float): Modifier = liveHighlight({ state.now() }, radius, top)

@Composable
internal fun Modifier.liveHighlight(ring: () -> LiveSpot?, radius: Dp, top: (Float) -> Float): Modifier {
    val brush = NuvioTheme.focusRing.brush()
    val accent = NuvioTheme.colors.FocusRing
    return drawWithCache {
        val glow = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply { color = accent.copy(alpha = 0.42f).toArgb(); maskFilter = BlurMaskFilter(12.dp.toPx(), BlurMaskFilter.Blur.OUTER) }
        val line = 2.5.dp.toPx(); val r = radius.toPx()
        onDrawWithContent {
            val s = ring()
            // round 131 LIVE_RING_131: a held key outruns the scroll; the ring waits at the edge instead of running over the page
            fun place(s: LiveSpot) = if (NuvioCFeatures.LIVE_RING_131) com.nuvio.tv.core.nuvioc.NuvioCRound131Rules.ringTop(top(s.line), s.h.toPx(), size.height) else top(s.line)
            if (s != null && NuvioCFeatures.POSTER_GLOW) drawIntoCanvas { c ->
                val y = place(s); val x = s.x.toPx()
                c.nativeCanvas.drawRoundRect(x, y, x + s.w.toPx(), y + s.h.toPx(), r, r, glow)
            }
            drawContent()
            if (s != null) drawRoundRect(brush, Offset(s.x.toPx() - line / 2, place(s) - line / 2), Size(s.w.toPx() + line, s.h.toPx() + line), CornerRadius(r + line / 2, r + line / 2), style = Stroke(line))
        }
    }
}

// ---- the background ----

/** Colour and light only: the programme's picture read tiny and blurred once as it loads, or the two colours of a game. */
@Composable
internal fun LiveBackdrop119(vm: NuvioCLiveViewModel) {
    val sports by remember { derivedStateOf { vm.pos.tab == NuvioCLiveNav.SPORTS } }
    if (sports) { if (!NuvioCLiveNav.MATCH) SportsLight(vm) } else {
        val picture = rested(450L) { val p = vm.here(); vm.art?.takeIf { it.first == p?.title }?.second?.backdrop?.ifEmpty { null } ?: p?.icon?.ifEmpty { null } }
        val context = LocalContext.current
        Crossfade(picture, animationSpec = tween(600), label = "liveBackdrop") { url ->
            if (url != null) {
                val small = remember(url) {
                    ImageRequest.Builder(context).data(url.replace("/t/p/w780/", "/t/p/w300/").replace("/t/p/w1280/", "/t/p/w300/")).size(160, 90)
                        .transformations(com.nuvio.tv.ui.util.BlurTransformation(radius = 14, downscale = 1)).crossfade(400).build()
                }
                AsyncImage(small, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop, filterQuality = androidx.compose.ui.graphics.FilterQuality.High)
                Box(Modifier.fillMaxSize().background(SHADE))
            } else Box(Modifier.fillMaxSize())
        }
    }
}
private val SHADE = Brush.verticalGradient(0f to Color.Black.copy(alpha = 0.62f), 0.45f to Color.Black.copy(alpha = 0.78f), 1f to Color.Black.copy(alpha = 0.90f))

@Composable
private fun SportsLight(vm: NuvioCLiveViewModel) {
    val g = rested(300L) { vm.laterGames().getOrNull(vm.pos.later) }
    val left = animateColorAsState(g?.let { ground(it.first) } ?: Color.Transparent, tween(500), label = "liveLeft")
    val right = animateColorAsState(g?.second?.let { ground(it) } ?: g?.let { ground(it.first) } ?: Color.Transparent, tween(500), label = "liveRight")
    Box(Modifier.fillMaxSize().drawBehind {
        fun light(c: Color, x: Float, y: Float, a: Float) = drawRect(Brush.radialGradient(0f to c.copy(alpha = c.alpha * a), 0.72f to c.copy(alpha = 0f), center = Offset(size.width * x, size.height * y), radius = size.width * 0.62f))
        if (NuvioCFeatures.LIVE_BACKDROP_LIGHT_119) { // each light only over the part it reaches (0.72 of its radius)
            val reach = size.width * 0.62f * 0.72f
            fun spot(c: Color, x: Float, y: Float, a: Float) {
                if (c.alpha == 0f) return
                val from = (size.width * x - reach).coerceAtLeast(0f); val to = (size.width * x + reach).coerceAtMost(size.width)
                drawRect(
                    Brush.radialGradient(0f to c.copy(alpha = c.alpha * a), 0.72f to c.copy(alpha = 0f), center = Offset(size.width * x, size.height * y), radius = size.width * 0.62f),
                    topLeft = Offset(from, 0f), size = Size(to - from, (size.height * y + reach).coerceAtMost(size.height))
                )
            }
            spot(left.value, 0.06f, -0.08f, 0.60f); spot(right.value, 0.98f, -0.04f, 0.50f)
            return@drawBehind
        }
        light(left.value, 0.06f, -0.08f, 0.60f); light(right.value, 0.98f, -0.04f, 0.50f)
    })
}

internal fun ground(t: LiveTeam) = Color(NuvioCRound119Rules.ground(t.colour, t.second))

// ---- the message ----

/** Says what is being waited for, once, and only when it takes a moment. */
@Composable
internal fun BoxScope.LiveNotice119(vm: NuvioCLiveViewModel) {
    val busy by vm.repo.busy.collectAsState()
    val text by remember {
        derivedStateOf {
            when {
                vm.pos.tab == NuvioCLiveNav.SPORTS -> vm.finding.takeIf { it > 0 }?.let(NuvioCRound119Rules::finding)
                vm.guideWaits -> "Loading the guide"
                else -> null
            }
        }
    }
    val wanted = text ?: busy?.takeIf { vm.guideBare }?.let { "Loading the guide" }
    var shown by remember { mutableStateOf<String?>(null) }
    var words by remember { mutableStateOf("") }
    LaunchedEffect(wanted) { if (wanted != null) { if (shown == null) delay(450); shown = wanted; words = wanted } else { delay(250); shown = null } }
    AnimatedVisibility(shown != null && vm.message == null, Modifier.align(Alignment.BottomCenter).padding(bottom = 22.dp), enter = fadeIn(tween(200)), exit = fadeOut(tween(200))) {
        Row(Modifier.height(33.dp).clip(RoundedCornerShape(50)).background(Color(0xF01C1D21)).padding(start = 14.dp, end = 17.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            LoadingIndicator(Modifier.size(14.dp))
            Line(words, live(14, FontWeight.Medium, 19), Color.White)
        }
    }
}

// ---- the list of days ----

/** Round 131: where the Day button stands (px, from the left of the window) and where the page begins. */
internal object LiveDayPlace131 { var x by mutableStateOf(0f); var page by mutableStateOf(0f) }

private val DAY_H = 36.dp
private const val DAYS_IN_VIEW = 8

/** Under the Day button; the page itself steps back. [at] = the highlighted day. */
@Composable
internal fun BoxScope.LiveDays119(vm: NuvioCLiveViewModel, at: () -> Int) {
    val beside = NuvioCLiveNav.MATCH // round 131: the button stands beside the tabs
    Box(Modifier.fillMaxSize().onGloballyPositioned { LiveDayPlace131.page = it.positionInRoot().x }.background(Color.Black.copy(alpha = 0.52f)))
    if (!beside) Box(Modifier.offset(x = SIDE, y = 69.dp)) { LivePill(nuvioCLiveDayName(vm.day), on = true, focused = true, icon = NuvioCLiveIcons.down) }
    val shape = RoundedCornerShape(13.dp)
    Column((if (beside) Modifier.offset { IntOffset((LiveDayPlace131.x - LiveDayPlace131.page).toInt(), 57.dp.roundToPx()) } else Modifier.offset(x = SIDE, y = 104.dp)).width(250.dp).clip(shape).background(Color(0xFF14181F)).border(1.dp, Color.White.copy(alpha = 0.16f), shape).padding(top = 6.dp)) {
        LiveList(at, NuvioCLiveNav.DAY_PILLS, DAY_H, DAYS_IN_VIEW, Modifier.fillMaxWidth().height(DAY_H * DAYS_IN_VIEW), top = 0.dp,
            ring = LiveRing(9.dp) { LiveSpot(at().toFloat(), 6.dp, 238.dp, DAY_H) }, clip = true) { i ->
            val here by remember(i) { derivedStateOf { at() == i } }
            Row(Modifier.padding(horizontal = 6.dp).width(238.dp).height(DAY_H).clip(RoundedCornerShape(9.dp)).background(if (here) NuvioTheme.colors.FocusBackground else Color.Transparent).padding(horizontal = 13.dp), verticalAlignment = Alignment.CenterVertically) {
                Line(nuvioCLiveDayName(i), live(14, line = 19), NuvioTheme.colors.TextPrimary, Modifier.weight(1f))
                if (i == vm.day) Icon(NuvioCLiveIcons.tick, null, Modifier.size(14.dp), tint = NuvioTheme.colors.Secondary)
            }
        }
        val more by remember { derivedStateOf { at() < NuvioCLiveNav.DAY_PILLS - DAYS_IN_VIEW / 2 } }
        Box(Modifier.fillMaxWidth().height(22.dp), contentAlignment = Alignment.Center) { if (more) Icon(NuvioCLiveIcons.down, null, Modifier.size(12.dp), tint = Color.White.copy(alpha = 0.6f)) }
    }
}

// ---- the games ----

internal val CARD_W = 285.dp
internal val CARD_H = 162.dp
internal val CARD_GAP = 12.dp
private val CARD_SHAPE = RoundedCornerShape(12.dp)
private val CARD_DARK = Color(0xFF11161F)
private val LIVE_WORD = Color(0xFFFF8080)
private const val GRID_Y = 113

@Composable
internal fun BoxScope.SportsGrid119(vm: NuvioCLiveViewModel, focused: Boolean, hide: Boolean) {
    val at by remember { derivedStateOf { if (vm.pos.zone == Zone.DAYS) vm.pos.pill else -1 } }
    val config by vm.config.collectAsState()
    val games by remember(config.teams) { derivedStateOf { vm.laterGames() } }
    Row(Modifier.offset(x = SIDE, y = 69.dp).width(880.dp).height(29.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
        LivePill(nuvioCLiveDayName(vm.day), on = true, focused = focused && at == NuvioCLiveNav.DAY, icon = NuvioCLiveIcons.down)
        LivePill(listOfNotNull("Filter", if (vm.mine) "My teams" else null, if (hide) "Scores hidden" else null).joinToString(" \u00B7 "), on = vm.mine || hide, focused = focused && at == NuvioCLiveNav.FILTER)
        if (!NuvioCFeatures.SPORTS_PARTS_125) Line(NuvioCRound118Rules.count(games.map { it.state }), live(12), Color(0xFFC3C7CE), Modifier.weight(1f), TextAlign.End)
    }
    if (games.isEmpty()) {
        if (!vm.gamesReady) NuvioCWaitGroup119 {
            Column(Modifier.offset(x = SIDE, y = GRID_Y.dp), verticalArrangement = Arrangement.spacedBy(CARD_GAP)) { repeat(2) { Row(horizontalArrangement = Arrangement.spacedBy(CARD_GAP)) { repeat(NuvioCLiveNav.ACROSS) { NuvioCWaitBox119(Modifier.size(CARD_W, CARD_H), CARD_SHAPE) } } } }
        }
        else Text(if (vm.gamesFailed) "The scores service is not answering. Trying again every half minute." else if (vm.mine) "None of your teams play. Turn off My teams in Filter to see every game." else "No games in your leagues that day. Choose more leagues in Settings, Live TV.", Modifier.offset(x = SIDE, y = 122.dp), style = MaterialTheme.typography.bodyMedium, color = NuvioTheme.colors.TextSecondary)
        return
    }
    if (NuvioCFeatures.SPORTS_PARTS_125) { SportsParts125(vm, games, focused, hide); SportsFoot119(); return }
    val across = NuvioCLiveNav.ACROSS
    val on by rememberUpdatedState(focused)
    val ring = if (!NuvioCFeatures.LIVE_GLIDE_119) null else remember {
        LiveRing(12.dp) { if (!on || vm.pos.zone != Zone.LATER) null else LiveSpot((vm.pos.later / across).toFloat(), 4.dp + (CARD_W + CARD_GAP) * (vm.pos.later % across), CARD_W, CARD_H) }
    }
    val inGrid by remember { derivedStateOf { vm.pos.zone == Zone.LATER } }
    LiveList({ vm.pos.later / across }, (games.size + across - 1) / across, CARD_H + CARD_GAP, 2, Modifier.offset(x = SIDE - 4.dp, y = (GRID_Y - 4).dp).width(888.dp).height((540 - GRID_Y + 4).dp), ring = ring, clip = true) { r ->
        Row(Modifier.padding(horizontal = 4.dp), horizontalArrangement = Arrangement.spacedBy(CARD_GAP)) {
            for (c in 0 until across) games.getOrNull(r * across + c)?.let { g ->
                val here by remember(r, c) { derivedStateOf { vm.pos.later == r * across + c } }
                key(g.id) { GameCard119(vm, g, focused && inGrid && here, hide) }
            }
        }
    }
    SportsFoot119()
}

@Composable
private fun BoxScope.SportsFoot119() {
    val foot = NuvioTheme.colors.Background
    Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(60.dp).background(Brush.verticalGradient(listOf(foot.copy(alpha = 0f), foot.copy(alpha = 0.88f)))))
}

@Composable
internal fun GameCard119(vm: NuvioCLiveViewModel, g: LiveGame, on: Boolean, hide: Boolean) {
    val away = g.second
    val over = g.state == "post"
    val left = remember(g.first) { ground(g.first) }
    val right = remember(away) { away?.let { ground(it) } }
    Box(
        Modifier.size(CARD_W, CARD_H).then(if (on && !NuvioCFeatures.LIVE_GLIDE_119) Modifier.liveRing(true, 12.dp) else Modifier).clip(CARD_SHAPE).drawWithCache {
            // two colours meeting on a slant, dark where they meet
            val lean = size.height * 0.32f
            fun side(c: Color, from: Offset, to: Offset) = Brush.linearGradient(0f to c, 0.52f to c, 1f to c.copy(alpha = 0f), start = from, end = to)
            val a = side(left, Offset(0f, 0f), Offset(size.width * 0.54f, lean * 0.6f))
            val b = right?.let { side(it, Offset(size.width, size.height), Offset(size.width * 0.46f, size.height - lean * 0.6f)) }
            val dim = if (over) 0.45f else 1f
            onDrawBehind { drawRect(CARD_DARK); drawRect(a, alpha = if (right == null) dim * 0.8f else dim); if (b != null) drawRect(b, alpha = dim) }
        }
    ) {
        val ch = vm.gameChannels[g.id]
        // guides cover a few days at most, so from the third day on a missing channel says nothing yet
        val where = when { over || ch == null -> ""; ch.size == 1 -> ch[0].name; ch.isNotEmpty() -> "${ch[0].name} +${ch.size - 1}"; vm.day >= 2 -> ""; else -> "Not on your channels" }
        Row(Modifier.padding(horizontal = 15.dp).padding(top = 10.dp).fillMaxWidth().height(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Line(g.league, live(12, line = 16), Color(0xFFECEEF1), Modifier.widthIn(max = if (where.isEmpty()) 230.dp else 118.dp))
            Box(Modifier.weight(1f))
            if (g.state == "pre" && vm.hasBell(g.start, g.title)) Icon(NuvioCLiveIcons.bell, null, Modifier.padding(horizontal = 6.dp).size(12.dp), tint = Color.White)
            if (where.isNotEmpty()) LiveScroll(where, on, live(12, line = 16), Color(0xFFECEEF1).copy(alpha = if (ch.isNullOrEmpty()) 0.66f else 1f), Modifier.widthIn(max = 128.dp).padding(start = 6.dp))
        }
        val dim = if (over) Modifier.graphicsLayer { alpha = 0.72f } else Modifier
        if (away == null) Column(Modifier.align(Alignment.CenterStart).padding(horizontal = 15.dp).padding(top = 14.dp).then(dim), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Text(g.home.name, style = MaterialTheme.typography.bodyMedium.merge(live(18, FontWeight.SemiBold, 23)), color = Color.White, maxLines = 3, overflow = TextOverflow.Ellipsis)
            Line(if (g.live) (if (hide) "Live" else g.clock) else if (over) "Finished" else nuvioCLiveClock(g.start), live(13, FontWeight.Medium, 17), if (g.live) LIVE_WORD else Color(0xFFECEEF1))
        } else Row(Modifier.padding(horizontal = 8.dp).padding(top = 37.dp).then(dim)) {
            Side119(g.first, on, Modifier.weight(1f))
            Middle119(g, away, hide)
            Side119(away, on, Modifier.weight(1f))
        }
    }
}

@Composable
private fun Side119(t: LiveTeam, on: Boolean, modifier: Modifier) = Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
    Crest119(t)
    LiveScroll(t.short, on, live(14, FontWeight.SemiBold, 19), Color.White, Modifier.padding(top = 8.dp))
}

/** The score or the time, and under it the minute, AM or PM. */
@Composable
private fun Middle119(g: LiveGame, away: LiveTeam, hide: Boolean) = Column(Modifier.width(74.dp).padding(top = 13.dp), horizontalAlignment = Alignment.CenterHorizontally) {
    val pre = g.state == "pre"
    val time = nuvioCLiveClock(g.start).split(' ')
    val big = when { pre -> time[0]; hide -> "v"; else -> "${g.first.score} \u2013 ${away.score}" }
    Line(big, live(if (big.length > 7) 14 else if (big.length > 5) 18 else if (pre) 23 else 25, FontWeight.SemiBold, 29), Color.White)
    val under = when { pre -> time.getOrNull(1).orEmpty(); g.live -> if (hide) "Live" else g.clock; g.state == "post" -> "Finished"; else -> NuvioCLiveSports.safeClock(g) }
    if (under.isNotEmpty()) Line(under, live(12, if (g.live) FontWeight.SemiBold else FontWeight.Normal, 16), if (g.live) LIVE_WORD else Color(0xFFECEEF1))
}

/** The crest made for dark grounds, else the usual one, else the team's letters. */
@Composable
private fun Crest119(t: LiveTeam) {
    val dark = remember(t.logo) { NuvioCRound119Rules.crest(t.logo) }
    var url by remember(t.logo) { mutableStateOf(dark) }
    var shown by remember(t.logo) { mutableStateOf(false) }
    Box(Modifier.size(72.dp), contentAlignment = Alignment.Center) {
        if (!shown) Box(Modifier.size(54.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.12f)), contentAlignment = Alignment.Center) { Line(t.abbr.take(3), live(15, FontWeight.Bold), Color.White) }
        if (url.isNotEmpty()) AsyncImage(url, null, Modifier.fillMaxSize(), contentScale = ContentScale.Fit, onSuccess = { shown = true }, onError = { if (url != t.logo) url = t.logo })
    }
}
