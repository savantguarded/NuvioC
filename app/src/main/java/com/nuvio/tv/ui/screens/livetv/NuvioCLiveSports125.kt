package com.nuvio.tv.ui.screens.livetv

// [fork] Nuvio C round 125 SPORTS_PARTS_125 (board 1 of canvas "Nuvio C: Round 125"): the day's games under Live, Later and
// Finished. Rows have two heights here (a heading, a row of cards), so this list measures its own lines; the highlight and the
// cards are the ones of round 119, the keys follow NuvioCRound125Rules.rows.

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.nuvio.tv.core.nuvioc.NuvioCRound125Rules
import com.nuvio.tv.core.nuvioc.live.NuvioCLiveNav
import com.nuvio.tv.core.nuvioc.live.NuvioCLiveNav.Zone
import com.nuvio.tv.data.nuvioc.live.LiveGame
import com.nuvio.tv.ui.theme.NuvioTheme
import kotlinx.coroutines.flow.collectLatest
import kotlin.math.roundToInt

private const val TOP = 106
private const val VIEW = 540 - TOP
private const val HEAD = 25 // a heading with the room under it
private const val FOOT = 44 // what the shade at the bottom covers

/** The lines with where each begins, in dp from the top of the list. */
private class Lines125(val lines: List<NuvioCRound125Rules.Line>) {
    val tops: List<Int>
    val height: Int
    init {
        var y = 0
        tops = lines.mapIndexed { i, l ->
            if (l.heading != null && i > 0) y += 2
            y.also { y += if (l.heading != null) HEAD else (CARD_H + CARD_GAP).value.roundToInt() }
        }
        height = y
    }
    fun of(game: Int): Int = lines.indexOfFirst { it.heading == null && game >= it.first && game < it.first + it.size }
}

@Composable
internal fun BoxScope.SportsParts125(vm: NuvioCLiveViewModel, games: List<LiveGame>, focused: Boolean, hide: Boolean) {
    // a day with only games to come needs no "Later" over it; the Day button says which day it is
    val states = games.map { it.state }
    val all = remember(states) {
        val l = NuvioCRound125Rules.lines(states, NuvioCLiveNav.ACROSS)
        Lines125(if (l.count { it.heading != null } == 1 && l[0].heading == "Later") l.drop(1) else l)
    }
    val now by rememberUpdatedState(all)
    val on by rememberUpdatedState(focused)
    val at = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        var aim = 0f
        snapshotFlow { Triple(now, vm.pos.zone == Zone.LATER, vm.pos.later) }.collectLatest { (l, inside, game) ->
            val i = l.of(game)
            if (!inside || i < 0) aim = 0f
            else {
                // a part's first row brings its heading along
                val top = if (l.lines.getOrNull(i - 1)?.heading != null) l.tops[i - 1] else l.tops[i] - 12
                val foot = l.tops[i] + CARD_H.value.roundToInt() + FOOT
                if (top < aim) aim = top.toFloat() else if (foot > aim + VIEW) aim = (foot - VIEW).toFloat()
            }
            aim = aim.coerceIn(0f, maxOf(0, l.height + FOOT - 12 - VIEW).toFloat())
            at.animateTo(aim, spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 420f, visibilityThreshold = 0.2f))
        }
    }
    val density = LocalDensity.current.density
    val ring = remember {
        LiveRing(12.dp) {
            val l = now; val i = l.of(vm.pos.later)
            if (!on || vm.pos.zone != Zone.LATER || i < 0) null
            else LiveSpot(l.tops[i].toFloat(), 4.dp + (CARD_W + CARD_GAP) * (vm.pos.later - l.lines[i].first), CARD_W, CARD_H)
        }
    }
    val spot = rememberLiveSpot(ring)
    val seen by remember { derivedStateOf { val l = now; val y = at.value; l.lines.indices.filter { l.tops[it] < y + VIEW + 60 && l.tops[it] + CARD_H.value > y - 60 } } }
    val inGrid by remember { derivedStateOf { vm.pos.zone == Zone.LATER } }
    Box(
        Modifier.offset(x = SIDE - 4.dp, y = (TOP - 4).dp).width(888.dp).height((VIEW + 4).dp)
            .liveHighlight(spot, ring.radius) { y -> (y - at.value + 4) * density }.clipToBounds()
    ) {
        seen.forEach { i ->
            val line = all.lines.getOrNull(i) ?: return@forEach
            val y = all.tops[i]
            key(line.heading ?: games.getOrNull(line.first)?.id ?: i) {
                Box(Modifier.offset { IntOffset(4.dp.roundToPx(), ((y - at.value + 4) * density).roundToInt()) }) {
                    if (line.heading != null) Row(Modifier.height(19.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                        if (line.heading == "Live") Box(Modifier.size(7.dp).background(Color(0xFFFF5F5F), CircleShape))
                        Line(line.heading, live(14, FontWeight.SemiBold, 19), NuvioTheme.colors.TextPrimary)
                        Line(line.count.toString(), live(12, line = 19), Color(0xFFAEB3BC))
                    } else Row(horizontalArrangement = Arrangement.spacedBy(CARD_GAP)) {
                        for (g in line.first until line.first + line.size) games.getOrNull(g)?.let { game ->
                            val here by remember(g) { derivedStateOf { vm.pos.later == g } }
                            key(game.id) { GameCard119(vm, game, focused && inGrid && here, hide) }
                        }
                    }
                }
            }
        }
    }
}
