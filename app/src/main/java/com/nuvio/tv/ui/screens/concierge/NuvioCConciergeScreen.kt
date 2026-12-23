@file:OptIn(androidx.tv.material3.ExperimentalTvMaterial3Api::class)

package com.nuvio.tv.ui.screens.concierge

// [fork] Nuvio C round 109 CONCIERGE_109: the Concierge page. Home's own hero and rows with a slim header on top
// (Movies / Shows, the steer pills, Another five), so focus, glide, scrolling and coming back work as on Home.

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.focusGroup
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.tv.material3.Button
import androidx.tv.material3.ButtonDefaults
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.nuvio.tv.LocalContentFocusRequester
import com.nuvio.tv.R
import com.nuvio.tv.core.nuvioc.NuvioCConciergeEngine.Evidence
import com.nuvio.tv.core.nuvioc.NuvioCConciergeEngine.Fact
import com.nuvio.tv.core.nuvioc.NuvioCConciergeEngine.Kind
import com.nuvio.tv.core.nuvioc.NuvioCConciergeEngine.Steer
import com.nuvio.tv.data.nuvioc.NuvioCConciergeCard
import com.nuvio.tv.data.nuvioc.NuvioCConciergeStage
import com.nuvio.tv.ui.components.EmptyScreenState
import com.nuvio.tv.ui.components.LoadingIndicator
import com.nuvio.tv.ui.components.NuvioCConciergeIcon
import com.nuvio.tv.ui.components.NuvioDialog
import com.nuvio.tv.ui.components.nuvioCHomeMargin
import com.nuvio.tv.ui.components.nuvioCPageTitleSpacing107
import com.nuvio.tv.ui.screens.detail.NuvioCStarBar
import com.nuvio.tv.ui.screens.detail.requestFocusAfterFrames
import com.nuvio.tv.ui.screens.home.HomeScreenFocusState
import com.nuvio.tv.ui.screens.home.LocalNuvioCHeroTop109
import com.nuvio.tv.ui.screens.home.ModernHomeContent
import com.nuvio.tv.ui.screens.home.NuvioCHomeLook109
import com.nuvio.tv.ui.screens.home.nuvioCRoleName
import com.nuvio.tv.ui.theme.NuvioTheme

private val HEADER_TOP = 23.dp
private val HEADER_H = 36.dp
private val CHIP_H = 30.dp
private const val FIRST_PICKS = 5

@Composable
fun NuvioCConciergeScreen(
    viewModel: NuvioCConciergeViewModel = hiltViewModel(),
    onBackHome: () -> Unit,
    onOpenTitle: (String, String) -> Unit,
    onPlay: (Fact) -> Unit
) {
    val fromHome = remember { NuvioCConciergeVisit.fromHome.also { viewModel.onEnter() } }
    LaunchedEffect(Unit) { viewModel.open() }
    androidx.compose.runtime.DisposableEffect(Unit) { onDispose { viewModel.leave() } }
    val ui by viewModel.ui.collectAsState()
    var why by remember { mutableStateOf<NuvioCConciergeCard?>(null) }
    var rating by remember { mutableStateOf<Fact?>(null) }
    BackHandler(enabled = fromHome) { onBackHome() }

    Box(Modifier.fillMaxSize().background(NuvioTheme.colors.Background)) {
        when (ui.stage) {
            NuvioCConciergeStage.LOADING -> Waiting(ui.progress)
            NuvioCConciergeStage.FAILED -> Failed(viewModel::retry)
            NuvioCConciergeStage.FIRST_VISIT -> if (ui.known.isEmpty()) Waiting(1f) else FirstVisit(ui.known, viewModel::startFrom)
            NuvioCConciergeStage.READY -> Picks(viewModel, ui, onOpen = { id, type ->
                val card = viewModel.card(id)
                if (viewModel.rating && card != null) rating = card.fact else onOpenTitle(id, type)
            }, onHold = { id -> viewModel.card(id)?.let { why = it } })
        }
        ui.message?.let { text ->
            Text(
                text, style = MaterialTheme.typography.bodyMedium, color = Color.White, maxLines = 1,
                modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 26.dp).clip(RoundedCornerShape(50)).background(Color(0xF01C1C20)).padding(horizontal = 18.dp, vertical = 9.dp)
            )
        }
    }

    why?.let { card ->
        WhyDialog(
            viewModel, card, onDismiss = { why = null },
            onPlay = { why = null; onPlay(card.fact) },
            onSeen = { why = null; rating = card.fact }
        )
    }
    rating?.let { f ->
        RateDialog(f, onDismiss = { rating = null }) { score -> rating = null; viewModel.rate(f, score) }
    }
}

