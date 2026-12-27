package com.nuvio.tv.ui.screens.cast

// [fork] Nuvio C round 106 FILMOGRAPHY_106 (canvas "Nuvio C: Round 106", Filmography B): the cast page in the same pattern
// as Library and Explore See all. A smaller photo and a quieter biography on top; Filmography with All / Movies / Shows and
// a Sort pill; one line for the focused title (year, role, the episode for a guest part); bigger posters with no captions.
// The placeholder uses the very same sizes, so nothing jumps when the page fills. Landscape-poster mode keeps official's page.

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.focusGroup
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Border
import androidx.tv.material3.Card
import androidx.tv.material3.CardDefaults
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.nuvio.tv.R
import com.nuvio.tv.core.nuvioc.NuvioCRound106Rules
import com.nuvio.tv.core.nuvioc.NuvioCRound106Rules.FilmSort
import com.nuvio.tv.core.util.firstGraphemeOrNull
import com.nuvio.tv.domain.model.MetaPreview
import com.nuvio.tv.domain.model.PersonDetail
import com.nuvio.tv.ui.components.GridContentCard
import com.nuvio.tv.ui.components.PosterCardDefaults
import com.nuvio.tv.ui.components.PosterCardStyle
import com.nuvio.tv.ui.components.nuvioCGlideExit107
import com.nuvio.tv.ui.components.nuvioCPageSide105
import com.nuvio.tv.ui.components.rememberShimmerBrush
import com.nuvio.tv.ui.screens.detail.requestFocusAfterFrames
import com.nuvio.tv.ui.screens.library.LibraryDropdownPicker
import com.nuvio.tv.ui.screens.library.LibraryOption
import com.nuvio.tv.ui.screens.library.NUVIO_C_BAR_PILL_95
import com.nuvio.tv.ui.screens.library.NuvioCFocusedTitle106
import com.nuvio.tv.ui.theme.NuvioTheme
import com.nuvio.tv.ui.util.contentTextDirection
import com.nuvio.tv.ui.util.isRtlLayout
import com.nuvio.tv.ui.util.nuvioCRowEdge
import com.nuvio.tv.ui.util.nuvioCRowThrottle
import kotlinx.coroutines.launch

private val V108 get() = com.nuvio.tv.NuvioCFeatures.FILMOGRAPHY_108 && com.nuvio.tv.NuvioCFeatures.FILMOGRAPHY_107 // [fork] round 108
private val PHOTO_W get() = if (V108) 127.dp else 100.dp
private val PHOTO_H get() = if (V108) 190.dp else 150.dp
/** Round 108: how much the photo grows while the biography is open. */
private const val PHOTO_GROW_108 = 0.18f
private val V107 get() = com.nuvio.tv.NuvioCFeatures.FILMOGRAPHY_107 // [fork] round 107
/** Round 128 FILMOGRAPHY_SLIM_128: lower tabs, tighter lines, and the room they leave goes to the posters. */
private val SLIM get() = com.nuvio.tv.NuvioCFeatures.FILMOGRAPHY_SLIM_128 && V108
private val SLIM_TAB = 28.dp
private val POSTER_W get() = if (SLIM) 149.dp else if (V107) 136.dp else 150.dp
private val POSTER_H get() = if (SLIM) 224.dp else if (V107) 204.dp else 225.dp
private val PAGE_TOP = 22.dp
private const val OPEN_MS_108 = 360

@Composable
private fun CastAccent106() {
    val accent = NuvioTheme.colors.Secondary
    val rtl = isRtlLayout()
    val brush = remember(accent) {
        Brush.horizontalGradient(
            0.0f to accent.copy(alpha = 0.22f), 0.12f to accent.copy(alpha = 0.15f), 0.28f to accent.copy(alpha = 0.08f),
            0.45f to accent.copy(alpha = 0.03f), 0.60f to Color.Transparent
        )
    }
    Box(Modifier.fillMaxSize().then(if (rtl) Modifier.graphicsLayer { scaleX = -1f } else Modifier).drawBehind { drawRect(brush) })
}

