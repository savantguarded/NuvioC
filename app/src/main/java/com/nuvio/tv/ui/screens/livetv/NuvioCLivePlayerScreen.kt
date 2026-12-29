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
import androidx.compose.animation.core.animateDpAsState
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
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.media3.common.C
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import androidx.tv.material3.Button
import androidx.tv.material3.ButtonDefaults
import androidx.tv.material3.Icon
import com.nuvio.tv.core.nuvioc.live.LiveChannel
import com.nuvio.tv.core.nuvioc.live.NuvioCLiveNav
import com.nuvio.tv.core.player.FrameRateUtils
import com.nuvio.tv.data.nuvioc.live.NuvioCLivePrefs
import com.nuvio.tv.ui.components.LoadingIndicator
import com.nuvio.tv.ui.screens.detail.requestFocusAfterFrames
import com.nuvio.tv.ui.theme.NuvioTheme
import kotlinx.coroutines.delay

private val BUTTON_NAMES = listOf("Channels", "Guide", "Add to Multiview", "Versions", "Audio", "Subtitles", "Picture shape", "Sleep timer", "Favourite", "Stream info")
private val SHAPES = listOf("Original", "Fill the screen", "Zoom", "Stretch 4:3 to 16:9")

private const val AGAIN = "Try again"
private const val VERSIONS = "Other versions"
private const val CHANNELS = "Channels"
private fun failButtons(ch: LiveChannel?) = listOfNotNull(AGAIN, if ((ch?.versions?.size ?: 0) > 1) VERSIONS else null, CHANNELS)

private tailrec fun Context.activity(): Activity? = when (this) { is Activity -> this; is ContextWrapper -> baseContext.activity(); else -> null }

@Composable
fun NuvioCLivePlayerScreen(viewModel: NuvioCLivePlayerViewModel = hiltViewModel(), onClose: () -> Unit) {
    val vm = viewModel
    val context = LocalContext.current
    val holder = remember { FocusRequester() }
    val keys = remember { LiveKeys() }
    var menu by remember { mutableStateOf("") }
    var touched by remember { mutableStateOf(0) } // round 118: every key press, so Multiview's words come back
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

    // round 116: the buttons under an error; Left and Right move between them, Up and Down still change the channel
    var failAt by remember(vm.channel?.key) { mutableStateOf(0) }
    fun failed() = !vm.multi && engine?.state?.value?.let { it.fail != null && it.channel?.key == vm.channel?.key } == true
    fun ok() {
        if (vm.multi) {
            val p = vm.panes.getOrNull(vm.pane) ?: return
            when { p.channel == null -> menu = "pick"; p.engine?.state?.value?.fail != null -> p.engine.retry(); else -> vm.fullScreen(p.channel, returns = true) }
            return
        }
        when (vm.over) {
            NuvioCLiveOver.QUICK -> vm.quickPick()
            NuvioCLiveOver.CONTROLS -> when (vm.button) {
                0 -> vm.quickOpen(); 1 -> vm.toGuide(); 2 -> vm.addToMulti(); 3 -> menu = "versions"; 4 -> menu = "audio"; 5 -> menu = "text"; 6 -> menu = "shape"; 7 -> menu = "sleep"; NuvioCLivePlayerViewModel.INFO -> vm.info(); else -> { vm.favourite(); vm.controls(); vm.button(8) }
            }
            NuvioCLiveOver.INFO -> vm.infoBack()
            else -> if (failed()) when (failButtons(vm.channel).getOrNull(failAt)) { VERSIONS -> menu = "versions"; CHANNELS -> vm.quickOpen(); else -> engine?.retry() } else vm.controls()
        }
    }
    fun move(dx: Int, dy: Int, held: Boolean): Boolean {
        if (vm.multi) { if (!held) vm.movePane(dx, dy); return true }
        when (vm.over) {
            NuvioCLiveOver.CONTROLS -> if (dx != 0) vm.button(dx) else if (!held && dy < 0) vm.hideOver()
            NuvioCLiveOver.QUICK -> if (dy != 0) vm.quick(dy) else if (!held) { if (dx > 0) vm.quickRight() else vm.quickLeft() }
            else -> if (dy != 0) vm.zap(dy) else if (failed()) { failAt = (failAt + dx).coerceIn(0, failButtons(vm.channel).size - 1) } else if (!held) { if (dx < 0) vm.quickOpen() else vm.back() }
        }
        return true
    }

    BackHandler { if (!vm.backOut()) vm.close() }
    Box(
        Modifier.fillMaxSize().background(Color.Black).focusRequester(holder)
            .onKeyEvent { e ->
                if (vm.multi && e.nativeKeyEvent.action == KeyEvent.ACTION_DOWN) touched++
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
        if (vm.multi) Multi(vm, touched, menu.isNotEmpty()) else Full(vm, config.favourites, failAt)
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
            val n = vm.panes.size
            LiveMenu(
                "Multiview", (listOf("", "One picture", "Two pictures", "Three pictures", "Four pictures")[n.coerceIn(0, 4)]) + (p?.channel?.let { ". You are on ${it.name}" } ?: ".") + if (vm.maxPanes == 2 && n == 2) " Settings, Live TV can allow more." else "",
                listOfNotNull(
                    LiveOption(if (p?.channel == null) "Add a channel" else "Change channel", p?.channel?.name.orEmpty()) { menu = "pick" },
                    p?.channel?.let { LiveOption("Full screen") { vm.fullScreen(it, returns = true) } },
                    if (vm.pane != 0 && p?.channel != null && vm.layout != NuvioCLiveNav.Layout.SAME) LiveOption("Make this the big one") { vm.makeBig() } else null,
                    if (n < vm.maxPanes) LiveOption("Add another picture", "$n of ${vm.maxPanes}") { vm.addPane(); menu = "pick" } else null,
                    if (p?.channel != null || n > 2) LiveOption("Remove this picture") { vm.removePane() } else null,
                    LiveOption("Close Multiview", "Stops every picture") { vm.closeMulti() }
                ), close, width = 440.dp, head = { Layouts(vm) }
            )
        }
    }
}

