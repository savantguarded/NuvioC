@file:OptIn(androidx.tv.material3.ExperimentalTvMaterial3Api::class)

package com.nuvio.tv.ui.screens.home

// [fork] Nuvio C round 109 CONCIERGE_109: the bar on Home (one screen-wide card with today's five in slanted slices), drawn
// inside Home's own rows so focus, glide,
// scrolling and coming back work as everywhere else.
// The bar's hero is the pick that is lit: its clearlogo and one sentence, in the same place as any other hero text. It has
// no film id, so meta add-ons and enrichment never touch it. While the bar is focused the light moves on every 7 s; it
// stops after three rounds, when focus leaves, and when the app is not in front.

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
import com.nuvio.tv.NuvioCFeatures
import com.nuvio.tv.core.nuvioc.NuvioCConciergeEngine.Role
import com.nuvio.tv.data.nuvioc.NuvioCConciergeStrip
import com.nuvio.tv.data.nuvioc.NuvioCConciergeStripItem
import com.nuvio.tv.domain.model.PosterShape
import com.nuvio.tv.ui.components.LightweightBoxCard
import com.nuvio.tv.ui.components.NuvioCLogoSize
import com.nuvio.tv.ui.components.nuvioCPosterGlow
import com.nuvio.tv.ui.theme.NuvioTheme
import com.nuvio.tv.ui.util.asStable
import com.nuvio.tv.ui.util.nuvioCLogoContrast
import kotlinx.coroutines.delay

/** Stands where a collection's id would: opening it opens Concierge. */
const val NUVIO_C_CONCIERGE_ID = "__nuvio_c_concierge"
internal const val NUVIO_C_CONCIERGE_ROW_KEY = "nuvio_c_concierge"
private const val BAR_KEY = "nuvio_c_concierge_bar"

internal fun nuvioCIsConciergeItem(item: ModernCarouselItem): Boolean = item.key == BAR_KEY

fun nuvioCRoleName(role: Role): String = when (role) {
    Role.SURE -> "Sure thing"
    Role.DEEP -> "Hidden gem"
    Role.WILD -> "Wildcard"
    Role.NEW -> "Just out"
    Role.SAVED -> "From your list"
    Role.NEXT -> "Next best"
}

/** Which slice of the bar is lit, and what the bar holds. Read while drawing the hero, so a change redraws only that. */
internal object NuvioCConciergeLight {
    var items by mutableStateOf<List<NuvioCConciergeStripItem>>(emptyList())
    var index by mutableIntStateOf(0)
    /** Round 140: a pick chosen with Left or Right; the light then waits a full turn before it moves by itself. */
    var chosen by mutableIntStateOf(0)
    fun choose(i: Int) { index = i; chosen++ }
    val lit: NuvioCConciergeStripItem? get() = items.getOrNull(index) ?: items.firstOrNull()
}

private fun hero(i: NuvioCConciergeStripItem) = HeroPreview(
    title = i.name, logo = i.logo, description = null, contentTypeText = null, yearText = null, imdbText = null,
    genres = emptyList<String>().asStable(), poster = null, backdrop = i.backdrop, imageUrl = null,
    nuvioCRole = Role.entries.firstOrNull { it.name == i.role }?.let(::nuvioCRoleName), nuvioCLine = i.line, nuvioCFacts = i.facts.ifEmpty { null }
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

/**
 * Round 110: the bar's hero: clearlogo, the pick's job and one sentence, centred top to bottom in the hero's space and on
 * the page's left line. The text is the size of every other hero's.
 */
@Composable
internal fun NuvioCConciergeHero110(preview: HeroPreview, line: String, textStyle: TextStyle) {
    val context = LocalContext.current
    var failed by remember(preview.logo) { mutableStateOf(false) }
    var aspect by remember(preview.logo) { mutableStateOf(NuvioCLogoSize.known(preview.logo)) }
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.CenterStart) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (!preview.logo.isNullOrBlank() && !failed) {
                val model = remember(context, preview.logo) { ImageRequest.Builder(context).data(preview.logo).crossfade(true).nuvioCLogoContrast().build() }
                AsyncImage(
                    model = model, contentDescription = preview.title, contentScale = ContentScale.Fit, alignment = Alignment.CenterStart,
                    onError = { failed = true }, onSuccess = { aspect = NuvioCLogoSize.aspectOf(it) }, modifier = Modifier.size(NuvioCLogoSize.HOME.sizeFor(aspect).let { if (NuvioCFeatures.CONCIERGE_HERO_112) larger112(it) else it })
                )
            } else Text(preview.title, style = MaterialTheme.typography.headlineLarge, color = NuvioTheme.colors.TextPrimary, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                preview.nuvioCRole?.let { Text(it, style = textStyle.copy(fontWeight = FontWeight.SemiBold), color = NuvioTheme.focusRing.solidColor, maxLines = 1) }
                Text(line, style = textStyle, color = NuvioTheme.colors.TextPrimary, maxLines = 3, overflow = TextOverflow.Ellipsis, modifier = Modifier.widthIn(max = 400.dp))
                preview.nuvioCFacts?.let { Text(it, style = textStyle, color = NuvioTheme.colors.TextPrimary.copy(alpha = 0.72f), maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.widthIn(max = 400.dp)) } // [fork] round 112
            }
        }
    }
}