@OptIn(ExperimentalTvMaterial3Api::class, ExperimentalComposeUiApi::class)
@Composable
internal fun NuvioCCastContent106(
    whole: PersonDetail,
    viewModel: CastDetailViewModel,
    bornLine: String?,
    isBiographyExpanded: Boolean,
    onBiographyExpandedChange: (Boolean) -> Unit,
    onNavigateToDetail: (itemId: String, itemType: String, addonBaseUrl: String?) -> Unit,
    posterCardCornerRadiusDp: Int,
    isItemWatched: (MetaPreview) -> Boolean
) {
    // [fork] round 107 FILMOGRAPHY_ROLES_107: the page as one role; people with one kind of work have no roles and see it as before
    var roleName by rememberSaveable(whole.tmdbId) { mutableStateOf(whole.nuvioCRole) }
    val person = remember(whole, roleName) { whole.nuvioCAs(roleName) }
    LaunchedEffect(roleName) { viewModel.nuvioCShowRole(roleName) }
    val credits = remember(person) { (person.movieCredits + person.tvCredits).distinctBy { it.type to it.id } }
    val hasMovies = remember(credits) { credits.any { it.apiType == "movie" } }
    val hasShows = remember(credits) { credits.any { it.apiType != "movie" } }
    val counts = remember(credits) { credits.count { it.apiType == "movie" }.let { m -> mapOf(NuvioCFilmographyFilter.MOVIES to m, NuvioCFilmographyFilter.SHOWS to credits.size - m) } }
    var filterName by rememberSaveable(person.tmdbId) { mutableStateOf(NuvioCFilmographyFilter.ALL.name) }
    var sortName by rememberSaveable(person.tmdbId) { mutableStateOf(FilmSort.NEWEST.name) }
    val filter = if (hasMovies && hasShows) NuvioCFilmographyFilter.valueOf(filterName) else NuvioCFilmographyFilter.ALL // a role may have only films
    val sort = FilmSort.valueOf(sortName)
    val shown = remember(credits, filter, sort) {
        NuvioCRound106Rules.sortFilms(nuvioCFilterCredits(credits, filter), sort) { item ->
            val k = nuvioCKey(item)
            NuvioCRound106Rules.FilmKey(item.name, person.nuvioCDates[k] ?: item.releaseInfo, person.nuvioCVotes[k] ?: 0, item.imdbRating)
        }
    }
    val focusedItem = remember { mutableStateOf<MetaPreview?>(null) }
    var lastOpened by rememberSaveable(person.tmdbId) { mutableStateOf<String?>(null) }
    var truncated by rememberSaveable(person.tmdbId) { mutableStateOf(false) }
    val pillFocus = remember { NuvioCFilmographyFilter.entries.associateWith { FocusRequester() } }
    val sortFocus = remember { FocusRequester() }
    val showTabs = hasMovies && hasShows
    val photoFocus = remember { FocusRequester() }
    val open108 = animateFloatAsState(if (isBiographyExpanded) 1f else 0f, tween(OPEN_MS_108, easing = FastOutSlowInEasing), label = "biography108") // [fork] round 108
    val firstPoster = remember { FocusRequester() }
    // Closing the biography brings focus back to the photo it was opened from; the first visit goes to a poster.
    var placed by remember { mutableStateOf(false) }

    Box(Modifier.fillMaxSize().background(NuvioTheme.colors.Background)) {
        CastAccent106()
        Column(Modifier.fillMaxSize().padding(top = PAGE_TOP)) {
            if (V108) Spacer(Modifier.height(PHOTO_H)) // the top of the page is drawn over this column, so opening it moves nothing
            else CastHero106(
                person = person,
                bornLine = bornLine,
                expanded = isBiographyExpanded,
                canOpen = isBiographyExpanded || truncated,
                photoFocus = photoFocus,
                onTruncated = { truncated = it },
                onPhoto = { onBiographyExpandedChange(!isBiographyExpanded) },
                modifier = if (isBiographyExpanded) Modifier.weight(1f) else Modifier.height(PHOTO_H)
            )
            if (credits.isEmpty() || (isBiographyExpanded && !V107)) return@Column
            CastFilms108(isBiographyExpanded, open108) {
            // [fork] round 107 FILMOGRAPHY_107: opening the biography slides the filmography away as the text grows into its
            // place, and closing it brings it back the same way (round 106 switched between the two at once).
            Row(
                Modifier.fillMaxWidth().padding(start = nuvioCPageSide105, end = nuvioCPageSide105, top = if (SLIM) 10.dp else 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(if (SLIM) 3.dp else 6.dp)
            ) {
                Text(
                    stringResource(R.string.cast_detail_filmography), style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold, color = NuvioTheme.colors.TextPrimary, modifier = Modifier.padding(end = 10.dp)
                )
                if (showTabs) NuvioCFilmographyFilter.entries.forEach { f ->
                    CastPill106(
                        label = when (f) {
                            NuvioCFilmographyFilter.ALL -> stringResource(R.string.cast_detail_filter_all)
                            NuvioCFilmographyFilter.MOVIES -> stringResource(R.string.type_movies)
                            NuvioCFilmographyFilter.SHOWS -> stringResource(R.string.nuvio_c_filmo_shows)
                        } + (counts[f]?.takeIf { com.nuvio.tv.NuvioCFeatures.FILMOGRAPHY_COUNTS_110 }?.let { " $it" } ?: ""), // [fork] round 110
                        selected = f == filter,
                        onClick = { filterName = f.name },
                        modifier = Modifier.focusRequester(pillFocus.getValue(f))
                    )
                }
                Spacer(Modifier.weight(1f))
                if (whole.nuvioCRoles.isNotEmpty()) {
                    var rolesOpen by remember { mutableStateOf(false) }
                    val names = whole.nuvioCRoles.associate { it.role to castRoleLabel107(it.role) }
                    LibraryDropdownPicker(
                        modifier = Modifier.padding(end = if (SLIM) 3.dp else 0.dp).width(IntrinsicSize.Max),
                        compact = true, slim = SLIM,
                        title = stringResource(R.string.nuvio_c_filmo_role),
                        value = names[roleName].orEmpty(),
                        selectedValue = roleName.orEmpty(),
                        expanded = rolesOpen,
                        options = whole.nuvioCRoles.map { LibraryOption("${names[it.role]} · ${it.count}", it.role) },
                        onExpandedChange = { rolesOpen = it },
                        onSelect = { rolesOpen = false; roleName = it.value }
                    )
                }
                if (credits.size > 1) {
                    var sortOpen by remember { mutableStateOf(false) }
                    val labels = FilmSort.entries.associateWith { filmSortLabel106(it) }
                    LibraryDropdownPicker(
                        modifier = Modifier.width(IntrinsicSize.Max).focusRequester(sortFocus), // its card fills its box
                        compact = true, slim = SLIM,
                        title = stringResource(R.string.library_filter_sort),
                        value = labels.getValue(sort),
                        selectedValue = sort.name,
                        expanded = sortOpen,
                        options = FilmSort.entries.map { LibraryOption(labels.getValue(it), it.name) },
                        onExpandedChange = { sortOpen = it },
                        onSelect = { sortOpen = false; sortName = it.value }
                    )
                }
            }

            val episodes by viewModel.nuvioCEpisodes.collectAsState()
            val info: @Composable (MetaPreview) -> String? = { item -> filmInfo106(person, item, episodes) }
            Box(Modifier.fillMaxWidth().padding(start = nuvioCPageSide105, end = nuvioCPageSide105, top = if (SLIM) 4.dp else 8.dp)) {
                FocusedFilm106(focusedItem.value, info)
            }

            key(filter, sort, roleName) {
                val listState = rememberLazyListState()
                val back = remember { NuvioCBackToFirstState() }
                NuvioCBackToFirst(back, listState, firstPoster)
                val returnFocus = remember { FocusRequester() }
                val returnIndex = remember { shown.indexOfFirst { film106Key(it) == lastOpened }.takeIf { it > 0 } }
                LaunchedEffect(Unit) {
                    if (placed) return@LaunchedEffect
                    placed = true
                    if (returnIndex != null) {
                        runCatching { listState.scrollToItem(returnIndex) }
                        returnFocus.requestFocusAfterFrames()
                    } else firstPoster.requestFocusAfterFrames()
                }
                val upTarget = if (showTabs) pillFocus.getValue(filter) else if (credits.size > 1) sortFocus else FocusRequester.Default
                val style = remember(posterCardCornerRadiusDp) {
                    PosterCardStyle(
                        width = POSTER_W, height = POSTER_H, cornerRadius = posterCardCornerRadiusDp.dp,
                        focusedBorderWidth = PosterCardDefaults.Style.focusedBorderWidth, focusedScale = PosterCardDefaults.Style.focusedScale
                    )
                }
                com.nuvio.tv.ui.components.NuvioCGlideRow107(nuvioCPageSide105) { // [fork] round 107 FOCUS_GLIDE_MORE_107
                LazyRow(
                    state = listState,
                    modifier = Modifier.nuvioCRowThrottle().nuvioCGlideExit107().fillMaxWidth().then(back.rowModifier()).focusRestorer { firstPoster },
                    contentPadding = PaddingValues(start = nuvioCPageSide105, end = nuvioCPageSide105, top = if (SLIM) 8.dp else 10.dp, bottom = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    itemsIndexed(shown, key = { _, item -> film106Key(item) }) { index, item ->
                        GridContentCard(
                            item = item,
                            posterCardStyle = style,
                            showLabel = item.poster.isNullOrBlank(),
                            isWatched = isItemWatched(item),
                            focusRequester = when (index) { 0 -> firstPoster; returnIndex -> returnFocus; else -> null },
                            modifier = Modifier.nuvioCRowEdge(index == 0).focusProperties { up = upTarget },
                            onFocused = {
                                back.focusedIndex = index
                                focusedItem.value = item
                                viewModel.nuvioCOnFilmFocused(nuvioCKey(item))
                            },
                            onClick = {
                                lastOpened = film106Key(item)
                                onNavigateToDetail(item.id, item.apiType, null)
                            },
                            onLongPress = { viewModel.posterOptions.show(item, null) }
                        )
                    }
                }
                }
            }
            } // CastFilms108
        }
        if (V108) CastHero108(
            person = person, bornLine = bornLine, expanded = isBiographyExpanded, canOpen = isBiographyExpanded || truncated, open = open108,
            photoFocus = photoFocus, onTruncated = { truncated = it }, onPhoto = { onBiographyExpandedChange(!isBiographyExpanded) }
        )
    }
}

/**
 * The filmography half of the page. Round 108: it stays laid out while the biography is open and is only drawn lower and
 * fainter (round 107 squeezed it away, which laid out every poster again on every frame). Focus can't enter it meanwhile.
 */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun CastFilms108(biographyOpen: Boolean, open: State<Float>, content: @Composable () -> Unit) {
    if (V108) {
        val shut by rememberUpdatedState(biographyOpen)
        Column(
            Modifier.fillMaxWidth()
                .graphicsLayer {
                    alpha = (1f - open.value * 1.6f).coerceIn(0f, 1f)
                    translationY = open.value * 56.dp.toPx()
                }
                .focusProperties { onEnter = { if (shut) cancelFocusChange() } }
                .focusGroup()
        ) { content() }
        return
    }
    AnimatedVisibility(
        visible = !biographyOpen,
        enter = if (V107) expandVertically(tween(320, easing = FastOutSlowInEasing), expandFrom = Alignment.Top) + fadeIn(tween(260, delayMillis = 60)) else EnterTransition.None,
        exit = if (V107) shrinkVertically(tween(320, easing = FastOutSlowInEasing), shrinkTowards = Alignment.Top) + fadeOut(tween(180)) else ExitTransition.None
    ) { Column(Modifier.fillMaxWidth()) { content() } }
}

/**
 * [fork] round 108 FILMOGRAPHY_108: photo, name and biography. Opening the biography changes drawing only: the photo grows from
 * its corner, the words move aside for it, and the rest of the text is uncovered downwards from the lines already there.
 */
@OptIn(ExperimentalTvMaterial3Api::class, ExperimentalComposeUiApi::class)
@Composable
private fun CastHero108(
    person: PersonDetail, bornLine: String?, expanded: Boolean, canOpen: Boolean, open: State<Float>,
    photoFocus: FocusRequester, onTruncated: (Boolean) -> Unit, onPhoto: () -> Unit
) {
    val scroll = rememberScrollState()
    val scope = rememberCoroutineScope()
    var wasExpanded by remember { mutableStateOf(false) }
    LaunchedEffect(expanded) {
        if (expanded || wasExpanded) photoFocus.requestFocusAfterFrames()
        if (!expanded && scroll.value > 0) scroll.animateScrollTo(0, tween(OPEN_MS_108 / 2))
        wasExpanded = expanded
    }
    val rtl = isRtlLayout()
    val step = with(LocalDensity.current) { 80.dp.toPx() }
    val whole by remember { derivedStateOf { open.value > 0f } }
    val shortHeight = remember { intArrayOf(0) }
    Row(Modifier.fillMaxSize().padding(start = nuvioCPageSide105, end = nuvioCPageSide105, top = PAGE_TOP), verticalAlignment = Alignment.Top) {
        val shape = RoundedCornerShape(10.dp)
        Card(
            onClick = { if (canOpen) onPhoto() },
            modifier = Modifier
                .graphicsLayer {
                    val s = 1f + PHOTO_GROW_108 * open.value
                    scaleX = s; scaleY = s
                    transformOrigin = androidx.compose.ui.graphics.TransformOrigin(if (rtl) 1f else 0f, 0f)
                }
                .size(PHOTO_W, PHOTO_H)
                .focusRequester(photoFocus)
                .focusProperties { canFocus = canOpen }
                .onPreviewKeyEvent { event ->
                    if (!expanded || event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                    when (event.key) {
                        Key.DirectionDown -> { if (scroll.value < scroll.maxValue) scope.launch { scroll.animateScrollBy(step) }; true }
                        Key.DirectionUp -> { if (scroll.value > 0) scope.launch { scroll.animateScrollBy(-step) }; true }
                        else -> false
                    }
                },
            shape = CardDefaults.shape(shape),
            scale = CardDefaults.scale(focusedScale = 1f, pressedScale = 1f),
            colors = CardDefaults.colors(containerColor = NuvioTheme.colors.SurfaceVariant, focusedContainerColor = NuvioTheme.colors.SurfaceVariant),
            border = CardDefaults.border(
                border = Border(BorderStroke(NuvioTheme.spacing.hairline, NuvioTheme.colors.Border), shape = shape),
                focusedBorder = Border(NuvioTheme.focusRing.border(NuvioTheme.spacing.xxs), shape = shape)
            )
        ) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                val photo = person.profilePhoto
                if (photo.isNullOrBlank()) {
                    Text(person.name.firstGraphemeOrNull()?.uppercase() ?: "?", style = MaterialTheme.typography.displayMedium, color = NuvioTheme.colors.TextTertiary)
                } else {
                    val context = LocalContext.current
                    val density = LocalDensity.current
                    val model = remember(photo, density) { // sharp at its larger size too
                        ImageRequest.Builder(context).data(photo).crossfade(true)
                            .size(with(density) { (PHOTO_W * (1f + PHOTO_GROW_108)).roundToPx() }, with(density) { (PHOTO_H * (1f + PHOTO_GROW_108)).roundToPx() }).build()
                    }
                    AsyncImage(model = model, contentDescription = person.name, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                }
            }
        }
        Column(
            Modifier.weight(1f).padding(start = 22.dp).graphicsLayer {
                translationX = open.value * PHOTO_GROW_108 * PHOTO_W.toPx() * (if (rtl) -1f else 1f)
            }
        ) {
            Text(
                person.name,
                style = MaterialTheme.typography.headlineMedium.copy(textDirection = person.name.contentTextDirection()),
                color = NuvioTheme.colors.TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis
            )
            if (!bornLine.isNullOrBlank()) Text(
                bornLine, style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.5.sp), color = NuvioTheme.colors.TextPrimary.copy(alpha = 0.78f),
                maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 3.dp)
            )
            person.biography?.let { bio ->
                val style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp, lineHeight = 19.sp, textDirection = bio.contentTextDirection())
                if (expanded || whole) {
                    Box(Modifier.fillMaxWidth().weight(1f).padding(top = 8.dp).drawWithContent {
                        val from = shortHeight[0].toFloat().coerceAtMost(size.height)
                        clipRect(bottom = from + (size.height - from) * open.value) { this@drawWithContent.drawContent() }
                    }.verticalScroll(scroll)) {
                        Text(bio, style = style, color = NuvioTheme.colors.TextSecondary, modifier = Modifier.widthIn(max = 700.dp))
                    }
                    Text(
                        stringResource(R.string.hero_synopsis_dismiss_hint), style = MaterialTheme.typography.bodySmall, color = NuvioTheme.colors.TextTertiary,
                        modifier = Modifier.padding(top = 8.dp, bottom = 24.dp).graphicsLayer { alpha = open.value }
                    )
                } else Text(
                    bio, style = style, color = NuvioTheme.colors.TextSecondary, maxLines = 6, overflow = TextOverflow.Ellipsis,
                    onTextLayout = { shortHeight[0] = it.size.height; onTruncated(it.hasVisualOverflow) },
                    modifier = Modifier.padding(top = 8.dp).widthIn(max = 700.dp)
                )
            }
        }
    }
}