@Composable
private fun ChannelPicker(vm: NuvioCLivePlayerViewModel, onDismiss: () -> Unit) = LivePicker("Add a channel", vm.repo, { ch -> vm.panes.none { it.channel?.key == ch.key } }, vm::put, onDismiss)

/** Round 112: small drawings of the layouts; OK on one changes the pictures behind at once. */
@Composable
private fun Layouts(vm: NuvioCLivePlayerViewModel) {
    val n = vm.panes.size
    Row(Modifier.fillMaxWidth().padding(bottom = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        NuvioCLiveNav.layouts(n).forEach { kind ->
            val on = vm.layout == kind
            Button(
                onClick = { vm.layout(kind) }, modifier = Modifier.weight(1f), shape = ButtonDefaults.shape(RoundedCornerShape(10.dp)), scale = ButtonDefaults.scale(focusedScale = 1f),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 4.dp, vertical = 9.dp),
                colors = ButtonDefaults.colors(containerColor = if (on) Color(0xFF2B2F36) else NuvioTheme.colors.BackgroundCard, contentColor = NuvioTheme.colors.TextPrimary)
            ) {
                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    val ink = androidx.tv.material3.LocalContentColor.current
                    val mark = NuvioTheme.colors.Secondary
                    val boxes = NuvioCLiveNav.layout(n, kind)
                    Box(Modifier.size(64.dp, 36.dp).drawBehind {
                        val k = size.width / 960f; val line = 1.2.dp.toPx(); val gap = 1.dp.toPx()
                        boxes.forEach { b ->
                            val at = Offset(b[0] * k + gap, b[1] * k + gap); val s = Size(b[2] * k - 2 * gap, b[3] * k - 2 * gap); val r = CornerRadius(2.dp.toPx())
                            drawRoundRect(ink.copy(alpha = 0.85f), at, s, r, style = Stroke(line))
                        }
                    })
                    androidx.tv.material3.Text(NuvioCLiveNav.name(kind, n), Modifier.padding(top = 6.dp), style = live(12, if (on) FontWeight.SemiBold else FontWeight.Normal), maxLines = 1, softWrap = false)
                    Box(Modifier.padding(top = 3.dp).size(14.dp, 2.dp).background(if (on) mark else Color.Transparent, CircleShape))
                }
            }
        }
    }
}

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
    DisposableEffect(view) { engine.onHold = { view.setKeepContentOnPlayerReset(it) }; onDispose { engine.onHold = null } } // round 129
    AndroidView(factory = { view }, modifier = modifier.focusProperties { canFocus = false }, update = {
        it.keepScreenOn = state.channel != null && state.fail == null
        it.resizeMode = when (shape) { 1, 3 -> AspectRatioFrameLayout.RESIZE_MODE_FILL; 2 -> AspectRatioFrameLayout.RESIZE_MODE_ZOOM; else -> AspectRatioFrameLayout.RESIZE_MODE_FIT }
        it.subtitleView?.setFractionalTextSize(if (tall) 0.05f else 0.06f)
    })
    DisposableEffect(view) { onDispose { view.keepScreenOn = false; view.player = null } }
}

