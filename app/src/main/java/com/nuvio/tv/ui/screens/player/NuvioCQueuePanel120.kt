package com.nuvio.tv.ui.screens.player

// [fork] Nuvio C round 120 QUEUE_120, round 121: the queue's button and panel in the Modern controls. Rows in the
// frame and place of the other panels. Up next: OK picks a row up, Up and Down move it, Right and OK takes it out, OK drops
// it; holding OK takes it out at once. The other tabs: OK adds, OK again takes out; a show opens its episodes. Left and Right
// in a list go to the next tab (PANEL_TABS_122); Back closes, after a step out of a show. Its own window, built when it opens; a tab asks when it is opened, once per sitting
// (NuvioCQueueViewModel120), and the pictures leave the memory with the panel.

import android.view.KeyEvent as AndroidKeyEvent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SwapVert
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
import androidx.tv.material3.Card
import androidx.tv.material3.CardDefaults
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
import com.nuvio.tv.domain.model.Video
import com.nuvio.tv.ui.components.NuvioCMessage112
import com.nuvio.tv.ui.screens.detail.requestFocusAfterFrames
import com.nuvio.tv.ui.theme.NuvioTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

// ---- the Modern controls' measures (CONTROLS_LOWER_120); the sum is checked in NuvioCRound120Test ----

internal const val NUVIO_C_LABEL_SP_120 = 9
internal const val NUVIO_C_LABEL_LINE_120 = 12
internal const val NUVIO_C_LABEL_GAP_120 = 3
internal const val NUVIO_C_CONTROLS_FOOT_DP_120 = 16
/** Room under the Modern controls' row. */
internal val NUVIO_C_CONTROLS_FOOT get() = if (NuvioCFeatures.CONTROLS_LOWER_120) NUVIO_C_CONTROLS_FOOT_DP_120.dp else 24.dp

internal object NuvioCQueueOpen120 { var open by mutableStateOf(false) }

/** The queue stands open. */
internal val nuvioCSideOpen120: Boolean get() = NuvioCQueueOpen120.open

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
    EPISODES(R.string.cd_episodes, R.string.nuvio_c_queue_none_search), // round 121: on a show, in Collection's place
    COLLECTION(R.string.nuvio_c_queue_collection, R.string.nuvio_c_queue_none_collection),
    LIKE(R.string.nuvio_c_queue_like, R.string.nuvio_c_queue_none_like),
    LIBRARY(R.string.nuvio_c_queue_library, R.string.nuvio_c_queue_none_library),
    SEARCH(R.string.nuvio_c_queue_search, R.string.nuvio_c_queue_none_search)
}

private val QUIET = Color.White.copy(alpha = 0.72f)
private val PICTURE = RoundedCornerShape(6.dp)
private val PILL = RoundedCornerShape(50)
private val ROW_H = 58.dp
/** Room between the tabs and the first row. */
private val LIST_TOP get() = if (NuvioCFeatures.PANEL_TABS_122) 4.dp else 0.dp

private fun isOk(code: Int) = code == AndroidKeyEvent.KEYCODE_DPAD_CENTER || code == AndroidKeyEvent.KEYCODE_ENTER || code == AndroidKeyEvent.KEYCODE_NUMPAD_ENTER

/** What the player's Episodes panel needs to put a held episode in line. Null where there is no queue. */
internal class NuvioCEpisodeQueue121(private val context: android.content.Context, private val controller: PlayerRuntimeController) {
    private val ids get() = controller.nuvioCTitleIds120()
    private fun item(v: Video): NuvioCQueueItem? = controller.nuvioCOwnShow121()?.let { nuvioCEpisodeItem121(it, v) }
    fun offers(v: Video): Boolean = item(v) != null
    fun has(v: Video): Boolean = item(v)?.let { NuvioCQueueRules.place(NuvioCQueue.items(context, ids), it.key) } != null
    fun toggle(v: Video) {
        val item = item(v) ?: return
        val now = NuvioCQueue.items(context, ids)
        val then = NuvioCQueueRules.toggled(now, item)
        if (then != null) NuvioCQueue.set(context, ids, then)
        val said = if (then == null) context.getString(R.string.nuvio_c_queue_full, NuvioCQueueRules.MAX)
            else context.getString(if (then.size > now.size) R.string.nuvio_c_queue_added else R.string.nuvio_c_queue_taken_out, "S${item.season} E${item.episode}")
        NuvioCMessage112.makeText(context, said, android.widget.Toast.LENGTH_SHORT).show()
    }
}

