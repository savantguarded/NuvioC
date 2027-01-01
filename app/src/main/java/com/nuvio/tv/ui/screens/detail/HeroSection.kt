package com.nuvio.tv.ui.screens.detail

import com.nuvio.tv.ui.screens.player.nuvioCFocusLabel
import androidx.compose.foundation.layout.widthIn // [fork] hero spec
import androidx.compose.animation.core.VectorConverter // [fork] logo weight
import kotlinx.coroutines.launch // [fork] logo weight

// Nuvio C imports
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material.icons.filled.Stop

import com.nuvio.tv.core.util.formatRuntimeMinutes
import com.nuvio.tv.ui.theme.NuvioMotion

import android.view.KeyEvent as AndroidKeyEvent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.tv.material3.Border
import androidx.tv.material3.Button
import androidx.tv.material3.ButtonDefaults
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Icon
import androidx.tv.material3.IconButton
import androidx.tv.material3.IconButtonDefaults
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import coil3.compose.AsyncImage
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import android.util.Log
import com.nuvio.tv.R
import com.nuvio.tv.core.tracking.TrackingRatingState
import com.nuvio.tv.domain.model.ContentType
import com.nuvio.tv.domain.model.Meta
import com.nuvio.tv.domain.model.MDBListRatings
import com.nuvio.tv.domain.model.Video
import com.nuvio.tv.domain.model.NextToWatch
import com.nuvio.tv.domain.model.isSeriesWithWatchableEpisodes
import com.nuvio.tv.domain.model.isWatchedAsOneItem
import com.nuvio.tv.ui.components.ImdbRatingSourceLabel
import com.nuvio.tv.ui.components.MDBListRatingsRow
import com.nuvio.tv.ui.components.SynopsisDescription
import com.nuvio.tv.ui.components.artwork.artworkContainerColor
import com.nuvio.tv.ui.components.artwork.artworkGlass
import com.nuvio.tv.ui.theme.NuvioTheme
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.NotificationsNone
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.graphics.painter.Painter
import coil3.request.ImageRequest
import com.nuvio.tv.ui.util.nuvioCLogoContrast
import coil3.request.crossfade
import com.nuvio.tv.ui.util.localizedGenreLabel
import com.nuvio.tv.ui.util.rememberLongPressKeyTracker
import com.nuvio.tv.ui.util.contentTextDirection
import com.nuvio.tv.ui.util.rememberRawSvgPainter
import java.util.Locale