private fun film106Key(item: MetaPreview): String = "${item.apiType}:${item.id}"

/** The focused title's line in its own scope, so moving along the row redraws this line only. */
@Composable
private fun FocusedFilm106(item: MetaPreview?, info: @Composable (MetaPreview) -> String?) {
    val details = item?.let { info(it) }
    if (V108) { // [fork] round 108: the title in the accent colour, its year and episodes clear, the role quieter
        Row(Modifier.fillMaxWidth().height(NUVIO_C_BAR_PILL_95 - 6.dp), verticalAlignment = Alignment.CenterVertically) {
            if (item != null) {
                Text(item.name, style = MaterialTheme.typography.titleLarge.copy(fontSize = 19.sp), fontWeight = FontWeight.SemiBold, color = NuvioTheme.colors.Secondary,
                    maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false).alignByBaseline())
                if (details != null) {
                    val fact = NuvioTheme.colors.TextPrimary.copy(alpha = 0.9f)
                    val quiet = NuvioTheme.colors.TextSecondary
                    val text = remember(details, fact, quiet) {
                        androidx.compose.ui.text.buildAnnotatedString {
                            com.nuvio.tv.core.nuvioc.NuvioCRound108Rules.filmInfoParts(details).forEachIndexed { i, (part, isFact) ->
                                if (i > 0) { pushStyle(androidx.compose.ui.text.SpanStyle(color = quiet.copy(alpha = 0.6f))); append(" · "); pop() }
                                pushStyle(androidx.compose.ui.text.SpanStyle(color = if (isFact) fact else quiet)); append(part); pop()
                            }
                        }
                    }
                    Text(text, style = MaterialTheme.typography.bodyMedium, maxLines = 1, modifier = Modifier.padding(start = 12.dp).alignByBaseline())
                }
            }
        }
        return
    }
    NuvioCFocusedTitle106({ item?.let { it.name to details } }, Modifier.fillMaxWidth())
}