@Composable
internal fun rememberNuvioCEpisodeQueue121(viewModel: PlayerViewModel): NuvioCEpisodeQueue121? {
    if (!NuvioCFeatures.QUEUE_120 || !NuvioCFeatures.QUEUE_EPISODE_121 || !NuvioCPanels70.on) return null
    val context = LocalContext.current
    val controller = viewModel.controller
    return remember(controller) { if (controller.party.state.value.party != null || controller.nuvioCTitleIds120().isEmpty()) null else NuvioCEpisodeQueue121(context, controller) }
}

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
            AnimatedVisibility(visibleState = shown, enter = NuvioCPanelMotion74.enter(false), modifier = Modifier.align(Alignment.BottomEnd)) {
                Panel(viewModel, Modifier.padding(bottom = NuvioCPanels69.real(NuvioCPanels70.BOTTOM - NuvioCPanels69.EDGE)).nuvioCHdrDim(hdrDim, isolated = true).nuvioCPanel70(NuvioCPanels69.WIDE), close)
            }
        }
    }
}

@Composable
private fun Panel(viewModel: PlayerViewModel, modifier: Modifier, onClose: () -> Unit) {
    val context = LocalContext.current
    val controller = viewModel.controller
    val vm: NuvioCQueueViewModel120 = hiltViewModel()
    val turn by NuvioCQueue.turn.collectAsState()
    val ids = remember(turn) { controller.nuvioCTitleIds120() } // round 128: its other ids may still arrive
    val saved = remember(turn) { NuvioCQueue.items(context, ids) }
    /** While a row is up in the air: the line as it would be. */
    var lifted by remember { mutableStateOf<String?>(null) }
    var order by remember { mutableStateOf<List<NuvioCQueueItem>>(emptyList()) }
    val line = if (lifted != null) order else saved

    val ownShow = remember { controller.nuvioCOwnShow121() }
    val shownTabs = remember { NuvioCQueueTab120.entries.filter { it != (if (ownShow != null) NuvioCQueueTab120.COLLECTION else NuvioCQueueTab120.EPISODES) } }
    var tab by remember { mutableStateOf(NuvioCQueueTab120.NEXT) }
    var at by remember { mutableStateOf(NuvioCQueueTab120.NEXT) }
    var onTabs by remember { mutableStateOf(true) }
    val tabs122 = NuvioCFeatures.PANEL_TABS_122
    /** The show whose episodes stand open in a list of titles. */
    var picked by remember { mutableStateOf<NuvioCQueueItem?>(null) }
    /** The focused row's cross is on, so OK takes it out. */
    var cross by remember { mutableStateOf(false) }
    /** A held OK that took a row out does nothing more until it is let go. */
    val letGo = remember { booleanArrayOf(false) }
    val tabs = remember { NuvioCQueueTab120.entries.map { FocusRequester() } }
    val rows = remember { HashMap<String, FocusRequester>() }
    val pictures = remember { HashSet<String>() }
    DisposableEffect(Unit) {
        onDispose { SingletonImageLoader.get(context).memoryCache?.let { cache -> pictures.forEach { cache.remove(MemoryCache.Key(it)) } } }
    }
    LaunchedEffect(Unit) { // round 122: on the first title in line, as Sources opens on a source; an empty line opens on its tab
        val row = saved.firstOrNull()?.takeIf { tabs122 }?.let { rows.getOrPut(it.key) { FocusRequester() } }
        if (row == null || !row.requestFocusAfterFrames(3)) tabs[0].requestFocusAfterFrames()
    }
    /** Left or Right in a list: the highlight goes to the next tab, which opens. */
    fun toTab(by: Int) {
        com.nuvio.tv.core.nuvioc.NuvioCRound122Rules.step(shownTabs.size, shownTabs.indexOf(tab), by)?.let { runCatching { tabs[shownTabs[it].ordinal].requestFocus() } }
    }
    LaunchedEffect(at) { if (at != tab) { delay(if (tabs122) com.nuvio.tv.core.nuvioc.NuvioCRound122Rules.TAB_WAIT_MS else 260L); picked = null; tab = at } } // passing over a tab doesn't open it
    LaunchedEffect(tab) { vm.open(tab, controller, ids) { viewModel.nuvioCRelated120() } }
    val show = picked ?: ownShow?.takeIf { tab == NuvioCQueueTab120.EPISODES }
    LaunchedEffect(show?.id) { show?.let { vm.openShow(it, controller) } }

    fun drop() {
        if (lifted == null) return
        if (order != saved) NuvioCQueue.set(context, ids, order)
        lifted = null
    }
    fun toggle(item: NuvioCQueueItem) {
        NuvioCQueueRules.toggled(saved, item)?.let { NuvioCQueue.set(context, ids, it) }
            ?: NuvioCMessage112.makeText(context, context.getString(R.string.nuvio_c_queue_full, NuvioCQueueRules.MAX), android.widget.Toast.LENGTH_SHORT).show()
    }
    fun takeOut(item: NuvioCQueueItem) {
        lifted = null; cross = false
        val i = saved.indexOfFirst { it.key == item.key }
        val beside = saved.getOrNull(i + 1) ?: saved.getOrNull(i - 1)
        // the focus first, so it never falls out of the panel with the row
        runCatching { (beside?.let { rows[it.key] } ?: tabs[0]).requestFocus() }
        NuvioCQueue.set(context, ids, saved.filterNot { it.key == item.key })
    }
    /** Back out of a show: the focus on its row again. */
    var returnTo by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(returnTo, picked) {
        val key = returnTo ?: return@LaunchedEffect
        if (picked != null) return@LaunchedEffect
        if (rows[key]?.requestFocusAfterFrames() != true) runCatching { tabs[tab.ordinal].requestFocus() }
        returnTo = null
    }

    Column(modifier.onPreviewKeyEvent { e ->
        val n = e.nativeKeyEvent
        if (letGo[0] && isOk(n.keyCode)) { if (n.action == AndroidKeyEvent.ACTION_UP) letGo[0] = false; return@onPreviewKeyEvent true }
        if (n.keyCode != AndroidKeyEvent.KEYCODE_BACK) return@onPreviewKeyEvent false
        if (n.action == AndroidKeyEvent.ACTION_UP) {
            if (lifted != null) drop()
            else if (picked != null) { returnTo = picked?.key; runCatching { tabs[tab.ordinal].requestFocus() }; picked = null }
            else if (!onTabs && !tabs122) runCatching { tabs[tab.ordinal].requestFocus() } else onClose()
        }
        true
    }) {
        Text(
            listOfNotNull(stringResource(R.string.nuvio_c_queue), picked?.name).joinToString(" \u00B7 ").uppercase(), Modifier.padding(start = 4.dp, top = 2.dp),
            style = nuvioCPanelHeadingStyle(), maxLines = 1, overflow = TextOverflow.Ellipsis
        )
        Row(
            Modifier.padding(top = 7.dp, start = if (tabs122) 4.dp else 0.dp).focusProperties { onEnter = { tabs[tab.ordinal].requestFocus() } }.onFocusChanged { onTabs = it.hasFocus }.focusGroup(),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            shownTabs.forEach { t ->
                Tab(stringResource(t.label), t == tab, Modifier.focusRequester(tabs[t.ordinal]).onPreviewKeyEvent { e -> // Down before the tab has opened opens it first
                    val n = e.nativeKeyEvent
                    if (n.keyCode == AndroidKeyEvent.KEYCODE_DPAD_DOWN && at != tab) { if (n.action == AndroidKeyEvent.ACTION_DOWN) { picked = null; tab = at }; true } else false
                }, onFocus = { at = t }) { at = t; if (tab != t) picked = null; tab = t }
            }
        }
        val state = remember(tab) { LazyListState() } // stays while a show's episodes stand in its place
        if (show != null) {
            Episodes121(vm.shows[show.id], line, controller, picked != null, rows, pictures, Modifier.weight(1f), onSide = { if (tabs122) toTab(it) }, onOk = { toggle(it) })
            return@Column
        }
        if (tab == NuvioCQueueTab120.SEARCH) SearchField120(vm.query, { vm.search(it) }, viewModel, Modifier.padding(top = 9.dp, start = 1.dp, end = 1.dp))
        val list: List<NuvioCQueueItem>? = if (tab == NuvioCQueueTab120.NEXT) line else vm.lists[tab]
        if (list == null) NuvioCQueueWaiting122(wide = false, row = ROW_H) // round 122: still asking
        if (list.isNullOrEmpty()) {
            if (list != null && !(tab == NuvioCQueueTab120.SEARCH && vm.query.trim().length < 2)) Said(stringResource(tab.none))
            return@Column
        }
        LaunchedEffect(tab, if (tab == NuvioCQueueTab120.SEARCH) list else null) { if (returnTo == null) runCatching { state.scrollToItem(0) } }
        LaunchedEffect(lifted, order) { // the row in the air stays in sight, and keeps the focus
            val key = lifted ?: return@LaunchedEffect
            val i = order.indexOfFirst { it.key == key }
            val seen = state.layoutInfo.visibleItemsInfo.firstOrNull { it.index == i }
            if (seen == null || seen.offset < 0 || seen.offset + seen.size > state.layoutInfo.viewportEndOffset) runCatching { state.animateScrollToItem((i - 1).coerceAtLeast(0)) }
            rows[key]?.requestFocusAfterFrames()
        }
        val next = tab == NuvioCQueueTab120.NEXT
        val follows = stringResource(R.string.nuvio_c_queue_next_unwatched)
        NuvioCPanelScroll70(state, ROW_H) {
            LazyColumn(
                Modifier.padding(top = LIST_TOP).fillMaxWidth().weight(1f).nuvioCListCap70(state, ROW_H), state,
                contentPadding = PaddingValues(vertical = NuvioCPanels70.LIST_PAD), verticalArrangement = Arrangement.spacedBy(NuvioCPanels70.GAP)
            ) {
                itemsIndexed(list, key = { _, q -> q.key }) { _, item ->
                    val up = lifted == item.key
                    var lit by remember { mutableStateOf(false) }
                    QueueRow(
                        title = item.name, detail = if (next && item.series && !item.single) follows else item.detail, picture = item.poster, wide = false, up = up, pictures = pictures,
                        modifier = Modifier.animateItem(), requester = rows.getOrPut(item.key) { FocusRequester() },
                        onFocus = { lit = it; if (it) cross = false },
                        onKey = key@{ code, down ->
                            when (code) {
                                AndroidKeyEvent.KEYCODE_DPAD_UP, AndroidKeyEvent.KEYCODE_DPAD_DOWN -> {
                                    if (!up) return@key false
                                    cross = false
                                    if (down) order = NuvioCQueueRules.moved(order, item.key, if (code == AndroidKeyEvent.KEYCODE_DPAD_UP) -1 else 1)
                                    true
                                }
                                AndroidKeyEvent.KEYCODE_DPAD_RIGHT -> if (tabs122) { if (down) { if (up) cross = true else toTab(1) }; true } else { if (next && !up && down) cross = true; next }
                                AndroidKeyEvent.KEYCODE_DPAD_LEFT -> if (tabs122) { if (down) { if (up) cross = false else toTab(-1) }; true } else { if (down) cross = false; next }
                                else -> false
                            }
                        },
                        onHold = { if (next) { letGo[0] = true; takeOut(item) } },
                        onOk = {
                            if (next) { if (cross) takeOut(item) else if (up) drop() else { cross = false; order = saved; lifted = item.key } }
                            else if (item.series) { runCatching { tabs[tab.ordinal].requestFocus() }; picked = item } // its episodes, in the same place
                            else toggle(item)
                        }
                    ) {
                        when {
                            up && tabs122 -> Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Default.SwapVert, null, Modifier.size(20.dp), tint = if (cross) QUIET else Color.White)
                                Cross(cross)
                            }
                            next && tabs122 -> if (lit) Icon(Icons.Default.SwapVert, null, Modifier.size(18.dp), tint = QUIET)
                            up -> Icon(Icons.Default.SwapVert, null, Modifier.size(20.dp), tint = Color.White)
                            next -> if (lit) Cross(cross)
                            else -> Mark(NuvioCQueueRules.place(line, item.key) ?: line.indexOfFirst { it.id == item.id }.takeIf { it >= 0 }?.plus(1), lit, opens = item.series)
                        }
                    }
                }
            }
        }
    }
}

