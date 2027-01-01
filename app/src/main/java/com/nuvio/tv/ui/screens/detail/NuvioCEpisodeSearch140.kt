package com.nuvio.tv.ui.screens.detail

import android.view.KeyEvent as AndroidKeyEvent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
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
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Icon
import androidx.tv.material3.Text
import com.nuvio.tv.R
import com.nuvio.tv.core.nuvioc.NuvioCRound113Rules
import com.nuvio.tv.core.nuvioc.NuvioCRound140Rules
import com.nuvio.tv.domain.model.Video
import com.nuvio.tv.ui.theme.NuvioTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

// [fork] Nuvio C round 140 EPISODE_SEARCH_140: finding an episode above the seasons. The field is a line of its own in the
// seasons' item, never inside the season row (that is what broke the first Find, round 43). While something is typed the
// season names give way to a count and the matches stand where the episodes were; the season itself is never changed.

@Stable
internal class NuvioCFind140(query: String = "", tabs: Int = 0) {
    var query by mutableStateOf(query)
    var editing by mutableStateOf(false)
    /** How tall the seasons are, so nothing under them moves when the count takes their place. */
    var tabsPx by mutableIntStateOf(tabs)
    var results by mutableStateOf<List<Video>>(emptyList())
    /** What [results] belong to. */
    var foundFor by mutableStateOf("")
    /** Another set of matches: their row starts afresh. */
    var stamp by mutableIntStateOf(0)
    private val some = derivedStateOf { this.query.isNotBlank() }
    val typed: Boolean get() = some.value
    val known: Boolean get() = foundFor == query

    val field = FocusRequester()
    val cards = mutableMapOf<String, FocusRequester>()
    /** The match focus was last on. */
    var at: String? = null
    var onField = false
    private var asked = false

    var toResults by mutableIntStateOf(0)
    var went = 0
    var toList by mutableIntStateOf(0)
    var opened by mutableIntStateOf(0)

    /** Down from Play passes over the field and lands on the seasons, as it always did. */
    fun mayFocus(lastKey: Int): Boolean = onField || asked || lastKey != AndroidKeyEvent.KEYCODE_DPAD_DOWN

    fun focusField(): Boolean {
        asked = true
        return try { runCatching { field.requestFocus() }.getOrDefault(false) } finally { asked = false }
    }

    /** The match you were on, else the first one. */
    fun focusResult(): Boolean = (listOfNotNull(at) + results.map { it.id }).any { id -> cards[id]?.let { r -> runCatching { r.requestFocus() }.getOrDefault(false) } == true }

    /** Back: the episodes as they were. */
    fun close() {
        focusField() // the match under focus is about to go
        editing = false
        query = ""; results = emptyList(); foundFor = ""; at = null
        toList++
    }

    companion object {
        val Saver = listSaver<NuvioCFind140, Any>(save = { listOf(it.query, it.tabsPx, it.at.orEmpty()) }, restore = { NuvioCFind140(it[0] as String, it[1] as Int).apply { at = (it[2] as String).ifEmpty { null } } })
    }
}

@Composable
internal fun rememberNuvioCFind140(id: String): NuvioCFind140 = rememberSaveable(id, saver = NuvioCFind140.Saver) { NuvioCFind140() }