// ---- today's picks -----------------------------------------------------------------------------------------

@Composable
private fun Picks(viewModel: NuvioCConciergeViewModel, ui: NuvioCConciergeUi, onOpen: (String, String) -> Unit, onHold: (String) -> Unit) {
    val watchedFilms by viewModel.watchedFilms.collectAsState()
    val watchedShows by viewModel.watchedShows.collectAsState()
    val enriched = viewModel.enriched.collectAsState()
    val nothingPending = remember { mutableStateOf<String?>(null) }
    val plain = viewModel.plain.collectAsState()
    val content = LocalContentFocusRequester.current
    // While a header button is in use the rows may be replaced; they must not pull focus down by themselves.
    val headerFocused = remember { booleanArrayOf(false) }
    val goingDown = remember { booleanArrayOf(false) }
    Box(Modifier.fillMaxSize()) {
        Box(
            Modifier.fillMaxSize()
                .focusProperties { onEnter = { if (headerFocused[0] && !goingDown[0]) cancelFocusChange() } }
                .focusGroup()
        ) {
            CompositionLocalProvider(LocalNuvioCHeroTop109 provides 68.dp) {
                key(ui.version) {
                    val version = ui.version
                    ModernHomeContent(
                        uiState = remember { NuvioCHomeLook109.look },
                        modernPresentation = ui.presentation,
                        focusState = remember { ui.focus },
                        enrichingItemId = nothingPending,
                        enrichedPreviews = enriched,
                        failedEnrichmentIds = plain,
                        onNavigateToDetail = { id, type, _ -> onOpen(id, type) },
                        onContinueWatchingClick = {},
                        onRequestTrailerPreview = { _, _, _, _ -> },
                        onLoadMoreCatalog = { _, _, _ -> },
                        onRemoveContinueWatching = { _, _, _, _ -> },
                        isCatalogItemWatched = { m -> if (m.apiType == "series") m.id in watchedShows else m.id in watchedFilms },
                        onCatalogItemLongPress = { m, _ -> onHold(m.id) },
                        onItemFocus = viewModel::onFocus,
                        onSaveFocusState = { scroll, offset, row, items, scrolls, anchors, rowIndex, itemIndex ->
                            viewModel.saveFocus(
                                version,
                                HomeScreenFocusState(
                                    verticalScrollIndex = scroll, verticalScrollOffset = offset, focusedRowKey = row, focusedItemKeyByRow = items, focusedRowIndex = rowIndex,
                                    focusedItemIndex = itemIndex, catalogRowScrollStates = scrolls, catalogRowScrollAnchors = anchors, hasSavedFocus = true
                                )
                            )
                        },
                        onFocusedRowKeyChanged = viewModel::onRowFocused
                    )
                }
            }
        }
        Row(
            Modifier.fillMaxWidth().padding(start = nuvioCHomeMargin, end = nuvioCHomeMargin, top = HEADER_TOP).height(HEADER_H)
                .onFocusChanged { headerFocused[0] = it.hasFocus }
                .onPreviewKeyEvent { e ->
                    if (e.key != Key.DirectionDown) return@onPreviewKeyEvent false
                    if (e.type == KeyEventType.KeyDown) {
                        goingDown[0] = true
                        runCatching { content.requestFocus() }
                        goingDown[0] = false
                    }
                    true
                }
                .focusGroup(),
            horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                stringResource(R.string.nuvio_c_concierge), style = MaterialTheme.typography.headlineMedium, color = NuvioTheme.colors.TextPrimary, fontWeight = FontWeight.SemiBold,
                letterSpacing = nuvioCPageTitleSpacing107, maxLines = 1
            )
            Spacer(Modifier.width(10.dp))
            Chip(stringResource(R.string.nuvio_c_concierge_movies), !ui.shows, tab = true) { viewModel.setSide(false) }
            Chip(stringResource(R.string.nuvio_c_concierge_shows), ui.shows, tab = true) { viewModel.setSide(true) }
            Box(Modifier.padding(horizontal = 3.dp).width(1.dp).height(16.dp).background(Color.White.copy(alpha = 0.22f)))
            Steer.entries.forEach { s -> Chip(stringResource(steerName(s)), s in ui.steer) { viewModel.toggle(s) } }
            Spacer(Modifier.weight(1f))
            Chip(stringResource(R.string.nuvio_c_concierge_another), false, icon = Icons.Default.Refresh, trailing = stringResource(R.string.nuvio_c_concierge_of, ui.set, 4)) { viewModel.another() }
        }
    }
}

