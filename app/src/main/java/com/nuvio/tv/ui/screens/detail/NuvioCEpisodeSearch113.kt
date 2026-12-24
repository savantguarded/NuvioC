package com.nuvio.tv.ui.screens.detail

import android.view.KeyEvent as AndroidKeyEvent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.Border
import androidx.tv.material3.Icon
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import coil3.compose.AsyncImage
import com.nuvio.tv.R
import com.nuvio.tv.core.nuvioc.NuvioCRound113Rules
import com.nuvio.tv.core.nuvioc.NuvioCRound113Rules.Way
import com.nuvio.tv.core.nuvioc.NuvioCRound113Rules.Zone
import com.nuvio.tv.domain.model.Video
import com.nuvio.tv.ui.components.nuvioCGlideCard108
import com.nuvio.tv.ui.components.nuvioCGlideExit107
import com.nuvio.tv.ui.components.nuvioCGlow119
import com.nuvio.tv.ui.theme.NuvioTheme
import com.nuvio.tv.ui.util.rememberLongPressKeyTracker

// [fork] Nuvio C round 113 EPISODE_SEARCH_113: finding an episode on the ratings graph page. A field at the top right; while
// something is typed the matches stand where the graph was, three to a row. It lives on its own full-screen layer and never
// touches the page's season row, which is what broke the first Find (round 43).

/** Where you are on the page, and the way between its parts. The rules themselves are [NuvioCRound113Rules]. */
@Stable
internal class NuvioCEpisodeSearch113 {
    var query by mutableStateOf("")
    var zone by mutableStateOf(Zone.GRAPH)
    var editing by mutableStateOf(false)
    /** The match you are on; the grid brings it on screen before it takes focus. */
    var at by mutableIntStateOf(0)
    var jump by mutableIntStateOf(0)
    var results by mutableStateOf<List<NuvioCRound113Rules.Ep>>(emptyList())
    /** Something was done here, so focus is no longer moved for you. */
    var used = false
    var graph = true
    var mine = false
    var toggle: (Boolean) -> Unit = {}
    var graphFocus: FocusRequester? = null
    val field = FocusRequester()
    val typed: Boolean get() = query.isNotBlank()

    fun step(way: Way, top: Boolean = false): Boolean {
        val to = NuvioCRound113Rules.step(zone, way, top, mine, results.isNotEmpty(), graph, typed)
        used = true
        if (to == zone) return false
        if (to == Zone.RESULTS) at = 0
        go(to)
        return true
    }

    fun go(to: Zone) {
        when (to) {
            Zone.GRAPH -> { zone = Zone.GRAPH; runCatching { graphFocus?.requestFocus() } }
            Zone.TOGGLE -> { runCatching { graphFocus?.requestFocus() }; zone = Zone.TOGGLE; toggle(true) }
            Zone.FIELD -> { zone = Zone.FIELD; runCatching { field.requestFocus() } }
            Zone.RESULTS -> { zone = Zone.RESULTS; jump++ }
        }
    }

    /** Back: true = it stayed on the page. */
    fun back(): Boolean {
        editing = false
        val to = NuvioCRound113Rules.back(zone, typed, graph) ?: return false
        query = ""
        results = emptyList()
        go(to)
        return true
    }
}

private fun way(code: Int): Way? = when (code) {
    AndroidKeyEvent.KEYCODE_DPAD_UP -> Way.UP
    AndroidKeyEvent.KEYCODE_DPAD_DOWN -> Way.DOWN
    AndroidKeyEvent.KEYCODE_DPAD_LEFT -> Way.LEFT
    AndroidKeyEvent.KEYCODE_DPAD_RIGHT -> Way.RIGHT
    else -> null
}

private val DIM = Color(0xFF9A9AA2)
private val PLATE = Color(0xFF17181C)

