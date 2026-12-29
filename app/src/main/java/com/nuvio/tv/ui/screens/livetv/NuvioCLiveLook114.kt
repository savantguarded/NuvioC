package com.nuvio.tv.ui.screens.livetv

// [fork] Nuvio C round 114 LIVE_LOOK_114: how Live TV's three pages look. Channels and Guide share one band at the top (the
// programme under the highlight, its picture melting into the page); Sports has larger cards and two weeks of days. Where the
// highlight goes is unchanged: NuvioCLiveNav.

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import coil3.compose.AsyncImage
import coil3.request.transformations
import com.nuvio.tv.core.nuvioc.NuvioCRound114Rules
import com.nuvio.tv.core.nuvioc.NuvioCRound118Rules
import com.nuvio.tv.core.nuvioc.live.LiveChannel
import com.nuvio.tv.core.nuvioc.live.LiveProgram
import com.nuvio.tv.core.nuvioc.live.NuvioCLiveNav
import com.nuvio.tv.core.nuvioc.live.NuvioCLiveNav.Zone
import com.nuvio.tv.core.nuvioc.live.NuvioCLiveRules
import com.nuvio.tv.data.nuvioc.live.LiveGame
import com.nuvio.tv.data.nuvioc.live.LiveTeam
import com.nuvio.tv.data.nuvioc.live.NuvioCLiveSports
import com.nuvio.tv.ui.components.LoadingIndicator
import com.nuvio.tv.ui.theme.NuvioTheme
import kotlinx.coroutines.flow.collectLatest
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Round 118 LIVE_COLOURS_118: the theme's own card colour (was a fixed near-black in every theme). */
private val ROW: Color @Composable get() = if (com.nuvio.tv.NuvioCFeatures.LIVE_COLOURS_118) NuvioTheme.colors.BackgroundCard else Color(0xFF121317)
/** The Guide: on now stands out from what comes later. */
private val LATER118: Color @Composable get() = if (com.nuvio.tv.NuvioCFeatures.LIVE_COLOURS_118) NuvioTheme.colors.BackgroundCard.copy(alpha = 0.55f).compositeOver(NuvioTheme.colors.Background) else Color(0xFF121317)
private val NOW118: Color @Composable get() = if (com.nuvio.tv.NuvioCFeatures.LIVE_COLOURS_118) NuvioTheme.colors.BackgroundCard else Color(0xFF22252C)
private val HERE118: Color @Composable get() = if (com.nuvio.tv.NuvioCFeatures.LIVE_COLOURS_118) NuvioTheme.colors.FocusBackground else Color(0xFF1D4470)
private val SOFT = Color(0xFFC0C4CB)
private val DIM = Color(0xFF959BA5)
private val QUIET117 = live(11, line = 15)
private val LIVE_RED = Color(0xFFD8343A)
/** Round 125 LIVE_WIDE_125 (boards 6 and 7 of canvas "Nuvio C: Round 125"): wider names, lower rows. */
private val WIDE = com.nuvio.tv.NuvioCFeatures.LIVE_WIDE_125
private val GROUP_W125 = if (WIDE) 236.dp else 190.dp
private val LIST_X125 = if (WIDE) 290.dp else 246.dp
private val LIST_W125 = if (WIDE) 630.dp else 674.dp
private val LIST_H125 = if (WIDE) 38.dp else 47.dp
private val CELL_H125 = if (WIDE) 34.dp else 42.dp
private val UNDER = 226.dp // where the lists start, below the band

// ---- the band ----