@Composable
private fun BoxScope.Full(vm: NuvioCLivePlayerViewModel, favourites: List<String>, failAt: Int) {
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
    val holds = com.nuvio.tv.NuvioCFeatures.LIVE_HOLD_129
    if (moving || (state?.playing != true && state?.dropped != true && state?.fail == null)) Box(Modifier.fillMaxSize().background(Color(0xB8000000)))
    var slow by remember(ch.key, state?.playing, state?.dropped) { mutableStateOf(false) }
    LaunchedEffect(ch.key, state?.playing, state?.dropped, moving) { slow = false; if (state?.playing != true && !moving) { delay(if (state?.dropped == true) 1_500 else 2_500); slow = true } }
    when {
        moving -> Unit
        state?.fail != null -> Failed(ch, state, failAt)
        slow && holds && state?.dropped == true -> Unit // round 129: the last picture and a small line, below
        slow -> Column(Modifier.fillMaxSize().then(if (state?.dropped == true) Modifier.background(Color(0x8C000000)) else Modifier), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
            LoadingIndicator(Modifier.size(32.dp))
            Spacer(Modifier.height(13.dp))
            Line(if (state?.dropped == true) "Signal lost. Reconnecting to ${ch.name}" else "Waiting for ${ch.name}", live(16, FontWeight.Medium), Color.White)
        }
    }
    val broken = !moving && state?.fail != null // the error names the channel itself
    val wait = if (!holds || moving || broken) null else if (state?.dropped == true && slow) "Reconnecting to ${ch.name}" else if (state?.stalled == true) "Waiting for ${ch.name}" else null
    val talking = vm.over == NuvioCLiveOver.BANNER || vm.over == NuvioCLiveOver.CONTROLS
    if (wait != null) {
        Box(Modifier.fillMaxSize().background(Color(0x38000000)))
        if (vm.over != NuvioCLiveOver.QUICK && vm.over != NuvioCLiveOver.INFO) LiveWait129(wait, if (talking) Modifier.align(Alignment.Center) else Modifier.align(Alignment.BottomCenter).padding(bottom = 26.dp))
    }
    if (com.nuvio.tv.NuvioCFeatures.LIVE_CLOCK_129) AnimatedVisibility((vm.over == NuvioCLiveOver.BANNER && !broken) || vm.over == NuvioCLiveOver.CONTROLS, Modifier.align(Alignment.TopEnd), enter = fadeIn(tween(160)), exit = fadeOut(tween(220))) { LiveClock129(vm.sleepAt, Modifier) }
    val provider = remember(ch.pid) { NuvioCLivePrefs.providers.value.firstOrNull { it.id == ch.pid }?.name.orEmpty() }
    AnimatedVisibility(vm.over == NuvioCLiveOver.INFO && engine != null, Modifier.align(Alignment.BottomEnd), enter = fadeIn(tween(160)), exit = fadeOut(tween(160))) { if (engine != null) LiveInfo129(engine, provider, Modifier) }
    AnimatedVisibility((vm.over == NuvioCLiveOver.BANNER && !broken) || vm.over == NuvioCLiveOver.CONTROLS, Modifier.align(Alignment.BottomStart), enter = fadeIn(tween(160)), exit = fadeOut(tween(220))) { Banner(vm, ch, state, favourites) }
    if (com.nuvio.tv.NuvioCFeatures.LIVE_QUICK_131) QuickSlide131(vm, ready = state?.playing == true && !moving)
    else AnimatedVisibility(vm.over == NuvioCLiveOver.QUICK, enter = fadeIn(tween(160)), exit = fadeOut(tween(160))) { Quick(vm) }
}

