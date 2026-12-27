package com.nuvio.tv.ui.screens.player

import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.foundation.background
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.heightIn
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import com.nuvio.tv.R
import com.nuvio.tv.ui.components.MDBListRatingsRow
import com.nuvio.tv.ui.screens.detail.requestFocusAfterFrames
import com.nuvio.tv.ui.theme.NuvioTheme
import com.nuvio.tv.ui.util.nuvioCRuntime
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import androidx.compose.material.icons.filled.KeyboardArrowDown // [fork] round 89 arrow

// [fork] Nuvio C round 31 (switch `osd_about_tab`): the player's Cast panel gets an About tab, so you can check
// what you're watching without leaving it: title (episode name for a show), season / episode, air or release
// date, running time, ratings (three MDBList ratings for a film, the IMDb rating of the episode), genres and
// the synopsis. All of it is already in memory (the player's metadata and the ratings the details page
// loaded), and nothing is built until the panel opens, so playback isn't touched. App font throughout; the
// panel dims in HDR with the rest of the player (NuvioCOsdCastPanel).

/** What the About tab shows. */
internal data class NuvioCAboutInfo(
    val contentId: String?,
    val type: String?,
    val title: String,
    val line: String?,
    val synopsis: String?,
    val genres: List<String>,
    val season: Int?,
    val episode: Int?
)

internal fun nuvioCAboutInfo(controller: PlayerRuntimeController, ui: PlayerUiState): NuvioCAboutInfo {
    val season = ui.currentSeason
    val episode = ui.currentEpisode
    val video = if (season != null && episode != null) {
        controller.metaVideos.firstOrNull { it.season == season && it.episode == episode }
    } else null
    val isEpisode = video != null
    val title = when {
        isEpisode -> NuvioCEpisodeTitles.known(video!!) ?: ui.currentEpisodeTitle ?: video.title
        else -> ui.contentName ?: ui.title
    }.ifBlank { ui.title }
    val date = (video?.released)?.let(::nuvioCPrettyDate)
    val runtime = video?.runtime?.takeIf { it > 0 }?.let { nuvioCRuntime("$it") }
    val line = buildList {
        if (isEpisode) add("S$season · E$episode")
        if (date != null) add(date) else if (!isEpisode) ui.releaseYear?.takeIf { it.isNotBlank() }?.let { add(it) }
        if (runtime != null) add(runtime)
    }.joinToString(" · ").takeIf { it.isNotBlank() }
    return NuvioCAboutInfo(
        contentId = controller.contentId,
        type = controller.contentType,
        title = title,
        line = line,
        synopsis = (video?.overview?.takeIf { it.isNotBlank() } ?: ui.description)?.trim(),
        genres = controller.metaGenres.take(4),
        season = season,
        episode = episode
    )
}

private fun nuvioCPrettyDate(raw: String): String? = runCatching {
    LocalDate.parse(raw.take(10)).format(DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ENGLISH))
}.getOrNull()

