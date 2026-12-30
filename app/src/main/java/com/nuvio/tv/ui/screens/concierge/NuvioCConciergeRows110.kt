@file:OptIn(androidx.tv.material3.ExperimentalTvMaterial3Api::class, androidx.compose.foundation.ExperimentalFoundationApi::class, androidx.compose.ui.ExperimentalComposeUiApi::class)

package com.nuvio.tv.ui.screens.concierge

// [fork] Nuvio C round 110: the rows of the Concierge page. No hero and no buttons: Down is the next row, Right is more, OK
// opens the title, Hold OK says why it was picked. Today's films and shows are wide cards as large as Home's, with the
// reason under each; the rows below are posters as large as Home's, and the focused one's name stands at the top.

import android.view.KeyEvent as AndroidKeyEvent
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.BringIntoViewSpec
import androidx.compose.foundation.gestures.LocalBringIntoViewSpec
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.nuvio.tv.LocalContentFocusRequester
import com.nuvio.tv.R
import com.nuvio.tv.core.nuvioc.NuvioCConciergeEngine.Fact
import com.nuvio.tv.data.nuvioc.NuvioCConciergeCard
import com.nuvio.tv.data.nuvioc.NuvioCConciergeLine
import com.nuvio.tv.domain.model.ContentType
import com.nuvio.tv.domain.model.MetaPreview
import com.nuvio.tv.domain.model.PosterShape
import com.nuvio.tv.ui.components.GridContentCard
import com.nuvio.tv.ui.components.LibraryMarker
import com.nuvio.tv.ui.components.LightweightBoxCard
import com.nuvio.tv.ui.components.LocalLibraryMembershipLookup
import com.nuvio.tv.ui.components.NuvioCCardSize
import com.nuvio.tv.ui.components.NuvioCGlideRow107
import com.nuvio.tv.ui.components.PosterCardDefaults
import com.nuvio.tv.ui.components.PosterCardStyle
import com.nuvio.tv.ui.components.nuvioCGlideExit107
import com.nuvio.tv.ui.components.nuvioCGlideItem107
import com.nuvio.tv.ui.components.nuvioCHomeMargin
import com.nuvio.tv.ui.components.nuvioCPageTitleSpacing107
import com.nuvio.tv.ui.components.nuvioCPosterGlow
import com.nuvio.tv.ui.screens.detail.requestFocusAfterFrames
import com.nuvio.tv.ui.screens.home.NUVIO_C_CONCIERGE_SHADE
import com.nuvio.tv.ui.screens.home.NuvioCConciergeName
import com.nuvio.tv.ui.screens.home.NuvioCHomeLook109
import com.nuvio.tv.ui.screens.home.nuvioCConciergeBorder
import com.nuvio.tv.ui.screens.home.nuvioCRoleName
import com.nuvio.tv.ui.screens.library.NuvioCFocusedTitle106
import com.nuvio.tv.ui.theme.NuvioTheme
import com.nuvio.tv.ui.util.nuvioCListGate
import com.nuvio.tv.ui.util.nuvioCRowEdge
import com.nuvio.tv.ui.util.nuvioCRowThrottle
import com.nuvio.tv.ui.util.rememberLongPressKeyTracker
import kotlin.math.abs

private val TITLE_TOP = 23.dp
private val TITLE_H = 36.dp
private val ROWS_TOP = 58.dp
private val LINE_TOP = 2.dp
private val LINE_TITLE = 24.dp
private val LINE_GAP = 8.dp
private val GAP = 12.dp

/** The sizes Home draws its cards in, for this profile's settings. */
private class Sizes(val wide: Dp, val poster: PosterCardStyle, val corner: Dp)