/** Round 116: what happened, what it means, what you can do, and the details small underneath. */
@Composable
private fun Failed(ch: LiveChannel, state: NuvioCLiveState, at: Int) = Column(Modifier.fillMaxSize().background(Color.Black).padding(horizontal = 40.dp), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
    val fail = state.fail ?: return@Column
    ChannelTile(ch, 68.dp, 40.dp)
    Line("${ch.num} \u00B7 ${ch.name}", live(13), Color(0xFFA0A6AF), Modifier.padding(top = 8.dp))
    androidx.tv.material3.Text(fail.title, Modifier.padding(top = 11.dp), style = live(22, FontWeight.SemiBold, 28), color = Color.White, textAlign = TextAlign.Center, maxLines = 2)
    androidx.tv.material3.Text(fail.hint, Modifier.padding(top = 6.dp), style = live(14, line = 20), color = Color(0xFFC3C8D0), textAlign = TextAlign.Center, maxLines = 2)
    Row(Modifier.padding(top = 19.dp), horizontalArrangement = Arrangement.spacedBy(9.dp)) {
        failButtons(ch).forEachIndexed { i, name ->
            Box(Modifier.height(38.dp).clip(CircleShape).background(if (i == at) Color.White else Color(0xFF2B2F36)).padding(horizontal = 20.dp), contentAlignment = Alignment.Center) {
                Line(name, live(14, FontWeight.Medium), if (i == at) Color(0xFF111215) else Color.White)
            }
        }
    }
    val provider = remember(ch.pid) { NuvioCLivePrefs.providers.value.firstOrNull { it.id == ch.pid }?.name.orEmpty() }
    Line(com.nuvio.tv.core.nuvioc.live.NuvioCLiveRules.small(provider, state.code, state.tried), live(12), Color(0xFF8F96A1), Modifier.padding(top = 20.dp))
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
        Column(Modifier.align(Alignment.BottomStart).padding(start = 40.dp, end = 40.dp, bottom = 14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                ChannelTile(ch, 68.dp, 40.dp)
                Column(Modifier.weight(1f).padding(start = 12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                        Line(ch.num.toString(), live(13), Color(0xFFC3C8D0)); Line(if (p != null) ch.name else ch.group, live(13), Color(0xFFC3C8D0), Modifier.weight(1f, fill = false)) // round 116: without a guide the name is the title
                        val here = state?.takeIf { it.channel?.key == ch.key }
                        val label = here?.height?.takeIf { it > 0 }?.let { if (it > 1_300) "4K" else if (it > 900) "1080p" else if (it > 650) "720p" else "SD" } ?: here?.let { ch.versions.getOrNull(it.version)?.label }.orEmpty()
                        if (label.isNotEmpty()) LiveTag(label)
                    }
                    LiveScroll(p?.title ?: ch.name, true, live(22, FontWeight.SemiBold, 28), Color.White)
                }
            }
            if (p != null) Row(Modifier.padding(top = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                Line(nuvioCLiveClock(p.start), live(12), Color.White)
                LiveBar(nuvioCLiveDone(p, vm.now), Modifier.weight(1f).padding(horizontal = 11.dp), 4.dp)
                Line(nuvioCLiveClock(p.end), live(12), Color.White)
            } else Row(Modifier.padding(top = 10.dp).height(16.dp), verticalAlignment = Alignment.CenterVertically) { // round 116: no guide keeps the line and its place
                Box(Modifier.weight(1f).height(4.dp).background(Color(0x40FFFFFF), CircleShape))
                Spacer(Modifier.width(11.dp))
                LiveTag("LIVE", Color(0xFFD8343A), Color.White)
            }
            // round 112: one pill of buttons, the name of the one you are on right under it
            Row(Modifier.padding(top = 9.dp).height(62.dp), verticalAlignment = Alignment.Top) {
                Line(next?.let { "Next, ${nuvioCLiveClock(it.start)}: ${it.title}" } ?: if (p == null && ch.key in vm.programs) "No guide for this channel" else "", live(12, line = 38), Color(0xFFB9BFC8), Modifier.weight(1f).padding(end = 12.dp))
                if (vm.over == NuvioCLiveOver.CONTROLS) {
                    val fav = ch.key in favourites
                    val icons = listOf(NuvioCLiveIcons.list, NuvioCLiveIcons.grid, NuvioCLiveIcons.multi, NuvioCLiveIcons.versions, NuvioCLiveIcons.audio, NuvioCLiveIcons.captions, NuvioCLiveIcons.shape, NuvioCLiveIcons.sleep, if (fav) NuvioCLiveIcons.starOn else NuvioCLiveIcons.star, NuvioCLiveIcons.info).take(NuvioCLivePlayerViewModel.BUTTONS)
                    Column(Modifier.width(PITCH * icons.size)) {
                        Row(Modifier.clip(CircleShape).background(Color(0xDB26292E))) {
                            icons.forEachIndexed { i, icon ->
                                val on = vm.button == i
                                Box(Modifier.size(PITCH), contentAlignment = Alignment.Center) {
                                    Box(Modifier.size(PITCH).clip(CircleShape).background(if (on) Color.White else Color.Transparent), contentAlignment = Alignment.Center) {
                                        Icon(icon, BUTTON_NAMES[i], Modifier.size(18.dp), tint = if (on) Color.Black else if (i == 7 && vm.sleepAt > 0 || i == 8 && fav) NuvioTheme.colors.Secondary else Color.White)
                                    }
                                }
                            }
                        }
                        Line(if (vm.button == 8 && fav) "Remove favourite" else BUTTON_NAMES[vm.button], live(12, FontWeight.Medium, 16), Color.White, Modifier.fillMaxWidth().padding(top = 4.dp).under(PITCH * vm.button + PITCH / 2))
                    }
                }
            }
        }
    }
}

