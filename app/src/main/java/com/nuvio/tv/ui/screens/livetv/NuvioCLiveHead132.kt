package com.nuvio.tv.ui.screens.livetv

// [fork] Nuvio C round 132 LIVE_SPLIT_132 (canvas "Nuvio C: Round 132", boards 5 and 6): the top line of Sports and of Live TV, without
// tabs. Its buttons only do something with OK; the white highlight travels between them with Focus movement on Gliding.

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.nuvio.tv.NuvioCFeatures
import com.nuvio.tv.core.nuvioc.live.NuvioCLiveNav
import com.nuvio.tv.core.nuvioc.live.NuvioCLiveNav.Zone
import com.nuvio.tv.ui.components.nuvioCPageTitleSpacing107
import com.nuvio.tv.ui.theme.NuvioTheme

private const val PILLS = 100 // Day and Filter, after the numbers of the other buttons

@Composable
internal fun BoxScope.Head132(vm: NuvioCLiveViewModel, focused: Boolean) {
    val tab by remember { derivedStateOf { vm.pos.tab } }
    val sports = tab == NuvioCLiveNav.SPORTS
    val tabs = NuvioCLiveNav.OK_TABS
    val at by remember { derivedStateOf { when (vm.pos.zone) { Zone.HEAD -> vm.pos.head; Zone.DAYS -> if (vm.pos.tab == NuvioCLiveNav.SPORTS) PILLS + vm.pos.pill else -1; else -> -1 } } }
    val busy by vm.repo.busy.collectAsState()
    val config by vm.config.collectAsState()
    val lit by rememberUpdatedState(focused)
    val places = remember { mutableStateMapOf<Int, LiveSpot>() }
    val spot = rememberLiveSpot(remember { LiveRing(15.dp) { if (lit) places[at] else null } })
    val density = LocalDensity.current
    @Composable
    fun button(id: Int, text: String, icon: ImageVector? = null, on: Boolean = false, inTabs: Boolean = false) {
        Box(Modifier.onGloballyPositioned { c ->
            val now = with(density) { LiveSpot(0f, (c.positionInParent().x + if (inTabs) c.parentLayoutCoordinates?.positionInParent()?.x ?: 0f else 0f).toDp(), c.size.width.toDp(), c.size.height.toDp()) }
            if (places[id] != now) places[id] = now
            if (id == PILLS + NuvioCLiveNav.DAY) LiveDayPlace131.x = c.positionInRoot().x
        }) { LivePill(text, on = on, focused = focused && at == id, plain = inTabs, icon = icon, veil = sports, bare = true) }
    }
    Row(
        Modifier.offset(y = 21.dp).padding(horizontal = SIDE).fillMaxWidth().height(30.dp).drawBehind {
            val s = spot.now() ?: return@drawBehind
            val h = s.h.toPx()
            drawRoundRect(Color.White, Offset(s.x.toPx(), (size.height - h) / 2), Size(s.w.toPx(), h), CornerRadius(h / 2))
        },
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(if (sports && !tabs) "Sports" else "Live TV", style = MaterialTheme.typography.headlineMedium, color = NuvioTheme.colors.TextPrimary, fontWeight = FontWeight.SemiBold, letterSpacing = nuvioCPageTitleSpacing107, maxLines = 1)
        if (tabs) { // round 133 LIVE_TABS_133: the page open now has a soft fill, the highlight is white; only OK goes from one to the other
            Spacer(Modifier.width(16.dp))
            Row(Modifier.clip(RoundedCornerShape(50)).background(Color(0x16FFFFFF))) { NuvioCLiveNav.TABS.forEachIndexed { i, t -> button(i, t, on = tab == i, inTabs = true) } }
        }
        Line(if (NuvioCFeatures.LIVE_NOTICE_119 && vm.guideBare) "" else busy.orEmpty(), live(12), NuvioTheme.colors.TextTertiary, Modifier.weight(1f).padding(horizontal = if (tabs) 8.dp else 14.dp), TextAlign.End)
        if (sports) {
            button(PILLS + NuvioCLiveNav.DAY, nuvioCLiveDayShort131(vm.day), NuvioCLiveIcons.down)
            Spacer(Modifier.width(8.dp))
            button(PILLS + NuvioCLiveNav.FILTER, listOf(vm.mine, config.hideScores).count { it }.let { n -> if (n == 0) "Filter" else "Filter \u00B7 $n on" })
        } else if (!tabs) button(NuvioCLiveNav.VIEW, if (tab == NuvioCLiveNav.GUIDE) "Show as list" else "Show as guide", if (tab == NuvioCLiveNav.GUIDE) NuvioCLiveIcons.list else NuvioCLiveIcons.grid)
        if (sports || !tabs) Spacer(Modifier.width(8.dp))
        button(NuvioCLiveNav.MULTI, "Multiview", NuvioCLiveIcons.multi)
        Spacer(Modifier.width(8.dp))
        button(NuvioCLiveNav.SEARCH, "Search", NuvioCLiveIcons.search)
        Spacer(Modifier.width(14.dp))
        Line(nuvioCLiveClock(vm.now), live(14), if (sports) Color.White else NuvioTheme.colors.TextSecondary)
    }
}
