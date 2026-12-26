package com.nuvio.tv.ui.screens.detail

// [fork] Nuvio C round 112 DETAIL_STILL_112: a details row that is still being loaded holds its place with plain cards of
// the right size, so nothing under it moves when it fills. It can take the highlight like the row it stands for; when the
// real cards come, the highlight goes to the first of them. A row that turns out empty closes only once it is off screen.

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.nuvio.tv.NuvioCFeatures
import com.nuvio.tv.ui.components.NuvioCWaitBox119
import com.nuvio.tv.ui.components.nuvioCFade122
import com.nuvio.tv.ui.components.nuvioCDetailMargin
import com.nuvio.tv.ui.theme.NuvioTheme
import kotlinx.coroutines.flow.first

/** How tall each kind of row was when it last had its cards (px). */
private val heights = HashMap<String, Int>()

/** True while row [key] should stand there without its cards: still loading, or empty but still on screen. */
@Composable
internal fun rememberNuvioCLateRow112(key: String, has: Boolean, expected: Boolean, listState: LazyListState): Boolean {
    if (!NuvioCFeatures.DETAIL_STILL_112) return false
    var kept by remember(key) { mutableStateOf(false) }
    LaunchedEffect(key, has, expected) {
        if (has) kept = false
        else if (expected) kept = true
        else if (kept) {
            snapshotFlow { listState.layoutInfo.visibleItemsInfo.none { it.key == key } }.first { it }
            kept = false
        }
    }
    return !has && (expected || kept)
}

/** The row's place: [content] once [ready], the plain cards until then. */
@Composable
internal fun NuvioCLateRow112(
    key: String,
    ready: Boolean,
    title: String,
    corner: Dp,
    placeRequester: FocusRequester,
    rowRequester: FocusRequester,
    content: @Composable () -> Unit
) {
    if (!NuvioCFeatures.DETAIL_STILL_112) { content(); return }
    var held by remember { mutableStateOf(false) }
    Box(Modifier.fillMaxWidth().then(if (ready) Modifier.onSizeChanged { heights[key] = it.height } else Modifier)) {
        // [fork] round 122 DETAILS_FADE_122: the cards come up over the plain ones they replace
        val fade = NuvioCFeatures.DETAILS_FADE_122
        val strength = com.nuvio.tv.ui.components.rememberNuvioCFade122(ready || !fade)
        val coming by remember(strength) { androidx.compose.runtime.derivedStateOf { strength.value < 1f } }
        if (ready && fade && coming) Box(Modifier.matchParentSize()) { PlainCards(key, title, corner, false) }
        if (ready) Box(if (coming) Modifier.fillMaxWidth().nuvioCFade122 { strength.value } else Modifier.fillMaxWidth()) { content() }
        if (!ready || held) Box(
            Modifier
                .then(if (ready) Modifier.size(1.dp) else Modifier.fillMaxWidth())
                .focusRequester(placeRequester)
                .onFocusChanged { held = it.isFocused }
                .focusable()
        ) { if (!ready) PlainCards(key, title, corner, held) }
    }
    if (ready && held) LaunchedEffect(Unit) {
        repeat(12) {
            withFrameNanos { }
            if (runCatching { rowRequester.requestFocus(FocusDirection.Enter) }.getOrDefault(false)) return@LaunchedEffect
        }
    }
}

@Composable
private fun PlainCards(key: String, title: String, corner: Dp, focused: Boolean) {
    val known = heights[key]?.let { with(LocalDensity.current) { it.toDp() } }
    val card = NuvioTheme.colors.BackgroundCard
    val shape = RoundedCornerShape(corner)
    Column(
        Modifier.fillMaxWidth().height(known ?: 278.dp).clipToBounds().padding(top = 20.dp, bottom = NuvioTheme.spacing.sm)
    ) {
        Text(
            text = title.ifBlank { " " }, style = nuvioCRowTitle123(), color = NuvioTheme.colors.TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(start = nuvioCDetailMargin, end = nuvioCDetailMargin, bottom = NuvioTheme.spacing.sm).nuvioCSameHeight123()
        )
        com.nuvio.tv.ui.components.NuvioCWaitGroup119 { LazyRow( // [fork] round 119 LATE_ROWS_119
            userScrollEnabled = false,
            contentPadding = PaddingValues(horizontal = nuvioCDetailMargin, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(NuvioTheme.spacing.md)
        ) {
            items(CARDS) { i ->
                Column {
                    if (NuvioCFeatures.LATE_ROWS_119) NuvioCWaitBox119(Modifier.width(260.dp).height(146.dp).then(if (focused && i == 0) Modifier.border(NuvioTheme.focusRing.border(NuvioTheme.spacing.xxs), shape) else Modifier), shape, card)
                    else Box(Modifier.width(260.dp).height(146.dp).background(card, shape).then(if (focused && i == 0) Modifier.border(NuvioTheme.focusRing.border(NuvioTheme.spacing.xxs), shape) else Modifier))
                    Box(Modifier.padding(top = 11.dp).width(150.dp).height(10.dp).background(card, RoundedCornerShape(5.dp)))
                }
            }
        } }
    }
}

private const val CARDS = 4
