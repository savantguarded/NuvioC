@file:OptIn(
    androidx.compose.foundation.ExperimentalFoundationApi::class,
    androidx.tv.material3.ExperimentalTvMaterial3Api::class
)

package com.nuvio.tv.ui.screens.detail

import com.nuvio.tv.ui.components.nuvioCGlideExit107
import com.nuvio.tv.ui.components.nuvioCGlideCard108
import com.nuvio.tv.ui.components.nuvioCRingOutside112
import com.nuvio.tv.ui.components.nuvioCGlideCards108
import com.nuvio.tv.ui.components.nuvioCGlideItem107
import com.nuvio.tv.ui.util.nuvioCRowThrottle
import com.nuvio.tv.ui.util.nuvioCRowEdge

import androidx.compose.foundation.background
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.relocation.BringIntoViewResponder
import androidx.compose.foundation.relocation.bringIntoViewResponder
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Border
import androidx.tv.material3.Card
import androidx.tv.material3.CardDefaults
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import coil3.compose.AsyncImage
import coil3.request.allowHardware
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.nuvio.tv.domain.model.MetaCompany
import com.nuvio.tv.ui.theme.NuvioTheme

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun CompanyLogosSection(
    title: String,
    companies: List<MetaCompany>,
    listState: LazyListState,
    onCompanyClick: (MetaCompany) -> Unit = {},
    restoreCompanyId: Int? = null,
    restoreFocusToken: Int = 0,
    lastFocusedCompanyId: () -> Int? = { null },
    onLastFocusedCompanyIdChange: (Int) -> Unit = {},
    onRestoreFocusHandled: () -> Unit = {},
    onCompanyFocused: (revealOverflowPx: Float) -> Unit = {},
    upFocusRequester: FocusRequester? = null,
    sectionFocusRequester: FocusRequester? = null,
    allowPageScroll: () -> Boolean = { false },
    windowResetKey: String? = null
) {
    if (companies.isEmpty()) return

    val companyWindowIds = remember(companies) { companies.map { companyWindowId(it) } }
    listState.keepDetailRowWindow(
        itemIds = companyWindowIds,
        lazyKeyAt = { index ->
            companies.getOrNull(index)?.let { companyLazyKey(title, index, it) }
        },
        resetKey = windowResetKey
    )
    val firstItemFocusRequester = remember { FocusRequester() }
    val restoreFocusRequester = remember { FocusRequester() }
    val itemFocusRequesters = remember { mutableMapOf<Int, FocusRequester>() }
    fun lastFocusedRequester(): FocusRequester {
        val lastFocusedId = lastFocusedCompanyId()
        return when {
            lastFocusedId == null -> firstItemFocusRequester
            lastFocusedId == restoreCompanyId -> restoreFocusRequester
            lastFocusedId == companies.firstOrNull()?.tmdbId -> firstItemFocusRequester
            else -> itemFocusRequesters.getOrPut(lastFocusedId) { FocusRequester() }
        }
    }
    LaunchedEffect(companies) {
        val validIds = companies.mapNotNullTo(mutableSetOf()) { it.tmdbId }
        itemFocusRequesters.keys.retainAll(validIds)
    }

    var holdRestoreScrollSuppress by remember { mutableStateOf(false) }
    var revealOverflowPx by remember { mutableFloatStateOf(0f) }
    val view = LocalView.current
    val density = LocalDensity.current
    val revealPaddingPx = remember(density) { with(density) { NuvioTheme.spacing.md.toPx() } }
    val allowPageScrollState = rememberUpdatedState(allowPageScroll)
    val suppressRestoreScroll =
        holdRestoreScrollSuppress || (restoreCompanyId != null && restoreFocusToken > 0)
    var restorePending by remember(restoreCompanyId, restoreFocusToken) {
        mutableStateOf(suppressRestoreScroll)
    }
    var placedFocused by remember(restoreCompanyId, restoreFocusToken) { mutableStateOf(false) }
    val restoreNoScrollResponder = remember {
        object : BringIntoViewResponder {
            override fun calculateRectForParent(localRect: Rect): Rect = Rect.Zero
            override suspend fun bringChildIntoView(localRect: () -> Rect?) {}
        }
    }
    val stayVerticalResponder = remember {
        object : BringIntoViewResponder {
            override fun calculateRectForParent(localRect: Rect): Rect {
                return if (allowPageScrollState.value()) {
                    localRect
                } else {
                    Rect(localRect.left, 0f, localRect.right, 0f)
                }
            }

            override suspend fun bringChildIntoView(localRect: () -> Rect?) {}
        }
    }

    LaunchedEffect(restoreCompanyId, restoreFocusToken) {
        if (restoreFocusToken <= 0 || restoreCompanyId == null) return@LaunchedEffect
        holdRestoreScrollSuppress = true
        restoreFocusRequester.requestFocusAfterFrames(frames = 0)
        holdRestoreScrollSuppress = false
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 20.dp, bottom = NuvioTheme.spacing.sm)
            .onGloballyPositioned { coords ->
                val bounds = coords.boundsInWindow()
                revealOverflowPx = (bounds.bottom - view.height + revealPaddingPx).coerceAtLeast(0f)
            }
    ) {
        Text(
            text = title,
            style = nuvioCRowTitle123(),
            color = NuvioTheme.colors.TextPrimary,
            modifier = Modifier.padding(horizontal = com.nuvio.tv.ui.components.nuvioCDetailMargin).nuvioCSameHeight123() // [fork] page margin; round 123
        )

        com.nuvio.tv.ui.components.NuvioCGlideRow108(com.nuvio.tv.ui.components.nuvioCDetailMargin) { // [fork] round 108 GLIDE_REST_108
        LazyRow(
            modifier = Modifier
                .nuvioCRowThrottle().nuvioCGlideExit107() // [fork] detail_row_throttle
                .fillMaxWidth()
                .then(if (sectionFocusRequester != null) Modifier.focusRequester(sectionFocusRequester) else Modifier)
                .focusRestorer {
                    when {
                        restorePending -> restoreFocusRequester
                        else -> lastFocusedRequester()
                    }
                }
                .focusGroup(),
            state = listState,
            contentPadding = PaddingValues(horizontal = com.nuvio.tv.ui.components.nuvioCDetailMargin, vertical = 6.dp), // [fork] page margin
            horizontalArrangement = Arrangement.spacedBy(NuvioTheme.spacing.md)
        ) {
            itemsIndexed(
                items = companies,
                key = { index, company -> companyLazyKey(title, index, company) }
            ) { index, company ->
                val companyId = company.tmdbId
                val isRestoreTarget =
                    restoreFocusToken > 0 && companyId != null && companyId == restoreCompanyId
                val isFirstItem = index == 0
                val focusRequester = when {
                    isRestoreTarget -> restoreFocusRequester
                    isFirstItem -> firstItemFocusRequester
                    companyId != null -> remember(companyId) {
                        itemFocusRequesters.getOrPut(companyId) { FocusRequester() }
                    }
                    else -> null
                }
                Box(
                    modifier = Modifier.nuvioCGlideItem107()
                        .nuvioCRowEdge(isFirstItem)
                        .bringIntoViewResponder(
                            if (suppressRestoreScroll) restoreNoScrollResponder else stayVerticalResponder
                        )
                        .then(
                            if (isRestoreTarget && suppressRestoreScroll) {
                                Modifier.onPlaced {
                                    if (placedFocused) return@onPlaced
                                    placedFocused = true
                                    focusRequester?.let { runCatching { it.requestFocus() } }
                                }
                            } else {
                                Modifier
                            }
                        )
                ) {
                    CompanyLogoCard(
                        company = company,
                        focusRequester = focusRequester,
                        upFocusRequester = upFocusRequester,
                        onFocused = {
                            companyId?.let(onLastFocusedCompanyIdChange)
                            onCompanyFocused(if (suppressRestoreScroll) 0f else revealOverflowPx)
                            if (isRestoreTarget) {
                                restorePending = false
                                onRestoreFocusHandled()
                            }
                        },
                        onClick = { onCompanyClick(company) }
                    )
                }
            }
        }
        }
    }
}

