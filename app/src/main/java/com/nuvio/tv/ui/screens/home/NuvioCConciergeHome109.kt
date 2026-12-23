@file:OptIn(androidx.tv.material3.ExperimentalTvMaterial3Api::class)

package com.nuvio.tv.ui.screens.home

// [fork] Nuvio C round 109 CONCIERGE_109: the bar on Home (one screen-wide card with today's five in slanted slices) and
// the Concierge page's first row (five cards with their job under them), drawn inside Home's own rows so focus, glide,
// scrolling and coming back work as everywhere else.
// The bar's hero is the pick that is lit: its clearlogo and one sentence, in the same place as any other hero text. It has
// no film id, so meta add-ons and enrichment never touch it. While the bar is focused the light moves on every 3.4 s; it
// stops after three rounds, when focus leaves, and when the app is not in front.

import android.view.KeyEvent as AndroidKeyEvent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import androidx.tv.material3.Border
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import coil3.compose.AsyncImage
import coil3.imageLoader
import coil3.request.CachePolicy
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.nuvio.tv.core.nuvioc.NuvioCConciergeEngine.Role
import com.nuvio.tv.data.nuvioc.NuvioCConciergeStrip
import com.nuvio.tv.data.nuvioc.NuvioCConciergeStripItem
import com.nuvio.tv.domain.model.MetaPreview
import com.nuvio.tv.domain.model.PosterShape
import com.nuvio.tv.ui.components.LibraryMarker
import com.nuvio.tv.ui.components.LightweightBoxCard
import com.nuvio.tv.ui.components.LocalLibraryMembershipLookup
import com.nuvio.tv.ui.components.WatchedMarker
import com.nuvio.tv.ui.components.nuvioCPosterGlow
import com.nuvio.tv.ui.theme.NuvioTheme
import com.nuvio.tv.ui.util.asStable
import com.nuvio.tv.ui.util.nuvioCLogoContrast
import com.nuvio.tv.ui.util.rememberLongPressKeyTracker
import kotlinx.coroutines.delay

/** Stands where a collection's id would: opening it opens Concierge. */
const val NUVIO_C_CONCIERGE_ID = "__nuvio_c_concierge"
internal const val NUVIO_C_CONCIERGE_ROW_KEY = "nuvio_c_concierge"
private const val BAR_KEY = "nuvio_c_concierge_bar"
/** Keys of the page's first row start with this. */
internal const val NUVIO_C_CONCIERGE_FIVE = "nuvio_c_concierge_five_"

internal fun nuvioCIsConciergeItem(item: ModernCarouselItem): Boolean = item.key == BAR_KEY || item.key.startsWith(NUVIO_C_CONCIERGE_FIVE)

/** Room the Concierge page keeps above the hero text for its own header; null on Home. */
val LocalNuvioCHeroTop109 = compositionLocalOf<Dp?> { null }

fun nuvioCRoleName(role: Role): String = when (role) {
    Role.SURE -> "Sure thing"
    Role.DEEP -> "Deep cut"
    Role.WILD -> "Wildcard"
    Role.NEW -> "Just out"
    Role.SAVED -> "From your list"
    Role.NEXT -> "Next best"
}

/** Which slice of the bar is lit, and what the bar holds. Read while drawing the hero, so a change redraws only that. */
internal object NuvioCConciergeLight {
    var items by mutableStateOf<List<NuvioCConciergeStripItem>>(emptyList())
    var index by mutableIntStateOf(0)
    val lit: NuvioCConciergeStripItem? get() = items.getOrNull(index) ?: items.firstOrNull()
}

private fun hero(i: NuvioCConciergeStripItem) = HeroPreview(
    title = i.name, logo = i.logo, description = null, contentTypeText = null, yearText = null, imdbText = null,
    genres = emptyList<String>().asStable(), poster = null, backdrop = i.backdrop, imageUrl = null,
    nuvioCRole = Role.entries.firstOrNull { it.name == i.role }?.let(::nuvioCRoleName), nuvioCLine = i.line
)

