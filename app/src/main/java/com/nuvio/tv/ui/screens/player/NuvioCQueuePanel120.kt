package com.nuvio.tv.ui.screens.player

// [fork] Nuvio C round 120 QUEUE_120: the queue's button and panel in the Modern controls. Posters only, four across, one row of
// tabs. Up next: OK picks a poster up, the arrows move it, OK drops it, holding OK takes it out. The other tabs: OK adds, OK
// again takes out. Back goes to the tabs, Back again closes. Its own window, built when it opens; a tab asks when it is
// opened, once per sitting (NuvioCQueueViewModel120), and the posters leave the memory with the panel.

import android.view.KeyEvent as AndroidKeyEvent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Search
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.tv.material3.Icon
import androidx.tv.material3.Text
import coil3.SingletonImageLoader
import coil3.compose.AsyncImage
import coil3.memory.MemoryCache
import coil3.request.ImageRequest
import com.nuvio.tv.NuvioCFeatures
import com.nuvio.tv.R
import com.nuvio.tv.core.nuvioc.NuvioCQueueItem
import com.nuvio.tv.core.nuvioc.NuvioCQueueRules
import com.nuvio.tv.data.nuvioc.NuvioCQueue
import com.nuvio.tv.ui.components.NuvioCMessage112
import com.nuvio.tv.ui.screens.detail.requestFocusAfterFrames
import com.nuvio.tv.ui.theme.NuvioTheme
import com.nuvio.tv.ui.util.rememberLongPressKeyTracker
import kotlinx.coroutines.delay

// ---- the Modern controls' measures (CONTROLS_LOWER_120); the sum is checked in NuvioCRound120Test ----

internal const val NUVIO_C_LABEL_SP_120 = 9
internal const val NUVIO_C_LABEL_LINE_120 = 12
internal const val NUVIO_C_LABEL_GAP_120 = 3
internal const val NUVIO_C_CONTROLS_FOOT_DP_120 = 16
/** Room under the Modern controls' row. */
internal val NUVIO_C_CONTROLS_FOOT get() = if (NuvioCFeatures.CONTROLS_LOWER_120) NUVIO_C_CONTROLS_FOOT_DP_120.dp else 24.dp

internal object NuvioCQueueOpen120 { var open by mutableStateOf(false) }

/** Stream info's plain page or the queue stands open. */
internal val nuvioCSideOpen120: Boolean get() = NuvioCSimpleInfo112.open || NuvioCQueueOpen120.open

/** What the button does; null where there is no queue (Live TV, files without a title, a Watch Party). */
@Composable
internal fun nuvioCQueueOpener120(viewModel: PlayerViewModel, party: Boolean): (() -> Unit)? {
    if (!NuvioCFeatures.QUEUE_120 || party) return null
    val known = remember(viewModel) { viewModel.controller.nuvioCTitleIds120().isNotEmpty() }
    return if (known) OPEN else null
}

private val OPEN: () -> Unit = { NuvioCQueueOpen120.open = true }

internal enum class NuvioCQueueTab120(val label: Int, val none: Int) {
    NEXT(R.string.nuvio_c_queue_up_next, R.string.nuvio_c_queue_empty),
    LIKE(R.string.nuvio_c_queue_like, R.string.nuvio_c_queue_none_like),
    COLLECTION(R.string.nuvio_c_queue_collection, R.string.nuvio_c_queue_none_collection),
    LIBRARY(R.string.nuvio_c_queue_library, R.string.nuvio_c_queue_none_library),
    SEARCH(R.string.nuvio_c_queue_search, R.string.nuvio_c_queue_none_search)
}

private val QUIET = Color.White.copy(alpha = 0.72f)
private val POSTER = RoundedCornerShape(6.dp)
private val PILL = RoundedCornerShape(50)
private const val NOW = "\u0000now"
private const val ACROSS = 4

private fun isOk(code: Int) = code == AndroidKeyEvent.KEYCODE_DPAD_CENTER || code == AndroidKeyEvent.KEYCODE_ENTER || code == AndroidKeyEvent.KEYCODE_NUMPAD_ENTER