private fun companyWindowId(company: MetaCompany): String =
    "${company.tmdbId ?: company.name}:${company.name}"

private fun companyLazyKey(title: String, index: Int, company: MetaCompany): String =
    "$title-$index-${company.name}-${company.logo.orEmpty()}"

@Composable
private fun CompanyLogoCard(
    company: MetaCompany,
    focusRequester: FocusRequester? = null,
    upFocusRequester: FocusRequester? = null,
    onFocused: () -> Unit = {},
    onClick: () -> Unit
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val logoWidthPx = remember(density) { with(density) { 140.dp.roundToPx() } }
    val logoHeightPx = remember(density) { with(density) { NuvioTheme.spacing.huge.roundToPx() } }
    val logoModel = remember(context, company.logo, logoWidthPx, logoHeightPx) {
        company.logo?.let { logo ->
            ImageRequest.Builder(context)
                .data(logo)
                .crossfade(true)
                .size(width = logoWidthPx, height = logoHeightPx)
                .apply { if (com.nuvio.tv.NuvioCFeatures.COMPANY_CARDS_V70) allowHardware(false) } // [fork] round 70: pixels readable for the white-logo check
                .build()
        }
    }
    var logoLoadFailed by remember(company.logo) { mutableStateOf(false) }
    var nuvioCFocused by remember { mutableStateOf(false) } // [fork] round 61 company_chip_two_lines
    val nuvioCRingOut = com.nuvio.tv.NuvioCFeatures.LOGO_RING_112 // [fork] round 112

    Card(
        onClick = {
            if (company.tmdbId != null) {
                onClick()
            }
        },
        modifier = Modifier
            .then( // [fork] round 112: the ring outside the white card, a 2 dp gap between them; round 108 without it
                if (nuvioCRingOut) Modifier.nuvioCRingOutside112(NuvioTheme.focusRing.border(NuvioTheme.spacing.xxs), RoundedCornerShape(NuvioTheme.radii.sm + 3.dp), 2.dp)
                else Modifier.nuvioCGlideCard108(NuvioTheme.focusRing.border(NuvioTheme.spacing.xxs), RoundedCornerShape(NuvioTheme.radii.sm))
            )
            .width(140.dp)
            .height(NuvioTheme.spacing.huge)
            .then(
                if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier
            )
            .onPreviewKeyEvent { event ->
                if (
                    upFocusRequester != null &&
                    event.type == KeyEventType.KeyDown &&
                    event.key == Key.DirectionUp
                ) {
                    upFocusRequester.requestFocus()
                } else {
                    false
                }
            }
            .onFocusChanged { state ->
                nuvioCFocused = state.isFocused // [fork] round 61
                if (state.isFocused) onFocused()
            },
        shape = CardDefaults.shape(shape = RoundedCornerShape(NuvioTheme.radii.sm)),
        colors = CardDefaults.colors(
            containerColor = Color.White,
            focusedContainerColor = Color.White
        ),
        border = CardDefaults.border(
            focusedBorder = if (nuvioCRingOut || nuvioCGlideCards108) Border.None else Border( // [fork] round 108
                border = NuvioTheme.focusRing.border(NuvioTheme.spacing.xxs),
                shape = RoundedCornerShape(NuvioTheme.radii.sm)
            )
        ),
        scale = CardDefaults.scale(focusedScale = if (nuvioCRingOut || nuvioCGlideCards108) 1f else 1.03f)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(NuvioTheme.spacing.huge)
                .clip(RoundedCornerShape(NuvioTheme.radii.sm))
                .background(Color.White),
        contentAlignment = Alignment.Center
        ) {
            if (logoModel != null && !logoLoadFailed) {
                // [fork] round 70 COMPANY_CARDS_V70: a mostly white logo (checked once loaded, cached per logo) is drawn
                // tinted near-black, same shape and size, so the white card isn't "blank"
                val logoKey = company.logo.orEmpty()
                var nuvioCWhite by remember(logoKey) { mutableStateOf(NuvioCWhiteLogos.known(logoKey) == true) }
                AsyncImage(
                    model = logoModel,
                    contentDescription = company.name,
                    onError = { logoLoadFailed = true },
                    onSuccess = { st ->
                        if (com.nuvio.tv.NuvioCFeatures.COMPANY_CARDS_V70 && NuvioCWhiteLogos.known(logoKey) == null) {
                            nuvioCWhite = NuvioCWhiteLogos.check(logoKey, st.result.image)
                        }
                    },
                    colorFilter = if (com.nuvio.tv.NuvioCFeatures.COMPANY_CARDS_V70 && nuvioCWhite) androidx.compose.ui.graphics.ColorFilter.tint(NUVIO_C_CARD_INK, androidx.compose.ui.graphics.BlendMode.SrcIn) else null,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    contentScale = ContentScale.Fit
                )
            } else if (com.nuvio.tv.NuvioCFeatures.COMPANY_CHIP_TWO_LINES) {
                NuvioCCompanyName(company.name, nuvioCFocused) // [fork] round 61: two lines, scroll on focus when still cut
            } else {
                Text(
                    text = company.name,
                    style = MaterialTheme.typography.labelLarge,
                    color = if (com.nuvio.tv.NuvioCFeatures.COMPANY_CARDS_V70) NUVIO_C_CARD_INK else NuvioTheme.extendedColors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = NuvioTheme.spacing.lg)
                )
            }
        }
    }
}

