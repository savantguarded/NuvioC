package com.nuvio.tv.ui.screens.livetv

// [fork] Nuvio C round 131 SPORTS_MATCH_131 (board 1A of canvas "Nuvio C: Round 131"): Sports with the highlighted game across the
// top, in the two teams' colours, and the day's games as small score cards below, four across, under Live, Later and Finished.
// The top takes no focus: its button says what OK does on the card. Nothing on it is blurred and nothing moves by itself.

import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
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
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import com.nuvio.tv.core.nuvioc.NuvioCRound119Rules
import com.nuvio.tv.core.nuvioc.NuvioCRound125Rules
import com.nuvio.tv.core.nuvioc.NuvioCRound131Rules
import com.nuvio.tv.core.nuvioc.NuvioCRound131Rules.GameKey
import com.nuvio.tv.core.nuvioc.live.NuvioCLiveNav
import com.nuvio.tv.core.nuvioc.live.NuvioCLiveNav.Zone
import com.nuvio.tv.data.nuvioc.live.LiveGame
import com.nuvio.tv.data.nuvioc.live.LiveTeam
import com.nuvio.tv.data.nuvioc.live.NuvioCLiveSports
import com.nuvio.tv.ui.components.NuvioCWaitBox119
import com.nuvio.tv.ui.components.NuvioCWaitGroup119
import com.nuvio.tv.ui.theme.NuvioTheme
import kotlinx.coroutines.flow.collectLatest
import kotlin.math.roundToInt

private val BAND_H = 320.dp
private const val TOP = 276
private const val VIEW = 540 - TOP
private const val W = 212
private const val H = 88
private const val GAP = 10
private const val HEAD = 25
private const val FOOT = 26 // what the shade at the bottom covers
private val CARD = Color(0xFF141922)
private val CARD_ON = Color(0xFF262C37)
private val SOFT = Color(0xFFC3C8D0)
private val RED = Color(0xFFFF8080)

/** What OK does on [g]; the page's key and the button on top both ask here. */
internal fun gameKey131(vm: NuvioCLiveViewModel, g: LiveGame): GameKey = if (g.allDay && vm.day > 0) GameKey.NOTHING else NuvioCRound131Rules.gameKey(g.state, !g.allDay && g.start > vm.now, vm.gameChannels[g.id]?.size)

@Composable
internal fun BoxScope.SportsMatch131(vm: NuvioCLiveViewModel, focused: Boolean, hide: Boolean) {
    val config by vm.config.collectAsState()
    val games by remember(config.teams) { derivedStateOf { vm.laterGames() } }
    if (games.isEmpty()) {
        if (!vm.gamesReady) NuvioCWaitGroup119 {
            NuvioCWaitBox119(Modifier.offset(x = SIDE, y = 74.dp).size(880.dp, 180.dp), RoundedCornerShape(14.dp))
            Row(Modifier.offset(x = SIDE, y = (TOP + HEAD).dp), horizontalArrangement = Arrangement.spacedBy(GAP.dp)) { repeat(NuvioCLiveNav.ACROSS) { NuvioCWaitBox119(Modifier.size(W.dp, H.dp), RoundedCornerShape(10.dp)) } }
        }
        else Text(
            if (vm.gamesFailed) "The scores service is not answering. Trying again every half minute." else if (vm.mine) "None of your teams play. Turn off My teams in Filter to see every game." else "No games in your leagues that day. Choose more leagues in Settings, Live TV.",
            Modifier.offset(x = SIDE, y = 84.dp), style = MaterialTheme.typography.bodyMedium, color = NuvioTheme.colors.TextSecondary
        )
        return
    }
    Band(vm, hide)
    Cards(vm, games, focused, hide)
    val foot = NuvioTheme.colors.Background
    Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(34.dp).background(Brush.verticalGradient(listOf(foot.copy(alpha = 0f), foot))))
}

/** A game without a time: only its day. */
internal fun nuvioCLiveWhen133(g: LiveGame): String = nuvioCLiveDay(g.start).trim().ifEmpty { "Today" }

private fun over133(g: LiveGame) = if (g.away == null || g.leagueId.startsWith("tennis") || g.leagueId.startsWith("cricket")) "Finished" else "Full time"

