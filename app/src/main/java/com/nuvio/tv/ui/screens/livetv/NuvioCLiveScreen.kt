package com.nuvio.tv.ui.screens.livetv

// [fork] Nuvio C round 111 LIVE_TV_111: the Live TV page: Channels, Guide and Sports.

import android.app.Activity
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.tv.material3.Button
import androidx.tv.material3.ButtonDefaults
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import coil3.compose.AsyncImage
import com.nuvio.tv.LocalContentFocusRequester
import com.nuvio.tv.core.nuvioc.live.LiveChannel
import com.nuvio.tv.core.nuvioc.live.LiveProgram
import com.nuvio.tv.core.nuvioc.live.NuvioCLiveNav
import com.nuvio.tv.core.nuvioc.live.NuvioCLiveNav.Zone
import com.nuvio.tv.core.nuvioc.live.NuvioCLiveRules
import com.nuvio.tv.data.nuvioc.live.LiveGame
import com.nuvio.tv.data.nuvioc.live.LiveTeam
import com.nuvio.tv.data.nuvioc.live.NuvioCLiveSports
import com.nuvio.tv.ui.components.LoadingIndicator
import com.nuvio.tv.ui.components.NuvioDialog
import com.nuvio.tv.ui.components.nuvioCPageTitleSpacing107
import com.nuvio.tv.ui.screens.collection.NuvioTextField
import com.nuvio.tv.ui.screens.detail.requestFocusAfterFrames
import com.nuvio.tv.ui.theme.NuvioTheme
import kotlinx.coroutines.delay
import java.time.format.TextStyle as DayStyle
import java.util.Locale

private val SIDE = 40.dp

@Composable
fun NuvioCLiveScreen(viewModel: NuvioCLiveViewModel = hiltViewModel(), onPlay: () -> Unit) {
    val context = LocalContext.current
    val holder = LocalContentFocusRequester.current
    LaunchedEffect(Unit) {
        NuvioCLiveTime.h24 = android.text.format.DateFormat.is24HourFormat(context)
        if (viewModel.open()) viewModel.last()?.let { viewModel.play(it); onPlay() }
    }
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { viewModel.leave() }
    LifecycleEventEffect(Lifecycle.Event.ON_START) { viewModel.resumeGames() }
    androidx.compose.runtime.DisposableEffect(Unit) { onDispose { viewModel.leave() } }

    Box(Modifier.fillMaxSize().background(NuvioTheme.colors.Background)) {
        when (viewModel.stage) {
            NuvioCLiveStage.LOADING -> { LaunchedEffect(Unit) { holder.requestFocusAfterFrames() }; Box(Modifier.fillMaxSize().focusRequester(holder).focusable()) }
            NuvioCLiveStage.ADD -> NuvioCLiveAddProvider(viewModel.repo, holder) { viewModel.reload(keep = false) }
            NuvioCLiveStage.CHOOSE -> NuvioCLiveChooseGroups(viewModel.repo, holder) { viewModel.reload(keep = false) }
            NuvioCLiveStage.READY -> Page(viewModel, holder, onPlay)
        }
        viewModel.message?.let { LiveMessage(it) }
    }
}

@Composable
internal fun BoxScope.LiveMessage(text: String) = Text(
    text, style = MaterialTheme.typography.bodyMedium, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis,
    modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 26.dp).clip(RoundedCornerShape(50)).background(Color(0xF01C1C20)).padding(horizontal = 18.dp, vertical = 9.dp)
)

private sealed interface Open {
    data class Menu(val ch: LiveChannel) : Open
    data class Versions(val ch: LiveChannel) : Open
    data class Fix(val ch: LiveChannel) : Open
    data class Game(val g: LiveGame) : Open
    data class Wrong(val g: LiveGame) : Open
    data object Search : Open
}