@Composable
internal fun NuvioCConciergeRows110(
    viewModel: NuvioCConciergeViewModel,
    lines: List<NuvioCConciergeLine>,
    onOpen: (NuvioCConciergeLine, NuvioCConciergeCard) -> Unit,
    onHold: (NuvioCConciergeCard) -> Unit
) {
    if (lines.isEmpty()) return
    val spot = viewModel.spot
    val sizes = remember {
        val look = NuvioCHomeLook109.look
        val corner = look.posterCardCornerRadiusDp.dp
        Sizes( // Home's own sums (ModernHomeContent)
            wide = NuvioCCardSize.modernLandscapeBase(look.posterCardWidthDp).dp * 1.24f * 1.34f,
            poster = PosterCardStyle(
                width = look.posterCardWidthDp.dp * 0.84f * 1.08f, height = look.posterCardHeightDp.dp * 0.84f * 1.08f, cornerRadius = corner,
                focusedBorderWidth = PosterCardDefaults.Style.focusedBorderWidth, focusedScale = com.nuvio.tv.ui.components.POSTER_GROW
            ),
            corner = corner
        )
    }
    val requesters = remember(lines) { lines.associate { l -> l.key to List(l.cards.size) { FocusRequester() } } }
    val latest by rememberUpdatedState(lines)
    val latestRequesters by rememberUpdatedState(requesters)
    val focused = remember { mutableStateOf<Pair<NuvioCConciergeLine, NuvioCConciergeCard>?>(null) }
    val content = LocalContentFocusRequester.current
    val placed = remember { booleanArrayOf(false) }

    /** The card to land on in a row: where you were in it, else its first. */
    fun card(line: String): FocusRequester? = latestRequesters[line]?.let { l -> l.getOrNull((spot.along[line] ?: 0).coerceIn(0, l.lastIndex)) }
    fun here(): String = spot.line?.takeIf { k -> latest.any { it.key == k } } ?: latest.first().key

    // Opening lands on the first card; back from a title, on that title; and when the focused one leaves the page (set aside,
    // rated, a new day), on the one that took its place.
    LaunchedEffect(lines) {
        val still = lines.any { l -> l.key == spot.line && l.cards.any { it.fact.key == spot.title } }
        if (placed[0] && still) return@LaunchedEffect
        val line = here()
        val row = lines.indexOfFirst { it.key == line }
        if (spot.column.layoutInfo.visibleItemsInfo.none { it.index == row }) runCatching { spot.column.scrollToItem(row) }
        placed[0] = true
        if (card(line)?.requestFocusAfterFrames() != true) content.requestFocusAfterFrames()
    }

    val official = LocalBringIntoViewSpec.current
    val density = LocalDensity.current
    val vertical = remember(official, density) {
        val top = with(density) { (LINE_TOP + LINE_TITLE + LINE_GAP).toPx() }
        pin(official, top) { spot.column }
    }
    val margin = nuvioCHomeMargin
    val horizontal = remember(official, density, margin) { pin(official, with(density) { margin.toPx() }) { null } }

    Box(Modifier.fillMaxSize()) {
        Heading(focused)
        CompositionLocalProvider(LocalBringIntoViewSpec provides vertical) {
            LazyColumn(
                state = spot.column,
                modifier = Modifier.fillMaxSize().padding(top = ROWS_TOP)
                    .nuvioCListGate()
                    .focusRequester(content)
                    .focusProperties { onEnter = { card(here())?.let { r -> runCatching { r.requestFocus() } } } },
                contentPadding = PaddingValues(bottom = 200.dp)
            ) {
                items(lines, key = { it.key }, contentType = { it.wide }) { line ->
                    Column(Modifier.fillMaxWidth().padding(top = LINE_TOP, bottom = 12.dp)) {
                        Box(Modifier.height(LINE_TITLE).padding(horizontal = margin), contentAlignment = Alignment.CenterStart) {
                            Text(line.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = NuvioTheme.colors.TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        Spacer(Modifier.height(LINE_GAP))
                        CompositionLocalProvider(LocalBringIntoViewSpec provides horizontal) {
                            NuvioCGlideRow107(margin) {
                                Cards(
                                    line, requesters.getValue(line.key), sizes, viewModel, remember(line.key) { spot.rows.getOrPut(line.key) { LazyListState() } }, margin,
                                    enter = { card(line.key)?.let { r -> runCatching { r.requestFocus() } } },
                                    onFocused = { i, c ->
                                        spot.line = line.key
                                        spot.title = c.fact.key
                                        spot.along[line.key] = i
                                        focused.value = line to c
                                    },
                                    onOpen = { onOpen(line, it) }, onHold = onHold
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/** Keeps the focused card at one place: [at] from the start of its list, less where the list ends. */
internal fun pin(base: BringIntoViewSpec, at: Float, list: () -> LazyListState?): BringIntoViewSpec {
    @Suppress("DEPRECATION", "OVERRIDE_DEPRECATION")
    return object : BringIntoViewSpec {
        override val scrollAnimationSpec = base.scrollAnimationSpec
        override fun calculateScrollDistance(offset: Float, size: Float, containerSize: Float): Float {
            val d = offset - at
            if (abs(d) < 1f || (d < 0f && list()?.canScrollBackward == false)) return 0f
            return d
        }
    }
}

/** The page's name over today's picks; over a row of posters, the focused title. In its own scope, so moving redraws this line only. */
@Composable
private fun Heading(focused: State<Pair<NuvioCConciergeLine, NuvioCConciergeCard>?>) {
    val (line, card) = focused.value ?: (null to null)
    Box(Modifier.fillMaxWidth().padding(start = nuvioCHomeMargin, end = nuvioCHomeMargin, top = TITLE_TOP).height(TITLE_H), contentAlignment = Alignment.CenterStart) {
        if (line == null || card == null || line.wide) Text(
            stringResource(R.string.nuvio_c_concierge), style = MaterialTheme.typography.headlineMedium, color = NuvioTheme.colors.TextPrimary, fontWeight = FontWeight.SemiBold,
            letterSpacing = nuvioCPageTitleSpacing107, maxLines = 1
        ) else NuvioCFocusedTitle106({
            card.fact.name to listOfNotNull(card.fact.year?.toString(), card.fact.genres.take(2).joinToString(", ").ifEmpty { null }).joinToString(" \u00B7 ")
        })
    }
}

@Composable
private fun Cards(
    line: NuvioCConciergeLine, requesters: List<FocusRequester>, sizes: Sizes, viewModel: NuvioCConciergeViewModel, state: LazyListState, margin: Dp,
    enter: () -> Unit, onFocused: (Int, NuvioCConciergeCard) -> Unit, onOpen: (NuvioCConciergeCard) -> Unit, onHold: (NuvioCConciergeCard) -> Unit
) {
    val watchedFilms by viewModel.watchedFilms.collectAsState()
    val watchedShows by viewModel.watchedShows.collectAsState()
    LazyRow(
        state = state,
        modifier = Modifier.nuvioCRowThrottle().nuvioCGlideExit107().fillMaxWidth().focusProperties { onEnter = { enter() } },
        contentPadding = PaddingValues(horizontal = margin),
        horizontalArrangement = Arrangement.spacedBy(GAP)
    ) {
        itemsIndexed(line.cards, key = { _, c -> c.fact.key }) { i, c ->
            val f = c.fact
            val watched = if (f.show) f.id in watchedShows else f.id in watchedFilms
            Box(Modifier.nuvioCGlideItem107().nuvioCRowEdge(i == 0)) {
                if (line.wide) WideCard(c, sizes, watched, requesters[i], { onFocused(i, c) }, { onOpen(c) }) { onHold(c) }
                else GridContentCard(
                    item = remember(f) { preview(f) }, posterCardStyle = sizes.poster, showLabel = false, isWatched = watched, focusRequester = requesters[i],
                    onFocused = { onFocused(i, c) }, onClick = { onOpen(c) }, onLongPress = { onHold(c) }
                )
            }
        }
    }
}

private fun preview(f: Fact) = MetaPreview(
    id = f.id, type = if (f.show) ContentType.SERIES else ContentType.MOVIE, name = f.name, poster = f.poster, posterShape = PosterShape.POSTER,
    background = f.backdrop, logo = f.logo, description = f.overview, releaseInfo = f.year?.toString(), imdbRating = null, genres = f.genres, imdbId = f.imdb
)

internal fun isOk(code: Int) = code == AndroidKeyEvent.KEYCODE_DPAD_CENTER || code == AndroidKeyEvent.KEYCODE_ENTER || code == AndroidKeyEvent.KEYCODE_NUMPAD_ENTER

/** One of today's picks: its picture and logo, then its job and the reason under it. */
@Composable
private fun WideCard(c: NuvioCConciergeCard, sizes: Sizes, watched: Boolean, requester: FocusRequester, onFocused: () -> Unit, onOpen: () -> Unit, onHold: () -> Unit) {
    val f = c.fact
    val context = LocalContext.current
    val density = LocalDensity.current
    val focused = remember { mutableStateOf(false) }
    val held = remember { booleanArrayOf(false) }
    val keys = rememberLongPressKeyTracker()
    val shape = remember(sizes.corner) { RoundedCornerShape(sizes.corner) }
    val high = sizes.wide / 1.77f
    Column(Modifier.width(sizes.wide)) {
        LightweightBoxCard(
            onClick = { if (held[0]) held[0] = false else onOpen() },
            shape = shape, containerColor = NuvioTheme.colors.BackgroundCard,
            modifier = Modifier.size(sizes.wide, high)
                .focusRequester(requester)
                .onFocusChanged { focused.value = it.isFocused; if (it.isFocused) onFocused() }
                .onPreviewKeyEvent { e ->
                    val n = e.nativeKeyEvent
                    // the dialog takes the key-up of the press that opened it, so a fresh press always starts clean
                    if (n.action == AndroidKeyEvent.ACTION_DOWN && n.repeatCount == 0) held[0] = false
                    if (n.action == AndroidKeyEvent.ACTION_DOWN && n.keyCode == AndroidKeyEvent.KEYCODE_MENU) { held[0] = true; onHold(); return@onPreviewKeyEvent true }
                    if (keys.handle(n, ::isOk) { held[0] = true; onHold() }) {
                        if (n.action == AndroidKeyEvent.ACTION_UP) held[0] = false
                        return@onPreviewKeyEvent true
                    }
                    if (n.action == AndroidKeyEvent.ACTION_UP && held[0] && (isOk(n.keyCode) || n.keyCode == AndroidKeyEvent.KEYCODE_MENU)) { held[0] = false; return@onPreviewKeyEvent true }
                    false
                },
            focusedBorder = nuvioCConciergeBorder(shape), focusedGlow = nuvioCPosterGlow()
        ) {
            val picture = remember(context, f.backdrop, f.poster) {
                with(density) {
                    ImageRequest.Builder(context).data((f.backdrop ?: f.poster)?.replace("/t/p/w1280/", "/t/p/w780/"))
                        .size(sizes.wide.roundToPx(), high.roundToPx()).crossfade(true).build()
                }
            }
            AsyncImage(model = picture, contentDescription = f.name, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
            Box(Modifier.fillMaxSize().background(NUVIO_C_CONCIERGE_SHADE))
            NuvioCConciergeName(f.name, f.logo, Modifier.align(Alignment.BottomStart).padding(start = 13.dp, end = 13.dp, bottom = 12.dp).fillMaxWidth(0.58f).height(44.dp), Alignment.BottomStart, 15.sp)
            val badge = Modifier.align(Alignment.TopEnd).padding(NuvioTheme.spacing.sm)
            if (watched) com.nuvio.tv.ui.components.WatchedMarker(modifier = badge)
            else if (LocalLibraryMembershipLookup.current.value.contains(f.id, f.type)) LibraryMarker(modifier = badge)
        }
        Spacer(Modifier.height(7.dp))
        Job(c, focused)
        Text(
            c.reason.orEmpty(), style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp, lineHeight = 15.sp), color = NuvioTheme.colors.TextSecondary,
            maxLines = 1, overflow = TextOverflow.Ellipsis
        )
    }
}

/** "Sure thing": in the accent on the focused card. */
@Composable
private fun Job(c: NuvioCConciergeCard, focused: State<Boolean>) {
    Text(
        c.role?.let(::nuvioCRoleName).orEmpty(), style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.5.sp, lineHeight = 16.sp, fontWeight = FontWeight.Medium),
        color = if (focused.value) NuvioTheme.colors.Secondary else NuvioTheme.colors.TextPrimary, maxLines = 1
    )
}
