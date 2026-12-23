@file:androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)

package com.nuvio.tv.ui.screens.livetv

// [fork] Nuvio C round 111 LIVE_TV_111: Live TV full screen and Multiview. Up and Down change the channel, Left lists the
// channels, Right goes back to the one before, OK shows the controls.

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.view.KeyEvent
import android.view.ViewGroup
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.media3.common.C
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import androidx.tv.material3.Icon
import com.nuvio.tv.core.nuvioc.live.LiveChannel
import com.nuvio.tv.core.nuvioc.live.NuvioCLiveNav
import com.nuvio.tv.core.player.FrameRateUtils
import com.nuvio.tv.data.nuvioc.live.NuvioCLivePrefs
import com.nuvio.tv.ui.components.LoadingIndicator
import com.nuvio.tv.ui.screens.detail.requestFocusAfterFrames
import com.nuvio.tv.ui.theme.NuvioTheme
import kotlinx.coroutines.delay

private val BUTTON_NAMES = listOf("Channels", "Guide", "Add to Multiview", "Versions", "Audio", "Subtitles", "Picture shape", "Sleep timer", "Favourite")
private val SHAPES = listOf("Original", "Fill the screen", "Zoom", "Stretch 4:3 to 16:9")

private tailrec fun Context.activity(): Activity? = when (this) { is Activity -> this; is ContextWrapper -> baseContext.activity(); else -> null }

