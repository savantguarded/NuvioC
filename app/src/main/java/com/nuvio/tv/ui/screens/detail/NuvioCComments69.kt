package com.nuvio.tv.ui.screens.detail

// [fork] Nuvio C round 69 COMMENTS_V69 (boards 8a, 8b): the details "Comments" row with Trakt, IMDb and TMDB.
// - Title "Comments". Tabs All / Trakt / IMDb / TMDB with each source's full count, then a sort pill (Most liked /
//   Newest). A tab only for a source that returned comments; one source = no tabs, its mark beside the title; none =
//   no row. Series keep the Show / Episode pills first (IMDb episode reviews need an episode IMDb ID; TMDB none).
// - Paging per source, no caps: the first page of each loads 1.2 s after the page opens, in parallel; the next page of
//   a source loads when focus gets within 5 cards of the end of what's loaded. The row is lazy.
// - All tab: Most liked takes turns between sources, each in its own order; Newest is one list by date.
// - Cards: source mark top right, likes as a bold number (IMDb helpful votes, Trakt likes; TMDB the rating chip),
//   IMDb review title, spoilers blurred with an amber Spoiler chip (the reader opens hidden, OK reveals).
// - Focus: Down from the row above lands on the selected tab; Down from the tabs to the last focused card of that tab
//   (the first, the first time); Up from any card to the selected tab; Up from the tabs to the row above.
// Leaf view model: no MetaDetailsUiState updates; the official Trakt-only loader stays idle while this is on.

import androidx.compose.material.icons.filled.Check
import android.os.Build
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.tv.material3.Card
import androidx.tv.material3.CardDefaults
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import com.nuvio.tv.data.local.TraktAuthDataStore
import com.nuvio.tv.data.local.TraktSettingsDataStore
import com.nuvio.tv.data.nuvioc.NuvioCCommentPage
import com.nuvio.tv.data.nuvioc.NuvioCCommentRules
import com.nuvio.tv.data.nuvioc.NuvioCCommentSources
import com.nuvio.tv.data.repository.TraktCommentsService
import com.nuvio.tv.domain.model.ContentType
import com.nuvio.tv.domain.model.Meta
import com.nuvio.tv.domain.model.TraktCommentReview
import com.nuvio.tv.domain.model.Video
import com.nuvio.tv.ui.theme.NuvioTheme
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class NuvioCCommentSourceState(val items: List<TraktCommentReview> = emptyList(), val total: Int = 0, val next: String? = null, val loadingMore: Boolean = false)
data class NuvioCComments69State(val key: String = "", val loading: Boolean = true, val sources: Map<String, NuvioCCommentSourceState> = emptyMap(), val expected: Set<String>? = null /* [fork] round 70: sources that can answer; null = not known yet */)