private const val MAX_VISIBLE_HERO_GENRES = 6

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun HeroContentSection(
    meta: Meta,
    nextEpisode: Video?,
    nextToWatch: NextToWatch?,
    onPlayClick: () -> Unit,
    isPlayEnabled: Boolean = true,
    onPlayLongPress: (() -> Unit)? = null,
    isInLibrary: Boolean,
    onToggleLibrary: () -> Unit,
    onLibraryLongPress: () -> Unit,
    isMovieWatched: Boolean,
    isMovieWatchedPending: Boolean,
    onToggleMovieWatched: () -> Unit,
    ratingState: TrackingRatingState = TrackingRatingState(),
    onRateClick: () -> Unit = {},
    trailerAvailable: Boolean = false,
    onTrailerClick: () -> Unit = {},
    showRandomEpisodeButton: Boolean = false,
    episodeShuffle: com.nuvio.tv.domain.model.EpisodeShuffleSettings = com.nuvio.tv.domain.model.EpisodeShuffleSettings(),
    shuffleActionPending: Boolean = false,
    onRandomEpisodeClick: () -> Unit = {},
    randomEpisodeFocusRequester: FocusRequester? = null,
    hideLogoDuringTrailer: Boolean = false,
    mdbListRatings: MDBListRatings? = null,
    mdbListRatingOrder: List<String> = com.nuvio.tv.domain.model.MDBListSettings.DEFAULT_RATING_ORDER,
    nuvioCRatingsPending: Boolean = false, // [fork] MDBList still loading: keep its line's space
    hideMetaInfoImdb: Boolean = false,
    tmdbRating: Float? = null,
    showFullReleaseDate: Boolean = true,
    isTrailerPlaying: Boolean = false,
    nuvioCBackgroundTrailer: Boolean = false, // [fork] muted background trailer behind the page: dim the text
    nuvioCFadeLogo: Boolean = false, // [fork] fade the logo with the trailer instead of removing it
    playButtonFocusRequester: FocusRequester? = null,
    restorePlayFocusToken: Int = 0,
    nuvioCPlayTokenSeen: androidx.compose.runtime.MutableIntState? = null, // [fork] focus stability
    onHeroActionFocused: () -> Unit = {},
    onPlayFocusRestored: () -> Unit = {},
    onShowFullDescription: () -> Unit = {},
    nuvioCTagline: String? = null, // [fork] TMDB tagline between logo and Play (switch `detail_tagline`)
    onTruncationChanged: (Boolean) -> Unit = {},
    nuvioCRateAvailable: Boolean = false, // [fork] Rate button (Trakt / MDBList)
    nuvioCRated: Boolean = false, // [fork]
    onNuvioCRate: () -> Unit = {}, // [fork]
    nuvioCRateFocusRequester: FocusRequester? = null, // [fork]
    nuvioCBellAvailable: Boolean = false, // [fork] round 38 detail_bell
    nuvioCBellOn: Boolean = false, // [fork]
    onNuvioCBell: () -> Unit = {}, // [fork]
    nuvioCGraphAvailable: Boolean = false, // [fork] round 65 series_graph
    onNuvioCGraph: () -> Unit = {}, // [fork]
    nuvioCGraphFocusRequester: FocusRequester? = null, // [fork]
    nuvioCMoreBelow: () -> Boolean = { false } // [fork] round 123: something stands below (the small arrow)
) {
    val context = LocalContext.current
    // [fork] Nuvio C dimming over a background trailer (Apple TV look), full brightness when the synopsis is focused
    var nuvioCSynopsisFocused by remember(meta.id) { mutableStateOf(false) }
    // [fork] round 123 DETAILS_HERO_123
    val nuvioCFocus123 = LocalNuvioCArrow141.current ?: remember { NuvioCHeroFocus123() } // [fork] round 141: the buttons know it too
    val nuvioCArrow = rememberNuvioCArrow123(nuvioCFocus123, isTrailerPlaying, nuvioCMoreBelow)
    val nuvioCSynopsisRequester = remember { FocusRequester() }
    var nuvioCSynopsisCut by remember { mutableStateOf(false) }
    val nuvioCLogoGap = if (com.nuvio.tv.NuvioCFeatures.DETAILS_HERO_123) NuvioCHero123.LOGO_GAP else NuvioTheme.spacing.lg
    val nuvioCTextAlpha = animateFloatAsState( // [fork] State, read at draw time
        targetValue = if (nuvioCBackgroundTrailer && !nuvioCSynopsisFocused) (if (com.nuvio.tv.NuvioCFeatures.TRAILER_BLOCK_DIM) NUVIO_C_BLOCK_ALPHA_61 else NUVIO_C_DETAIL_TEXT_ALPHA) else 1f, // [fork] round 61 trailer_block_dim: one level for the whole block
        animationSpec = tween(300),
        label = "nuvioCTextAlpha"
    )
    val nuvioCDescriptionAlpha = animateFloatAsState( // [fork] State, read at draw time
        targetValue = if (!nuvioCSynopsisFocused && com.nuvio.tv.ui.components.NuvioCHeroSpec.enabled) com.nuvio.tv.ui.components.NuvioCHeroSpec.DETAIL_SYNOPSIS_ALPHA // [fork] hero spec: Apple TV grey, always
            else if (nuvioCBackgroundTrailer && !nuvioCSynopsisFocused) NUVIO_C_DESCRIPTION_ALPHA else 1f,
        animationSpec = tween(300),
        label = "nuvioCDescriptionAlpha"
    )
    // [fork] round 61 trailer_block_dim: the synopsis (and the line under it) sit at the block's level over a trailer, no extra grey
    val nuvioCSynopsisAlpha61 = animateFloatAsState(
        targetValue = when {
            nuvioCSynopsisFocused -> 1f
            nuvioCBackgroundTrailer -> NUVIO_C_BLOCK_ALPHA_61
            com.nuvio.tv.ui.components.NuvioCHeroSpec.enabled -> com.nuvio.tv.ui.components.NuvioCHeroSpec.DETAIL_SYNOPSIS_ALPHA
            else -> 1f
        },
        animationSpec = tween(300),
        label = "nuvioCSynopsisAlpha61"
    )
    val nuvioCSynAlpha: () -> Float = { if (com.nuvio.tv.NuvioCFeatures.TRAILER_BLOCK_DIM) nuvioCSynopsisAlpha61.value else nuvioCTextAlpha.value * nuvioCDescriptionAlpha.value }
    val nuvioCBlockLift: () -> Float = { if (com.nuvio.tv.NuvioCFeatures.TRAILER_BLOCK_DIM) nuvioCTextAlpha.value else 1f }
    // [fork] logo stays composed and fades with the trailer, so it never pops, reloads or crops mid-move
    val nuvioCLogoAlpha = animateFloatAsState( // [fork] State, read at draw time
        targetValue = if (isTrailerPlaying && hideLogoDuringTrailer) 0f else 1f,
        animationSpec = tween(NuvioMotion.tokens.durations.overlay),
        label = "nuvioCLogoAlpha"
    )
    // [fork] fade for the actions block, drawn by nuvioCFade (official dropped its heroActionsAlpha in beta.5)
    val nuvioCActionsAlpha = animateFloatAsState( // [fork] State, read at draw time
        targetValue = if (isTrailerPlaying) 0f else 1f,
        animationSpec = tween(NuvioMotion.tokens.durations.overlay),
        label = "nuvioCActionsAlpha"
    )
    val isSeriesApi = remember(meta.apiType) {
        meta.apiType.equals("series", ignoreCase = true) || meta.apiType.equals("tv", ignoreCase = true)
    }
    val canToggleWatched = remember(meta) {
        meta.isWatchedAsOneItem() || meta.isSeriesWithWatchableEpisodes()
    }
    val logoModel =remember(context, meta.logo) {
        meta.logo?.let { logo ->
            ImageRequest.Builder(context)
                .data(logo)
                .crossfade(true)
                .nuvioCLogoContrast() // [fork] dark logos
                .build()
        }
    }
    var logoLoadFailed by remember(meta.logo) { mutableStateOf(false) }
    val shouldShowLogo =
        !meta.logo.isNullOrBlank() &&
            !logoLoadFailed &&
            !(isTrailerPlaying && hideLogoDuringTrailer && !nuvioCFadeLogo) // [fork]
    val libraryAddPainter = rememberRawSvgPainter(rawIconRes = com.nuvio.tv.R.raw.library_add_plus)
    val trailerPainter = if (com.nuvio.tv.NuvioCFeatures.BUTTONS_CALM_130) androidx.compose.ui.res.painterResource(R.drawable.nuvio_c_ic_hero_trailer) else rememberRawSvgPainter(rawIconRes = com.nuvio.tv.R.raw.trailer_play_button) // [fork] round 130: there in the first frame
    val strCreator = stringResource(R.string.hero_creator)
    val strDirector = stringResource(R.string.hero_director)
    val strWriter = stringResource(R.string.hero_writer)
    val creditLine = remember(meta.director, meta.writer, isSeriesApi) {
        val directorLine = meta.director.takeIf { it.isNotEmpty() }?.joinToString(", ")
        val writerLine = meta.writer.takeIf { it.isNotEmpty() }?.joinToString(", ")
        when {
            !directorLine.isNullOrBlank() -> {
                if (isSeriesApi) strCreator.format(directorLine) else strDirector.format(directorLine)
            }
            !writerLine.isNullOrBlank() -> strWriter.format(writerLine)
            else -> null
        }
    }

    // When the logo is hidden for the trailer it stays in layout (so nothing jumps) and the
    // whole block slides down and fades together. Leaving the trailer snaps back instantly.
    val hideForTrailer = isTrailerPlaying && hideLogoDuringTrailer
    val hideSlideOffset by animateDpAsState(
        targetValue = if (hideForTrailer) 140.dp else 0.dp,
        animationSpec = if (hideForTrailer) tween(600) else snap(),
        label = "heroHideSlide"
    )
    val logoHideAlpha by animateFloatAsState(
        targetValue = if (hideForTrailer) 0f else 1f,
        animationSpec = if (hideForTrailer) tween(NuvioMotion.tokens.durations.overlay) else snap(),
        label = "logoHideAlpha"
    )
    // Animate logo properties for trailer mode
    val logoHeight by animateDpAsState(
        targetValue = if (isTrailerPlaying && !hideLogoDuringTrailer) 60.dp else if (com.nuvio.tv.ui.components.NuvioCHeroSpec.enabled) com.nuvio.tv.ui.components.NuvioCHeroSpec.logoHeight + NuvioTheme.spacing.lg else 100.dp, // [fork] hero spec: 90 dp logo + its 16 dp gap; beta.7: full size while hidden for a trailer
        animationSpec = tween(600),
        label = "logoHeight"
    )
    val logoBottomPadding by animateDpAsState(
        targetValue = if (isTrailerPlaying && !hideLogoDuringTrailer) NuvioTheme.spacing.xl else nuvioCLogoGap,
        animationSpec = tween(600),
        label = "logoPadding"
    )
    val logoMaxWidth by animateFloatAsState(
        targetValue = if (isTrailerPlaying && !hideLogoDuringTrailer) 0.25f else 0.4f,
        animationSpec = tween(600),
        label = "logoWidth"
    )
    // During a trailer the hero fills the screen so the logo sits at the bottom
    // on screens taller than the hero (lower-density TV boxes).
    val screenHeight = LocalConfiguration.current.screenHeightDp.dp
    val heroHeight by animateDpAsState(
        targetValue = if (isTrailerPlaying) maxOf(540.dp, screenHeight) else 540.dp,
        animationSpec = tween(600),
        label = "heroHeight"
    )
    // [fork] logo weight: same visual weight for every logo (Apple TV style), official sizes over a trailer.
    // Box size snaps when the logo loads (aspect known) and animates only when the trailer starts / stops.
    var nuvioCLogoAspect by remember(meta.logo) { mutableStateOf(com.nuvio.tv.ui.components.NuvioCLogoSize.known(meta.logo)) }
    val nuvioCLogoNormal = (if (com.nuvio.tv.NuvioCFeatures.DETAILS_HERO_123) com.nuvio.tv.ui.components.NuvioCLogoSize.DETAIL_123 else com.nuvio.tv.ui.components.NuvioCLogoSize.DETAIL).sizeFor(nuvioCLogoAspect)
    val nuvioCTrailerLogoWidth = (androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp.dp - com.nuvio.tv.ui.components.nuvioCDetailMargin * 2) * 0.25f
    val nuvioCLogoTargetW = if (isTrailerPlaying) nuvioCTrailerLogoWidth else nuvioCLogoNormal.width
    val nuvioCLogoTargetH = if (isTrailerPlaying) 60.dp else nuvioCLogoNormal.height + nuvioCLogoGap
    val nuvioCLogoW = remember { androidx.compose.animation.core.Animatable(nuvioCLogoTargetW, androidx.compose.ui.unit.Dp.VectorConverter) }
    val nuvioCLogoH = remember { androidx.compose.animation.core.Animatable(nuvioCLogoTargetH, androidx.compose.ui.unit.Dp.VectorConverter) }
    val nuvioCLastTrailer = remember { mutableStateOf(isTrailerPlaying) }
    LaunchedEffect(nuvioCLogoTargetW, nuvioCLogoTargetH, isTrailerPlaying) {
        if (nuvioCLastTrailer.value != isTrailerPlaying) {
            nuvioCLastTrailer.value = isTrailerPlaying
            kotlinx.coroutines.coroutineScope {
                launch { nuvioCLogoW.animateTo(nuvioCLogoTargetW, tween(600)) }
                launch { nuvioCLogoH.animateTo(nuvioCLogoTargetH, tween(600)) }
            }
        } else {
            nuvioCLogoW.snapTo(nuvioCLogoTargetW)
            nuvioCLogoH.snapTo(nuvioCLogoTargetH)
        }
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(heroHeight)
            .then(if (com.nuvio.tv.NuvioCFeatures.ARROW_ALWAYS_126) Modifier.onFocusChanged { nuvioCFocus123.play = it.hasFocus } else Modifier) // [fork] round 126
            .then(if (com.nuvio.tv.NuvioCFeatures.DETAILS_HERO_123) Modifier.nuvioCArrow123 { nuvioCArrow.value } else Modifier), // [fork] round 123
        verticalArrangement = Arrangement.Bottom
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .then( // [fork] beta.7 HERO_SLIDE_B7: official's slide-away, only with "Hide logo during trailer" on
                    if (com.nuvio.tv.NuvioCFeatures.HERO_SLIDE_B7 || !nuvioCFadeLogo) Modifier.graphicsLayer { translationY = hideSlideOffset.toPx() } else Modifier
                )
                .then( // [fork] same size animation without clipping the logo or the focused buttons
                    if (nuvioCFadeLogo) Modifier.nuvioCAnimateHeightNoClip(tween(600), animateKey = isTrailerPlaying)
                    else Modifier.animateContentSize(animationSpec = tween(600))
                )
                .padding(start = com.nuvio.tv.ui.components.nuvioCDetailMargin, end = com.nuvio.tv.ui.components.nuvioCDetailMargin, bottom = NuvioTheme.spacing.lg), // [fork] page margin
            verticalArrangement = Arrangement.Bottom
        ) {
            // Logo/Title — always visible during trailer, animates size
            if (shouldShowLogo) {
                AsyncImage(
                    model = logoModel,
                    contentDescription = meta.name,
                    onError = { logoLoadFailed = true },
                    onSuccess = { nuvioCLogoAspect = com.nuvio.tv.ui.components.NuvioCLogoSize.aspectOf(it) }, // [fork] logo weight
                    modifier = Modifier
                        .nuvioCFade { (if (nuvioCFadeLogo) nuvioCLogoAlpha.value else logoHideAlpha) * nuvioCBlockLift() } // [fork] no offscreen layer, nothing clipped; round 61: block level
                        .then(
                            if (com.nuvio.tv.ui.components.NuvioCLogoSize.enabled) Modifier.width(nuvioCLogoW.value).height(nuvioCLogoH.value) // [fork] logo weight
                            else Modifier
                                .height(logoHeight)
                                .fillMaxWidth(logoMaxWidth)
                                .then(if (com.nuvio.tv.ui.components.NuvioCHeroSpec.enabled) Modifier.widthIn(max = com.nuvio.tv.ui.components.NuvioCHeroSpec.logoMaxWidth) else Modifier) // [fork] hero spec
                        )
                        .padding(bottom = logoBottomPadding),
                    contentScale = ContentScale.Fit,
                    alignment = Alignment.CenterStart
                )
            } else {
                // Text title hides entirely during trailer
                AnimatedVisibility(
                    visible = !isTrailerPlaying,
                    enter = fadeIn(tween(NuvioMotion.tokens.durations.overlay)),
                    exit = fadeOut(tween(NuvioMotion.tokens.durations.overlay))
                ) {
                    Text(
                        text = meta.name,
                        style = MaterialTheme.typography.displayMedium,
                        color = NuvioTheme.colors.TextPrimary,
                        modifier = Modifier.nuvioCFade { nuvioCBlockLift() }.padding(bottom = NuvioTheme.spacing.sm) // [fork] round 61
                    )
                }
            }

            // Everything below the logo fades out during trailer
            AnimatedVisibility(
                visible = isTrailerPlaying && !hideLogoDuringTrailer,
                enter = fadeIn(tween(600)),
                exit = fadeOut(tween(300))
            ) {
                Text(
                    text = stringResource(R.string.hero_press_back_trailer),
                    style = MaterialTheme.typography.labelMedium,
                    color = NuvioTheme.colors.TextTertiary,
                    modifier = Modifier.padding(bottom = NuvioTheme.spacing.sm)
                )
            }

            // Everything below the logo fades out during trailer
            AnimatedVisibility(
                visible = !isTrailerPlaying,
                // [fork] fade on a non-clipping layer, so the focused Play button's ring is never cut;
                // beta.7: with our fade off, official's ModulateAlpha fade (its Play-ring fix) instead of fadeIn / fadeOut
                enter = EnterTransition.None,
                exit = if (nuvioCFadeLogo) fadeOut(tween(NuvioMotion.tokens.durations.overlay)) else ExitTransition.None,
                modifier = if (nuvioCFadeLogo) Modifier.nuvioCFade { nuvioCActionsAlpha.value } else Modifier // [fork]
            ) {
                val actionsAlpha by transition.animateFloat(
                    transitionSpec = { tween(NuvioMotion.tokens.durations.overlay) },
                    label = "heroActionsAlpha"
                ) { state -> if (state == EnterExitState.Visible) 1f else 0f }
                Column(
                    modifier = if (nuvioCFadeLogo) Modifier else Modifier.graphicsLayer { // beta.7 official Play-ring fix
                        alpha = actionsAlpha
                        compositingStrategy = CompositingStrategy.ModulateAlpha
                    }
                ) {
                    if (com.nuvio.tv.NuvioCFeatures.DETAILS_HERO_123) NuvioCHeroText123( // [fork] round 123
                        meta = meta,
                        tagline = nuvioCTagline,
                        alpha = { nuvioCTextAlpha.value },
                        synopsisAlpha = nuvioCSynAlpha,
                        synopsisRequester = nuvioCSynopsisRequester,
                        playRequester = playButtonFocusRequester.takeIf { isPlayEnabled },
                        onSynopsisFocus = { nuvioCSynopsisFocused = it },
                        onFocused = onHeroActionFocused,
                        onShowFullDescription = onShowFullDescription,
                        onTruncationChanged = { nuvioCSynopsisCut = it; onTruncationChanged(it) }
                    )
                    // [fork] tagline: between the logo and Play, details text style, one line (two if long),
                    // hidden with the buttons while a trailer plays; absent = no gap at all.
                    if (!com.nuvio.tv.NuvioCFeatures.DETAILS_HERO_123 && com.nuvio.tv.NuvioCFeatures.DETAIL_TAGLINE && !nuvioCTagline.isNullOrBlank()) {
                        NuvioCTagline( // [fork] style A: italic, hanging quotes, synopsis width
                            tagline = nuvioCTagline,
                            widthFraction = if (com.nuvio.tv.ui.components.NuvioCHeroSpec.enabled) com.nuvio.tv.ui.components.NuvioCHeroSpec.DETAIL_TEXT_FRACTION else 0.6f,
                            modifier = Modifier.nuvioCFade { nuvioCBlockLift() }.padding(bottom = 14.dp) // [fork] round 61
                        )
                    }
                    // [fork] detail_focus_label: room for the focused button's name above the row; the hero is
                    // bottom-aligned, so this lifts the logo / tagline and leaves everything below where it was.
                    if (com.nuvio.tv.NuvioCFeatures.DETAIL_FOCUS_LABEL && !com.nuvio.tv.NuvioCFeatures.DETAILS_HERO_123) {
                        Spacer(modifier = Modifier.height(if (shouldShowLogo || (com.nuvio.tv.NuvioCFeatures.DETAIL_TAGLINE && !nuvioCTagline.isNullOrBlank())) 7.dp else 12.dp))
                    }
                    NuvioCHeroButtons123( // [fork] round 123: the ratings on the right of the same line
                        up = nuvioCSynopsisRequester.takeIf { nuvioCSynopsisCut && !meta.description?.nuvioCCleanSynopsis().isNullOrBlank() },
                        ratings = { NuvioCHeroRatings123(meta, mdbListRatings, mdbListRatingOrder, nuvioCRatingsPending, hideMetaInfoImdb, tmdbRating) { nuvioCTextAlpha.value } }
                    ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(NuvioCHeroRow65.gap), // [fork] round 65 hero_row_v65
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        NuvioCLift(nuvioCBlockLift) { // [fork] round 61 trailer_block_dim: focused button back to full
                            val nuvioCIdle = LocalNuvioCTrailerIdle.current // [fork] round 105 TRAILER_IDLE_FULL_105
                            PlayButton(
                                modifier = Modifier.onFocusChanged { nuvioCIdle?.playFocused = it.hasFocus; if (!com.nuvio.tv.NuvioCFeatures.ARROW_ALWAYS_126) nuvioCFocus123.play = it.hasFocus },
                                text = if (isPlayEnabled) nextToWatch?.displayText else stringResource(R.string.playback_unavailable),
                                enabled = isPlayEnabled,
                                onClick = onPlayClick,
                                onLongPress = onPlayLongPress,
                                focusRequester = playButtonFocusRequester,
                                restoreFocusToken = restorePlayFocusToken,
                                nuvioCTokenSeen = nuvioCPlayTokenSeen,
                                onFocusRestored = {
                                    onHeroActionFocused()
                                    onPlayFocusRestored()
                                }
                            )
                        }

                        NuvioCButtons130(meta.id, listOf(showRandomEpisodeButton, nuvioCBellAvailable, nuvioCBellOn, isInLibrary, isMovieWatched, ratingState.isAvailable, ratingState.rating, nuvioCGraphAvailable, trailerAvailable, nextToWatch?.displayText)) { // [fork] round 130 BUTTONS_CALM_130
                        if (showRandomEpisodeButton && com.nuvio.tv.NuvioCFeatures.SHUFFLE_BUTTON_SIZE) { // [fork] round like the others, next to Play
                            NuvioCLift(nuvioCBlockLift) { // [fork] round 61 trailer_block_dim: focused button back to full
                                ActionIconButton(
                                    // [fork] round 87 SHUFFLE_KEEP_PICK: on = shuffle glyph (white, selected) that opens the selector
                                    icon = if (episodeShuffle.enabled && !com.nuvio.tv.NuvioCFeatures.SHUFFLE_KEEP_PICK) Icons.Default.Stop else null,
                                    painter = if (episodeShuffle.enabled && !com.nuvio.tv.NuvioCFeatures.SHUFFLE_KEEP_PICK) null else androidx.compose.ui.res.painterResource(if (com.nuvio.tv.NuvioCFeatures.DETAILS_HERO_123 && episodeShuffle.enabled) R.drawable.nuvio_c_ic_shuffle_on else R.drawable.nuvio_c_ic_shuffle),
                                    contentDescription = stringResource(when {
                                        !episodeShuffle.enabled -> R.string.random_episode_title
                                        com.nuvio.tv.NuvioCFeatures.DETAILS_HERO_123 -> R.string.nuvio_c_hero_shuffle_on // [fork] round 123: the names say how things stand
                                        com.nuvio.tv.NuvioCFeatures.SHUFFLE_KEEP_PICK -> R.string.nuvio_c_shuffle_change_episode
                                        else -> R.string.shuffle_stop
                                    }),
                                    onClick = { if (!shuffleActionPending) onRandomEpisodeClick() },
                                    selected = episodeShuffle.enabled,
                                    // [fork] round 105 STATE_LOOK_105: on = navy with an accent icon, like watched; the accent fill means focus only
                                    selectedContainerColor = if (com.nuvio.tv.NuvioCFeatures.STATE_LOOK_105) NuvioTheme.colors.BackgroundCard else Color.White,
                                    selectedContentColor = if (com.nuvio.tv.NuvioCFeatures.STATE_LOOK_105) NuvioTheme.colors.Secondary else Color.Black,
                                    onFocused = onHeroActionFocused,
                                    focusRequester = randomEpisodeFocusRequester
                                )
                            }
                        }

                        if (nuvioCBellAvailable) { // [fork] round 38 detail_bell: Calendar bell, white when on
                            NuvioCLift(nuvioCBlockLift) { // [fork] round 61 trailer_block_dim: focused button back to full
                                ActionIconButton(
                                    icon = if (nuvioCBellOn) Icons.Default.Notifications else Icons.Default.NotificationsNone,
                                    contentDescription = stringResource(if (nuvioCBellOn) R.string.nuvio_c_bell_on else R.string.nuvio_c_bell_off),
                                    onClick = onNuvioCBell,
                                    selected = nuvioCBellOn,
                                    // [fork] round 105 STATE_LOOK_105: on = navy with an accent icon, like watched; the accent fill means focus only
                                    selectedContainerColor = if (com.nuvio.tv.NuvioCFeatures.STATE_LOOK_105) NuvioTheme.colors.BackgroundCard else Color.White,
                                    selectedContentColor = if (com.nuvio.tv.NuvioCFeatures.STATE_LOOK_105) NuvioTheme.colors.Secondary else Color.Black,
                                    onFocused = onHeroActionFocused
                                )
                            }
                        }

                        NuvioCLift(nuvioCBlockLift) { // [fork] round 61 trailer_block_dim: focused button back to full
                            ActionIconButton(
                                icon = if (isInLibrary) Icons.Default.Bookmark else if (com.nuvio.tv.NuvioCFeatures.DETAILS_HERO_123) Icons.Outlined.BookmarkBorder else null, // official beta.6: bookmark; [fork] round 123: outlined when not in it
                                painter = if (!isInLibrary && !com.nuvio.tv.NuvioCFeatures.DETAILS_HERO_123) {
                                    libraryAddPainter
                                } else {
                                    null
                                },
                                contentDescription = if (com.nuvio.tv.NuvioCFeatures.DETAILS_HERO_123) stringResource(if (isInLibrary) R.string.nuvio_c_hero_library_on else R.string.nuvio_c_hero_library_off) else if (isInLibrary) stringResource(R.string.hero_remove_from_library) else stringResource(R.string.hero_add_to_library),
                                // [fork] detail_plus_picker: click opens the library list, hold does the one-step add/remove
                                onClick = if (com.nuvio.tv.NuvioCFeatures.DETAIL_PLUS_PICKER) onLibraryLongPress else onToggleLibrary,
                                onLongPress = if (com.nuvio.tv.NuvioCFeatures.DETAIL_PLUS_PICKER) onToggleLibrary else onLibraryLongPress,
                                selected = com.nuvio.tv.NuvioCFeatures.STATE_LOOK_105 && isInLibrary, // [fork] round 105
                                selectedContainerColor = NuvioTheme.colors.BackgroundCard,
                                selectedContentColor = NuvioTheme.colors.Secondary,
                                onFocused = onHeroActionFocused
                            )
                        }

                        if (canToggleWatched) { // official beta.5: series too
                            NuvioCLift(nuvioCBlockLift) { // [fork] round 61 trailer_block_dim: focused button back to full
                                ActionIconButton(
                                    icon = if (isMovieWatched) {
                                        Icons.Default.Visibility
                                    } else if (com.nuvio.tv.NuvioCFeatures.DETAILS_HERO_123) {
                                        Icons.Outlined.Visibility // [fork] round 123: outlined, no struck-out eye
                                    } else {
                                        Icons.Default.VisibilityOff
                                    },
                                    contentDescription = if (com.nuvio.tv.NuvioCFeatures.DETAILS_HERO_123) {
                                        stringResource(if (isMovieWatched) R.string.nuvio_c_hero_watched_on else R.string.nuvio_c_hero_watched_off)
                                    } else if (isMovieWatched) {
                                        stringResource(R.string.hero_mark_unwatched)
                                    } else {
                                        stringResource(R.string.hero_mark_watched)
                                    },
                                    onClick = onToggleMovieWatched,
                                    enabled = !isMovieWatchedPending,
                                    selected = isMovieWatched,
                                    toggleable = true,
                                    // [fork] laurels build STATE_ACCENT_ICON: watched = navy with an accent eye; accent fill means focus only
                                    selectedContainerColor = if (com.nuvio.tv.NuvioCFeatures.STATE_ACCENT_ICON) NuvioTheme.colors.BackgroundCard else Color.White,
                                    selectedContentColor = if (com.nuvio.tv.NuvioCFeatures.STATE_ACCENT_ICON) NuvioTheme.colors.Secondary else Color.Black,
                                    onFocused = onHeroActionFocused
                                )
                            }
                        }

                        if (ratingState.isAvailable) {
                            NuvioCLift(nuvioCBlockLift) { // [fork] round 61 trailer_block_dim: focused button back to full
                                RatingActionButton(
                                    rating = ratingState.rating,
                                    onClick = onRateClick,
                                    onFocused = onHeroActionFocused,
                                    nuvioCFocusRequester = nuvioCRateFocusRequester // [fork] focus comes back here after the rating panel
                                )
                            }
                        }

                        if (nuvioCGraphAvailable) { // [fork] round 65 series_graph: right after Rate, series only
                            NuvioCLift(nuvioCBlockLift) {
                                ActionIconButton(
                                    icon = Icons.Default.BarChart,
                                    contentDescription = stringResource(R.string.nuvio_c_graph_button),
                                    onClick = onNuvioCGraph,
                                    onFocused = onHeroActionFocused,
                                    focusRequester = nuvioCGraphFocusRequester
                                )
                            }
                        }

                        if (trailerAvailable) {
                            NuvioCLift(nuvioCBlockLift) { // [fork] round 61 trailer_block_dim: focused button back to full
                                ActionIconButtonPainter(
                                    painter = trailerPainter,
                                    contentDescription = stringResource(R.string.hero_play_trailer),
                                    onClick = onTrailerClick,
                                    onFocused = onHeroActionFocused
                                )
                            }
                        }

                        if (showRandomEpisodeButton && !com.nuvio.tv.NuvioCFeatures.SHUFFLE_BUTTON_SIZE) { // [fork] switch on: Nuvio C button next to Play instead
                            NuvioCLift(nuvioCBlockLift) { // [fork] round 61 trailer_block_dim: focused button back to full
                                ActionIconButton(
                                    icon = if (episodeShuffle.enabled) Icons.Default.Stop else Icons.Default.Shuffle,
                                    contentDescription = stringResource(
                                        if (episodeShuffle.enabled) R.string.shuffle_stop else R.string.random_episode_title
                                    ),
                                    onClick = { if (!shuffleActionPending) onRandomEpisodeClick() },
                                    focusRequester = randomEpisodeFocusRequester,
                                    onFocused = onHeroActionFocused
                                )
                            }
                        }
                        } // [fork] round 130
                    }
                    } // [fork] round 123: end of NuvioCHeroButtons123

                    if (!com.nuvio.tv.NuvioCFeatures.DETAILS_HERO_123) { // [fork] round 123: the older lines under the buttons
                    if (com.nuvio.tv.NuvioCFeatures.HERO_FACTS_ABOVE && !(com.nuvio.tv.NuvioCFeatures.DETAIL_EMPTY_FACTS && nuvioCHeroFactsEmpty(meta))) { // [fork] round 43 hero_facts_above; round 69: no line (or gap) with nothing to show
                        Spacer(modifier = Modifier.height(NuvioTheme.spacing.md))
                        Box(modifier = Modifier.nuvioCFade { nuvioCTextAlpha.value }) {
                            NuvioCHeroFacts(meta = meta, hideImdbRating = hideMetaInfoImdb, tmdbRating = tmdbRating)
                        }
                    }

                    Spacer(modifier = Modifier.height(if (com.nuvio.tv.NuvioCFeatures.HERO_META_SMALL && com.nuvio.tv.NuvioCFeatures.HERO_FACTS_ABOVE) (if (com.nuvio.tv.NuvioCFeatures.HERO_RHYTHM_V62) 12.dp else 10.dp) else NuvioTheme.spacing.lg)) // [fork] round 44; round 62: 12 dp rhythm

                    // Director/Writer line above description
                    if (!creditLine.isNullOrBlank() && !com.nuvio.tv.NuvioCFeatures.HERO_FACTS_ABOVE) { // [fork] round 43: Cast & Crew has it
                        Text(
                            text = creditLine,
                            style = MaterialTheme.typography.labelLarge.copy(
                                textDirection = creditLine.contentTextDirection()
                            ),
                            color = NuvioTheme.extendedColors.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.nuvioCFade { nuvioCTextAlpha.value }.fillMaxWidth(0.6f) // [fork]
                        )
                        Spacer(modifier = Modifier.height(NuvioTheme.spacing.md))
                    }

                    val nuvioCInfo61 = if (com.nuvio.tv.NuvioCFeatures.HERO_LINES_V61) NuvioCDetailInfoStore.current.collectAsState().value?.takeIf { it.metaId == meta.id } else null // [fork] round 61
                    if (mdbListRatings?.isEmpty() == false) {
                        if (com.nuvio.tv.NuvioCFeatures.HERO_LINES_V61) Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.nuvioCFade { nuvioCTextAlpha.value }) { // [fork] round 61: next-episode badge rides on the ratings row
                            MDBListRatingsRow(ratings = mdbListRatings, order = mdbListRatingOrder, iconSize = if (com.nuvio.tv.NuvioCFeatures.HERO_META_SMALL) 20.dp else NuvioTheme.spacing.xl, nuvioCV62 = com.nuvio.tv.NuvioCFeatures.RATINGS_ROW_V62)
                            NuvioCNextEpisodeChip(meta, Modifier.padding(start = NuvioTheme.spacing.md))
                        } else
                        MDBListRatingsRow(ratings = mdbListRatings, order = mdbListRatingOrder, modifier = Modifier.nuvioCFade { nuvioCTextAlpha.value }, iconSize = if (com.nuvio.tv.NuvioCFeatures.HERO_META_SMALL) 20.dp else NuvioTheme.spacing.xl, nuvioCV62 = com.nuvio.tv.NuvioCFeatures.RATINGS_ROW_V62) // [fork] round 44: smaller logos
                        Spacer(modifier = Modifier.height(if (com.nuvio.tv.NuvioCFeatures.HERO_META_SMALL) 12.dp else 14.dp))
                    } else if (com.nuvio.tv.NuvioCFeatures.HERO_RATINGS_SPACE && rememberNuvioCRatingsHold(nuvioCRatingsPending, meta.id)) { // [fork] same height, invisible, until MDBList answers
                        MDBListRatingsRow(ratings = NUVIO_C_RATINGS_PLACEHOLDER, modifier = Modifier.nuvioCInvisible(), iconSize = if (com.nuvio.tv.NuvioCFeatures.HERO_META_SMALL) 20.dp else NuvioTheme.spacing.xl, nuvioCV62 = com.nuvio.tv.NuvioCFeatures.RATINGS_ROW_V62)
                        Spacer(modifier = Modifier.height(if (com.nuvio.tv.NuvioCFeatures.HERO_META_SMALL) 12.dp else 14.dp))
                    } else if (com.nuvio.tv.NuvioCFeatures.HERO_LINES_V61 && nuvioCHasFallbackRatings(meta, hideMetaInfoImdb, tmdbRating, if (com.nuvio.tv.NuvioCFeatures.RATINGS_ROW_V62) nuvioCInfo61?.next?.let { nuvioCNextEpisodeBadge(it) } != null else nuvioCInfo61?.next != null) /* round 62: an empty badge no longer makes an empty row */) { // [fork] round 61: no MDBList, IMDb / TMDB take the row
                        Box(modifier = Modifier.nuvioCFade { nuvioCTextAlpha.value }) { NuvioCFallbackRatings(meta, hideMetaInfoImdb, tmdbRating) }
                        Spacer(modifier = Modifier.height(if (com.nuvio.tv.NuvioCFeatures.HERO_META_SMALL) 12.dp else 14.dp))
                    }

                    meta.description?.nuvioCCleanSynopsis()?.let { description -> // [fork] no blank lines at the end
                        SynopsisDescription(
                            description = description,
                            onShowFullDescription = onShowFullDescription,
                            upFocusRequester = playButtonFocusRequester,
                            onFocused = onHeroActionFocused,
                            onTruncationChanged = onTruncationChanged,
                            nuvioCTextStyle = if (com.nuvio.tv.ui.components.NuvioCHeroSpec.enabled) com.nuvio.tv.ui.components.NuvioCHeroSpec.detailSynopsisStyle(MaterialTheme.typography.bodyMedium) else null, // [fork] hero spec
                            modifier = Modifier
                                .nuvioCFade { nuvioCSynAlpha() } // [fork] round 61: own level over a trailer
                                .onFocusChanged { nuvioCSynopsisFocused = it.hasFocus } // [fork]
                                .fillMaxWidth(
                                    if (com.nuvio.tv.NuvioCFeatures.HERO_SYNOPSIS_WIDE) com.nuvio.tv.ui.components.NuvioCHeroSpec.DETAIL_TEXT_FRACTION_WIDE // [fork] round 43: as wide as the button row
                                    else if (com.nuvio.tv.ui.components.NuvioCHeroSpec.enabled) com.nuvio.tv.ui.components.NuvioCHeroSpec.DETAIL_TEXT_FRACTION else 0.6f
                                ) // [fork] hero spec
                                .padding(bottom = NuvioTheme.spacing.md)
                        )
                    }

                    if (com.nuvio.tv.NuvioCFeatures.DETAIL_QUALITY_LINE) { // [fork] round 60b detail_quality_line: last line, under the synopsis, synopsis colour and opacity
                        NuvioCQualityLine(
                            meta = meta,
                            lead = if (com.nuvio.tv.NuvioCFeatures.HERO_LINES_V61) nuvioCQualityLead(meta) else null, // [fork] round 61: year • duration
                            modifier = Modifier
                                .nuvioCFade { nuvioCSynAlpha() }
                                .fillMaxWidth(com.nuvio.tv.ui.components.NuvioCHeroSpec.DETAIL_TEXT_FRACTION_WIDE)
                                .padding(bottom = NuvioTheme.spacing.md)
                        )
                    }

                    if (!com.nuvio.tv.NuvioCFeatures.HERO_FACTS_ABOVE) Box(modifier = Modifier.nuvioCFade { nuvioCTextAlpha.value }) { MetaInfoRow( // [fork] dimmed with the text (round 43: replaced by the facts line under the buttons)
                        meta = meta,
                        hideImdbRating = hideMetaInfoImdb,
                        showFullReleaseDate = showFullReleaseDate,
                        tmdbRating = tmdbRating
                    ) }
                    } else Spacer(Modifier.height(NuvioCHero123.FOOT - NuvioTheme.spacing.lg)) // [fork] round 123
                }
            }
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class, ExperimentalComposeUiApi::class)
@Composable
internal fun PlayButton(
    text: String?,
    enabled: Boolean = true,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onLongPress: (() -> Unit)? = null,
    focusRequester: FocusRequester? = null,
    restoreFocusToken: Int = 0,
    nuvioCTokenSeen: androidx.compose.runtime.MutableIntState? = null,
    onFocusRestored: () -> Unit = {},
    nuvioCIcon: Painter? = null, // [fork] round 66b: another glyph (the carousel's Details pill)
    nuvioCSecondary: Boolean = false // [fork] round 66b: dark fill like the round buttons, light when focused
) {
    var longPressTriggered by remember { mutableStateOf(false) }
    val longPressKeyTracker = rememberLongPressKeyTracker()
    var nuvioCFocused by remember { mutableStateOf(false) } // [fork] detail_focus_label
    val playFallbackLabel = stringResource(R.string.hero_play)

    LaunchedEffect(restoreFocusToken) {
        // [fork] focus stability: only a new request moves focus to Play. Official re-ran this every
        // time the hero came back into the list (scrolling up from seasons / cast, back from a cast
        // page) and when the token dropped as a restore was cleared, pulling focus to Play.
        if (com.nuvio.tv.NuvioCFeatures.DETAIL_FOCUS_STABLE && nuvioCTokenSeen != null) {
            val seen = nuvioCTokenSeen.intValue
            nuvioCTokenSeen.intValue = restoreFocusToken
            if (restoreFocusToken <= seen) return@LaunchedEffect
        }
        if (restoreFocusToken > 0 && focusRequester != null && !NuvioCEpisodeReturn70.holding) { // [fork] round 70: not while an episode takes focus back
            focusRequester.requestFocusAfterFrames()
        }
    }
    val playPainter = if (com.nuvio.tv.NuvioCFeatures.BUTTONS_CALM_130) androidx.compose.ui.res.painterResource(R.drawable.nuvio_c_ic_hero_play) else rememberRawSvgPainter(rawIconRes = com.nuvio.tv.R.raw.ic_player_play) // [fork] round 130
    val nuvioCPill = com.nuvio.tv.ui.components.rememberNuvioCPillScale() // [fork] pill_focus_growth
    val nuvioCNew = LocalNuvioCHero123.current // [fork] round 123: 36 dp pill
    val nuvioCUp = LocalNuvioCHeroUp123.current ?: FocusRequester.Cancel // [fork] round 123
    val nuvioCLook = nuvioCButtonLook123(on = false) // [fork] round 123

    Button(
        enabled = enabled,
        onClick = {
            if (longPressTriggered) {
                longPressTriggered = false
            } else {
                onClick()
            }
        },
        modifier = modifier
            .then(if (nuvioCNew) Modifier.height(NuvioCHero123.BUTTON) else Modifier) // [fork] round 123
            .then(nuvioCPill?.modifier ?: Modifier) // [fork] pill_focus_growth
            .then(if (enabled) Modifier else Modifier.artworkGlass(tint = Color.Transparent))
            .then(if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier)
            .onFocusChanged {
                if (it.isFocused) {
                    onFocusRestored()
                }
            }
            .onPreviewKeyEvent { event ->
                val native = event.nativeKeyEvent
                if (native.action == AndroidKeyEvent.ACTION_DOWN && native.repeatCount == 0 && isSelectKey(native.keyCode)) {
                    longPressTriggered = false
                }
                if (enabled && onLongPress != null && native.action == AndroidKeyEvent.ACTION_DOWN) {
                    if (native.keyCode == AndroidKeyEvent.KEYCODE_MENU) {
                        longPressTriggered = true
                        if (native.repeatCount == 0) onLongPress()
                        return@onPreviewKeyEvent true
                    }
                }
                if (enabled && onLongPress != null &&
                    longPressKeyTracker.handle(native, ::isSelectKey) {
                        longPressTriggered = true
                        onLongPress()
                    }
                ) {
                    if (native.action == AndroidKeyEvent.ACTION_UP) {
                        longPressTriggered = false
                    }
                    return@onPreviewKeyEvent true
                }

                if (native.action == AndroidKeyEvent.ACTION_UP && longPressTriggered) {
                    if (isSelectOrMenuKey(native.keyCode)) {
                        longPressTriggered = false
                        return@onPreviewKeyEvent true
                    }
                }
                false
            }
            .focusProperties { up = nuvioCUp }
            .then(
                if (text == null) {
                    Modifier.semantics { this.contentDescription = playFallbackLabel }
                } else {
                    Modifier
                }
            ),
        colors = if (nuvioCSecondary) ButtonDefaults.colors(
            containerColor = nuvioCLook?.container ?: NuvioTheme.colors.BackgroundCard,
            focusedContainerColor = nuvioCLook?.focused ?: NuvioTheme.colors.Secondary,
            contentColor = nuvioCLook?.content ?: NuvioTheme.colors.TextPrimary,
            focusedContentColor = nuvioCLook?.focusedContent ?: NuvioTheme.colors.OnSecondary
        ) else ButtonDefaults.colors(
            containerColor = androidx.compose.ui.graphics.Color.White,
            focusedContainerColor = androidx.compose.ui.graphics.Color.White,
            contentColor = androidx.compose.ui.graphics.Color.Black,
            focusedContentColor = androidx.compose.ui.graphics.Color.Black
        ),
        shape = ButtonDefaults.shape(
            shape = RoundedCornerShape(NuvioTheme.spacing.xxl)
        ),
        border = ButtonDefaults.border(
            focusedBorder = Border(
                border = NuvioTheme.focusRing.border(NuvioTheme.spacing.xxs),
                shape = RoundedCornerShape(NuvioTheme.spacing.xxl)
            )
        ),
        scale = nuvioCPill?.scale ?: ButtonDefaults.scale(), // [fork] pill_focus_growth
        contentPadding = NuvioCHeroRow65.pillPadding // [fork] round 65 hero_row_v65
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(NuvioTheme.spacing.sm),
            modifier = Modifier.animateContentSize(
                animationSpec = tween(
                    durationMillis = NuvioMotion.tokens.durations.fast,
                    easing = NuvioMotion.tokens.easings.standard
                )
            )
        ) {
            Icon(
                painter = nuvioCIcon ?: playPainter,
                contentDescription = null,
                modifier = Modifier.size(if (nuvioCNew) (if (nuvioCIcon == null) NuvioCHero123.PLAY_ICON else 17.dp) else 18.dp) // [fork] round 123
            )
            AnimatedVisibility(
                visible = text != null,
                enter = fadeIn(animationSpec = tween(NuvioMotion.tokens.durations.fast)),
                exit = fadeOut(animationSpec = tween(NuvioMotion.tokens.durations.quick))
            ) {
                Text(
                    text = text ?: "",
                    style = if (nuvioCNew) MaterialTheme.typography.labelLarge.copy(fontSize = 13.5.sp, lineHeight = 18.sp, letterSpacing = 0.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Medium).nuvioCStrong126() else MaterialTheme.typography.labelLarge, // [fork] round 123
                    maxLines = if (nuvioCNew) 1 else Int.MAX_VALUE
                )
            }
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class, ExperimentalComposeUiApi::class)
@Composable
private fun ActionIconButtonPainter(
    painter: Painter,
    contentDescription: String,
    onClick: () -> Unit,
    onFocused: () -> Unit = {},
    enabled: Boolean = true
) {
    var nuvioCFocused by remember { mutableStateOf(false) } // [fork] detail_focus_label
    val nuvioCUp = LocalNuvioCHeroUp123.current ?: FocusRequester.Cancel // [fork] round 123
    val nuvioCLook = nuvioCButtonLook123(on = false) // [fork] round 123
    IconButton(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier
            .size(NuvioCHeroRow65.round) // [fork] round 65
            .then(if (nuvioCLook == null) Modifier.artworkGlass() else Modifier) // [fork] round 123: our look keeps its own ground
            .onFocusChanged { state ->
                nuvioCFocused = state.isFocused
                if (state.isFocused) onFocused()
            }
            .nuvioCDetailFocusLabel(nuvioCFocused, contentDescription) // [fork] detail_focus_label
            .focusProperties { up = nuvioCUp },
        colors = IconButtonDefaults.colors(
            containerColor = nuvioCLook?.container ?: artworkContainerColor(),
            focusedContainerColor = nuvioCLook?.focused ?: NuvioTheme.colors.Secondary,
            contentColor = nuvioCLook?.content ?: NuvioTheme.colors.TextPrimary,
            focusedContentColor = nuvioCLook?.focusedContent ?: NuvioTheme.colors.OnSecondary
        ),
        border = IconButtonDefaults.border(
            focusedBorder = Border(
                border = NuvioTheme.focusRing.border(NuvioTheme.spacing.xxs),
                shape = CircleShape
            )
        ),
        shape = IconButtonDefaults.shape(
            shape = CircleShape
        )
    ) {
        Icon(
            painter = painter,
            contentDescription = contentDescription,
            modifier = Modifier.size(NuvioCHeroRow65.glyph) // [fork] round 65
        )
    }
}

@OptIn(ExperimentalTvMaterial3Api::class, ExperimentalComposeUiApi::class)
@Composable
private fun ActionIconButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector? = null,
    painter: Painter? = null,
    contentDescription: String,
    onClick: () -> Unit,
    onLongPress: (() -> Unit)? = null,
    enabled: Boolean = true,
    selected: Boolean = false,
    // When true this icon button is a state toggle (watched/unwatched) and announces itself as
    // such; the library add/remove button is a plain action and leaves this off.
    toggleable: Boolean = false,
    selectedContainerColor: Color = Color(0xFF7CFF9B),
    selectedContentColor: Color = Color.Black,
    onFocused: () -> Unit = {},
    focusRequester: FocusRequester? = null
) {
    var longPressTriggered by remember { mutableStateOf(false) }
    val longPressKeyTracker = rememberLongPressKeyTracker()
    var nuvioCFocused by remember { mutableStateOf(false) } // [fork] detail_focus_label
    val nuvioCUp = LocalNuvioCHeroUp123.current ?: FocusRequester.Cancel // [fork] round 123
    val nuvioCLook = nuvioCButtonLook123(on = selected) // [fork] round 123

    IconButton(
        onClick = {
            if (longPressTriggered) {
                longPressTriggered = false
            } else {
                onClick()
            }
        },
        enabled = enabled,
        modifier = Modifier
            .then(if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier)
            .size(NuvioCHeroRow65.round) // [fork] round 65
            .then(if (selected || nuvioCLook != null) Modifier else Modifier.artworkGlass()) // [fork] round 123: our look keeps its own ground
            .onFocusChanged { state ->
                nuvioCFocused = state.isFocused
                if (state.isFocused) onFocused()
            }
            .nuvioCDetailFocusLabel(nuvioCFocused, contentDescription) // [fork] detail_focus_label
            .onPreviewKeyEvent { event ->
                val native = event.nativeKeyEvent
                if (native.action == AndroidKeyEvent.ACTION_DOWN && native.repeatCount == 0 && isSelectKey(native.keyCode)) {
                    longPressTriggered = false
                }
                if (onLongPress != null && native.action == AndroidKeyEvent.ACTION_DOWN) {
                    if (native.keyCode == AndroidKeyEvent.KEYCODE_MENU) {
                        longPressTriggered = true
                        if (native.repeatCount == 0) onLongPress()
                        return@onPreviewKeyEvent true
                    }
                }
                if (onLongPress != null &&
                    longPressKeyTracker.handle(native, ::isSelectKey) {
                        longPressTriggered = true
                        onLongPress()
                    }
                ) {
                    if (native.action == AndroidKeyEvent.ACTION_UP) {
                        longPressTriggered = false
                    }
                    return@onPreviewKeyEvent true
                }

                if (native.action == AndroidKeyEvent.ACTION_UP && longPressTriggered) {
                    if (isSelectOrMenuKey(native.keyCode)) {
                        longPressTriggered = false
                        return@onPreviewKeyEvent true
                    }
                }
                false
            }
            .focusProperties { up = nuvioCUp }
            .semantics {
                if (toggleable) {
                    role = Role.Checkbox
                    toggleableState = if (selected) ToggleableState.On else ToggleableState.Off
                }
            },
        colors = if (nuvioCLook != null) IconButtonDefaults.colors( // [fork] round 123: the state stays readable under the focus and while a change is being saved
            containerColor = nuvioCLook.container,
            focusedContainerColor = nuvioCLook.focused,
            contentColor = nuvioCLook.content,
            focusedContentColor = nuvioCLook.focusedContent,
            disabledContainerColor = nuvioCLook.container,
            disabledContentColor = nuvioCLook.content
        ) else IconButtonDefaults.colors(
            containerColor = if (selected) selectedContainerColor else artworkContainerColor(),
            focusedContainerColor = NuvioTheme.colors.Secondary,
            contentColor = if (selected) selectedContentColor else NuvioTheme.colors.TextPrimary,
            focusedContentColor = NuvioTheme.colors.OnSecondary
        ),
        border = IconButtonDefaults.border(
            focusedBorder = Border(
                border = NuvioTheme.focusRing.border(NuvioTheme.spacing.xxs),
                shape = CircleShape
            )
        ),
        shape = IconButtonDefaults.shape(
            shape = CircleShape
        )
    ) {
        when {
            painter != null -> Icon(
                painter = painter,
                contentDescription = contentDescription,
                modifier = Modifier.size(NuvioCHeroRow65.glyph) // [fork] round 65
            )
            icon != null -> Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                modifier = Modifier.size(NuvioCHeroRow65.vectorGlyph) // [fork] round 65
            )
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun MetaInfoRow(
    meta: Meta,
    hideImdbRating: Boolean,
    showFullReleaseDate: Boolean = true,
    tmdbRating: Float? = null
) {
    val context = LocalContext.current
    val genresText = remember(meta.genres) {
        meta.genres
            .take(MAX_VISIBLE_HERO_GENRES)
            .joinToString(" · ") { localizedGenreLabel(context, it) }
    }
    val runtimeText = remember(meta.runtime) { meta.runtime?.let { formatRuntime(it) } }
    val yearText = remember(meta.releaseInfo, meta.released, meta.type, showFullReleaseDate) {
        if (showFullReleaseDate && meta.type == ContentType.MOVIE && !com.nuvio.tv.NuvioCFeatures.DETAIL_INFO_BLOCK) { // [fork] detail_info_block: the date moves to the Information block
            meta.released
                ?.let { runCatching { java.time.OffsetDateTime.parse(it).toLocalDate() }.getOrNull() }
                ?.let { val locale = java.util.Locale.getDefault(); java.text.SimpleDateFormat(android.text.format.DateFormat.getBestDateTimePattern(locale, "dMMMMy"), locale).format(java.util.Date(it.atStartOfDay(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli())) }
                ?: formatYearRange(meta.releaseInfo)
        } else {
            formatYearRange(meta.releaseInfo)
        }
    }
    val imdbRating = if (hideImdbRating) null else meta.imdbRating
    val reserveImdbRatingHeight = meta.imdbRating != null
    val shouldShowImdbRating = imdbRating != null
    val shouldShowTmdbRating = tmdbRating != null
    val tmdbModel = remember(context) {
        ImageRequest.Builder(context)
            .data(com.nuvio.tv.R.raw.mdblist_tmdb)
            .build()
    }
    val ageRatingBadge = remember(meta.ageRating) {
        meta.ageRating?.trim()?.takeIf { it.isNotBlank() }
    }
    val isSeries = meta.type == ContentType.SERIES || meta.type == ContentType.TV
    val strStatusEnded = stringResource(if (isSeries) R.string.series_status_ended else R.string.movie_status_ended)
    val strStatusContinuing = stringResource(if (isSeries) R.string.series_status_continuing else R.string.movie_status_continuing)
    val strStatusCurrent = stringResource(if (isSeries) R.string.series_status_current else R.string.movie_status_current)
    val strStatusCancelled = stringResource(if (isSeries) R.string.series_status_cancelled else R.string.movie_status_cancelled)
    val strStatusReleased = stringResource(if (isSeries) R.string.series_status_released else R.string.movie_status_released)
    val strStatusPlanned = stringResource(if (isSeries) R.string.series_status_planned else R.string.movie_status_planned)
    val strStatusRumored = stringResource(if (isSeries) R.string.series_status_rumored else R.string.movie_status_rumored)
    val strStatusInProduction = stringResource(if (isSeries) R.string.series_status_in_production else R.string.movie_status_in_production)
    val strStatusPostProduction = stringResource(if (isSeries) R.string.series_status_post_production else R.string.movie_status_post_production)
    val statusBadge = remember(meta.status, isSeries) {
        when (meta.status?.trim()?.lowercase()) {
            "ended" -> strStatusEnded.uppercase()
            "continuing", "returning series" -> strStatusContinuing.uppercase()
            "current" -> strStatusCurrent.uppercase()
            "cancelled", "canceled" -> strStatusCancelled.uppercase()
            "released" -> strStatusReleased.uppercase()
            "planned" -> strStatusPlanned.uppercase()
            "rumored" -> strStatusRumored.uppercase()
            "in production" -> strStatusInProduction.uppercase()
            "post production" -> strStatusPostProduction.uppercase()
            else -> meta.status?.trim()?.takeIf { it.isNotBlank() }?.uppercase()
        }
    }
    Log.d("HeroBadge", "name=${meta.name} ageRating=${meta.ageRating} status=${meta.status} ageRatingBadge=$ageRatingBadge statusBadge=$statusBadge")
    val secondaryItems = remember(runtimeText, meta.country, meta.language) {
        buildList<String> {
            runtimeText?.takeIf { it.isNotBlank() }?.let { add(it) }
            meta.country?.trim()?.takeIf { it.isNotBlank() }?.let { add(normalizeCountryLabel(it)) }
            meta.language?.trim()?.takeIf { it.isNotBlank() }?.let { add(it.uppercase()) }
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(NuvioTheme.spacing.sm)) {
        // Primary row: Genres, Release, Ratings
        Row(
            modifier = if (reserveImdbRatingHeight) Modifier.height(30.dp) else Modifier,
            horizontalArrangement = Arrangement.spacedBy(NuvioTheme.spacing.md),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (meta.genres.isNotEmpty()) {
                Text(
                    text = genresText,
                    modifier = Modifier.weight(1f, fill = false),
                    style = MaterialTheme.typography.labelLarge,
                    color = NuvioTheme.extendedColors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (yearText != null || shouldShowImdbRating || shouldShowTmdbRating) {
                    MetaInfoDivider()
                }
            }

            yearText?.let { year ->
                Text(
                    text = year,
                    style = MaterialTheme.typography.labelLarge,
                    color = NuvioTheme.extendedColors.textSecondary
                )
                if (shouldShowImdbRating || shouldShowTmdbRating) {
                    MetaInfoDivider()
                }
            }

            imdbRating?.let { rating ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(NuvioTheme.spacing.xs)
                ) {
                    ImdbRatingSourceLabel(
                        logoModifier = Modifier.size(30.dp),
                        textStyle = MaterialTheme.typography.labelLarge,
                        textColor = NuvioTheme.extendedColors.textSecondary
                    )
                    val ratingText = remember(rating) { String.format("%.1f", rating) }
                    Text(
                        text = ratingText,
                        style = MaterialTheme.typography.labelLarge,
                        color = NuvioTheme.extendedColors.textSecondary
                    )
                }
            }

            tmdbRating?.let { rating ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(NuvioTheme.spacing.xs)
                ) {
                    AsyncImage(
                        model = tmdbModel,
                        contentDescription = null,
                        modifier = Modifier.size(NuvioTheme.spacing.xl),
                        contentScale = ContentScale.Fit
                    )
                    val ratingText = remember(rating) { (rating * 10).toInt().toString() }
                    Text(
                        text = ratingText,
                        style = MaterialTheme.typography.labelLarge,
                        color = NuvioTheme.extendedColors.textSecondary
                    )
                }
            }
        }

        // [fork] round 31 detail_next_ep_badge: a show's status badge reads the next episode's countdown when it has a date.
        val nuvioCInfo by NuvioCDetailInfoStore.current.collectAsState()
        val nuvioCCountdown = if (com.nuvio.tv.NuvioCFeatures.DETAIL_NEXT_EP_BADGE && isSeries) {
            nuvioCInfo?.takeIf { it.metaId == meta.id }?.next?.let { nuvioCNextEpisodeBadge(it) }
        } else null
        val nuvioCStatus = nuvioCCountdown ?: statusBadge
        // Secondary row: Runtime, Age Rating, Status, Country, Language
        if (ageRatingBadge != null || nuvioCStatus != null || secondaryItems.isNotEmpty()) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(NuvioTheme.spacing.md),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (ageRatingBadge != null && nuvioCStatus != null) {
                    CombinedMetaBadge(
                        leftText = ageRatingBadge,
                        leftColor = NuvioTheme.colors.TextSecondary,
                        rightText = nuvioCStatus,
                        rightColor = if (nuvioCCountdown != null) NuvioTheme.colors.Secondary else NuvioTheme.colors.TextPrimary // [fork] detail_next_ep_badge
                    )
                } else {
                    ageRatingBadge?.let { badge ->
                        HeroMetaBadge(text = badge)
                    }
                    nuvioCStatus?.let { badge ->
                        HeroMetaBadge(
                            text = badge,
                            contentColor = if (nuvioCCountdown != null) NuvioTheme.colors.Secondary else NuvioTheme.colors.TextPrimary // [fork] detail_next_ep_badge
                        )
                    }
                }
                if ((ageRatingBadge != null || nuvioCStatus != null) && secondaryItems.isNotEmpty()) {
                    MetaInfoDivider()
                }
                secondaryItems.forEachIndexed { index, value ->
                    Text(
                        text = value,
                        style = MaterialTheme.typography.labelMedium,
                        color = NuvioTheme.colors.TextPrimary
                    )
                    if (index < secondaryItems.lastIndex) {
                        MetaInfoDivider()
                    }
                }
            }
        }
    }
}

@Composable
private fun HeroMetaBadge(
    text: String,
    contentColor: Color = NuvioTheme.colors.TextSecondary,
    nuvioCSmall: Boolean = false // [fork] round 44 hero_meta_small: 10 sp chip for the facts line
) {
    Box(
        modifier = Modifier
            .border(
                border = BorderStroke(NuvioTheme.spacing.hairline, contentColor.copy(alpha = 0.55f)),
                shape = RoundedCornerShape(if (nuvioCSmall) 5.dp else 6.dp)
            )
            .padding(horizontal = if (nuvioCSmall) 6.dp else NuvioTheme.spacing.sm, vertical = if (nuvioCSmall) 1.dp else NuvioTheme.spacing.xs),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            style = if (nuvioCSmall) MaterialTheme.typography.labelSmall else MaterialTheme.typography.labelMedium,
            color = contentColor,
            maxLines = 1
        )
    }
}