/** "2019 · as Detective Mori · S1 E3". A guest part names its episodes when TMDB lists them all, else how many there were. */
@Composable
private fun filmInfo106(person: PersonDetail, item: MetaPreview, episodes: Map<String, String>): String? {
    val k = nuvioCKey(item)
    val role = nuvioCRoleLine(person.nuvioCRoleLines, item)?.let { if (it in person.nuvioCJobLabels) it else stringResource(R.string.nuvio_c_filmo_as, it) }
        ?.let { r -> person.nuvioCAlsoJobs[k]?.let { "$r · $it" } ?: r } // [fork] round 107
    val count = person.nuvioCEpisodeCounts[k]?.takeIf { it > 0 }
    val part = episodes[k] ?: count?.let { pluralStringResource(R.plurals.nuvio_c_filmo_episodes, it, it) }
    return listOfNotNull(item.releaseInfo?.take(4)?.takeIf { it.isNotBlank() }, role, part).joinToString(" · ").ifBlank { null }
}

@Composable
private fun castRoleLabel107(role: String): String = stringResource(
    when (role) {
        com.nuvio.tv.core.tmdb.NuvioCFilmography.ROLE_ACTING -> R.string.nuvio_c_filmo_acting
        com.nuvio.tv.core.tmdb.NuvioCFilmography.ROLE_DIRECTING -> R.string.nuvio_c_filmo_directing
        com.nuvio.tv.core.tmdb.NuvioCFilmography.ROLE_WRITING -> R.string.nuvio_c_filmo_writing
        com.nuvio.tv.core.tmdb.NuvioCFilmography.ROLE_CREATING -> R.string.nuvio_c_filmo_created
        else -> R.string.nuvio_c_filmo_everything
    }
)