@Composable
fun NuvioCLivePlayerScreen(viewModel: NuvioCLivePlayerViewModel = hiltViewModel(), onClose: () -> Unit) {
    val vm = viewModel
    val context = LocalContext.current
    val holder = remember { FocusRequester() }
    val keys = remember { LiveKeys() }
    var menu by remember { mutableStateOf("") }
    val config by NuvioCLivePrefs.config.collectAsState()
    LaunchedEffect(vm.closed) { if (vm.closed) onClose() }
    LaunchedEffect(Unit) { NuvioCLiveTime.h24 = android.text.format.DateFormat.is24HourFormat(context); holder.requestFocusAfterFrames() }
    LaunchedEffect(menu) { vm.hold(menu.isNotEmpty()) }
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { vm.stop() }
    LifecycleEventEffect(Lifecycle.Event.ON_START) { vm.start() }

    // the TV's refresh rate follows the channel's, once its frame rate is known
    val engine = vm.engine
    if (engine != null && config.matchRate) {
        val s by engine.state.collectAsState()
        LaunchedEffect(s.fps, s.playing) { if (s.playing && s.fps > 0f) context.activity()?.let { runCatching { FrameRateUtils.matchFrameRateAndWait(it, s.fps) } } }
    }
    DisposableEffect(Unit) { onDispose { if (NuvioCLivePrefs.config.value.matchRate) context.activity()?.let { runCatching { FrameRateUtils.restoreOriginalDisplayMode(it) } } } }

    fun ok() {
        if (vm.multi) {
            val p = vm.panes.getOrNull(vm.pane) ?: return
            when { p.channel == null -> menu = "pick"; p.engine?.state?.value?.fail != null -> p.engine.retry(); else -> vm.fullScreen(p.channel, returns = true) }
            return
        }
        when (vm.over) {
            NuvioCLiveOver.QUICK -> vm.list.getOrNull(vm.quick)?.let { if (it.key == vm.channel?.key) vm.hideOver() else vm.show(it) }
            NuvioCLiveOver.CONTROLS -> when (vm.button) {
                0 -> vm.quickOpen(); 1 -> vm.toGuide(); 2 -> vm.addToMulti(); 3 -> menu = "versions"; 4 -> menu = "audio"; 5 -> menu = "text"; 6 -> menu = "shape"; 7 -> menu = "sleep"; else -> { vm.favourite(); vm.controls(); vm.button(8) }
            }
            else -> if (engine?.state?.value?.fail != null) engine.retry() else vm.controls()
        }
    }
    fun move(dx: Int, dy: Int, held: Boolean): Boolean {
        if (vm.multi) { if (!held) vm.movePane(dx, dy); return true }
        when (vm.over) {
            NuvioCLiveOver.CONTROLS -> if (dx != 0) vm.button(dx) else if (!held && dy < 0) vm.hideOver()
            NuvioCLiveOver.QUICK -> if (dy != 0) vm.quick(dy) else if (dx > 0 && !held) vm.hideOver()
            else -> if (dy != 0) vm.zap(dy) else if (!held) { if (dx < 0) vm.quickOpen() else vm.back() }
        }
        return true
    }

    BackHandler { if (!vm.backOut()) vm.close() }
    Box(
        Modifier.fillMaxSize().background(Color.Black).focusRequester(holder)
            .onKeyEvent { e ->
                keys.on(e.nativeKeyEvent, ::move, ::ok, hold = { if (vm.multi) menu = "pane" else if (vm.over == NuvioCLiveOver.NONE || vm.over == NuvioCLiveOver.BANNER) menu = "versions" }) { code ->
                    when (code) {
                        KeyEvent.KEYCODE_CHANNEL_UP -> { if (!vm.multi) vm.zap(1); true }
                        KeyEvent.KEYCODE_CHANNEL_DOWN -> { if (!vm.multi) vm.zap(-1); true }
                        KeyEvent.KEYCODE_LAST_CHANNEL -> { if (!vm.multi) vm.back(); true }
                        KeyEvent.KEYCODE_GUIDE -> { if (!vm.multi) vm.toGuide(); true }
                        else -> false
                    }
                }
            }.focusable()
    ) {
        if (vm.multi) Multi(vm) else Full(vm, config.favourites)
        vm.message?.let { LiveMessage(it) }
    }

    val close = { menu = "" }
    val ch = vm.channel
    when (menu) {
        "versions" -> if (ch != null) {
            val at = engine?.state?.value?.version ?: 0
            LiveMenu(ch.name, "The same channel in different quality. If one drops, the next takes over.", ch.versions.mapIndexed { i, v -> LiveOption(v.label.ifEmpty { "Standard" }, if (i == at) "Playing now" else "", i == at) { if (i != at) vm.version(i) } }, close)
        } else close()
        "audio" -> LiveMenu("Audio", null, engine?.tracks(C.TRACK_TYPE_AUDIO).orEmpty().map { t -> LiveOption(t.label, t.detail, t.on) { engine?.pick(C.TRACK_TYPE_AUDIO, t) } } +
            LiveOption("Sound delay", "${engine?.soundDelayMs ?: 0} ms, kept for this channel") { menu = "delay" }, close)
        "delay" -> SoundDelay(engine?.soundDelayMs ?: 0, vm::delaySound, close)
        "text" -> {
            val tracks = engine?.tracks(C.TRACK_TYPE_TEXT).orEmpty()
            LiveMenu("Subtitles", if (tracks.isEmpty()) "This channel sends none." else null, listOf(LiveOption("Off", current = tracks.none { it.on }) { engine?.pick(C.TRACK_TYPE_TEXT, null) }) + tracks.map { t -> LiveOption(t.label, t.detail, t.on) { engine?.pick(C.TRACK_TYPE_TEXT, t) } }, close)
        }
        "shape" -> LiveMenu("Picture shape", "Kept for this channel.", SHAPES.mapIndexed { i, n -> LiveOption(n, current = i == vm.shape) { vm.shape(i) } }, close)
        "sleep" -> {
            val end = vm.on(ch)?.end
            LiveMenu("Sleep timer", if (vm.sleepAt > 0) "Stops at ${nuvioCLiveClock(vm.sleepAt)}" else null, listOfNotNull(
                LiveOption("Off", current = vm.sleepAt == 0L) { vm.sleep(0) },
                LiveOption("30 minutes") { vm.sleep(System.currentTimeMillis() + 30 * 60_000L) }, LiveOption("1 hour") { vm.sleep(System.currentTimeMillis() + 60 * 60_000L) },
                LiveOption("2 hours") { vm.sleep(System.currentTimeMillis() + 120 * 60_000L) },
                end?.let { LiveOption("When this programme ends", nuvioCLiveClock(it)) { vm.sleep(it) } }
            ), close)
        }
        "pick" -> ChannelPicker(vm, close)
        "pane" -> {
            val p = vm.panes.getOrNull(vm.pane)
            LiveMenu("Multiview", if (vm.maxPanes == 2 && vm.panes.size == 2) "This TV shows two at once. Settings, Live TV can allow more." else null, listOfNotNull(
                LiveOption(if (p?.channel == null) "Add a channel" else "Change channel") { menu = "pick" },
                p?.channel?.let { LiveOption("Full screen") { vm.fullScreen(it, returns = true) } },
                if (vm.panes.size < vm.maxPanes) LiveOption("Add another picture", "${vm.panes.size + 1} at once") { vm.addPane(); menu = "pick" } else null,
                if (vm.panes.size == 2) LiveOption(if (vm.big) "Side by side" else "One big, one small", "Layout") { vm.flipLayout() } else null,
                if (p?.channel != null || vm.panes.size > 2) LiveOption("Remove this picture") { vm.removePane() } else null
            ), close)
        }
    }
}

