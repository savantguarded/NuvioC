package com.nuvio.tv.ui.screens.detail

// [fork] Nuvio C round 70 (boards 1 and 2): the details "Reviews" row (was Comments) and its reader.
// REVIEWS_V70: cards with the author left, the source wordmark top right (Trakt mark + word, IMDb block, TMDB wide
//   logo, all 19 dp), the IMDb review title, text, and a footer: rating chip coloured by score on the left, "214 likes"
//   on the right (TMDB: the date there). No star or thumb icons.
// REVIEWS_STEADY: the row is reserved from the start with placeholder cards (230 dp, like official), Trakt fetched at
//   once, IMDb / TMDB tabs fade in as they answer, the tab line has one fixed height. No All tab, no counts; one
//   source = no tabs and no logo by the title. Down from above lands on the first tab; Up from below on the last
//   focused card, then the tabs; changing the sort scrolls to the start and focuses the first review.
// REVIEW_READER_V70: one reader style for any length (body 18 sp / 28 sp, title 20 sp bold, text under the chips,
//   Up / Down scroll with a fade and a thin bar), 40 dp sides, 720 dp column, chips (rating, date, likes, "3 of 25"),
//   wide source logo top right, no "click back to close" hint; spoilers stay hidden until OK.
// The data and paging are the round 69 view model's (NuvioCComments69ViewModel).

import com.nuvio.tv.ui.components.nuvioCGlideExit107
import com.nuvio.tv.ui.components.nuvioCGlideCard108
import com.nuvio.tv.ui.components.nuvioCGlideCards108
import com.nuvio.tv.ui.components.nuvioCGlow119
import com.nuvio.tv.ui.components.nuvioCFade122
import com.nuvio.tv.ui.components.rememberNuvioCFade122
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.Icons
import android.os.Build
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.foundation.border
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.tv.material3.Card
import androidx.tv.material3.CardDefaults
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import com.nuvio.tv.NuvioCFeatures
import com.nuvio.tv.R
import com.nuvio.tv.core.nuvioc.NuvioCRound70Rules
import com.nuvio.tv.domain.model.Meta
import com.nuvio.tv.domain.model.TraktCommentReview
import com.nuvio.tv.domain.model.Video
import com.nuvio.tv.ui.theme.NuvioTheme
import com.nuvio.tv.ui.screens.ambient.AmbientDialogEffect
import kotlinx.coroutines.launch

private val CARD_SHAPE_70 = RoundedCornerShape(16.dp)
private val AMBER_70 = Color(0xFFFFB300)
internal val REVIEW_CARD_W = 360.dp
internal val REVIEW_CARD_H = 230.dp
private val TAB_LINE_H = 36.dp

/** Rating chip colours (white text on each). */
internal fun reviewRatingColor(rating: Int): Color = when (NuvioCRound70Rules.ratingBand(rating)) {
    NuvioCRound70Rules.RatingBand.GREEN -> Color(0xFF1F7A3F)
    NuvioCRound70Rules.RatingBand.AMBER -> Color(0xFFA86A00)
    NuvioCRound70Rules.RatingBand.ORANGE -> Color(0xFFB4501E)
    NuvioCRound70Rules.RatingBand.RED -> Color(0xFFA3302A)
}

/** [fork] round 138 REVIEWS_FOCUS_138: counts up each time an episode's menu opened the reviews. */
internal object NuvioCReviewsEntry138 { val asked = androidx.compose.runtime.mutableIntStateOf(0) }