@Composable
private fun Page(vm: NuvioCLiveViewModel, holder: FocusRequester, onPlay: () -> Unit) {
    val config by vm.config.collectAsState()
    var focused by remember { mutableStateOf(false) }
    var open by remember { mutableStateOf<Open?>(null) }
    val keys = remember { LiveKeys() }
    val pos = vm.pos
    val play: (LiveChannel, Int?) -> Unit = { ch, v -> open = null; vm.play(ch, v); onPlay() }

    fun ok() {
        val ch = vm.rows.getOrNull(pos.row)
        when (pos.zone) {
            Zone.HEAD -> when (pos.head) { 3 -> { vm.multi(null); onPlay() }; 4 -> open = Open.Search; else -> vm.enterPage() }
            Zone.GROUPS, Zone.PANEL -> if (vm.rows.isNotEmpty()) vm.land(Zone.LIST)
            Zone.LIST -> if (ch != null) {
                val p = vm.here()
                if (pos.tab == NuvioCLiveNav.GUIDE && p != null && p.start > vm.now) vm.bell(p.start, p.title, ch.key) else play(ch, null)
            }
            Zone.DAYS -> vm.pill(pos.pill)
            Zone.LIVE -> vm.liveGames().getOrNull(pos.live)?.let { open = Open.Game(it) }
            Zone.LATER -> vm.laterGames().getOrNull(pos.later)?.let { g -> if (g.state == "pre" && g.start > vm.now) vm.bell(g.start, g.title, vm.gameChannels[g.id]?.firstOrNull()?.key.orEmpty()) else open = Open.Game(g) }
        }
    }
    fun hold() {
        when (pos.zone) {
            Zone.LIST -> vm.rows.getOrNull(pos.row)?.let { open = Open.Menu(it) }
            Zone.LIVE -> vm.liveGames().getOrNull(pos.live)?.let { open = Open.Game(it) }
            Zone.LATER -> vm.laterGames().getOrNull(pos.later)?.let { open = Open.Game(it) }
            else -> ok()
        }
    }

    BackHandler(enabled = focused && pos.zone != Zone.HEAD) { vm.back() }
    LaunchedEffect(Unit) { holder.requestFocusAfterFrames() }
    Box(
        Modifier.fillMaxSize().focusRequester(holder).onFocusChanged { focused = it.isFocused }
            .onKeyEvent { e -> keys.on(e.nativeKeyEvent, vm::move, ::ok, ::hold) }.focusable()
    ) {
        Head(vm, focused)
        when (pos.tab) {
            NuvioCLiveNav.CHANNELS -> Channels(vm, focused, config.favourites)
            NuvioCLiveNav.GUIDE -> Guide(vm, focused)
            else -> Sports(vm, focused, config.hideScores)
        }
    }

    when (val o = open) {
        null -> Unit
        is Open.Menu -> LiveMenu(o.ch.name, null, listOf(
            LiveOption(if (o.ch.key in config.favourites) "Remove from favourites" else "Add to favourites") { vm.favourite(o.ch) },
            LiveOption("Add to Multiview") { vm.multi(o.ch); onPlay() },
            LiveOption("Versions", o.ch.versions.joinToString(", ") { it.label.ifEmpty { "Standard" } }) { open = Open.Versions(o.ch) },
            LiveOption("Fix guide", "Match it by hand") { open = Open.Fix(o.ch) },
            LiveOption("Hide this channel") { vm.hide(o.ch) }
        )) { open = null }
        is Open.Versions -> LiveMenu(o.ch.name, "The same channel in different quality. If one drops, the next takes over.", o.ch.versions.mapIndexed { i, v -> LiveOption(v.label.ifEmpty { "Standard" }) { play(o.ch, i) } }) { open = null }
        is Open.Fix -> LiveFinder("Guide for ${o.ch.name}", "Type the channel's name", o.ch.name, { t -> vm.repo.guideNames(t).map { (gid, n) -> LiveOption(n) { vm.say("Guide changed. It fills in within a minute or two."); vm.fix(o.ch, gid) } } }, "No guide channel with that name.") { open = null }
        is Open.Game -> GameMenu(vm, o.g, config.hideScores, config.teams, onPlay = { ch, v -> open = null; vm.play(ch, v, vm.gameChannels[o.g.id].orEmpty(), "Sports"); onPlay() }, onWrong = { open = Open.Wrong(o.g) }, onMulti = { vm.multi(it); onPlay() }) { open = null }
        is Open.Wrong -> LiveFinder("Channel for ${o.g.title}", "Type the channel's name", "", { t -> if (t.isBlank()) emptyList() else vm.repo.search(t).first.map { ch -> LiveOption(ch.name, ch.group) { vm.wrongChannel(o.g, ch) } } }, "No channel with that name.") { open = null }
        Open.Search -> LiveFinder("Search Live TV", "Channel or programme", "", { t -> vm.results(t, play) }, "Nothing found. Try fewer letters.") { open = null }
    }
}