@Composable
private fun ChannelPicker(vm: NuvioCLivePlayerViewModel, onDismiss: () -> Unit) = LiveFinder("Add a channel", "Type a name, or pick below", "", { t ->
    val list = if (t.isBlank()) vm.suggestions() else vm.repo.search(t).first
    val now = System.currentTimeMillis()
    val on = vm.repo.programs(list, now, now + 60_000)
    list.map { ch -> LiveOption(ch.name, on[ch.key]?.firstOrNull()?.title.orEmpty()) { vm.put(ch) } }
}, "No channel with that name.", onDismiss)

@Composable
private fun SoundDelay(start: Int, set: (Int) -> Unit, onDismiss: () -> Unit) {
    var ms by remember { mutableStateOf(start) }
    fun step(by: Int) { ms = (ms + by).coerceIn(-1_000, 1_000); set(ms) }
    LiveMenu("Sound delay: $ms ms", "More makes the sound come later. Kept for this channel.", listOf(
        LiveOption("Later by 50 ms", keepOpen = true) { step(50) }, LiveOption("Earlier by 50 ms", keepOpen = true) { step(-50) }, LiveOption("Back to 0", keepOpen = true) { step(-ms) }, LiveOption("Done") {}
    ), onDismiss)
}

// ---- the picture ----

@Composable
private fun Picture(engine: NuvioCLiveEngine, shape: Int, modifier: Modifier, tall: Boolean = true) {
    val context = LocalContext.current
    val state by engine.state.collectAsState()
    val view = remember(engine) {
        PlayerView(context).apply {
            useController = false; isFocusable = false; isFocusableInTouchMode = false
            descendantFocusability = ViewGroup.FOCUS_BLOCK_DESCENDANTS
            setShowBuffering(PlayerView.SHOW_BUFFERING_NEVER)
            setShutterBackgroundColor(android.graphics.Color.BLACK)
            player = engine.player
        }
    }
    AndroidView(factory = { view }, modifier = modifier.focusProperties { canFocus = false }, update = {
        it.keepScreenOn = state.channel != null && state.fail == null
        it.resizeMode = when (shape) { 1, 3 -> AspectRatioFrameLayout.RESIZE_MODE_FILL; 2 -> AspectRatioFrameLayout.RESIZE_MODE_ZOOM; else -> AspectRatioFrameLayout.RESIZE_MODE_FIT }
        it.subtitleView?.setFractionalTextSize(if (tall) 0.05f else 0.06f)
    })
    DisposableEffect(view) { onDispose { view.keepScreenOn = false; view.player = null } }
}

@Composable
private fun BoxScope.Full(vm: NuvioCLivePlayerViewModel, favourites: List<String>) {
    val engine = vm.engine
    val ch = vm.channel ?: return
    val state = engine?.state?.collectAsState()?.value
    if (engine != null) {
        // "Fill" only stretches what is nearly the screen's shape; "Stretch 4:3" stretches anything
        val ratio = state?.ratio ?: 0f
        val shape = if (vm.shape == 1 && ratio in 0.1f..1.5f) 2 else vm.shape
        Picture(engine, shape, Modifier.fillMaxSize())
    }
    val moving = state?.channel?.key != ch.key
    if (moving || (state?.playing != true && state?.dropped != true && state?.fail == null)) Box(Modifier.fillMaxSize().background(Color(0xB8000000)))
    var slow by remember(ch.key, state?.playing, state?.dropped) { mutableStateOf(false) }
    LaunchedEffect(ch.key, state?.playing, state?.dropped, moving) { slow = false; if (state?.playing != true && !moving) { delay(if (state?.dropped == true) 1_500 else 2_500); slow = true } }
    when {
        moving -> Unit
        state?.fail != null -> Note(ch, state.fail.text, "OK to try again. Up and Down change the channel.")
        slow -> Column(Modifier.fillMaxSize().then(if (state?.dropped == true) Modifier.background(Color(0x8C000000)) else Modifier), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
            LoadingIndicator(Modifier.size(32.dp))
            Spacer(Modifier.height(13.dp))
            Line(if (state?.dropped == true) "Signal lost. Reconnecting to ${ch.name}" else "Waiting for ${ch.name}", live(16, FontWeight.Medium), Color.White)
        }
    }
    AnimatedVisibility(vm.over == NuvioCLiveOver.BANNER || vm.over == NuvioCLiveOver.CONTROLS, Modifier.align(Alignment.BottomStart), enter = fadeIn(tween(160)), exit = fadeOut(tween(220))) { Banner(vm, ch, state, favourites) }
    AnimatedVisibility(vm.over == NuvioCLiveOver.QUICK, enter = fadeIn(tween(160)), exit = fadeOut(tween(160))) { Quick(vm) }
}