/** Round 116: each button is a circle as tall as the pill, so the focused one fills it from edge to edge. */
private val PITCH = 38.dp

/** Centres what it is on under [x], kept inside its own width. */
private fun Modifier.under(x: Dp): Modifier = layout { m, c ->
    val p = m.measure(c.copy(minWidth = 0))
    layout(c.maxWidth, p.height) { p.place((x.roundToPx() - p.width / 2).coerceIn(0, maxOf(0, c.maxWidth - p.width)), 0) }
}

/** A shade that thins out along a curve, so no edge or band shows where it ends. */
private val SHADE_112 = Array(21) { i -> val f = i / 20f; val e = f * f * f * (f * (f * 6f - 15f) + 10f); f to Color(0xFF06090E).copy(alpha = 0.96f * (1f - e)) }

/**
 * Round 131 LIVE_QUICK_131: the list is built once the channel has played for a moment, off screen and not drawn, so Left only has
 * to move a finished layer. It slides as it is: no see-through full-screen layer, which is what cost the frames over a video.
 */
@Composable
private fun QuickSlide131(vm: NuvioCLivePlayerViewModel, ready: Boolean) {
    val open = vm.over == NuvioCLiveOver.QUICK
    var warm by remember { mutableStateOf(false) }
    LaunchedEffect(ready, vm.channel?.key, open) { if (ready && !open) { delay(1_800); vm.quickWarm(); warm = true } }
    val out = androidx.compose.animation.core.animateFloatAsState(if (open) 0f else 1f, tween(if (open) 230 else 180, easing = androidx.compose.animation.core.FastOutSlowInEasing), label = "quick131")
    val moving by remember { derivedStateOf { out.value < 1f } }
    if (warm || open || moving) Box(Modifier.fillMaxSize().graphicsLayer { translationX = -out.value * 560.dp.toPx(); alpha = if (out.value >= 1f) 0f else 1f }) { Quick(vm) }
}