@Composable
internal fun NuvioCQueuePanel120(viewModel: PlayerViewModel, hdrDim: Boolean, onClosed: () -> Unit) {
    DisposableEffect(Unit) { NuvioCQueueOpen120.open = false; onDispose { NuvioCQueueOpen120.open = false } }
    if (!NuvioCQueueOpen120.open) return
    val close = { NuvioCQueueOpen120.open = false; onClosed() }
    Dialog(onDismissRequest = close, properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        val window = (LocalView.current.parent as? DialogWindowProvider)?.window
        SideEffect { window?.setWindowAnimations(0); window?.setDimAmount(0f) }
        val shown = remember { MutableTransitionState(false).apply { targetState = true } }
        Box(Modifier.fillMaxSize()) {
            AnimatedVisibility(visibleState = shown, enter = NuvioCPanelMotion74.enter(false), modifier = Modifier.align(Alignment.TopEnd)) {
                Panel(viewModel, Modifier.padding(top = 85.dp, end = 31.dp).nuvioCHdrDim(hdrDim, isolated = true).width(380.dp).clip(NuvioCPanels69.SHAPE).background(NuvioCPanels69.FILL).padding(start = 14.dp, end = 14.dp, top = 13.dp, bottom = 9.dp), close)
            }
        }
    }
}