/** A show's episodes: its seasons as small pills, then a row each. [picked]: opened from a list of titles, so "Next unwatched episode" stands first. */
@Composable
private fun Episodes121(
    show: NuvioCQueueShow121?, line: List<NuvioCQueueItem>, controller: PlayerRuntimeController, picked: Boolean,
    rows: HashMap<String, FocusRequester>, pictures: MutableSet<String>, modifier: Modifier, onSide: (Int) -> Unit, onOk: (NuvioCQueueItem) -> Unit
) {
    if (show == null) { NuvioCQueueWaiting122(wide = !picked, row = ROW_H); return } // still asking
    if (show.seasons.isEmpty()) { Said(stringResource(R.string.nuvio_c_queue_none_search)); return }
    var season by remember(show) { mutableStateOf(show.start) }
    var over by remember(show) { mutableStateOf(show.start) }
    LaunchedEffect(over) { if (over != season) { delay(if (NuvioCFeatures.PANEL_TABS_122) com.nuvio.tv.core.nuvioc.NuvioCRound122Rules.TAB_WAIT_MS else 200L); season = over } }
    val pills = remember(show) { show.seasons.associateWith { FocusRequester() } }
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    val at = rememberLazyListState((show.seasons.indexOf(show.start) - 1).coerceAtLeast(0))
    /** Left or Right in the list: the next season's tab; with one season, the panel's own tabs. */
    fun side(by: Int) {
        if (show.seasons.size <= 1) { onSide(by); return }
        val next = com.nuvio.tv.core.nuvioc.NuvioCRound122Rules.step(show.seasons.size, show.seasons.indexOf(season), by) ?: return
        scope.launch {
            if (at.layoutInfo.visibleItemsInfo.none { it.index == next }) runCatching { at.scrollToItem((next - 1).coerceAtLeast(0)) }
            pills.getValue(show.seasons[next]).requestFocusAfterFrames(1)
        }
    }
    if (show.seasons.size > 1) {
        LazyRow(
            Modifier.padding(top = 7.dp, start = if (NuvioCFeatures.PANEL_TABS_122) 4.dp else 0.dp).focusProperties { onEnter = { runCatching { pills[season]?.requestFocus() } } }.focusGroup(), at,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            items(show.seasons, key = { it }) { s ->
                Tab(if (s == 0) stringResource(R.string.episodes_specials) else stringResource(R.string.episodes_season, s), s == season, Modifier.focusRequester(pills.getValue(s)), quiet = true, onFocus = { over = s }) { over = s; season = s }
            }
        }
    }
    val whole = show.item.takeIf { picked }
    val list = remember(show, season, picked) { listOfNotNull(whole?.let { NuvioCQueueEpisode121(it, null, "") }) + show.episodes[season].orEmpty() }
    // the next one after what plays stands at the top
    val from = if (picked || season != controller.currentSeason) 0 else list.indexOfFirst { (it.item.episode ?: 0) > (controller.currentEpisode ?: 0) }.coerceAtLeast(0)
    val state = remember(show, season) { LazyListState(from) }
    LaunchedEffect(show, picked) { if (picked) list.firstOrNull()?.let { rows.getOrPut(it.item.key) { FocusRequester() }.requestFocusAfterFrames() } }
    val follows = stringResource(R.string.nuvio_c_queue_next_unwatched)
    NuvioCPanelScroll70(state, ROW_H) {
        LazyColumn(
            Modifier.padding(top = LIST_TOP).then(modifier).fillMaxWidth().nuvioCListCap70(state, ROW_H), state,
            contentPadding = PaddingValues(vertical = NuvioCPanels70.LIST_PAD), verticalArrangement = Arrangement.spacedBy(NuvioCPanels70.GAP)
        ) {
            items(list, key = { it.item.key }) { e ->
                var lit by remember { mutableStateOf(false) }
                val one = e.item.single
                QueueRow(
                    title = if (one) e.item.episodeName ?: "S${e.item.season} E${e.item.episode}" else follows, detail = if (one) e.detail else e.item.name, picture = if (one) e.still else e.item.poster, wide = one, up = false, pictures = pictures,
                    modifier = Modifier, requester = rows.getOrPut(e.item.key) { FocusRequester() }, onFocus = { lit = it },
                    onKey = { code, down ->
                        val by = when (code) { AndroidKeyEvent.KEYCODE_DPAD_LEFT -> -1; AndroidKeyEvent.KEYCODE_DPAD_RIGHT -> 1; else -> 0 }
                        if (by != 0 && down && NuvioCFeatures.PANEL_TABS_122) side(by)
                        by != 0
                    }, onHold = {}, onOk = { onOk(e.item) }
                ) { Mark(NuvioCQueueRules.place(line, e.item.key), lit, opens = false) }
            }
        }
    }
}