/** A search box with its answers under it, used for Search, Fix guide and Wrong channel. */
@Composable
internal fun LiveFinder(title: String, hint: String, start: String, find: suspend (String) -> List<LiveOption>, nothing: String, onDismiss: () -> Unit) {
    var text by remember { mutableStateOf(start) }
    var found by remember { mutableStateOf<List<LiveOption>?>(null) }
    val box = remember { FocusRequester() }
    LaunchedEffect(Unit) { box.requestFocusAfterFrames() }
    LaunchedEffect(text) { delay(250); found = find(text) }
    NuvioDialog(onDismiss = onDismiss, title = title, width = 560.dp, contentSpacing = NuvioTheme.spacing.md) {
        NuvioTextField(value = text, onValueChange = { text = it }, modifier = Modifier.fillMaxWidth(), placeholder = hint, focusRequester = box)
        val list = found.orEmpty()
        if (found != null && list.isEmpty() && text.isNotBlank()) Text(nothing, style = MaterialTheme.typography.bodyMedium, color = NuvioTheme.colors.TextSecondary)
        LazyColumn(Modifier.fillMaxWidth().heightIn(max = 270.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            itemsIndexed(list) { _, o ->
                Button(
                    onClick = { onDismiss(); o.run() }, modifier = Modifier.fillMaxWidth(), shape = ButtonDefaults.shape(RoundedCornerShape(8.dp)), scale = ButtonDefaults.scale(focusedScale = 1f),
                    colors = ButtonDefaults.colors(containerColor = NuvioTheme.colors.BackgroundCard, contentColor = NuvioTheme.colors.TextPrimary)
                ) {
                    Column(Modifier.fillMaxWidth()) {
                        Text(o.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        if (o.detail.isNotEmpty()) Text(o.detail, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }
}

// ---- the tabs ----

@Composable
private fun BoxScope.Head(vm: NuvioCLiveViewModel, focused: Boolean) {
    val pos = vm.pos
    val busy by vm.repo.busy.collectAsState()
    Row(Modifier.offset(y = 21.dp).padding(horizontal = SIDE).fillMaxWidth().height(30.dp), verticalAlignment = Alignment.CenterVertically) {
        Text("Live TV", style = MaterialTheme.typography.headlineMedium, color = NuvioTheme.colors.TextPrimary, fontWeight = FontWeight.SemiBold, letterSpacing = nuvioCPageTitleSpacing107, maxLines = 1)
        Spacer(Modifier.width(17.dp))
        listOf("Channels", "Guide", "Sports").forEachIndexed { i, t ->
            Pill(t, on = pos.tab == i, focused = focused && pos.zone == Zone.HEAD && pos.head == i, plain = true)
            Spacer(Modifier.width(3.dp))
        }
        Line(busy.orEmpty(), live(12), NuvioTheme.colors.TextTertiary, Modifier.weight(1f).padding(horizontal = 14.dp), TextAlign.End)
        Pill("Multiview", on = false, focused = focused && pos.zone == Zone.HEAD && pos.head == 3)
        Spacer(Modifier.width(6.dp))
        Pill("Search", on = false, focused = focused && pos.zone == Zone.HEAD && pos.head == 4)
        Spacer(Modifier.width(14.dp))
        Line(nuvioCLiveClock(vm.now), live(14), NuvioTheme.colors.TextSecondary)
    }
}

@Composable
private fun Pill(text: String, on: Boolean, focused: Boolean, plain: Boolean = false) = Box(
    Modifier.height(29.dp).liveCard(focused, 14.5.dp, when { focused -> NuvioTheme.colors.FocusBackground; on -> Color(0xFF2B2F36); plain -> NuvioTheme.colors.Background; else -> NuvioTheme.colors.BackgroundCard }).padding(horizontal = 14.dp),
    contentAlignment = Alignment.Center
) { Line(text, live(13, if (on) FontWeight.Medium else FontWeight.Normal), if (on || focused) NuvioTheme.colors.TextPrimary else NuvioTheme.colors.TextSecondary) }

// ---- Channels ----

@Composable
private fun Groups(vm: NuvioCLiveViewModel, on: Boolean, modifier: Modifier, visible: Int) =
    LiveList(vm.pos.group, vm.groups.size, 39.dp, visible, modifier, id = { vm.groups.getOrNull(it)?.name ?: it }) { i ->
        val g = vm.groups.getOrNull(i) ?: return@LiveList
        val here = i == vm.pos.group
        Row(
            Modifier.padding(horizontal = 4.dp).fillMaxWidth().height(35.dp).liveCard(here && on, 7.dp, when { here && on -> NuvioTheme.colors.FocusBackground; here -> Color(0xFF2B2F36); else -> Color.Transparent }).padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val color = if (here) NuvioTheme.colors.TextPrimary else NuvioTheme.colors.TextSecondary
            Text(g.name, Modifier.weight(1f).then(if (here && on) Modifier.basicMarquee(iterations = Int.MAX_VALUE) else Modifier), style = MaterialTheme.typography.bodyMedium.merge(live(13)), color = color, maxLines = 1, softWrap = false, overflow = if (here && on) TextOverflow.Clip else TextOverflow.Ellipsis)
            Line(g.count.toString(), live(11), NuvioTheme.colors.TextTertiary, Modifier.padding(start = 8.dp))
        }
    }

@Composable
private fun BoxScope.Channels(vm: NuvioCLiveViewModel, focused: Boolean, favourites: List<String>) {
    val pos = vm.pos
    Groups(vm, focused && pos.zone == Zone.GROUPS, Modifier.offset(x = SIDE - 4.dp, y = 67.dp).width(153.dp).height(473.dp).clipToBounds(), 11)
    if (vm.rows.isEmpty()) {
        if (vm.rowsReady) Text(
            if (vm.groups.getOrNull(pos.group)?.special != null) "Nothing here yet. Hold OK on a channel to add it." else "No channels here.",
            Modifier.offset(x = 212.dp, y = 84.dp), style = MaterialTheme.typography.bodyMedium, color = NuvioTheme.colors.TextSecondary
        )
        return
    }
    LiveList(pos.row, vm.rows.size, 56.dp, 8, Modifier.offset(x = 199.dp, y = 67.dp).width(463.dp).height(473.dp).clipToBounds(), id = { vm.rows.getOrNull(it)?.key ?: it }) { i ->
        val ch = vm.rows.getOrNull(i) ?: return@LiveList
        val on = focused && pos.zone == Zone.LIST && i == pos.row
        val p = vm.programs[ch.key]?.let { NuvioCLiveRules.at(it, vm.now) }
        Row(Modifier.padding(horizontal = 4.dp).fillMaxWidth().height(52.dp).liveCard(on, 7.dp, if (on) NuvioTheme.colors.FocusBackground else Color.Transparent).padding(end = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Line(ch.num.toString(), live(12), NuvioTheme.colors.TextTertiary, Modifier.width(43.dp), TextAlign.Center)
            ChannelTile(ch, 59.dp, 35.dp)
            Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Line(ch.name, live(12), NuvioTheme.colors.TextSecondary, Modifier.weight(1f, fill = false))
                    if (ch.key in favourites) Icon(NuvioCLiveIcons.starOn, null, Modifier.size(9.dp), tint = NuvioTheme.colors.Secondary)
                }
                LiveScroll(p?.title ?: if (vm.programs.containsKey(ch.key)) "No guide for this channel" else "", on, live(14, FontWeight.Medium, 19), if (p != null) NuvioTheme.colors.TextPrimary else NuvioTheme.colors.TextTertiary)
            }
            if (p != null) Column(Modifier.width(85.dp)) {
                LiveBar(nuvioCLiveDone(p, vm.now), Modifier.fillMaxWidth())
                Line(nuvioCLiveLeft(p.end, vm.now), live(11), NuvioTheme.colors.TextSecondary, Modifier.fillMaxWidth().padding(top = 4.dp), TextAlign.End)
            }
        }
    }
    Info(vm)
}

/** Scrolls sideways while its row is highlighted and it does not fit; cut with an ellipsis otherwise. */
@Composable
internal fun LiveScroll(text: String, on: Boolean, style: androidx.compose.ui.text.TextStyle, color: Color, modifier: Modifier = Modifier) = Text(
    text, modifier.then(if (on) Modifier.basicMarquee(iterations = Int.MAX_VALUE, initialDelayMillis = 900, velocity = 32.dp) else Modifier),
    style = MaterialTheme.typography.bodyMedium.merge(style), color = color, maxLines = 1, softWrap = false, overflow = if (on) TextOverflow.Clip else TextOverflow.Ellipsis
)

@Composable
private fun Info(vm: NuvioCLiveViewModel) {
    val ch = vm.rows.getOrNull(vm.pos.row) ?: return
    val list = vm.programs[ch.key].orEmpty()
    val p = NuvioCLiveRules.at(list, vm.now)
    val art = vm.art?.takeIf { it.first == p?.title }?.second
    Column(Modifier.offset(x = 676.dp, y = 71.dp).width(244.dp)) {
        Box(Modifier.fillMaxWidth().height(137.dp).clip(RoundedCornerShape(7.dp)).background(NuvioTheme.colors.BackgroundCard), contentAlignment = Alignment.Center) {
            val picture = art?.backdrop?.ifEmpty { null } ?: p?.icon?.ifEmpty { null }
            if (picture == null) ChannelTile(ch, 120.dp, 70.dp)
            else {
                AsyncImage(model = picture, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                if (!art?.logo.isNullOrEmpty()) {
                    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0.45f to Color.Transparent, 1f to Color(0xCC000000))))
                    AsyncImage(model = art?.logo, contentDescription = null, contentScale = ContentScale.Fit, alignment = Alignment.BottomStart, modifier = Modifier.align(Alignment.BottomStart).padding(11.dp).width(110.dp).height(37.dp))
                }
            }
        }
        Line(if (p != null) nuvioCLiveRange(p) else ch.name, live(12, FontWeight.Medium), NuvioTheme.colors.Secondary, Modifier.padding(top = 10.dp))
        Text(p?.title ?: "No guide", style = MaterialTheme.typography.bodyMedium.merge(live(17, FontWeight.SemiBold, 21)), color = NuvioTheme.colors.TextPrimary, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 2.dp))
        if (!art?.meta.isNullOrEmpty()) Line(art?.meta.orEmpty(), live(12), NuvioTheme.colors.TextSecondary, Modifier.padding(top = 2.dp))
        val words = p?.text?.ifEmpty { null } ?: art?.text?.ifEmpty { null } ?: if (p == null) "The channel still plays." else ""
        if (words.isNotEmpty()) Text(words, style = MaterialTheme.typography.bodyMedium.merge(live(12, line = 17)), color = NuvioTheme.colors.TextSecondary, maxLines = 5, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 5.dp))
        val next = list.filter { it.start > vm.now }.take(3)
        if (next.isNotEmpty()) {
            Box(Modifier.padding(top = 11.dp, bottom = 7.dp).fillMaxWidth().height(0.5.dp).background(Color(0x1FFFFFFF)))
            next.forEach { q -> Row(Modifier.height(22.dp), verticalAlignment = Alignment.CenterVertically) { Line(nuvioCLiveClock(q.start), live(12), NuvioTheme.colors.TextSecondary, Modifier.width(62.dp)); Line(q.title, live(12), NuvioTheme.colors.TextPrimary) } }
        }
    }
}

// ---- Guide ----

private val NAMES = 218.dp // the channel column: wide enough for long names
private val TIMES = 264.dp // where the first half hour starts
private val HALF = 123.dp

@Composable
private fun BoxScope.Guide(vm: NuvioCLiveViewModel, focused: Boolean) {
    val pos = vm.pos
    val floor = pos.from
    Detail(vm)
    LiveScroll(vm.groups.getOrNull(pos.group)?.name.orEmpty(), false, live(13, FontWeight.Medium, 22), NuvioTheme.colors.TextPrimary, Modifier.offset(x = SIDE, y = 172.dp).width(NAMES))
    for (i in 0..5) Line(nuvioCLiveClock(floor + i * NuvioCLiveRules.HALF_HOUR), live(12, line = 22), NuvioTheme.colors.TextSecondary, Modifier.offset(x = TIMES + HALF * i, y = 172.dp))
    if (vm.rows.isEmpty() && vm.rowsReady) Text("Nothing in this group yet. Press Left for the others.", Modifier.offset(x = SIDE, y = 212.dp), style = MaterialTheme.typography.bodyMedium, color = NuvioTheme.colors.TextSecondary)
    Box(Modifier.offset(y = 196.dp).fillMaxWidth().height(344.dp).clipToBounds()) {
        LiveList(pos.row, vm.rows.size, 41.dp, 8, Modifier.fillMaxSize(), id = { vm.rows.getOrNull(it)?.key ?: it }) { i ->
            val ch = vm.rows.getOrNull(i) ?: return@LiveList
            val here = i == pos.row && pos.zone == Zone.LIST
            Box(Modifier.fillMaxWidth().height(38.dp)) {
                Row(Modifier.offset(x = SIDE).width(NAMES).height(38.dp), verticalAlignment = Alignment.CenterVertically) {
                    ChannelTile(ch, 46.dp, 27.dp)
                    Column(Modifier.weight(1f).padding(start = 9.dp)) {
                        LiveScroll(ch.name, here && focused, live(13, FontWeight.Medium, 16), if (here) NuvioTheme.colors.TextPrimary else Color(0xFFD3D8DF))
                        Line("${ch.num}" + if (ch.versions.first().quality == 4) " \u00B7 4K" else "", live(10, line = 13), NuvioTheme.colors.TextTertiary)
                    }
                }
                Cells(vm, ch, here && focused, floor)
            }
        }
        if (vm.now >= floor && vm.now < floor + NuvioCLiveViewModel.SPAN && vm.rows.isNotEmpty())
            Box(Modifier.offset(x = TIMES + HALF * ((vm.now - floor).toFloat() / NuvioCLiveRules.HALF_HOUR)).width(1.dp).fillMaxSize().background(NuvioTheme.colors.Secondary.copy(alpha = 0.55f)))
    }
    if (pos.zone == Zone.PANEL) {
        Box(Modifier.fillMaxSize().background(Color(0x9E000000)))
        Column(Modifier.offset(x = 20.dp, y = 60.dp).width(200.dp).height(440.dp).clip(RoundedCornerShape(12.dp)).background(NuvioTheme.colors.BackgroundElevated).padding(vertical = 15.dp, horizontal = 14.dp)) {
            Line("Groups", live(15, FontWeight.SemiBold), NuvioTheme.colors.TextPrimary, Modifier.padding(start = 6.dp, bottom = 6.dp))
            Groups(vm, focused, Modifier.fillMaxSize().clipToBounds(), 9)
        }
    }
}

@Composable
private fun BoxScope.Cells(vm: NuvioCLiveViewModel, ch: LiveChannel, rowOn: Boolean, from: Long) {
    val to = from + NuvioCLiveViewModel.SPAN
    val known = vm.programs[ch.key]
    val shown = known.orEmpty().filter { it.end > from && it.start < to }
    val per = HALF / NuvioCLiveRules.HALF_HOUR.toFloat()
    @Composable
    fun cell(a: Long, b: Long, p: LiveProgram?) {
        val x = per * (maxOf(a, from) - from).toFloat()
        val w = per * (minOf(b, to) - maxOf(a, from)).toFloat() - 3.dp
        if (w < 8.dp) return
        val on = rowOn && (if (p == null) true else vm.pos.time >= p.start && vm.pos.time < p.end)
        val live = p != null && p.start <= vm.now && p.end > vm.now
        Column(
            Modifier.offset(x = TIMES + x).width(w).height(38.dp).liveCard(on, 4.5.dp, when { on -> Color(0xFF23486F); live -> Color(0xFF1C2A3B); else -> Color(0xFF141A23) }).padding(horizontal = if (w > 30.dp) 8.dp else 3.dp),
            verticalArrangement = Arrangement.Center
        ) {
            if (w > 34.dp) {
                LiveScroll((if (p != null && p.start < from) "\u2039 " else "") + (p?.title ?: if (known != null) "No guide for this channel" else ""), on && p != null, live(12, FontWeight.Medium, 16), if (p == null) NuvioTheme.colors.TextTertiary else NuvioTheme.colors.TextPrimary)
                if (w > 75.dp && p != null) Line(nuvioCLiveRange(p), live(10, line = 13), if (on) Color(0xFFD3DCEA) else NuvioTheme.colors.TextTertiary)
            }
        }
    }
    if (shown.isEmpty()) cell(from, to, null)
    else shown.forEach { androidx.compose.runtime.key(it.start) { cell(it.start, it.end, it) } }
}

@Composable
private fun Detail(vm: NuvioCLiveViewModel) {
    val ch = vm.rows.getOrNull(vm.pos.row) ?: return
    val p = vm.here()
    val art = vm.art?.takeIf { it.first == p?.title }?.second
    Row(Modifier.offset(x = SIDE, y = 64.dp).width(880.dp).height(98.dp)) {
        Column(Modifier.weight(1f).padding(end = 30.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Line(ch.name, live(12, line = 16), NuvioTheme.colors.TextSecondary, Modifier.weight(1f, fill = false))
                if (p != null) Line(nuvioCLiveRange(p), live(12, line = 16), NuvioTheme.colors.TextSecondary)
                if (p != null && p.start <= vm.now && p.end > vm.now) LiveTag("LIVE", Color(0xFFD8343A), Color.White)
                else if (p != null && vm.hasBell(p.start, p.title)) LiveTag("REMINDER SET", color = NuvioTheme.colors.Secondary)
            }
            Line(p?.title ?: "No guide for this channel", live(20, FontWeight.SemiBold, 26), NuvioTheme.colors.TextPrimary, Modifier.padding(top = 2.dp))
            val words = p?.text?.ifEmpty { null } ?: art?.text?.ifEmpty { null } ?: if (p == null) "The channel still plays." else ""
            Text(words, style = MaterialTheme.typography.bodyMedium.merge(live(12, line = 17)), color = NuvioTheme.colors.TextSecondary, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 3.dp))
        }
        Box(Modifier.width(174.dp).height(98.dp).clip(RoundedCornerShape(7.dp)).background(NuvioTheme.colors.BackgroundCard), contentAlignment = Alignment.Center) {
            val picture = art?.backdrop?.ifEmpty { null } ?: p?.icon?.ifEmpty { null }
            if (picture == null) ChannelTile(ch, 84.dp, 50.dp) else AsyncImage(model = picture, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        }
    }
}

// ---- Sports ----

@Composable
private fun BoxScope.Sports(vm: NuvioCLiveViewModel, focused: Boolean, hide: Boolean) {
    val pos = vm.pos
    val onNow = vm.liveGames(); val later = vm.laterGames()
    val names = listOf("Today", "Tomorrow", java.time.LocalDate.now().plusDays(2).dayOfWeek.getDisplayName(DayStyle.FULL, Locale.ENGLISH), "My teams", "Hide scores")
    Row(Modifier.offset(x = SIDE, y = 64.dp).width(880.dp), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        names.forEachIndexed { i, n ->
            if (i == 3) Spacer(Modifier.weight(1f))
            Pill(n, on = i == vm.day || (i == 3 && vm.mine) || (i == 4 && hide), focused = focused && pos.zone == Zone.DAYS && pos.pill == i)
        }
    }
    if (onNow.isEmpty() && later.isEmpty()) {
        if (!vm.gamesReady) LoadingIndicator(Modifier.offset(x = 460.dp, y = 230.dp).size(34.dp))
        else Text(if (vm.mine) "None of your teams play. Turn off My teams to see every game." else "No games in your leagues that day. Choose more leagues in Settings, Live TV.", Modifier.offset(x = SIDE, y = 118.dp), style = MaterialTheme.typography.bodyMedium, color = NuvioTheme.colors.TextSecondary)
        return
    }
    if (onNow.isNotEmpty()) {
        Line("Live now", live(16, FontWeight.Medium), NuvioTheme.colors.TextPrimary, Modifier.offset(x = SIDE, y = 107.dp))
        LiveList(pos.live, onNow.size, 223.dp, 4, Modifier.offset(x = SIDE - 4.dp, y = 131.dp).width(924.dp).height(161.dp).clipToBounds(), across = true, id = { onNow.getOrNull(it)?.id ?: it }) { i ->
            onNow.getOrNull(i)?.let { GameCard(vm, it, focused && pos.zone == Zone.LIVE && pos.live == i, hide) }
        }
    }
    val y = if (onNow.isEmpty()) 107.dp else 292.dp
    if (later.isEmpty()) return
    Line(if (vm.day == 0) if (later.any { it.state == "pre" }) "Later today" else "Finished today" else names[vm.day], live(16, FontWeight.Medium), NuvioTheme.colors.TextPrimary, Modifier.offset(x = SIDE, y = y))
    val rows = (later.size + 1) / 2
    val tall = 540.dp - y - 26.dp
    LiveList(pos.later / 2, rows, 67.dp, (tall / 67.dp).toInt(), Modifier.offset(x = SIDE - 4.dp, y = y + 24.dp).width(888.dp).height(tall).clipToBounds()) { r ->
        Row(Modifier.padding(horizontal = 4.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            for (c in 0..1) later.getOrNull(r * 2 + c)?.let { LaterGame(vm, it, focused && pos.zone == Zone.LATER && pos.later == r * 2 + c, hide) }
        }
    }
}

@Composable
private fun GameCard(vm: NuvioCLiveViewModel, g: LiveGame, on: Boolean, hide: Boolean) {
    val channels = vm.gameChannels[g.id]
    Box(Modifier.offset(x = 4.dp, y = 4.dp).width(212.dp).height(150.dp).liveCard(on, 9.dp, if (on) NuvioTheme.colors.FocusBackground else NuvioTheme.colors.BackgroundCard).padding(horizontal = 12.dp, vertical = 11.dp)) {
        Column(Modifier.fillMaxSize()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Line(g.league, live(11), NuvioTheme.colors.TextSecondary, Modifier.weight(1f))
                LiveTag(if (hide) NuvioCLiveSports.safeClock(g) else g.clock, Color(0xFFD8343A), Color.White)
            }
            Spacer(Modifier.height(9.dp))
            val away = g.second
            if (away == null) Text(g.home.name, style = MaterialTheme.typography.bodyMedium.merge(live(15, FontWeight.Medium, 20)), color = NuvioTheme.colors.TextPrimary, maxLines = 3, overflow = TextOverflow.Ellipsis)
            else { Side(g.first, hide); Spacer(Modifier.height(7.dp)); Side(away, hide) }
            Spacer(Modifier.weight(1f))
            Line(
                when { channels == null -> "Looking for the channel"; channels.isEmpty() -> "Not on your channels"; channels.size == 1 -> channels[0].name; else -> "${channels[0].name} and ${channels.size - 1} more" },
                live(11), if (channels.isNullOrEmpty()) NuvioTheme.colors.TextTertiary else NuvioTheme.colors.TextPrimary
            )
        }
    }
}

@Composable
private fun Side(t: LiveTeam, hide: Boolean) = Row(verticalAlignment = Alignment.CenterVertically) {
    TeamDisc(t, 28.dp)
    Line(t.short, live(14, FontWeight.Medium), NuvioTheme.colors.TextPrimary, Modifier.weight(1f).padding(horizontal = 9.dp))
    Line(if (hide) "\u2013" else t.score, live(18, FontWeight.SemiBold), NuvioTheme.colors.TextPrimary)
}

@Composable
private fun LaterGame(vm: NuvioCLiveViewModel, g: LiveGame, on: Boolean, hide: Boolean) = Row(
    Modifier.width(434.dp).height(60.dp).liveCard(on, 7.dp, if (on) NuvioTheme.colors.FocusBackground else NuvioTheme.colors.BackgroundCard).padding(horizontal = 12.dp),
    verticalAlignment = Alignment.CenterVertically
) {
    val over = g.state == "post"
    Line(if (over) "Finished" else nuvioCLiveClock(g.start), live(13, FontWeight.Medium), if (over) NuvioTheme.colors.TextSecondary else NuvioTheme.colors.TextPrimary, Modifier.width(66.dp))
    val away = g.second
    if (away != null) { TeamDisc(g.first, 28.dp); Spacer(Modifier.width(3.dp)); TeamDisc(away, 28.dp) }
    Column(Modifier.weight(1f).padding(horizontal = 11.dp)) {
        LiveScroll(if (over && away != null && !hide) "${g.first.short} ${g.first.score} \u2013 ${away.score} ${away.short}" else g.title, on, live(13, FontWeight.Medium, 17), NuvioTheme.colors.TextPrimary)
        val ch = vm.gameChannels[g.id]
        Line(g.league + if (over || ch == null) "" else if (ch.isEmpty()) " \u00B7 Not on your channels" else " \u00B7 ${ch.first().name}", live(11, line = 15), NuvioTheme.colors.TextSecondary)
    }
    if (!over) Icon(NuvioCLiveIcons.bell, null, Modifier.size(16.dp), tint = if (vm.hasBell(g.start, g.title)) NuvioTheme.colors.Secondary else NuvioTheme.colors.TextTertiary)
}

@Composable
private fun GameMenu(vm: NuvioCLiveViewModel, g: LiveGame, hide: Boolean, mine: Set<String>, onPlay: (LiveChannel, Int?) -> Unit, onWrong: () -> Unit, onMulti: (LiveChannel) -> Unit, onDismiss: () -> Unit) {
    val channels = vm.gameChannels[g.id].orEmpty()
    val options = buildList {
        if (g.live || g.state == "pre") channels.forEach { ch -> add(LiveOption(ch.name, ch.versions.joinToString(", ") { it.label.ifEmpty { "Standard" } } + " \u00B7 " + ch.group) { onPlay(ch, null) }) }
        channels.firstOrNull()?.let { if (g.live) add(LiveOption("Add to Multiview") { onMulti(it) }) }
        if (g.state == "pre") add(LiveOption(if (vm.hasBell(g.start, g.title)) "Remove reminder" else "Remind me") { vm.bell(g.start, g.title, channels.firstOrNull()?.key.orEmpty()) })
        listOfNotNull(g.first, g.second).takeIf { g.away != null }?.forEach { t -> add(LiveOption(if (t.name in mine) "Stop following ${t.short}" else "Follow ${t.short}") { vm.follow(t.name) }) }
        if (g.state != "post") add(LiveOption(if (channels.isEmpty()) "Pick the channel" else "Wrong channel?", "The choice is remembered for ${g.home.short}", keepOpen = true) { onWrong() })
    }
    val time = if (g.state == "pre") nuvioCLiveClock(g.start) else if (hide) NuvioCLiveSports.safeClock(g) else g.clock
    LiveMenu(g.title, "${g.league}, $time", options, onDismiss)
}