private fun steerName(s: Steer): Int = when (s) {
    Steer.SHORTER -> R.string.nuvio_c_concierge_shorter
    Steer.LIGHTER -> R.string.nuvio_c_concierge_lighter
    Steer.DARKER -> R.string.nuvio_c_concierge_darker
    Steer.OLDER -> R.string.nuvio_c_concierge_older
    Steer.NEWER -> R.string.nuvio_c_concierge_newer
    Steer.STRANGER -> R.string.nuvio_c_concierge_stranger
}

/** A slim header button; [tab] = one of Movies / Shows, otherwise a switch with a tick. */
@Composable
private fun Chip(label: String, on: Boolean, tab: Boolean = false, icon: ImageVector? = null, trailing: String? = null, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Surface(
        onClick = onClick, modifier = modifier.height(CHIP_H), shape = ClickableSurfaceDefaults.shape(RoundedCornerShape(50)), scale = ClickableSurfaceDefaults.scale(focusedScale = 1f),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = if (on) NuvioTheme.colors.Secondary else if (tab) Color.Transparent else Color.White.copy(alpha = 0.12f),
            contentColor = if (on) NuvioTheme.colors.OnSecondary else Color.White.copy(alpha = 0.88f),
            focusedContainerColor = Color.White, focusedContentColor = Color.Black, pressedContainerColor = Color.White, pressedContentColor = Color.Black
        )
    ) {
        Row(Modifier.fillMaxHeight().padding(horizontal = 11.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            if (icon != null) Icon(icon, contentDescription = null, modifier = Modifier.size(13.dp))
            else if (on && !tab) Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(13.dp))
            Text(label, style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.sp, fontWeight = FontWeight.Medium), maxLines = 1)
            trailing?.let { Text(it, style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp), maxLines = 1, modifier = Modifier.padding(start = 2.dp)) }
        }
    }
}

// ---- why this one ------------------------------------------------------------------------------------------

@Composable
private fun evidenceText(e: Evidence): String {
    val said = e.score?.let { stringResource(R.string.nuvio_c_concierge_you_rated, e.title, it) } ?: stringResource(R.string.nuvio_c_concierge_you_watched, e.title)
    return when (e.kind) {
        Kind.MAKER -> e.detail?.let { stringResource(R.string.nuvio_c_concierge_ev_maker, it, said) }
        Kind.CAST -> e.detail?.let { stringResource(R.string.nuvio_c_concierge_ev_cast, it, said) }
        Kind.SET -> stringResource(R.string.nuvio_c_concierge_ev_set, said)
        Kind.AUDIENCE -> stringResource(R.string.nuvio_c_concierge_ev_audience, said)
        Kind.CLOSE -> stringResource(R.string.nuvio_c_concierge_ev_close, said)
    } ?: said
}