@Composable
private fun Quick(vm: NuvioCLivePlayerViewModel) {
    val over = animateDpAsState(if (vm.inGroups) 214.dp else 0.dp, tween(220), label = "groups")
    Box(Modifier.fillMaxSize()) {
        // round 131: the ground is drawn, not laid out again for every step as the groups come in
        if (com.nuvio.tv.NuvioCFeatures.LIVE_QUICK_131) Box(Modifier.fillMaxSize().drawWithCache {
            val shade = Brush.horizontalGradient(*SHADE_112, startX = 0f, endX = 240.dp.toPx())
            val tall = Size(240.dp.toPx(), size.height)
            onDrawBehind {
                val w = (300.dp + over.value).toPx()
                drawRect(Color(0xF506090E), size = Size(w, size.height))
                translate(left = w) { drawRect(shade, size = tall) }
            }
        }) else Row(Modifier.fillMaxSize()) {
            Box(Modifier.fillMaxHeight().layout { m, c -> val w = (300.dp + over.value).roundToPx(); val p = m.measure(c.copy(minWidth = w, maxWidth = w)); layout(w, p.height) { p.place(0, 0) } }.background(Color(0xF506090E)))
            Box(Modifier.fillMaxHeight().width(240.dp).background(Brush.horizontalGradient(*SHADE_112)))
        }
        val shown by remember { derivedStateOf { over.value > 1.dp } }
        if (shown) {
            Line("Groups", live(19, FontWeight.Medium), Color.White, Modifier.graphicsLayer { alpha = over.value / 214.dp }.offset(x = 34.dp, y = 24.dp))
            LiveList({ vm.group }, vm.groups.size, 41.dp, 11, Modifier.graphicsLayer { alpha = over.value / 214.dp }.offset(x = 22.dp, y = 59.dp).width(204.dp).height(481.dp).then(if (com.nuvio.tv.NuvioCFeatures.LIVE_GLIDE_132) Modifier else Modifier.clipToBounds()), id = { vm.groups.getOrNull(it)?.name ?: it },
                ring = if (com.nuvio.tv.NuvioCFeatures.LIVE_GLIDE_132) remember { LiveRing(10.dp) { if (vm.inGroups) LiveSpot(vm.group.toFloat(), 4.dp, 196.dp, 37.dp) else null } } else null, clip = com.nuvio.tv.NuvioCFeatures.LIVE_GLIDE_132) { i ->
                vm.groups.getOrNull(i)?.let { LiveGroupRow(it, i == vm.group, vm.inGroups, ringed = com.nuvio.tv.NuvioCFeatures.LIVE_GLIDE_132) }
            }
        }
        Box(Modifier.fillMaxSize().offset { IntOffset(over.value.roundToPx(), 0) }) {
            Line(vm.quickName.ifEmpty { "Channels" }, live(19, FontWeight.Medium), Color.White, Modifier.offset(x = 30.dp, y = 24.dp).width(290.dp))
            LiveList({ vm.quick }, vm.quickList.size, 49.dp, 9, Modifier.offset(x = 26.dp, y = 59.dp).width(300.dp).height(481.dp).then(if (com.nuvio.tv.NuvioCFeatures.LIVE_GLIDE_132) Modifier else Modifier.clipToBounds()), id = { vm.quickList.getOrNull(it)?.key ?: it },
                ring = if (com.nuvio.tv.NuvioCFeatures.LIVE_GLIDE_132) remember { LiveRing(6.dp) { if (!vm.inGroups && (vm.over == NuvioCLiveOver.QUICK || !com.nuvio.tv.NuvioCFeatures.LIVE_QUICK_131)) LiveSpot(vm.quick.toFloat(), 4.dp, 292.dp, 46.dp) else null } } else null, clip = com.nuvio.tv.NuvioCFeatures.LIVE_GLIDE_132) { i -> QuickRow(vm, i) }
        }
    }
}