/** The looking itself, where focus goes after it, and Back. [list]: the way into the episodes row; [covered]: something lies over the page. */
@Composable
internal fun NuvioCFindWork140(s: NuvioCFind140, videos: List<Video>, seasons: List<Int>, list: FocusRequester, covered: Boolean) {
    androidx.activity.compose.BackHandler(enabled = !covered && (s.typed || s.editing)) { if (s.typed) s.close() else s.focusField() }
    val all = remember(videos, seasons) {
        videos.mapIndexedNotNull { i, v -> val a = v.season; val b = v.episode; if (a == null || b == null || a !in seasons) null else NuvioCRound113Rules.Ep(i, a, b, v.title) }.distinctBy { it.season to it.episode }
    }
    val told = remember(all) { HashMap<Int, String?>() }
    LaunchedEffect(all, s.query) {
        val q = s.query
        if (q.isBlank()) { s.results = emptyList(); s.foundFor = q; return@LaunchedEffect }
        if (s.foundFor.isNotEmpty()) delay(90)
        val found = withContext(Dispatchers.Default) {
            NuvioCRound140Rules.find(all, q) { e ->
                synchronized(told) { told.getOrPut(e.index) { videos[e.index].overview?.takeIf { it.isNotBlank() }?.let { NuvioCRound113Rules.fold(e.name + " " + it) } } }
            }.map { videos[it.index] }.distinctBy { it.id }
        }
        if (found.map { it.id } != s.results.map { it.id }) s.stamp++
        s.results = found
        s.foundFor = q
    }
    // the keyboard's Search key: on to the first match
    LaunchedEffect(s.toResults, s.known) {
        if (s.toResults == s.went || !s.known) return@LaunchedEffect
        s.went = s.toResults
        if (s.results.isEmpty()) return@LaunchedEffect
        s.at = null
        repeat(20) { withFrameNanos { }; if (s.focusResult()) return@LaunchedEffect }
    }
    LaunchedEffect(s.toList) {
        if (s.toList == 0) return@LaunchedEffect
        repeat(2) { withFrameNanos { } }
        repeat(20) { withFrameNanos { }; if (runCatching { list.requestFocus() }.getOrDefault(false)) return@LaunchedEffect }
    }
    LaunchedEffect(s.opened) {
        if (s.opened == 0) return@LaunchedEffect
        repeat(30) { withFrameNanos { }; if (s.focusField()) { s.editing = true; return@LaunchedEffect } }
    }
}

private val DIM = Color(0xFFB4B4BC)

/** The field. [onUp]: to the page's top; [down]: the seasons. */
@Composable
internal fun NuvioCFindField140(s: NuvioCFind140, enabled: Boolean, lastKey: () -> Int, onUp: () -> Unit, down: FocusRequester) {
    val keyboard = LocalSoftwareKeyboardController.current
    val inner = remember { FocusRequester() }
    var on by remember { mutableStateOf(false) }
    var typing by remember { mutableStateOf(false) }
    LaunchedEffect(s.editing) { if (s.editing) { if (inner.requestFocusAfterFrames()) keyboard?.show() } else keyboard?.hide() }
    val shape = RoundedCornerShape(50)
    val lit = on || typing
    Row(
        Modifier.padding(start = com.nuvio.tv.ui.components.nuvioCDetailMargin, top = 18.dp).size(320.dp, 36.dp).clip(shape)
            .background(Color.White.copy(alpha = if (lit) 0.18f else 0.10f))
            .border(if (lit) NuvioTheme.focusRing.border(2.dp) else BorderStroke(1.dp, Color.White.copy(alpha = 0.12f)), shape)
            .focusRequester(s.field)
            .focusProperties {
                canFocus = enabled && s.mayFocus(lastKey())
                left = FocusRequester.Cancel
                right = FocusRequester.Cancel
            }
            .onFocusChanged { on = it.isFocused; s.onField = it.hasFocus }
            .onPreviewKeyEvent { e ->
                val n = e.nativeKeyEvent
                val up = n.keyCode == AndroidKeyEvent.KEYCODE_DPAD_UP
                if (!up && n.keyCode != AndroidKeyEvent.KEYCODE_DPAD_DOWN) return@onPreviewKeyEvent false
                if (n.action == AndroidKeyEvent.ACTION_DOWN) when {
                    up -> onUp()
                    !s.typed -> runCatching { down.requestFocus() }
                    s.results.isNotEmpty() -> s.focusResult()
                    typing -> s.focusField()
                }
                true
            }
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { s.editing = true }
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp)
    ) {
        Icon(Icons.Default.Search, contentDescription = null, tint = Color.White.copy(alpha = 0.85f), modifier = Modifier.size(16.dp))
        Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
            if (s.query.isEmpty()) Text(stringResource(R.string.nuvio_c_find140_hint), fontSize = 13.sp, color = DIM, maxLines = 1, overflow = TextOverflow.Ellipsis)
            var text by remember(s.editing) { mutableStateOf(TextFieldValue(s.query, TextRange(s.query.length))) }
            BasicTextField(
                value = if (text.text == s.query) text else TextFieldValue(s.query, TextRange(s.query.length)),
                onValueChange = { v -> if (v.text.length <= 60) { text = v; s.query = v.text } }, singleLine = true,
                textStyle = TextStyle(fontSize = 13.sp, color = Color.White), cursorBrush = SolidColor(Color.White),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { s.focusField(); if (s.typed) s.toResults++ }),
                modifier = Modifier.fillMaxWidth().focusRequester(inner)
                    .focusProperties { canFocus = s.editing; left = FocusRequester.Cancel; right = FocusRequester.Cancel }
                    .onFocusChanged { if (typing && !it.isFocused) s.editing = false; typing = it.isFocused }
            )
        }
    }
}

