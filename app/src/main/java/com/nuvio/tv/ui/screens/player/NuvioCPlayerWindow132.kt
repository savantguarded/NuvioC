package com.nuvio.tv.ui.screens.player

// [fork] Nuvio C round 132 PLAYER_WINDOWS_132: More, Info and Queue are drawn inside the player, like Sources and Episodes, instead
// of in Android windows of their own. Such a window made the TV put together a second full screen over the video.

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.view.KeyEvent
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.currentCompositionLocalContext
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import com.nuvio.tv.NuvioCFeatures
import kotlinx.coroutines.delay

/** What is open; PlayerScreen draws it on top of everything else with [Show]. */
internal object NuvioCPlayerWindows132 {
    val slots = mutableStateMapOf<String, @Composable () -> Unit>()
    val open: Boolean get() = slots.isNotEmpty()

    @Composable
    fun Show() { slots.keys.sorted().forEach { name -> key(name) { slots[name]?.invoke() } } }
}

/** [content] over the whole player until it leaves the composition. [isOpen] turns false before the focus goes back to the controls. */
@Composable
internal fun NuvioCPlayerWindow132(name: String, isOpen: () -> Boolean, onBack: () -> Unit, keyboard: Boolean = false, content: @Composable () -> Unit) {
    if (!NuvioCFeatures.PLAYER_WINDOWS_132) {
        Dialog(onDismissRequest = onBack, properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
            val window = (LocalView.current.parent as? DialogWindowProvider)?.window
            SideEffect { window?.setWindowAnimations(0); window?.setDimAmount(0f) }
            content()
        }
        return
    }
    val locals by rememberUpdatedState(currentCompositionLocalContext)
    val back by rememberUpdatedState(onBack)
    val still by rememberUpdatedState(isOpen)
    val body by rememberUpdatedState(content)
    DisposableEffect(name) {
        val mine: @Composable () -> Unit = { CompositionLocalProvider(locals) { Inside({ still() }, { back() }, keyboard) { body() } } }
        NuvioCPlayerWindows132.slots[name] = mine
        onDispose { if (NuvioCPlayerWindows132.slots[name] === mine) NuvioCPlayerWindows132.slots.remove(name) }
    }
}

@Composable
private fun Inside(isOpen: () -> Boolean, onBack: () -> Unit, keyboard: Boolean, content: @Composable () -> Unit) {
    val home = remember { FocusRequester() }
    var has by remember { mutableStateOf(false) }
    val activity = LocalContext.current.activity()
    BackHandler { onBack() }
    // the keyboard of Queue's Search never pushes the picture aside
    if (keyboard) DisposableEffect(activity) {
        val window = activity?.window
        val before = window?.attributes?.softInputMode
        window?.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_NOTHING)
        onDispose { if (before != null) window.setSoftInputMode(before) }
    }
    // a row that held the highlight can go; it comes back by itself instead of the next key landing on the controls
    LaunchedEffect(has) { if (!has) { delay(350); if (isOpen()) runCatching { home.requestFocus() } } }
    Box(
        Modifier.fillMaxSize()
            .onFocusChanged { has = it.hasFocus }
            .onKeyEvent { e -> e.nativeKeyEvent.keyCode in OWN_KEYS } // nothing here for it: it stays here all the same
            .focusRequester(home)
            .focusProperties { onExit = { if (isOpen()) cancelFocusChange() } }
            .focusGroup()
    ) { content() }
}

private val OWN_KEYS = setOf(KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER, KeyEvent.KEYCODE_NUMPAD_ENTER)

private tailrec fun Context.activity(): Activity? = when (this) { is Activity -> this; is ContextWrapper -> baseContext.activity(); else -> null }