/** [fork] round 61 company_chip_two_lines: the name on up to two lines (13 sp, 8 dp sides); still cut = one scrolling line while focused. */
@Composable
private fun NuvioCCompanyName(name: String, focused: Boolean) {
    var cut by remember(name) { mutableStateOf(false) }
    val v70 = com.nuvio.tv.NuvioCFeatures.COMPANY_CARDS_V70 // [fork] round 70: bold near-black on the white card (was #B3B3B3)
    val style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp, lineHeight = 16.sp).let { if (v70) it.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.Bold) else it }
    val nameColor = if (v70) NUVIO_C_CARD_INK else NuvioTheme.extendedColors.textSecondary
    if (focused && cut) {
        com.nuvio.tv.ui.components.FocusMarqueeText(
            text = name, focused = true, style = style, color = nameColor,
            modifier = Modifier.padding(horizontal = 8.dp)
        )
    } else {
        Text(
            text = name,
            style = style,
            color = nameColor,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            onTextLayout = { if (!focused) cut = it.hasVisualOverflow },
            modifier = Modifier.padding(horizontal = 8.dp)
        )
    }
}


/** [fork] round 70: near-black for names and tinted white logos on the white company cards. */
private val NUVIO_C_CARD_INK = Color(0xFF141414)

/** [fork] round 70 COMPANY_CARDS_V70: per-logo "mostly white" answers, checked once per launch. */
internal object NuvioCWhiteLogos {
    private val cache = java.util.concurrent.ConcurrentHashMap<String, Boolean>()
    fun known(key: String): Boolean? = cache[key]
    fun check(key: String, image: coil3.Image): Boolean {
        val white = runCatching {
            val bmp = (image as? coil3.BitmapImage)?.bitmap ?: return@runCatching false
            val src = if (bmp.config == android.graphics.Bitmap.Config.HARDWARE) bmp.copy(android.graphics.Bitmap.Config.ARGB_8888, false) else bmp
            val small = android.graphics.Bitmap.createScaledBitmap(src, 32, 32, true)
            val px = IntArray(32 * 32).also { small.getPixels(it, 0, 32, 0, 0, 32, 32) }
            com.nuvio.tv.core.nuvioc.NuvioCRound70Rules.mostlyWhite(px)
        }.getOrDefault(false)
        cache[key] = white
        return white
    }
}