@Composable
private fun WhyDialog(viewModel: NuvioCConciergeViewModel, card: NuvioCConciergeCard, onDismiss: () -> Unit, onPlay: () -> Unit, onSeen: () -> Unit) {
    val f = card.fact
    val first = remember { FocusRequester() }
    var saved by remember(f.key) { mutableStateOf(true) }
    LaunchedEffect(f.key) { saved = viewModel.inLibrary(f) }
    LaunchedEffect(Unit) { first.requestFocusAfterFrames() }
    NuvioDialog(
        onDismiss = onDismiss, title = f.name, subtitle = listOfNotNull(card.role?.let(::nuvioCRoleName), f.year?.toString()).joinToString(" \u00B7 ").ifEmpty { null },
        width = 460.dp, contentSpacing = NuvioTheme.spacing.sm
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(bottom = 4.dp)) {
            val lines = card.evidence.take(3)
            if (lines.isEmpty()) Text(card.reason ?: stringResource(R.string.nuvio_c_concierge_ev_none), style = MaterialTheme.typography.bodyMedium, color = NuvioTheme.colors.TextSecondary)
            lines.forEach { e ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(5.dp).clip(CircleShape).background(NuvioTheme.colors.Secondary))
                    Spacer(Modifier.width(9.dp))
                    Text(evidenceText(e), style = MaterialTheme.typography.bodyMedium, color = NuvioTheme.colors.TextPrimary, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
            }
        }
        DialogButton(stringResource(if (f.show) R.string.nuvio_c_concierge_play_show else R.string.nuvio_c_concierge_play), Modifier.focusRequester(first), onPlay)
        if (!saved) DialogButton(stringResource(R.string.nuvio_c_concierge_add)) { onDismiss(); viewModel.addToLibrary(f) }
        DialogButton(stringResource(R.string.nuvio_c_concierge_seen), onClick = onSeen)
        DialogButton(stringResource(R.string.nuvio_c_concierge_not_today)) { onDismiss(); viewModel.notToday(f) }
        DialogButton(stringResource(R.string.nuvio_c_concierge_not_me)) { onDismiss(); viewModel.notForMe(f) }
    }
}

@Composable
private fun DialogButton(label: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Button(
        onClick = onClick, modifier = modifier.fillMaxWidth(),
        colors = ButtonDefaults.colors(containerColor = NuvioTheme.colors.BackgroundCard, contentColor = NuvioTheme.colors.TextPrimary)
    ) { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) }
}

@Composable
private fun RateDialog(f: Fact, onDismiss: () -> Unit, onSave: (Int) -> Unit) {
    val first = remember { FocusRequester() }
    var score by remember { mutableStateOf<Int?>(null) }
    LaunchedEffect(Unit) { first.requestFocusAfterFrames() }
    NuvioDialog(onDismiss = onDismiss, title = f.name, subtitle = stringResource(R.string.nuvio_c_concierge_rate_sub), width = 480.dp, contentSpacing = NuvioTheme.spacing.md) {
        NuvioCStarBar(score = score, cursorStart = 5, enabled = true, onPick = { score = it }, modifier = Modifier.focusRequester(first))
        DialogButton(stringResource(R.string.nuvio_c_concierge_save)) { score?.let(onSave) }
    }
}

// ---- before there are picks --------------------------------------------------------------------------------

/** Holds focus while there is nothing to press, so Left still opens the sidebar. */
@Composable
private fun Waiting(progress: Float) {
    val content = LocalContentFocusRequester.current
    LaunchedEffect(Unit) { content.requestFocusAfterFrames() }
    Column(
        Modifier.fillMaxSize().focusRequester(content).focusable(), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(NuvioCConciergeIcon.vector, contentDescription = null, tint = NuvioTheme.colors.TextPrimary, modifier = Modifier.size(38.dp))
        Spacer(Modifier.height(16.dp))
        Text(stringResource(R.string.nuvio_c_concierge_loading), style = MaterialTheme.typography.titleLarge, color = NuvioTheme.colors.TextPrimary)
        Spacer(Modifier.height(6.dp))
        Text(stringResource(R.string.nuvio_c_concierge_loading_sub), style = MaterialTheme.typography.bodyMedium, color = NuvioTheme.colors.TextSecondary)
        Spacer(Modifier.height(20.dp))
        if (progress <= 0f) LoadingIndicator(Modifier.size(30.dp))
        else Box(Modifier.width(220.dp).height(4.dp).clip(RoundedCornerShape(50)).background(Color.White.copy(alpha = 0.16f))) {
            Box(Modifier.fillMaxHeight().fillMaxWidth(progress.coerceIn(0.02f, 1f)).background(NuvioTheme.colors.Secondary))
        }
    }
}