/** The Day button's words, short enough for the line of the tabs; the list under it has the whole date. */
internal fun nuvioCLiveDayShort131(i: Int): String = when (i) { 0 -> "Today"; 1 -> "Tomorrow"; else -> java.time.LocalDate.now().plusDays(i.toLong()).format(SHORT_DAY) }
private val SHORT_DAY = java.time.format.DateTimeFormatter.ofPattern("EEE d MMM", java.util.Locale.ENGLISH)

// ---- the game on top ----

@Composable
private fun Band(vm: NuvioCLiveViewModel, hide: Boolean) {
    // the first one at once, then only where the highlight comes to rest; a new score of the same game changes in place
    val id = rested(160L) { vm.laterGames().getOrNull(vm.pos.later)?.id }
    val g = vm.games.firstOrNull { it.id == id } ?: return
    val page = NuvioTheme.colors.Background
    val left = animateColorAsState(ground(g.first), tween(260), label = "bandLeft")
    val right = animateColorAsState(ground(g.second ?: g.first), tween(260), label = "bandRight")
    Box(Modifier.fillMaxWidth().height(BAND_H).clipToBounds().drawWithCache {
        val slant = Path().apply { moveTo(0f, 0f); lineTo(size.width * 0.55f, 0f); lineTo(size.width * 0.45f, size.height); lineTo(0f, size.height); close() }
        // dark under the tabs and towards the cards, and gone into the page at the foot
        val shade = Brush.verticalGradient(0f to page.copy(alpha = 0.50f), 0.26f to page.copy(alpha = 0.12f), 0.56f to page.copy(alpha = 0.20f), 0.82f to page.copy(alpha = 0.80f), 1f to page)
        onDrawWithContent { drawRect(right.value); drawPath(slant, left.value); drawContent(); drawRect(shade) }
    }) {
        Crossfade(g.id, animationSpec = tween(220), label = "bandCrests") { shown ->
            val it = vm.games.firstOrNull { x -> x.id == shown } ?: return@Crossfade
            Box(Modifier.fillMaxSize()) {
                if (it.second != null) {
                    Crest(it.first, 360.dp, Modifier.offset(x = (-75).dp, y = 10.dp).graphicsLayer { alpha = 0.13f }, letters = false)
                    Crest(it.second!!, 360.dp, Modifier.align(Alignment.TopEnd).offset(x = 75.dp, y = 10.dp).graphicsLayer { alpha = 0.13f }, letters = false)
                }
            }
        }
    }
    Crossfade(g.id, animationSpec = tween(220), label = "bandWords") { shown ->
        val it = vm.games.firstOrNull { x -> x.id == shown } ?: return@Crossfade
        Box(Modifier.fillMaxWidth().height(BAND_H)) { Words(vm, it, hide) }
    }
}