/** Round 112: 45% larger, up to 400 dp wide and 104 dp tall, in its own proportions. */
private fun larger112(s: androidx.compose.ui.unit.DpSize): androidx.compose.ui.unit.DpSize {
    val k = minOf(1.45f, 400.dp / s.width, 104.dp / s.height).coerceAtLeast(1f)
    return androidx.compose.ui.unit.DpSize(s.width * k, s.height * k)
}

// ---- the cards ---------------------------------------------------------------------------------------------

/** The bar as a slot of a Home row. [modifier] sets the width. */
@Composable
internal fun NuvioCConciergeSlot109(
    item: ModernCarouselItem,
    rowKey: String,
    index: Int,
    requester: FocusRequester,
    targetFocusStore: TargetFocusStore,
    cardHeight: Dp,
    corner: Dp,
    onFocused: () -> Unit,
    onSettled: (FocusedCatalogSelection) -> Unit,
    onOpenBar: (String, String) -> Unit,
    modifier: Modifier
) {
    val focusedRef = remember { booleanArrayOf(false) }
    var focused by remember { mutableStateOf(false) }
    val latestFocused by rememberUpdatedState(onFocused)
    val latestSettled by rememberUpdatedState(onSettled)
    val latestItem by rememberUpdatedState(item)
    FocusTargetClaimEffect(store = targetFocusStore, rowKey = rowKey, index = index, requester = requester, isCardFocusedRef = focusedRef)
    // the same short wait as Home's cards, so passing by costs nothing
    LaunchedEffect(focused, item.key) {
        if (!focused) return@LaunchedEffect
        latestFocused()
        delay(150)
        (latestItem.payload as? ModernPayload.CollectionFolder)?.let { latestSettled(FocusedCatalogSelection(it.focusKey, it)) }
    }
    val focusModifier = Modifier
        .focusRequester(requester)
        .onFocusChanged {
            focusedRef[0] = it.isFocused
            focused = it.isFocused
            if (it.isFocused) latestFocused()
        }
    val rtl = androidx.compose.ui.platform.LocalLayoutDirection.current == androidx.compose.ui.unit.LayoutDirection.Rtl
    val height = if (NuvioCFeatures.CONCIERGE_BAR_110) cardHeight * TALLER else cardHeight
    val keys = if (!NuvioCFeatures.CONCIERGE_BAR_140) Modifier else Modifier.onPreviewKeyEvent { e -> // [fork] round 140: Left and Right go through the picks
        val n = e.nativeKeyEvent
        val by = when (n.keyCode) { android.view.KeyEvent.KEYCODE_DPAD_LEFT -> -1; android.view.KeyEvent.KEYCODE_DPAD_RIGHT -> 1; else -> return@onPreviewKeyEvent false }
        val step = if (rtl) -by else by
        val last = NuvioCConciergeLight.items.lastIndex
        val to = NuvioCConciergeLight.index + step
        if (to < 0) return@onPreviewKeyEvent false // past the first: the sidebar
        if (n.action == android.view.KeyEvent.ACTION_DOWN && to <= last) NuvioCConciergeLight.choose(to)
        true
    }
    Bar(focused, corner, modifier.height(height).then(keys).then(focusModifier)) { onOpenBar(NUVIO_C_CONCIERGE_ID, NuvioCConciergeLight.lit?.key.orEmpty()) }
}

/** Round 110: the bar is 190 dp where a wide card is 155; it grows downwards. */
private const val TALLER = 190f / 155f

@Composable
internal fun nuvioCConciergeBorder(shape: RoundedCornerShape): Border {
    val ring = NuvioTheme.focusRing.border(NuvioTheme.spacing.xxs)
    return remember(shape, ring) { Border(border = ring, shape = shape) }
}

private const val SLANT = 20
private val LIGHT_MS = if (NuvioCFeatures.CONCIERGE_CALM_118) 7_000L else 3_400L
private const val DIM = 0.58f

