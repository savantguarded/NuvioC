@file:OptIn(
    androidx.compose.foundation.ExperimentalFoundationApi::class,
    androidx.compose.ui.ExperimentalComposeUiApi::class
)

package com.nuvio.tv.ui.screens.search

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.gestures.LocalBringIntoViewSpec
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MenuDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.tv.material3.Border
import androidx.tv.material3.Card
import androidx.tv.material3.CardDefaults
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.nuvio.tv.LocalContentFocusRequester
import com.nuvio.tv.LocalSidebarExpanded
import com.nuvio.tv.R
import com.nuvio.tv.domain.model.CatalogRow
import com.nuvio.tv.domain.model.ContentType
import com.nuvio.tv.domain.model.FocusedPosterTrailerPlaybackTarget
import com.nuvio.tv.domain.model.HomeLayout
import com.nuvio.tv.domain.model.MetaPreview
import com.nuvio.tv.domain.model.stableItemKey
import com.nuvio.tv.ui.components.EmptyScreenState
import com.nuvio.tv.ui.components.LoadingIndicator
import com.nuvio.tv.ui.components.PosterCardDefaults
import com.nuvio.tv.ui.components.PosterCardStyle
import com.nuvio.tv.ui.screens.detail.requestFocusAfterFrames
import com.nuvio.tv.ui.screens.home.DISCOVER_HERO_TRAILER_OWNER
import com.nuvio.tv.ui.screens.home.FocusedCatalogSelection
import com.nuvio.tv.ui.screens.home.HeroCarouselRow
import com.nuvio.tv.ui.screens.home.HeroPreview
import com.nuvio.tv.ui.screens.home.HeroTitleBlock
import com.nuvio.tv.ui.screens.home.MODERN_HERO_FOCUS_DEBOUNCE_MS
import com.nuvio.tv.ui.screens.home.MODERN_HERO_MEDIA_WIDTH_FRACTION
import com.nuvio.tv.ui.screens.home.MODERN_HERO_TEXT_WIDTH_FRACTION
import com.nuvio.tv.ui.screens.home.MODERN_ROW_HEADER_MEASUREMENT_SAMPLE
import com.nuvio.tv.ui.screens.home.MODERN_ROW_TITLE_BOTTOM_SPACING
import com.nuvio.tv.ui.screens.home.ModernCarouselItem
import com.nuvio.tv.ui.screens.home.ModernHeroScene
import com.nuvio.tv.ui.screens.home.ModernHeroSceneState
import com.nuvio.tv.ui.screens.home.ModernPayload
import com.nuvio.tv.ui.screens.home.ModernRowSection
import com.nuvio.tv.ui.screens.home.buildCatalogItem
import com.nuvio.tv.ui.screens.home.extractYearText
import com.nuvio.tv.ui.screens.home.firstNonBlank
import com.nuvio.tv.ui.screens.home.isSeriesType
import com.nuvio.tv.ui.theme.NuvioMotion
import com.nuvio.tv.ui.theme.NuvioTheme
import com.nuvio.tv.ui.util.StableRef
import com.nuvio.tv.ui.util.asStable
import com.nuvio.tv.ui.util.contentTextDirection
import com.nuvio.tv.ui.util.formatHeroRuntime
import com.nuvio.tv.ui.util.localizedContentType
import com.nuvio.tv.ui.util.localizedGenreLabel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

internal data class SearchModernMetrics(
    val useLandscapePosters: Boolean,
    val alwaysShowLandscapeClearlogo: Boolean,
    val fullScreenBackdrop: Boolean,
    val trailerPlaybackTarget: FocusedPosterTrailerPlaybackTarget,
    val effectiveAutoplayEnabled: Boolean,
    val effectiveExpandEnabled: Boolean,
    val shouldActivateFocusedPosterFlow: Boolean,
    val portraitCatalogCardWidth: Dp,
    val portraitCatalogCardHeight: Dp,
    val landscapeCatalogCardWidth: Dp,
    val landscapeCatalogCardHeight: Dp,
    val rowHorizontalPadding: Dp,
    val screenHeight: Dp,
    val rowsViewportHeight: Dp,
    val rowTitleHeight: Dp,
    val heroBackdropHeight: Dp,
    val heroMediaWidthPx: Int,
    val heroMediaHeightPx: Int,
    val heroMetadataModifier: Modifier,
    /** [fork] round 74 SEARCH_HERO_FIT_74: Home's synopsis fit widths (narrowest first); null = official line count. */
    val nuvioCTextWidths: List<Dp>? = null
)