/** The bar as a Home row; null while there is nothing to show. */
internal fun nuvioCConciergeHomeRow(strip: NuvioCConciergeStrip?): HeroCarouselRow? {
    val first = strip?.items?.firstOrNull() ?: return null
    if (NuvioCConciergeLight.items != strip.items) { NuvioCConciergeLight.items = strip.items; NuvioCConciergeLight.index = 0 }
    return HeroCarouselRow(
        key = NUVIO_C_CONCIERGE_ROW_KEY,
        title = strip.title,
        globalRowIndex = -1,
        items = listOf(
            ModernCarouselItem(
                key = BAR_KEY, title = "", subtitle = null, imageUrl = null, heroPreview = hero(first),
                payload = ModernPayload.CollectionFolder(
                    focusKey = "$NUVIO_C_CONCIERGE_ID::bar", collectionId = NUVIO_C_CONCIERGE_ID, collectionTitle = "", folderId = "bar",
                    posterShape = PosterShape.LANDSCAPE, focusGlowEnabled = false, focusGifEnabled = false, focusGifUrl = null,
                    heroBackdropUrl = null, heroVideoUrl = null, titleLogoUrl = null
                )
            )
        ).asStable()
    )
}

/** The bar's item wears the lit pick's hero; every other item passes through untouched. */
internal fun nuvioCConciergeLit(item: ModernCarouselItem): ModernCarouselItem =
    if (item.key != BAR_KEY) item else NuvioCConciergeLight.lit?.let { item.copy(heroPreview = hero(it)) } ?: item

// ---- hero text ---------------------------------------------------------------------------------------------

/** Under the bar's clearlogo: the pick's job, then one sentence. */
@Composable
internal fun NuvioCConciergeLine109(role: String?, line: String) {
    Column(Modifier.padding(top = 4.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        if (role != null) Text(role, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold), color = NuvioTheme.focusRing.solidColor, maxLines = 1)
        Text(
            line, style = MaterialTheme.typography.titleMedium.copy(fontSize = 17.sp, lineHeight = 23.sp, fontWeight = FontWeight.Medium),
            color = NuvioTheme.colors.TextPrimary, maxLines = 3, overflow = TextOverflow.Ellipsis, modifier = Modifier.widthIn(max = 400.dp)
        )
    }
}