/** About / Cast tabs at the top of the panel; [castContent] gets the tab row's requester for Up. */
@Composable
internal fun NuvioCAboutCastTabs(
    tab: Int,
    hasCast: Boolean,
    onTab: (Int) -> Unit,
    about: NuvioCAboutInfo,
    castContent: @Composable (FocusRequester) -> Unit,
    hasCrew: Boolean = false, // [fork] round 69: a third tab, Crew (index 2)
    crewContent: (@Composable (FocusRequester) -> Unit)? = null
) {
    val aboutTab = remember { FocusRequester() }
    val castTab = remember { FocusRequester() }
    val crewTab = remember { FocusRequester() }
    LaunchedEffect(Unit) { if (tab == 0) aboutTab.requestFocusAfterFrames() }
    val p70 = NuvioCPanels70.on // [fork] round 70: small pills, About in one tile, content height
    // [fork] round 122 PANEL_TABS_122
    val tabs122 = p70 && com.nuvio.tv.NuvioCFeatures.PANEL_TABS_122
    val focusManager = androidx.compose.ui.platform.LocalFocusManager.current
    var over by remember { mutableStateOf<Int?>(null) } // the tab under the highlight; null until one was
    val latestTab by androidx.compose.runtime.rememberUpdatedState(tab)
    if (tabs122) LaunchedEffect(over) { over?.let { o -> if (o != latestTab) { kotlinx.coroutines.delay(com.nuvio.tv.core.nuvioc.NuvioCRound122Rules.TAB_WAIT_MS); onTab(o) } } }
    val fill89 = p70 && nuvioCAboutFill89() // [fork] round 89: the About tile takes the whole frame
    Column(if (p70 && !fill89) Modifier.fillMaxWidth() else if (fill89) Modifier.fillMaxSize() else Modifier.fillMaxSize().padding(NuvioTheme.spacing.xl)) {
        if (p70 && com.nuvio.tv.NuvioCFeatures.INFO_HEADING_121) Text(stringResource(R.string.nuvio_c_osd_details).uppercase(), style = nuvioCPanelHeadingStyle(), maxLines = 1, modifier = Modifier.padding(start = 4.dp, top = 2.dp, bottom = 8.dp)) // [fork] round 121
        Row(horizontalArrangement = Arrangement.spacedBy(if (p70) 6.dp else 10.dp), verticalAlignment = Alignment.CenterVertically) {
            // [fork] round 122 PANEL_TABS_122: a tab opens as the highlight stays on it; OK goes into its list
            fun ok(t: Int) { if (tabs122 && tab == t) focusManager.moveFocus(androidx.compose.ui.focus.FocusDirection.Down) else onTab(t) }
            NuvioCTabPill(stringResource(R.string.nuvio_c_osd_story), tab == 0, aboutTab, { over = 0 }) { ok(0) }
            if (hasCast) NuvioCTabPill(stringResource(R.string.nuvio_c_osd_cast), tab == 1, castTab, { over = 1 }) { ok(1) }
            if (hasCrew && crewContent != null) NuvioCTabPill(stringResource(R.string.nuvio_c_osd_crew), tab == 2, crewTab, { over = 2 }) { ok(2) }
        }
        Spacer(Modifier.height(if (p70) 6.dp else NuvioTheme.spacing.md))
        val currentTab = when { tab == 2 && hasCrew && crewContent != null -> crewTab; tab == 0 || !hasCast -> aboutTab; else -> castTab }
        Box(Modifier.weight(1f, fill = !p70 || fill89).fillMaxWidth().then(
            // [fork] round 69b: Left or Right from the About text, the Cast list or the Crew list goes to the tabs
            if (tabs122) Modifier.onPreviewKeyEvent { e -> // round 122: to the next tab, as in Sources
                if (e.key != Key.DirectionLeft && e.key != Key.DirectionRight) return@onPreviewKeyEvent false
                if (e.type == KeyEventType.KeyDown) {
                    val all = listOfNotNull(0 to aboutTab, (1 to castTab).takeIf { hasCast }, (2 to crewTab).takeIf { hasCrew && crewContent != null })
                    com.nuvio.tv.core.nuvioc.NuvioCRound122Rules.step(all.size, all.indexOfFirst { it.first == tab }, if (e.key == Key.DirectionLeft) -1 else 1)
                        ?.let { runCatching { all[it].second.requestFocus() } }
                }
                true
            } else if (com.nuvio.tv.NuvioCFeatures.PANELS_V69B) Modifier.onPreviewKeyEvent { e ->
                if (e.key != Key.DirectionLeft && e.key != Key.DirectionRight) return@onPreviewKeyEvent false
                if (e.type == KeyEventType.KeyDown) runCatching { currentTab.requestFocus() }
                true
            } else Modifier
        )) {
            // round 122: a list opened from its tab leaves the highlight there; back from a person it takes it, as before
            androidx.compose.runtime.CompositionLocalProvider(LocalNuvioCListTakesFocus122 provides (!tabs122 || over == null)) {
            when {
                tab == 2 && hasCrew && crewContent != null -> crewContent(crewTab)
                tab == 0 || !hasCast -> NuvioCAboutContent(about)
                else -> castContent(castTab)
            }
            }
        }
    }
}