@Composable
internal fun NuvioCReviews70Row(
    meta: Meta,
    commentsMode: CommentsMode,
    episode: Video?,
    canToggleEpisodeComments: Boolean,
    onCommentsModeSelected: (CommentsMode) -> Unit,
    upFocusRequester: FocusRequester?,
    rowEntryFocusRequester: FocusRequester?,
    cardsFocusRequester: FocusRequester?,
    onCommentsEpisodeSelected: (Video) -> Unit
) {
    val vm: NuvioCComments69ViewModel = hiltViewModel()
    val target = if (commentsMode == CommentsMode.EPISODE) episode else null
    LaunchedEffect(meta.id, target?.id) { vm.bind(meta, target) }
    val st by vm.state.collectAsState()
    // Nothing can ever answer (no source picked / Trakt alone and not connected) and no Show / Episode pills: no row.
    if (st.expected?.isEmpty() == true && st.sources.isEmpty() && !canToggleEpisodeComments) return

    val answered = st.sources.keys
    val tabs = NuvioCRound70Rules.reviewTabs(answered)
    var tab by remember(meta.id) { mutableStateOf(NuvioCRound70Rules.TRAKT) }
    // [fork] round 121 REVIEWS_FIRST_TAB_121: without Trakt the source that answered first stayed open, also as the second tab
    var picked by remember(meta.id) { mutableStateOf(false) }
    val follows = com.nuvio.tv.NuvioCFeatures.REVIEWS_FIRST_TAB_121 && !picked
    val shownSource = if (tab in answered && !follows) tab else NuvioCRound70Rules.SOURCE_ORDER.firstOrNull { it in answered } ?: tab
    LaunchedEffect(shownSource) { tab = shownSource }
    var newest by remember { mutableStateOf(false) }
    // [fork] round 122 DETAILS_FADE_122: the first source in order gets a moment to answer before anything is shown, so the row
    // comes in once, and every expected tab has its place from the start
    val fade122 = com.nuvio.tv.NuvioCFeatures.DETAILS_FADE_122 && com.nuvio.tv.NuvioCFeatures.REVIEWS_STEADY
    val due122 = st.expected?.let { e -> NuvioCRound70Rules.SOURCE_ORDER.firstOrNull { it in e } }
    var settled122 by remember(meta.id) { mutableStateOf(!fade122 || (answered.isNotEmpty() && !st.loading)) }
    val here122 = remember(meta.id) { settled122 } // back on a page that has its reviews: no fade
    if (!settled122) LaunchedEffect(due122 != null && due122 in answered, st.loading, answered.isNotEmpty()) {
        if ((due122 != null && due122 in answered) || (!st.loading && st.expected != null)) settled122 = true
        else if (answered.isNotEmpty()) { kotlinx.coroutines.delay(900); settled122 = true }
    }
    val places122 = if (fade122 && st.loading) NuvioCRound70Rules.reviewTabs(answered + st.expected.orEmpty()) else tabs
    val list = remember(st, shownSource, newest, settled122) {
        if (!settled122) emptyList() else st.sources[shownSource]?.items?.let { items ->
            NuvioCRound70Rules.sortReviews(shownSource, items, newest, likes = { it.likes }, date = { it.createdAt ?: it.updatedAt })
        }.orEmpty()
    }
    val tabRequesters = remember { HashMap<String, FocusRequester>() }
    fun tabReq(t: String) = tabRequesters.getOrPut(t) { FocusRequester() }
    val sortReq = remember { FocusRequester() }
    val showReq = remember { FocusRequester() }
    val episodeReq = remember { FocusRequester() }
    val modeReq = if (commentsMode == CommentsMode.EPISODE) episodeReq else showReq
    val selectedControl = when { tabs.isNotEmpty() -> tabReq(shownSource); canToggleEpisodeComments -> modeReq; else -> sortReq }
    // Down from above: always the first tab (no tabs: the selected Show / Episode pill, else the sort pill).
    val lastFocused = remember { mutableStateMapOf<String, Long>() }
    val cardReqs = remember(meta.id) { HashMap<Long, FocusRequester>() }
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    var focusedIndex by remember { mutableIntStateOf(-1) }
    var reader by remember { mutableStateOf<Int?>(null) }
    var sortOpen by remember { mutableStateOf(false) }
    var showPicker by remember { mutableStateOf(false) }
    var pickerSeason by remember { mutableStateOf<Int?>(null) }
    val allEpisodes = remember(meta.videos) { meta.videos.filter { it.season != null && it.episode != null && (it.season ?: 0) > 0 } }
    var readerDir by remember { mutableIntStateOf(0) }
    var rowHasFocus by remember { mutableStateOf(false) }
    var focusFirstUntil by remember { mutableLongStateOf(0L) }

    LaunchedEffect(focusedIndex, list.size, shownSource) {
        if (focusedIndex < 0) return@LaunchedEffect
        st.sources[shownSource]?.let { v -> if (com.nuvio.tv.data.nuvioc.NuvioCCommentRules.shouldLoadMore(focusedIndex, list.size, v.next != null)) vm.loadMore(shownSource) }
    }
    // Sort changed: back to the start, focus on the first review (again when IMDb's re-sorted list arrives).
    LaunchedEffect(focusFirstUntil, list.firstOrNull()?.id) {
        if (System.currentTimeMillis() > focusFirstUntil || list.isEmpty()) return@LaunchedEffect
        runCatching { listState.scrollToItem(0) }
        val id = list.first().id
        repeat(6) { if (cardReqs[id]?.let { r -> runCatching { r.requestFocus(); true }.getOrDefault(false) } == true) return@LaunchedEffect; withFrameNanos { } }
    }

    // [fork] round 138 REVIEWS_FOCUS_138: opened from an episode's menu, the highlight waits on the open tab and goes onto the
    // first review once that episode's are in; any key pressed meanwhile keeps it where it is
    val asked138 = NuvioCReviewsEntry138.asked.intValue
    var wait138 by remember { mutableStateOf<Pair<Int, Long?>?>(null) }
    val seen138 = remember { intArrayOf(asked138) }
    LaunchedEffect(asked138) {
        if (asked138 == seen138[0]) return@LaunchedEffect
        seen138[0] = asked138
        if (commentsMode == CommentsMode.EPISODE && canToggleEpisodeComments) runCatching { episodeReq.requestFocus() } // stays there whichever sources answer
        wait138 = asked138 to list.firstOrNull()?.id
    }
    LaunchedEffect(wait138, st.loading, settled122, list.firstOrNull()?.id) {
        val wait = wait138 ?: return@LaunchedEffect
        val id = list.firstOrNull()?.id ?: return@LaunchedEffect
        if (!settled122 || (st.loading && id == wait.second)) return@LaunchedEffect // still the reviews of before
        if (!rowHasFocus) { wait138 = null; return@LaunchedEffect }
        runCatching { listState.scrollToItem(0) }
        repeat(6) { if (cardReqs[id]?.let { r -> runCatching { r.requestFocus(); true }.getOrDefault(false) } == true) { wait138 = null; return@LaunchedEffect }; withFrameNanos { } }
        wait138 = null
    }

    // [fork] round 76 REVIEWS_TAB_START_76: a new tab shows its first review (the row kept the old tab's scroll) and Down lands there
    LaunchedEffect(shownSource) {
        if (!com.nuvio.tv.NuvioCFeatures.REVIEWS_TAB_START_76) return@LaunchedEffect
        lastFocused.remove(shownSource)
        runCatching { listState.scrollToItem(0) }
    }

    val emptyReq = remember { FocusRequester() } // [fork] round 71: the empty row's card
    val v71 = com.nuvio.tv.NuvioCFeatures.REVIEWS_V71
    fun downIntoCards(): Boolean {
        if (list.isEmpty()) {
            if (!v71) return true // placeholders: stay on the line
            // round 71: onto the row's placeholder / "No reviews yet" card, so Down can always go on below
            return runCatching { emptyReq.requestFocus(); true }.getOrDefault(false)
        }
        val id = lastFocused[shownSource]?.takeIf { want -> list.any { it.id == want } } ?: list.first().id
        val idx = list.indexOfFirst { it.id == id }.coerceAtLeast(0)
        scope.launch {
            runCatching { listState.scrollToItem(idx) }
            repeat(4) { if (cardReqs[id]?.let { r -> runCatching { r.requestFocus(); true }.getOrDefault(false) } == true) return@launch; withFrameNanos { } }
        }
        return true
    }

    Column(
        Modifier.fillMaxWidth().padding(top = 20.dp, bottom = NuvioTheme.spacing.sm)
            .onPreviewKeyEvent { e -> if (wait138 != null && e.type == KeyEventType.KeyDown) wait138 = null; false } // [fork] round 138
            .onFocusChanged { rowHasFocus = it.hasFocus; if (it.hasFocus) picked = true } // [fork] round 121: nothing changes under you
    ) {
        Text("Reviews", style = nuvioCRowTitle123(), color = NuvioTheme.colors.TextPrimary,
            modifier = Modifier.padding(horizontal = com.nuvio.tv.ui.components.nuvioCDetailMargin).nuvioCSameHeight123())
        Spacer(Modifier.height(12.dp))
        if (v71 && rowEntryFocusRequester != null) {
            // round 71: Down from above lands on the control that's open (the selected tab, else the selected Show /
            // Episode pill, else the sort pill), not the first one
            Box(Modifier.size(1.dp).focusRequester(rowEntryFocusRequester).onFocusChanged {
                if (it.isFocused) runCatching { selectedControl.requestFocus() }
            }.focusable())
        }
        Row(
            Modifier
                .height(TAB_LINE_H)
                .padding(horizontal = com.nuvio.tv.ui.components.nuvioCDetailMargin)
                // [fork] round 72 REVIEWS_V72: Down from the row above moves by position and used to land on whichever
                // pill sat under the old focus (the second tab); entering the line always lands on the open control
                .then(
                    // [fork] round 76 REVIEWS_ENTRY_76: a request made inside onEnter could be dropped, and the move then went by
                    // position (the second tab, e.g. TMDB); the group's entry target is now the open control itself
                    if (com.nuvio.tv.NuvioCFeatures.REVIEWS_ENTRY_76) Modifier.nuvioCEnterOn(selectedControl).focusGroup()
                    else if (com.nuvio.tv.NuvioCFeatures.REVIEWS_V72) Modifier.focusProperties { onEnter = { runCatching { selectedControl.requestFocus() } } }.focusGroup() else Modifier)
                .onPreviewKeyEvent { e ->
                    if (e.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                    when (e.key) {
                        Key.DirectionDown -> downIntoCards()
                        Key.DirectionUp -> { upFocusRequester?.let { runCatching { it.requestFocus() } }; upFocusRequester != null }
                        else -> false
                    }
                },
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (canToggleEpisodeComments) {
                val entryOnMode = tabs.isEmpty()
                ReviewPill("Show", commentsMode == CommentsMode.TITLE, listOfNotNull(showReq, rowEntryFocusRequester.takeIf { entryOnMode && commentsMode == CommentsMode.TITLE && !v71 })) { onCommentsModeSelected(CommentsMode.TITLE) }
                ReviewPill(episode?.let { "Episode · S${it.season} E${it.episode}" + if (commentsMode == CommentsMode.EPISODE) "  ▾" else "" } ?: "Episode", commentsMode == CommentsMode.EPISODE, listOfNotNull(episodeReq, rowEntryFocusRequester.takeIf { entryOnMode && commentsMode == CommentsMode.EPISODE && !v71 })) {
                    if (commentsMode == CommentsMode.EPISODE && allEpisodes.isNotEmpty()) { pickerSeason = episode?.season ?: allEpisodes.first().season; showPicker = true }
                    else onCommentsModeSelected(CommentsMode.EPISODE)
                }
                AnimatedVisibility(visible = places122.isNotEmpty(), enter = fadeIn(tween(220)), exit = fadeOut(tween(120))) {
                    Box(Modifier.padding(horizontal = 2.dp).width(1.dp).height(18.dp).background(Color.White.copy(alpha = 0.2f)))
                }
            }
            NuvioCRound70Rules.SOURCE_ORDER.forEach { t ->
                if (fade122) {
                    val label = when (t) { NuvioCRound70Rules.TRAKT -> "Trakt"; NuvioCRound70Rules.IMDB -> "IMDb"; else -> "TMDB" }
                    AnimatedVisibility(
                        visible = t in places122, enter = fadeIn(tween(300)) + androidx.compose.animation.expandHorizontally(tween(300)),
                        exit = fadeOut(tween(220)) + androidx.compose.animation.shrinkHorizontally(tween(300))
                    ) {
                        val on = t in tabs && settled122
                        val strength = rememberNuvioCFade122(on)
                        Box {
                            // the place: as wide as the tab will be
                            if (!on) Box(Modifier.height(32.dp).background(Color.White.copy(alpha = 0.06f), RoundedCornerShape(50)).padding(horizontal = 14.dp), contentAlignment = Alignment.Center) {
                                Text(label, style = MaterialTheme.typography.labelLarge, color = Color.Transparent, maxLines = 1)
                            }
                            if (t in tabs) Box(Modifier.nuvioCFade122 { strength.value }) {
                                ReviewPill(label, t == shownSource, listOf(tabReq(t))) { tab = t; picked = true }
                            }
                        }
                    }
                } else AnimatedVisibility(visible = t in tabs, enter = fadeIn(tween(220)), exit = fadeOut(tween(120))) {
                    val label = when (t) { NuvioCRound70Rules.TRAKT -> "Trakt"; NuvioCRound70Rules.IMDB -> "IMDb"; else -> "TMDB" }
                    ReviewPill(label, t == shownSource, listOfNotNull(tabReq(t), rowEntryFocusRequester.takeIf { !v71 && tabs.isNotEmpty() && t == tabs.first() })) { tab = t; picked = true }
                }
            }
            Box {
                val sortRequesters = listOfNotNull(
                    sortReq,
                    rowEntryFocusRequester.takeIf { tabs.isEmpty() && !canToggleEpisodeComments && !v71 },
                    cardsFocusRequester.takeIf { list.isEmpty() && !v71 } // placeholders: Up from below still lands in the row (round 71: the empty card)
                )
                ReviewPill((if (newest) "Newest" else "Most liked") + "  ▾", false, sortRequesters, outlined = true) { sortOpen = true }
                if (sortOpen) ReviewSortDropdown(newest, onPick = { n ->
                    sortOpen = false
                    if (n != newest) {
                        newest = n
                        vm.setNewest(n)
                        focusFirstUntil = System.currentTimeMillis() + 4_000
                    } else runCatching { sortReq.requestFocus() }
                }, onDismiss = { sortOpen = false; runCatching { sortReq.requestFocus() } })
            }
        }
        Spacer(Modifier.height(10.dp))
        Box(Modifier.fillMaxWidth().height(REVIEW_CARD_H + 12.dp)) {
            // [fork] round 122: the cards come up over their places; another tab's cards come up a little quicker
            val cards122 = remember(meta.id, shownSource) { androidx.compose.animation.core.Animatable(if (!fade122 || here122) 1f else 0f) }
            var first122 by remember(meta.id) { mutableStateOf(true) }
            val behind122 by remember(cards122) { androidx.compose.runtime.derivedStateOf { cards122.value < 1f } }
            if (fade122 && list.isNotEmpty()) LaunchedEffect(cards122) {
                cards122.animateTo(1f, tween(if (first122) com.nuvio.tv.ui.components.NUVIO_C_FADE_MS_122 else 240, easing = androidx.compose.animation.core.FastOutSlowInEasing))
                first122 = false
            }
            if (behind122 && first122 && list.isNotEmpty()) Row(
                Modifier.padding(start = com.nuvio.tv.ui.components.nuvioCDetailMargin, top = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(NuvioTheme.spacing.md)
            ) { repeat(4) { ReviewPlaceholderCard() } }
            if (list.isEmpty()) {
                if (st.loading || st.expected == null || !settled122) {
                    Row(
                        Modifier.padding(start = com.nuvio.tv.ui.components.nuvioCDetailMargin, top = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(NuvioTheme.spacing.md)
                    ) {
                        repeat(4) { i ->
                            if (i == 0 && v71) Box(Modifier.focusRequester(emptyReq).then(if (cardsFocusRequester != null) Modifier.focusRequester(cardsFocusRequester) else Modifier).focusProperties { up = selectedControl }.nuvioCEmptyFocus70()) { ReviewPlaceholderCard() }
                            else ReviewPlaceholderCard()
                        }
                    }
                } else if (v71) {
                    // round 71: a focusable card, so the page never gets stuck on an empty row (episode reviews)
                    Box(
                        Modifier.padding(start = com.nuvio.tv.ui.components.nuvioCDetailMargin, top = 6.dp)
                            .focusRequester(emptyReq).then(if (cardsFocusRequester != null) Modifier.focusRequester(cardsFocusRequester) else Modifier).focusProperties { up = selectedControl }.nuvioCEmptyFocus70()
                            .size(REVIEW_CARD_W, REVIEW_CARD_H)
                            .background(Color.White.copy(alpha = 0.06f), RoundedCornerShape(16.dp)),
                        contentAlignment = Alignment.Center
                    ) { Text("No reviews yet", style = MaterialTheme.typography.bodyMedium, color = NuvioTheme.colors.TextSecondary) }
                } else {
                    Text("No reviews yet", style = MaterialTheme.typography.bodyMedium, color = NuvioTheme.colors.TextSecondary,
                        modifier = Modifier.padding(start = com.nuvio.tv.ui.components.nuvioCDetailMargin, top = 6.dp))
                }
            } else {
                com.nuvio.tv.ui.components.NuvioCGlideRow108(com.nuvio.tv.ui.components.nuvioCDetailMargin) { // [fork] round 108 GLIDE_REST_108
        LazyRow(
                    modifier = Modifier.nuvioCGlideExit107().then(if (behind122) Modifier.nuvioCFade122 { cards122.value } else Modifier),
                    state = listState,
                    contentPadding = PaddingValues(horizontal = com.nuvio.tv.ui.components.nuvioCDetailMargin, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(NuvioTheme.spacing.md)
                ) {
                    itemsIndexed(list, key = { _, r -> r.id }) { i, r ->
                        val req = cardReqs.getOrPut(r.id) { FocusRequester() }
                        val entryId = lastFocused[shownSource]?.takeIf { want -> list.any { it.id == want } } ?: list.first().id
                        ReviewCard70(
                            review = r,
                            modifier = Modifier
                                .then(if (cardsFocusRequester != null && r.id == entryId) Modifier.focusRequester(cardsFocusRequester) else Modifier)
                                .focusRequester(req)
                                .focusProperties { up = selectedControl; if (i == 0 && com.nuvio.tv.NuvioCFeatures.REVIEWS_LEFT_STOP_73) left = FocusRequester.Cancel } // [fork] round 73: Left on the first card stays put
                                .onFocusChanged { if (it.isFocused) { focusedIndex = i; lastFocused[shownSource] = r.id } },
                            onClick = { readerDir = 0; reader = i }
                        )
                    }
                }
        }
            }
        }
    }

    if (showPicker) {
        val season = pickerSeason ?: allEpisodes.firstOrNull()?.season
        EpisodeCommentPickerDialog(
            seasons = allEpisodes.mapNotNull { it.season }.distinct().sorted(),
            episodes = allEpisodes.filter { it.season == season }.sortedBy { it.episode },
            season = season,
            selectedEpisodeId = episode?.id,
            onDismiss = { showPicker = false },
            onSeasonSelected = { pickerSeason = it },
            onEpisodeSelected = { showPicker = false; onCommentsEpisodeSelected(it) }
        )
    }

    reader?.let { idx ->
        val r = list.getOrNull(idx) ?: run { reader = null; return }
        val total = maxOf(st.sources[shownSource]?.total ?: list.size, list.size)
        val dismiss = {
            reader = null
            list.getOrNull(idx)?.id?.let { id -> scope.launch { runCatching { listState.scrollToItem(idx) }; withFrameNanos { }; cardReqs[id]?.let { runCatching { it.requestFocus() } } } }
            Unit
        }
        if (NuvioCFeatures.REVIEW_READER_V70) NuvioCReviewReader70(
            review = r,
            titleName = meta.name,
            episode = target,
            position = idx + 1,
            total = total,
            canPrevious = idx > 0,
            canNext = idx < list.lastIndex,
            direction = readerDir,
            onPrevious = { readerDir = -1; reader = (idx - 1).coerceAtLeast(0) },
            onNext = { readerDir = 1; reader = (idx + 1).coerceAtMost(list.lastIndex); if (idx + 1 >= list.size - com.nuvio.tv.data.nuvioc.NuvioCCommentRules.LOAD_MORE_WITHIN) vm.loadMore(shownSource) },
            onDismiss = dismiss
        ) else CommentOverlay(
            review = r, episode = target, canNavigatePrevious = idx > 0, canNavigateNext = idx < list.lastIndex,
            isLoadingNext = false, transitionDirection = readerDir,
            onPrevious = { readerDir = -1; reader = (idx - 1).coerceAtLeast(0) },
            onNext = { readerDir = 1; reader = (idx + 1).coerceAtMost(list.lastIndex) },
            onDismiss = dismiss
        )
    }
}

@Composable
private fun ReviewPill(label: String, selected: Boolean, requesters: List<FocusRequester>, outlined: Boolean = false, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        modifier = requesters.fold(Modifier.height(32.dp) as Modifier) { m, r -> m.focusRequester(r) },
        shape = ClickableSurfaceDefaults.shape(RoundedCornerShape(50)),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1.04f),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = when { selected -> NuvioTheme.colors.Secondary; outlined -> Color.Transparent; else -> Color.White.copy(alpha = 0.12f) },
            contentColor = if (selected) NuvioTheme.colors.OnSecondary else Color.White,
            focusedContainerColor = Color.White,
            focusedContentColor = Color.Black
        ),
        border = ClickableSurfaceDefaults.border(
            border = if (outlined) androidx.tv.material3.Border(androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = 0.4f)), shape = RoundedCornerShape(50)) else androidx.tv.material3.Border.None
        )
    ) {
        Box(Modifier.height(32.dp).padding(horizontal = 14.dp), contentAlignment = Alignment.Center) {
            Text(label, style = MaterialTheme.typography.labelLarge, maxLines = 1)
        }
    }
}