@Composable
private fun BoxScope.Words(vm: NuvioCLiveViewModel, g: LiveGame, hide: Boolean) {
    val pre = g.state == "pre"
    val over = g.state == "post"
    val time = nuvioCLiveClock(g.start).split(' ')
    val under = when { g.live -> if (hide) "Live" else g.clock; over -> over133(g); else -> listOf(nuvioCLiveDay(g.start).trim(), time.getOrNull(1).orEmpty()).filter { it.isNotEmpty() }.joinToString(", ") }
    val away = g.second
    if (away == null) Column(Modifier.align(Alignment.TopCenter).padding(top = 84.dp).width(700.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Line(g.league, live(14, FontWeight.Medium, 18), Color.White)
        Text(g.home.name, style = MaterialTheme.typography.bodyMedium.merge(live(34, FontWeight.SemiBold, 40)), color = Color.White, maxLines = 2, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
        Under(g.live, if (pre && g.allDay) nuvioCLiveWhen133(g) else if (pre) (nuvioCLiveDay(g.start) + nuvioCLiveClock(g.start)) else under)
    } else Row(Modifier.padding(horizontal = SIDE).padding(top = 74.dp).fillMaxWidth().height(136.dp), verticalAlignment = Alignment.CenterVertically) {
        Side(g.first, first = true, Modifier.weight(1f))
        Column(Modifier.width(240.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Line(g.league, live(14, FontWeight.Medium, 18), Color.White)
            val big = when { pre -> time[0]; hide -> "v"; else -> "${g.first.score} \u2013 ${away.score}" }
            Line(big, live(com.nuvio.tv.core.nuvioc.NuvioCRound133Rules.scoreSize(big), FontWeight.Bold, 80), Color.White)
            Under(g.live, under)
        }
        Side(away, first = false, Modifier.weight(1f))
    }
    val channels = vm.gameChannels[g.id].orEmpty()
    val key = gameKey131(vm, g)
    val new = com.nuvio.tv.NuvioCFeatures.SPORTS_OK_132 // round 132: OK opens the game's channels
    val words = if (new && key == GameKey.WATCH) "Watch" else if (new && key == GameKey.REMIND) "Reminder and channels" else when (key) {
        GameKey.WATCH -> "Watch on ${channels.first().name}"
        GameKey.SEARCHING -> "Finding the channel"
        GameKey.PICK -> "Pick the channel"
        GameKey.REMIND -> if (vm.hasBell(g.start, g.title)) "Remove reminder" else "Remind me"
        GameKey.NOTHING -> return
    }
    val beside = when {
        new && key == GameKey.WATCH -> if (channels.size == 1) "On ${channels.first().name}" else "${channels.size} of your channels show it"
        new && key == GameKey.REMIND && vm.hasBell(g.start, g.title) -> "Reminder set"
        key == GameKey.WATCH && channels.size > 1 -> if (channels.size == 2) "or 1 more channel, hold OK" else "or ${channels.size - 1} more channels, hold OK"
        key == GameKey.REMIND && channels.isNotEmpty() -> "On ${channels.first().name}"
        key == GameKey.PICK -> "Not found on your channels"
        else -> ""
    }
    Row(Modifier.align(Alignment.TopCenter).padding(top = 222.dp).height(32.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(Modifier.height(32.dp).clip(CircleShape).background(Color.White).padding(horizontal = 15.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            if (key == GameKey.REMIND) Icon(NuvioCLiveIcons.bell, null, Modifier.size(13.dp), tint = Color(0xFF0B0D12))
            Line(words, live(13, FontWeight.SemiBold, 17), Color(0xFF0B0D12), Modifier.widthIn(max = 380.dp))
        }
        if (beside.isNotEmpty()) Line(beside, live(13, line = 17), Color(0xFFECEEF1), Modifier.widthIn(max = 320.dp))
    }
}

@Composable
private fun Under(live: Boolean, text: String) = Row(Modifier.height(18.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
    if (live) Box(Modifier.size(7.dp).background(Color(0xFFFF4D4D), CircleShape))
    Line(text, live(14, FontWeight.SemiBold, 18), Color.White)
}

@Composable
private fun Side(t: LiveTeam, first: Boolean, modifier: Modifier) = Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp, if (first) Alignment.End else Alignment.Start)) {
    val size = NuvioCRound131Rules.nameSize(t.short)
    val name = @Composable { m: Modifier -> Text(t.short, m, style = MaterialTheme.typography.bodyMedium.merge(live(size, FontWeight.SemiBold)), color = Color.White, maxLines = 2, overflow = TextOverflow.Ellipsis, textAlign = if (first) TextAlign.End else TextAlign.Start) }
    if (first) name(Modifier.weight(1f))
    Crest(t, 104.dp)
    if (!first) name(Modifier.weight(1f))
}

/** The crest made for dark grounds, else the usual one, else the team's letters. One size is read for every use, so it is decoded once. */
@Composable
private fun Crest(t: LiveTeam, size: Dp, modifier: Modifier = Modifier, letters: Boolean = true) {
    val context = LocalContext.current
    var url by remember(t.logo) { mutableStateOf(NuvioCRound119Rules.crest(t.logo)) }
    var shown by remember(t.logo) { mutableStateOf(false) }
    Box(modifier.size(size), contentAlignment = Alignment.Center) {
        if (!shown && letters) Box(Modifier.size(size * 0.8f).clip(CircleShape).background(Color.White.copy(alpha = 0.12f)), contentAlignment = Alignment.Center) { Line(t.abbr.take(3), live((size.value * 0.24f).roundToInt().coerceAtLeast(8), FontWeight.Bold), Color.White) }
        val small = size <= 30.dp
        val request = remember(url) { ImageRequest.Builder(context).data(url).size(if (small) 64 else 240).build() }
        if (url.isNotEmpty()) AsyncImage(request, null, Modifier.fillMaxSize(), contentScale = ContentScale.Fit, onSuccess = { shown = true }, onError = { if (url != t.logo) url = t.logo })
    }
}

// ---- the cards ----

/** The lines with where each begins, in dp from the top of the list. */
private class Lines131(val lines: List<NuvioCRound125Rules.Line>) {
    val tops: List<Int>
    val height: Int
    init {
        var y = 0
        tops = lines.mapIndexed { i, l -> if (l.heading != null && i > 0) y += 1; y.also { y += if (l.heading != null) HEAD else H + GAP } }
        height = y
    }
    fun of(game: Int): Int = lines.indexOfFirst { it.heading == null && game >= it.first && game < it.first + it.size }
}

@Composable
private fun Cards(vm: NuvioCLiveViewModel, games: List<LiveGame>, focused: Boolean, hide: Boolean) {
    val states = games.map { it.state }
    val all = remember(states) {
        val l = NuvioCRound125Rules.lines(states, NuvioCLiveNav.ACROSS)
        Lines131(if (l.count { it.heading != null } == 1 && l[0].heading == "Later") l.drop(1) else l)
    }
    val now by rememberUpdatedState(all)
    val on by rememberUpdatedState(focused)
    val density = LocalDensity.current.density
    val ring = remember {
        LiveRing(10.dp) {
            val l = now; val i = l.of(vm.pos.later)
            if (!on || vm.pos.zone != Zone.LATER || i < 0) null
            else LiveSpot(l.tops[i].toFloat(), (4 + (W + GAP) * (vm.pos.later - l.lines[i].first)).dp, W.dp, H.dp)
        }
    }
    val one = com.nuvio.tv.NuvioCFeatures.LIVE_MOTION_133
    // [fork] round 133 LIVE_MOTION_133: list and ring on one clock, by Focus movement
    val motion = if (one) rememberLiveMotion133({ 0f }, { VIEW * 2f }, ring.spot) { gliding, was ->
        val l = now; val i = l.of(vm.pos.later)
        if (vm.pos.zone != Zone.LATER || i < 0) 0f
        else if (!gliding && com.nuvio.tv.NuvioCFeatures.SPORTS_FIXED_134) com.nuvio.tv.core.nuvioc.NuvioCRound133Rules.standing(l.tops[i].toFloat(), l.tops[l.of(0)].toFloat())
        else com.nuvio.tv.core.nuvioc.NuvioCRound133Rules.aim(
            gliding, was, (if (l.lines.getOrNull(i - 1)?.heading != null) l.tops[i - 1] else l.tops[i] - 10).toFloat(), (l.tops[i] + H + FOOT).toFloat(), (l.height + FOOT - GAP).toFloat(), VIEW.toFloat()
        )
    } else null
    val spring131 = remember { Animatable(0f) }
    if (!one) LaunchedEffect(Unit) {
        var aim = 0f
        snapshotFlow { Triple(now, vm.pos.zone == Zone.LATER, vm.pos.later) }.collectLatest { (l, inside, game) ->
            val i = l.of(game)
            if (!inside || i < 0) aim = 0f
            else {
                val top = if (l.lines.getOrNull(i - 1)?.heading != null) l.tops[i - 1] else l.tops[i] - 10 // a part's first row brings its heading along
                val foot = l.tops[i] + H + FOOT
                if (top < aim) aim = top.toFloat() else if (foot > aim + VIEW) aim = (foot - VIEW).toFloat()
            }
            aim = aim.coerceIn(0f, maxOf(0, l.height + FOOT - GAP - VIEW).toFloat())
            spring131.animateTo(aim, spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 420f, visibilityThreshold = 0.2f))
        }
    }
    val at = remember { { motion?.at ?: spring131.value } }
    val spot = if (one) null else rememberLiveSpot(ring)
    val seen by remember { derivedStateOf { val l = now; val y = at(); l.lines.indices.filter { l.tops[it] < y + VIEW + 50 && l.tops[it] + H > y - 50 } } }
    val inGrid by remember { derivedStateOf { vm.pos.zone == Zone.LATER } }
    Box(
        Modifier.offset(x = SIDE - 4.dp, y = (TOP - 4).dp).width(888.dp).height((VIEW + 4).dp)
            .liveHighlight({ if (motion != null) motion.ring() else spot?.now() }, ring.radius) { y -> (if (motion != null) y + 4 else y - at() + 4) * density }.clipToBounds()
    ) {
        seen.forEach { i ->
            val line = all.lines.getOrNull(i) ?: return@forEach
            val y = all.tops[i]
            key(line.heading ?: games.getOrNull(line.first)?.id ?: i) {
                // round 134: on Fixed the row above the highlighted one fades out, or its foot would stand there cut off
                val fades = if (one && com.nuvio.tv.NuvioCFeatures.SPORTS_FIXED_134) Modifier.graphicsLayer {
                    val top = y - at()
                    if (top < 0f && !com.nuvio.tv.ui.components.NuvioCFocusMove106.gliding.value) alpha = (1f + top / 60f).coerceIn(0f, 1f)
                } else Modifier
                Box(Modifier.offset { IntOffset(4.dp.roundToPx(), ((y - at() + 4) * density).roundToInt()) }.then(fades)) {
                    if (line.heading != null) Row(Modifier.height(19.dp), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                        Line(line.heading, live(14, FontWeight.SemiBold, 19), NuvioTheme.colors.TextPrimary, Modifier.alignByBaseline())
                        Line(line.count.toString(), live(12, line = 19), Color(0xFFAEB3BC), Modifier.alignByBaseline())
                    } else Row(horizontalArrangement = Arrangement.spacedBy(GAP.dp)) {
                        for (n in line.first until line.first + line.size) games.getOrNull(n)?.let { game ->
                            val here by remember(n) { derivedStateOf { vm.pos.later == n } }
                            key(game.id) { Card(vm, game, focused && inGrid && here, hide) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Card(vm: NuvioCLiveViewModel, g: LiveGame, on: Boolean, hide: Boolean) {
    val over = g.state == "post"
    val away = g.second
    Column(
        Modifier.size(W.dp, H.dp).clip(RoundedCornerShape(10.dp)).background(if (on) CARD_ON else CARD).padding(horizontal = 10.dp).padding(top = 7.dp)
            .then(if (over && !on) Modifier.graphicsLayer { alpha = 0.72f } else Modifier)
    ) {
        Row(Modifier.fillMaxWidth().height(16.dp)) {
            val word = when { g.live -> if (hide) "Live" else g.clock; over -> over133(g); g.allDay -> nuvioCLiveWhen133(g); g.start > vm.now -> nuvioCLiveClock(g.start); else -> NuvioCLiveSports.safeClock(g).ifEmpty { nuvioCLiveClock(g.start) } }
            Line(word, live(12, FontWeight.SemiBold, 16), if (g.live) RED else Color.White, Modifier.alignByBaseline())
            if (g.state == "pre" && vm.hasBell(g.start, g.title)) Icon(NuvioCLiveIcons.bell, null, Modifier.padding(start = 5.dp).align(Alignment.CenterVertically).size(11.dp), tint = Color.White)
            Spacer(Modifier.width(8.dp))
            Line(g.league, live(12, line = 16), SOFT, Modifier.weight(1f).alignByBaseline(), TextAlign.End)
        }
        if (away == null) Text(g.home.name, Modifier.padding(top = 7.dp), style = MaterialTheme.typography.bodyMedium.merge(live(14, FontWeight.Medium, 19)), color = Color.White, maxLines = 2, overflow = TextOverflow.Ellipsis)
        else Column(Modifier.padding(top = 5.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            val scores = g.state != "pre" && !hide
            TeamLine(g.first, scores, on); TeamLine(away, scores, on)
        }
    }
}

@Composable
private fun TeamLine(t: LiveTeam, scores: Boolean, on: Boolean) = Row(Modifier.fillMaxWidth().height(23.dp), verticalAlignment = Alignment.CenterVertically) {
    Crest(t, 22.dp)
    LiveScroll(t.short, on, live(14, FontWeight.Medium, 19), Color.White, Modifier.weight(1f).padding(horizontal = 8.dp))
    if (scores) Line(t.score, live(15, FontWeight.Bold, 19), Color.White)
}