@Composable
private fun Bar(focused: Boolean, corner: Dp, modifier: Modifier, onClick: () -> Unit) {
    val items = NuvioCConciergeLight.items
    val context = LocalContext.current
    val owner = LocalLifecycleOwner.current
    LaunchedEffect(focused, items, NuvioCConciergeLight.chosen) {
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
        focusedBorder = nuvioCConciergeBorder(shape), focusedGlow = nuvioCPosterGlow(), suppressFocusChrome = LocalFastScrollActive.current
    ) {
        BoxWithConstraints(Modifier.fillMaxSize().clip(shape)) {
            val n = items.size.coerceAtLeast(1)
            val step = maxWidth / n
            val slant = SLANT.dp
            items.forEachIndexed { i, s ->
                val left = if (i == 0) 0.dp else step * i - slant / 2
                val right = if (i == n - 1) maxWidth else step * (i + 1) + slant / 2
                Slice(s, i == 0, i == n - 1, slant, { !focused || NuvioCConciergeLight.index == i }, { focused && NuvioCConciergeLight.index == i }, Modifier.offset(x = left).width(right - left).fillMaxHeight())
            }
        }
    }
}

@Composable
private fun Slice(s: NuvioCConciergeStripItem, first: Boolean, last: Boolean, slant: Dp, lit: () -> Boolean, chosen: () -> Boolean, modifier: Modifier) {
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
    val v140 = NuvioCFeatures.CONCIERGE_BAR_140
    val up = if (v140) animateFloatAsState(if (chosen()) 1f else 0f, tween(450), label = "conciergeLit") else null
    val accent = NuvioTheme.focusRing.solidColor
    val shade by animateFloatAsState(if (lit()) 0f else if (v140) 0.45f else DIM, tween(450), label = "conciergeSlice")
    Box(modifier.clip(shape).background(NuvioTheme.colors.BackgroundCard)) {
        val picture = remember(context, s.backdrop) {
            // the slice is narrow: TMDB's 780 px copy is plenty
            ImageRequest.Builder(context).data(s.backdrop?.replace("/t/p/w1280/", "/t/p/w780/")).crossfade(true).build()
        }
        AsyncImage(model = picture, contentDescription = s.name, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        Box(Modifier.fillMaxSize().background(NUVIO_C_CONCIERGE_SHADE))
        if (up != null) Column( // [fork] round 140: what kind of pick it is, over its logo; the lit one a little larger
            Modifier.align(Alignment.BottomCenter).padding(start = if (first) 8.dp else 4.dp, end = if (last) 8.dp else slant, bottom = 15.dp).fillMaxWidth(0.76f)
                .graphicsLayer { val k = 1f + 0.10f * up.value; scaleX = k; scaleY = k; transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0.5f, 1f) },
            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Role.entries.firstOrNull { it.name == s.role }?.let {
                Text(nuvioCRoleName(it), style = MaterialTheme.typography.labelMedium.copy(fontSize = 11.sp, lineHeight = 14.sp, fontWeight = FontWeight.SemiBold), color = Color.White.copy(alpha = 0.86f), maxLines = 1)
            }
            NuvioCConciergeName(s.name, s.logo, Modifier.fillMaxWidth().height(36.dp), Alignment.BottomCenter)
        }
        else NuvioCConciergeName(s.name, s.logo, Modifier.align(Alignment.BottomCenter).padding(start = if (first) 8.dp else 4.dp, end = if (last) 8.dp else slant, bottom = 13.dp).fillMaxWidth(0.72f).height(36.dp), Alignment.BottomCenter)
        Box(Modifier.fillMaxSize().graphicsLayer { alpha = shade }.background(Color.Black))
        if (up != null) Box(Modifier.align(Alignment.BottomStart).fillMaxWidth().height(4.dp).graphicsLayer { alpha = up.value; scaleX = up.value }.background(accent)) // [fork] round 140
    }
}

internal val NUVIO_C_CONCIERGE_SHADE = Brush.verticalGradient(0.42f to Color.Transparent, 1f to Color.Black.copy(alpha = 0.84f))

@Composable
internal fun NuvioCConciergeName(name: String, logo: String?, modifier: Modifier, alignment: Alignment, size: TextUnit = 12.sp) {
    val context = LocalContext.current
    var failed by remember(logo) { mutableStateOf(false) }
    Box(modifier, contentAlignment = alignment) {
        if (!logo.isNullOrBlank() && !failed) {
            val model = remember(context, logo) { ImageRequest.Builder(context).data(logo).crossfade(true).nuvioCLogoContrast().build() }
            AsyncImage(model = model, contentDescription = null, contentScale = ContentScale.Fit, alignment = alignment, onError = { failed = true }, modifier = Modifier.fillMaxSize())
        } else Text( // a long name takes a second line
            name, style = MaterialTheme.typography.labelLarge.copy(fontSize = size, lineHeight = size * 1.25f, fontWeight = FontWeight.SemiBold), color = Color.White,
            textAlign = if (alignment == Alignment.BottomCenter) TextAlign.Center else TextAlign.Start, maxLines = 2, overflow = TextOverflow.Ellipsis
        )
    }
}