@HiltViewModel
class NuvioCComments69ViewModel @Inject constructor(
    @dagger.hilt.android.qualifiers.ApplicationContext private val appContext: android.content.Context,
    private val trakt: TraktCommentsService,
    private val traktSettings: TraktSettingsDataStore,
    private val traktAuth: TraktAuthDataStore,
    private val sources: NuvioCCommentSources
) : ViewModel() {
    private val _state = MutableStateFlow(NuvioCComments69State())
    val state: StateFlow<NuvioCComments69State> = _state.asStateFlow()
    private var job: Job? = null
    private var meta: Meta? = null
    private var episode: Video? = null
    private var first = true

    private fun isShow(m: Meta) = m.type == ContentType.SERIES || m.type == ContentType.TV || m.apiType in listOf("series", "tv", "show")

    fun bind(m: Meta, ep: Video?) {
        val key = m.id + "|" + (ep?.id ?: "")
        if (_state.value.key == key) return
        meta = m; episode = ep
        job?.cancel()
        _state.update { it.copy(key = key, loading = true) } // keep what's shown until the new answer starts (focus stays on the pills)
        job = viewModelScope.launch {
            // [fork] round 70 REVIEWS_STEADY: Trakt is fetched at once like official; only IMDb / TMDB wait for the batch
            val steady = com.nuvio.tv.NuvioCFeatures.REVIEWS_STEADY
            val waitOthers = first
            if (first && !steady) delay(1_200) // the existing deferred batch: the page settles first
            first = false
            val picked = if (com.nuvio.tv.NuvioCFeatures.COMMENTS_V69B) com.nuvio.tv.ui.screens.settings.NuvioCCommentSourcesPref.load(appContext) else NuvioCCommentRules.let { setOf(it.TRAKT, it.IMDB, it.TMDB) }
            // [fork] round 70 REVIEWS_V70: the Trakt tick in "Review sources" is official's showMetaComments key itself
            val traktOn = (com.nuvio.tv.NuvioCFeatures.REVIEWS_V70 || NuvioCCommentRules.TRAKT in picked) && runCatching { traktSettings.showMetaComments.first() && traktAuth.isAuthenticated.first() }.getOrDefault(false)
            if (_state.value.key == key) _state.update { st -> st.copy(expected = picked.filter { it != NuvioCCommentRules.TRAKT || traktOn }.filter { it != NuvioCCommentRules.TMDB || ep == null }.toSet()) }
            // [fork] round 69b: each source joins as soon as it answers (fastest first), no waiting for the slowest
            var fresh = true // the first answer replaces what was shown before; the rest join it
            val jobs = listOf(
                NuvioCCommentRules.TRAKT to async { if (traktOn) traktPage(m, ep, 1) else null },
                NuvioCCommentRules.IMDB to async { if (steady && waitOthers) delay(1_200); if (NuvioCCommentRules.IMDB in picked) imdbIdOf(m, ep)?.let { sources.imdb(it, null, imdbNewest) } else null },
                NuvioCCommentRules.TMDB to async { if (steady && waitOthers) delay(1_200); if (NuvioCCommentRules.TMDB in picked && ep == null) sources.tmdb(m.id.takeIf { !it.startsWith("tt") } ?: (m.imdbId ?: m.id), isShow(m), null) else null }
            )
            jobs.map { (s, j) -> launch {
                val p = j.await()?.takeIf { it.items.isNotEmpty() } ?: return@launch
                if (_state.value.key != key) return@launch
                val add = s to NuvioCCommentSourceState(p.items, maxOf(p.total, p.items.size), p.next)
                _state.update { it.copy(sources = if (fresh) mapOf(add) else it.sources + add) }
                fresh = false
            } }.forEach { it.join() }
            if (_state.value.key == key) _state.update { it.copy(loading = false, sources = if (fresh) emptyMap() else it.sources) }
        }
    }

    fun loadMore(source: String) {
        val m = meta ?: return
        val cur = _state.value.sources[source] ?: return
        val next = cur.next ?: return
        if (cur.loadingMore) return
        val key = _state.value.key
        _state.update { it.copy(sources = it.sources + (source to cur.copy(loadingMore = true))) }
        viewModelScope.launch {
            val page: NuvioCCommentPage? = when (source) {
                NuvioCCommentRules.TRAKT -> next.toIntOrNull()?.let { traktPage(m, episode, it) }
                NuvioCCommentRules.IMDB -> imdbIdOf(m, episode)?.let { sources.imdb(it, next, imdbNewest) }
                else -> sources.tmdb(m.id.takeIf { !it.startsWith("tt") } ?: (m.imdbId ?: m.id), isShow(m), next)
            }
            if (_state.value.key != key) return@launch
            _state.update { s ->
                val now = s.sources[source] ?: return@update s
                val seen = now.items.mapTo(HashSet()) { it.id }
                s.copy(sources = s.sources + (source to now.copy(
                    items = now.items + page?.items.orEmpty().filter { it.id !in seen },
                    next = page?.next, loadingMore = false
                )))
            }
        }
    }

    /**
     * [fork] round 70 REVIEWS_V70: the sort changed. IMDb is asked again in that order (Newest pages by submission
     * date), replacing its list; Trakt and TMDB are sorted on the TV.
     */
    private var imdbNewest = false
    private var resortJob: Job? = null
    fun setNewest(newest: Boolean) {
        if (newest == imdbNewest) return
        imdbNewest = newest
        val m = meta ?: return
        val key = _state.value.key
        if (_state.value.sources[NuvioCCommentRules.IMDB] == null) return
        resortJob?.cancel()
        resortJob = viewModelScope.launch {
            val p = imdbIdOf(m, episode)?.let { sources.imdb(it, null, newest) }?.takeIf { it.items.isNotEmpty() } ?: return@launch
            if (_state.value.key != key) return@launch
            _state.update { it.copy(sources = it.sources + (NuvioCCommentRules.IMDB to NuvioCCommentSourceState(p.items, maxOf(p.total, p.items.size), p.next))) }
        }
    }

    private suspend fun traktPage(m: Meta, ep: Video?, page: Int): NuvioCCommentPage? = runCatching {
        val p = trakt.getCommentsPage(meta = m, targetEpisode = ep, page = page)
        NuvioCCommentPage(p.items.map { it.copy(source = NuvioCCommentRules.TRAKT) }, p.itemCount, if (p.currentPage < p.pageCount) (p.currentPage + 1).toString() else null)
    }.getOrNull()

    private fun imdbIdOf(m: Meta, ep: Video?): String? =
        if (ep != null) ep.imdbId?.takeIf { it.startsWith("tt") }
        else (m.imdbId ?: m.id.substringBefore(':')).takeIf { it.startsWith("tt") }
}