@Composable
private fun ReviewSortDropdown(newest: Boolean, onPick: (Boolean) -> Unit, onDismiss: () -> Unit) {
    val first = remember { FocusRequester() }
    androidx.compose.ui.window.Popup(
        alignment = Alignment.TopStart,
        offset = IntOffset(0, with(LocalDensity.current) { 38.dp.roundToPx() }),
        onDismissRequest = onDismiss,
        properties = androidx.compose.ui.window.PopupProperties(focusable = true)
    ) {
        LaunchedEffect(Unit) { runCatching { first.requestFocus() } }
        Column(Modifier.width(180.dp).background(Color(0xF2141519), RoundedCornerShape(16.dp)).padding(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            listOf(false to "Most liked", true to "Newest").forEach { (value, label) ->
                Surface(
                    onClick = { onPick(value) },
                    modifier = Modifier.fillMaxWidth().height(36.dp).then(if (value == newest) Modifier.focusRequester(first) else Modifier),
                    shape = ClickableSurfaceDefaults.shape(RoundedCornerShape(10.dp)),
                    scale = ClickableSurfaceDefaults.scale(focusedScale = 1f),
                    colors = ClickableSurfaceDefaults.colors(
                        containerColor = if (value == newest) Color.White.copy(alpha = 0.14f) else Color.Transparent,
                        contentColor = Color.White, focusedContainerColor = Color.White, focusedContentColor = Color.Black
                    )
                ) {
                    Box(Modifier.fillMaxWidth().height(36.dp).padding(horizontal = 12.dp), contentAlignment = Alignment.CenterStart) {
                        // [fork] round 105: a drawn tick (the text "✓" leaned in the app font)
                        androidx.compose.foundation.layout.Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.width(22.dp)) {
                                if (value == newest) androidx.tv.material3.Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(15.dp))
                            }
                            Text(label, style = MaterialTheme.typography.labelLarge, maxLines = 1)
                        }
                    }
                }
            }
        }
    }
}