/** In the seasons' place, just as tall: how many were found. */
@Composable
internal fun NuvioCFindCount140(s: NuvioCFind140) {
    val n = s.results.size
    Box(
        Modifier.fillMaxWidth().height(with(LocalDensity.current) { s.tabsPx.toDp() }.takeIf { it > 0.dp } ?: 76.dp).padding(start = com.nuvio.tv.ui.components.nuvioCDetailMargin, bottom = 14.dp),
        contentAlignment = Alignment.BottomStart
    ) {
        if (s.foundFor.isNotEmpty()) Text(
            when (n) { 0 -> stringResource(R.string.nuvio_c_find140_nothing); 1 -> stringResource(R.string.nuvio_c_find140_one); else -> stringResource(R.string.nuvio_c_find140_many, n) },
            fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = Color.White, maxLines = 1
        )
    }
}

/** In the episodes' place: the matches ([row]), or one line in the same space. */
@Composable
internal fun NuvioCFindResults140(s: NuvioCFind140, rowPx: Int, row: @Composable () -> Unit) {
    if (s.results.isNotEmpty()) { androidx.compose.runtime.key(s.stamp) { row() }; return }
    Box(
        Modifier.fillMaxWidth().height(with(LocalDensity.current) { rowPx.toDp() }.takeIf { it > 0.dp } ?: 230.dp).padding(horizontal = com.nuvio.tv.ui.components.nuvioCDetailMargin, vertical = 18.dp),
        contentAlignment = Alignment.TopStart
    ) {
        if (s.foundFor.isNotEmpty()) Text(stringResource(R.string.nuvio_c_find140_none, s.foundFor.trim()), fontSize = 14.sp, color = DIM, maxLines = 2)
    }
}

/** The field and, under it, the seasons ([tabs]) or the count. */
@Composable
internal fun NuvioCFindHead140(s: NuvioCFind140, on: Boolean, field: @Composable () -> Unit, tabs: @Composable () -> Unit) {
    if (!on) { tabs(); return }
    Column {
        field()
        if (s.typed) NuvioCFindCount140(s) else Box(Modifier.onSizeChanged { s.tabsPx = it.height }) { tabs() }
    }
}

/** The season's own row is put away with its place in it while [matches] stand there, and comes back just as it was. */
@Composable
internal fun NuvioCFindBody140(s: NuvioCFind140, on: Boolean, matches: @Composable () -> Unit, episodes: @Composable () -> Unit) {
    if (!on) { episodes(); return }
    val kept = rememberSaveableStateHolder()
    if (s.typed) matches() else kept.SaveableStateProvider("episodes") { episodes() }
}