@Composable
private fun CombinedMetaBadge(
    leftText: String,
    leftColor: Color = NuvioTheme.colors.TextSecondary,
    rightText: String,
    rightColor: Color = NuvioTheme.colors.TextPrimary
) {
    val dividerColor = leftColor.copy(alpha = 0.55f)
    Row(
        modifier = Modifier
            .border(
                border = BorderStroke(NuvioTheme.spacing.hairline, dividerColor),
                shape = RoundedCornerShape(6.dp)
            )
            .padding(horizontal = NuvioTheme.spacing.sm, vertical = NuvioTheme.spacing.xs),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(NuvioTheme.spacing.sm)
    ) {
        Text(
            text = leftText,
            style = MaterialTheme.typography.labelMedium,
            color = leftColor,
            maxLines = 1
        )
        Box(
            modifier = Modifier
                .width(NuvioTheme.spacing.hairline)
                .height(NuvioTheme.spacing.md)
                .background(dividerColor)
        )
        Text(
            text = rightText,
            style = MaterialTheme.typography.labelMedium,
            color = rightColor,
            maxLines = 1
        )
    }
}

private fun normalizeCountryLabel(raw: String): String {
    val displayLocale = Locale.getDefault()
    return raw
        .split(",")
        .joinToString(", ") { part ->
            val code = part.trim()
            if (code.matches(Regex("[A-Za-z]{2}"))) {
                Locale("", code).getDisplayCountry(displayLocale).takeIf { it.isNotBlank() } ?: code
            } else {
                code
            }
        }
}