/** Takes the row out; [on]: OK would do it now. */
@Composable
private fun Cross(on: Boolean) = Box(Modifier.size(24.dp).background(if (on) NuvioTheme.colors.Secondary else Color.Transparent, CircleShape), contentAlignment = Alignment.Center) {
    Icon(Icons.Default.Close, stringResource(R.string.nuvio_c_queue_take_out), Modifier.size(16.dp), tint = if (on) NuvioTheme.colors.OnSecondary else QUIET)
}

@Composable
private fun Said(text: String) = Text(text, Modifier.padding(start = 4.dp, top = 14.dp), fontSize = 12.sp, lineHeight = 17.sp, color = QUIET, maxLines = 2)

/** The place in line, or on the focused row what OK does: a plus, or an arrow into the show. */
@Composable
private fun Mark(place: Int?, lit: Boolean, opens: Boolean) {
    if (place != null) Box(Modifier.size(22.dp).background(NuvioTheme.colors.Secondary, CircleShape), contentAlignment = Alignment.Center) {
        Text(place.toString(), fontSize = 11.5.sp, lineHeight = 14.sp, fontWeight = FontWeight.Bold, color = NuvioTheme.colors.OnSecondary, maxLines = 1)
    }
    if (opens || (place == null && lit)) Icon(if (opens) Icons.AutoMirrored.Filled.KeyboardArrowRight else Icons.Default.Add, null, Modifier.padding(start = 4.dp).size(18.dp), tint = if (lit) Color.White else QUIET)
}

