package com.nuvio.tv.ui.screens.livetv

// [fork] Nuvio C round 111 LIVE_TV_111: the Live TV page: Channels, Guide and Sports.

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.runtime.derivedStateOf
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.nuvio.tv.ui.components.PopupButton134 as Button // [fork] round 134: keeps its width in pop-ups
import androidx.tv.material3.ButtonDefaults
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import coil3.compose.AsyncImage
import com.nuvio.tv.LocalContentFocusRequester
import com.nuvio.tv.core.nuvioc.live.LiveChannel
import com.nuvio.tv.core.nuvioc.live.LiveGroup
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

internal val SIDE = 40.dp
private val ROOM_112 = 47.dp // what the tabs give back to the lists
internal val GROUPS_W = if (com.nuvio.tv.NuvioCFeatures.LIVE_WIDE_125) 236.dp else 208.dp

@Composable
fun NuvioCLiveScreen(viewModel: NuvioCLiveViewModel = hiltViewModel(), sports: Boolean = false, onGuide: () -> Unit = {}, onPlay: () -> Unit) { // [sports], [onGuide] round 132 LIVE_SPLIT_132
    val context = LocalContext.current
    val holder = LocalContentFocusRequester.current
    LaunchedEffect(Unit) {
        NuvioCLiveTime.h24 = android.text.format.DateFormat.is24HourFormat(context)
        if (sports && NuvioCLiveSession.openGuide) { onGuide(); return@LaunchedEffect } // "Guide" was asked for in the player
        if (viewModel.open(sports)) viewModel.last()?.let { viewModel.play(it); onPlay() }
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
    data object Playlist : Open
    data object Groups : Open
    data object Day : Open
    data object Jump : Open
    data object Filter : Open
    data object Leagues : Open
}

@Composable
private fun Page(vm: NuvioCLiveViewModel, holder: FocusRequester, onPlay: () -> Unit) {
    val config by vm.config.collectAsState()
    var focused by remember { mutableStateOf(false) }
    var open by remember { mutableStateOf<Open?>(null) }
    val keys = remember { LiveKeys(tall = { com.nuvio.tv.NuvioCFeatures.LIVE_MOTION_133 && vm.pos.zone == Zone.LATER }) }
    val tab by remember { derivedStateOf { vm.pos.tab } }
    val inHead by remember { derivedStateOf { vm.pos.zone == Zone.HEAD } }
    val play: (LiveChannel, Int?) -> Unit = { ch, v -> open = null; vm.play(ch, v); onPlay() }

    fun ok() {
        if (vm.moving != null) { vm.drop(keep = true); return } // round 125
        val pos = vm.pos
        val ch = vm.rows.getOrNull(pos.row)
        when (pos.zone) {
            Zone.HEAD -> when (pos.head) { NuvioCLiveNav.MULTI -> { vm.multi(null); onPlay() }; NuvioCLiveNav.SEARCH -> open = Open.Search; else -> if (NuvioCLiveNav.SPLIT) vm.turn() else if (NuvioCLiveNav.OK_TABS) vm.toTab(pos.head) else vm.enterPage() }
            Zone.PICK -> open = Open.Playlist
            Zone.GROUPS, Zone.PANEL -> if (vm.rows.isNotEmpty()) vm.land(Zone.LIST)
            Zone.LIST -> if (ch != null) {
                val p = vm.here()
                if (pos.tab == NuvioCLiveNav.GUIDE && p != null && p.start > vm.now) vm.bell(p.start, p.title, ch.key) else play(ch, null)
            }
            Zone.DAYS -> if (pos.tab == NuvioCLiveNav.GUIDE) open = Open.Jump else if (!NuvioCLiveNav.GRID) vm.pill(pos.pill) else open = if (pos.pill == NuvioCLiveNav.DAY) Open.Day else Open.Filter
            Zone.LIVE -> vm.liveGames().getOrNull(pos.live)?.let { open = Open.Game(it) }
            Zone.LATER -> vm.laterGames().getOrNull(pos.later)?.let { g ->
                val channels = vm.gameChannels[g.id].orEmpty()
                if (com.nuvio.tv.NuvioCFeatures.SPORTS_OK_132) open = Open.Game(g) // round 132: OK opens the game's channels, hold OK takes the first
                else if (g.state == "pre" && g.start > vm.now) vm.bell(g.start, g.title, channels.firstOrNull()?.key.orEmpty())
                // round 131: the button on top says "Watch on": OK does just that, hold OK has the rest
                else if (NuvioCLiveNav.MATCH && gameKey131(vm, g) == com.nuvio.tv.core.nuvioc.NuvioCRound131Rules.GameKey.WATCH) { vm.play(channels.first(), null, channels, "Sports"); onPlay() }
                else open = Open.Game(g)
            }
        }
    }
    fun hold() {
        if (vm.moving != null) return
        val pos = vm.pos
        when (pos.zone) {
            Zone.LIST -> vm.rows.getOrNull(pos.row)?.let { open = Open.Menu(it) }
            Zone.LIVE -> vm.liveGames().getOrNull(pos.live)?.let { open = Open.Game(it) }
            Zone.LATER -> vm.laterGames().getOrNull(pos.later)?.let { g ->
                val channels = vm.gameChannels[g.id].orEmpty()
                if (com.nuvio.tv.NuvioCFeatures.SPORTS_OK_132 && gameKey131(vm, g) == com.nuvio.tv.core.nuvioc.NuvioCRound131Rules.GameKey.WATCH) { vm.play(channels.first(), null, channels, "Sports"); onPlay() }
                else if (com.nuvio.tv.NuvioCFeatures.SPORTS_OK_132 && g.state == "pre" && !g.allDay && g.start > vm.now) vm.bell(g.start, g.title, channels.firstOrNull()?.key.orEmpty())
                else open = Open.Game(g)
            }
            else -> ok()
        }
    }

    // round 119: the list of days lives on the page, so the highlight has nowhere to get lost
    var dayAt by remember { androidx.compose.runtime.mutableIntStateOf(-1) }
    val picking by remember { derivedStateOf { dayAt >= 0 } }
    fun ok119() { vm.settleHere(); if (dayAt >= 0) { vm.toDay(dayAt); dayAt = -1 } else if (com.nuvio.tv.NuvioCFeatures.SPORTS_DAYS_119 && NuvioCLiveNav.GRID && vm.pos.tab == NuvioCLiveNav.SPORTS && vm.pos.zone == Zone.DAYS && vm.pos.pill == NuvioCLiveNav.DAY) dayAt = vm.day else ok() }
    fun hold119() { vm.settleHere(); if (dayAt < 0) hold() }
    fun move119(dx: Int, dy: Int, held: Boolean): Boolean { if (dayAt < 0) return vm.move(dx, dy, held); dayAt = (dayAt + dy).coerceIn(0, NuvioCLiveNav.DAY_PILLS - 1); return true }

    if (com.nuvio.tv.NuvioCFeatures.LIVE_BACKDROP_119) LiveBackdrop119(vm)
    val canBack by remember { derivedStateOf { vm.canBack } }
    BackHandler(enabled = focused && if (NuvioCLiveNav.SPLIT) canBack else !inHead) { vm.back() }
    BackHandler(enabled = picking) { dayAt = -1 }
    LaunchedEffect(Unit) { holder.requestFocusAfterFrames() }
    Box(
        Modifier.fillMaxSize().focusRequester(holder).onFocusChanged { focused = it.isFocused }
            .onKeyEvent { e -> keys.on(e.nativeKeyEvent, ::move119, ::ok119, ::hold119) }.focusable()
    ) {
        // round 112: three rows down the tabs step aside and the page moves up into their place
        val away by remember { derivedStateOf { vm.pos.away } }
        val up = animateDpAsState(if (away) ROOM_112 else 0.dp, tween(240, easing = FastOutSlowInEasing), label = "tabs")
        Box(Modifier.fillMaxSize().zIndex(1f).graphicsLayer { alpha = 1f - up.value / ROOM_112 }.offset { IntOffset(0, -up.value.roundToPx()) }) { if (NuvioCLiveNav.SPLIT || NuvioCLiveNav.OK_TABS) Head132(vm, focused) else Head(vm, focused) }
        Box(Modifier.fillMaxSize().offset { IntOffset(0, -up.value.roundToPx()) }) {
            when (tab) {
                NuvioCLiveNav.CHANNELS -> if (com.nuvio.tv.NuvioCFeatures.LIVE_LOOK_114) Channels114(vm, focused, config.favourites) else Channels(vm, focused, config.favourites)
                NuvioCLiveNav.GUIDE -> if (com.nuvio.tv.NuvioCFeatures.LIVE_LOOK_114) Guide114(vm, focused) else Guide(vm, focused)
                else -> if (com.nuvio.tv.NuvioCFeatures.LIVE_LOOK_114) Sports114(vm, focused, config.hideScores) else Sports(vm, focused, config.hideScores)
            }
        }
        if (com.nuvio.tv.NuvioCFeatures.LIVE_NOTICE_119) LiveNotice119(vm)
        if (picking) Box(Modifier.fillMaxSize().zIndex(2f)) { LiveDays119(vm) { dayAt.coerceAtLeast(0) } }
    }

    when (val o = open) {
        null -> Unit
        is Open.Menu -> LiveMenu(o.ch.name, null, listOfNotNull(
            if (com.nuvio.tv.NuvioCFeatures.LIVE_FAV_ORDER_125 && vm.inFavourites && vm.rows.size > 1) LiveOption("Move") { vm.lift(o.ch) } else null, // round 125
            LiveOption(if (o.ch.key in config.favourites) "Remove from favourites" else "Add to favourites") { vm.favourite(o.ch) },
            LiveOption("Add to Multiview") { vm.multi(o.ch); onPlay() },
            LiveOption("Versions", o.ch.versions.joinToString(", ") { it.label.ifEmpty { "Standard" } }) { open = Open.Versions(o.ch) },
            LiveOption("Fix guide", "Match it by hand") { open = Open.Fix(o.ch) },
            LiveOption("Hide this channel") { vm.hide(o.ch) }
        ), onDismiss = { open = null })
        is Open.Versions -> LiveMenu(o.ch.name, "The same channel in different quality. If one drops, the next takes over.", o.ch.versions.mapIndexed { i, v -> LiveOption(v.label.ifEmpty { "Standard" }) { play(o.ch, i) } }, onDismiss = { open = null })
        is Open.Fix -> LiveFinder("Guide for ${o.ch.name}", "Type the channel's name", o.ch.name, { t -> vm.repo.guideNames(t).map { (gid, n) -> LiveOption(n) { vm.say("Guide changed. It fills in within a minute or two."); vm.fix(o.ch, gid) } } }, "No guide channel with that name.") { open = null }
        is Open.Game -> GameMenu(vm, o.g, config.hideScores, config.teams, onPlay = { ch, v -> open = null; vm.play(ch, v, vm.gameChannels[o.g.id].orEmpty(), "Sports"); onPlay() }, onWrong = { open = Open.Wrong(o.g) }, onMulti = { vm.multi(it); onPlay() }) { open = null }
        is Open.Wrong -> LiveFinder("Channel for ${o.g.title}", "Type the channel's name", "", { t -> if (t.isBlank()) emptyList() else vm.repo.search(t).first.map { ch -> LiveOption(ch.name, ch.group) { vm.wrongChannel(o.g, ch) } } }, "No channel with that name.") { open = null }
        // round 116: which playlist Channels and Guide show, and the groups to keep
        Open.Playlist -> {
            val providers by com.nuvio.tv.data.nuvioc.live.NuvioCLivePrefs.providers.collectAsState()
            val shown = com.nuvio.tv.data.nuvioc.live.NuvioCLivePrefs.shownPlaylist()
            fun many(n: Int) = "%,d channels".format(Locale.ENGLISH, n)
            LiveMenu("Playlist", "What Channels and Guide show. Kept for this profile.",
                (if (providers.size > 1) listOf(LiveOption("All playlists", many(providers.sumOf { it.channels }), shown == null) { vm.playlist("") }) else emptyList()) +
                    providers.map { p -> LiveOption(p.name, many(p.channels) + if (p.error.isEmpty()) "" else ". ${p.error}", shown == p.id || providers.size == 1) { vm.playlist(p.id) } } +
                    LiveOption("Choose groups", "Tick the groups you want to see") { open = Open.Groups },
                onDismiss = { open = null }, width = 400.dp)
        }
        Open.Groups -> androidx.compose.ui.window.Dialog(onDismissRequest = { open = null }, properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
            val first = remember { FocusRequester() }
            Box(Modifier.fillMaxSize().background(NuvioTheme.colors.Background)) { NuvioCLiveChooseGroups(vm.repo, first) { open = null } }
        }
        // round 118: what the row of day pills was
        Open.Day -> LiveMenu("Day", null, List(NuvioCLiveNav.DAY_PILLS) { i -> LiveOption(nuvioCLiveDayName(i), current = i == vm.day) { vm.toDay(i) } }, onDismiss = { open = null })
        // round 129: the Guide's other days
        Open.Jump -> LiveMenu("Go to", null, vm.jumps().map { j -> LiveOption(j.name, nuvioCLiveClock(j.at)) { vm.jump(j.at) } }, onDismiss = { open = null })
        Open.Filter -> LiveMenu("Filter", if (com.nuvio.tv.NuvioCFeatures.SPORTS_MORE_133) null else "Leagues and teams are chosen in Settings, Live TV.", listOfNotNull(
            if (com.nuvio.tv.NuvioCFeatures.SPORTS_MORE_133) LiveOption("Sports and leagues", "${config.leagues.size} chosen") { open = Open.Leagues } else null,
            LiveOption("My teams only", if (vm.mine) "On" else "Off", current = vm.mine) { vm.onlyMine(!vm.mine) },
            LiveOption("Hide scores", if (config.hideScores) "On" else "Off", current = config.hideScores) { vm.hideScores(!config.hideScores) }
        ), onDismiss = { open = null })
        // round 133 SPORTS_MORE_133: the same list as in Settings, Live TV
        Open.Leagues -> com.nuvio.tv.ui.screens.settings.SettingsMultiChoiceDialog("Sports and leagues", NuvioCLiveSports.LEAGUES.map { com.nuvio.tv.ui.screens.settings.SettingsPickerOption(it.id, it.name, it.sport) },
            config.leagues.toList(), { open = null; vm.leagues(it) }, { open = null })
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
    NuvioDialog(onDismiss = onDismiss, title = title, width = 640.dp, usePlatformDefaultWidth = false, contentSpacing = NuvioTheme.spacing.md) {
        NuvioTextField(value = text, onValueChange = { text = it }, modifier = Modifier.fillMaxWidth(), placeholder = hint, focusRequester = box)
        val list = found.orEmpty()
        if (found != null && list.isEmpty() && text.isNotBlank()) Text(nothing, style = MaterialTheme.typography.bodyMedium, color = NuvioTheme.colors.TextSecondary)
        LazyColumn(Modifier.fillMaxWidth().heightIn(max = 270.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            itemsIndexed(list) { _, o ->
                Button(
                    onClick = { onDismiss(); o.run() }, modifier = Modifier.fillMaxWidth(), shape = ButtonDefaults.shape(RoundedCornerShape(10.dp)), scale = ButtonDefaults.scale(focusedScale = 1f),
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
    val tab by remember { derivedStateOf { vm.pos.tab } }
    val at by remember { derivedStateOf { if (vm.pos.zone == Zone.HEAD) vm.pos.head else -1 } }
    val busy by vm.repo.busy.collectAsState()
    Row(Modifier.offset(y = 21.dp).padding(horizontal = SIDE).fillMaxWidth().height(30.dp), verticalAlignment = Alignment.CenterVertically) {
        Text("Live TV", style = MaterialTheme.typography.headlineMedium, color = NuvioTheme.colors.TextPrimary, fontWeight = FontWeight.SemiBold, letterSpacing = nuvioCPageTitleSpacing107, maxLines = 1)
        Spacer(Modifier.width(17.dp))
        NuvioCLiveNav.TABS.forEachIndexed { i, t ->
            LivePill(t, on = tab == i, focused = focused && at == i, plain = true, veil = NuvioCLiveNav.MATCH && tab == NuvioCLiveNav.SPORTS)
            Spacer(Modifier.width(3.dp))
        }
        Line(if (com.nuvio.tv.NuvioCFeatures.LIVE_NOTICE_119 && vm.guideBare) "" else busy.orEmpty(), live(12), NuvioTheme.colors.TextTertiary, Modifier.weight(1f).padding(horizontal = 14.dp), TextAlign.End)
        // round 131: Sports' two buttons, in the same line
        val veil = NuvioCLiveNav.MATCH && tab == NuvioCLiveNav.SPORTS
        if (veil) {
            val pill by remember { derivedStateOf { if (vm.pos.zone == Zone.DAYS) vm.pos.pill else -1 } }
            val config by vm.config.collectAsState()
            Box(Modifier.onGloballyPositioned { LiveDayPlace131.x = it.positionInRoot().x }) { LivePill(nuvioCLiveDayShort131(vm.day), on = false, focused = focused && pill == NuvioCLiveNav.DAY, icon = NuvioCLiveIcons.down, veil = true) }
            Spacer(Modifier.width(8.dp))
            LivePill(listOf(vm.mine, config.hideScores).count { it }.let { n -> if (n == 0) "Filter" else "Filter \u00B7 $n on" }, on = false, focused = focused && pill == NuvioCLiveNav.FILTER, veil = true)
            Spacer(Modifier.width(8.dp))
        }
        // round 116: Multiview is something you open, not a page, so it stands with Search
        LivePill("Multiview", on = false, focused = focused && at == NuvioCLiveNav.MULTI, icon = NuvioCLiveIcons.multi, veil = veil)
        Spacer(Modifier.width(8.dp))
        LivePill("Search", on = false, focused = focused && at == NuvioCLiveNav.SEARCH, icon = NuvioCLiveIcons.search, veil = veil)
        Spacer(Modifier.width(14.dp))
        Line(nuvioCLiveClock(vm.now), live(14), if (veil) Color.White else NuvioTheme.colors.TextSecondary)
    }
}

/** Round 112: focused = white with dark words, like every other pill in the app. */
@Composable
internal fun LivePill(text: String, on: Boolean, focused: Boolean, plain: Boolean = false, icon: androidx.compose.ui.graphics.vector.ImageVector? = null, veil: Boolean = false, bare: Boolean = false) = Row( // [veil] round 131: over a picture; [bare] round 132: the line draws the white itself
    Modifier.height(29.dp).clip(RoundedCornerShape(50)).background(when { focused -> if (bare) Color.Transparent else Color.White; veil && on -> Color(0x33FFFFFF); veil && !plain -> Color(0x6105070A); on -> Color(0xFF2B2F36); plain -> Color.Transparent; else -> NuvioTheme.colors.BackgroundCard }).padding(horizontal = if (icon != null) 12.dp else 14.dp),
    verticalAlignment = Alignment.CenterVertically
) {
    if (icon != null) Icon(icon, null, Modifier.padding(end = 6.dp).size(15.dp), tint = if (focused) Color(0xFF111215) else if (veil) Color.White else NuvioTheme.colors.TextSecondary)
    Line(text, live(13, if (on || focused) FontWeight.Medium else FontWeight.Normal), if (focused) Color(0xFF111215) else if (on || veil) NuvioTheme.colors.TextPrimary else NuvioTheme.colors.TextSecondary)
}

/** Round 116: the playlist shown, over the groups. */
@Composable
internal fun LivePlaylistButton(on: Boolean, modifier: Modifier) {
    val providers by com.nuvio.tv.data.nuvioc.live.NuvioCLivePrefs.providers.collectAsState()
    val config by com.nuvio.tv.data.nuvioc.live.NuvioCLivePrefs.config.collectAsState()
    val name = if (providers.size == 1) providers[0].name else providers.firstOrNull { it.id == config.playlist }?.name ?: "All playlists"
    val ink = if (on) Color(0xFF111215) else NuvioTheme.colors.TextPrimary
    Row(
        modifier.height(36.dp).clip(RoundedCornerShape(10.dp)).background(if (on) Color.White else NuvioTheme.colors.BackgroundCard).padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(NuvioCLiveIcons.playlist, null, Modifier.size(16.dp), tint = ink)
        LiveScroll(name, on, live(14, FontWeight.SemiBold, 19), ink, Modifier.weight(1f))
        Icon(NuvioCLiveIcons.down, null, Modifier.size(14.dp), tint = ink)
    }
}

// ---- Channels ----

@Composable
internal fun LiveGroups(vm: NuvioCLiveViewModel, on: Boolean, modifier: Modifier, visible: Int, wide: Dp? = null) = // [wide] round 132 LIVE_GLIDE_132: how wide a row is, for the ring that travels
    if (wide != null && com.nuvio.tv.NuvioCFeatures.LIVE_GLIDE_132) {
        val lit by androidx.compose.runtime.rememberUpdatedState(on)
        val slim = com.nuvio.tv.NuvioCFeatures.LIVE_WIDE_125
        val ring = remember { LiveRing(10.dp) { if (lit) LiveSpot(vm.pos.group.toFloat(), 4.dp, wide, if (slim) 34.dp else 37.dp) else null } }
        LiveList({ vm.pos.group }, vm.groups.size, if (slim) 37.dp else 41.dp, visible, modifier, id = { vm.groups.getOrNull(it)?.name ?: it }, ring = ring, clip = true) { i -> GroupRow(vm, i, on, ringed = true) }
    } else
    LiveList({ vm.pos.group }, vm.groups.size, if (com.nuvio.tv.NuvioCFeatures.LIVE_WIDE_125) 37.dp else 41.dp, visible, modifier, id = { vm.groups.getOrNull(it)?.name ?: it }) { i -> GroupRow(vm, i, on) }

@Composable
private fun GroupRow(vm: NuvioCLiveViewModel, i: Int, on: Boolean, ringed: Boolean = false) {
    val g = vm.groups.getOrNull(i) ?: return
    val here by remember(i) { derivedStateOf { i == vm.pos.group } }
    LiveGroupRow(g, here, on, slim = com.nuvio.tv.NuvioCFeatures.LIVE_WIDE_125, ringed = ringed)
}

/** Round 112: wider and bolder, the same on the page, in the player and when picking for Multiview. */
@Composable
internal fun LiveGroupRow(g: LiveGroup, here: Boolean, on: Boolean, slim: Boolean = false, ringed: Boolean = false) = Row( // [ringed] round 132: the list draws the ring
    Modifier.padding(horizontal = 4.dp).fillMaxWidth().height(if (slim) 34.dp else 37.dp).liveCard(here && on && !ringed, if (com.nuvio.tv.NuvioCFeatures.LIVE_LOOK_114) 10.dp else 7.dp, when { here && on -> NuvioTheme.colors.FocusBackground; here -> Color(0xFF2B2F36); else -> Color.Transparent }).padding(horizontal = 12.dp),
    verticalAlignment = Alignment.CenterVertically
) {
    val color = if (here) NuvioTheme.colors.TextPrimary else Color(0xFFC6CBD3)
    Text(g.name, Modifier.weight(1f).then(if (here && on) Modifier.basicMarquee(iterations = Int.MAX_VALUE) else Modifier), style = MaterialTheme.typography.bodyMedium.merge(live(14, FontWeight.Medium, 19)).copy(fontSize = if (slim) 13.sp else 14.5.sp), color = color, maxLines = 1, softWrap = false, overflow = if (here && on) TextOverflow.Clip else TextOverflow.Ellipsis)
    Line(g.count.toString(), live(12), NuvioTheme.colors.TextTertiary, Modifier.padding(start = 8.dp))
}

@Composable
private fun BoxScope.Channels(vm: NuvioCLiveViewModel, focused: Boolean, favourites: List<String>) {
    val inGroups by remember { derivedStateOf { vm.pos.zone == Zone.GROUPS } }
    val inList by remember { derivedStateOf { vm.pos.zone == Zone.LIST } }
    val away by remember { derivedStateOf { vm.pos.away } }
    LiveGroups(vm, focused && inGroups, Modifier.offset(x = SIDE - 4.dp, y = 67.dp).width(GROUPS_W).height(520.dp).clipToBounds(), if (away) 12 else 11)
    val x = SIDE + GROUPS_W + 6.dp
    if (vm.rows.isEmpty()) {
        val special by remember { derivedStateOf { vm.groups.getOrNull(vm.pos.group)?.special != null } }
        if (vm.rowsReady) Text(
            if (special) "Nothing here yet. Hold OK on a channel to add it." else "No channels here.",
            Modifier.offset(x = x + 9.dp, y = 84.dp), style = MaterialTheme.typography.bodyMedium, color = NuvioTheme.colors.TextSecondary
        )
        return
    }
    LiveList({ vm.pos.row }, vm.rows.size, 56.dp, if (away) 9 else 8, Modifier.offset(x = x, y = 67.dp).width(412.dp).height(520.dp).clipToBounds(), id = { vm.rows.getOrNull(it)?.key ?: it }) { i -> ChannelRow(vm, i, focused && inList, favourites) }
    Info(vm)
}

/** One channel; drawn again only when it takes or loses the highlight, or its own listing changes. */
@Composable
private fun ChannelRow(vm: NuvioCLiveViewModel, i: Int, listOn: Boolean, favourites: List<String>) {
    val ch = vm.rows.getOrNull(i) ?: return
    val here by remember(i) { derivedStateOf { i == vm.pos.row } }
    val on = listOn && here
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
        if (p != null) Column(Modifier.width(78.dp)) {
            LiveBar(nuvioCLiveDone(p, vm.now), Modifier.fillMaxWidth())
            Line(nuvioCLiveLeft(p.end, vm.now), live(11), NuvioTheme.colors.TextSecondary, Modifier.fillMaxWidth().padding(top = 4.dp), TextAlign.End)
        }
    }
}

/** Scrolls sideways while its row is highlighted and it does not fit; cut with an ellipsis otherwise. */
@Composable
internal fun LiveScroll(text: String, on: Boolean, style: androidx.compose.ui.text.TextStyle, color: Color, modifier: Modifier = Modifier) = Text(
    text, modifier.then(if (on) Modifier.basicMarquee(iterations = Int.MAX_VALUE, initialDelayMillis = 900, velocity = 32.dp) else Modifier),
    style = MaterialTheme.typography.bodyMedium.merge(style), color = color, maxLines = 1, softWrap = false, overflow = if (on) TextOverflow.Clip else TextOverflow.Ellipsis
)

@Composable
private fun Info(vm: NuvioCLiveViewModel) {
    val ch = rested { vm.rows.getOrNull(vm.pos.row) } ?: return // waits while a held key runs down the list
    val list = vm.programs[ch.key].orEmpty()
    val p = NuvioCLiveRules.at(list, vm.now)
    val art = vm.art?.takeIf { it.first == p?.title }?.second
    Column(Modifier.offset(x = 676.dp, y = 71.dp).width(244.dp)) {
        Box(Modifier.fillMaxWidth().height(137.dp).clip(RoundedCornerShape(6.dp)).background(NuvioTheme.colors.BackgroundCard), contentAlignment = Alignment.Center) {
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
    val floor by remember { derivedStateOf { vm.pos.from } }
    val inPanel by remember { derivedStateOf { vm.pos.zone == Zone.PANEL } }
    val away by remember { derivedStateOf { vm.pos.away } }
    val group by remember { derivedStateOf { vm.groups.getOrNull(vm.pos.group) } }
    // round 112: the groups slide in beside the guide, which moves over; nothing is covered
    val over = animateDpAsState(if (inPanel) GROUPS_W + 8.dp else 0.dp, tween(240, easing = FastOutSlowInEasing), label = "groups")
    val shown by remember { derivedStateOf { over.value > 0.dp } }
    if (shown) LiveGroups(vm, focused && inPanel, Modifier.offset { IntOffset((SIDE - 4.dp - (GROUPS_W + SIDE) + (GROUPS_W + SIDE) * (over.value / (GROUPS_W + 8.dp))).roundToPx(), 67.dp.roundToPx()) }.width(GROUPS_W).height(520.dp).clipToBounds(), if (away) 12 else 11)
    Box(Modifier.fillMaxSize().offset { IntOffset(over.value.roundToPx(), 0) }) {
        if (inPanel) Column(Modifier.offset(x = SIDE, y = 72.dp).width(640.dp)) {
            Line(group?.name.orEmpty(), live(22, FontWeight.SemiBold, 28), NuvioTheme.colors.TextPrimary)
            Line("${group?.count ?: 0} channels. Right goes back to the guide", live(13), NuvioTheme.colors.TextSecondary, Modifier.padding(top = 4.dp))
        } else Detail(vm)
        LiveScroll(group?.name.orEmpty(), false, live(13, FontWeight.Medium, 22), NuvioTheme.colors.TextPrimary, Modifier.offset(x = SIDE, y = 172.dp).width(NAMES))
        for (i in 0..5) Line(nuvioCLiveClock(floor + i * NuvioCLiveRules.HALF_HOUR), live(12, line = 22), NuvioTheme.colors.TextSecondary, Modifier.offset(x = TIMES + HALF * i, y = 172.dp))
        if (vm.rows.isEmpty() && vm.rowsReady) Text("Nothing in this group yet. Press Left for the others.", Modifier.offset(x = SIDE, y = 212.dp), style = MaterialTheme.typography.bodyMedium, color = NuvioTheme.colors.TextSecondary)
        Box(Modifier.offset(y = 196.dp).fillMaxWidth().height(391.dp).clipToBounds()) {
            LiveList({ vm.pos.row }, vm.rows.size, 41.dp, if (away) 9 else 8, Modifier.fillMaxSize(), id = { vm.rows.getOrNull(it)?.key ?: it }) { i -> GuideRow(vm, i, focused, floor) }
            if (vm.now >= floor && vm.now < floor + NuvioCLiveViewModel.SPAN && vm.rows.isNotEmpty())
                Box(Modifier.offset(x = TIMES + HALF * ((vm.now - floor).toFloat() / NuvioCLiveRules.HALF_HOUR)).width(1.dp).fillMaxSize().background(NuvioTheme.colors.Secondary.copy(alpha = 0.55f)))
        }
    }
}

@Composable
private fun GuideRow(vm: NuvioCLiveViewModel, i: Int, focused: Boolean, floor: Long) {
    val ch = vm.rows.getOrNull(i) ?: return
    val here by remember(i) { derivedStateOf { i == vm.pos.row && vm.pos.zone == Zone.LIST } }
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
    val (row, p) = rested(120L) { vm.rows.getOrNull(vm.pos.row) to vm.here() }
    val ch = row ?: return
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
        Box(Modifier.width(174.dp).height(98.dp).clip(RoundedCornerShape(6.dp)).background(NuvioTheme.colors.BackgroundCard), contentAlignment = Alignment.Center) {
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
            LivePill(n, on = i == vm.day || (i == 3 && vm.mine) || (i == 4 && hide), focused = focused && pos.zone == Zone.DAYS && pos.pill == i)
        }
    }
    if (onNow.isEmpty() && later.isEmpty()) {
        if (!vm.gamesReady) LoadingIndicator(Modifier.offset(x = 460.dp, y = 230.dp).size(34.dp))
        else Text(if (vm.gamesFailed) "The scores service is not answering. Trying again every half minute." else if (vm.mine) "None of your teams play. Turn off My teams to see every game." else "No games in your leagues that day. Choose more leagues in Settings, Live TV.", Modifier.offset(x = SIDE, y = 118.dp), style = MaterialTheme.typography.bodyMedium, color = NuvioTheme.colors.TextSecondary)
        return
    }
    if (onNow.isNotEmpty()) {
        Line("Live now", live(16, FontWeight.Medium), NuvioTheme.colors.TextPrimary, Modifier.offset(x = SIDE, y = 107.dp))
        LiveList({ vm.pos.live }, onNow.size, 223.dp, 4, Modifier.offset(x = SIDE - 4.dp, y = 131.dp).width(924.dp).height(161.dp).clipToBounds(), across = true, id = { onNow.getOrNull(it)?.id ?: it }) { i ->
            onNow.getOrNull(i)?.let { GameCard(vm, it, focused && pos.zone == Zone.LIVE && pos.live == i, hide) }
        }
    }
    val y = if (onNow.isEmpty()) 107.dp else 292.dp
    if (later.isEmpty()) return
    Line(if (vm.day == 0) if (later.any { it.state == "pre" }) "Later today" else "Finished today" else names[vm.day], live(16, FontWeight.Medium), NuvioTheme.colors.TextPrimary, Modifier.offset(x = SIDE, y = y))
    val rows = (later.size + 1) / 2
    val tall = 540.dp - y - 26.dp
    LiveList({ vm.pos.later / 2 }, rows, 67.dp, (tall / 67.dp).toInt(), Modifier.offset(x = SIDE - 4.dp, y = y + 24.dp).width(888.dp).height(tall).clipToBounds()) { r ->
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
        if (com.nuvio.tv.NuvioCFeatures.SPORTS_OK_132 && g.state == "pre" && !g.allDay) add(LiveOption(if (vm.hasBell(g.start, g.title)) "Remove reminder" else "Remind me") { vm.bell(g.start, g.title, channels.firstOrNull()?.key.orEmpty()) })
        if (g.live || g.state == "pre") channels.forEach { ch -> add(LiveOption(ch.name, ch.versions.joinToString(", ") { it.label.ifEmpty { "Standard" } } + " \u00B7 " + ch.group) { onPlay(ch, null) }) }
        channels.firstOrNull()?.let { if (g.live) add(LiveOption("Add to Multiview") { onMulti(it) }) }
        if (!com.nuvio.tv.NuvioCFeatures.SPORTS_OK_132 && g.state == "pre") add(LiveOption(if (vm.hasBell(g.start, g.title)) "Remove reminder" else "Remind me") { vm.bell(g.start, g.title, channels.firstOrNull()?.key.orEmpty()) })
        listOfNotNull(g.first, g.second).takeIf { g.away != null }?.forEach { t -> add(LiveOption(if (t.name in mine) "Stop following ${t.short}" else "Follow ${t.short}") { vm.follow(t.name) }) }
        if (g.state != "post") add(LiveOption(if (channels.isEmpty()) "Pick the channel" else "Wrong channel?", "The choice is remembered for ${g.home.short}", keepOpen = true) { onWrong() })
    }
    val time = if (g.allDay && !g.live) nuvioCLiveWhen133(g) else if (g.state == "pre") nuvioCLiveDay(g.start) + nuvioCLiveClock(g.start) else if (hide) NuvioCLiveSports.safeClock(g) else g.clock
    LiveMenu(g.title, "${g.league}, $time", options, onDismiss)
}