/** [fork] round 122: whether a list that has just been opened takes the highlight. */
internal val LocalNuvioCListTakesFocus122 = androidx.compose.runtime.compositionLocalOf { true }

@Composable
private fun NuvioCTabPill(label: String, selected: Boolean, requester: FocusRequester, onFocused: () -> Unit = {}, onClick: () -> Unit) {
    val p70 = NuvioCPanels70.on // [fork] round 70: small pills (selected 24% white, focus white)
    // [fork] round 76 OSD_ACCENT_TABS_76: official's tab look, focus = solid accent, selected = white
    if (p70 && com.nuvio.tv.NuvioCFeatures.OSD_ACCENT_TABS_76) {
        Surface(
            onClick = onClick,
            modifier = Modifier.focusRequester(requester).onFocusChanged { if (it.isFocused) onFocused() },
            shape = ClickableSurfaceDefaults.shape(RoundedCornerShape(50)),
            scale = ClickableSurfaceDefaults.scale(focusedScale = 1f),
            colors = ClickableSurfaceDefaults.colors(
                containerColor = if (selected) Color.White else NuvioCPanels70.TILE,
                contentColor = if (selected) Color.Black else Color.White,
                focusedContainerColor = NuvioTheme.colors.Secondary,
                focusedContentColor = NuvioTheme.colors.OnSecondary
            ),
            border = ClickableSurfaceDefaults.border(focusedBorder = androidx.tv.material3.Border.None)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium),
                modifier = Modifier.padding(horizontal = 13.dp, vertical = 5.dp)
            )
        }
        return
    }
    Surface(
        onClick = onClick,
        modifier = Modifier.focusRequester(requester),
        shape = ClickableSurfaceDefaults.shape(RoundedCornerShape(50)),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1f),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = if (p70) (if (selected) Color.White.copy(alpha = 0.24f) else NuvioCPanels70.TILE) else if (selected) Color.White.copy(alpha = 0.92f) else Color.White.copy(alpha = 0.10f),
            contentColor = if (p70) Color.White else if (selected) Color.Black else NuvioTheme.colors.TextPrimary,
            focusedContainerColor = if (p70) NuvioCPanels70.focusFill else Color.White, // [fork] round 71: accent focus
            focusedContentColor = if (p70) NuvioCPanels70.ink else Color.Black
        ),
        border = ClickableSurfaceDefaults.border(
            focusedBorder = if (p70) NuvioCPanels70.focusBorder(RoundedCornerShape(50)) else androidx.tv.material3.Border(androidx.compose.foundation.BorderStroke(2.dp, Color.White), shape = RoundedCornerShape(50))
        )
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium),
            modifier = Modifier.padding(horizontal = if (p70) 13.dp else 18.dp, vertical = if (p70) 5.dp else 8.dp)
        )
    }
}