@Composable
private fun filmSortLabel106(sort: FilmSort): String = stringResource(
    when (sort) {
        FilmSort.NEWEST -> R.string.nuvio_c_filmo_newest
        FilmSort.OLDEST -> R.string.nuvio_c_filmo_oldest
        FilmSort.BEST_KNOWN -> R.string.nuvio_c_filmo_best_known
        FilmSort.HIGHEST -> R.string.nuvio_c_filmo_highest
        FilmSort.A_TO_Z -> R.string.nuvio_c_filmo_az
    }
)

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun CastPill106(label: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier) {
    Surface(
        onClick = onClick,
        modifier = modifier.height(if (SLIM) SLIM_TAB else NUVIO_C_BAR_PILL_95 - 4.dp),
        shape = ClickableSurfaceDefaults.shape(RoundedCornerShape(50)),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1f),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = if (selected) Color.White.copy(alpha = 0.92f) else Color.Transparent,
            contentColor = if (selected) Color.Black else NuvioTheme.colors.TextPrimary,
            focusedContainerColor = Color.White,
            focusedContentColor = Color.Black
        ),
        border = ClickableSurfaceDefaults.border(
            focusedBorder = Border(border = NuvioTheme.focusRing.border(2.dp), shape = RoundedCornerShape(50))
        )
    ) {
        Box(Modifier.height(if (SLIM) SLIM_TAB else NUVIO_C_BAR_PILL_95 - 4.dp).padding(horizontal = if (SLIM) 11.dp else 16.dp), contentAlignment = Alignment.Center) {
            Text(label, style = MaterialTheme.typography.labelLarge.let { if (SLIM) it.copy(fontSize = 12.sp) else it }, fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal, maxLines = 1)
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun CastHero106(
    person: PersonDetail,
    bornLine: String?,
    expanded: Boolean,
    canOpen: Boolean,
    photoFocus: FocusRequester,
    onTruncated: (Boolean) -> Unit,
    onPhoto: () -> Unit,
    modifier: Modifier
) {
    val scroll = rememberScrollState()
    val scope = rememberCoroutineScope()
    var wasExpanded by remember { mutableStateOf(false) }
    LaunchedEffect(expanded) {
        if (expanded) scroll.scrollTo(0)
        if (expanded || wasExpanded) photoFocus.requestFocusAfterFrames()
        wasExpanded = expanded
    }
    val step = with(LocalDensity.current) { 80.dp.toPx() }
    Row(modifier.fillMaxWidth().padding(horizontal = nuvioCPageSide105), verticalAlignment = Alignment.Top) {
        val shape = RoundedCornerShape(10.dp)
        Card(
            onClick = { if (canOpen) onPhoto() },
            modifier = Modifier.size(PHOTO_W, PHOTO_H)
                .focusRequester(photoFocus)
                .focusProperties { canFocus = canOpen }
                .onPreviewKeyEvent { event ->
                    if (!expanded || event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                    when (event.key) {
                        Key.DirectionDown -> { if (scroll.value < scroll.maxValue) scope.launch { scroll.animateScrollBy(step) }; true }
                        Key.DirectionUp -> { if (scroll.value > 0) scope.launch { scroll.animateScrollBy(-step) }; true }
                        else -> false
                    }
                },
            shape = CardDefaults.shape(shape),
            scale = CardDefaults.scale(focusedScale = 1f, pressedScale = 1f),
            colors = CardDefaults.colors(containerColor = NuvioTheme.colors.SurfaceVariant, focusedContainerColor = NuvioTheme.colors.SurfaceVariant),
            border = CardDefaults.border(
                border = Border(BorderStroke(NuvioTheme.spacing.hairline, NuvioTheme.colors.Border), shape = shape),
                focusedBorder = Border(NuvioTheme.focusRing.border(NuvioTheme.spacing.xxs), shape = shape)
            )
        ) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                val photo = person.profilePhoto
                if (photo.isNullOrBlank()) {
                    Text(person.name.firstGraphemeOrNull()?.uppercase() ?: "?", style = MaterialTheme.typography.displayMedium, color = NuvioTheme.colors.TextTertiary)
                } else {
                    val context = LocalContext.current
                    val density = LocalDensity.current
                    val model = remember(photo, density) {
                        ImageRequest.Builder(context).data(photo).crossfade(true)
                            .size(with(density) { PHOTO_W.roundToPx() }, with(density) { PHOTO_H.roundToPx() }).build()
                    }
                    AsyncImage(model = model, contentDescription = person.name, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                }
            }
        }
        Column(Modifier.weight(1f).padding(start = 22.dp)) {
            Text(
                person.name,
                style = MaterialTheme.typography.headlineMedium.copy(fontSize = if (com.nuvio.tv.NuvioCFeatures.PAGE_TITLE_LOOK_107) 24.sp else 26.sp, textDirection = person.name.contentTextDirection()),
                color = NuvioTheme.colors.TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis
            )
            if (!bornLine.isNullOrBlank()) Text(
                bornLine, style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.5.sp), color = NuvioTheme.colors.TextPrimary.copy(alpha = 0.78f),
                maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 4.dp)
            )
            person.biography?.let { bio ->
                val bioStyle = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp, lineHeight = 17.5.sp, textDirection = bio.contentTextDirection())
                if (expanded) {
                    Box(Modifier.fillMaxWidth().weight(1f).padding(top = 8.dp).verticalScroll(scroll)) {
                        Text(bio, style = if (V107) bioStyle else bioStyle.copy(fontSize = 14.sp, lineHeight = 21.sp), color = NuvioTheme.colors.TextSecondary, modifier = Modifier.widthIn(max = 700.dp))
                    }
                    Text(
                        stringResource(R.string.hero_synopsis_dismiss_hint), style = MaterialTheme.typography.bodySmall,
                        color = NuvioTheme.colors.TextTertiary, modifier = Modifier.padding(top = 8.dp, bottom = 24.dp)
                    )
                } else Text(
                    bio, style = bioStyle, color = NuvioTheme.colors.TextSecondary, maxLines = 4, overflow = TextOverflow.Ellipsis,
                    onTextLayout = { onTruncated(it.hasVisualOverflow) },
                    modifier = Modifier.padding(top = 8.dp).widthIn(max = 700.dp)
                )
            }
        }
    }
}