private fun isSelectKey(keyCode: Int): Boolean {
    return keyCode == AndroidKeyEvent.KEYCODE_DPAD_CENTER ||
        keyCode == AndroidKeyEvent.KEYCODE_ENTER ||
        keyCode == AndroidKeyEvent.KEYCODE_NUMPAD_ENTER
}

private fun isSelectOrMenuKey(keyCode: Int): Boolean {
    return isSelectKey(keyCode) || keyCode == AndroidKeyEvent.KEYCODE_MENU
}


private fun formatYearRange(releaseInfo: String?): String? {
    if (releaseInfo.isNullOrBlank()) return null
    return releaseInfo.trim()
}

/**
 * Null when the runtime is zero or unparseable-as-positive.
 *
 * TMDB answers with runtime 0, not null, for a title whose length it does not know yet, so
 * every branch below could reach the end with a total of zero and render a literal "0m" in the
 * metadata row. The caller already drops a null.
 */
private fun formatRuntime(runtime: String): String? {
    val trimmed = runtime.trim()
    // Already in "Xh Ym" or "Xh" format
    if (trimmed.contains('h') || trimmed.contains('m')) {
        val hours = Regex("(\\d+)\\s*h").find(trimmed)?.groupValues?.get(1)?.toIntOrNull() ?: 0
        val mins = Regex("(\\d+)\\s*m").find(trimmed)?.groupValues?.get(1)?.toIntOrNull() ?: 0
        formatRuntimeMinutes(hours * 60 + mins)?.let { return it }
    }
    // "H:MM" or "HH:MM" format
    if (trimmed.contains(':')) {
        val parts = trimmed.split(':')
        val hours = parts.getOrNull(0)?.toIntOrNull() ?: 0
        val mins = parts.getOrNull(1)?.toIntOrNull() ?: 0
        formatRuntimeMinutes(hours * 60 + mins)?.let { return it }
    }
    // Plain number (minutes)
    val minutes = trimmed.filter { it.isDigit() }.toIntOrNull() ?: return runtime
    return formatRuntimeMinutes(minutes)
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun MetaInfoDivider() {
    Text(
        text = "·",
        style = MaterialTheme.typography.labelLarge,
        color = NuvioTheme.extendedColors.textTertiary
    )
}

/** [fork] round 27 `detail_focus_label`: the focused round button's name, drawn just above it (same text and timing as the player's). */
@Composable
private fun Modifier.nuvioCDetailFocusLabel(focused: Boolean, label: String): Modifier {
    if (focused && com.nuvio.tv.NuvioCFeatures.ARROW_WAITS_141 && com.nuvio.tv.NuvioCFeatures.DETAIL_FOCUS_LABEL) NuvioCArrowWaits141(label) // [fork] round 141
    return nuvioCFocusLabel(focused, label, enabled = com.nuvio.tv.NuvioCFeatures.DETAIL_FOCUS_LABEL, above = !LocalNuvioCHero123.current, osdDim = false) // [fork] round 123: below the button
}

/**
 * [fork] round 43 hero_facts_above: one line under the buttons in place of the two lines under the synopsis.
 * Film: [rating] year · genres · runtime. Show: [rating] years · genres · N seasons [S5 E4 TONIGHT 9:00 PM].
 * The IMDb / TMDB scores official put in the old line come along only when the ratings row above doesn't carry them
 * (no MDBList, e.g. a Nuvio-sync-only profile). Status, countries and language live in the Information block.
 */
/** [fork] round 69 DETAIL_EMPTY_FACTS: true when the round 61 facts line would draw nothing (no age rating, no genres, no seasons). */
internal fun nuvioCHeroFactsEmpty(meta: Meta): Boolean {
    if (!com.nuvio.tv.NuvioCFeatures.HERO_LINES_V61) return false // older lines carry year / runtime
    val isSeries = meta.type == ContentType.SERIES || meta.type == ContentType.TV
    return com.nuvio.tv.core.nuvioc.NuvioCRound69Rules.factsEmpty(
        ageRating = meta.ageRating,
        genreCount = meta.genres.size,
        seasonCount = if (isSeries) meta.videos.mapNotNull { it.season }.filter { it > 0 }.distinct().size else 0
    )
}

@Composable
private fun NuvioCHeroFacts(meta: Meta, hideImdbRating: Boolean, tmdbRating: Float?) {
    val context = LocalContext.current
    val isSeries = meta.type == ContentType.SERIES || meta.type == ContentType.TV
    val v61 = com.nuvio.tv.NuvioCFeatures.HERO_LINES_V61
    val parts = remember(meta.id, meta.genres, meta.runtime, meta.releaseInfo, meta.videos.size) {
        buildList {
            if (!v61) formatYearRange(meta.releaseInfo)?.let { add(it) } // [fork] round 61: year moves under the synopsis
            meta.genres.take(3).takeIf { it.isNotEmpty() }?.joinToString(", ") { localizedGenreLabel(context, it) }?.let { add(it) }
            if (isSeries) {
                val seasons = meta.videos.mapNotNull { it.season }.filter { it > 0 }.distinct().size
                if (seasons > 0) add(context.resources.getQuantityString(R.plurals.nuvio_c_hero_seasons, seasons, seasons))
            } else if (!v61) { // [fork] round 61: runtime moves under the synopsis
                meta.runtime?.let { formatRuntime(it) }?.let { add(it) }
            }
        }
    }
    val chip = meta.ageRating?.trim()?.takeIf { it.isNotBlank() }
    // [fork] round 63 detail_trim_63: with the round 61 lines the countdown lives on the ratings row, so this line doesn't
    // listen to the info store at all (each update used to recompose it)
    val countdown = if (com.nuvio.tv.NuvioCFeatures.DETAIL_TRIM_63 && v61) null else {
        val info by NuvioCDetailInfoStore.current.collectAsState()
        if (com.nuvio.tv.NuvioCFeatures.DETAIL_NEXT_EP_BADGE && isSeries && !v61) { // [fork] round 61: on the ratings row
            info?.takeIf { it.metaId == meta.id }?.next?.let { nuvioCNextEpisodeBadge(it) }
        } else null
    }
    val imdb = if (hideImdbRating || v61) null else meta.imdbRating // [fork] round 61: scores live on the ratings row
    val tmdbShown = tmdbRating.takeIf { !v61 }
    val small = com.nuvio.tv.NuvioCFeatures.HERO_META_SMALL // [fork] round 44: 12 sp, one meta tier with the synopsis
    val textStyle = if (small) MaterialTheme.typography.labelMedium else MaterialTheme.typography.labelLarge
    val textColor = if (small) NuvioTheme.extendedColors.textSecondary.copy(alpha = 0.85f) else NuvioTheme.extendedColors.textSecondary
    Row(
        horizontalArrangement = Arrangement.spacedBy(if (small) 10.dp else NuvioTheme.spacing.md),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.height(if (small) 22.dp else 28.dp)
    ) {
        // [fork] round 60d quality_line_rating: the age rating moves to the line under the synopsis
        val chipShown = v61 || !(com.nuvio.tv.NuvioCFeatures.DETAIL_QUALITY_LINE && com.nuvio.tv.NuvioCFeatures.QUALITY_LINE_RATING)
        if (chipShown) chip?.let { HeroMetaBadge(text = it, nuvioCSmall = small) }
        parts.forEachIndexed { i, part ->
            if (i > 0 || (v61 && chipShown && chip != null && !com.nuvio.tv.NuvioCFeatures.HERO_RHYTHM_V62)) MetaInfoDivider() // [fork] round 61: [rating] • genres • seasons; round 62: no dot after the chip
            Text(
                text = part,
                style = textStyle,
                color = textColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        imdb?.let { rating ->
            if (parts.isNotEmpty()) MetaInfoDivider()
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(NuvioTheme.spacing.xs)) {
                ImdbRatingSourceLabel(
                    logoModifier = Modifier.size(if (small) 22.dp else 26.dp),
                    textStyle = textStyle,
                    textColor = textColor
                )
                Text(String.format("%.1f", rating), style = textStyle, color = textColor)
            }
        }
        tmdbShown?.let { rating ->
            if (parts.isNotEmpty() || imdb != null) MetaInfoDivider()
            Text("TMDB ${(rating * 10).toInt()}", style = textStyle, color = textColor)
        }
        countdown?.let { HeroMetaBadge(text = it, contentColor = NuvioTheme.colors.Secondary, nuvioCSmall = small) }
    }
}

// ---- [fork] round 61 hero_lines_v61 / trailer_block_dim ----

/** A hero button at the block's level over a trailer; back to full while it (or its label) has focus. */
@Composable
private fun NuvioCLift(alpha: () -> Float, content: @Composable () -> Unit) {
    if (!com.nuvio.tv.NuvioCFeatures.TRAILER_BLOCK_DIM) { content(); return }
    var focused by remember { mutableStateOf(false) }
    Box(nuvioCArrive130().onFocusChanged { focused = it.hasFocus }.nuvioCFade { if (focused) 1f else alpha() }) { content() }
}

/** Under the synopsis: year • duration (a show's episode length). */
internal fun nuvioCQualityLead(meta: Meta): String? {
    val year = formatYearRange(meta.releaseInfo)?.let { if (com.nuvio.tv.NuvioCFeatures.QUALITY_LINE_V62) nuvioCYears62(it) else it }
    val runtime = meta.runtime?.let { formatRuntime(it) }?.let { if (com.nuvio.tv.NuvioCFeatures.QUALITY_LINE_V63) nuvioCHrMin(it) else it }
    // round 62: blanks dropped, so a missing runtime never leaves a dangling separator
    return listOfNotNull(year, runtime).map { it.trim() }.filter { it.isNotEmpty() }.joinToString(" \u00B7 ").takeIf { it.isNotBlank() }
}

/** [fork] round 63: 1h 49m reads 1 hr 49 min, 2h reads 2 hr, 24m reads 24 min. */
internal fun nuvioCHrMin(short: String): String =
    short.trim().split(Regex("\\s+")).joinToString(" ") { part ->
        when {
            part.endsWith("h") && part.dropLast(1).all { it.isDigit() } -> part.dropLast(1) + " hr"
            part.endsWith("m") && part.dropLast(1).all { it.isDigit() } -> part.dropLast(1) + " min"
            else -> part
        }
    }

/** [fork] round 62: "2023-" (still running) reads 2023; "2019-2023" reads 2019–2023 with an en dash. */
internal fun nuvioCYears62(raw: String): String {
    val t = raw.trim()
    Regex("^(\\d{4})\\s*[-\u2013\u2014]\\s*$").matchEntire(t)?.let { return it.groupValues[1] }
    Regex("^(\\d{4})\\s*[-\u2013\u2014]\\s*(\\d{4})$").matchEntire(t)?.let { m ->
        val (a, b) = m.destructured
        return if (a == b) a else "$a\u2013$b"
    }
    return t
}

private fun nuvioCHasFallbackRatings(meta: Meta, hideImdbRating: Boolean, tmdbRating: Float?, hasNext: Boolean): Boolean {
    val isSeries = meta.type == ContentType.SERIES || meta.type == ContentType.TV
    return (!hideImdbRating && meta.imdbRating != null) || tmdbRating != null ||
        (isSeries && com.nuvio.tv.NuvioCFeatures.DETAIL_NEXT_EP_BADGE && hasNext)
}

/** Ratings row without MDBList: IMDb and TMDB scores, then the next-episode badge. */
@Composable
private fun NuvioCFallbackRatings(meta: Meta, hideImdbRating: Boolean, tmdbRating: Float?) {
    val small = com.nuvio.tv.NuvioCFeatures.HERO_META_SMALL
    val textStyle = if (small) MaterialTheme.typography.labelMedium else MaterialTheme.typography.labelLarge
    val textColor = if (small) NuvioTheme.extendedColors.textSecondary.copy(alpha = 0.85f) else NuvioTheme.extendedColors.textSecondary
    val imdb = if (hideImdbRating) null else meta.imdbRating
    Row(
        horizontalArrangement = Arrangement.spacedBy(if (small) 10.dp else NuvioTheme.spacing.md),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.height(if (small) 22.dp else 28.dp)
    ) {
        imdb?.let { rating ->
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(NuvioTheme.spacing.xs)) {
                ImdbRatingSourceLabel(logoModifier = Modifier.size(if (small) 22.dp else 26.dp), textStyle = textStyle, textColor = textColor)
                Text(String.format("%.1f", rating), style = textStyle, color = textColor)
            }
        }
        tmdbRating?.let { rating ->
            if (imdb != null) MetaInfoDivider()
            Text("TMDB ${(rating * 10).toInt()}", style = textStyle, color = textColor)
        }
        NuvioCNextEpisodeChip(meta)
    }
}

/** The next-episode countdown (S5 E4 TONIGHT 9:00 PM) for a show, or nothing. */
@Composable
private fun NuvioCNextEpisodeChip(meta: Meta, modifier: Modifier = Modifier) {
    if (!com.nuvio.tv.NuvioCFeatures.DETAIL_NEXT_EP_BADGE) return
    if (!(meta.type == ContentType.SERIES || meta.type == ContentType.TV)) return
    val info by NuvioCDetailInfoStore.current.collectAsState()
    val text = info?.takeIf { it.metaId == meta.id }?.next?.let { nuvioCNextEpisodeBadge(it) } ?: return
    Box(modifier) { HeroMetaBadge(text = text, contentColor = NuvioTheme.colors.Secondary, nuvioCSmall = com.nuvio.tv.NuvioCFeatures.HERO_META_SMALL) }
}

/** [fork] round 66b: details' runtime text (1 hr 49 min) for a raw runtime string, or null. */
internal fun nuvioCRuntimeHrMin(raw: String?): String? =
    raw?.let { formatRuntime(it) }?.takeIf { it.isNotBlank() }?.let { if (com.nuvio.tv.NuvioCFeatures.QUALITY_LINE_V63) nuvioCHrMin(it) else it }

/** [fork] round 66b: details' year text (2019, 2019–2023, 2023 while running) for a raw releaseInfo. */
internal fun nuvioCYearText(releaseInfo: String?): String? =
    formatYearRange(releaseInfo)?.let { if (com.nuvio.tv.NuvioCFeatures.QUALITY_LINE_V62) nuvioCYears62(it) else it }?.takeIf { it.isNotBlank() }

/** [fork] round 66c featured_v66c: the details facts line's age rating chip, exactly as drawn there, for the carousel. */
@Composable
internal fun NuvioCAgeRatingChip(text: String) = HeroMetaBadge(text = text, nuvioCSmall = com.nuvio.tv.NuvioCFeatures.HERO_META_SMALL)

/** [fork] round 66c: the details facts line's text style and colour (genres, seasons), for the carousel. */
@Composable
internal fun nuvioCFactsTextStyle(): Pair<androidx.compose.ui.text.TextStyle, Color> {
    val small = com.nuvio.tv.NuvioCFeatures.HERO_META_SMALL
    return (if (small) MaterialTheme.typography.labelMedium else MaterialTheme.typography.labelLarge) to
        (if (small) NuvioTheme.extendedColors.textSecondary.copy(alpha = 0.85f) else NuvioTheme.extendedColors.textSecondary)
}