/** On the Concierge page: why this one, on a line of its own above the synopsis. */
@Composable
internal fun NuvioCConciergeReason109(role: String?, reason: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        val style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium)
        if (role != null) Text(role, style = style, color = NuvioTheme.focusRing.solidColor, maxLines = 1)
        Text(reason, style = style, color = NuvioTheme.colors.TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

// ---- the cards ---------------------------------------------------------------------------------------------

private fun isOk(code: Int) = code == AndroidKeyEvent.KEYCODE_DPAD_CENTER || code == AndroidKeyEvent.KEYCODE_ENTER || code == AndroidKeyEvent.KEYCODE_NUMPAD_ENTER

/** One Concierge item in a Home row: the bar, or a card of the page's five. [modifier] sets the width. */
@Composable
internal fun NuvioCConciergeSlot109(
    item: ModernCarouselItem,
    rowKey: String,
    index: Int,
    requester: FocusRequester,
    targetFocusStore: TargetFocusStore,
    barHeight: Dp,
    corner: Dp,
    isWatched: (MetaPreview) -> Boolean,
    onFocused: () -> Unit,
    onSettled: (FocusedCatalogSelection) -> Unit,
    onItemFocus: (MetaPreview) -> Unit,
    onOpenBar: (String, String) -> Unit,
    onOpen: (String, String, String) -> Unit,
    onLongPress: (MetaPreview, String) -> Unit,
    modifier: Modifier
) {
    val focusedRef = remember { booleanArrayOf(false) }
    var focused by remember { mutableStateOf(false) }
    val latestFocused by rememberUpdatedState(onFocused)
    val latestSettled by rememberUpdatedState(onSettled)
    val latestItemFocus by rememberUpdatedState(onItemFocus)
    val latestItem by rememberUpdatedState(item)
    FocusTargetClaimEffect(store = targetFocusStore, rowKey = rowKey, index = index, requester = requester, isCardFocusedRef = focusedRef)
    val bar = item.key == BAR_KEY
    // the same short wait as Home's cards, so passing by costs nothing
    LaunchedEffect(focused, item.key, (item.payload as? ModernPayload.Catalog)?.itemId) {
        if (!focused) return@LaunchedEffect
        latestFocused()
        delay(150)
        latestItem.metaPreview?.let { latestItemFocus(it) }
        when (val p = latestItem.payload) {
            is ModernPayload.CollectionFolder -> latestSettled(FocusedCatalogSelection(p.focusKey, p))
            is ModernPayload.Catalog -> latestSettled(FocusedCatalogSelection(p.focusKey, p))
            is ModernPayload.ContinueWatching -> Unit
        }
    }
    val keys = rememberLongPressKeyTracker()
    var held by remember { mutableStateOf(false) }
    val hold = {
        val m = latestItem.metaPreview
        if (m != null) onLongPress(m, "")
    }
    val focusModifier = Modifier
        .focusRequester(requester)
        .onFocusChanged {
            focusedRef[0] = it.isFocused
            focused = it.isFocused
            if (it.isFocused) latestFocused()
        }
        .then(if (bar) Modifier else Modifier.onPreviewKeyEvent { e ->
            val n = e.nativeKeyEvent
            // the dialog takes the key-up of the press that opened it, so a fresh press always starts clean
            if (n.action == AndroidKeyEvent.ACTION_DOWN && n.repeatCount == 0) held = false
            if (n.action == AndroidKeyEvent.ACTION_DOWN && n.keyCode == AndroidKeyEvent.KEYCODE_MENU) { held = true; hold(); return@onPreviewKeyEvent true }
            if (keys.handle(n, ::isOk) { held = true; hold() }) {
                if (n.action == AndroidKeyEvent.ACTION_UP) held = false
                return@onPreviewKeyEvent true
            }
            if (n.action == AndroidKeyEvent.ACTION_UP && held && (isOk(n.keyCode) || n.keyCode == AndroidKeyEvent.KEYCODE_MENU)) { held = false; return@onPreviewKeyEvent true }
            false
        })
    if (bar) Bar(focused, corner, modifier.height(barHeight).then(focusModifier)) {
        onOpenBar(NUVIO_C_CONCIERGE_ID, NuvioCConciergeLight.lit?.key.orEmpty())
    } else FiveCard(item, focused, corner, isWatched, modifier, focusModifier) {
        if (held) held = false else (latestItem.payload as? ModernPayload.Catalog)?.let { onOpen(it.itemId, it.itemType, it.addonBaseUrl) }
    }
}

@Composable
private fun cardBorder(shape: RoundedCornerShape): Border {
    val ring = NuvioTheme.focusRing.border(NuvioTheme.spacing.xxs)
    return remember(shape, ring) { Border(border = ring, shape = shape) }
}

private const val SLANT = 20
private const val LIGHT_MS = 3_400L
private const val DIM = 0.58f

@Composable
private fun Bar(focused: Boolean, corner: Dp, modifier: Modifier, onClick: () -> Unit) {
    val items = NuvioCConciergeLight.items
    val context = LocalContext.current
    val owner = LocalLifecycleOwner.current
    LaunchedEffect(focused, items) {
        if (!focused || items.size < 2) return@LaunchedEffect
        owner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            repeat(items.size * 3) {
                // the next picture is fetched to disk a little ahead, so the change never waits for the network
                items.getOrNull((NuvioCConciergeLight.index + 1) % items.size)?.backdrop?.let { url ->
                    context.imageLoader.enqueue(ImageRequest.Builder(context).data(url).size(64).memoryCachePolicy(CachePolicy.DISABLED).build())
                }
                delay(LIGHT_MS)
                NuvioCConciergeLight.index = (NuvioCConciergeLight.index + 1) % items.size
            }
        }
    }
    val shape = remember(corner) { RoundedCornerShape(corner) }
    LightweightBoxCard(
        onClick = onClick, shape = shape, containerColor = NuvioTheme.colors.BackgroundCard, modifier = modifier,
        focusedBorder = cardBorder(shape), focusedGlow = nuvioCPosterGlow(), suppressFocusChrome = LocalFastScrollActive.current
    ) {
        BoxWithConstraints(Modifier.fillMaxSize().clip(shape)) {
            val n = items.size.coerceAtLeast(1)
            val step = maxWidth / n
            val slant = SLANT.dp
            items.forEachIndexed { i, s ->
                val left = if (i == 0) 0.dp else step * i - slant / 2
                val right = if (i == n - 1) maxWidth else step * (i + 1) + slant / 2
                Slice(s, i == 0, i == n - 1, slant, { !focused || NuvioCConciergeLight.index == i }, Modifier.offset(x = left).width(right - left).fillMaxHeight())
            }
        }
    }
}