@Composable
private fun Tab(text: String, on: Boolean, modifier: Modifier, quiet: Boolean = false, onFocus: () -> Unit, onOk: () -> Unit) {
    var lit by remember { mutableStateOf(false) }
    val ground = if (lit) NuvioTheme.colors.Secondary else if (!on) NuvioCPanels70.TILE else if (quiet) Color.White.copy(alpha = 0.24f) else Color.White
    Box(
        modifier.height(if (quiet) 22.dp else 25.dp).clip(PILL).background(ground)
            .onFocusChanged { lit = it.isFocused; if (it.isFocused) onFocus() }
            .clickable(remember { MutableInteractionSource() }, null, onClick = onOk).padding(horizontal = 10.dp),
        contentAlignment = Alignment.Center
    ) { Text(text, fontSize = if (quiet) 10.5.sp else 11.5.sp, lineHeight = 15.sp, fontWeight = if (on) FontWeight.SemiBold else FontWeight.Medium, color = if (lit) NuvioTheme.colors.OnSecondary else if (on && !quiet) Color.Black else Color.White, maxLines = 1, softWrap = false) }
}

/** The other panels' tile with a picture before the words: a poster of 32 x 48, or an episode's still of 85 x 48. */
@Composable
private fun QueueRow(
    title: String, detail: String, picture: String?, wide: Boolean, up: Boolean, pictures: MutableSet<String>, modifier: Modifier, requester: FocusRequester,
    onFocus: (Boolean) -> Unit, onKey: (Int, Boolean) -> Boolean, onHold: () -> Unit, onOk: () -> Unit, trailing: @Composable () -> Unit
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val width = if (wide) 85.dp else 32.dp
    var lit by remember { mutableStateOf(false) }
    Card(
        onClick = onOk, onLongClick = onHold,
        modifier = modifier.padding(horizontal = NuvioCPanels70.ROOM).fillMaxWidth().height(ROW_H).focusRequester(requester).onFocusChanged { lit = it.isFocused; onFocus(it.isFocused) }
            .onPreviewKeyEvent { e -> onKey(e.nativeKeyEvent.keyCode, e.nativeKeyEvent.action == AndroidKeyEvent.ACTION_DOWN) },
        colors = CardDefaults.colors(containerColor = NuvioCPanels70.TILE, focusedContainerColor = if (up) Color.White.copy(alpha = 0.28f) else NuvioCPanels70.focusFill),
        shape = CardDefaults.shape(NuvioCPanels70.TILE_SHAPE), border = CardDefaults.border(focusedBorder = NuvioCPanels70.focusBorder()),
        scale = CardDefaults.scale(focusedScale = NuvioCPanels70.GROW, pressedScale = NuvioCPanels70.GROW)
    ) {
        Row(Modifier.fillMaxSize().padding(start = 5.dp, end = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(width, 48.dp).clip(PICTURE).background(Color.White.copy(alpha = 0.08f))) {
                val address = remember(picture) { NuvioCQueueRules.small(picture) }
                if (address != null) {
                    val key = "queue:$address"
                    val request = remember(address) {
                        pictures += key
                        with(density) { ImageRequest.Builder(context).data(address).size(width.roundToPx(), 48.dp.roundToPx()).memoryCacheKey(key).build() }
                    }
                    AsyncImage(request, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                }
            }
            val slide = if (lit) Modifier.basicMarquee(iterations = Int.MAX_VALUE) else Modifier
            val over = if (lit) TextOverflow.Clip else TextOverflow.Ellipsis
            Column(Modifier.weight(1f).padding(start = 10.dp, end = 8.dp)) {
                Text(title, slide, fontSize = NuvioCPanels70.TITLE_SP, lineHeight = 17.sp, fontWeight = FontWeight.SemiBold, color = Color.White, maxLines = 1, overflow = over)
                if (detail.isNotEmpty()) Text(detail, slide, fontSize = 10.5.sp, lineHeight = 14.sp, color = Color.White.copy(alpha = if (lit) 0.8f else 0.66f), maxLines = 1, overflow = over)
            }
            trailing()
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