private val CARD_SHAPE = RoundedCornerShape(16.dp)
private val AMBER = Color(0xFFFFB300)

@Composable
internal fun NuvioCComments69Row(
    meta: Meta,
    commentsMode: CommentsMode,
    episode: Video?,
    canToggleEpisodeComments: Boolean,
    onCommentsModeSelected: (CommentsMode) -> Unit,
    upFocusRequester: FocusRequester?,
    rowEntryFocusRequester: FocusRequester?,
    cardsFocusRequester: FocusRequester? = null, // [fork] round 69b: Up from the row below lands on the last focused card
    onCommentsEpisodeSelected: (Video) -> Unit = {}
) {
    val vm: NuvioCComments69ViewModel = hiltViewModel()
    val target = if (commentsMode == CommentsMode.EPISODE) episode else null
    LaunchedEffect(meta.id, target?.id) { vm.bind(meta, target) }
    val st by vm.state.collectAsState()
    if (st.loading && st.sources.isEmpty()) return // nothing drawn until a source answers: no empty row to stop on
    val counts = st.sources.mapValues { it.value.total }
    val tabs = NuvioCCommentRules.tabs(counts)
    if (st.sources.isEmpty() && !canToggleEpisodeComments) return

    var tab by remember(meta.id) { mutableStateOf(tabs.firstOrNull() ?: st.sources.keys.firstOrNull() ?: NuvioCCommentRules.TRAKT) }
    LaunchedEffect(tabs) { if (tabs.isNotEmpty() && tab !in tabs) tab = tabs.first() }
    var newest by remember { mutableStateOf(false) }
    val list = remember(st, tab, newest) {
        val ordered = listOf(NuvioCCommentRules.TRAKT, NuvioCCommentRules.IMDB, NuvioCCommentRules.TMDB)
            .mapNotNull { s -> st.sources[s]?.let { s to NuvioCCommentRules.sortSource(s, it.items, newest) } }
        if (tab == "all" || tabs.isEmpty()) NuvioCCommentRules.mergeAll(ordered.map { it.second }, newest)
        else ordered.firstOrNull { it.first == tab }?.second.orEmpty()
    }
    val tabRequesters = remember { HashMap<String, FocusRequester>() }
    fun tabReq(t: String) = tabRequesters.getOrPut(t) { FocusRequester() }
    val sortReq = remember { FocusRequester() }
    val showReq = remember { FocusRequester() }
    val episodeReq = remember { FocusRequester() }
    val selectedControl = if (tabs.isNotEmpty()) tabReq(tab) else if (canToggleEpisodeComments) (if (commentsMode == CommentsMode.EPISODE) episodeReq else showReq) else sortReq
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

    // load more: within 5 cards of the end of a source's loaded part (the All tab asks each source in turn)
    LaunchedEffect(focusedIndex, list.size, tab) {
        if (focusedIndex < 0) return@LaunchedEffect
        if (tab == "all" || tabs.isEmpty()) {
            st.sources.forEach { (s, v) -> if (NuvioCCommentRules.shouldLoadMore(focusedIndex, list.size, v.next != null)) vm.loadMore(s) }
        } else st.sources[tab]?.let { v -> if (NuvioCCommentRules.shouldLoadMore(focusedIndex, list.size, v.next != null)) vm.loadMore(tab) }
    }

    fun downIntoCards(): Boolean {
        if (list.isEmpty()) return false
        val id = lastFocused[tab]?.takeIf { want -> list.any { it.id == want } } ?: list.first().id
        val idx = list.indexOfFirst { it.id == id }.coerceAtLeast(0)
        scope.launch {
            runCatching { listState.scrollToItem(idx) }
            repeat(4) { if (cardReqs[id]?.let { r -> runCatching { r.requestFocus(); true }.getOrDefault(false) } == true) return@launch; androidx.compose.runtime.withFrameNanos { } }
        }
        return true
    }

    Column(Modifier.fillMaxWidth().padding(top = 20.dp, bottom = NuvioTheme.spacing.sm)) {
        Row(Modifier.padding(horizontal = com.nuvio.tv.ui.components.nuvioCDetailMargin), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Comments", style = MaterialTheme.typography.titleLarge, color = NuvioTheme.colors.TextPrimary)
            if (tabs.isEmpty()) st.sources.keys.firstOrNull()?.let { SourceMark(it) }
        }
        Spacer(Modifier.height(12.dp))
        Row(
            Modifier
                .padding(horizontal = com.nuvio.tv.ui.components.nuvioCDetailMargin)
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
                val entryOnMode = tabs.isEmpty() // no tabs: the row is entered on the selected Show / Episode pill
                Pill("Show", commentsMode == CommentsMode.TITLE, listOfNotNull(showReq, rowEntryFocusRequester.takeIf { entryOnMode && commentsMode == CommentsMode.TITLE })) { onCommentsModeSelected(CommentsMode.TITLE) }
                Pill(episode?.let { "Episode · S${it.season} E${it.episode}" + if (commentsMode == CommentsMode.EPISODE && com.nuvio.tv.NuvioCFeatures.COMMENTS_V69B) "  ▾" else "" } ?: "Episode", commentsMode == CommentsMode.EPISODE, listOfNotNull(episodeReq, rowEntryFocusRequester.takeIf { entryOnMode && commentsMode == CommentsMode.EPISODE })) {
                    // [fork] round 69b: in Episode mode the pill opens the episode picker, like official
                    if (commentsMode == CommentsMode.EPISODE && com.nuvio.tv.NuvioCFeatures.COMMENTS_V69B && allEpisodes.isNotEmpty()) { pickerSeason = episode?.season ?: allEpisodes.first().season; showPicker = true }
                    else onCommentsModeSelected(CommentsMode.EPISODE)
                }
                if (tabs.isNotEmpty()) Box(Modifier.width(1.dp).height(18.dp).background(Color.White.copy(alpha = 0.2f)))
            }
            tabs.forEach { t ->
                val label = when (t) { "all" -> "All"; NuvioCCommentRules.TRAKT -> "Trakt"; NuvioCCommentRules.IMDB -> "IMDb"; else -> "TMDB" }
                val count = if (t == "all") counts.values.sum() else counts[t] ?: 0
                Pill("$label  ${"%,d".format(count)}", t == tab, listOfNotNull(tabReq(t), rowEntryFocusRequester.takeIf { t == tab })) { tab = t }
            }
            if (list.isNotEmpty() || !canToggleEpisodeComments) Box {
                Pill((if (newest) "Newest" else "Most liked") + if (com.nuvio.tv.NuvioCFeatures.COMMENTS_V69B) "  ▾" else "", false, listOfNotNull(sortReq, rowEntryFocusRequester.takeIf { tabs.isEmpty() && !canToggleEpisodeComments }), outlined = true) {
                    if (com.nuvio.tv.NuvioCFeatures.COMMENTS_V69B) sortOpen = true else newest = !newest
                }
                if (sortOpen) SortDropdown(newest, onPick = { newest = it; sortOpen = false; runCatching { sortReq.requestFocus() } }, onDismiss = { sortOpen = false; runCatching { sortReq.requestFocus() } })
            }
        }
        Spacer(Modifier.height(10.dp))
        if (list.isEmpty()) {
            if (cardsFocusRequester != null) Box(Modifier.size(1.dp).focusRequester(cardsFocusRequester).focusProperties { canFocus = false })
            Text(if (st.loading) "Loading…" else "No comments yet", style = MaterialTheme.typography.bodyMedium, color = NuvioTheme.colors.TextSecondary,
                modifier = Modifier.padding(horizontal = com.nuvio.tv.ui.components.nuvioCDetailMargin))
            return@Column
        }
        LazyRow(
            state = listState,
            contentPadding = PaddingValues(horizontal = com.nuvio.tv.ui.components.nuvioCDetailMargin, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(NuvioTheme.spacing.md)
        ) {
            itemsIndexed(list, key = { _, r -> r.id }) { i, r ->
                val req = cardReqs.getOrPut(r.id) { FocusRequester() }
                val entryId = lastFocused[tab]?.takeIf { want -> list.any { it.id == want } } ?: list.first().id
                CommentCard69(
                    review = r,
                    modifier = Modifier
                        .then(if (cardsFocusRequester != null && r.id == entryId) Modifier.focusRequester(cardsFocusRequester) else Modifier)
                        .focusRequester(req)
                        .focusProperties { up = selectedControl }
                        .onFocusChanged { if (it.isFocused) { focusedIndex = i; lastFocused[tab] = r.id } },
                    onClick = { readerDir = 0; reader = i }
                )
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
        CommentOverlay(
            review = r,
            episode = target,
            canNavigatePrevious = idx > 0,
            canNavigateNext = idx < list.lastIndex,
            isLoadingNext = false,
            transitionDirection = readerDir,
            onPrevious = { readerDir = -1; reader = (idx - 1).coerceAtLeast(0) },
            onNext = { readerDir = 1; reader = (idx + 1).coerceAtMost(list.lastIndex) },
            onDismiss = {
                reader = null
                list.getOrNull(idx)?.id?.let { id -> scope.launch { runCatching { listState.scrollToItem(idx) }; androidx.compose.runtime.withFrameNanos { }; cardReqs[id]?.let { runCatching { it.requestFocus() } } } }
            }
        )
    }
}

@Composable
private fun Pill(label: String, selected: Boolean, requesters: List<FocusRequester>, outlined: Boolean = false, onClick: () -> Unit) {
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

/** The source mark: the ratings row's own logos (round 69b); round 69 drew coloured stand-ins. */
@Composable
private fun SourceMark(source: String) {
    if (com.nuvio.tv.NuvioCFeatures.COMMENTS_V69B) {
        val res = when (source) {
            NuvioCCommentRules.IMDB -> com.nuvio.tv.R.raw.imdb_logo_2016
            NuvioCCommentRules.TMDB -> com.nuvio.tv.R.raw.mdblist_tmdb
            else -> com.nuvio.tv.R.raw.trakt_tv_favicon
        }
        androidx.compose.foundation.Image(com.nuvio.tv.ui.util.rememberRawSvgPainter(res, 48.dp), contentDescription = source, modifier = Modifier.height(16.dp))
        return
    }
    when (source) {
        NuvioCCommentRules.IMDB -> Box(Modifier.background(Color(0xFFF5C518), RoundedCornerShape(3.dp)).padding(horizontal = 4.dp, vertical = 1.dp)) {
            Text("IMDb", fontSize = 10.sp, fontWeight = FontWeight.Black, color = Color.Black)
        }
        NuvioCCommentRules.TMDB -> Box(Modifier.background(Color(0xFF01B4E4), RoundedCornerShape(3.dp)).padding(horizontal = 4.dp, vertical = 1.dp)) {
            Text("TMDB", fontSize = 10.sp, fontWeight = FontWeight.Black, color = Color(0xFF0D253F))
        }
        else -> Box(Modifier.size(18.dp).background(Color(0xFFED1C24), CircleShape), contentAlignment = Alignment.Center) {
            Text("t", fontSize = 11.sp, fontWeight = FontWeight.Black, color = Color.White)
        }
    }
}

@Composable
private fun CommentCard69(review: TraktCommentReview, modifier: Modifier, onClick: () -> Unit) {
    Card(
        onClick = onClick,
        modifier = modifier.width(360.dp).height(230.dp),
        colors = CardDefaults.colors(containerColor = NuvioTheme.colors.BackgroundCard, focusedContainerColor = NuvioTheme.colors.BackgroundCard),
        border = CardDefaults.border(focusedBorder = androidx.tv.material3.Border(border = NuvioTheme.focusRing.border(NuvioTheme.spacing.xxs), shape = CARD_SHAPE)),
        shape = CardDefaults.shape(CARD_SHAPE),
        scale = CardDefaults.scale(focusedScale = 1.02f)
    ) {
        Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(review.authorDisplayName, style = MaterialTheme.typography.titleMedium, color = NuvioTheme.colors.TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                Spacer(Modifier.width(8.dp))
                SourceMark(review.source)
            }
            review.title?.let { Text(it, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = NuvioTheme.colors.TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis) }
            Box(Modifier.weight(1f, fill = false)) {
                val hide = review.hasSpoilerContent
                Text(
                    text = if (hide && Build.VERSION.SDK_INT < Build.VERSION_CODES.S) "Spoiler hidden" else review.comment,
                    style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 20.sp),
                    color = NuvioTheme.colors.TextSecondary,
                    maxLines = if (review.title != null) 4 else 5,
                    overflow = TextOverflow.Ellipsis,
                    modifier = if (hide && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) Modifier.blur(7.dp) else Modifier
                )
                if (hide) Box(Modifier.align(Alignment.Center).background(AMBER, RoundedCornerShape(50)).padding(horizontal = 10.dp, vertical = 3.dp)) {
                    Text("Spoiler", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.Black)
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                if (review.source != NuvioCCommentRules.TMDB) {
                    Icon(Icons.Default.ThumbUp, null, tint = NuvioTheme.colors.TextPrimary, modifier = Modifier.size(14.dp))
                    Text("%,d".format(review.likes), fontSize = 14.sp, fontWeight = FontWeight.Bold, color = NuvioTheme.colors.TextPrimary)
                }
                review.rating?.let { r ->
                    Box(Modifier.background(Color.White.copy(alpha = 0.12f), RoundedCornerShape(50)).padding(horizontal = 8.dp, vertical = 2.dp)) {
                        Text("★ $r/10", fontSize = 12.sp, color = NuvioTheme.colors.TextPrimary)
                    }
                }
            }
        }
    }
}

/** [fork] round 69b: the sort pill's dropdown (Most liked / Newest), opened under the pill. */
@Composable
private fun SortDropdown(newest: Boolean, onPick: (Boolean) -> Unit, onDismiss: () -> Unit) {
    val first = remember { FocusRequester() }
    androidx.compose.ui.window.Popup(
        alignment = Alignment.TopStart,
        offset = androidx.compose.ui.unit.IntOffset(0, with(androidx.compose.ui.platform.LocalDensity.current) { 38.dp.roundToPx() }),
        onDismissRequest = onDismiss,
        properties = androidx.compose.ui.window.PopupProperties(focusable = true)
    ) {
        LaunchedEffect(Unit) { runCatching { first.requestFocus() } }
        Column(
            Modifier.width(180.dp).background(Color(0xF2141519), RoundedCornerShape(14.dp)).padding(6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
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