@Composable
private fun BoxScope.Band114(vm: NuvioCLiveViewModel) {
    val (row, p) = rested(120L) { vm.rows.getOrNull(vm.pos.row) to vm.here() } // waits while a held key runs down the list
    val ch = row ?: return
    val art = vm.art?.takeIf { it.first == p?.title }?.second
    val ground = NuvioTheme.colors.Background
    val picture = art?.backdrop?.ifEmpty { null } ?: p?.icon?.ifEmpty { null }
    Crossfade(picture, Modifier.align(Alignment.TopEnd).size(530.dp, 220.dp), tween(260), label = "liveBand") { shown ->
        // round 119: over the page's background the picture itself fades out, instead of being painted over
        if (shown != null && com.nuvio.tv.NuvioCFeatures.LIVE_BACKDROP_119 && com.nuvio.tv.NuvioCFeatures.LIVE_BACKDROP_LIGHT_119) {
            val context = androidx.compose.ui.platform.LocalContext.current
            val density = androidx.compose.ui.platform.LocalDensity.current
            val faded = remember(shown, density) {
                val w = with(density) { 530.dp.roundToPx() }; val h = with(density) { 220.dp.roundToPx() }
                coil3.request.ImageRequest.Builder(context).data(shown).size(w, h).scale(coil3.size.Scale.FILL).transformations(LiveMelt119(w, h, 0.3f)).build()
            }
            AsyncImage(model = faded, contentDescription = null, contentScale = ContentScale.FillBounds, modifier = Modifier.fillMaxSize())
        } else if (shown != null) Box(Modifier.fillMaxSize().then(if (com.nuvio.tv.NuvioCFeatures.LIVE_BACKDROP_119) MELT119 else Modifier)) {
            AsyncImage(model = shown, contentDescription = null, contentScale = ContentScale.Crop, alignment = BiasAlignment(0f, -0.4f), modifier = Modifier.fillMaxSize())
            if (!com.nuvio.tv.NuvioCFeatures.LIVE_BACKDROP_119) Box(Modifier.fillMaxSize().drawWithCache {
                val side = Brush.horizontalGradient(0f to ground, 0.34f to ground.copy(alpha = 0.62f), 0.70f to ground.copy(alpha = 0.18f), 1f to ground.copy(alpha = 0.30f))
                val foot = Brush.verticalGradient(0.52f to ground.copy(alpha = 0f), 1f to ground)
                val head = Brush.verticalGradient(0f to ground.copy(alpha = 0.75f), 0.32f to ground.copy(alpha = 0f))
                onDrawBehind { drawRect(side); drawRect(foot); drawRect(head) }
            })
        }
    }
    val onNow = p != null && p.start <= vm.now && p.end > vm.now
    val bare = p == null && com.nuvio.tv.NuvioCFeatures.LIVE_NAMES_117
    Column(Modifier.offset(x = SIDE, y = 67.dp).width(500.dp)) {
        Row(Modifier.height(17.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            if (onNow) LiveTag("LIVE", LIVE_RED, Color.White) else if (p != null && vm.hasBell(p.start, p.title)) LiveTag("REMINDER SET", color = NuvioTheme.colors.Secondary)
            // round 117: a channel without a guide is its own title, so its number and group stand here
            if (bare) LiveTag("LIVE", LIVE_RED, Color.White)
            Line(if (bare) "${ch.num} \u00B7 ${ch.group}" else ch.name, live(12, line = 17), SOFT, Modifier.weight(1f, fill = false))
            if (p != null) Line(nuvioCLiveRange(p), live(12, line = 17), SOFT)
        }
        if (bare) Text(ch.name, style = MaterialTheme.typography.bodyMedium.merge(live(27, FontWeight.SemiBold, 33)), color = NuvioTheme.colors.TextPrimary, maxLines = 2, overflow = TextOverflow.Ellipsis)
        else Line(p?.title ?: "No guide for this channel", live(27, FontWeight.SemiBold, 33), NuvioTheme.colors.TextPrimary)
        val words = p?.text?.ifEmpty { null } ?: art?.text?.ifEmpty { null } ?: if (p == null && !bare) "The channel still plays." else ""
        Text(words, Modifier.padding(top = 2.dp).height(36.dp), style = MaterialTheme.typography.bodyMedium.merge(live(13, line = 18)), color = SOFT, maxLines = 2, overflow = TextOverflow.Ellipsis)
        if (p != null) Row(Modifier.padding(top = 9.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(11.dp)) {
            if (onNow) {
                LiveBar(nuvioCLiveDone(p, vm.now), Modifier.width(130.dp))
                val next = vm.programs[ch.key]?.firstOrNull { it.start >= p.end }
                Line(nuvioCLiveLeft(p.end, vm.now) + if (next == null) "" else " \u00B7 Next at ${nuvioCLiveClock(next.start)}: ${next.title}", live(12), SOFT)
            } else if (p.start > vm.now) Line("Starts ${NuvioCRound114Rules.startsIn(p.start, vm.now)}" + if (vm.hasBell(p.start, p.title)) "" else " \u00B7 OK to be reminded", live(12), SOFT)
        }
    }
}

private val MELT119 = Modifier.graphicsLayer { compositingStrategy = androidx.compose.ui.graphics.CompositingStrategy.Offscreen }.drawWithCache {
    val b = Color.Black
    val side = Brush.horizontalGradient(0f to b.copy(alpha = 0f), 0.40f to b.copy(alpha = 0.55f), 0.80f to b.copy(alpha = 0.88f), 1f to b.copy(alpha = 0.80f))
    val foot = Brush.verticalGradient(0f to b.copy(alpha = 0.45f), 0.30f to b, 0.52f to b, 1f to b.copy(alpha = 0f))
    onDrawWithContent { drawContent(); drawRect(side, blendMode = androidx.compose.ui.graphics.BlendMode.DstIn); drawRect(foot, blendMode = androidx.compose.ui.graphics.BlendMode.DstIn) }
}

// ---- Channels ----

@Composable
internal fun BoxScope.Channels114(vm: NuvioCLiveViewModel, focused: Boolean, favourites: List<String>) {
    val inGroups by remember { derivedStateOf { vm.pos.zone == Zone.GROUPS } }
    val inList by remember { derivedStateOf { vm.pos.zone == Zone.LIST } }
    val away by remember { derivedStateOf { vm.pos.away } }
    if (vm.rows.isNotEmpty()) Band114(vm)
    // round 116: the playlist button takes the first row's place, the groups follow under it
    val drop = if (NuvioCLiveNav.PICKS) 44.dp else 0.dp
    if (NuvioCLiveNav.PICKS) {
        val onPick by remember { derivedStateOf { vm.pos.zone == Zone.PICK } }
        LivePlaylistButton(focused && onPick, Modifier.offset(x = SIDE, y = UNDER).width(GROUP_W125))
    }
    LiveGroups(vm, focused && inGroups, Modifier.offset(x = SIDE - 4.dp, y = UNDER - 4.dp + drop).width(GROUP_W125 + 8.dp).height(361.dp - drop).then(if (com.nuvio.tv.NuvioCFeatures.LIVE_GLIDE_132) Modifier else Modifier.clipToBounds()), (if (away) 8 else 7) - (if (NuvioCLiveNav.PICKS && !WIDE) 1 else 0), wide = GROUP_W125)
    val x = LIST_X125
    if (vm.rows.isEmpty()) {
        val special by remember { derivedStateOf { vm.groups.getOrNull(vm.pos.group)?.special != null } }
        if (vm.rowsReady) Text(
            if (special) "Nothing here yet. Hold OK on a channel to add it." else "No channels here.",
            Modifier.offset(x = x + 9.dp, y = UNDER + 12.dp), style = MaterialTheme.typography.bodyMedium, color = NuvioTheme.colors.TextSecondary
        )
        return
    }
    val lit by androidx.compose.runtime.rememberUpdatedState(focused)
    val ring = if (!com.nuvio.tv.NuvioCFeatures.LIVE_GLIDE_119) null else remember { LiveRing(10.dp) { if (lit && vm.pos.zone == Zone.LIST) LiveSpot(vm.pos.row.toFloat(), 4.dp, LIST_W125, LIST_H125) else null } }
    LiveList({ vm.pos.row }, vm.rows.size, if (WIDE) 42.dp else 52.dp, if (WIDE) (if (away) 8 else 7) else 6, Modifier.offset(x = x - 4.dp, y = UNDER - 4.dp).width(LIST_W125 + 8.dp).height(361.dp), id = { vm.rows.getOrNull(it)?.key ?: it }, ring = ring, clip = true) { i -> ChannelRow114(vm, i, focused && inList, favourites) }
}

/** Logo, number, what is on with the channel's name under it, how far it is, and what comes next. */
@Composable
private fun ChannelRow114(vm: NuvioCLiveViewModel, i: Int, listOn: Boolean, favourites: List<String>) {
    val ch = vm.rows.getOrNull(i) ?: return
    val here by remember(i) { derivedStateOf { i == vm.pos.row } }
    val on = listOn && here
    val list = vm.programs[ch.key]
    val p = list?.let { NuvioCLiveRules.at(it, vm.now) }
    val next = list?.firstOrNull { it.start >= (p?.end ?: vm.now) }
    Row(
        Modifier.padding(horizontal = 4.dp).fillMaxWidth().height(LIST_H125).liveCard(on && !com.nuvio.tv.NuvioCFeatures.LIVE_GLIDE_119, 10.dp, if (on) NuvioTheme.colors.FocusBackground else if (com.nuvio.tv.NuvioCFeatures.LIVE_BACKDROP_119) ROW.copy(alpha = 0.62f) else ROW).padding(start = if (WIDE) 6.dp else 8.dp, end = if (WIDE) 12.dp else 14.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(if (WIDE) 9.dp else 10.dp)
    ) {
        ChannelTile(ch, if (WIDE) 52.dp else 66.dp, if (WIDE) 27.dp else 33.dp)
        Line(ch.num.toString(), live(if (WIDE) 11 else 12), DIM, Modifier.width(if (WIDE) 34.dp else if (com.nuvio.tv.NuvioCFeatures.LIVE_NAMES_117) 40.dp else 32.dp))
        val bare = com.nuvio.tv.NuvioCFeatures.LIVE_NAMES_117 && list != null && list.none { it.end > vm.now } // round 117: nothing to say, so the name has the row
        Column(Modifier.weight(1f)) {
            LiveScroll(p?.title ?: ch.name, on, live(if (WIDE) 13 else 15, FontWeight.Medium, if (WIDE) 17 else 19), NuvioTheme.colors.TextPrimary)
            if (!bare || ch.key in favourites) Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                Line(if (p != null) ch.name else if (list != null && !bare) "No guide for this channel" else "", if (WIDE) live(10, line = 13) else live(11, line = 14), DIM, Modifier.weight(1f, fill = false))
                if (ch.key in favourites) Icon(NuvioCLiveIcons.starOn, null, Modifier.size(9.dp), tint = NuvioTheme.colors.Secondary)
            }
        }
        if (!bare) Column(Modifier.width(if (WIDE) 95.dp else 118.dp)) {
            if (p != null) {
                LiveBar(nuvioCLiveDone(p, vm.now), Modifier.fillMaxWidth())
                Line(nuvioCLiveLeft(p.end, vm.now), if (WIDE) live(10, line = 13) else live(11, line = 14), Color(0xFFB4BAC3), Modifier.padding(top = if (WIDE) 3.dp else 4.dp))
            }
        }
        if (!bare) Column(Modifier.width(if (WIDE) 150.dp else 160.dp)) {
            if (next != null) {
                Line("Next \u00B7 ${nuvioCLiveClock(next.start)}", if (WIDE) live(10, line = 13) else live(11, line = 14), DIM)
                LiveScroll(next.title, on, live(12, line = if (WIDE) 16 else 17), Color(0xFFD4D7DC))
            }
        }
    }
}

// ---- Guide ----

private val NAMES114 = if (WIDE) 270.dp else if (com.nuvio.tv.NuvioCFeatures.LIVE_NAMES_117) 218.dp else 168.dp
private val TIMES114 = if (WIDE) 322.dp else if (com.nuvio.tv.NuvioCFeatures.LIVE_NAMES_117) 270.dp else 220.dp // where the first half hour starts
private val HALF114 = 175.dp

@Composable
internal fun BoxScope.Guide114(vm: NuvioCLiveViewModel, focused: Boolean) {
    val floor by remember { derivedStateOf { vm.pos.from } }
    val inPanel by remember { derivedStateOf { vm.pos.zone == Zone.PANEL || vm.pos.zone == Zone.PICK } }
    val onPick by remember { derivedStateOf { vm.pos.zone == Zone.PICK } }
    val away by remember { derivedStateOf { vm.pos.away } }
    val group by remember { derivedStateOf { vm.groups.getOrNull(vm.pos.group) } }
    if (vm.rows.isNotEmpty()) Band114(vm)
    // the groups slide in beside the grid, which moves over; the band stays where it is
    val over = animateDpAsState(if (inPanel) GROUPS_W + 8.dp else 0.dp, tween(240, easing = FastOutSlowInEasing), label = "groups")
    val shown by remember { derivedStateOf { over.value > 0.dp } }
    if (shown) {
        val drop = if (NuvioCLiveNav.PICKS) 44.dp else 0.dp
        val less = if (NuvioCLiveNav.PICKS) 1 else 0
        if (NuvioCLiveNav.PICKS) LivePlaylistButton(focused && onPick, Modifier.offset { IntOffset((SIDE - (GROUPS_W + SIDE) + (GROUPS_W + SIDE) * (over.value / (GROUPS_W + 8.dp))).roundToPx(), UNDER.roundToPx()) }.width(GROUPS_W - 8.dp))
        LiveGroups(vm, focused && inPanel && !onPick, Modifier.offset { IntOffset((SIDE - 4.dp - (GROUPS_W + SIDE) + (GROUPS_W + SIDE) * (over.value / (GROUPS_W + 8.dp))).roundToPx(), (UNDER - 4.dp + drop).roundToPx()) }.width(GROUPS_W).height(361.dp - drop).then(if (com.nuvio.tv.NuvioCFeatures.LIVE_GLIDE_132) Modifier else Modifier.clipToBounds()), (if (away) 8 else 7) - (if (WIDE) 0 else less), wide = GROUPS_W - 8.dp)
    }
    Box(Modifier.fillMaxSize().offset { IntOffset(over.value.roundToPx(), 0) }) {
        if (com.nuvio.tv.NuvioCFeatures.LIVE_GUIDE_DAY_129) { // round 129: the day shown; OK goes to another
            val onDay by remember { derivedStateOf { vm.pos.zone == Zone.DAYS } }
            Box(Modifier.offset(x = SIDE, y = UNDER - 36.dp)) { LivePill(nuvioCLiveDay(floor).trim().ifEmpty { "Today" }, on = true, focused = focused && onDay, icon = NuvioCLiveIcons.down) }
        }
        Line(group?.name.orEmpty(), live(13, FontWeight.SemiBold, 17), NuvioTheme.colors.TextPrimary, Modifier.offset(x = SIDE, y = UNDER).width(NAMES114))
        for (i in 0..4) Line(nuvioCLiveClock(floor + i * NuvioCLiveRules.HALF_HOUR), live(12, line = 17), Color(0xFFB4BAC3), Modifier.offset(x = TIMES114 + HALF114 * i, y = UNDER))
        if (vm.rows.isEmpty() && vm.rowsReady) Text("Nothing in this group yet. Press Left for the others.", Modifier.offset(x = SIDE, y = UNDER + 32.dp), style = MaterialTheme.typography.bodyMedium, color = NuvioTheme.colors.TextSecondary)
        // the line for now runs behind the blocks, so it never crosses their words
        val nowOn = vm.now >= floor && vm.now < floor + NuvioCLiveViewModel.SPAN && vm.rows.isNotEmpty()
        val nowAt = TIMES114 + HALF114 * ((vm.now - floor).toFloat() / NuvioCLiveRules.HALF_HOUR)
        if (nowOn) Box(Modifier.offset(x = nowAt, y = UNDER + 21.dp).width(1.dp).height(340.dp).background(NuvioTheme.colors.Secondary))
        val lit by androidx.compose.runtime.rememberUpdatedState(focused)
        val ring = if (!com.nuvio.tv.NuvioCFeatures.LIVE_GLIDE_119) null else remember { LiveRing(9.dp, acrossOnly = !com.nuvio.tv.NuvioCFeatures.LIVE_GLIDE_132) { if (lit && vm.pos.zone == Zone.LIST) guideSpot119(vm) else null } }
        com.nuvio.tv.ui.components.NuvioCWaitGroup119 {
            LiveList({ vm.pos.row }, vm.rows.size, if (WIDE) 38.dp else 47.dp, if (WIDE) (if (away) 8 else 7) else if (away) 7 else 6, Modifier.offset(y = UNDER + 21.dp).fillMaxWidth().height(340.dp), id = { vm.rows.getOrNull(it)?.key ?: it }, ring = ring, clip = true) { i -> GuideRow114(vm, i, focused, floor) }
        }
        if (nowOn) Box(Modifier.offset(x = nowAt - 3.5.dp, y = UNDER + 17.dp).size(8.dp).background(NuvioTheme.colors.Secondary, CircleShape))
    }
}

/** The block under the highlight, measured the way [Cells114] places it. */
private fun guideSpot119(vm: NuvioCLiveViewModel): LiveSpot {
    val from = vm.pos.from; val to = from + NuvioCLiveViewModel.SPAN
    val per = HALF114 / NuvioCLiveRules.HALF_HOUR.toFloat()
    val p = vm.rows.getOrNull(vm.pos.row)?.let { vm.programs[it.key] }?.firstOrNull { it.end > from && it.start < to && vm.pos.time >= it.start && vm.pos.time < it.end }
    val a = maxOf(p?.start ?: from, from); val b = minOf(p?.end ?: to, to)
    return LiveSpot(vm.pos.row.toFloat(), TIMES114 + per * (a - from).toFloat(), (per * (b - a).toFloat() - 4.dp).coerceAtLeast(8.dp), CELL_H125)
}

@Composable
private fun GuideRow114(vm: NuvioCLiveViewModel, i: Int, focused: Boolean, floor: Long) {
    val ch = vm.rows.getOrNull(i) ?: return
    val here by remember(i) { derivedStateOf { i == vm.pos.row && vm.pos.zone == Zone.LIST } }
    Box(Modifier.fillMaxWidth().height(CELL_H125)) {
        Row(Modifier.offset(x = SIDE).width(NAMES114).height(CELL_H125), verticalAlignment = Alignment.CenterVertically) {
            ChannelTile(ch, if (WIDE) 48.dp else 56.dp, if (WIDE) 26.dp else 30.dp)
            Column(Modifier.weight(1f).padding(start = 9.dp)) {
                LiveScroll(ch.name, here && focused, live(if (WIDE) 12 else 13, FontWeight.Medium, if (WIDE) 15 else 16), if (here) NuvioTheme.colors.TextPrimary else Color(0xFFD3D8DF))
                Line("${ch.num}" + if (ch.versions.first().quality == 4) " \u00B7 4K" else "", live(10, line = 13), DIM)
            }
        }
        Cells114(vm, ch, here && focused, floor)
    }
}

@Composable
private fun BoxScope.Cells114(vm: NuvioCLiveViewModel, ch: LiveChannel, rowOn: Boolean, from: Long) {
    val to = from + NuvioCLiveViewModel.SPAN
    val known = vm.programs[ch.key]
    val shown = known.orEmpty().filter { it.end > from && it.start < to }
    val per = HALF114 / NuvioCLiveRules.HALF_HOUR.toFloat()
    if (known == null && com.nuvio.tv.NuvioCFeatures.LIVE_NOTICE_119) { // round 119: still on their way
        val cut = WAITS119[(ch.num % WAITS119.size + WAITS119.size) % WAITS119.size]
        var x = TIMES114
        cut.forEach { w -> com.nuvio.tv.ui.components.NuvioCWaitBox119(Modifier.offset(x = x).width(w - 4.dp).height(CELL_H125), androidx.compose.foundation.shape.RoundedCornerShape(9.dp), NOW118); x += w }
        return
    }
    @Composable
    fun cell(a: Long, b: Long, p: LiveProgram?) {
        val x = per * (maxOf(a, from) - from).toFloat()
        val w = per * (minOf(b, to) - maxOf(a, from)).toFloat() - 4.dp
        if (w < 8.dp) return
        val on = rowOn && (if (p == null) true else vm.pos.time >= p.start && vm.pos.time < p.end)
        val live = p != null && p.start <= vm.now && p.end > vm.now
        if (p == null && !on && com.nuvio.tv.NuvioCFeatures.LIVE_NAMES_117) { // round 117: a thin line instead of an empty block
            if (known != null) Row(Modifier.offset(x = TIMES114 + x).width(w).height(CELL_H125), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                Line("No schedule", QUIET117, DIM, if (com.nuvio.tv.NuvioCFeatures.LIVE_BACKDROP_119) Modifier else Modifier.background(NuvioTheme.colors.Background))
                Box(Modifier.weight(1f).height(1.dp).background(Brush.horizontalGradient(listOf(Color(0xFF33373F), Color(0x0033373F)))))
            }
            return
        }
        Column(
            Modifier.offset(x = TIMES114 + x).width(w).height(CELL_H125).liveCard(on && !com.nuvio.tv.NuvioCFeatures.LIVE_GLIDE_119, 9.dp, when { on -> HERE118; live -> NOW118; else -> LATER118 }).padding(horizontal = if (w > 34.dp) 10.dp else 3.dp),
            verticalArrangement = Arrangement.Center
        ) {
            if (w > 38.dp) {
                LiveScroll(p?.title ?: if (known != null) (if (com.nuvio.tv.NuvioCFeatures.LIVE_NAMES_117) "No schedule" else "No guide for this channel") else "", on && p != null, live(if (WIDE) 12 else 13, FontWeight.Medium, if (WIDE) 15 else 17), if (p == null) NuvioTheme.colors.TextTertiary else NuvioTheme.colors.TextPrimary)
                if (w > 100.dp && p != null) Line(nuvioCLiveRange(p), live(10, line = if (WIDE) 13 else 14), if (on) Color(0xFFD3DCEA) else Color(0xFFA3A8B2))
            }
        }
    }
    if (shown.isEmpty()) cell(from, to, null)
    else shown.forEach { key(it.start) { cell(it.start, it.end, it) } }
}

/** Blocks as wide as programmes are, over the 117 minutes shown (round 125: 108). */
private val WAITS119 = if (WIDE) listOf(listOf(262.dp, 210.dp, 158.dp), listOf(402.dp, 228.dp), listOf(175.dp, 315.dp, 140.dp), listOf(350.dp, 280.dp)) else listOf(listOf(262.dp, 210.dp, 210.dp), listOf(402.dp, 280.dp), listOf(175.dp, 315.dp, 192.dp), listOf(350.dp, 332.dp))

// ---- Sports ----

private val SHORT_DAY = DateTimeFormatter.ofPattern("EEE d", Locale.ENGLISH)
private val LONG_DAY = DateTimeFormatter.ofPattern("EEEE d MMMM", Locale.ENGLISH)

/** Today and the two weeks after it on a strip that follows the highlight; My teams and Hide scores stay put on the right. */
@Composable
private fun Days114(vm: NuvioCLiveViewModel, focused: Boolean, hide: Boolean) {
    val at by remember { derivedStateOf { if (vm.pos.zone == Zone.DAYS) vm.pos.pill else -1 } }
    val today = LocalDate.now()
    val strip = rememberLazyListState((vm.day - 3).coerceAtLeast(0))
    LaunchedEffect(Unit) {
        snapshotFlow { if (vm.pos.zone == Zone.DAYS) vm.pos.pill else vm.day }.collectLatest { i -> if (i < NuvioCLiveNav.DAY_PILLS) strip.animateScrollToItem((i - 3).coerceAtLeast(0)) }
    }
    val ground = NuvioTheme.colors.Background
    Box(Modifier.offset(x = SIDE, y = 68.dp).width(655.dp).height(29.dp)) {
        LazyRow(Modifier.fillMaxSize(), strip, horizontalArrangement = Arrangement.spacedBy(5.dp), userScrollEnabled = false) {
            items(NuvioCLiveNav.DAY_PILLS) { i ->
                LivePill(when (i) { 0 -> "Today"; 1 -> "Tomorrow"; else -> today.plusDays(i.toLong()).format(SHORT_DAY) }, on = i == vm.day, focused = focused && at == i)
            }
        }
        val before by remember { derivedStateOf { strip.canScrollBackward } }
        val after by remember { derivedStateOf { strip.canScrollForward } }
        if (before) Box(Modifier.width(26.dp).fillMaxHeight().background(Brush.horizontalGradient(listOf(ground, ground.copy(alpha = 0f)))))
        if (after) Box(Modifier.align(Alignment.CenterEnd).width(26.dp).fillMaxHeight().background(Brush.horizontalGradient(listOf(ground.copy(alpha = 0f), ground))))
    }
    Row(Modifier.offset(x = SIDE, y = 68.dp).width(880.dp), horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.End)) {
        LivePill("My teams", on = vm.mine, focused = focused && at == NuvioCLiveNav.MINE)
        LivePill("Hide scores", on = hide, focused = focused && at == NuvioCLiveNav.MINE + 1)
    }
}

@Composable
internal fun BoxScope.Sports114(vm: NuvioCLiveViewModel, focused: Boolean, hide: Boolean) {
    if (NuvioCLiveNav.MATCH) { SportsMatch131(vm, focused, hide); return }
    if (NuvioCLiveNav.GRID && com.nuvio.tv.NuvioCFeatures.SPORTS_CARDS_119) { SportsGrid119(vm, focused, hide); return }
    if (NuvioCLiveNav.GRID) { SportsGrid118(vm, focused, hide); return }
    val pos = vm.pos
    val onNow = vm.liveGames(); val later = vm.laterGames()
    Days114(vm, focused, hide)
    if (onNow.isEmpty() && later.isEmpty()) {
        if (!vm.gamesReady) LoadingIndicator(Modifier.offset(x = 460.dp, y = 230.dp).size(34.dp))
        else Text(if (vm.gamesFailed) "The scores service is not answering. Trying again every half minute." else if (vm.mine) "None of your teams play. Turn off My teams to see every game." else "No games in your leagues that day. Choose more leagues in Settings, Live TV.", Modifier.offset(x = SIDE, y = 118.dp), style = MaterialTheme.typography.bodyMedium, color = NuvioTheme.colors.TextSecondary)
        return
    }
    val title = live(16, FontWeight.SemiBold, 21)
    if (onNow.isNotEmpty()) {
        Line("Live now", title, NuvioTheme.colors.TextPrimary, Modifier.offset(x = SIDE, y = 113.dp))
        LiveList({ vm.pos.live }, onNow.size, 297.dp, 3, Modifier.offset(x = SIDE - 4.dp, y = 137.dp).width(924.dp).height(173.dp).clipToBounds(), across = true, id = { onNow.getOrNull(it)?.id ?: it }) { i ->
            onNow.getOrNull(i)?.let { GameCard114(vm, it, focused && pos.zone == Zone.LIVE && pos.live == i, hide) }
        }
    }
    val y = if (onNow.isEmpty()) 113.dp else 325.dp
    if (later.isEmpty()) return
    Line(
        if (vm.day == 0) if (later.any { it.state == "pre" }) "Later today" else "Finished today" else vm.day().format(LONG_DAY),
        title, NuvioTheme.colors.TextPrimary, Modifier.offset(x = SIDE, y = y)
    )
    val rows = (later.size + 1) / 2
    val tall = 540.dp - y - 24.dp
    LiveList({ vm.pos.later / 2 }, rows, 60.dp, (tall / 60.dp).toInt(), Modifier.offset(x = SIDE - 4.dp, y = y + 24.dp).width(888.dp).height(tall).clipToBounds()) { r ->
        Row(Modifier.padding(horizontal = 4.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            for (c in 0..1) later.getOrNull(r * 2 + c)?.let { LaterGame114(vm, it, focused && pos.zone == Zone.LATER && pos.later == r * 2 + c, hide) }
        }
    }
}

@Composable
private fun GameCard114(vm: NuvioCLiveViewModel, g: LiveGame, on: Boolean, hide: Boolean) {
    val channels = vm.gameChannels[g.id]
    Column(Modifier.offset(x = 4.dp, y = 4.dp).width(285.dp).height(165.dp).liveCard(on, 12.dp, if (on) NuvioTheme.colors.FocusBackground else ROW).padding(horizontal = 14.dp, vertical = 12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Line(g.league, live(12), Color(0xFFB4BAC3), Modifier.weight(1f))
            LiveTag(if (hide) NuvioCLiveSports.safeClock(g) else g.clock, LIVE_RED, Color.White)
        }
        Spacer(Modifier.height(10.dp))
        val away = g.second
        if (away == null) Text(g.home.name, style = MaterialTheme.typography.bodyMedium.merge(live(16, FontWeight.Medium, 21)), color = NuvioTheme.colors.TextPrimary, maxLines = 3, overflow = TextOverflow.Ellipsis)
        else { Side114(g.first, hide); Spacer(Modifier.height(9.dp)); Side114(away, hide) }
        Spacer(Modifier.weight(1f))
        Box(Modifier.padding(bottom = 8.dp).fillMaxWidth().height(1.dp).background(Color.White.copy(alpha = 0.09f)))
        Line(
            when { channels == null -> "Looking for the channel"; channels.isEmpty() -> "Not on your channels"; channels.size == 1 -> channels[0].name; else -> "${channels[0].name} and ${channels.size - 1} more" },
            live(12), if (channels.isNullOrEmpty()) DIM else NuvioTheme.colors.TextPrimary
        )
    }
}

@Composable
private fun Side114(t: LiveTeam, hide: Boolean) = Row(verticalAlignment = Alignment.CenterVertically) {
    TeamDisc(t, 31.dp)
    Line(t.short, live(15, FontWeight.Medium), NuvioTheme.colors.TextPrimary, Modifier.weight(1f).padding(horizontal = 10.dp))
    Line(if (hide) "\u2013" else t.score, live(21, FontWeight.Bold, 25), NuvioTheme.colors.TextPrimary)
}

@Composable
private fun LaterGame114(vm: NuvioCLiveViewModel, g: LiveGame, on: Boolean, hide: Boolean) = Row(
    Modifier.width(434.dp).height(54.dp).liveCard(on, 10.dp, if (on) NuvioTheme.colors.FocusBackground else ROW).padding(horizontal = 14.dp),
    verticalAlignment = Alignment.CenterVertically
) {
    val over = g.state == "post"
    val away = g.second
    Column(Modifier.width(100.dp).padding(end = 6.dp)) {
        Line(if (over) "Finished" else nuvioCLiveClock(g.start), live(13, FontWeight.SemiBold, 17), if (over) NuvioTheme.colors.TextSecondary else NuvioTheme.colors.TextPrimary)
        Line(g.league, live(11, line = 14), DIM)
    }
    if (away != null) { TeamDisc(g.first, 31.dp); Spacer(Modifier.width(3.dp)); TeamDisc(away, 31.dp); Spacer(Modifier.width(12.dp)) }
    Column(Modifier.weight(1f)) {
        LiveScroll(if (over && away != null && !hide) "${g.first.short} ${g.first.score} \u2013 ${away.score} ${away.short}" else g.title, on, live(14, FontWeight.Medium, 18), NuvioTheme.colors.TextPrimary)
        val ch = vm.gameChannels[g.id]
        // guides cover a few days at most, so from the third day on a missing channel says nothing yet
        val where = when { over -> ""; ch == null -> "Looking for the channel"; ch.isNotEmpty() -> ch.first().name; vm.day >= 2 -> "Channel shows once your guide lists it"; else -> "Not on your channels" }
        if (where.isNotEmpty()) Line(where, live(11, line = 15), if (ch.isNullOrEmpty()) DIM else Color(0xFFB4BAC3))
    }
    if (!over && vm.hasBell(g.start, g.title)) Icon(NuvioCLiveIcons.bell, null, Modifier.padding(start = 8.dp).size(15.dp), tint = NuvioTheme.colors.Secondary)
}

// ---- Sports, round 118 SPORTS_GRID_118 ----

/** "Today, Thu 24 December". */
internal fun nuvioCLiveDayName(i: Int): String {
    val d = LocalDate.now().plusDays(i.toLong())
    return when (i) { 0 -> "Today, "; 1 -> "Tomorrow, "; else -> "" } + d.format(if (i < 2) DAY118 else LONG_DAY)
}
private val DAY118 = DateTimeFormatter.ofPattern("EEE d MMMM", Locale.ENGLISH)

/** One Day button, one Filter button, and every game of that day as the same card: live, then to come, then finished. */
@Composable
private fun BoxScope.SportsGrid118(vm: NuvioCLiveViewModel, focused: Boolean, hide: Boolean) {
    val at by remember { derivedStateOf { if (vm.pos.zone == Zone.DAYS) vm.pos.pill else -1 } }
    val inGrid by remember { derivedStateOf { vm.pos.zone == Zone.LATER } }
    val config by vm.config.collectAsState()
    val games by remember(config.teams) { derivedStateOf { vm.laterGames() } }
    Row(Modifier.offset(x = SIDE, y = 69.dp).width(880.dp).height(29.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
        LivePill(nuvioCLiveDayName(vm.day), on = true, focused = focused && at == NuvioCLiveNav.DAY, icon = NuvioCLiveIcons.down)
        LivePill(listOfNotNull("Filter", if (vm.mine) "My teams" else null, if (hide) "Scores hidden" else null).joinToString(" \u00B7 "), on = vm.mine || hide, focused = focused && at == NuvioCLiveNav.FILTER)
        Line(NuvioCRound118Rules.count(games.map { it.state }), live(12), DIM, Modifier.weight(1f), androidx.compose.ui.text.style.TextAlign.End)
    }
    if (games.isEmpty()) {
        if (!vm.gamesReady) LoadingIndicator(Modifier.offset(x = 460.dp, y = 250.dp).size(34.dp))
        else Text(if (vm.gamesFailed) "The scores service is not answering. Trying again every half minute." else if (vm.mine) "None of your teams play. Turn off My teams in Filter to see every game." else "No games in your leagues that day. Choose more leagues in Settings, Live TV.", Modifier.offset(x = SIDE, y = 122.dp), style = MaterialTheme.typography.bodyMedium, color = NuvioTheme.colors.TextSecondary)
        return
    }
    val across = NuvioCLiveNav.ACROSS
    LiveList({ vm.pos.later / across }, (games.size + across - 1) / across, 136.dp, 3, Modifier.offset(x = SIDE - 4.dp, y = 111.dp).width(888.dp).height(429.dp).clipToBounds()) { r ->
        Row(Modifier.padding(horizontal = 4.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            for (c in 0 until across) games.getOrNull(r * across + c)?.let { g ->
                val here by remember(r, c) { derivedStateOf { vm.pos.later == r * across + c } }
                key(g.id) { GameCard118(vm, g, focused && inGrid && here, hide) }
            }
        }
    }
}

@Composable
private fun GameCard118(vm: NuvioCLiveViewModel, g: LiveGame, on: Boolean, hide: Boolean) {
    val away = g.second
    val over = g.state == "post"
    Column(Modifier.width(211.dp).height(125.dp).liveCard(on, 11.dp, if (on) NuvioTheme.colors.FocusBackground else ROW).padding(horizontal = 13.dp, vertical = 11.dp)) {
        Row(Modifier.height(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            LiveScroll(g.league, on, live(12, line = 16), Color(0xFFB4BAC3), Modifier.weight(1f))
            if (g.state == "pre" && vm.hasBell(g.start, g.title)) Icon(NuvioCLiveIcons.bell, null, Modifier.size(12.dp), tint = NuvioTheme.colors.Secondary)
            Line(if (g.live) (if (hide) "Live" else g.clock) else if (over) "Finished" else nuvioCLiveClock(g.start), live(12, FontWeight.SemiBold, 16), if (g.live) Color(0xFFFF6B6B) else if (over) DIM else NuvioTheme.colors.TextPrimary)
        }
        if (away == null) Text(g.home.name, Modifier.padding(top = 8.dp), style = MaterialTheme.typography.bodyMedium.merge(live(14, FontWeight.Medium, 18)), color = NuvioTheme.colors.TextPrimary, maxLines = 3, overflow = TextOverflow.Ellipsis)
        else { Side118(g.first, on, hide, g.state != "pre", 9.dp); Side118(away, on, hide, g.state != "pre", 6.dp) }
        Spacer(Modifier.weight(1f))
        val ch = vm.gameChannels[g.id]
        // guides cover a few days at most, so from the third day on a missing channel says nothing yet
        val where = when { over -> ""; ch == null -> "Looking for the channel"; ch.size == 1 -> ch[0].name; ch.isNotEmpty() -> "${ch[0].name} and ${ch.size - 1} more"; vm.day >= 2 -> "Channel shows once your guide lists it"; else -> "Not on your channels" }
        LiveScroll(where, on, live(11, line = 14), if (ch.isNullOrEmpty()) DIM else Color(0xFFD4D7DC))
    }
}

@Composable
private fun Side118(t: LiveTeam, on: Boolean, hide: Boolean, scores: Boolean, top: androidx.compose.ui.unit.Dp) = Row(Modifier.padding(top = top).height(24.dp), verticalAlignment = Alignment.CenterVertically) {
    TeamDisc(t, 24.dp)
    LiveScroll(t.short, on, live(14, FontWeight.Medium, 18), NuvioTheme.colors.TextPrimary, Modifier.weight(1f).padding(horizontal = 8.dp))
    if (scores) Line(if (hide) "\u2013" else t.score, live(17, FontWeight.Bold, 21), NuvioTheme.colors.TextPrimary)
}