/** The source's wordmark at one height: Trakt mark + word, the IMDb block, the TMDB wide logo. */
@Composable
internal fun ReviewSourceLogo(source: String, height: Dp) {
    when (source) {
        NuvioCRound70Rules.IMDB -> Image(
            com.nuvio.tv.ui.util.rememberRawSvgPainter(R.raw.imdb_logo_2016, height * 2), contentDescription = "IMDb",
            modifier = Modifier.height(height).aspectRatio(575f / 289.83f)
        )
        NuvioCRound70Rules.TMDB -> if (com.nuvio.tv.NuvioCFeatures.REVIEWS_V72) Box(Modifier.height(height), contentAlignment = Alignment.Center) {
            // [fork] round 72: the wordmark's letters fill its whole height, so at full height it looked bigger than
            // the IMDb block and the Trakt word; 62% matches their letter height
            Image(
                com.nuvio.tv.ui.util.rememberRawSvgPainter(R.raw.nuvio_c_tmdb_long, height * 3), contentDescription = "TMDB",
                modifier = Modifier.height(height * 0.62f).aspectRatio(273.42f / 35.52f)
            )
        } else Image(
            com.nuvio.tv.ui.util.rememberRawSvgPainter(R.raw.nuvio_c_tmdb_long, height * 4), contentDescription = "TMDB",
            modifier = Modifier.height(height).aspectRatio(273.42f / 35.52f) // [fork] round 71: official TMDB wordmark
        )
        else -> Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(height * 0.22f)) {
            Image(com.nuvio.tv.ui.util.rememberRawSvgPainter(R.raw.trakt_tv_favicon, height), contentDescription = null, modifier = Modifier.size(height))
            Image(
                painterResource(R.drawable.trakt_logo_wordmark), contentDescription = "Trakt",
                modifier = Modifier.height(height * 0.86f).aspectRatio(104.55f / 45f),
                colorFilter = ColorFilter.tint(Color.White)
            )
        }
    }
}