@Composable
private fun Panel(viewModel: PlayerViewModel, modifier: Modifier, onClose: () -> Unit) {
    val context = LocalContext.current
    val controller = viewModel.controller
    val vm: NuvioCQueueViewModel120 = hiltViewModel()
    val ids = remember { controller.nuvioCTitleIds120() }
    val turn by NuvioCQueue.turn.collectAsState()
    val saved = remember(turn) { NuvioCQueue.items(context, ids) }
    /** While a poster is up in the air: the line as it would be. */
    var lifted by remember { mutableStateOf<String?>(null) }
    var order by remember { mutableStateOf<List<NuvioCQueueItem>>(emptyList()) }
    val line = if (lifted != null) order else saved

    var tab by remember { mutableStateOf(NuvioCQueueTab120.NEXT) }
    var at by remember { mutableStateOf(NuvioCQueueTab120.NEXT) }
    var onTabs by remember { mutableStateOf(true) }
    var focused by remember { mutableStateOf<NuvioCQueueItem?>(null) }
    val tabs = remember { NuvioCQueueTab120.entries.map { FocusRequester() } }
    val posters = remember { HashMap<String, FocusRequester>() }
    val pictures = remember { HashSet<String>() }
    DisposableEffect(Unit) {
        onDispose { SingletonImageLoader.get(context).memoryCache?.let { cache -> pictures.forEach { cache.remove(MemoryCache.Key(it)) } } }
    }
    LaunchedEffect(Unit) { tabs[0].requestFocusAfterFrames() }
    LaunchedEffect(at) { if (at != tab) { delay(260); tab = at; focused = null } } // passing over a tab doesn't open it
    LaunchedEffect(tab) { vm.open(tab, controller, ids) { viewModel.nuvioCRelated120() } }

    fun drop() {
        if (lifted == null) return
        if (order != saved) NuvioCQueue.set(context, ids, order)
        lifted = null
    }

    val nowName = remember { controller.uiState.value.let { it.contentName ?: it.title } }
    val now = remember { NuvioCQueueItem(NOW, controller.contentType.orEmpty(), nowName, controller.uiState.value.releaseYear?.let(NuvioCQueueRules::year), controller.navigationArgs.poster) }
    val list: List<NuvioCQueueItem>? = when (tab) {
        NuvioCQueueTab120.NEXT -> if (line.isEmpty()) emptyList() else listOf(now) + line
        else -> vm.lists[tab]
    }

    Column(modifier.onPreviewKeyEvent { e ->
        val n = e.nativeKeyEvent
        if (n.keyCode != AndroidKeyEvent.KEYCODE_BACK) return@onPreviewKeyEvent false
        if (n.action == AndroidKeyEvent.ACTION_UP) {
            if (lifted != null) drop() else if (!onTabs) runCatching { tabs[tab.ordinal].requestFocus() } else onClose()
        }
        true
    }) {
        Text(stringResource(R.string.nuvio_c_queue), Modifier.padding(start = 4.dp), fontSize = 16.sp, lineHeight = 21.sp, fontWeight = FontWeight.SemiBold, color = Color.White, maxLines = 1)
        Row(
            Modifier.padding(top = 7.dp, start = 1.dp).focusProperties { onEnter = { tabs[tab.ordinal].requestFocus() } }.onFocusChanged { onTabs = it.hasFocus }.focusGroup(),
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            NuvioCQueueTab120.entries.forEach { t ->
                Tab(stringResource(t.label), t == tab, Modifier.focusRequester(tabs[t.ordinal]).onPreviewKeyEvent { e -> // Down before the tab has opened opens it first
                    val n = e.nativeKeyEvent
                    if (n.keyCode == AndroidKeyEvent.KEYCODE_DPAD_DOWN && at != tab) { if (n.action == AndroidKeyEvent.ACTION_DOWN) { tab = at; focused = null }; true } else false
                }, onFocus = { at = t; focused = null }) { at = t; tab = t }
            }
        }
        if (tab == NuvioCQueueTab120.SEARCH) SearchField120(vm.query, { vm.search(it) }, viewModel, Modifier.padding(top = 9.dp))
        val f = focused
        Row(Modifier.fillMaxWidth().padding(start = 3.dp, end = 3.dp, top = 9.dp).height(17.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            if (f != null) {
                Text(f.title, Modifier.weight(1f), fontSize = 12.5.sp, lineHeight = 17.sp, fontWeight = FontWeight.SemiBold, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                val hint = when {
                    f.id == NOW -> null
                    lifted != null -> R.string.nuvio_c_queue_hint_move
                    tab == NuvioCQueueTab120.NEXT -> R.string.nuvio_c_queue_hint_pick
                    NuvioCQueueRules.place(line, f.id) != null -> R.string.nuvio_c_queue_hint_out
                    else -> R.string.nuvio_c_queue_hint_add
                }
                if (hint != null) Text(stringResource(hint), fontSize = 10.sp, lineHeight = 14.sp, color = QUIET, maxLines = 1)
            }
        }
        if (list.isNullOrEmpty()) {
            val waiting = list == null
            Text(
                if (waiting || (tab == NuvioCQueueTab120.SEARCH && vm.query.trim().length < 2)) "" else stringResource(tab.none),
                Modifier.padding(start = 3.dp, top = 4.dp, bottom = 14.dp), fontSize = 12.sp, lineHeight = 17.sp, color = QUIET, maxLines = 2
            )
            return@Column
        }
        val grid = rememberLazyGridState()
        LaunchedEffect(tab, if (tab == NuvioCQueueTab120.SEARCH) list else null) { runCatching { grid.scrollToItem(0) } }
        LaunchedEffect(lifted, order) { // the poster in the air stays in sight, and keeps the focus
            val id = lifted ?: return@LaunchedEffect
            val i = order.indexOfFirst { it.id == id } + 1
            val seen = grid.layoutInfo.visibleItemsInfo.firstOrNull { it.index == i }
            if (seen == null || seen.offset.y < 0 || seen.offset.y + seen.size.height > grid.layoutInfo.viewportEndOffset) runCatching { grid.animateScrollToItem(i / ACROSS * ACROSS) }
            posters[id]?.requestFocusAfterFrames()
        }
        LazyVerticalGrid(
            GridCells.Fixed(ACROSS), Modifier.fillMaxWidth().padding(top = 5.dp).heightIn(max = 262.dp), state = grid,
            contentPadding = PaddingValues(3.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            itemsIndexed(list, key = { _, q -> q.id }) { _, item ->
                val up = lifted == item.id
                Poster(
                    item, place = if (item.id == NOW) null else NuvioCQueueRules.place(line, item.id), playing = item.id == NOW, up = up,
                    modifier = Modifier.animateItem().focusRequester(posters.getOrPut(item.id) { FocusRequester() }), pictures = pictures, onFocus = { focused = item },
                    onArrow = arrow@{ by ->
                        if (!up) return@arrow false
                        order = NuvioCQueueRules.moved(order, item.id, by)
                        true
                    },
                    onOk = {
                        if (item.id == NOW) Unit
                        else if (tab == NuvioCQueueTab120.NEXT) { if (up) drop() else { order = saved; lifted = item.id } }
                        else NuvioCQueueRules.toggled(saved, item)?.let { NuvioCQueue.set(context, ids, it) }
                            ?: NuvioCMessage112.makeText(context, context.getString(R.string.nuvio_c_queue_full, NuvioCQueueRules.MAX), android.widget.Toast.LENGTH_SHORT).show()
                    },
                    onHold = {
                        if (tab == NuvioCQueueTab120.NEXT && item.id != NOW) {
                            lifted = null
                            val i = saved.indexOfFirst { it.id == item.id }
                            val beside = saved.getOrNull(i + 1) ?: saved.getOrNull(i - 1)
                            // the focus first, so it never falls out of the panel with the poster
                            runCatching { (beside?.let { posters[it.id] } ?: tabs[0]).requestFocus() }
                            NuvioCQueue.set(context, ids, saved.filterNot { it.id == item.id })
                        }
                    }
                )
            }
        }
    }
}

@Composable
private fun Tab(text: String, on: Boolean, modifier: Modifier, onFocus: () -> Unit, onOk: () -> Unit) {
    var lit by remember { mutableStateOf(false) }
    Box(
        modifier.height(25.dp).clip(PILL).background(if (on) Color.White else Color.White.copy(alpha = 0.10f)).then(if (lit) Modifier.border(NuvioTheme.focusRing.border(2.dp), PILL) else Modifier)
            .onFocusChanged { lit = it.isFocused; if (it.isFocused) onFocus() }
            .clickable(remember { MutableInteractionSource() }, null, onClick = onOk).padding(horizontal = 10.5.dp),
        contentAlignment = Alignment.Center
    ) { Text(text, fontSize = 11.sp, lineHeight = 15.sp, fontWeight = FontWeight.Medium, color = if (on) Color(0xFF111215) else Color.White, maxLines = 1, softWrap = false) }
}

@Composable
private fun Poster(
    item: NuvioCQueueItem, place: Int?, playing: Boolean, up: Boolean, modifier: Modifier, pictures: MutableSet<String>,
    onFocus: () -> Unit, onArrow: (Int) -> Boolean, onOk: () -> Unit, onHold: () -> Unit
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    var lit by remember { mutableStateOf(false) }
    val keys = rememberLongPressKeyTracker()
    val lift = with(density) { 5.dp.toPx() }
    Box(
        modifier.fillMaxWidth().aspectRatio(2f / 3f).graphicsLayer { if (up) { translationY = -lift; scaleX = 1.03f; scaleY = 1.03f } }
            .clip(POSTER).background(Color.White.copy(alpha = 0.08f)).then(if (lit) Modifier.border(NuvioTheme.focusRing.border(2.dp), POSTER) else Modifier)
            .onFocusChanged { lit = it.isFocused; if (it.isFocused) onFocus() }
            .onPreviewKeyEvent { e ->
                val n = e.nativeKeyEvent
                val by = when (n.keyCode) {
                    AndroidKeyEvent.KEYCODE_DPAD_LEFT -> -1; AndroidKeyEvent.KEYCODE_DPAD_RIGHT -> 1
                    AndroidKeyEvent.KEYCODE_DPAD_UP -> -ACROSS; AndroidKeyEvent.KEYCODE_DPAD_DOWN -> ACROSS; else -> 0
                }
                if (by != 0) return@onPreviewKeyEvent up && (n.action != AndroidKeyEvent.ACTION_DOWN || onArrow(by))
                keys.handle(n, ::isOk, onHold)
            }
            .clickable(remember { MutableInteractionSource() }, null, onClick = onOk)
    ) {
        val address = remember(item.poster) { NuvioCQueueRules.small(item.poster) }
        if (address != null) {
            val key = "queue:$address"
            val picture = remember(address) {
                pictures += key
                with(density) { ImageRequest.Builder(context).data(address).size(82.dp.roundToPx(), 123.dp.roundToPx()).memoryCacheKey(key).build() }
            }
            AsyncImage(picture, item.name, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        } else Text(item.title, Modifier.align(Alignment.Center).padding(6.dp), fontSize = 10.sp, lineHeight = 13.sp, color = Color.White, maxLines = 5, overflow = TextOverflow.Ellipsis)
        if (playing) Text(
            stringResource(R.string.nuvio_c_queue_playing), Modifier.align(Alignment.BottomCenter).fillMaxWidth().background(Color.Black.copy(alpha = 0.78f)).padding(vertical = 3.dp),
            fontSize = 10.sp, lineHeight = 13.sp, fontWeight = FontWeight.SemiBold, color = NuvioTheme.focusRing.solidColor, textAlign = androidx.compose.ui.text.style.TextAlign.Center, maxLines = 1
        )
        if (place != null) Box(Modifier.align(Alignment.TopEnd).padding(5.dp).size(21.dp).background(NuvioTheme.focusRing.solidColor, CircleShape), contentAlignment = Alignment.Center) {
            Text(place.toString(), fontSize = 11.sp, lineHeight = 14.sp, fontWeight = FontWeight.Bold, color = Color(0xFF0B1016), maxLines = 1)
        }
    }
}

/** OK opens the keyboard; the list follows half a second after the last letter. The microphone where the TV has one. */
@Composable
private fun SearchField120(query: String, onQuery: (String) -> Unit, viewModel: PlayerViewModel, modifier: Modifier) {
    val keyboard = LocalSoftwareKeyboardController.current
    val inner = remember { FocusRequester() }
    val outer = remember { FocusRequester() }
    var editing by remember { mutableStateOf(false) }
    var typing by remember { mutableStateOf(false) }
    var on by remember { mutableStateOf(false) }
    LaunchedEffect(editing) { if (editing) { if (inner.requestFocusAfterFrames()) keyboard?.show() } else keyboard?.hide() }
    Row(modifier.fillMaxWidth().height(32.dp), horizontalArrangement = Arrangement.spacedBy(7.dp), verticalAlignment = Alignment.CenterVertically) {
        val lit = on || typing
        Row(
            Modifier.weight(1f).height(32.dp).clip(PILL).background(Color.White.copy(alpha = if (lit) 0.16f else 0.10f)).then(if (lit) Modifier.border(NuvioTheme.focusRing.border(2.dp), PILL) else Modifier)
                .focusRequester(outer).onFocusChanged { on = it.isFocused }
                .onPreviewKeyEvent { e ->
                    val n = e.nativeKeyEvent
                    // leaving the letters by Up or Down: back on the field first, so the next press moves on
                    if (typing && (n.keyCode == AndroidKeyEvent.KEYCODE_DPAD_DOWN || n.keyCode == AndroidKeyEvent.KEYCODE_DPAD_UP || n.keyCode == AndroidKeyEvent.KEYCODE_BACK)) {
                        if (n.action == AndroidKeyEvent.ACTION_DOWN) { editing = false; runCatching { outer.requestFocus() } }
                        true
                    } else false
                }
                .clickable(remember { MutableInteractionSource() }, null) { editing = true }.padding(horizontal = 13.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            Icon(Icons.Default.Search, null, Modifier.size(15.dp), tint = QUIET)
            Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                if (query.isEmpty()) Text(stringResource(R.string.nuvio_c_queue_type), fontSize = 12.5.sp, color = Color.White.copy(alpha = 0.55f), maxLines = 1)
                BasicTextField(
                    query, { onQuery(it.take(60)) }, singleLine = true, textStyle = TextStyle(fontSize = 12.5.sp, color = Color.White), cursorBrush = SolidColor(Color.White),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search), keyboardActions = KeyboardActions(onSearch = { editing = false; runCatching { outer.requestFocus() } }),
                    modifier = Modifier.fillMaxWidth().focusRequester(inner).focusProperties { canFocus = editing }.onFocusChanged { if (typing && !it.isFocused) editing = false; typing = it.isFocused }
                )
            }
        }
        val voice = rememberNuvioCVoice120(viewModel) { onQuery(it) }
        if (voice != null) {
            var mic by remember { mutableStateOf(false) }
            Box(
                Modifier.size(32.dp).clip(CircleShape).background(if (voice.listening) NuvioTheme.focusRing.solidColor else Color.White.copy(alpha = if (mic) 0.16f else 0.10f))
                    .then(if (mic) Modifier.border(NuvioTheme.focusRing.border(2.dp), CircleShape) else Modifier).onFocusChanged { mic = it.isFocused }
                    .clickable(remember { MutableInteractionSource() }, null) { voice.start() },
                contentAlignment = Alignment.Center
            ) { Icon(Icons.Default.Mic, stringResource(R.string.nuvio_c_queue_voice), Modifier.size(16.dp), tint = Color.White) }
        }
    }
}