@Composable
private fun Note(ch: LiveChannel, text: String, hint: String) = Column(Modifier.fillMaxSize().background(Color.Black).padding(horizontal = 24.dp), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
    ChannelTile(ch, 59.dp, 35.dp)
    Spacer(Modifier.height(12.dp))
    androidx.tv.material3.Text(text, style = live(15, FontWeight.Medium), color = Color.White, textAlign = TextAlign.Center, maxLines = 3)
    androidx.tv.material3.Text(hint, Modifier.padding(top = 5.dp), style = live(12), color = Color(0xFFA0A6AF), textAlign = TextAlign.Center, maxLines = 2)
}

@Composable
private fun Banner(vm: NuvioCLivePlayerViewModel, ch: LiveChannel, state: NuvioCLiveState?, favourites: List<String>) {
    val p = vm.on(ch); val next = vm.next(ch)
    Box(Modifier.fillMaxWidth().height(280.dp).background(Brush.verticalGradient(0f to Color.Transparent, 0.52f to Color(0xB8000000), 1f to Color(0xF0000000)))) {
        Column(Modifier.align(Alignment.BottomStart).padding(start = 40.dp, end = 40.dp, bottom = 30.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                ChannelTile(ch, 68.dp, 40.dp)
                Column(Modifier.weight(1f).padding(start = 12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                        Line(ch.num.toString(), live(13), Color(0xFFC3C8D0)); Line(ch.name, live(13), Color(0xFFC3C8D0), Modifier.weight(1f, fill = false))
                        val here = state?.takeIf { it.channel?.key == ch.key }
                        val label = here?.height?.takeIf { it > 0 }?.let { if (it > 1_300) "4K" else if (it > 900) "1080p" else if (it > 650) "720p" else "SD" } ?: here?.let { ch.versions.getOrNull(it.version)?.label }.orEmpty()
                        if (label.isNotEmpty()) LiveTag(label)
                    }
                    LiveScroll(p?.title ?: "No guide", true, live(22, FontWeight.SemiBold, 28), Color.White)
                }
            }
            if (p != null) Row(Modifier.padding(top = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                Line(nuvioCLiveClock(p.start), live(12), Color.White)
                LiveBar(nuvioCLiveDone(p, vm.now), Modifier.weight(1f).padding(horizontal = 11.dp), 4.dp)
                Line(nuvioCLiveClock(p.end), live(12), Color.White)
            }
            Row(Modifier.padding(top = 10.dp).height(40.dp), verticalAlignment = Alignment.CenterVertically) {
                Line(next?.let { "Next, ${nuvioCLiveClock(it.start)}: ${it.title}" }.orEmpty(), live(12), Color(0xFFB9BFC8), Modifier.weight(1f).padding(end = 12.dp))
                if (vm.over == NuvioCLiveOver.CONTROLS) {
                    val fav = ch.key in favourites
                    Line(if (vm.button == 8 && fav) "Remove favourite" else BUTTON_NAMES[vm.button], live(12, FontWeight.Medium), Color.White, Modifier.padding(end = 13.dp))
                    val icons = listOf(NuvioCLiveIcons.list, NuvioCLiveIcons.grid, NuvioCLiveIcons.multi, NuvioCLiveIcons.versions, NuvioCLiveIcons.audio, NuvioCLiveIcons.captions, NuvioCLiveIcons.shape, NuvioCLiveIcons.sleep, if (fav) NuvioCLiveIcons.starOn else NuvioCLiveIcons.star)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        icons.forEachIndexed { i, icon ->
                            val on = vm.button == i
                            Box(Modifier.size(38.dp).liveRing(on, 19.dp).clip(CircleShape).background(if (on) Color.White else Color(0xFF26292E)), contentAlignment = Alignment.Center) {
                                Icon(icon, BUTTON_NAMES[i], Modifier.size(18.dp), tint = if (on) Color.Black else if (i == 7 && vm.sleepAt > 0 || i == 8 && fav) NuvioTheme.colors.Secondary else Color.White)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Quick(vm: NuvioCLivePlayerViewModel) = Box(Modifier.fillMaxHeight().width(380.dp).background(Brush.horizontalGradient(0f to Color(0xF706090E), 0.84f to Color(0xF706090E), 1f to Color.Transparent))) {
    Line(vm.listName.ifEmpty { "Channels" }, live(19, FontWeight.Medium), Color.White, Modifier.offset(x = 30.dp, y = 24.dp).width(290.dp))
    LiveList(vm.quick, vm.list.size, 49.dp, 9, Modifier.offset(x = 26.dp, y = 59.dp).width(300.dp).height(481.dp).clipToBounds(), id = { vm.list.getOrNull(it)?.key ?: it }) { i ->
        val ch = vm.list.getOrNull(i) ?: return@LiveList
        val on = i == vm.quick
        Row(
            Modifier.padding(horizontal = 4.dp).fillMaxWidth().height(46.dp).liveCard(on, 6.dp, when { on -> NuvioTheme.colors.FocusBackground; ch.key == vm.channel?.key -> Color(0xFF1B222D); else -> Color.Transparent }).padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ChannelTile(ch, 48.dp, 29.dp)
            Column(Modifier.weight(1f).padding(start = 10.dp)) {
                Line("${ch.num} ${ch.name}", live(11, line = 14), Color(0xFFA0A6AF))
                LiveScroll(vm.on(ch)?.title ?: "No guide", on, live(13, FontWeight.Medium, 17), Color.White)
            }
        }
    }
}

// ---- Multiview ----

@Composable
private fun BoxScope.Multi(vm: NuvioCLivePlayerViewModel) {
    val n = vm.panes.size
    val boxes = NuvioCLiveNav.layout(n, vm.big)
    vm.panes.forEachIndexed { i, p ->
        val b = boxes.getOrNull(i) ?: return@forEachIndexed
        key(p.id) {
            Box(Modifier.offset(b[0].dp, b[1].dp).size(b[2].dp, b[3].dp).background(Color(0xFF0D121A)).clipToBounds(), contentAlignment = Alignment.Center) {
                val ch = p.channel
                if (ch == null || p.engine == null) Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Line("+", live(30), NuvioTheme.colors.Secondary); Line("Add a channel", live(14, FontWeight.Medium), Color.White)
                } else {
                    val s by p.engine.state.collectAsState()
                    Picture(p.engine, 0, Modifier.fillMaxSize(), tall = false)
                    when {
                        s.fail != null -> Note(ch, s.fail!!.text, "The others keep playing. OK to try again.")
                        !s.playing -> Box(Modifier.fillMaxSize().background(Color(0xB8000000)), contentAlignment = Alignment.Center) { LoadingIndicator(Modifier.size(24.dp)) }
                    }
                    if (s.fail == null) Row(
                        Modifier.align(Alignment.BottomStart).fillMaxWidth().background(Brush.verticalGradient(listOf(Color.Transparent, Color(0xDB000000)))).padding(start = 12.dp, end = 12.dp, top = 22.dp, bottom = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ChannelTile(ch, 42.dp, 25.dp)
                        Line(vm.on(ch)?.title ?: ch.name, live(12, FontWeight.Medium), Color.White, Modifier.weight(1f).padding(horizontal = 8.dp))
                        if (i == vm.pane) Icon(NuvioCLiveIcons.audio, null, Modifier.size(17.dp), tint = Color.White)
                    }
                }
                if (i == vm.pane) Box(Modifier.fillMaxSize().border(3.dp, NuvioTheme.focusRing.brush(), RoundedCornerShape(0.dp)))
            }
        }
    }
    if (n < 4) {
        val top = if (n == 2) (if (vm.big) 26.dp else 46.dp) else 35.dp
        Line("Multiview", live(20, FontWeight.Medium), Color.White, Modifier.offset(x = 40.dp, y = top))
        Line("Sound follows the picture you are on. OK for full screen, hold OK for options.", live(13), Color(0xFFA0A6AF), Modifier.align(Alignment.BottomStart).padding(start = 40.dp, bottom = if (n == 2 && !vm.big) 50.dp else 32.dp))
    }
}