@Composable
private fun Slice(s: NuvioCConciergeStripItem, first: Boolean, last: Boolean, slant: Dp, lit: () -> Boolean, modifier: Modifier) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val cut = with(density) { slant.toPx() }
    val gap = with(density) { 1.dp.toPx() }
    val shape = remember(first, last, cut, gap) {
        GenericShape { size, _ ->
            moveTo(if (first) 0f else cut + gap, 0f)
            lineTo(if (last) size.width else size.width - gap, 0f)
            lineTo(if (last) size.width else size.width - cut - gap, size.height)
            lineTo(if (first) 0f else gap, size.height)
            close()
        }
    }
    val shade by animateFloatAsState(if (lit()) 0f else DIM, tween(450), label = "conciergeSlice")
    Box(modifier.clip(shape).background(NuvioTheme.colors.BackgroundCard)) {
        val picture = remember(context, s.backdrop) {
            // the slice is narrow: TMDB's 780 px copy is plenty
            ImageRequest.Builder(context).data(s.backdrop?.replace("/t/p/w1280/", "/t/p/w780/")).crossfade(true).build()
        }
        AsyncImage(model = picture, contentDescription = s.name, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        Box(Modifier.fillMaxSize().background(LOWER_SHADE))
        Name(s.name, s.logo, Modifier.align(Alignment.BottomCenter).padding(start = if (first) 8.dp else 4.dp, end = if (last) 8.dp else slant, bottom = 13.dp).fillMaxWidth(0.72f).height(30.dp), Alignment.BottomCenter)
        Box(Modifier.fillMaxSize().graphicsLayer { alpha = shade }.background(Color.Black))
    }
}

private val LOWER_SHADE = Brush.verticalGradient(0.42f to Color.Transparent, 1f to Color.Black.copy(alpha = 0.84f))

@Composable
private fun Name(name: String, logo: String?, modifier: Modifier, alignment: Alignment) {
    val context = LocalContext.current
    var failed by remember(logo) { mutableStateOf(false) }
    Box(modifier, contentAlignment = alignment) {
        if (!logo.isNullOrBlank() && !failed) {
            val model = remember(context, logo) { ImageRequest.Builder(context).data(logo).crossfade(true).nuvioCLogoContrast().build() }
            AsyncImage(model = model, contentDescription = null, contentScale = ContentScale.Fit, alignment = alignment, onError = { failed = true }, modifier = Modifier.fillMaxSize())
        } else Text(name, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold), color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun FiveCard(item: ModernCarouselItem, focused: Boolean, corner: Dp, isWatched: (MetaPreview) -> Boolean, modifier: Modifier, focusModifier: Modifier, onClick: () -> Unit) {
    val context = LocalContext.current
    val shape = remember(corner) { RoundedCornerShape(corner) }
    val meta = item.metaPreview
    val library = LocalLibraryMembershipLookup.current.value
    Column(modifier.then(if (focused) Modifier.zIndex(1f) else Modifier)) {
        LightweightBoxCard(
            onClick = onClick, shape = shape, containerColor = NuvioTheme.colors.BackgroundCard, modifier = Modifier.fillMaxWidth().aspectRatio(16f / 9f).then(focusModifier),
            focusedBorder = cardBorder(shape), focusedGlow = nuvioCPosterGlow(), suppressFocusChrome = LocalFastScrollActive.current
        ) {
            val picture = remember(context, item.imageUrl) { ImageRequest.Builder(context).data(item.imageUrl?.replace("/t/p/w1280/", "/t/p/w780/")).crossfade(true).build() }
            AsyncImage(model = picture, contentDescription = item.title, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
            Box(Modifier.fillMaxSize().background(LOWER_SHADE))
            Name(meta?.name.orEmpty(), meta?.logo, Modifier.align(Alignment.BottomStart).padding(start = 9.dp, end = 9.dp, bottom = 8.dp).fillMaxWidth(0.6f).height(28.dp), Alignment.BottomStart)
            val corner2 = Modifier.align(Alignment.TopEnd).padding(NuvioTheme.spacing.sm)
            if (meta != null && isWatched(meta)) WatchedMarker(modifier = corner2)
            else if (meta != null && library.contains(meta.id, meta.apiType)) LibraryMarker(modifier = corner2)
        }
        Spacer(Modifier.height(8.dp))
        Text(item.title, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium), color = NuvioTheme.colors.TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
        item.subtitle?.let { Text(it, style = MaterialTheme.typography.labelSmall, color = NuvioTheme.colors.TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis) }
    }
}