@Composable
internal fun NuvioCEpisodeSearchUi113(
    s: NuvioCEpisodeSearch113, videos: List<Video>, isWatched: (Pair<Int, Int>) -> Boolean, still: (Video) -> String?, onPlay: (Video) -> Unit, onHold: (Video) -> Unit
) {
    val all = remember(videos) {
        videos.mapIndexedNotNull { i, v -> val a = v.season; val b = v.episode; if (a == null || b == null) null else NuvioCRound113Rules.Ep(i, a, b, v.title) }.distinctBy { it.season to it.episode }
    }
    val found = remember(all, s.query) { NuvioCRound113Rules.find(all, s.query) }
    SideEffect { if (s.results != found) { s.results = found; s.at = 0 } }
    Box(Modifier.fillMaxSize()) {
        Field(s)
        if (s.typed) Matches(s, found, videos, isWatched, still, onPlay, onHold)
    }
}

@Composable
private fun Field(s: NuvioCEpisodeSearch113) {
    val keyboard = LocalSoftwareKeyboardController.current
    val inner = remember { FocusRequester() }
    var on by remember { mutableStateOf(false) }
    var typing by remember { mutableStateOf(false) }
    LaunchedEffect(s.editing) {
        if (s.editing) { if (inner.requestFocusAfterFrames()) keyboard?.show() } else keyboard?.hide()
    }
    val shape = RoundedCornerShape(50)
    val lit = on || typing
    Row(
        Modifier.offset(x = 526.dp, y = 24.dp).size(394.dp, 42.dp).clip(shape).background(if (lit) Color.White.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.08f))
            .border(if (lit) NuvioTheme.focusRing.border(2.dp) else androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)), shape)
            .focusRequester(s.field)
            .onFocusChanged { on = it.isFocused; if (it.isFocused) s.zone = Zone.FIELD }
            .onPreviewKeyEvent { e ->
                val n = e.nativeKeyEvent
                val w = way(n.keyCode) ?: return@onPreviewKeyEvent false
                if (typing && (w == Way.LEFT || w == Way.RIGHT)) return@onPreviewKeyEvent false // the text cursor
                if (n.action == AndroidKeyEvent.ACTION_DOWN) { val was = typing; if (was) s.editing = false; if (!s.step(w) && was) s.go(Zone.FIELD) }
                true
            }
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { s.used = true; s.editing = true }
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(Icons.Default.Search, contentDescription = null, tint = Color.White.copy(alpha = 0.85f), modifier = Modifier.size(18.dp))
        Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
            if (s.query.isEmpty()) Text(stringResource(R.string.nuvio_c_find113_hint), fontSize = 13.sp, color = DIM, maxLines = 1, overflow = TextOverflow.Ellipsis)
            BasicTextField(
                value = s.query, onValueChange = { s.query = it.take(60) }, singleLine = true,
                textStyle = TextStyle(fontSize = 14.sp, color = Color.White), cursorBrush = SolidColor(Color.White),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = {
                    s.editing = false
                    if (s.results.isNotEmpty()) { s.at = 0; s.go(Zone.RESULTS) } else s.go(Zone.FIELD)
                }),
                modifier = Modifier.fillMaxWidth().focusRequester(inner).focusProperties { canFocus = s.editing }
                    .onFocusChanged { if (typing && !it.isFocused) s.editing = false; typing = it.isFocused }
            )
        }
    }
}