@Composable
private fun QuickRow(vm: NuvioCLivePlayerViewModel, i: Int) {
    val ch = vm.quickList.getOrNull(i) ?: return
    val on by remember(i) { derivedStateOf { i == vm.quick && !vm.inGroups && (vm.over == NuvioCLiveOver.QUICK || !com.nuvio.tv.NuvioCFeatures.LIVE_QUICK_131) } }
    Row(
        Modifier.padding(horizontal = 4.dp).fillMaxWidth().height(46.dp).liveCard(on && !com.nuvio.tv.NuvioCFeatures.LIVE_GLIDE_132, 6.dp, when { on -> NuvioTheme.colors.FocusBackground; ch.key == vm.channel?.key -> Color(0xFF1B222D); else -> Color.Transparent }).padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        ChannelTile(ch, 48.dp, 29.dp)
        Column(Modifier.weight(1f).padding(start = 10.dp)) {
            Line("${ch.num} ${ch.name}" + if (!com.nuvio.tv.NuvioCFeatures.LIVE_WATCHING_125 && ch.key == vm.channel?.key) " \u00B7 watching" else "", live(11, line = 14), Color(0xFFA0A6AF))
            LiveScroll(vm.on(ch)?.title ?: "No guide", on, live(13, FontWeight.Medium, 17), Color.White)
        }
        // round 125: outside the text, so a long name is what gives way
        if (com.nuvio.tv.NuvioCFeatures.LIVE_WATCHING_125 && ch.key == vm.channel?.key) Icon(NuvioCLiveIcons.playing, "Watching", Modifier.padding(start = 8.dp).size(15.dp), tint = NuvioTheme.colors.Secondary)
    }
}

// ---- Multiview ----

private const val WORDS_MS_118 = 4_000L

@Composable
private fun BoxScope.Multi(vm: NuvioCLivePlayerViewModel, touched: Int, menuOpen: Boolean) {
    // round 118 MULTI_CLEAN_118: names, hint and focus ring step aside after a few seconds; any key brings them back
    val clean = com.nuvio.tv.NuvioCFeatures.MULTI_CLEAN_118
    var words by remember { mutableStateOf(true) }
    LaunchedEffect(touched, menuOpen, vm.panes.size, vm.layout) { words = true; if (clean && !menuOpen) { delay(WORDS_MS_118); words = false } }
    val n = vm.panes.size
    val kind = vm.layout
    val boxes = NuvioCLiveNav.layout(n, kind)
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
                        s.fail != null -> Note(ch, s.fail!!.title, "The others keep playing. OK to try again.")
                        s.dropped && com.nuvio.tv.NuvioCFeatures.LIVE_HOLD_129 -> LoadingIndicator(Modifier.size(24.dp)) // round 129: over the last picture
                        !s.playing -> Box(Modifier.fillMaxSize().background(Color(0xB8000000)), contentAlignment = Alignment.Center) { LoadingIndicator(Modifier.size(24.dp)) }
                    }
                    AnimatedVisibility(words && s.fail == null, Modifier.align(Alignment.BottomStart), enter = fadeIn(tween(160)), exit = fadeOut(tween(420))) { Row(
                        Modifier.fillMaxWidth().background(Brush.verticalGradient(listOf(Color.Transparent, Color(0xDB000000)))).padding(start = 12.dp, end = 12.dp, top = 22.dp, bottom = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ChannelTile(ch, 42.dp, 25.dp)
                        Line(vm.on(ch)?.title ?: ch.name, live(12, FontWeight.Medium), Color.White, Modifier.weight(1f).padding(horizontal = 8.dp))
                        if (i == vm.pane) Icon(NuvioCLiveIcons.audio, null, Modifier.size(17.dp), tint = Color.White)
                    } }
                }
                if (i == vm.pane) AnimatedVisibility(words || ch == null, enter = fadeIn(tween(160)), exit = fadeOut(tween(420))) { Box(Modifier.fillMaxSize().border(3.dp, NuvioTheme.focusRing.brush(), RoundedCornerShape(0.dp))) }
            }
        }
    }
    // the words stand in the black only, never on a picture
    val top = boxes.minOf { it[1] }; val bottom = 540 - boxes.maxOf { it[1] + it[3] }
    if (!clean && top >= 60) Line("Multiview", live(20, FontWeight.Medium), Color.White, Modifier.offset(x = 40.dp, y = ((top - 26) / 2).dp))
    AnimatedVisibility(words && bottom >= 40, Modifier.align(Alignment.BottomStart).padding(start = 40.dp, bottom = (maxOf(0, bottom - 17) / 2).dp), enter = fadeIn(tween(160)), exit = fadeOut(tween(420))) {
        Line("Sound follows the picture you are on. OK for full screen, hold OK for layouts and more.", live(13), Color(0xFFA0A6AF))
    }
}
