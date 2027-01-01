@file:OptIn(androidx.tv.material3.ExperimentalTvMaterial3Api::class, androidx.compose.foundation.ExperimentalFoundationApi::class, androidx.compose.ui.ExperimentalComposeUiApi::class)

package com.nuvio.tv.ui.screens.concierge

// [fork] Nuvio C round 112 CONCIERGE_FRONT_112: the Concierge page. At the top one pick and four ways in (each leads to its
// row; Back returns to it), below them landscape rows with the name under each card, films and shows mixed. The focused
// name slides when it is too long. OK opens a title, Hold OK says why it was picked.

import android.view.KeyEvent as AndroidKeyEvent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.gestures.BringIntoViewSpec
import androidx.compose.foundation.gestures.LocalBringIntoViewSpec
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.layout.widthIn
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import coil3.request.transformations
import com.nuvio.tv.LocalContentFocusRequester
import com.nuvio.tv.core.nuvioc.NuvioCConciergeEngine.Fact
import com.nuvio.tv.core.nuvioc.NuvioCConciergeWords112
import com.nuvio.tv.core.nuvioc.NuvioCRound120Rules
import com.nuvio.tv.data.nuvioc.NuvioCConciergeCard
import com.nuvio.tv.data.nuvioc.NuvioCConciergeDoor
import com.nuvio.tv.data.nuvioc.NuvioCConciergeFront
import com.nuvio.tv.data.nuvioc.NuvioCConciergeLine
import com.nuvio.tv.ui.components.FocusMarqueeText
import com.nuvio.tv.ui.components.LibraryMarker
import com.nuvio.tv.ui.components.LightweightBoxCard
import com.nuvio.tv.ui.components.LocalLibraryMembershipLookup
import com.nuvio.tv.ui.components.NuvioCCardSize
import com.nuvio.tv.ui.components.NuvioCGlideRow107
import com.nuvio.tv.ui.components.NuvioCLogoSize
import com.nuvio.tv.ui.components.NuvioCWaitBox119
import com.nuvio.tv.ui.components.nuvioCGlideItem107
import com.nuvio.tv.ui.components.nuvioCHomeMargin
import com.nuvio.tv.ui.components.nuvioCGlideExit107
import com.nuvio.tv.ui.components.nuvioCPosterGlow
import com.nuvio.tv.ui.screens.detail.requestFocusAfterFrames
import com.nuvio.tv.ui.screens.home.NuvioCConciergeName
import com.nuvio.tv.ui.screens.home.NuvioCHomeLook109
import com.nuvio.tv.ui.screens.home.nuvioCConciergeBorder
import com.nuvio.tv.ui.screens.home.nuvioCRoleName
import com.nuvio.tv.ui.theme.NuvioTheme
import com.nuvio.tv.ui.util.nuvioCListGate
import com.nuvio.tv.ui.util.nuvioCLogoContrast
import com.nuvio.tv.ui.util.nuvioCRowEdge
import com.nuvio.tv.ui.util.nuvioCRowThrottle
import com.nuvio.tv.ui.util.rememberLongPressKeyTracker
import kotlinx.coroutines.launch

private const val FRONT = "front"
private const val LEAD = "lead"
private const val DOOR = "door:"
private val GAP = 12.dp
private val HEAD = 98.dp
private val LEAD_H = 281.dp
private val DOOR_H = 65.5.dp
private val DOOR_GAP = 6.25.dp
private val LINE_TITLE = 24.dp
private val LINE_GAP = 10.dp
private val LINE_TOP = 22.dp
/** [fork] round 140: today's top picks are wider than the other cards. */
private val TOP_W = 320.dp
private val PLATE = Color(0xFF15171C)