@Composable
private fun Matches(
    s: NuvioCEpisodeSearch113, found: List<NuvioCRound113Rules.Ep>, videos: List<Video>, isWatched: (Pair<Int, Int>) -> Boolean, still: (Video) -> String?, onPlay: (Video) -> Unit, onHold: (Video) -> Unit
) {
    if (found.isEmpty()) {
        Text(stringResource(R.string.nuvio_c_find113_none, s.query.trim()), fontSize = 14.sp, color = DIM, maxLines = 1, modifier = Modifier.offset(x = 40.dp, y = 112.dp).width(880.dp))
        return
    }
    val grid = rememberLazyGridState()
    val requesters = remember(found) { List(found.size) { FocusRequester() } }
    LaunchedEffect(found) { runCatching { grid.scrollToItem(0) } }
    LaunchedEffect(s.jump) {
        if (s.jump == 0 || s.zone != Zone.RESULTS) return@LaunchedEffect
        val i = s.at.coerceIn(0, found.lastIndex)
        if (grid.layoutInfo.visibleItemsInfo.none { it.index == i }) runCatching { grid.scrollToItem(i / 3 * 3) }
        requesters[i].requestFocusAfterFrames()
    }
    com.nuvio.tv.ui.components.NuvioCGlideBlock119 { LazyVerticalGrid( // [fork] round 119
        columns = GridCells.Fixed(3), state = grid, modifier = Modifier.padding(top = 98.dp).fillMaxSize().nuvioCGlideExit107(),
        contentPadding = PaddingValues(start = 40.dp, end = 40.dp, top = 6.dp, bottom = 40.dp), horizontalArrangement = Arrangement.spacedBy(14.dp), verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        itemsIndexed(found, key = { _, e -> e.index }) { i, e ->
            val v = videos[e.index]
            Match(
                e, still(v), isWatched(e.season to e.episode),
                Modifier.focusRequester(requesters[i]).onFocusChanged { if (it.isFocused) { s.zone = Zone.RESULTS; s.at = i } }
                    .onPreviewKeyEvent { k ->
                        val n = k.nativeKeyEvent
                        if (n.keyCode != AndroidKeyEvent.KEYCODE_DPAD_UP || i >= 3) return@onPreviewKeyEvent false
                        if (n.action == AndroidKeyEvent.ACTION_DOWN) s.step(Way.UP, top = true)
                        true
                    },
                { onPlay(v) }, { onHold(v) }
            )
        }
    } }
}

@Composable
private fun Match(e: NuvioCRound113Rules.Ep, picture: String?, watched: Boolean, modifier: Modifier, onPlay: () -> Unit, onHold: () -> Unit) {
    val held = remember { booleanArrayOf(false) }
    val keys = rememberLongPressKeyTracker()
    val shape = RoundedCornerShape(10.dp)
    val travels = com.nuvio.tv.ui.components.nuvioCGlideCards108
    var on by remember { mutableStateOf(false) }
    Surface(
        onClick = { if (held[0]) held[0] = false else onPlay() },
        modifier = modifier.nuvioCGlideCard108(NuvioTheme.focusRing.border(2.dp), shape, glow = true).onFocusChanged { on = it.isFocused }.fillMaxWidth().height(76.dp).nuvioCGlow119(on && !travels, shape).onPreviewKeyEvent { k ->
            val n = k.nativeKeyEvent
            fun ok(c: Int) = c == AndroidKeyEvent.KEYCODE_DPAD_CENTER || c == AndroidKeyEvent.KEYCODE_ENTER || c == AndroidKeyEvent.KEYCODE_NUMPAD_ENTER
            if (n.action == AndroidKeyEvent.ACTION_DOWN && n.repeatCount == 0) held[0] = false
            if (keys.handle(n, ::ok) { held[0] = true; onHold() }) { if (n.action == AndroidKeyEvent.ACTION_UP) held[0] = false; return@onPreviewKeyEvent true }
            if (n.action == AndroidKeyEvent.ACTION_UP && held[0] && ok(n.keyCode)) { held[0] = false; return@onPreviewKeyEvent true }
            false
        },
        shape = ClickableSurfaceDefaults.shape(shape), scale = ClickableSurfaceDefaults.scale(focusedScale = 1f),
        colors = ClickableSurfaceDefaults.colors(containerColor = PLATE, focusedContainerColor = Color(0xFF26282E), contentColor = Color.White, focusedContentColor = Color.White),
        border = ClickableSurfaceDefaults.border(focusedBorder = if (travels) Border.None else Border(NuvioTheme.focusRing.border(2.dp), shape = shape))
    ) {
        Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(135.dp, 76.dp).background(Color(0xFF22242A))) {
                if (!picture.isNullOrBlank()) AsyncImage(model = picture, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
            }
            Column(Modifier.weight(1f).padding(horizontal = 12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                val code = if (e.season == 0) stringResource(R.string.episodes_specials) + " " + e.episode else "S${e.season} E${e.episode}"
                Text(if (watched) code + " \u00B7 " + stringResource(R.string.nuvio_c_find113_watched) else code, fontSize = 11.sp, color = DIM, fontWeight = FontWeight.Medium, maxLines = 1)
                Text(e.name.ifBlank { code }, fontSize = 13.sp, lineHeight = 17.sp, color = Color.White, fontWeight = FontWeight.Medium, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}