@Composable
internal fun rememberSearchModernMetrics(
    uiState: SearchUiState,
    fullScreenBackdrop: Boolean = uiState.modernHeroFullScreenBackdropEnabled
): SearchModernMetrics {
    val localDensity = LocalDensity.current
    val localConfiguration = LocalConfiguration.current
    val screenWidth = localConfiguration.screenWidthDp.dp
    val screenHeight = localConfiguration.screenHeightDp.dp

    val useLandscapePosters = uiState.modernLandscapePostersEnabled
    val alwaysShowLandscapeClearlogo = uiState.alwaysShowLandscapeClearlogo
    val trailerPlaybackTarget = uiState.focusedPosterBackdropTrailerPlaybackTarget
    val effectiveAutoplayEnabled =
        uiState.focusedPosterBackdropTrailerEnabled &&
            (useLandscapePosters || uiState.focusedPosterBackdropExpandEnabled)
    val landscapeExpandedCardMode =
        useLandscapePosters &&
            effectiveAutoplayEnabled &&
            trailerPlaybackTarget == FocusedPosterTrailerPlaybackTarget.EXPANDED_CARD
    val effectiveExpandEnabled =
        (uiState.focusedPosterBackdropExpandEnabled && !useLandscapePosters) ||
            landscapeExpandedCardMode
    val shouldActivateFocusedPosterFlow =
        effectiveExpandEnabled ||
            (effectiveAutoplayEnabled &&
                trailerPlaybackTarget != FocusedPosterTrailerPlaybackTarget.EXPANDED_CARD)

    val portraitBaseWidth = uiState.posterCardWidthDp.dp
    val portraitBaseHeight = uiState.posterCardHeightDp.dp
    val portraitCatalogCardWidth = portraitBaseWidth * 0.84f * 1.08f
    val portraitCatalogCardHeight = portraitBaseHeight * 0.84f * 1.08f
    // [fork] round 75 SEARCH_PEEK_75: Home's card-size rules (landscape width, rows area), so the next row peeks in like on Home
    val nuvioCPeek = com.nuvio.tv.NuvioCFeatures.SEARCH_PEEK_75
    val landscapeCatalogCardWidth = (if (nuvioCPeek) com.nuvio.tv.ui.components.NuvioCCardSize.modernLandscapeBase(uiState.posterCardWidthDp).dp else portraitBaseWidth) * 1.24f * 1.34f
    val landscapeCatalogCardHeight = landscapeCatalogCardWidth / 1.77f
    val rowHorizontalPadding = if (com.nuvio.tv.NuvioCFeatures.SEARCH_HERO_MARGIN_79) com.nuvio.tv.ui.components.nuvioCHomeMargin else 52.dp // [fork] round 79: hero starts on the rows' edge, as Modern Home
    val rowsViewportHeightFraction = if (useLandscapePosters) 0.49f else 0.52f
    val rowsViewportHeight = remember(screenHeight, rowsViewportHeightFraction, useLandscapePosters, uiState.posterCardWidthDp, uiState.posterCardHeightDp) {
        if (nuvioCPeek && com.nuvio.tv.NuvioCFeatures.CARD_SIZE_XL) com.nuvio.tv.ui.components.NuvioCCardSize.rowsViewport(screenHeight, useLandscapePosters, uiState.posterCardWidthDp, uiState.posterCardHeightDp)
        else screenHeight * rowsViewportHeightFraction
    }
    val rowTitleLineHeight = MaterialTheme.typography.titleMedium.lineHeight
    val rowTitleHeight = remember(rowTitleLineHeight, localDensity) {
        with(localDensity) {
            runCatching { rowTitleLineHeight.toDp() }
                .getOrDefault(NuvioTheme.spacing.xl)
        }
    }
    val heroBackdropHeight = remember(screenHeight, rowsViewportHeight, rowTitleHeight) {
        (screenHeight - rowsViewportHeight + rowTitleHeight + 14.dp).coerceAtMost(screenHeight)
    }
    val heroMediaWidthPx = remember(screenWidth, localDensity, fullScreenBackdrop) {
        with(localDensity) {
            if (fullScreenBackdrop) screenWidth.roundToPx()
            else (screenWidth * MODERN_HERO_MEDIA_WIDTH_FRACTION).roundToPx()
        }.coerceAtLeast(1)
    }
    val heroMediaHeightPx = remember(heroBackdropHeight, screenHeight, localDensity, fullScreenBackdrop) {
        with(localDensity) {
            if (fullScreenBackdrop) screenHeight.roundToPx()
            else heroBackdropHeight.roundToPx()
        }.coerceAtLeast(1)
    }
    // [fork] round 74 SEARCH_HERO_FIT_74: the same synopsis fit as Modern Home (ModernHomeContent: hero text width, then
    // the narrowest step that shows the whole synopsis, up to 6 lines)
    val nuvioCFit = com.nuvio.tv.NuvioCFeatures.SEARCH_HERO_FIT_74 && com.nuvio.tv.NuvioCFeatures.HOME_SYNOPSIS_FIT &&
        com.nuvio.tv.ui.components.NuvioCHeroSpec.enabled
    val nuvioCHeroTextWidth = com.nuvio.tv.ui.components.NuvioCCardSize.heroTextWidth(landscapeCatalogCardWidth, NuvioTheme.spacing.md)
    val nuvioCScreenWidth = androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp.dp
    val nuvioCSpaceXxxl = NuvioTheme.spacing.xxxl
    val nuvioCTextWidths = if (nuvioCFit) remember(nuvioCScreenWidth, rowHorizontalPadding, nuvioCHeroTextWidth) {
        com.nuvio.tv.ui.components.NuvioCSynopsisFit.homeWidths(nuvioCScreenWidth - rowHorizontalPadding - nuvioCSpaceXxxl, nuvioCHeroTextWidth)
    } else null
    val nuvioCBlockMax = if (nuvioCFit) remember(nuvioCScreenWidth, rowHorizontalPadding, nuvioCHeroTextWidth) {
        com.nuvio.tv.ui.components.NuvioCSynopsisFit.widths(nuvioCScreenWidth - rowHorizontalPadding - nuvioCSpaceXxxl, nuvioCHeroTextWidth).last()
    } else null
    val heroMetadataModifier = remember(rowHorizontalPadding, rowsViewportHeight, nuvioCBlockMax) {
        Modifier
            .padding(
                start = rowHorizontalPadding,
                end = NuvioTheme.spacing.xxxl,
                bottom = rowsViewportHeight + (if (com.nuvio.tv.NuvioCFeatures.SEARCH_HERO_GAP_81) NuvioTheme.spacing.sm else NuvioTheme.spacing.lg) // [fork] round 81: Home's round 80 gap
            )
            .then(
                if (nuvioCBlockMax != null) Modifier
                    .padding(top = com.nuvio.tv.ui.components.NUVIO_C_HOME_HERO_TOP)
                    .widthIn(max = nuvioCBlockMax)
                    .fillMaxWidth()
                else Modifier.fillMaxWidth(MODERN_HERO_TEXT_WIDTH_FRACTION)
            )
    }

    return SearchModernMetrics(
        useLandscapePosters = useLandscapePosters,
        alwaysShowLandscapeClearlogo = alwaysShowLandscapeClearlogo,
        fullScreenBackdrop = fullScreenBackdrop,
        trailerPlaybackTarget = trailerPlaybackTarget,
        effectiveAutoplayEnabled = effectiveAutoplayEnabled,
        effectiveExpandEnabled = effectiveExpandEnabled,
        shouldActivateFocusedPosterFlow = shouldActivateFocusedPosterFlow,
        portraitCatalogCardWidth = portraitCatalogCardWidth,
        portraitCatalogCardHeight = portraitCatalogCardHeight,
        landscapeCatalogCardWidth = landscapeCatalogCardWidth,
        landscapeCatalogCardHeight = landscapeCatalogCardHeight,
        rowHorizontalPadding = rowHorizontalPadding,
        screenHeight = screenHeight,
        rowsViewportHeight = rowsViewportHeight,
        rowTitleHeight = rowTitleHeight,
        heroBackdropHeight = heroBackdropHeight,
        heroMediaWidthPx = heroMediaWidthPx,
        heroMediaHeightPx = heroMediaHeightPx,
        heroMetadataModifier = heroMetadataModifier,
        nuvioCTextWidths = nuvioCTextWidths
    )
}