@Composable
internal fun NuvioCConciergePage112(
    viewModel: NuvioCConciergeViewModel,
    ui: NuvioCConciergeUi,
    onOpen: (NuvioCConciergeLine?, NuvioCConciergeCard) -> Unit,
    onHold: (NuvioCConciergeCard) -> Unit
) {
    val lines = ui.lines
    val front = ui.front
    if (lines.isEmpty() && front == null) return
    val spot = viewModel.spot
    val wide = remember { NuvioCCardSize.modernLandscapeBase(NuvioCHomeLook109.look.posterCardWidthDp).dp * 1.24f * 1.34f } // Home's own sum
    val corner = remember { NuvioCHomeLook109.look.posterCardCornerRadiusDp.dp }
    val shape119 = remember(corner) { RoundedCornerShape(corner) }
    val requesters = remember(lines) { lines.associate { l -> l.key to List(l.cards.size) { FocusRequester() } } }
    val lead = remember { FocusRequester() }
    val doors = remember { List(4) { FocusRequester() } }
    val latest by rememberUpdatedState(lines)
    val latestFront by rememberUpdatedState(front)
    val latestRequesters by rememberUpdatedState(requesters)
    val content = LocalContentFocusRequester.current
    val placed = remember { booleanArrayOf(false) }
    val scope = rememberCoroutineScope()
    val head = if (front != null) 1 else 0
    /** The door you came through, while you are in its row: Back returns to it. */
    var through by remember { mutableStateOf<Int?>(null) }
    /** [fork] round 114 CONCIERGE_BACK_114: past the first card of a row, and the page (not the sidebar) holds focus. */
    var deep by remember { mutableStateOf(false) }
    var inside by remember { mutableStateOf(false) }

    /** Where to land in [line]: where you were in it, else its first. */
    fun place(line: String): FocusRequester? {
        if (line != FRONT) return latestRequesters[line]?.let { l -> l.getOrNull((spot.along[line] ?: 0).coerceIn(0, l.lastIndex)) }
        val f = latestFront ?: return null
        val door = spot.title?.takeIf { it.startsWith(DOOR) }?.removePrefix(DOOR)?.toIntOrNull()
        return if (door != null && door < f.doors.size) doors[door] else lead
    }
    fun here(): String = spot.line?.takeIf { k -> (k == FRONT && latestFront != null) || latest.any { it.key == k } } ?: if (latestFront != null) FRONT else latest.first().key
    fun rowOf(line: String): Int = if (line == FRONT) 0 else lines.indexOfFirst { it.key == line } + head

    // Opening lands on the pick; back from a title, on that title; and when the focused one leaves the page (set aside, rated,
    // a new day), on the one that took its place.
    LaunchedEffect(lines, front) {
        val still = (spot.line == FRONT && front != null) || lines.any { l -> l.key == spot.line && l.cards.any { it.fact.key == spot.title } }
        if (placed[0] && still) return@LaunchedEffect
        val line = here()
        val row = rowOf(line)
        if (spot.column.layoutInfo.visibleItemsInfo.none { it.index == row }) runCatching { spot.column.scrollToItem(row) }
        placed[0] = true
        if (place(line)?.requestFocusAfterFrames() != true) content.requestFocusAfterFrames()
    }

    fun go(line: String, door: Int?) {
        scope.launch {
            spot.along.remove(line)
            runCatching { spot.rows[line]?.scrollToItem(0) }
            runCatching { spot.column.scrollToItem(rowOf(line)) }
            if (place(line)?.requestFocusAfterFrames() == true) through = door
        }
    }
    BackHandler(enabled = through != null) {
        val door = through
        through = null
        scope.launch {
            spot.title = "$DOOR$door"
            runCatching { spot.column.scrollToItem(0) }
            place(FRONT)?.requestFocusAfterFrames()
        }
    }
    // [fork] round 114: Back first goes to the row's beginning, as on Home; the next Back does what it did before
    BackHandler(enabled = deep && inside) {
        val line = spot.line ?: return@BackHandler
        deep = false
        scope.launch {
            runCatching { spot.rows[line]?.scrollToItem(0) }
            latestRequesters[line]?.firstOrNull()?.requestFocusAfterFrames()
        }
    }

    val official = LocalBringIntoViewSpec.current
    val density = LocalDensity.current
    val margin = nuvioCHomeMargin
    // a row stands with its name at the top; anything on the front page brings back all of it
    val vertical = remember(official, density) {
        val row = pin(official, with(density) { (LINE_TOP + LINE_TITLE + LINE_GAP).toPx() }) { spot.column }
        @Suppress("DEPRECATION", "OVERRIDE_DEPRECATION")
        object : BringIntoViewSpec {
            override val scrollAnimationSpec = official.scrollAnimationSpec
            override fun calculateScrollDistance(offset: Float, size: Float, containerSize: Float): Float {
                if (spot.line != FRONT) return row.calculateScrollDistance(offset, size, containerSize)
                val first = spot.column.layoutInfo.visibleItemsInfo.firstOrNull() ?: return 0f
                return if (first.index == 0) first.offset.toFloat() else -containerSize
            }
        }
    }
    val sideways = remember(official, density, margin) { pin(official, with(density) { margin.toPx() }) { null } }
    val watchedFilms = viewModel.watchedFilms.collectAsState()
    val watchedShows = viewModel.watchedShows.collectAsState()

    front?.lead?.fact?.let { Backdrop114(it.backdrop) }
    CompositionLocalProvider(LocalBringIntoViewSpec provides vertical) {
    LazyColumn(
        state = spot.column,
        modifier = Modifier.fillMaxSize().nuvioCListGate().onFocusChanged { inside = it.hasFocus }.focusRequester(content)
            .focusProperties { onEnter = { place(here())?.let { r -> runCatching { r.requestFocus() } } } },
        contentPadding = PaddingValues(bottom = if (com.nuvio.tv.NuvioCFeatures.CONCIERGE_PAGE_140) 24.dp else 150.dp) // [fork] round 140: nothing empty under the last row
    ) {
        if (front != null) item(key = FRONT, contentType = FRONT) {
            Front(
                front, ui.hello, ui.under, corner, lead, doors, margin, ui.filling, viewModel.made,
                onLead = { spot.line = FRONT; spot.title = LEAD; through = null; deep = false },
                onDoor = { i -> spot.line = FRONT; spot.title = "$DOOR$i"; through = null; deep = false },
                lastDoor = { spot.along[FRONT] ?: 0 }, keepDoor = { spot.along[FRONT] = it },
                onOpen = { onOpen(null, front.lead) }, onHold = onHold, onGo = { i -> go(front.doors[i].line, i) }
            )
        }
        items(lines, key = { it.key }, contentType = { "row" }) { line ->
            Column(Modifier.fillMaxWidth().padding(top = LINE_TOP)) {
                Row(Modifier.height(LINE_TITLE).padding(horizontal = margin), verticalAlignment = Alignment.CenterVertically) {
                    Text(line.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = NuvioTheme.colors.TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.alignByBaseline())
                    if (line.why.isNotEmpty()) Text(
                        line.why, style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp), color = NuvioTheme.colors.TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(start = 12.dp).alignByBaseline()
                    )
                }
                Spacer(Modifier.height(LINE_GAP))
                CompositionLocalProvider(LocalBringIntoViewSpec provides sideways) {
                    NuvioCGlideRow107(margin) {
                        val state = remember(line.key) { spot.rows.getOrPut(line.key) { LazyListState() } }
                        val row = requesters.getValue(line.key)
                        LazyRow(
                            state = state,
                            modifier = Modifier.nuvioCRowThrottle().nuvioCGlideExit107().fillMaxWidth()
                                .focusProperties { onEnter = { place(line.key)?.let { r -> runCatching { r.requestFocus() } } } },
                            contentPadding = PaddingValues(horizontal = margin), horizontalArrangement = Arrangement.spacedBy(GAP)
                        ) {
                            itemsIndexed(line.cards, key = { _, c -> c.fact.key }) { i, c ->
                                Box(Modifier.nuvioCGlideItem107().nuvioCRowEdge(i == 0)) {
                                    val big = com.nuvio.tv.NuvioCFeatures.CONCIERGE_PAGE_140 && line.id == "top" // [fork] round 140
                                    Card(
                                        c, line.id, if (big) maxOf(wide, TOP_W) else wide, corner, { if (c.fact.show) c.fact.id in watchedShows.value else c.fact.id in watchedFilms.value }, row[i],
                                        onFocused = { deep = i > 0; viewModel.looking(line, i); spot.line = line.key; spot.title = c.fact.key; spot.along[line.key] = i; through?.let { d -> if (latestFront?.doors?.getOrNull(d)?.line != line.key) through = null } },
                                        onOpen = { onOpen(line, c) }, onHold = { onHold(c) }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
        if (ui.filling) {
            // [fork] round 129: once the four doors stand, a line under the rows says that more follow
            if (front == null || front.doors.isNotEmpty()) item(key = "filling", contentType = "filling") {
                Row(Modifier.padding(start = margin, top = LINE_TOP), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    com.nuvio.tv.ui.components.LoadingIndicator(Modifier.size(16.dp))
                    Text("More rows are on their way", style = MaterialTheme.typography.bodyMedium, color = NuvioTheme.colors.TextSecondary, maxLines = 1)
                }
            }
        } else if (ui.filling) item(key = "filling", contentType = "filling") {
            com.nuvio.tv.ui.components.NuvioCWaitGroup119 { Column(Modifier.fillMaxWidth().padding(start = margin, top = LINE_TOP)) {
                repeat(2) {
                    NuvioCWaitBox119(Modifier.size(210.dp, 16.dp), RoundedCornerShape(6.dp))
                    LazyRow(Modifier.padding(top = LINE_GAP, bottom = LINE_TOP), horizontalArrangement = Arrangement.spacedBy(GAP), userScrollEnabled = false) { items(4) { NuvioCWaitBox119(Modifier.size(wide, wide / 1.77f), shape119) } }
                }
            } }
        }
    }
    }
}

/** [fork] round 129 CONCIERGE_BUILDING_129: stands where the four doors will be. */
@Composable
private fun Building129(made: kotlinx.coroutines.flow.StateFlow<Float>, shape: RoundedCornerShape, modifier: Modifier) = Column(
    modifier.clip(shape).background(PLATE).padding(horizontal = 28.dp), verticalArrangement = Arrangement.Center
) {
    com.nuvio.tv.ui.components.LoadingIndicator(Modifier.size(30.dp))
    Text("Building this profile\u2019s page", style = MaterialTheme.typography.titleLarge.copy(fontSize = 19.sp, lineHeight = 24.sp), fontWeight = FontWeight.SemiBold, color = NuvioTheme.colors.TextPrimary, maxLines = 2, modifier = Modifier.padding(top = 14.dp))
    Text(
        "The pick is ready. The rows are being chosen from what this profile watches, and appear here as they are done.",
        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.5.sp, lineHeight = 19.5.sp), color = NuvioTheme.colors.TextSecondary, maxLines = 4, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 10.dp)
    )
    val far by made.collectAsState()
    val ink = NuvioTheme.colors.Secondary
    Box(Modifier.padding(top = 16.dp).fillMaxWidth().height(4.dp).clip(RoundedCornerShape(50)).background(Color.White.copy(alpha = 0.16f)).drawBehind {
        drawRect(ink, size = androidx.compose.ui.geometry.Size(size.width * far.coerceIn(0.02f, 1f), size.height))
    })
}

// ---- one pick, four ways in --------------------------------------------------------------------------------

@Composable
private fun Front(
    front: NuvioCConciergeFront, hello: String, under: String, corner: Dp, lead: FocusRequester, doors: List<FocusRequester>, margin: Dp, filling: Boolean, made: kotlinx.coroutines.flow.StateFlow<Float>,
    onLead: () -> Unit, onDoor: (Int) -> Unit, lastDoor: () -> Int, keepDoor: (Int) -> Unit, onOpen: () -> Unit, onHold: (NuvioCConciergeCard) -> Unit, onGo: (Int) -> Unit
) {
    val shape = remember(corner) { RoundedCornerShape(corner) }
    Box(Modifier.fillMaxWidth().height(HEAD + LEAD_H)) {
        Text(androidx.compose.ui.res.stringResource(com.nuvio.tv.R.string.nuvio_c_concierge), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.SemiBold, color = NuvioTheme.colors.TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(start = margin, end = margin, top = 25.dp))
        Text((if (hello.endsWith("?")) "$hello $under" else "$hello. $under"), style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.5.sp, lineHeight = 18.sp), color = NuvioTheme.colors.TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(start = margin, end = margin, top = 62.dp))
        Row(Modifier.fillMaxWidth().padding(start = margin, end = margin, top = HEAD)) {
            Lead(front, shape, Modifier.weight(500f).height(LEAD_H), lead, onLead, onOpen, { onHold(front.lead) }, toDoor = { front.doors.indices.lastOrNull()?.let { doors[lastDoor().coerceIn(0, it)] } })
            if (front.doors.isNotEmpty() && com.nuvio.tv.NuvioCFeatures.CONCIERGE_PAGE_140) { // [fork] round 140: four pictures, two by two
                Spacer(Modifier.width(GAP))
                Tiles140(front.doors, shape, Modifier.weight(368f), lead, doors, { keepDoor(it); onDoor(it) }, onGo)
            } else if (front.doors.isNotEmpty()) {
                Spacer(Modifier.width(GAP))
                val beside = Modifier.weight(368f)
                com.nuvio.tv.ui.components.NuvioCGlideBlock119 { Column(beside.nuvioCGlideExit107(), verticalArrangement = Arrangement.spacedBy(DOOR_GAP)) { // [fork] round 119: the ring travels down the four
                    front.doors.forEachIndexed { i, d ->
                        Door(d, shape, Modifier.focusRequester(doors[i]).focusProperties { left = lead }, { keepDoor(i); onDoor(i) }) { onGo(i) }
                    }
                } }
            } else if (filling) {
                Spacer(Modifier.width(GAP))
                Building129(made, shape, Modifier.weight(368f).height(LEAD_H))
            } else if (filling) { // [fork] round 119: their places, so the pick doesn't change its size when they come
                Spacer(Modifier.width(GAP))
                Column(Modifier.weight(368f), verticalArrangement = Arrangement.spacedBy(DOOR_GAP)) { com.nuvio.tv.ui.components.NuvioCWaitGroup119 { repeat(4) { NuvioCWaitBox119(Modifier.fillMaxWidth().height(DOOR_H), shape) } } }
            }
        }
    }
}

/**
 * [fork] round 114 CONCIERGE_BACKDROP_114: today's pick as colour and light only. Read tiny, blurred once as it loads and kept
 * (no live blur), then stretched; the dark over it grows towards the rows, so posters and words keep their contrast.
 */
@Composable
private fun Backdrop114(url: String?) {
    if (url.isNullOrBlank()) return
    val context = LocalContext.current
    val picture = remember(context, url) {
        ImageRequest.Builder(context).data(url.replace("/t/p/w1280/", "/t/p/w300/")).size(160, 90)
            .transformations(com.nuvio.tv.ui.util.BlurTransformation(radius = 14, downscale = 1)).crossfade(400).build()
    }
    Box(Modifier.fillMaxSize()) {
        AsyncImage(picture, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop, filterQuality = androidx.compose.ui.graphics.FilterQuality.High)
        Box(Modifier.fillMaxSize().background(BACKDROP_SHADE))
    }
}

private val BACKDROP_SHADE = Brush.verticalGradient(0f to Color.Black.copy(alpha = 0.66f), 0.55f to Color.Black.copy(alpha = 0.80f), 1f to Color.Black.copy(alpha = 0.94f))
private val LEAD_SHADE = Brush.verticalGradient(0.30f to Color.Transparent, 0.88f to Color.Black.copy(alpha = 0.92f))
private val DOOR_SHADE = Brush.horizontalGradient(0f to PLATE, 0.34f to PLATE.copy(alpha = 0.55f), 1f to PLATE.copy(alpha = 0f))

@Composable
private fun Lead(
    front: NuvioCConciergeFront, shape: RoundedCornerShape, modifier: Modifier, requester: FocusRequester, onFocused: () -> Unit, onOpen: () -> Unit, onHold: () -> Unit, toDoor: () -> FocusRequester?
) {
    val c = front.lead
    val f = c.fact
    LightweightBoxCard(
        onClick = onOpen, shape = shape, containerColor = NuvioTheme.colors.BackgroundCard,
        modifier = modifier.focusRequester(requester).focusProperties { toDoor()?.let { right = it } }
            .onFocusChanged { if (it.isFocused) onFocused() }.holdOk112(onHold),
        focusedBorder = nuvioCConciergeBorder(shape), focusedGlow = nuvioCPosterGlow()
    ) {
        Picture(f, 560.dp, LEAD_H, Modifier.fillMaxSize())
        Box(Modifier.fillMaxSize().background(LEAD_SHADE))
        Column(Modifier.align(Alignment.BottomStart).padding(start = 20.dp, end = 20.dp, bottom = 17.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
            LeadName120(f, c.role?.let(::nuvioCRoleName))
            Text(remember(front) { bold120(front.sentence, c) }, style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.5.sp, lineHeight = 19.sp), color = Color.White, maxLines = 2, overflow = TextOverflow.Ellipsis)
            val facts = remember(f) { NuvioCConciergeWords112.facts(f) }
            if (facts.isNotEmpty()) Text(facts, style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp, lineHeight = 16.sp), color = Color.White.copy(alpha = 0.72f), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Marks(f, false, Modifier.align(Alignment.TopEnd).padding(NuvioTheme.spacing.sm))
    }
}

/** [fork] round 140 CONCIERGE_PAGE_140: the four ways in as pictures, two by two; Left from the first column is the pick. */
@Composable
private fun Tiles140(all: List<NuvioCConciergeDoor>, shape: RoundedCornerShape, modifier: Modifier, lead: FocusRequester, requesters: List<FocusRequester>, onFocused: (Int) -> Unit, onGo: (Int) -> Unit) {
    val high = (LEAD_H - DOOR_GAP) / 2
    com.nuvio.tv.ui.components.NuvioCGlideBlock119 { Column(modifier.nuvioCGlideExit107(), verticalArrangement = Arrangement.spacedBy(DOOR_GAP)) {
        all.chunked(2).forEachIndexed { r, two ->
            Row(horizontalArrangement = Arrangement.spacedBy(DOOR_GAP)) {
                two.forEachIndexed { c, d ->
                    val i = r * 2 + c
                    val lit = remember { mutableStateOf(false) } // [fork] round 141
                    LightweightBoxCard(
                        onClick = { onGo(i) }, shape = shape, containerColor = PLATE,
                        modifier = Modifier.weight(1f).height(high).focusRequester(requesters[i]).focusProperties {
                            left = if (c == 0) lead else requesters[i - 1]
                            if (r > 0) up = requesters[i - 2]
                            if (r == 0) all.getOrNull(i + 2)?.let { down = requesters[i + 2] }
                            if (c == 0 && two.size > 1) right = requesters[i + 1]
                        }.onFocusChanged { lit.value = it.isFocused; if (it.isFocused) onFocused(i) },
                        focusedBorder = nuvioCConciergeBorder(shape), focusedGlow = nuvioCPosterGlow()
                    ) {
                        Picture(d.card.fact, 190.dp, high, Modifier.fillMaxSize())
                        Box(Modifier.fillMaxSize().background(TILE_SHADE))
                        Column(Modifier.align(Alignment.BottomStart).padding(start = 12.dp, end = 10.dp, bottom = 10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            TileText141(
                                d.title, lit, MaterialTheme.typography.titleSmall.copy(fontSize = 14.sp, lineHeight = 17.5.sp, fontWeight = FontWeight.SemiBold), Color.White, 2
                            )
                            if (d.text.isNotEmpty()) TileText141(
                                d.text, lit, MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp, lineHeight = 14.5.sp), Color.White.copy(alpha = 0.78f),
                                if (com.nuvio.tv.NuvioCFeatures.CONCIERGE_TILE_TEXT_141) 2 else 1
                            )
                        }
                    }
                }
                if (two.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    } }
}

/**
 * [fork] round 141 CONCIERGE_TILE_TEXT_141: a tile's text in up to [lines] lines. What still doesn't fit glides past
 * on one line while the tile is [lit], in the same height, so nothing around it moves.
 */
@Composable
private fun TileText141(text: String, lit: State<Boolean>, style: androidx.compose.ui.text.TextStyle, color: Color, lines: Int) {
    var long by remember(text) { mutableStateOf(false) } // only ever set: on the gliding line nothing overflows
    val glide = com.nuvio.tv.NuvioCFeatures.CONCIERGE_TILE_TEXT_141 && long && lit.value
    val tall = with(LocalDensity.current) { (style.lineHeight * lines).toDp() }
    Box(if (long) Modifier.height(tall) else Modifier, contentAlignment = Alignment.BottomStart) {
        if (glide) Text(
            text, Modifier.basicMarquee(iterations = Int.MAX_VALUE, initialDelayMillis = 1_200, repeatDelayMillis = 2_000, velocity = 32.dp),
            style = style, color = color, maxLines = 1, softWrap = false
        ) else Text(text, style = style, color = color, maxLines = lines, overflow = TextOverflow.Ellipsis, onTextLayout = { if (it.hasVisualOverflow) long = true })
    }
}

private val TILE_SHADE = Brush.verticalGradient(0.20f to Color.Black.copy(alpha = 0.06f), 0.92f to Color.Black.copy(alpha = 0.90f))

@Composable
private fun Door(d: NuvioCConciergeDoor, shape: RoundedCornerShape, modifier: Modifier, onFocused: () -> Unit, onGo: () -> Unit) {
    LightweightBoxCard(
        onClick = onGo, shape = shape, containerColor = PLATE,
        modifier = modifier.fillMaxWidth().height(DOOR_H).onFocusChanged { if (it.isFocused) onFocused() },
        focusedBorder = nuvioCConciergeBorder(shape), focusedGlow = nuvioCPosterGlow()
    ) {
        Box(Modifier.align(Alignment.CenterEnd).width(150.dp).fillMaxHeight()) {
            Picture(d.card.fact, 150.dp, DOOR_H, Modifier.fillMaxSize())
            Box(Modifier.fillMaxSize().background(DOOR_SHADE))
        }
        Column(Modifier.align(Alignment.CenterStart).padding(start = 14.dp).widthIn(max = 280.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(d.title, style = MaterialTheme.typography.titleSmall.copy(fontSize = 15.sp, lineHeight = 19.sp, fontWeight = FontWeight.Medium), color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (d.text.isNotEmpty()) Text(d.text, style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp, lineHeight = 15.sp), color = Color.White.copy(alpha = 0.76f), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

// ---- a card ------------------------------------------------------------------------------------------------

@Composable
private fun Card(
    c: NuvioCConciergeCard, row: String, wide: Dp, corner: Dp, watched: () -> Boolean, requester: FocusRequester, onFocused: () -> Unit, onOpen: () -> Unit, onHold: () -> Unit
) {
    val f = c.fact
    val focused = remember { mutableStateOf(false) }
    val shape = remember(corner) { RoundedCornerShape(corner) }
    val high = wide / 1.77f
    Column(Modifier.width(wide)) {
        LightweightBoxCard(
            onClick = onOpen, shape = shape, containerColor = NuvioTheme.colors.BackgroundCard,
            modifier = Modifier.size(wide, high).focusRequester(requester)
                .onFocusChanged { focused.value = it.isFocused; if (it.isFocused) onFocused() }.holdOk112(onHold),
            focusedBorder = nuvioCConciergeBorder(shape), focusedGlow = nuvioCPosterGlow()
        ) {
            Picture(f, wide, high, Modifier.fillMaxSize())
            if (row == "top") TopName140(f, c.role?.let(::nuvioCRoleName))
            Marks(f, watched(), Modifier.align(Alignment.TopEnd).padding(NuvioTheme.spacing.sm))
        }
        if (row == "top") { Spacer(Modifier.height(11.dp)); Why140(c); return@Column } // [fork] round 140
        Spacer(Modifier.height(7.dp))
        Name(remember(f) { NuvioCRound120Rules.titled(f.name, f.year) }, focused)
        Under120(remember(c, row) { bold120(if (row == "today" || row == "also") listOfNotNull(c.role?.let(::nuvioCRoleName), c.reason).joinToString(" \u00B7 ") else NuvioCConciergeWords112.card120(row, f), c) }, focused); return@Column
    }
}

/** [fork] round 140: a top pick wears its tag and its logo on the picture. */
@Composable
private fun androidx.compose.foundation.layout.BoxScope.TopName140(f: Fact, tag: String?) {
    Box(Modifier.fillMaxSize().background(TOP_SHADE))
    Column(Modifier.align(Alignment.BottomStart).padding(start = 14.dp, end = 14.dp, bottom = 12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        tag?.let { Text(it, style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp, lineHeight = 15.sp, fontWeight = FontWeight.SemiBold), color = lerp(NuvioTheme.colors.Secondary, Color.White, 0.55f), maxLines = 1) }
        // as tall as the logo really is: in a box of one height a wide, low logo left a gap under the tag
        var aspect by remember(f.logo) { mutableStateOf(NuvioCLogoSize.known(f.logo)) }
        var failed by remember(f.logo) { mutableStateOf(false) }
        if (!f.logo.isNullOrBlank() && !failed) {
            val context = LocalContext.current
            val model = remember(context, f.logo) { ImageRequest.Builder(context).data(f.logo).crossfade(true).nuvioCLogoContrast().build() }
            val a = aspect?.takeIf { it > 0f } ?: (TOP_LOGO_W / TOP_LOGO_H)
            val size = if (a >= TOP_LOGO_W / TOP_LOGO_H) DpSize(TOP_LOGO_W, TOP_LOGO_W / a) else DpSize(TOP_LOGO_H * a, TOP_LOGO_H)
            AsyncImage(model, f.name, Modifier.size(size), contentScale = ContentScale.Fit, alignment = Alignment.BottomStart, onError = { failed = true }, onSuccess = { s -> NuvioCLogoSize.aspectOf(s)?.let { aspect = it } })
        } else Text(f.name, maxLines = 2, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.labelLarge.copy(fontSize = 17.sp, lineHeight = 21.sp, fontWeight = FontWeight.SemiBold), color = Color.White)
    }
}

private val TOP_LOGO_W = 170.dp
private val TOP_LOGO_H = 44.dp
private val TOP_SHADE = Brush.verticalGradient(0.30f to Color.Transparent, 0.95f to Color.Black.copy(alpha = 0.88f))

/** [fork] round 140: why it was picked, two lines under a top pick. */
@Composable
private fun Why140(c: NuvioCConciergeCard) {
    val text = remember(c) {
        val day = com.nuvio.tv.core.nuvioc.NuvioCConciergeEngine.dayOf(System.currentTimeMillis(), java.time.ZoneId.systemDefault())
        bold120(com.nuvio.tv.core.nuvioc.NuvioCConcierge140.under(c.role ?: com.nuvio.tv.core.nuvioc.NuvioCConciergeEngine.Role.NEXT, c.fact, c.evidence, day), c)
    }
    Text(text, Modifier.height(37.dp).padding(end = 6.dp), style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.5.sp, lineHeight = 17.5.sp), color = NuvioTheme.colors.TextSecondary, maxLines = 2, overflow = TextOverflow.Ellipsis)
}

/** Slides while its card is focused, when it is too long. In its own scope: focus redraws this line only. */
@Composable
private fun Name(name: String, focused: State<Boolean>) {
    FocusMarqueeText(name, focused.value, MaterialTheme.typography.bodyMedium.copy(fontSize = 12.5.sp, lineHeight = 16.5.sp, fontWeight = FontWeight.Medium), color = NuvioTheme.colors.TextPrimary)
}

/** [fork] round 120: the titles a line leans on, in bold. */
private fun bold120(text: String, c: NuvioCConciergeCard): AnnotatedString = buildAnnotatedString {
    append(text)
    NuvioCRound120Rules.boldRanges(text, c.evidence.map { it.title }).forEach { addStyle(SpanStyle(fontWeight = FontWeight.Bold), it.first, it.last + 1) }
}

/** The line under a card; slides while the card is focused, when it is too long. */
@Composable
private fun Under120(text: AnnotatedString, focused: State<Boolean>) {
    Text(
        text, if (focused.value) Modifier.basicMarquee(iterations = Int.MAX_VALUE, initialDelayMillis = 1_200, repeatDelayMillis = 2_000, velocity = 32.dp) else Modifier,
        style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp, lineHeight = 15.sp), color = NuvioTheme.colors.TextSecondary, maxLines = 1, softWrap = false,
        overflow = if (focused.value) TextOverflow.Clip else TextOverflow.Ellipsis
    )
}

/** The tag right on top of the logo, whose box is as tall as the logo itself. The tag waits for the logo's shape, so it never moves. */
@Composable
private fun LeadName120(f: Fact, tag: String?) {
    val context = LocalContext.current
    var failed by remember(f.logo) { mutableStateOf(false) }
    var aspect by remember(f.logo) { mutableStateOf(NuvioCLogoSize.known(f.logo)) }
    val drawn = !f.logo.isNullOrBlank() && !failed
    if (tag != null) Text(
        tag, Modifier.graphicsLayer { alpha = if (!drawn || aspect != null) 1f else 0f }, maxLines = 1, color = lerp(NuvioTheme.colors.Secondary, Color.White, 0.55f),
        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp, lineHeight = 17.sp, fontWeight = FontWeight.SemiBold)
    )
    if (drawn) {
        val a = aspect
        val size = if (a == null || a <= 0f) DpSize(270.dp, 68.dp) else if (a >= 270f / 68f) DpSize(270.dp, 270.dp / a) else DpSize(68.dp * a, 68.dp)
        val model = remember(context, f.logo) { ImageRequest.Builder(context).data(f.logo).crossfade(true).nuvioCLogoContrast().build() }
        AsyncImage(model, f.name, Modifier.size(size), contentScale = ContentScale.Fit, alignment = Alignment.BottomStart, onError = { failed = true }, onSuccess = { s -> NuvioCLogoSize.aspectOf(s)?.let { aspect = it } })
    } else Text(f.name, Modifier.widthIn(max = 400.dp), style = MaterialTheme.typography.labelLarge.copy(fontSize = 24.sp, lineHeight = 30.sp, fontWeight = FontWeight.SemiBold), color = Color.White, maxLines = 2, overflow = TextOverflow.Ellipsis)
}

@Composable
private fun Picture(f: Fact, width: Dp, height: Dp, modifier: Modifier) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val model = remember(context, f.backdrop, f.poster, width) {
        with(density) {
            ImageRequest.Builder(context).data((f.backdrop ?: f.poster)?.let { if (width > 400.dp) it else it.replace("/t/p/w1280/", "/t/p/w780/") })
                .size(width.roundToPx(), height.roundToPx()).crossfade(true).build()
        }
    }
    AsyncImage(model = model, contentDescription = f.name, contentScale = ContentScale.Crop, modifier = modifier)
}

@Composable
private fun Marks(f: Fact, watched: Boolean, modifier: Modifier) {
    if (watched) com.nuvio.tv.ui.components.WatchedMarker(modifier = modifier)
    else if (LocalLibraryMembershipLookup.current.value.contains(f.id, f.type)) LibraryMarker(modifier = modifier)
}

/** Hold OK or Menu: [onHold]. The press that opened the dialog never also opens the title. */
@Composable
private fun Modifier.holdOk112(onHold: () -> Unit): Modifier {
    val held = remember { booleanArrayOf(false) }
    val keys = rememberLongPressKeyTracker()
    return onPreviewKeyEvent { e ->
        val n = e.nativeKeyEvent
        if (n.action == AndroidKeyEvent.ACTION_DOWN && n.repeatCount == 0) held[0] = false
        if (n.action == AndroidKeyEvent.ACTION_DOWN && n.keyCode == AndroidKeyEvent.KEYCODE_MENU) { held[0] = true; onHold(); return@onPreviewKeyEvent true }
        if (keys.handle(n, ::isOk) { held[0] = true; onHold() }) {
            if (n.action == AndroidKeyEvent.ACTION_UP) held[0] = false
            return@onPreviewKeyEvent true
        }
        if (n.action == AndroidKeyEvent.ACTION_UP && held[0] && (isOk(n.keyCode) || n.keyCode == AndroidKeyEvent.KEYCODE_MENU)) { held[0] = false; return@onPreviewKeyEvent true }
        false
    }
}