@Composable
private fun NuvioCAboutContent(about: NuvioCAboutInfo) {
    val info: NuvioCPlayerInfoViewModel = hiltViewModel()
    LaunchedEffect(about.contentId, about.type) {
        com.nuvio.tv.core.NuvioCPerf.section("osd about") { info.bind(about.contentId, about.type) } // [fork] round 68 trace slice
    }
    val ratings by info.state.collectAsState()
    val scroll = rememberScrollState()
    val scope = rememberCoroutineScope()
    var focused by remember { mutableStateOf(false) }
    // [fork] round 39 osd_about_scroll: one glide towards a moving target instead of a new spring per key press,
    // so a held key scrolls at a steady, app-like speed and single presses stay smooth.
    val glide = remember { NuvioCAboutGlide() }
    // The text holds focus so Up / Down scroll a long synopsis; Up at the top goes back to the tabs.
    val p70 = NuvioCPanels70.on // [fork] round 70: About in one tile, as tall as its text up to about half the screen
    val fill89 = p70 && nuvioCAboutFill89() // [fork] round 89 OSD_ABOUT_FILL_89: the tile fills the frame, fade while more is below
    Box(if (fill89) Modifier.fillMaxSize().clip(NuvioCPanels70.TILE_SHAPE).background(NuvioCPanels70.TILE) else Modifier) {
    Column(
        Modifier
            .then(if (fill89) Modifier.fillMaxSize().padding(12.dp) else if (p70) Modifier.fillMaxWidth().heightIn(max = NuvioCPanels69.real(270.dp)).clip(NuvioCPanels70.TILE_SHAPE).background(NuvioCPanels70.TILE).padding(12.dp) else Modifier.fillMaxSize())
            .onFocusChanged { focused = it.isFocused }
            .onPreviewKeyEvent { event ->
                if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                if (com.nuvio.tv.NuvioCFeatures.OSD_ABOUT_SCROLL) {
                    val held = event.nativeKeyEvent.repeatCount > 0
                    return@onPreviewKeyEvent when (event.key) {
                        Key.DirectionDown -> { if (scroll.value < scroll.maxValue) glide.move(scope, scroll, +1, held); true }
                        Key.DirectionUp -> if (scroll.value > 0 || glide.target > 0) { glide.move(scope, scroll, -1, held); true } else false
                        else -> false
                    }
                }
                when (event.key) {
                    Key.DirectionDown -> if (scroll.value < scroll.maxValue) { scope.launch { scroll.animateScrollBy(160f) }; true } else true
                    Key.DirectionUp -> if (scroll.value > 0) { scope.launch { scroll.animateScrollBy(-160f) }; true } else false
                    else -> false
                }
            }
            .focusable()
            .verticalScroll(scroll),
        verticalArrangement = Arrangement.spacedBy(if (p70) 8.dp else 12.dp)
    ) {
        Text(
            text = about.title,
            style = if (p70) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.SemiBold,
            color = NuvioTheme.colors.TextPrimary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        if (com.nuvio.tv.NuvioCFeatures.ABOUT_LINES_127 && fill89) {
            val (facts, genres) = remember(about.line, about.genres) { com.nuvio.tv.core.nuvioc.NuvioCRound126Rules.aboutLines(about.line, about.genres) }
            if (facts != null || genres != null) Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                facts?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = NuvioTheme.colors.TextSecondary, maxLines = 2) }
                genres?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = NuvioTheme.colors.TextSecondary, maxLines = 2) }
            }
        }
        val line = if (com.nuvio.tv.NuvioCFeatures.ABOUT_LINES_127 && fill89) null else if (fill89) remember(about.line, about.genres) { nuvioCAboutLine89(about.line, about.genres) } else about.line
        line?.let {
            Text(it, style = MaterialTheme.typography.bodyMedium, color = NuvioTheme.colors.TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        val episodeRating = ratings.episodeRating(about.season, about.episode)
        val filmRatings = ratings.ratings
        if (episodeRating != null && com.nuvio.tv.NuvioCFeatures.IMDB_LOGO_EVERYWHERE) {
            com.nuvio.tv.ui.components.NuvioCImdbRating(episodeRating) // [fork] round 32
        } else if (episodeRating != null) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("IMDb", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = Color(0xFFF5C518))
                Text(episodeRating, style = MaterialTheme.typography.labelLarge, color = NuvioTheme.colors.TextPrimary)
            }
        } else if (filmRatings != null && about.season == null) {
            MDBListRatingsRow(ratings = filmRatings, order = ratings.order, maxItems = 3)
        } else if (com.nuvio.tv.NuvioCFeatures.OSD_ABOUT_SCROLL && about.contentId != null &&
            !nuvioCAboutRatingsGone(ratings, about.contentId, about.type)) {
            // [fork] round 39: the ratings line's room is kept while they load, so the synopsis never jumps under you.
            Spacer(Modifier.height(22.dp))
        }
        about.synopsis?.let {
            Text(it, style = MaterialTheme.typography.bodyMedium, color = NuvioTheme.colors.TextSecondary)
        }
        if (about.genres.isNotEmpty() && !fill89) {
            val genreLine = remember(about.genres) { about.genres.joinToString(" · ") } // [fork] round 68: built once
            Text(
                genreLine,
                style = MaterialTheme.typography.bodySmall,
                color = NuvioTheme.colors.TextSecondary.copy(alpha = 0.75f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
    if (fill89 && scroll.canScrollForward) { // [fork] round 89: more text below
        Box(
            Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(34.dp)
                .background(androidx.compose.ui.graphics.Brush.verticalGradient(listOf(NuvioCAboutFade89.copy(alpha = 0f), NuvioCAboutFade89))),
            contentAlignment = Alignment.BottomCenter
        ) {
            androidx.tv.material3.Icon(
                androidx.compose.material.icons.Icons.Default.KeyboardArrowDown, contentDescription = null,
                tint = Color.White.copy(alpha = 0.7f), modifier = Modifier.padding(bottom = 2.dp).height(18.dp)
            )
        }
    }
    }
}

/** [fork] round 89: the About tile's colour over the panel card (fade target). */
private val NuvioCAboutFade89 = Color(0xFF09090C)

private fun nuvioCAboutFill89(): Boolean =
    com.nuvio.tv.NuvioCFeatures.OSD_ABOUT_FILL_89 && NuvioCPanels70.frame

/** [fork] round 89: "2024 · 2h 46m" plus up to three genres, so genres never sit under a long synopsis. */
private fun nuvioCAboutLine89(line: String?, genres: List<String>): String? =
    com.nuvio.tv.core.nuvioc.NuvioCRound89Rules.aboutLine(line, genres)

/**
 * [fork] round 68 osd_about_v68: true once this title's ratings lookup has finished, so the held ratings space can
 * go. With nothing to show the line simply isn't drawn; while loading the space stays so the synopsis doesn't jump.
 */
internal fun nuvioCAboutRatingsGone(ratings: NuvioCPlayerRatings, contentId: String?, type: String?): Boolean =
    com.nuvio.tv.NuvioCFeatures.OSD_ABOUT_V68 && ratings.loaded && ratings.key == "${contentId?.takeIf { it.isNotBlank() }}|$type"

/** [fork] round 39 osd_about_scroll: steady scrolling for the About tab (see NuvioCAboutContent). */
internal class NuvioCAboutGlide {
    var target = 0f
        private set
    private var job: kotlinx.coroutines.Job? = null

    fun move(scope: kotlinx.coroutines.CoroutineScope, scroll: androidx.compose.foundation.ScrollState, dir: Int, held: Boolean) {
        val base = if (job?.isActive == true) target else scroll.value.toFloat()
        target = (base + dir * (if (held) 240f else 200f)).coerceIn(0f, scroll.maxValue.toFloat())
        job?.cancel()
        job = scope.launch {
            val from = scroll.value.toFloat()
            val distance = target - from
            if (distance == 0f) return@launch
            var done = 0f
            androidx.compose.animation.core.animate(
                0f, distance,
                animationSpec = androidx.compose.animation.core.tween(if (held) 110 else 170, easing = androidx.compose.animation.core.LinearOutSlowInEasing)
            ) { value, _ ->
                scroll.dispatchRawDelta(value - done)
                done = value
            }
        }
    }
}