/** The page before it has loaded: the same sizes and lines as the real one. */
@Composable
internal fun NuvioCCastSkeleton106(personName: String) {
    val shimmer = rememberShimmerBrush()
    val line = RoundedCornerShape(4.dp)
    Box(Modifier.fillMaxSize().background(NuvioTheme.colors.Background)) {
        CastAccent106()
        Column(Modifier.fillMaxSize().padding(start = nuvioCPageSide105, top = PAGE_TOP)) {
            Row(Modifier.fillMaxWidth().height(PHOTO_H).padding(end = nuvioCPageSide105)) {
                Box(Modifier.size(PHOTO_W, PHOTO_H).clip(RoundedCornerShape(10.dp)).background(shimmer))
                Column(Modifier.weight(1f).padding(start = 22.dp)) {
                    Text(personName, style = MaterialTheme.typography.headlineMedium.copy(fontSize = if (com.nuvio.tv.NuvioCFeatures.PAGE_TITLE_LOOK_107) 24.sp else 26.sp), color = NuvioTheme.colors.TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Box(Modifier.padding(top = 8.dp).width(260.dp).height(11.dp).clip(line).background(shimmer))
                    (if (V108) listOf(690, 670, 680, 685, 660, 430) else listOf(690, 670, 680, 430)).forEachIndexed { i, w ->
                        Box(Modifier.padding(top = if (i == 0) 15.dp else 7.dp).width(w.dp).height(10.dp).clip(line).background(shimmer))
                    }
                }
            }
            // [fork] round 129 FILMOGRAPHY_WAIT_129: the very numbers of the loaded page
            val slim = SLIM && com.nuvio.tv.NuvioCFeatures.FILMOGRAPHY_WAIT_129
            Row(
                Modifier.fillMaxWidth().padding(top = if (slim) 10.dp else 14.dp, end = nuvioCPageSide105).height(if (slim) SLIM_TAB else NUVIO_C_BAR_PILL_95),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(stringResource(R.string.cast_detail_filmography), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = NuvioTheme.colors.TextPrimary, modifier = Modifier.padding(end = 10.dp))
                if (slim) {
                    val pill = RoundedCornerShape(50)
                    listOf(44, 82, 72).forEach { Box(Modifier.size(it.dp, SLIM_TAB).clip(pill).background(shimmer)) }
                    Spacer(Modifier.weight(1f))
                    Box(Modifier.size(112.dp, SLIM_TAB).clip(pill).background(shimmer))
                }
            }
            if (slim) {
                Box(Modifier.padding(top = 4.dp).height(NUVIO_C_BAR_PILL_95 - 6.dp), contentAlignment = Alignment.CenterStart) { Box(Modifier.size(230.dp, 15.dp).clip(line).background(shimmer)) }
                Spacer(Modifier.height(8.dp))
            } else Spacer(Modifier.height(8.dp + NUVIO_C_BAR_PILL_95 - 6.dp + 10.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp), userScrollEnabled = false) {
                items(6) { Box(Modifier.size(POSTER_W, POSTER_H).clip(RoundedCornerShape(10.dp)).background(shimmer)) }
            }
        }
    }
}