@Composable
private fun RatingChip70(rating: Int, fontSize: androidx.compose.ui.unit.TextUnit = 13.sp, padH: Dp = 9.dp, padV: Dp = 2.dp) {
    Box(Modifier.background(reviewRatingColor(rating), RoundedCornerShape(50)).padding(horizontal = padH, vertical = padV)) {
        Text("$rating/10", fontSize = fontSize, fontWeight = FontWeight.Bold, color = Color.White, maxLines = 1)
    }
}

@Composable
private fun ReviewCard70(review: TraktCommentReview, modifier: Modifier, onClick: () -> Unit) {
    var on by remember { mutableStateOf(false) } // [fork] round 119: the glow
    Card(
        onClick = onClick,
        modifier = Modifier.nuvioCGlideCard108(NuvioTheme.focusRing.border(NuvioTheme.spacing.xxs), CARD_SHAPE_70, glow = true).then(modifier).onFocusChanged { on = it.isFocused }.width(REVIEW_CARD_W).height(REVIEW_CARD_H).nuvioCGlow119(on && !nuvioCGlideCards108, CARD_SHAPE_70), // [fork] round 108
        colors = CardDefaults.colors(containerColor = NuvioTheme.colors.BackgroundCard, focusedContainerColor = NuvioTheme.colors.BackgroundCard),
        border = CardDefaults.border(focusedBorder = if (nuvioCGlideCards108) androidx.tv.material3.Border.None else androidx.tv.material3.Border(border = NuvioTheme.focusRing.border(NuvioTheme.spacing.xxs), shape = CARD_SHAPE_70)),
        shape = CardDefaults.shape(CARD_SHAPE_70),
        scale = CardDefaults.scale(focusedScale = if (nuvioCGlideCards108) 1f else 1.02f)
    ) {
        Box(Modifier.fillMaxSize()) {
            Column(Modifier.fillMaxSize().padding(horizontal = 18.dp, vertical = 16.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                Text(review.authorDisplayName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = NuvioTheme.colors.TextPrimary,
                    maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(end = 92.dp))
                review.title?.let { Text(it, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = NuvioTheme.colors.TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                Box(Modifier.weight(1f).fillMaxWidth()) {
                    val hide = review.hasSpoilerContent
                    if (hide && com.nuvio.tv.NuvioCFeatures.SPOILER_BARS_112) SpoilerBars112(if (review.title != null) 4 else 5) // [fork] round 112: nothing to blur on every frame
                    else Text(
                        text = if (hide && Build.VERSION.SDK_INT < Build.VERSION_CODES.S) "Spoiler hidden" else review.comment,
                        fontSize = 14.sp, lineHeight = 21.sp,
                        color = NuvioTheme.colors.TextSecondary,
                        overflow = TextOverflow.Ellipsis,
                        maxLines = if (review.title != null) 4 else 5,
                        modifier = if (hide && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) Modifier.blur(7.dp) else Modifier
                    )
                    if (hide) Box(Modifier.align(Alignment.Center).background(AMBER_70, RoundedCornerShape(50)).padding(horizontal = 10.dp, vertical = 3.dp)) {
                        Text("Spoiler", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.Black)
                    }
                }
                Row(Modifier.fillMaxWidth().height(22.dp), verticalAlignment = Alignment.CenterVertically) {
                    review.rating?.let { RatingChip70(it) }
                    Spacer(Modifier.weight(1f))
                    val right = if (review.source == NuvioCRound70Rules.TMDB) NuvioCRound70Rules.formatReviewDate(review.createdAt ?: review.updatedAt)
                    else NuvioCRound70Rules.likesLabel(review.likes)
                    right?.let { Text(it, fontSize = 13.sp, color = NuvioTheme.colors.TextSecondary, maxLines = 1) }
                }
            }
            Box(Modifier.align(Alignment.TopEnd).padding(top = 18.dp, end = 18.dp)) { ReviewSourceLogo(review.source, 19.dp) }
        }
    }
}

/** [fork] round 112 SPOILER_BARS_112: lines the size of the text they stand for. */
@Composable
private fun SpoilerBars112(lines: Int) {
    val bar = NuvioTheme.colors.TextSecondary.copy(alpha = 0.16f)
    Column(Modifier.fillMaxWidth().padding(top = 4.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
        repeat(lines) { i -> Box(Modifier.fillMaxWidth(floatArrayOf(1f, 0.94f, 0.98f, 0.88f, 0.6f)[i % 5]).height(12.dp).background(bar, RoundedCornerShape(6.dp))) }
    }
}

@Composable
private fun ReviewPlaceholderCard() {
    Column(
        Modifier.width(REVIEW_CARD_W).height(REVIEW_CARD_H).background(NuvioTheme.colors.BackgroundCard, CARD_SHAPE_70).padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        val bar = Color.White.copy(alpha = 0.06f)
        Box(Modifier.width(140.dp).height(16.dp).background(bar, RoundedCornerShape(8.dp)))
        Box(Modifier.fillMaxWidth().height(96.dp).background(bar, RoundedCornerShape(10.dp)))
        Spacer(Modifier.weight(1f))
        Box(Modifier.width(56.dp).height(20.dp).background(bar, RoundedCornerShape(50)))
    }
}

/** [fork] round 70 REVIEW_READER_V70: the full-screen reader, one style for every length. */
@Composable
internal fun NuvioCReviewReader70(
    review: TraktCommentReview,
    titleName: String,
    episode: Video?,
    position: Int,
    total: Int,
    canPrevious: Boolean,
    canNext: Boolean,
    direction: Int,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        AmbientDialogEffect(onDismiss)
        val bodyReq = remember { FocusRequester() }
        Box(
            Modifier
                .fillMaxSize()
                .background(Brush.linearGradient(listOf(Color(0xFF070707), Color(0xFF101010), Color(0xFF151515))))
                .onPreviewKeyEvent { e ->
                    if (e.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                    when (e.key) {
                        Key.DirectionLeft -> { if (canPrevious) onPrevious(); true }
                        Key.DirectionRight -> { if (canNext) onNext(); true }
                        else -> false
                    }
                }
                .padding(start = 40.dp, end = 40.dp, top = 30.dp, bottom = 22.dp)
        ) {
            androidx.compose.animation.AnimatedContent(
                targetState = review,
                transitionSpec = {
                    when {
                        direction > 0 -> (androidx.compose.animation.slideInHorizontally { it / 8 } + fadeIn()) togetherWith (androidx.compose.animation.slideOutHorizontally { -it / 8 } + fadeOut())
                        direction < 0 -> (androidx.compose.animation.slideInHorizontally { -it / 8 } + fadeIn()) togetherWith (androidx.compose.animation.slideOutHorizontally { it / 8 } + fadeOut())
                        else -> fadeIn() togetherWith fadeOut()
                    }
                },
                label = "review_reader_70",
                modifier = Modifier.fillMaxSize()
            ) { r -> ReaderPage70(r, titleName, episode, position, total, bodyReq) }
            Box(Modifier.align(Alignment.TopEnd)) { ReviewSourceLogo(review.source, 30.dp) }
            Row(Modifier.align(Alignment.BottomStart), horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                val hint = Color.White.copy(alpha = 0.42f)
                if (canPrevious) Text("‹  Previous", fontSize = 13.sp, color = hint)
                if (canNext) Text("Next  ›", fontSize = 13.sp, color = hint)
            }
        }
    }
}

@Composable
private fun ReaderPage70(review: TraktCommentReview, titleName: String, episode: Video?, position: Int, total: Int, bodyReq: FocusRequester) {
    val scroll = rememberScrollState()
    val scope = rememberCoroutineScope()
    var revealed by remember(review.id) { mutableStateOf(!review.hasSpoilerContent) }
    val text = if (review.hasSpoilerContent && !revealed) "This review contains spoilers. Press OK to show it." else review.comment
    val density = LocalDensity.current
    val step = with(density) { (28.sp.toPx() * 4).toInt() }
    LaunchedEffect(review.id) { runCatching { bodyReq.requestFocus() }; withFrameNanos { }; scroll.scrollTo(0) }

    Column(Modifier.fillMaxSize().padding(bottom = 26.dp)) {
        Text(
            ("Reviews · " + titleName).uppercase(), fontSize = 12.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 1.2.sp,
            color = Color.White.copy(alpha = 0.55f), maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.widthIn(max = 720.dp).padding(end = 120.dp)
        )
        Spacer(Modifier.height(8.dp))
        Text(review.authorDisplayName, fontSize = 24.sp, fontWeight = FontWeight.SemiBold, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis,
            modifier = Modifier.widthIn(max = 720.dp))
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            review.rating?.let { RatingChip70(it, fontSize = 14.sp, padH = 11.dp, padV = 3.dp) }
            episode?.let { ReaderChip("S${it.season} E${it.episode}") }
            NuvioCRound70Rules.formatReviewDate(review.createdAt ?: review.updatedAt)?.let { ReaderChip(it) }
            if (review.source != NuvioCRound70Rules.TMDB) ReaderChip(NuvioCRound70Rules.likesLabel(review.likes))
            ReaderChip("$position of $total")
            if (review.hasSpoilerContent) Box(Modifier.background(AMBER_70, RoundedCornerShape(50)).padding(horizontal = 11.dp, vertical = 3.dp)) {
                Text("Spoiler", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color.Black)
            }
        }
        Spacer(Modifier.height(20.dp))
        Row(Modifier.weight(1f).fillMaxWidth()) {
            var viewport by remember { mutableIntStateOf(0) }
            Box(
                Modifier
                    .widthIn(max = 720.dp)
                    .fillMaxHeight()
                    .onSizeChanged { viewport = it.height }
                    .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                    .drawWithContent {
                        drawContent()
                        if (scroll.value < scroll.maxValue) drawRect(
                            Brush.verticalGradient(0f to Color.Black, 0.84f to Color.Black, 1f to Color.Transparent),
                            blendMode = BlendMode.DstIn
                        )
                    }
                    .focusRequester(bodyReq)
                    .focusable()
                    .onPreviewKeyEvent { e ->
                        if (e.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                        when {
                            e.key == Key.DirectionDown -> { if (scroll.value < scroll.maxValue) scope.launch { scroll.animateScrollTo((scroll.value + step).coerceAtMost(scroll.maxValue)) }; true }
                            e.key == Key.DirectionUp -> { if (scroll.value > 0) scope.launch { scroll.animateScrollTo((scroll.value - step).coerceAtLeast(0)) }; true }
                            !revealed && (e.key == Key.DirectionCenter || e.key == Key.Enter || e.key == Key.NumPadEnter) -> { revealed = true; true }
                            else -> false
                        }
                    }
                    .verticalScroll(scroll)
            ) {
                Column(Modifier.fillMaxWidth().padding(bottom = 24.dp)) {
                    review.title?.let {
                        Text(it, fontSize = 20.sp, lineHeight = 28.sp, fontWeight = FontWeight.Bold, color = Color.White)
                        Spacer(Modifier.height(10.dp))
                    }
                    Text(text, fontSize = 18.sp, lineHeight = 28.sp, color = Color(0xFFE8E8E8))
                }
            }
            // thin scroll bar beside the column, only when there's more than fits
            if (scroll.maxValue > 0 && viewport > 0) {
                Spacer(Modifier.width(18.dp))
                BoxWithConstraints(Modifier.width(3.dp).fillMaxHeight().padding(bottom = 24.dp).background(Color.White.copy(alpha = 0.12f), RoundedCornerShape(2.dp))) {
                    val trackPx = with(density) { maxHeight.toPx() }
                    val content = viewport + scroll.maxValue
                    val thumbPx = (trackPx * viewport / content).coerceAtLeast(with(density) { 24.dp.toPx() })
                    val offPx = (trackPx - thumbPx) * scroll.value / scroll.maxValue.coerceAtLeast(1)
                    Box(Modifier.offset { IntOffset(0, offPx.toInt()) }.width(3.dp).height(with(density) { thumbPx.toDp() }).background(Color.White.copy(alpha = 0.6f), RoundedCornerShape(2.dp)))
                }
            }
        }
    }
}

@Composable
private fun ReaderChip(text: String) {
    Box(Modifier.background(Color.White.copy(alpha = 0.10f), RoundedCornerShape(50)).padding(horizontal = 11.dp, vertical = 3.dp)) {
        Text(text, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFFDDDDDD), maxLines = 1)
    }
}


/** [fork] round 71: a focusable spot in an empty Reviews row (placeholder or "No reviews yet"), ringed in the accent. */
@Composable
private fun Modifier.nuvioCEmptyFocus70(): Modifier {
    var f by remember { mutableStateOf(false) }
    val ring = NuvioTheme.focusRing.solidColor
    return this.onFocusChanged { f = it.isFocused }.focusable()
        .then(if (f) Modifier.border(2.dp, ring, RoundedCornerShape(16.dp)) else Modifier)
}

/** [fork] round 76 REVIEWS_ENTRY_76: the group's entry target (Compose's enter property). */
@OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)
@Suppress("DEPRECATION")
private fun Modifier.nuvioCEnterOn(target: FocusRequester): Modifier = this.focusProperties { enter = { target } }