@Composable
private fun Failed(onRetry: () -> Unit) {
    val content = LocalContentFocusRequester.current
    LaunchedEffect(Unit) { content.requestFocusAfterFrames() }
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
        EmptyScreenState(title = stringResource(R.string.nuvio_c_concierge_failed), subtitle = stringResource(R.string.nuvio_c_concierge_failed_sub), icon = NuvioCConciergeIcon.vector, height = 200.dp)
        Button(
            onClick = onRetry, modifier = Modifier.focusRequester(content),
            colors = ButtonDefaults.colors(containerColor = NuvioTheme.colors.BackgroundCard, contentColor = NuvioTheme.colors.TextPrimary)
        ) { Text(stringResource(R.string.nuvio_c_concierge_retry)) }
    }
}

/** Nothing watched or rated yet: pick five you love and it starts from those. */
@Composable
private fun FirstVisit(known: List<Fact>, onDone: (List<Fact>) -> Unit) {
    val content = LocalContentFocusRequester.current
    val context = LocalContext.current
    val go = remember { FocusRequester() }
    var picked by remember { mutableStateOf<List<String>>(emptyList()) }
    LaunchedEffect(Unit) { content.requestFocusAfterFrames() }
    Column(Modifier.fillMaxSize().padding(start = nuvioCHomeMargin, end = nuvioCHomeMargin, top = HEADER_TOP)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.nuvio_c_concierge_first), style = MaterialTheme.typography.headlineMedium, color = NuvioTheme.colors.TextPrimary, fontWeight = FontWeight.SemiBold, letterSpacing = nuvioCPageTitleSpacing107)
                val left = FIRST_PICKS - picked.size
                Text(
                    if (left > 0) pluralStringResource(R.plurals.nuvio_c_concierge_first_left, left, left) else stringResource(R.string.nuvio_c_concierge_first_ready),
                    style = MaterialTheme.typography.bodyMedium, color = NuvioTheme.colors.TextSecondary
                )
            }
            Button(
                onClick = { onDone(known.filter { it.key in picked }) }, modifier = Modifier.focusRequester(go),
                colors = ButtonDefaults.colors(containerColor = NuvioTheme.colors.BackgroundCard, contentColor = NuvioTheme.colors.TextPrimary)
            ) { Text(stringResource(if (picked.isEmpty()) R.string.nuvio_c_concierge_first_skip else R.string.nuvio_c_concierge_first_go)) }
        }
        Spacer(Modifier.height(14.dp))
        LazyVerticalGrid(
            columns = GridCells.Fixed(8), modifier = Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(top = 6.dp, bottom = 40.dp)
        ) {
            itemsIndexed(known, key = { _, f -> f.key }) { i, f ->
                val on = f.key in picked
                Surface(
                    onClick = {
                        if (on) picked = picked - f.key
                        else if (picked.size < FIRST_PICKS) {
                            picked = picked + f.key
                            if (picked.size == FIRST_PICKS) runCatching { go.requestFocus() }
                        }
                    },
                    modifier = Modifier.fillMaxWidth().height(143.dp).then(if (i == 0) Modifier.focusRequester(content) else Modifier),
                    shape = ClickableSurfaceDefaults.shape(RoundedCornerShape(10.dp)), scale = ClickableSurfaceDefaults.scale(focusedScale = 1.04f),
                    border = ClickableSurfaceDefaults.border(focusedBorder = androidx.tv.material3.Border(NuvioTheme.focusRing.border(NuvioTheme.spacing.xxs), shape = RoundedCornerShape(10.dp))),
                    colors = ClickableSurfaceDefaults.colors(containerColor = NuvioTheme.colors.BackgroundCard, focusedContainerColor = NuvioTheme.colors.BackgroundCard)
                ) {
                    val picture = remember(f.poster) { ImageRequest.Builder(context).data(f.poster).crossfade(true).build() }
                    AsyncImage(model = picture, contentDescription = f.name, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                    if (on) Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.5f)), contentAlignment = Alignment.Center) {
                        Box(Modifier.size(34.dp).clip(CircleShape).background(NuvioTheme.colors.Secondary), contentAlignment = Alignment.Center) {
                            Icon(Icons.Default.Check, contentDescription = null, tint = NuvioTheme.colors.OnSecondary, modifier = Modifier.size(20.dp))
                        }
                    }
                }
            }
        }
    }
}