internal fun resolveSearchModernHeroState(
    activeCarouselItem: ModernCarouselItem?,
    enrichedPreviews: Map<String, MetaPreview>,
    enrichingItemId: String?,
    failedEnrichmentIds: Set<String>,
    heroEnrichmentEnabled: Boolean,
    showFullReleaseDate: Boolean
): Triple<String?, HeroPreview?, Boolean> {
    val activeItemId = activeCarouselItem?.metaPreview?.id
    val enrichmentActive = enrichingItemId != null && enrichingItemId == activeItemId

    val enrichedItem = activeItemId?.let { enrichedPreviews[it] }
    val enrichedHero = if (enrichedItem != null) {
        HeroPreview(
            title = enrichedItem.name,
            logo = enrichedItem.logo,
            description = enrichedItem.description,
            contentTypeText = activeCarouselItem.heroPreview.contentTypeText,
            isSeries = isSeriesType(enrichedItem.apiType),
            yearText = extractYearText(enrichedItem.type, enrichedItem.releaseInfo, enrichedItem.released, showFullReleaseDate)
                ?: activeCarouselItem.heroPreview.yearText,
            runtimeText = formatHeroRuntime(enrichedItem.runtime)
                ?: activeCarouselItem.heroPreview.runtimeText,
            imdbText = enrichedItem.imdbRating?.let { String.format(java.util.Locale.US, "%.1f", it) },
            ageRatingText = enrichedItem.ageRating,
            statusText = enrichedItem.status,
            countryText = enrichedItem.country,
            languageText = enrichedItem.language?.uppercase(),
            genres = enrichedItem.genres.take(3).asStable(),
            poster = enrichedItem.poster,
            backdrop = enrichedItem.backdropUrl,
            imageUrl = activeCarouselItem.heroPreview.imageUrl,
            mdbListRatings = enrichedItem.mdbListRatings,
            mdbListRatingOrder = enrichedItem.mdbListRatingOrder,
            frozenBackdropUrl = activeCarouselItem.heroPreview.frozenBackdropUrl,
            frozenLogoUrl = activeCarouselItem.heroPreview.frozenLogoUrl,
            nuvioCStarring = com.nuvio.tv.ui.components.NuvioCStarring77.line(enrichedItem.nuvioCCast) // [fork] round 77
        )
    } else null

    val resolvedHero = when {
        activeCarouselItem == null -> null
        enrichmentActive -> activeCarouselItem.heroPreview
        enrichedHero != null -> enrichedHero
        else -> activeCarouselItem.heroPreview
    }

    val enrichmentFailed = activeItemId != null && activeItemId in failedEnrichmentIds
    val effectiveEnrichmentActive = activeCarouselItem != null && (
        enrichmentActive ||
            (enrichedHero == null && activeItemId != null && heroEnrichmentEnabled && !enrichmentFailed)
        )

    val heroBackdrop = firstNonBlank(
        resolvedHero?.backdrop,
        resolvedHero?.imageUrl,
        resolvedHero?.poster
    )

    return Triple(heroBackdrop, resolvedHero, effectiveEnrichmentActive)
}

@Composable
internal fun rememberSearchPosterCardStyle(
    widthDp: Int,
    cornerRadiusDp: Int
): PosterCardStyle = remember(widthDp, cornerRadiusDp) {
    val computedHeightDp = (widthDp * 1.5f).roundToInt()
    PosterCardStyle(
        width = widthDp.dp,
        height = computedHeightDp.dp,
        cornerRadius = cornerRadiusDp.dp,
        focusedBorderWidth = PosterCardDefaults.Style.focusedBorderWidth,
        focusedScale = PosterCardDefaults.Style.focusedScale
    )
}

