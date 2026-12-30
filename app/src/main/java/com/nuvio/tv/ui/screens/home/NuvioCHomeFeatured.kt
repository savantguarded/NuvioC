package com.nuvio.tv.ui.screens.home

import com.nuvio.tv.ui.screens.detail.nuvioCStrong126
import android.content.Context
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusGroup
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.Info
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.tv.material3.Border
import androidx.tv.material3.Button
import androidx.tv.material3.ButtonDefaults
import androidx.tv.material3.Card
import androidx.tv.material3.CardDefaults
import androidx.tv.material3.Icon
import androidx.tv.material3.IconButton
import androidx.tv.material3.IconButtonDefaults
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import coil3.compose.AsyncImage
import coil3.compose.AsyncImagePainter
import coil3.imageLoader
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.nuvio.tv.LocalContentFocusRequester
import com.nuvio.tv.NuvioCFeatures
import com.nuvio.tv.R
import com.nuvio.tv.core.di.NuvioCFeaturedTagline
import com.nuvio.tv.data.local.LayoutPreferenceDataStore
import com.nuvio.tv.data.repository.MDBListRepository
import com.nuvio.tv.domain.model.HomeLayout
import com.nuvio.tv.domain.model.MDBListRatings
import com.nuvio.tv.domain.model.Meta
import com.nuvio.tv.domain.model.MetaPreview
import com.nuvio.tv.ui.components.MDBListRatingsRow
import com.nuvio.tv.ui.components.NuvioCHeroAutoAdvanceEffect
import com.nuvio.tv.ui.components.NuvioCHeroSpec
import com.nuvio.tv.ui.components.NuvioCLogoSize
import com.nuvio.tv.ui.components.PlayManualOverrideDialog
import com.nuvio.tv.ui.components.nuvioCHomeMargin
import com.nuvio.tv.ui.theme.NuvioTheme
import com.nuvio.tv.ui.util.formatHeroRuntime
import com.nuvio.tv.ui.util.localizedContentType
import com.nuvio.tv.ui.util.localizedGenreLabel
import com.nuvio.tv.ui.util.nuvioCLogoContrast
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.async
import kotlinx.coroutines.launch
import javax.inject.Inject

// [fork] Nuvio C home_featured (2026-10-15): fourth home layout "Featured".
// A full-screen carousel of your hero catalogs (Settings > Layout > Hero catalogs) sits on top of
// Modern home. Play / Details / next-title arrow; Left / Right also page past the ends (Right from the
// arrow = next title, Left from Play = previous; both wrap round the ends with featured_wrap, so the
// sidebar is reached with Back; without it, Left on the first title reaches the sidebar).
// The real Modern rows show in the strip under the carousel (pushed down, drawn only below the
// carousel), so Down is one draw-only move of things already on screen: the carousel slides up, the
// rows slide into their usual place, then focus lands on them. Up on the first row, Back when Modern
// has nothing of its own to undo, or sidebar Home bring the carousel back on the same title.
// Stored as Modern + the `nuvio_c_home_featured` flag, so every Modern behaviour stays as it is.

/** True inside the Featured layout: Modern hero fades through between titles (synopsis style same as Collections). */
val LocalNuvioCHomeDetailText = staticCompositionLocalOf { false }

/**
 * [fork] home_featured: alpha for Modern's hero picture while it sits under the carousel. 0 with the
 * carousel up (the peek strip then shows the page colour the carousel fades into, not the top edge
 * of Modern's own backdrop), rising to 1 as the rows slide into place. Read at draw time.
 */
val LocalNuvioCFeaturedHeroAlpha = staticCompositionLocalOf<(() -> Float)?> { null }

internal object NuvioCFeaturedRules {
    private val YEAR = Regex("""\b(19|20)\d{2}\b""")

    data class Dot(val index: Int, val small: Boolean)

    /** featured_dots_five: up to [max] dots, the active one kept in the middle where it can be; an edge dot with more titles past it is small. */
    fun dotWindow(count: Int, active: Int, max: Int): List<Dot> {
        if (count <= 0) return emptyList()
        val shown = minOf(count, max)
        val current = active.coerceIn(0, count - 1)
        val start = (current - shown / 2).coerceIn(0, count - shown)
        val end = start + shown - 1
        return (start..end).map { i ->
            Dot(index = i, small = (i == start && start > 0) || (i == end && end < count - 1))
        }
    }

    fun contentIdOf(item: ContinueWatchingItem): String = when (item) {
        is ContinueWatchingItem.InProgress -> item.progress.contentId
        is ContinueWatchingItem.NextUp -> item.info.contentId
    }

    fun continueItemFor(ids: Collection<String?>, items: List<ContinueWatchingItem>): ContinueWatchingItem? {
        val wanted = ids.filterNotNull().filter { it.isNotBlank() }.toSet()
        if (wanted.isEmpty()) return null
        return items.firstOrNull { contentIdOf(it) in wanted }
    }

    /** Play button text: resume or play; season / episode when known. */
    data class Label(val resume: Boolean, val season: Int?, val episode: Int?)

    fun labelFor(cw: ContinueWatchingItem?): Label = when (cw) {
        null -> Label(false, null, null)
        is ContinueWatchingItem.InProgress -> Label(true, cw.progress.season, cw.progress.episode)
        is ContinueWatchingItem.NextUp -> Label(false, cw.info.season, cw.info.episode)
    }

    // ---- [fork] round 67 FEATURED_PLAY_TEXT_V67: what the Play pill says, from data already held ----
    enum class PlayKind67 { PLAY, PLAY_FIRST_EPISODE, RESUME_EPISODE, PLAY_NEXT, START_SEASON, PLAY_NEW_EPISODE, RESUME_FILM, WATCH_AGAIN }

    /** The Play pill's case: [minutesLeft] only for the Resume cases, null when unknown or under a minute. */
    data class PlayText67(val kind: PlayKind67, val season: Int? = null, val episode: Int? = null, val minutesLeft: Int? = null)

    /** Whole minutes left (rounded up), null when the length is unknown or nothing is left. Pure, for tests. */
    fun minutesLeft67(positionMs: Long, durationMs: Long): Int? {
        if (durationMs <= 0L || positionMs < 0L || positionMs >= durationMs) return null
        val left = durationMs - positionMs
        return ((left + 59_999L) / 60_000L).toInt().takeIf { it >= 1 }
    }

    /**
     * Round 67 Play pill case. Only Continue watching data and the watched list: no new lookups. A next episode that
     * isn't out yet keeps a plain Play. Pure, for tests.
     */
    fun playText67(cw: ContinueWatchingItem?, isShow: Boolean, filmWatched: Boolean): PlayText67 = when (cw) {
        null -> when {
            isShow -> PlayText67(PlayKind67.PLAY_FIRST_EPISODE)
            filmWatched -> PlayText67(PlayKind67.WATCH_AGAIN)
            else -> PlayText67(PlayKind67.PLAY)
        }
        is ContinueWatchingItem.InProgress -> {
            val p = cw.progress
            val left = minutesLeft67(p.position, p.duration)
            if (p.season != null && p.episode != null) PlayText67(PlayKind67.RESUME_EPISODE, p.season, p.episode, left)
            else PlayText67(PlayKind67.RESUME_FILM, minutesLeft = left)
        }
        is ContinueWatchingItem.NextUp -> {
            val i = cw.info
            when {
                !i.hasAired -> PlayText67(PlayKind67.PLAY)
                i.isNewSeasonRelease || (i.episode == 1 && i.season > 1) -> PlayText67(PlayKind67.START_SEASON, i.season, i.episode)
                i.isReleaseAlert -> PlayText67(PlayKind67.PLAY_NEW_EPISODE, i.season, i.episode)
                else -> PlayText67(PlayKind67.PLAY_NEXT, i.season, i.episode)
            }
        }
    }

    fun year(releaseInfo: String?): String? = releaseInfo?.let { YEAR.find(it)?.value }

    fun nextIndex(index: Int, count: Int): Int = if (count <= 0) 0 else (index + 1) % count
    fun previousIndex(index: Int, count: Int): Int = if (count <= 0) 0 else (index - 1 + count) % count

    /** Modern's rows viewport share of the screen (same numbers as ModernHomeContent). */
    fun rowsViewportFraction(landscapePosters: Boolean): Float = if (landscapePosters) 0.49f else 0.52f
}

@HiltViewModel
class NuvioCHomeFeaturedViewModel @Inject constructor(
    private val layoutStore: LayoutPreferenceDataStore,
    private val mdbListRepository: MDBListRepository,
    private val taglineSources: Set<@JvmSuppressWildcards NuvioCFeaturedTagline>,
    private val qualityRepo: com.nuvio.tv.data.quality.TitleQualityRepository, // [fork] round 66b
    private val qualityTmdb: com.nuvio.tv.core.tmdb.TmdbService,
    private val watchProgress: com.nuvio.tv.domain.repository.WatchProgressRepository, // [fork] round 67
    private val digitalDates: com.nuvio.tv.data.quality.NuvioCDigitalDatesSource, // [fork] round 67 quality_digital_gate
    @dagger.hilt.android.qualifiers.ApplicationContext private val appContext: android.content.Context, // [fork] round 91
    private val metaRepository: com.nuvio.tv.domain.repository.MetaRepository // [fork] round 128
) : ViewModel() {

    // ---- [fork] round 128 FEATURED_ADDON_TEXT_128: the meta add-on's synopsis, as on the details page ----
    /** Title id -> the add-on's synopsis; "" = it answered and has none. A title not in it hasn't been answered yet. */
    val addonTexts = androidx.compose.runtime.mutableStateMapOf<String, String>()
    private val textAsked = HashSet<String>()

    /** The slide on screen and the next two, the others when their turn comes: one answer each, kept by the app for Details too. */
    fun wantTexts(items: List<MetaPreview>, index: Int) {
        if (!com.nuvio.tv.NuvioCFeatures.FEATURED_ADDON_TEXT_128 || items.isEmpty()) return
        val start = index.coerceIn(0, items.size - 1)
        (items.drop(start) + items.take(start)).take(3).filter { textAsked.add(it.id) }.forEach { item ->
            viewModelScope.launch {
                val result = try {
                    metaRepository.getMetaFromAllAddons(type = item.apiType, id = item.id).first { it !is com.nuvio.tv.core.network.NetworkResult.Loading }
                } catch (stop: kotlinx.coroutines.CancellationException) { throw stop } catch (_: Exception) { null }
                val text = (result as? com.nuvio.tv.core.network.NetworkResult.Success)?.data?.description?.trim()
                val none = (result as? com.nuvio.tv.core.network.NetworkResult.Error)?.code == com.nuvio.tv.core.network.NetworkResult.META_NOT_FOUND_CODE
                if (text != null || none || result is com.nuvio.tv.core.network.NetworkResult.Success) addonTexts[item.id] = text.orEmpty()
                else textAsked.remove(item.id) // no network: its next turn asks again
            }
        }
    }

    // ---- [fork] round 67 featured_play_text_v67: watched films (Nuvio or the active tracker), for "Watch again" ----
    val watchedMovieIds: StateFlow<Set<String>> =
        (if (com.nuvio.tv.NuvioCFeatures.FEATURED_PLAY_TEXT_V67) watchProgress.observeWatchedMovieIds() else kotlinx.coroutines.flow.flowOf(emptySet()))
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptySet())

    // ---- [fork] round 66b featured_v66b: quality badges for every carousel title ----
    private val _quality = MutableStateFlow<Map<String, List<String>>>(emptyMap())
    /** Title id -> its quality labels (cache first, then one quiet background check per title). */
    val quality: StateFlow<Map<String, List<String>>> = _quality.asStateFlow()
    // [fork] round 66e: editions per title (any release), from the same cache answers, for the context line
    private val _editions = MutableStateFlow<Map<String, List<String>>>(emptyMap())
    val editions: StateFlow<Map<String, List<String>>> = _editions.asStateFlow()
    private fun keepEditions(id: String, q: com.nuvio.tv.data.quality.TitleQuality?) {
        val e = q?.editions?.map { it.label }?.takeIf { it.isNotEmpty() } ?: return
        _editions.update { it + (id to e) }
    }
    private val qualityAsked = HashSet<String>()
    private val qualityLock = kotlinx.coroutines.sync.Mutex()

    /** Once per title per visit, one at a time, after Home has settled: never while you scroll through slides. */
    fun prefetchQuality(items: List<MetaPreview>) {
        if (!com.nuvio.tv.NuvioCFeatures.FEATURED_V66B || !com.nuvio.tv.NuvioCFeatures.DETAIL_QUALITY_LINE) return
        val fresh = items.filter { qualityAsked.add(it.id) }
        if (fresh.isEmpty()) return
        // what the cache already knows shows at once
        val cached = fresh.filterNot { nuvioCGateUnknown(it) } // [fork] round 67: a recent film waits for the gate
            .mapNotNull { item -> qualityRepo.cache.peekMetaStale(item.id)?.quality?.labels?.takeIf { it.isNotEmpty() }?.let { item.id to it } }
        fresh.forEach { item -> keepEditions(item.id, qualityRepo.cache.peekMetaStale(item.id)?.quality) }
        if (cached.isNotEmpty()) _quality.update { it + cached }
        viewModelScope.launch {
            kotlinx.coroutines.delay(4_000)
            qualityLock.withLock {
                fresh.forEach { item -> runCatching { qualityOne(item) } }
            }
        }
    }

    // ---- [fork] round 105 FEATURED_READY_105: badges, taglines and facts for the slide on screen first, then the next ----
    private var wantedQuality: List<MetaPreview> = emptyList()
    private val qualitySettled = HashSet<String>()
    private val qualityTries = HashMap<String, Int>()
    private val qualityNextTry = HashMap<String, Long>()
    private var qualityWorker: kotlinx.coroutines.Job? = null

    /**
     * Badge lookups one at a time, in the order the carousel will show the titles from [index] on. A lookup that failed
     * (offline, a busy server, settings not loaded yet on a cold start) is asked again, up to three times; round 66b asked
     * in list order, 4 s after Home, and never again.
     */
    fun wantQuality(items: List<MetaPreview>, index: Int) {
        if (!com.nuvio.tv.NuvioCFeatures.FEATURED_V66B || !com.nuvio.tv.NuvioCFeatures.DETAIL_QUALITY_LINE || items.isEmpty()) return
        val fresh = items.filter { qualityAsked.add(it.id) }
        if (fresh.isNotEmpty()) {
            val cached = fresh.filterNot { nuvioCGateUnknown(it) }
                .mapNotNull { item -> qualityRepo.cache.peekMetaStale(item.id)?.quality?.labels?.takeIf { it.isNotEmpty() }?.let { item.id to it } }
            fresh.forEach { item -> keepEditions(item.id, qualityRepo.cache.peekMetaStale(item.id)?.quality) }
            if (cached.isNotEmpty()) _quality.update { it + cached }
        }
        val start = index.coerceIn(0, items.size - 1)
        wantedQuality = items.drop(start) + items.take(start)
        if (qualityWorker?.isActive == true) return
        qualityWorker = viewModelScope.launch {
            var done = 0
            while (true) {
                val open = wantedQuality.filter { it.id !in qualitySettled && (qualityTries[it.id] ?: 0) < 3 }
                if (open.isEmpty()) break
                val now = android.os.SystemClock.uptimeMillis()
                val item = open.firstOrNull { (qualityNextTry[it.id] ?: 0L) <= now }
                if (item == null) { kotlinx.coroutines.delay(500L); continue }
                val tries = (qualityTries[item.id] ?: 0) + 1
                qualityTries[item.id] = tries
                val settled = qualityLock.withLock { runCatching { qualityOne(item, lastTry = tries >= 3) }.getOrDefault(false) }
                if (settled) qualitySettled.add(item.id) else qualityNextTry[item.id] = android.os.SystemClock.uptimeMillis() + 2_000L * tries
                // the slide on screen and the next go straight away; the rest leave the start-up some air
                if (++done >= 2) kotlinx.coroutines.delay(600L)
            }
        }
    }

    private var infoWorker: kotlinx.coroutines.Job? = null
    /** Taglines and facts for the rest of the set, one after the other once the first two are asked. */
    fun prefetchInfos(items: List<MetaPreview>, index: Int) {
        if (items.size <= 2 || taglineSource == null) return
        val start = index.coerceIn(0, items.size - 1)
        val rest = (items.drop(start) + items.take(start)).drop(2)
        infoWorker?.cancel()
        infoWorker = viewModelScope.launch {
            kotlinx.coroutines.delay(2_500L)
            rest.forEach { item -> if (infoAsked.add(item.id)) { askInfo(item); kotlinx.coroutines.delay(300L) } }
        }
    }

    private val infoAsked = HashSet<String>()
    /** One TMDB answer for a title, asked again after 1, 3 and 8 s when it didn't come. */
    private fun askInfo(item: MetaPreview) {
        val source = taglineSource ?: return
        viewModelScope.launch {
            var info: com.nuvio.tv.core.di.NuvioCFeaturedInfo? = null
            for (wait in longArrayOf(0L, 1_000L, 3_000L, 8_000L)) {
                kotlinx.coroutines.delay(wait)
                info = try { source.infoFor(item) } catch (stop: kotlinx.coroutines.CancellationException) { throw stop } catch (_: Exception) { null }
                if (info != null) break
            }
            if (info == null) { infoAsked.remove(item.id); return@launch } // offline: the slide's next turn asks again
            if (com.nuvio.tv.NuvioCFeatures.FEATURED_BADGES) _infos.update { it + (item.id to info) }
            info.tagline?.takeIf { it.isNotBlank() }?.let { t -> _taglines.update { it + (item.id to t) } }
        }
    }

    /** Waits (bounded by the caller) until a title's tagline answer is in; for the first slide of a cold start. */
    suspend fun awaitInfo(id: String) { _infos.first { id in it } }

    /** [fork] round 67: a film that may be gated and whose dates aren't known yet (no cached badges shown for it). */
    private fun nuvioCGateUnknown(item: MetaPreview): Boolean {
        if (!com.nuvio.tv.NuvioCFeatures.QUALITY_DIGITAL_GATE) return false
        val isSeries = item.apiType.equals("series", true) || item.apiType.equals("tv", true)
        if (!com.nuvio.tv.data.quality.NuvioCDigitalGate.mayBeGated(isSeries, _infos.value[item.id]?.releaseDate ?: item.releaseInfo, java.time.LocalDate.now())) return false
        return nuvioCKnownDates(item.id) == null
    }

    private fun nuvioCKnownDates(id: String): com.nuvio.tv.data.quality.NuvioCDigitalDates? =
        com.nuvio.tv.ui.screens.detail.NuvioCDetailInfoStore.cached(id)?.takeIf { it.theatricalDate != null || it.anyHomeReleaseDate != null }
            ?.let { com.nuvio.tv.data.quality.NuvioCDigitalDates(it.theatricalDate, it.anyHomeReleaseDate) }
            ?: digitalDates.peek(id)

    /** False when the lookup could not be answered, so it is worth asking again. */
    private suspend fun qualityOne(item: MetaPreview, lastTry: Boolean = true): Boolean {
        val info = _infos.value[item.id] ?: taglineSource?.let { src -> runCatching { src.infoFor(item) }.getOrNull() }
        if (info == null && !lastTry) return false // round 105: its dates decide what to look up, so wait for them
        val isSeries = item.apiType.equals("series", true) || item.apiType.equals("tv", true)
        // [fork] round 67 QUALITY_DIGITAL_GATE: same rule as the details page, before any cache or lookup
        if (com.nuvio.tv.NuvioCFeatures.QUALITY_DIGITAL_GATE &&
            com.nuvio.tv.data.quality.NuvioCDigitalGate.mayBeGated(isSeries, info?.releaseDate ?: item.releaseInfo, java.time.LocalDate.now())) {
            val dates = nuvioCKnownDates(item.id) ?: digitalDates.datesFor(item.id, item.imdbId)
            if (dates != null && com.nuvio.tv.data.quality.NuvioCDigitalGate.gated(isSeries, dates.theatrical ?: info?.releaseDate, dates.anyHomeRelease, java.time.LocalDate.now())) {
                _quality.update { it - item.id }
                return true
            }
        }
        val t = com.nuvio.tv.data.quality.QualityTitle(
            id = item.id,
            imdbId = item.imdbId,
            isSeries = isSeries,
            released = info?.releaseDate,
            episodes = info?.lastAired?.let { (s, e, d) -> listOf(com.nuvio.tv.data.quality.QualityEpisode(s, e, d)) }.orEmpty(),
            name = item.name
        )
        if (isSeries && t.episodes.isEmpty()) return info != null
        val today = java.time.LocalDate.now()
        var plan = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) { com.nuvio.tv.data.quality.TitleQualityPlanner.plan(t, today) }
        val needs = plan as? com.nuvio.tv.data.quality.QualityPlan.NeedsImdb
        if (needs != null) {
            val imdb = kotlinx.coroutines.withTimeoutOrNull(5_000) { runCatching { qualityTmdb.tmdbToImdb(needs.tmdbId, if (isSeries) "series" else "movie") }.getOrNull() }
                ?: return false
            plan = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) { com.nuvio.tv.data.quality.TitleQualityPlanner.plan(t, today, imdbOverride = imdb) }
        }
        val lookup = plan as? com.nuvio.tv.data.quality.QualityPlan.Lookup ?: return true
        val hit = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { qualityRepo.cache.get(lookup.cacheKey) }
        if (hit != null) {
            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { qualityRepo.cache.link(item.id, lookup.cacheKey) }
            hit.quality?.labels?.takeIf { it.isNotEmpty() }?.let { l -> _quality.update { it + (item.id to l) } }
            keepEditions(item.id, hit.quality)
            return true
        }
        val (result, nextRefresh) = qualityRepo.lookup(lookup.targets, lookup.year, movieTitle = item.name)
        val found = result as? com.nuvio.tv.data.quality.QualityLookup.Found ?: return result !is com.nuvio.tv.data.quality.QualityLookup.Failed
        val now = System.currentTimeMillis()
        val c = com.nuvio.tv.data.quality.CachedQuality(com.nuvio.tv.data.quality.CachedKind.FOUND, found.quality, now,
            com.nuvio.tv.data.quality.TitleQualityPlanner.expiry(now, lookup.releaseDate, today, nextRefresh, found.quality))
        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { qualityRepo.cache.put(lookup.cacheKey, c, item.id) }
        found.quality.labels.takeIf { it.isNotEmpty() }?.let { l -> _quality.update { it + (item.id to l) } }
        keepEditions(item.id, found.quality)
        return true
    }

    /** null until the store has answered, so Home never flashes plain Modern first. */
    val featured: StateFlow<Boolean?> = layoutStore.nuvioCHomeFeatured
        .map<Boolean, Boolean?> { it }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    fun setFeatured(enabled: Boolean) {
        viewModelScope.launch {
            if (enabled) layoutStore.setLayout(HomeLayout.MODERN)
            layoutStore.setNuvioCHomeFeatured(enabled)
        }
    }

    internal val taglineSource: NuvioCFeaturedTagline? = taglineSources.firstOrNull()

    private val _ratings = MutableStateFlow<Map<String, MDBListRatings>>(emptyMap())
    val ratings: StateFlow<Map<String, MDBListRatings>> = _ratings.asStateFlow()
    private val _taglines = MutableStateFlow<Map<String, String>>(emptyMap())
    val taglines: StateFlow<Map<String, String>> = _taglines.asStateFlow()
    private val _infos = MutableStateFlow<Map<String, com.nuvio.tv.core.di.NuvioCFeaturedInfo>>(emptyMap()) // featured_badges
    val infos: StateFlow<Map<String, com.nuvio.tv.core.di.NuvioCFeaturedInfo>> = _infos.asStateFlow()
    private val asked = HashSet<String>()
    // [fork] featured_cold_start: titles whose MDBList answer is in (with or without ratings)
    private val _ratingsDone = MutableStateFlow<Set<String>>(emptySet())
    val ratingsDone: StateFlow<Set<String>> = _ratingsDone.asStateFlow()

    private val ratingsAsked108 = HashSet<String>()

    /**
     * [fork] round 108 FEATURED_FIRST_108: a title's ratings, counted as asked only when they really were. On a cold start the
     * first slide is up before the "show ratings" setting has been read; it was ticked off then, and never asked again. An
     * answer that fails (network not up yet) is asked for again after 1.5, 4 and 10 s.
     */
    private fun askRatings108(item: MetaPreview, wantRatings: Boolean) {
        if (!wantRatings || !ratingsAsked108.add(item.id)) return
        viewModelScope.launch {
            try {
                for (wait in longArrayOf(0L, 1_500L, 4_000L, 10_000L)) {
                    kotlinx.coroutines.delay(wait)
                    val result = try {
                        mdbListRepository.getRatingsForMeta(item.toMdbMeta(), fallbackItemId = item.id, fallbackItemType = item.apiType)
                    } catch (stop: kotlinx.coroutines.CancellationException) { throw stop } catch (_: Exception) { null } ?: continue
                    if (!result.ratings.isEmpty()) _ratings.update { it + (item.id to result.ratings) }
                    break
                }
            } finally {
                _ratingsDone.update { it + item.id }
            }
        }
    }

    /** Ratings (MDBList, when shown on the hero) and tagline for a title, once per title per visit. */
    fun prefetch(item: MetaPreview, wantRatings: Boolean) {
        if (com.nuvio.tv.NuvioCFeatures.FEATURED_READY_105 && item.id in asked && infoAsked.add(item.id)) askInfo(item) // [fork] round 105: its facts failed last time
        if (com.nuvio.tv.NuvioCFeatures.FEATURED_FIRST_108) askRatings108(item, wantRatings) // [fork] round 108
        if (!asked.add(item.id)) return
        if (wantRatings && !com.nuvio.tv.NuvioCFeatures.FEATURED_FIRST_108) {
            viewModelScope.launch {
                try {
                    val result = runCatching {
                        mdbListRepository.getRatingsForMeta(item.toMdbMeta(), fallbackItemId = item.id, fallbackItemType = item.apiType)
                    }.getOrNull()
                    val ratings = result?.ratings?.takeIf { !it.isEmpty() } ?: return@launch
                    _ratings.update { it + (item.id to ratings) }
                } finally {
                    _ratingsDone.update { it + item.id }
                }
            }
        }
        if (com.nuvio.tv.NuvioCFeatures.FEATURED_READY_105) { if (infoAsked.add(item.id)) askInfo(item); return } // [fork] round 105
        val source = taglineSource ?: return
        viewModelScope.launch {
            // featured_badges: one TMDB answer (cached) gives the tagline and the release facts for the chip
            var answer = runCatching { source.infoFor(item) }.getOrNull()
            if (answer == null && com.nuvio.tv.NuvioCFeatures.FEATURED_TAGLINE_HOLD_90) {
                // [fork] round 90: a slow or refused TMDB answer is asked once more
                kotlinx.coroutines.delay(4_000L)
                answer = runCatching { source.infoFor(item) }.getOrNull()
            }
            val info = answer ?: return@launch
            if (com.nuvio.tv.NuvioCFeatures.FEATURED_BADGES) _infos.update { it + (item.id to info) }
            val tagline = info.tagline?.takeIf { it.isNotBlank() } ?: return@launch
            _taglines.update { it + (item.id to tagline) }
        }
    }

    // ---- [fork] round 91 FEATURED_LAST_SET_91: the last carousel set saved on this TV for the profile ----
    private val _lastSet = MutableStateFlow<Pair<Int, List<MetaPreview>>>(0 to emptyList())
    /** (profile, titles) of the saved set; empty until loaded or when none is saved. */
    val lastSet: StateFlow<Pair<Int, List<MetaPreview>>> = _lastSet.asStateFlow()
    private var lastWritten: String? = null

    init {
        if (com.nuvio.tv.NuvioCFeatures.FEATURED_LAST_SET_91) viewModelScope.launch {
            val profile = com.nuvio.tv.core.nuvioc.NuvioCActiveProfile.id()
            val saved = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { NuvioCFeaturedLastSetStore.load(appContext, profile) }
                ?: return@launch
            // seeded first, so the saved slides open with their tagline and scores; fresh answers replace them
            if (com.nuvio.tv.NuvioCFeatures.FEATURED_BADGES) _infos.update { saved.infos + it }
            _taglines.update { saved.infos.mapNotNull { (id, i) -> i.tagline?.takeIf { t -> t.isNotBlank() }?.let { id to it } }.toMap() + it }
            _ratings.update { saved.ratings + it }
            _ratingsDone.update { it + saved.ratingsDone }
            _lastSet.value = profile to saved.items
        }
    }

    /** Saves the set on screen with what is known about it (skipped when nothing changed). */
    fun saveLastSet(items: List<MetaPreview>) {
        if (!com.nuvio.tv.NuvioCFeatures.FEATURED_LAST_SET_91 || items.isEmpty()) return
        val profile = com.nuvio.tv.core.nuvioc.NuvioCActiveProfile.id()
        val ids = items.map { it.id }.toSet()
        val infos = _infos.value.filterKeys { it in ids }.mapValues { (_, i) -> i.copy(contextTag = null) }
        val withTaglines = _taglines.value.filterKeys { it in ids }.entries.fold(infos) { acc, (id, t) ->
            acc + (id to (acc[id]?.copy(tagline = acc[id]?.tagline ?: t) ?: com.nuvio.tv.core.di.NuvioCFeaturedInfo(tagline = t)))
        }
        // round 128: saved with the add-on's words, so the next start opens on them
        val told = items.map { i -> addonTexts[i.id]?.takeIf { it.isNotEmpty() }?.let { i.copy(description = it) } ?: i }
        val set = NuvioCFeaturedLastSet(told, withTaglines, _ratings.value.filterKeys { it in ids }, _ratingsDone.value.intersect(ids))
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            val text = NuvioCFeaturedLastSetStore.encode(set)
            if (text == lastWritten) return@launch
            NuvioCFeaturedLastSetStore.save(appContext, profile, text)
            lastWritten = text
        }
    }

    private fun MetaPreview.toMdbMeta(): Meta = Meta(
        id = id,
        type = type,
        name = name,
        poster = poster,
        posterShape = posterShape,
        background = background,
        logo = logo,
        description = description,
        releaseInfo = releaseInfo,
        imdbRating = imdbRating,
        genres = genres,
        runtime = runtime,
        director = director,
        cast = emptyList(),
        videos = emptyList(),
        country = country,
        awards = null,
        language = language,
        links = links
    )
}

/** Callbacks Home already has, passed through to the carousel. */
internal class NuvioCFeaturedActions(
    val onNavigateToDetail: (String, String, String) -> Unit,
    val onContinueWatchingClick: (ContinueWatchingItem) -> Unit,
    val onContinueWatchingStartFromBeginning: (ContinueWatchingItem) -> Unit,
    val onContinueWatchingPlayManually: (ContinueWatchingItem) -> Unit,
    /** itemId, type, backdrop, manual source selection: details page with official "play on load". */
    val onPlayFromDetails: ((String, String, String?, Boolean) -> Unit)?,
    val autoplayEnabled: Boolean
)

/**
 * Home's Modern branch goes through here. Off (switch, or Modern chosen in settings) = [content]
 * exactly as before.
 */
@Composable
internal fun NuvioCFeaturedGate(
    uiState: HomeUiState,
    scrollToTopTrigger: Int,
    actions: NuvioCFeaturedActions,
    content: @Composable () -> Unit
) {
    if (!NuvioCFeatures.HOME_FEATURED) {
        content()
        return
    }
    val viewModel: NuvioCHomeFeaturedViewModel = hiltViewModel()
    val featured by viewModel.featured.collectAsStateWithLifecycle()
    when (featured) {
        null -> Box(Modifier.fillMaxSize())
        false -> content()
        true -> {
            val nuvioCHold = androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) } // [fork] round 34
            androidx.compose.runtime.CompositionLocalProvider(
                LocalNuvioCDescScroll provides NuvioCDescScroll(uiState.heroDescriptionAutoScrollEnabled, nuvioCHold)
            ) { NuvioCFeaturedHome(uiState, scrollToTopTrigger, viewModel, actions, content) }
        }
    }
}

private val SLIDE_MS = if (com.nuvio.tv.NuvioCFeatures.FEATURED_V66C) 300 else if (com.nuvio.tv.NuvioCFeatures.FEATURED_V66B) 380 else if (com.nuvio.tv.NuvioCFeatures.CAROUSEL_CW_FADE) 300 else if (com.nuvio.tv.NuvioCFeatures.FEATURED_FAST_FOCUS) 260 else 380

/** [fork] round 52 carousel_cw_fade: how far (share of its height) the carousel rises while it fades. */
private const val CAROUSEL_FADE_LIFT = 0.18f
private val PEEK = 76.dp
private val FEATURED_TOP_SAFE = 40.dp // [fork] featured_synopsis_six: the text block never rises above this
internal const val FEATURED_SYNOPSIS_LINES = 6

@OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)
@Composable
private fun NuvioCFeaturedHome(
    uiState: HomeUiState,
    scrollToTopTrigger: Int,
    viewModel: NuvioCHomeFeaturedViewModel,
    actions: NuvioCFeaturedActions,
    content: @Composable () -> Unit
) {
    // [fork] round 91 FEATURED_LAST_SET_91: with no fresh titles yet at start, open on the set saved on this TV for
    // the profile; the fresh set takes over at the next slide change (at once when the carousel is off screen).
    val nuvioCFresh = uiState.heroItems
    val nuvioCLastPair by viewModel.lastSet.collectAsStateWithLifecycle()
    val nuvioCLast = if (com.nuvio.tv.NuvioCFeatures.FEATURED_LAST_SET_91 && nuvioCLastPair.first == com.nuvio.tv.core.nuvioc.NuvioCActiveProfile.id())
        nuvioCLastPair.second else emptyList()
    var nuvioCOnLast by remember { mutableStateOf<Boolean?>(null) } // null = not decided yet
    if (com.nuvio.tv.NuvioCFeatures.FEATURED_LAST_SET_91) LaunchedEffect(nuvioCFresh.isEmpty(), nuvioCLast.isEmpty()) {
        if (nuvioCOnLast == null) nuvioCOnLast = com.nuvio.tv.core.nuvioc.NuvioCRound91Rules.openOnLast(nuvioCFresh.isEmpty(), nuvioCLast.isEmpty())
    }
    val nuvioCShowingLast = nuvioCOnLast == true && nuvioCLast.isNotEmpty()
    val items = if (nuvioCShowingLast) nuvioCLast else nuvioCFresh
    val available = uiState.heroSectionEnabled && items.isNotEmpty()
    val scope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current
    val outerRequester = LocalContentFocusRequester.current
    val rowsRequester = remember { FocusRequester() }
    val playRequester = remember { FocusRequester() }
    val detailsRequester = remember { FocusRequester() }
    val nextRequester = remember { FocusRequester() }
    val previousRequester = remember { FocusRequester() } // [fork] round 51 featured_buttons

    var shown by rememberSaveable { mutableStateOf(true) }
    var index by rememberSaveable { mutableIntStateOf(0) }
    var activeId by rememberSaveable { mutableStateOf<String?>(null) }
    var lastButton by rememberSaveable { mutableIntStateOf(0) } // 0 Play, 1 Details, 2 next arrow, 3 previous arrow (round 51)
    var rowsFocused by remember { mutableStateOf(false) }
    // [fork] round 39 home_open_carousel: only a key you pressed in the rows counts as "you moved into the rows".
    // At start-up Modern can hand its first row focus by itself (Continue Watching loads first), which used to make
    // the carousel stand aside when its titles arrived, so Home sometimes opened on Continue Watching.
    var rowsByUser by rememberSaveable { mutableStateOf(false) }
    val rowsTaken = if (com.nuvio.tv.NuvioCFeatures.HOME_OPEN_CAROUSEL) rowsFocused && rowsByUser else rowsFocused
    var sliding by remember { mutableStateOf(false) }
    // [fork] round 66e cw_transition_v66e: the carousel stays built (hidden) for a while after moving into the rows
    var nuvioCKeepBuilt by remember { mutableStateOf(false) }
    var interaction by remember { mutableIntStateOf(0) }
    val idleClock = com.nuvio.tv.ui.components.rememberNuvioCIdleClock() // [fork] idle_timer_light
    val carouselOn = shown && available
    // [fork] featured_cold_start: while the carousel's titles are still loading (fresh start), Home's rows
    // already wait in their place under it instead of sitting at the top and jumping down when the
    // carousel arrives. Gives up after 6 s if no titles come (rows then take the screen as before).
    val coldStart = com.nuvio.tv.NuvioCFeatures.FEATURED_COLD_START
    var awaitExpired by remember { mutableStateOf(false) }
    val awaiting = coldStart && shown && !awaitExpired && uiState.heroSectionEnabled && items.isEmpty() && !rowsTaken
    if (coldStart) LaunchedEffect(Unit) { kotlinx.coroutines.delay(6_000); awaitExpired = true }
    val progress = remember { Animatable(if (carouselOn || awaiting) 0f else 1f) } // 0 = carousel, 1 = rows

    fun buttonRequester(i: Int) = when (i) { 1 -> detailsRequester; 2 -> nextRequester; 3 -> previousRequester; else -> playRequester }

    // [fork] round 91: every slide change goes through here; while the saved set is on screen and the fresh set is in,
    // the change lands in the fresh set (after the title on screen when it is there too).
    fun nuvioCStep(dir: Int) {
        if (nuvioCShowingLast && nuvioCFresh.isNotEmpty()) {
            val i = com.nuvio.tv.core.nuvioc.NuvioCRound91Rules.entryIndex(nuvioCFresh.map { it.id }, activeId, dir)
            activeId = nuvioCFresh.getOrNull(i)?.id
            index = i
            nuvioCOnLast = false
            return
        }
        index = if (dir < 0) NuvioCFeaturedRules.previousIndex(index, items.size) else NuvioCFeaturedRules.nextIndex(index, items.size)
    }

    // Same title kept when the list is rebuilt (enrichment, catalogs arriving, refresh).
    LaunchedEffect(items) {
        index = com.nuvio.tv.ui.components.NuvioCHeroAutoAdvance.indexAfterListChange(items, activeId, index)
    }
    LaunchedEffect(index, items) { activeId = items.getOrNull(index)?.id }
    // [fork] round 66 featured_v66: in the frame a reloaded list arrives, before the effect above moves the index, the
    // slide already shows the same title (by id), never whatever sits at the old position (the "two titles" flicker).
    val nuvioCListSeen = remember { arrayOfNulls<List<MetaPreview>>(1) }
    val nuvioCShownIndex = if (com.nuvio.tv.NuvioCFeatures.FEATURED_V66 && nuvioCListSeen[0] != null && nuvioCListSeen[0] !== items)
        com.nuvio.tv.ui.components.NuvioCHeroAutoAdvance.indexAfterListChange(items, activeId, index) else index
    SideEffect { if (nuvioCListSeen[0] == null || index == nuvioCShownIndex) nuvioCListSeen[0] = items }

    fun goToRows() {
        if (!shown || sliding) return
        scope.launch {
            sliding = true
            if (com.nuvio.tv.NuvioCFeatures.CW_TRANSITION_V66E) nuvioCKeepBuilt = true
            shown = false
            if (com.nuvio.tv.NuvioCFeatures.FEATURED_FAST_FOCUS) {
                // Focus goes to the rows at once (the slide only moves pictures), so the first card is
                // focused on the first frame and Right / OK work while the rows are still rising.
                withFrameNanos { }
                runCatching { rowsRequester.requestFocus() }
                progress.animateTo(1f, tween(SLIDE_MS, easing = FastOutSlowInEasing))
                sliding = false
            } else {
                progress.animateTo(1f, tween(SLIDE_MS, easing = FastOutSlowInEasing))
                sliding = false
                withFrameNanos { }
                runCatching { rowsRequester.requestFocus() }
            }
        }
    }

    fun goToCarousel() {
        if (shown || !available || sliding) return
        // [fork] round 66e cw_transition_v66e: still built = the move starts on the first frame; focus follows once the
        // buttons are enabled (keys are dropped while sliding, so nothing can land in between)
        if (com.nuvio.tv.NuvioCFeatures.CW_TRANSITION_V66E && nuvioCKeepBuilt) {
            scope.launch {
                sliding = true
                shown = true
                val move = launch { progress.animateTo(0f, tween(SLIDE_MS, easing = FastOutSlowInEasing)) }
                withFrameNanos { }
                runCatching { buttonRequester(lastButton).requestFocus() }
                move.join()
                sliding = false
            }
            return
        }
        scope.launch {
            sliding = true
            shown = true
            withFrameNanos { }
            // featured_rows_light: the slide is built in the frame after `shown` flips; ask once it exists
            if (com.nuvio.tv.NuvioCFeatures.FEATURED_ROWS_LIGHT) withFrameNanos { }
            runCatching { buttonRequester(lastButton).requestFocus() }
            progress.animateTo(0f, tween(SLIDE_MS, easing = FastOutSlowInEasing))
            sliding = false
        }
    }

    // [fork] round 66e cw_transition_v66e: 20 s in the rows, then the hidden carousel is let go (featured_rows_light)
    if (com.nuvio.tv.NuvioCFeatures.CW_TRANSITION_V66E) LaunchedEffect(shown, sliding, nuvioCKeepBuilt) {
        if (nuvioCKeepBuilt && !shown && !sliding) {
            kotlinx.coroutines.delay(20_000)
            nuvioCKeepBuilt = false
        }
    }
    // Hero items arriving after you already moved into the rows never pop the carousel over you.
    LaunchedEffect(available) {
        if (available && rowsTaken) {
            shown = false
            progress.snapTo(1f)
        }
    }
    // Opening / coming back to Home with the carousel up: focus its last button (Modern can't take it).
    LaunchedEffect(carouselOn, awaiting) {
        if (carouselOn && !sliding) {
            if (progress.value != 0f) progress.snapTo(0f)
            repeat(2) { withFrameNanos { } }
            runCatching { buttonRequester(lastButton).requestFocus() }
        } else if (!carouselOn && !sliding && !awaiting && progress.value != 1f) {
            progress.snapTo(1f)
        }
        // [fork] offline_home: no titles for the carousel once the wait is over, so the rows take focus.
        if (com.nuvio.tv.NuvioCFeatures.OFFLINE_HOME && !available && !awaiting && !sliding && !rowsFocused) {
            repeat(2) { withFrameNanos { } }
            runCatching { rowsRequester.requestFocus() }
        }
    }
    // Sidebar "Home" again (scroll to top) = back to the carousel.
    var lastScrollTrigger by rememberSaveable { mutableIntStateOf(scrollToTopTrigger) }
    LaunchedEffect(scrollToTopTrigger) {
        if (scrollToTopTrigger != lastScrollTrigger) {
            lastScrollTrigger = scrollToTopTrigger
            // [fork] featured_home_clean (round 14): Home from deep in the rows left the first Continue
            // Watching card in its enlarged "selected" look under the carousel (Modern restored focus to
            // it while the carousel took focus), so the row title was cut off in the peek strip. Now
            // the rows settle on the first card first, then the carousel comes back exactly as Up from
            // the first row does.
            if (com.nuvio.tv.NuvioCFeatures.FEATURED_HOME_CLEAN && !shown && available) {
                runCatching { rowsRequester.requestFocus() }
                repeat(3) { withFrameNanos { } }
                if (com.nuvio.tv.NuvioCFeatures.HOME_TOP_SETTLE) {
                    // [fork] round 87: from deep in the rows the first row takes longer than 120 ms to be built and
                    // focused on the TV; wait for real focus in the rows (up to 0.9 s), then let it settle a moment.
                    var waited = 0L
                    while (!rowsFocused && waited < 900L) { kotlinx.coroutines.delay(30); waited += 30 }
                    kotlinx.coroutines.delay(160)
                } else kotlinx.coroutines.delay(120)
            }
            goToCarousel()
            if (com.nuvio.tv.NuvioCFeatures.HOME_TOP_SETTLE) {
                // [fork] round 87: a late focus restore inside the rows (Continue Watching's first card) must not pull
                // focus out from under the carousel; for 1.5 s any such grab goes back to the carousel's button.
                var guard = 0L
                while (guard < 1_500L) {
                    kotlinx.coroutines.delay(50); guard += 50
                    if (shown && !sliding && rowsFocused) runCatching { buttonRequester(lastButton).requestFocus() }
                }
            }
        }
    }
    // Back from the rows keeps official behaviour (sidebar); the carousel comes back through Up on the
    // first row or the sidebar's Home.

    val activeItem = items.getOrNull(index.coerceIn(0, (items.size - 1).coerceAtLeast(0)))
    val cwItems = uiState.continueWatchingItems
    val activeCw = remember(activeItem?.id, activeItem?.imdbId, cwItems) {
        activeItem?.let { NuvioCFeaturedRules.continueItemFor(listOf(it.id, it.imdbId), cwItems) }
    }
    // Play: a Continue Watching title resumes exactly as its CW card would; anything else opens the
    // details page with official "play on load" (as post-play "Play" does), so its own logic picks
    // the resume point / next unwatched episode / first episode and the sources.
    fun play(manual: Boolean) {
        val item = activeItem ?: return
        val cw = activeCw
        when {
            cw != null && manual -> actions.onContinueWatchingPlayManually(cw)
            cw != null -> actions.onContinueWatchingClick(cw)
            actions.onPlayFromDetails != null -> actions.onPlayFromDetails.invoke(item.id, item.apiType, item.backdropUrl, manual)
            else -> {
                if (com.nuvio.tv.NuvioCFeatures.FEATURED_SEED) HeroBackdropState.seedNext(item.backdropUrl)
                actions.onNavigateToDetail(item.id, item.apiType, "")
            }
        }
    }
    var showPlayOptions by remember { mutableStateOf(false) }
    val canResumeFromStart = activeCw is ContinueWatchingItem.InProgress
    val playLongPress: (() -> Unit)? = if (actions.autoplayEnabled || canResumeFromStart) {
        { showPlayOptions = true }
    } else null

    // Ratings and tagline for this title and the next, so a slide change finds them ready.
    val wantRatings = uiState.mdbListShowOnHero
    LaunchedEffect(index, items, wantRatings) {
        if (items.isEmpty()) return@LaunchedEffect
        items.getOrNull(index)?.let { viewModel.prefetch(it, wantRatings) }
        if (items.size > 1) viewModel.prefetch(items[NuvioCFeaturedRules.nextIndex(index, items.size)], wantRatings)
    }
    LaunchedEffect(index, items) { viewModel.wantTexts(items, index) } // [fork] round 128
    val ratings by viewModel.ratings.collectAsStateWithLifecycle()
    val ratingsDone by viewModel.ratingsDone.collectAsStateWithLifecycle() // [fork] featured_cold_start
    val taglines by viewModel.taglines.collectAsStateWithLifecycle()
    val infos by viewModel.infos.collectAsStateWithLifecycle()
    val nuvioCQuality by viewModel.quality.collectAsStateWithLifecycle() // [fork] round 66b
    val nuvioCEditions by viewModel.editions.collectAsStateWithLifecycle() // [fork] round 66e
    val nuvioCWatchedFilms by viewModel.watchedMovieIds.collectAsStateWithLifecycle() // [fork] round 67
    if (com.nuvio.tv.NuvioCFeatures.FEATURED_READY_105) LaunchedEffect(items, index) { // [fork] round 105
        if (items.isEmpty()) return@LaunchedEffect
        viewModel.wantQuality(items, index)
        viewModel.prefetchInfos(items, index)
    } else LaunchedEffect(items) { if (items.isNotEmpty()) viewModel.prefetchQuality(items) }
    if (com.nuvio.tv.NuvioCFeatures.FEATURED_LAST_SET_91) {
        // [fork] round 91: off screen (rows) or a one-title saved set = hand over at once; the effect above keeps the
        // same title by id when it is in the fresh set.
        LaunchedEffect(nuvioCShowingLast, nuvioCFresh.isEmpty(), carouselOn) {
            if (nuvioCShowingLast && nuvioCFresh.isNotEmpty() && com.nuvio.tv.core.nuvioc.NuvioCRound91Rules.swapNow(carouselOn, nuvioCLast.size)) nuvioCOnLast = false
        }
        // the fresh title the next slide change lands on gets its tagline and scores asked ahead
        LaunchedEffect(nuvioCShowingLast, nuvioCFresh, activeId, wantRatings) {
            if (!nuvioCShowingLast || nuvioCFresh.isEmpty()) return@LaunchedEffect
            nuvioCFresh.getOrNull(com.nuvio.tv.core.nuvioc.NuvioCRound91Rules.entryIndex(nuvioCFresh.map { it.id }, activeId, 1))
                ?.let { viewModel.prefetch(it, wantRatings) }
        }
        // the fresh set on screen is saved a few seconds after it settles or the slide changes (so taglines and scores
        // fetched for it go along); the store skips writing an unchanged set
        LaunchedEffect(nuvioCFresh, index, nuvioCShowingLast) {
            if (!nuvioCShowingLast && nuvioCFresh.isNotEmpty()) {
                kotlinx.coroutines.delay(5_000)
                viewModel.saveLastSet(nuvioCFresh)
            }
        }
    }

    val atRest0 by remember { derivedStateOf { progress.value == 0f } }
    // [fork] round 50 idle_quiet: no slide changes or timers while the app is in the background or the screen is off
    val nuvioCLifecycle = androidx.lifecycle.compose.LocalLifecycleOwner.current.lifecycle
    val nuvioCResumed by nuvioCLifecycle.currentStateFlow.collectAsState()
    val atRest = atRest0 && (!com.nuvio.tv.NuvioCFeatures.IDLE_QUIET || nuvioCResumed.isAtLeast(androidx.lifecycle.Lifecycle.State.RESUMED))
    if (com.nuvio.tv.NuvioCFeatures.IDLE_TIMER_LIGHT) {
        com.nuvio.tv.ui.components.NuvioCHeroAutoAdvanceEffect(
            count = if (carouselOn && atRest && !showPlayOptions) items.size else 0,
            activeIndex = index,
            clock = idleClock
        ) { nuvioCStep(1) }
    } else {
        NuvioCHeroAutoAdvanceEffect(
            count = if (carouselOn && atRest && !showPlayOptions) items.size else 0,
            activeIndex = index,
            interaction = interaction
        ) { nuvioCStep(1) }
    }

    // [fork] round 33 featured_polish P1: when the current slide's timer started, for the filling page pill
    val featuredTimer = remember(idleClock) { NuvioCFeaturedTimer(idleClock) }
    NuvioCDescScrollHoldEffect { idleClock.touch() } // [fork] round 34 desc_auto_scroll: no slide change mid-scroll
    val featuredTimerRunning = carouselOn && atRest && !showPlayOptions && items.size > 1
    LaunchedEffect(featuredTimerRunning, index) {
        featuredTimer.startMs = android.os.SystemClock.uptimeMillis()
        featuredTimer.running = featuredTimerRunning
    }

    val heroAlpha = remember(progress) { { progress.value } }

    val density = LocalDensity.current
    val configuration = LocalConfiguration.current
    val screenH = configuration.screenHeightDp.dp
    val screenHeightPx = with(density) { screenH.toPx() }
    val peekPx = with(density) { PEEK.toPx() }
    val carouselHeight = screenH - PEEK
    val carouselHeightPx = screenHeightPx - peekPx
    // How far Modern sits lower while the carousel is up: its first row then starts PEEK above the bottom.
    val nuvioCRowsViewportPx = if (com.nuvio.tv.NuvioCFeatures.CARD_SIZE_XL) with(density) { // card_size_xl: same rows area as Modern
        com.nuvio.tv.ui.components.NuvioCCardSize.rowsViewport(screenH, uiState.modernLandscapePostersEnabled, uiState.posterCardWidthDp, uiState.posterCardHeightDp).toPx()
    } else screenHeightPx * NuvioCFeaturedRules.rowsViewportFraction(uiState.modernLandscapePostersEnabled)
    // [fork] round 132 FEATURED_GROUND_132: with official's Cinematic or Main colour, the carousel and the rows under it share its colours
    val nuvioCGround = rememberNuvioCGround132(
        uiState.homeBackgroundMode.takeIf { available }, items.getOrNull(nuvioCShownIndex.coerceIn(0, (items.size - 1).coerceAtLeast(0)))?.backdropUrl,
        items.getOrNull(NuvioCFeaturedRules.nextIndex(index, items.size))?.backdropUrl, carouselHeight, screenH
    )
    val nuvioCInset = com.nuvio.tv.LocalRootContentInset.current
    val rowsDropPx = (nuvioCRowsViewportPx - peekPx)
        .coerceAtLeast(0f)
    // [fork] round 137 FEATURED_STILL_137: the rows' picture and colours don't rise with the rows
    val nuvioCDrop137 = androidx.compose.runtime.rememberUpdatedState(rowsDropPx)
    val nuvioCStill137 = remember(progress) { { com.nuvio.tv.core.nuvioc.NuvioCRound137Rules.still(progress.value, nuvioCDrop137.value) } }

    // [fork] featured_cold_start: the first time the carousel appears it fades in once, after its first
    // backdrop is decoded (same request as the slide's, so the slide finds it in memory), max 1.2 s.
    val reveal = remember { Animatable(if (coldStart && !carouselOn) 0f else 1f) }
    remember { NuvioCCarouselShown105.shown = reveal.value == 1f; true } // [fork] round 105
    if (coldStart) {
        val revealContext = LocalContext.current
        val revealW = with(density) { configuration.screenWidthDp.dp.roundToPx() }.coerceAtLeast(1)
        val revealH = with(density) { configuration.screenHeightDp.dp.roundToPx() }.coerceAtLeast(1)
        LaunchedEffect(available) {
            if (!available || reveal.value == 1f) return@LaunchedEffect
            // [fork] featured_cold_start_wait: open on a title whose backdrop is already saved on the device (it shows
            // at once) and wait for its backdrop and logo up to 4 s; before, 1.2 s often ran out on a cold start and the
            // slide faded in on black until its picture arrived.
            val wait = com.nuvio.tv.NuvioCFeatures.FEATURED_COLD_START_WAIT
            if (wait && index == 0) {
                val cached = runCatching {
                    val disk = revealContext.imageLoader.diskCache
                    if (disk == null) null else items.take(FEATURED_CACHED_START_LOOK).indexOfFirst { item ->
                        item.backdropUrl?.let { url -> disk.openSnapshot(url)?.use { true } } == true
                    }
                }.getOrNull()
                if (cached != null && cached > 0) index = cached
            }
            val first = items.getOrNull(index.coerceIn(0, items.size - 1))
            kotlinx.coroutines.withTimeoutOrNull(if (wait) 4_000 else 1_200) {
                kotlinx.coroutines.coroutineScope {
                    val logo = first?.logo?.let { url ->
                        if (wait) async { runCatching { revealContext.imageLoader.execute(logoRequest(revealContext, url)) } }
                        else { runCatching { revealContext.imageLoader.enqueue(logoRequest(revealContext, url)) }; null }
                    }
                    first?.backdropUrl?.let { url ->
                        runCatching { revealContext.imageLoader.execute(backdropRequest(revealContext, url, revealW, revealH)) }
                    }
                    logo?.await()
                }
            }
            // [fork] round 105 FEATURED_READY_105: the first slide's tagline gets a moment to arrive, so it opens complete
            if (com.nuvio.tv.NuvioCFeatures.FEATURED_READY_105 && first != null) kotlinx.coroutines.withTimeoutOrNull(900L) { viewModel.awaitInfo(first.id) }
            NuvioCCarouselShown105.shown = true
            reveal.animateTo(1f, tween(280, easing = FastOutSlowInEasing))
        }
    }

    // [fork] round 107 CAROUSEL_LIGHT_107: read in place of the running progress, so the two layers move and fade as finished
    // pictures; reading the progress itself drew the whole carousel and all the rows again for every frame (onn 4K Pro).
    val nuvioCRowsWhole107 = remember(progress) { derivedStateOf { progress.value > 0f } }
    val nuvioCCarouselSeen107 = remember(progress) { derivedStateOf { progress.value < 1f } }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .focusRequester(outerRequester)
            .focusProperties {
                enter = { if (carouselOn) buttonRequester(lastButton) else FocusRequester.Default }
            }
            .focusGroup()
    ) {
        if (nuvioCGround != null) Spacer(Modifier.fillMaxSize().graphicsLayer().drawBehind {
            if (nuvioCCarouselSeen107.value) with(nuvioCGround.painter) {
                // round 133: at rest only the strip under the carousel, which has its own ground
                drawGround(nuvioCInset.toPx(), top = if (com.nuvio.tv.NuvioCFeatures.FEATURED_SMOOTH_133 && !nuvioCRowsWhole107.value) carouselHeightPx else 0f)
            }
        })
        // Modern home, as always. While the carousel is up it sits lower and is drawn only below the
        // carousel (the peek strip), and it can't take focus.
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { translationY = (1f - progress.value) * rowsDropPx }
                .then(if (com.nuvio.tv.NuvioCFeatures.CAROUSEL_LIGHT_107) Modifier.drawWithContent {
                    // [fork] round 107 CAROUSEL_LIGHT_107: only the start and the end of the move change what is drawn
                    if (nuvioCRowsWhole107.value) drawContent()
                    else clipRect(top = carouselHeightPx - rowsDropPx) { this@drawWithContent.drawContent() }
                } else Modifier.drawWithContent {
                    val p = progress.value
                    if (p >= 1f || (com.nuvio.tv.NuvioCFeatures.CAROUSEL_CW_FADE && p > 0f)) {
                        // [fork] round 52 carousel_cw_fade: while moving, the rows are drawn whole under the fading
                        // carousel, so the Continue Watching hero fades in where the carousel fades out (no black gap)
                        drawContent()
                    } else {
                        // Carousel bottom edge, in Modern's own (dropped) coordinates.
                        val top = (1f - p) * (carouselHeightPx - rowsDropPx)
                        clipRect(top = top) { this@drawWithContent.drawContent() }
                    }
                })
                .onFocusChanged { rowsFocused = it.hasFocus; if (!it.hasFocus) rowsByUser = false }
                .onPreviewKeyEvent { event ->
                    if (rowsFocused && event.type == androidx.compose.ui.input.key.KeyEventType.KeyDown) rowsByUser = true
                    false
                }
                .focusProperties {
                    onEnter = {
                        // [fork] offline_home: with no carousel titles (offline, or none came) the rows must take
                        // focus, or Home had nothing focusable and only the sidebar worked.
                        val carouselUp = if (com.nuvio.tv.NuvioCFeatures.OFFLINE_HOME) shown && available else shown
                        val blocked = if (com.nuvio.tv.NuvioCFeatures.FEATURED_FAST_FOCUS) carouselUp else (carouselUp || sliding)
                        if (blocked) cancelFocusChange()
                    }
                }
                .focusGroup()
                .onKeyEvent { event ->
                    // Up with nothing above (first row) = back to the carousel.
                    if (available && !shown && !sliding && event.type == KeyEventType.KeyDown && event.key == Key.DirectionUp) {
                        if (!focusManager.moveFocus(FocusDirection.Up)) goToCarousel()
                        true
                    } else {
                        false
                    }
                }
        ) {
            CompositionLocalProvider(
                LocalContentFocusRequester provides rowsRequester,
                LocalNuvioCHomeDetailText provides true,
                LocalNuvioCStill137 provides (if (available && com.nuvio.tv.NuvioCFeatures.FEATURED_STILL_137) nuvioCStill137 else null),
                LocalNuvioCFeaturedHeroAlpha provides (if (available) heroAlpha else null)
            ) {
                content()
            }
        }

        if (available) {
            // [fork] round 134 FEATURED_WHOLE_134: on a background colour the moving carousel is one finished picture that fades as a whole
            val nuvioCWhole134 = (nuvioCGround != null || com.nuvio.tv.NuvioCFeatures.FEATURED_STILL_137) && com.nuvio.tv.NuvioCFeatures.FEATURED_WHOLE_134 // round 137: Normal too
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(carouselHeight)
                    .then(if (nuvioCWhole134) Modifier.nuvioCWiden134(nuvioCInset) else Modifier)
                    .graphicsLayer {
                        if (com.nuvio.tv.NuvioCFeatures.CAROUSEL_CW_FADE) {
                            // [fork] round 52 carousel_cw_fade: a short lift and a fade instead of sliding the whole
                            // carousel off the top; gone at 70 % of the move so the two never sit at half strength
                            val p = progress.value
                            // [fork] round 66b: a smaller lift and a fade over the whole move, so the picture crossfades
                            // straight into the Continue watching picture (never through plain background)
                            // [fork] round 66c: back to round 52's motion (lift 18%, gone at 70%), drawn as one layer with
                            // its alpha applied straight to each draw (no full-screen copy per frame)
                            val v66b = com.nuvio.tv.NuvioCFeatures.FEATURED_V66B && !com.nuvio.tv.NuvioCFeatures.FEATURED_V66C
                            translationY = -p * carouselHeightPx * (if (v66b) 0.08f else CAROUSEL_FADE_LIFT)
                            alpha = reveal.value * (if (v66b) (1f - p) else (1f - p / 0.7f)).coerceIn(0f, 1f)
                            if (com.nuvio.tv.NuvioCFeatures.FEATURED_V66C) compositingStrategy = androidx.compose.ui.graphics.CompositingStrategy.ModulateAlpha
                        } else {
                            translationY = -progress.value * carouselHeightPx
                            alpha = reveal.value // [fork] featured_cold_start: 1 except during the one first fade-in
                        }
                        if (nuvioCWhole134 && (progress.value > 0f || reveal.value < 1f)) compositingStrategy = androidx.compose.ui.graphics.CompositingStrategy.Offscreen
                    }
                    .then(if (nuvioCWhole134) Modifier.padding(start = nuvioCInset) else Modifier)
                    .drawWithContent { if (if (com.nuvio.tv.NuvioCFeatures.CAROUSEL_LIGHT_107) nuvioCCarouselSeen107.value else progress.value < 1f) drawContent() } // [fork] round 107
                    .then(
                        if (nuvioCGround == null) Modifier.background(NuvioTheme.colors.Background) // [fork] round 132
                        // [fork] round 133 FEATURED_SMOOTH_133: the carousel stands on its own colours, so nothing under it shows through while it fades
                        else if (com.nuvio.tv.NuvioCFeatures.FEATURED_SMOOTH_133) Modifier.drawBehind { with(nuvioCGround.painter) { drawGround(nuvioCInset.toPx(), over = true, tall = screenHeightPx) } }
                        else Modifier
                    )
                    .onPreviewKeyEvent { event ->
                        if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                        if (sliding) return@onPreviewKeyEvent true // keys during the slide are dropped
                        if (com.nuvio.tv.NuvioCFeatures.IDLE_TIMER_LIGHT) idleClock.touch() else interaction++
                        when (event.key) {
                            Key.DirectionDown -> { goToRows(); true }
                            Key.DirectionUp -> true
                            else -> false
                        }
                    }
            ) {
                // [fork] featured_rows_light: fully in the rows (carousel slid away and not coming back) =
                // nothing built here, so Home updates while browsing don't rebuild the hidden carousel.
                CompositionLocalProvider(LocalNuvioCAddonTexts128 provides if (nuvioCShowingLast) null else viewModel.addonTexts) { // [fork] round 128: the saved set has them already
                if (com.nuvio.tv.NuvioCFeatures.FEATURED_V66 && (!com.nuvio.tv.NuvioCFeatures.FEATURED_ROWS_LIGHT || shown || sliding || nuvioCKeepBuilt)) NuvioCFeaturedSlideV66(
                    items = items,
                    index = nuvioCShownIndex.coerceIn(0, items.size - 1),
                    cw = activeCw,
                    infos = infos,
                    watchedFilms = nuvioCWatchedFilms, // [fork] round 67
                    focusable = shown || sliding,
                    playRequester = playRequester,
                    detailsRequester = detailsRequester,
                    actions = actions,
                    onPlay = { play(manual = false) },
                    onPlayLongPress = playLongPress,
                    onDetails = {
                        activeItem?.let {
                            if (com.nuvio.tv.NuvioCFeatures.FEATURED_SEED) HeroBackdropState.seedNext(it.backdropUrl)
                            actions.onNavigateToDetail(it.id, it.apiType, "")
                        }
                    },
                    onButtonFocused = { lastButton = it },
                    onNext = {
                        nuvioCStep(1)
                        // [fork] round 66c: Right on the last button keeps focus on that button
                        lastButton = 1
                        runCatching { detailsRequester.requestFocus() }
                    },
                    onPrevious = {
                        nuvioCStep(-1)
                        lastButton = 0
                        runCatching { playRequester.requestFocus() }
                    },
                    timer = featuredTimer.takeIf { com.nuvio.tv.NuvioCFeatures.FEATURED_POLISH && com.nuvio.tv.NuvioCFeatures.IDLE_TIMER_LIGHT },
                    quality = if (com.nuvio.tv.NuvioCFeatures.FEATURED_NO_BADGES_110) emptyMap() else nuvioCQuality, // [fork] round 110; the lookup stays for the context line's edition
                    ratings = if (wantRatings) ratings else emptyMap(),
                    ratingOrder = uiState.mdbListRatingOrder,
                    ratingsPending = { id -> coldStart && wantRatings && id !in ratingsDone },
                    editions = nuvioCEditions,
                    ground = nuvioCGround,
                    footGone = if (nuvioCWhole134) ({ if (com.nuvio.tv.NuvioCFeatures.FEATURED_STILL_137) com.nuvio.tv.core.nuvioc.NuvioCRound137Rules.foot(progress.value) else (progress.value / 0.15f).coerceIn(0f, 1f) }) else null,
                    footInset = nuvioCInset,
                    textAlpha = { if (com.nuvio.tv.NuvioCFeatures.FEATURED_TURNS_135) com.nuvio.tv.core.nuvioc.NuvioCRound135Rules.leaving(progress.value) else if (com.nuvio.tv.NuvioCFeatures.FEATURED_V66B && !com.nuvio.tv.NuvioCFeatures.FEATURED_V66C) (1f - progress.value / 0.4f).coerceIn(0f, 1f) else 1f }
                ) else if (!com.nuvio.tv.NuvioCFeatures.FEATURED_ROWS_LIGHT || shown || sliding) NuvioCFeaturedSlide(
                    items = items,
                    index = index.coerceIn(0, items.size - 1),
                    cw = activeCw,
                    ratings = if (wantRatings) ratings else emptyMap(),
                    ratingOrder = uiState.mdbListRatingOrder,
                    taglines = taglines,
                    infos = infos,
                    tagline = viewModel.taglineSource,
                    focusable = shown || sliding,
                    playRequester = playRequester,
                    detailsRequester = detailsRequester,
                    nextRequester = nextRequester,
                    previousRequester = previousRequester,
                    onPlay = { play(manual = false) },
                    onPlayLongPress = playLongPress,
                    onDetails = {
                        activeItem?.let {
                            // [fork] featured_seed: open on this title's picture, not Modern's hidden hero (first CW card)
                            if (com.nuvio.tv.NuvioCFeatures.FEATURED_SEED) HeroBackdropState.seedNext(it.backdropUrl)
                            actions.onNavigateToDetail(it.id, it.apiType, "")
                        }
                    },
                    onButtonFocused = { lastButton = it },
                    timer = featuredTimer.takeIf { com.nuvio.tv.NuvioCFeatures.FEATURED_POLISH && com.nuvio.tv.NuvioCFeatures.IDLE_TIMER_LIGHT },
                    onNext = { focusFirst ->
                        nuvioCStep(1)
                        if (focusFirst) {
                            lastButton = 0
                            runCatching { playRequester.requestFocus() }
                        } else if (com.nuvio.tv.NuvioCFeatures.FEATURED_ARROWS_SPLIT) {
                            // [fork] round 52 featured_arrows_split: focus stays on Next while the slide changes
                            lastButton = 2
                            runCatching { nextRequester.requestFocus() }
                        }
                    },
                    onPrevious = {
                        nuvioCStep(-1)
                        // [fork] round 51 featured_buttons: focus stays on the arrow you used
                        lastButton = if (com.nuvio.tv.NuvioCFeatures.FEATURED_BUTTONS) 3 else 2
                        runCatching { (if (com.nuvio.tv.NuvioCFeatures.FEATURED_BUTTONS) previousRequester else nextRequester).requestFocus() }
                    },
                    ratingsPending = { id -> coldStart && wantRatings && id !in ratingsDone }
                )
                } // LocalNuvioCAddonTexts128
            }
        }
    }

    if (showPlayOptions && activeItem != null) {
        PlayManualOverrideDialog(
            title = activeItem.name,
            subtitle = if (com.nuvio.tv.NuvioCFeatures.HOLD_PLAY_120) (activeCw as? ContinueWatchingItem.InProgress)?.progress?.let { com.nuvio.tv.ui.screens.detail.nuvioCHoldPlay120(it, null) } else null, // [fork] round 120
            onDismiss = { showPlayOptions = false },
            showPlayManually = actions.autoplayEnabled,
            onPlayManually = {
                showPlayOptions = false
                play(manual = true)
            },
            showStartFromBeginning = canResumeFromStart,
            onStartFromBeginning = {
                showPlayOptions = false
                activeCw?.let(actions.onContinueWatchingStartFromBeginning)
            }
        )
    }
}

/** [fork] featured_cold_start_wait: how many first titles are checked for a backdrop already on the device. */
private const val FEATURED_CACHED_START_LOOK = 8

private fun backdropRequest(context: Context, url: String?, widthPx: Int, heightPx: Int): ImageRequest =
    ImageRequest.Builder(context)
        .data(url)
        .size(widthPx, heightPx)
        .crossfade(false)
        .build()

/** [fork] round 33: the same logo request for the round 33 text block (so the cold-start wait's copy is found). */
internal fun nuvioCFeaturedLogoRequest(context: Context, url: String?): ImageRequest = logoRequest(context, url)

private fun logoRequest(context: Context, url: String?): ImageRequest =
    ImageRequest.Builder(context)
        .data(url)
        .size(680, 220)
        .crossfade(false)
        .nuvioCLogoContrast()
        .build()

@Composable
private fun NuvioCFeaturedSlide(
    items: List<MetaPreview>,
    index: Int,
    cw: ContinueWatchingItem?,
    ratings: Map<String, MDBListRatings>,
    ratingOrder: List<String>,
    taglines: Map<String, String>,
    infos: Map<String, com.nuvio.tv.core.di.NuvioCFeaturedInfo>,
    tagline: NuvioCFeaturedTagline?,
    focusable: Boolean,
    playRequester: FocusRequester,
    detailsRequester: FocusRequester,
    nextRequester: FocusRequester,
    previousRequester: FocusRequester,
    onPlay: () -> Unit,
    onPlayLongPress: (() -> Unit)?,
    onDetails: () -> Unit,
    onButtonFocused: (Int) -> Unit,
    onNext: (focusFirst: Boolean) -> Unit,
    onPrevious: () -> Unit,
    ratingsPending: (String) -> Boolean = { false }, // [fork] featured_cold_start
    timer: NuvioCFeaturedTimer? = null // [fork] round 33 featured_polish P1
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val configuration = LocalConfiguration.current
    val widthPx = with(density) { configuration.screenWidthDp.dp.roundToPx() }.coerceAtLeast(1)
    val heightPx = with(density) { configuration.screenHeightDp.dp.roundToPx() }.coerceAtLeast(1)
    val item = items[index]
    val bg = NuvioTheme.colors.Background
    val margin = nuvioCHomeMargin

    // Next title's pictures fetched ahead, so a slide change shows them at once.
    LaunchedEffect(index, items) {
        if (items.size < 2) return@LaunchedEffect
        val next = items[NuvioCFeaturedRules.nextIndex(index, items.size)]
        runCatching {
            next.backdropUrl?.let { context.imageLoader.enqueue(backdropRequest(context, it, widthPx, heightPx)) }
            next.logo?.let { context.imageLoader.enqueue(logoRequest(context, it)) }
        }
    }

    Box(Modifier.fillMaxSize()) {
        // [fork] round 65 featured_backdrop_whole: the whole 16:9 picture, no crop, ~78% of the width at the top right,
        // fading into the page on its left (~300 dp) and bottom; the text sits on the solid left. Decoded at that size.
        if (com.nuvio.tv.NuvioCFeatures.FEATURED_BACKDROP_WHOLE) androidx.compose.foundation.layout.BoxWithConstraints(Modifier.fillMaxSize().background(bg)) {
            val picW = maxWidth * 0.78f
            val picH = picW * 9f / 16f
            val pw = with(density) { picW.roundToPx() }.coerceAtLeast(1)
            val ph = with(density) { picH.roundToPx() }.coerceAtLeast(1)
            Box(Modifier.align(Alignment.TopEnd).width(picW).height(picH)) {
                Crossfade(targetState = index, animationSpec = tween(420), label = "nuvioCFeaturedBackdrop65") { i ->
                    val slide = items.getOrNull(i) ?: return@Crossfade
                    val model = remember(slide.backdropUrl, pw, ph) { backdropRequest(context, slide.backdropUrl, pw, ph) }
                    AsyncImage(model = model, contentDescription = null, contentScale = ContentScale.Crop, alignment = Alignment.Center, modifier = Modifier.fillMaxSize())
                }
                Box(Modifier.fillMaxSize().drawWithCache {
                    val fadeW = 300.dp.toPx().coerceAtMost(size.width)
                    val left = Brush.horizontalGradient(0f to bg, 1f to bg.copy(alpha = 0f), startX = 0f, endX = fadeW)
                    val bottom = Brush.verticalGradient(0.62f to bg.copy(alpha = 0f), 1f to bg, startY = 0f, endY = size.height)
                    onDrawBehind { drawRect(left, size = androidx.compose.ui.geometry.Size(fadeW, size.height)); drawRect(bottom) }
                })
            }
        } else
        // Backdrop: the full-screen picture, cut where the peek strip starts (the box ends there).
        Crossfade(targetState = index, animationSpec = tween(420), label = "nuvioCFeaturedBackdrop") { i ->
            val slide = items.getOrNull(i) ?: return@Crossfade
            val model = remember(slide.backdropUrl, widthPx, heightPx) { backdropRequest(context, slide.backdropUrl, widthPx, heightPx) }
            AsyncImage(
                model = model,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                alignment = Alignment.TopCenter,
                modifier = Modifier.fillMaxSize()
            )
        }
        // Scrims: left for the text, bottom into the page colour where the rows start. Plain draws, no layer.
        Box(
            Modifier
                .fillMaxSize()
                .drawWithCache {
                    val nuvioCWhole = com.nuvio.tv.NuvioCFeatures.FEATURED_BACKDROP_WHOLE // [fork] round 65: the picture fades itself; only a light wash for the text
                    val left = if (nuvioCWhole) Brush.horizontalGradient(0f to bg.copy(alpha = 0.6f), 0.35f to bg.copy(alpha = 0.2f), 0.5f to Color.Transparent, endX = size.width) else Brush.horizontalGradient(
                        0f to bg.copy(alpha = 0.92f),
                        0.30f to bg.copy(alpha = 0.72f),
                        0.55f to bg.copy(alpha = 0.25f),
                        0.75f to Color.Transparent,
                        endX = size.width
                    )
                    val bottom = Brush.verticalGradient(
                        0.55f to Color.Transparent,
                        0.86f to bg.copy(alpha = 0.75f),
                        1f to bg,
                        endY = size.height
                    )
                    onDrawBehind {
                        drawRect(left)
                        drawRect(bottom)
                    }
                }
        )

        val sixLines = com.nuvio.tv.NuvioCFeatures.FEATURED_SYNOPSIS_SIX
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .then(if (sixLines) Modifier.fillMaxHeight().padding(top = FEATURED_TOP_SAFE) else Modifier) // [fork] featured_synopsis_six: the block can't grow past the top
                .padding(start = margin, bottom = 18.dp)
                .fillMaxWidth(0.46f),
            verticalArrangement = Arrangement.Bottom
        ) {
            // Text block bottom-anchored: the buttons never move. Titles swap with a short fade-through,
            // so a taller or shorter block never visibly jumps. featured_synopsis_six: the block is
            // measured after the buttons (weight), so it only gets the height left above them.
            NuvioCFadeThrough(
                target = item,
                key = { it.id },
                contentAlignment = Alignment.BottomStart,
                stagger = com.nuvio.tv.NuvioCFeatures.FEATURED_POLISH,
                modifier = if (sixLines) Modifier.weight(1f, fill = false) else Modifier
            ) { slide ->
                NuvioCFeaturedText(slide, ratings[slide.id], ratingOrder, taglines[slide.id], tagline, infos[slide.id], ratingsPending(slide.id))
            }
            Spacer(Modifier.height(if (com.nuvio.tv.NuvioCFeatures.FEATURED_BUTTONS) 12.dp else 18.dp)) // featured_buttons: the buttons' own 6 dp of room above and below
            val label = NuvioCFeaturedRules.labelFor(cw)
            val playText = when {
                label.season != null && label.episode != null -> stringResource(
                    if (label.resume) R.string.nuvio_c_featured_resume_episode else R.string.nuvio_c_featured_play_episode,
                    label.season, label.episode
                )
                label.resume -> stringResource(R.string.nuvio_c_featured_resume)
                // [fork] round 66b: an unstarted show names its first episode, like the details page
                com.nuvio.tv.NuvioCFeatures.FEATURED_V66B && (item.apiType.equals("series", true) || item.apiType.equals("tv", true)) ->
                    stringResource(R.string.nuvio_c_featured_play_episode, 1, 1)
                else -> stringResource(R.string.nuvio_c_featured_play)
            }
            val latestNext by rememberUpdatedState(onNext)
            val latestPrevious by rememberUpdatedState(onPrevious)
            var focusedButton by remember { mutableIntStateOf(-1) }
            val nuvioCButtons = com.nuvio.tv.NuvioCFeatures.FEATURED_BUTTONS // [fork] round 51 featured_buttons
            Row(
                horizontalArrangement = Arrangement.spacedBy(com.nuvio.tv.ui.screens.detail.NuvioCHeroRow65.gap), // round 65 hero_row_v65
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .then(if (nuvioCButtons) Modifier.padding(vertical = 6.dp) else Modifier) // room for the focus ring and zoom: nothing clips
                    .focusProperties { canFocus = focusable }
                    .onPreviewKeyEvent { event ->
                        if (event.type != KeyEventType.KeyDown || items.size < 2) return@onPreviewKeyEvent false
                        when {
                            event.key == Key.DirectionRight && focusedButton == 2 -> { latestNext(true); true }
                            event.key == Key.DirectionLeft && focusedButton == 0 && !com.nuvio.tv.NuvioCFeatures.FEATURED_RIGHT_ONLY && index > 0 -> { latestPrevious(); true } // [fork] featured_right_only: Left always goes to the sidebar
                            else -> false
                        }
                    }
            ) {
                com.nuvio.tv.ui.screens.detail.PlayButton(
                    text = playText,
                    enabled = focusable,
                    onClick = onPlay,
                    onLongPress = onPlayLongPress,
                    focusRequester = playRequester,
                    modifier = Modifier.onFocusChanged {
                        if (it.isFocused) { focusedButton = 0; onButtonFocused(0) } else if (focusedButton == 0) focusedButton = -1
                    }
                )
                if (nuvioCButtons) {
                    NuvioCFeaturedDetailsIcon(
                        enabled = focusable,
                        onClick = onDetails,
                        modifier = Modifier
                            .focusRequester(detailsRequester)
                            .onFocusChanged {
                                if (it.isFocused) { focusedButton = 1; onButtonFocused(1) } else if (focusedButton == 1) focusedButton = -1
                            }
                    )
                    if (items.size > 1) {
                        Box(Modifier.width(1.dp).height(24.dp).background(Color.White.copy(alpha = 0.22f)))
                        NuvioCFeaturedArrowPill(
                            enabled = focusable,
                            onPrevious = { latestPrevious() },
                            onNext = { latestNext(false) },
                            previousModifier = Modifier
                                .focusRequester(previousRequester)
                                .onFocusChanged {
                                    if (it.isFocused) { focusedButton = 3; onButtonFocused(3) } else if (focusedButton == 3) focusedButton = -1
                                },
                            nextModifier = Modifier
                                .focusRequester(nextRequester)
                                .onFocusChanged {
                                    if (it.isFocused) { focusedButton = 2; onButtonFocused(2) } else if (focusedButton == 2) focusedButton = -1
                                }
                        )
                    }
                } else {
                    NuvioCFeaturedDetailsButton(
                        enabled = focusable,
                        onClick = onDetails,
                        modifier = Modifier
                            .focusRequester(detailsRequester)
                            .onFocusChanged {
                                if (it.isFocused) { focusedButton = 1; onButtonFocused(1) } else if (focusedButton == 1) focusedButton = -1
                            }
                    )
                    if (items.size > 1) {
                        NuvioCFeaturedNextButton(
                            enabled = focusable,
                            onClick = { latestNext(false) },
                            modifier = Modifier
                                .focusRequester(nextRequester)
                                .onFocusChanged {
                                    if (it.isFocused) { focusedButton = 2; onButtonFocused(2) } else if (focusedButton == 2) focusedButton = -1
                                }
                        )
                    }
                }
            }
            if (items.size > 1) {
                Spacer(Modifier.height(if (nuvioCButtons) 10.dp else 16.dp))
                NuvioCFeaturedDots(count = items.size, active = index, timer = timer)
            }
        }
    }
}

/**
 * Lightweight title change: the old content fades out ([outMs]), the new one is swapped in while
 * invisible and fades in ([inMs]). Only one copy is ever composed and the fade is ModulateAlpha
 * (no offscreen buffer), so a block of a different height never slides or jumps on screen. A new
 * version of the same title (enrichment, ratings landing) is shown straight away.
 */
@Composable
internal fun <T> NuvioCFadeThrough(
    target: T,
    key: (T) -> Any?,
    modifier: Modifier = Modifier,
    outMs: Int = 110,
    inMs: Int = 200,
    contentAlignment: Alignment = Alignment.TopStart,
    stagger: Boolean = false, // [fork] round 33 featured_polish P3: the fade-in drives the parts one after another
    content: @Composable (T) -> Unit
) {
    var shown by remember { mutableStateOf(target) }
    val alpha = remember { Animatable(1f) }
    val fadingIn = remember { mutableStateOf(false) }
    val targetKey = key(target)
    SideEffect { if (key(shown) == targetKey && shown != target) shown = target }
    LaunchedEffect(targetKey) {
        if (key(shown) == targetKey) return@LaunchedEffect
        if (outMs > 0) alpha.animateTo(0f, tween(outMs)) else alpha.snapTo(0f)
        shown = target
        if (stagger) fadingIn.value = true
        withFrameNanos { }
        alpha.animateTo(1f, tween(if (stagger) STAGGER_IN_MS else inMs, easing = androidx.compose.animation.core.LinearEasing.takeIf { stagger } ?: androidx.compose.animation.core.FastOutSlowInEasing))
        fadingIn.value = false
    }
    Box(
        modifier = modifier.graphicsLayer {
            // while staggering, the parts fade themselves; the block itself only fades out
            this.alpha = if (stagger && fadingIn.value) 1f else alpha.value
            compositingStrategy = CompositingStrategy.ModulateAlpha
        },
        contentAlignment = contentAlignment
    ) {
        if (stagger) {
            val entrance = remember(alpha) { { if (fadingIn.value) alpha.value else 1f } }
            NuvioCFeaturedStaggerScope(entrance) { content(shown) }
        } else content(shown)
    }
}

private const val STAGGER_IN_MS = 420

@Composable
private fun NuvioCFeaturedText(
    item: MetaPreview,
    ratings: MDBListRatings?,
    ratingOrder: List<String>,
    taglineText: String?,
    tagline: NuvioCFeaturedTagline?,
    info: com.nuvio.tv.core.di.NuvioCFeaturedInfo? = null,
    ratingsPending: Boolean = false
) {
    if (com.nuvio.tv.NuvioCFeatures.FEATURED_LOGO_YIELD) { // [fork] round 33: logo yields to the synopsis
        NuvioCFeaturedTextYield(item, ratings, ratingOrder, taglineText, tagline, info, ratingsPending, FEATURED_SYNOPSIS_LINES)
        return
    }
    val context = LocalContext.current
    Column(verticalArrangement = Arrangement.Bottom) {
        val nuvioCContextTag = if (com.nuvio.tv.NuvioCFeatures.FEATURED_CONTEXT_TAGS) info?.contextTag?.takeIf { it.isNotBlank() } else null // [fork] round 51
        if (com.nuvio.tv.NuvioCFeatures.FEATURED_CONTEXT_TAGS) {
            if (nuvioCContextTag != null) {
                NuvioCFeaturedContextLine(nuvioCContextTag)
                Spacer(Modifier.height(10.dp))
            }
        } else if (com.nuvio.tv.NuvioCFeatures.FEATURED_BADGES && NuvioCFeaturedBadgeRules.rank(NuvioCHeroSource.of(item.id)) != null) {
            NuvioCFeaturedRankLine(item) // featured_badges A
            Spacer(Modifier.height(10.dp))
        }
        var aspect by remember(item.logo) { mutableStateOf(NuvioCLogoSize.known(item.logo)) }
        var logoFailed by remember(item.logo) { mutableStateOf(false) }
        if (!item.logo.isNullOrBlank() && !logoFailed) {
            val box = NuvioCLogoSize.HOME.sizeFor(aspect)
            val model = remember(item.logo) { logoRequest(context, item.logo) }
            AsyncImage(
                model = model,
                contentDescription = item.name,
                contentScale = ContentScale.Fit,
                alignment = Alignment.BottomStart,
                onState = { state ->
                    when (state) {
                        is AsyncImagePainter.State.Success -> NuvioCLogoSize.aspectOf(state)?.let { aspect = it }
                        is AsyncImagePainter.State.Error -> logoFailed = true
                        else -> Unit
                    }
                },
                modifier = Modifier.width(box.width).height(box.height)
            )
        } else {
            Text(
                text = item.name,
                style = MaterialTheme.typography.headlineLarge,
                color = NuvioTheme.colors.TextPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (tagline != null && !taglineText.isNullOrBlank()) {
            Spacer(Modifier.height(12.dp))
            tagline.Draw(taglineText, 0.92f, Modifier)
        }
        val meta = remember(item.id, item.apiType, item.genres, item.releaseInfo, item.runtime) {
            listOfNotNull(
                localizedContentType(context, item.apiType).takeIf { it.isNotBlank() },
                item.genres.firstOrNull()?.takeIf { it.isNotBlank() }?.let { localizedGenreLabel(context, it) },
                NuvioCFeaturedRules.year(item.releaseInfo),
                formatHeroRuntime(item.runtime)
            ).joinToString("  ·  ")
        }
        val status = if (com.nuvio.tv.NuvioCFeatures.FEATURED_BADGES) NuvioCFeaturedBadgeRules.status(item, info) else null // featured_badges B
        if (meta.isNotBlank() || status != null) {
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (status != null) NuvioCFeaturedStatusChip(status)
                if (meta.isNotBlank()) Text(
                    text = meta,
                    style = MaterialTheme.typography.labelMedium,
                    color = NuvioTheme.colors.TextPrimary.copy(alpha = 0.78f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        if (ratings != null) {
            Spacer(Modifier.height(8.dp))
            MDBListRatingsRow(
                ratings = ratings,
                order = ratingOrder,
                maxItems = if (com.nuvio.tv.NuvioCFeatures.FEATURED_TOP3_RATINGS) 3 else Int.MAX_VALUE // [fork] featured_top3_ratings
            )
        } else if (com.nuvio.tv.ui.screens.detail.rememberNuvioCRatingsHold(ratingsPending, item.id)) {
            // [fork] featured_cold_start: same height, invisible, until MDBList answers (max 4 s), so the
            // logo and text above don't jump up and back when the ratings land
            Spacer(Modifier.height(8.dp))
            MDBListRatingsRow(
                ratings = com.nuvio.tv.ui.screens.detail.NUVIO_C_RATINGS_PLACEHOLDER,
                modifier = Modifier.alpha(0f)
            )
        }
        val synopsis = item.description?.let { NuvioCHeroSpec.homeSynopsis(it) }
        if (!synopsis.isNullOrBlank()) {
            Spacer(Modifier.height(8.dp))
            val synopsisStyle = NuvioCHeroSpec.detailSynopsisStyle(MaterialTheme.typography.bodyMedium)
            if (com.nuvio.tv.NuvioCFeatures.FEATURED_SYNOPSIS_SIX) {
                // featured_synopsis_six: up to six lines, fewer (never under three) when a tall logo,
                // tagline, rank line and ratings leave less room under the top safe area.
                androidx.compose.foundation.layout.BoxWithConstraints(Modifier.fillMaxWidth(0.92f)) {
                    val lineDp = with(LocalDensity.current) { synopsisStyle.lineHeight.toDp() }
                    val fit = if (constraints.hasBoundedHeight && lineDp > 0.dp) (maxHeight / lineDp).toInt() else FEATURED_SYNOPSIS_LINES
                    if (nuvioCDescScrollOn(LocalNuvioCDescScroll.current)) { // [fork] round 34 desc_auto_scroll
                        NuvioCScrollingSynopsis(
                            text = synopsis,
                            style = synopsisStyle,
                            color = NuvioTheme.colors.TextPrimary.copy(alpha = NuvioCHeroSpec.DETAIL_SYNOPSIS_ALPHA),
                            maxLines = fit.coerceIn(3, FEATURED_SYNOPSIS_LINES),
                            minLines = 3
                        )
                    } else
                    Text(
                        text = synopsis,
                        style = synopsisStyle,
                        color = NuvioTheme.colors.TextPrimary.copy(alpha = NuvioCHeroSpec.DETAIL_SYNOPSIS_ALPHA),
                        maxLines = fit.coerceIn(3, FEATURED_SYNOPSIS_LINES),
                        overflow = TextOverflow.Ellipsis
                    )
                }
            } else {
                Text(
                    text = synopsis,
                    style = synopsisStyle,
                    color = NuvioTheme.colors.TextPrimary.copy(alpha = NuvioCHeroSpec.DETAIL_SYNOPSIS_ALPHA),
                    maxLines = 5,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.fillMaxWidth(0.92f)
                )
            }
        }
    }
}

@Composable
private fun NuvioCFeaturedDetailsButton(enabled: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(NuvioTheme.spacing.xxl)
    val nuvioCPill = com.nuvio.tv.ui.components.rememberNuvioCPillScale() // pill_focus_growth
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.then(nuvioCPill?.modifier ?: Modifier).focusProperties { up = FocusRequester.Cancel },
        scale = nuvioCPill?.scale ?: ButtonDefaults.scale(),
        colors = ButtonDefaults.colors(
            containerColor = NuvioTheme.colors.BackgroundCard,
            focusedContainerColor = NuvioTheme.colors.Secondary,
            contentColor = NuvioTheme.colors.TextPrimary,
            focusedContentColor = NuvioTheme.colors.OnSecondary,
            disabledContainerColor = NuvioTheme.colors.BackgroundCard,
            disabledContentColor = NuvioTheme.colors.TextPrimary
        ),
        shape = ButtonDefaults.shape(shape = shape),
        border = ButtonDefaults.border(
            focusedBorder = Border(border = NuvioTheme.focusRing.border(NuvioTheme.spacing.xxs), shape = shape)
        ),
        contentPadding = com.nuvio.tv.ui.screens.detail.NuvioCHeroRow65.pillPadding // round 65 hero_row_v65
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(NuvioTheme.spacing.sm)) {
            Icon(imageVector = Icons.Outlined.Info, contentDescription = null, modifier = Modifier.size(18.dp))
            Text(text = stringResource(R.string.nuvio_c_featured_details), style = MaterialTheme.typography.labelLarge)
        }
    }
}

/** [fork] round 51 featured_buttons: Details as a round icon button next to the Play pill. */
@Composable
private fun NuvioCFeaturedDetailsIcon(enabled: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    IconButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier
            .size(com.nuvio.tv.ui.screens.detail.NuvioCHeroRow65.round) // round 65 hero_row_v65
            .focusProperties { up = FocusRequester.Cancel },
        colors = IconButtonDefaults.colors(
            containerColor = NuvioTheme.colors.BackgroundCard,
            focusedContainerColor = NuvioTheme.colors.Secondary,
            contentColor = NuvioTheme.colors.TextPrimary,
            focusedContentColor = NuvioTheme.colors.OnSecondary,
            disabledContainerColor = NuvioTheme.colors.BackgroundCard,
            disabledContentColor = NuvioTheme.colors.TextPrimary
        ),
        border = IconButtonDefaults.border(
            border = Border.None,
            disabledBorder = Border.None,
            focusedDisabledBorder = Border.None,
            focusedBorder = Border(border = NuvioTheme.focusRing.border(NuvioTheme.spacing.xxs), shape = CircleShape)
        ),
        shape = IconButtonDefaults.shape(shape = CircleShape)
    ) {
        Icon(
            imageVector = Icons.Outlined.Info,
            contentDescription = stringResource(R.string.nuvio_c_featured_details),
            modifier = Modifier.size(com.nuvio.tv.ui.screens.detail.NuvioCHeroRow65.glyph) // round 65
        )
    }
}

/**
 * [fork] round 52 featured_arrows_split: Previous and Next are two separate round buttons (38 dp, 10 dp apart).
 * No zoom on focus and the focus ring is drawn inside the circle, so a focused arrow is exactly as tall as a resting
 * one and nothing can reach past the button row. Off = round 51 pill holding both arrows.
 */
@Composable
private fun NuvioCFeaturedArrowPill(
    enabled: Boolean,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    previousModifier: Modifier,
    nextModifier: Modifier
) {
    if (com.nuvio.tv.NuvioCFeatures.FEATURED_ARROWS_SPLIT) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            NuvioCFeaturedArrowSplit(enabled, onPrevious, previous = true, modifier = previousModifier)
            NuvioCFeaturedArrowSplit(enabled, onNext, previous = false, modifier = nextModifier)
        }
        return
    }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        modifier = Modifier
            .background(NuvioTheme.colors.BackgroundCard, RoundedCornerShape(50))
            .padding(horizontal = 3.dp)
    ) {
        NuvioCFeaturedArrow(enabled, onPrevious, previous = true, modifier = previousModifier)
        NuvioCFeaturedArrow(enabled, onNext, previous = false, modifier = nextModifier)
    }
}

/** [fork] round 52 featured_arrows_split: one arrow; ring inside the circle, no zoom. */
@Composable
private fun NuvioCFeaturedArrowSplit(enabled: Boolean, onClick: () -> Unit, previous: Boolean, modifier: Modifier) {
    var focused by remember { mutableStateOf(false) }
    val ring = NuvioTheme.focusRing.border(2.dp)
    IconButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier
            .size(38.dp)
            .onFocusChanged { focused = it.isFocused }
            .focusProperties { up = FocusRequester.Cancel }
            .then(if (focused) Modifier.border(ring, CircleShape) else Modifier),
        scale = IconButtonDefaults.scale(focusedScale = 1f, pressedScale = 0.96f),
        colors = IconButtonDefaults.colors(
            containerColor = Color.White.copy(alpha = 0.12f),
            focusedContainerColor = NuvioTheme.colors.Secondary,
            contentColor = NuvioTheme.colors.TextPrimary,
            focusedContentColor = NuvioTheme.colors.OnSecondary,
            disabledContainerColor = Color.White.copy(alpha = 0.12f),
            disabledContentColor = NuvioTheme.colors.TextPrimary
        ),
        border = IconButtonDefaults.border(
            border = Border.None,
            focusedBorder = Border.None,
            disabledBorder = Border.None,
            focusedDisabledBorder = Border.None
        ),
        shape = IconButtonDefaults.shape(shape = CircleShape)
    ) {
        Icon(
            imageVector = if (previous) Icons.AutoMirrored.Filled.KeyboardArrowLeft else Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = stringResource(if (previous) R.string.nuvio_c_featured_previous else R.string.nuvio_c_featured_next),
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun NuvioCFeaturedArrow(enabled: Boolean, onClick: () -> Unit, previous: Boolean, modifier: Modifier) {
    IconButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier
            .size(NuvioTheme.spacing.xxxl)
            .focusProperties { up = FocusRequester.Cancel },
        colors = IconButtonDefaults.colors(
            containerColor = Color.Transparent,
            focusedContainerColor = NuvioTheme.colors.Secondary,
            contentColor = NuvioTheme.colors.TextPrimary,
            focusedContentColor = NuvioTheme.colors.OnSecondary,
            disabledContainerColor = Color.Transparent,
            disabledContentColor = NuvioTheme.colors.TextPrimary
        ),
        border = IconButtonDefaults.border(
            border = Border.None,
            disabledBorder = Border.None,
            focusedDisabledBorder = Border.None,
            focusedBorder = Border(border = NuvioTheme.focusRing.border(NuvioTheme.spacing.xxs), shape = CircleShape)
        ),
        shape = IconButtonDefaults.shape(shape = CircleShape)
    ) {
        Icon(
            imageVector = if (previous) Icons.AutoMirrored.Filled.KeyboardArrowLeft else Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = stringResource(if (previous) R.string.nuvio_c_featured_previous else R.string.nuvio_c_featured_next),
            modifier = Modifier.size(24.dp)
        )
    }
}

/** Round "next title" button, in the details page's round-button style (Apple TV's arrow). */
@Composable
private fun NuvioCFeaturedNextButton(enabled: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    IconButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier
            .size(NuvioTheme.spacing.xxxl)
            .focusProperties { up = FocusRequester.Cancel },
        colors = IconButtonDefaults.colors(
            containerColor = Color.Transparent,
            focusedContainerColor = NuvioTheme.colors.Secondary,
            contentColor = NuvioTheme.colors.TextPrimary,
            focusedContentColor = NuvioTheme.colors.OnSecondary,
            disabledContainerColor = Color.Transparent,
            disabledContentColor = NuvioTheme.colors.TextPrimary
        ),
        // Apple TV arrow: a bare chevron until focused, then the filled circle with the focus ring.
        border = IconButtonDefaults.border(
            border = Border.None,
            disabledBorder = Border.None,
            focusedDisabledBorder = Border.None,
            focusedBorder = Border(border = NuvioTheme.focusRing.border(NuvioTheme.spacing.xxs), shape = CircleShape)
        ),
        shape = IconButtonDefaults.shape(shape = CircleShape)
    ) {
        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = stringResource(R.string.nuvio_c_featured_next),
            modifier = Modifier.size(24.dp)
        )
    }
}

@Composable
private fun NuvioCFeaturedDots(count: Int, active: Int, timer: NuvioCFeaturedTimer? = null) {
    if (com.nuvio.tv.NuvioCFeatures.FEATURED_DOTS_FIVE) {
        NuvioCFeaturedDotsFive(count, active, timer)
        return
    }
    val ring = NuvioTheme.focusRing.brush()
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
        repeat(count.coerceAtMost(20)) { i ->
            val on = i == active
            Box(
                Modifier
                    .size(width = if (on) 22.dp else 8.dp, height = if (on) 5.dp else 4.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .then(if (on) Modifier.background(ring) else Modifier.background(Color.White.copy(alpha = 0.3f)))
            )
        }
    }
}

// [fork] featured_dots_five (round 15): at most five plain dots in a fixed-width row. The window slides
// with the active title; a dot at an edge with more titles beyond it is drawn smaller (iOS style).
@Composable
private fun NuvioCFeaturedDotsFive(count: Int, active: Int, timer: NuvioCFeaturedTimer? = null) {
    if (count <= 1) return
    val window = NuvioCFeaturedRules.dotWindow(count, active, NUVIO_C_DOTS_MAX)
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        window.forEach { dot ->
            val size = when {
                dot.index == active -> 8.dp
                dot.small -> 4.dp
                else -> 6.dp
            }
            if (timer != null && dot.index == active) {
                NuvioCFeaturedTimedPill(timer, active) // round 33 P1
                return@forEach
            }
            Box(Modifier.size(8.dp), contentAlignment = Alignment.Center) {
                Box(
                    Modifier
                        .size(size)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = if (dot.index == active) 0.95f else 0.35f))
                )
            }
        }
    }
}

private const val NUVIO_C_DOTS_MAX = 5

/** Settings > Layout > Home: the fourth card. */
@Composable
internal fun NuvioCFeaturedLayoutCard(
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    var focused by remember { mutableStateOf(false) }
    val radius = com.nuvio.tv.ui.screens.settings.SettingsSecondaryCardRadius
    Card(
        onClick = onClick,
        modifier = modifier.onFocusChanged { focused = it.isFocused },
        colors = CardDefaults.colors(
            containerColor = NuvioTheme.colors.Background,
            focusedContainerColor = NuvioTheme.colors.Background
        ),
        border = CardDefaults.border(
            border = if (isSelected) Border(
                border = NuvioTheme.focusRing.border(NuvioTheme.spacing.hairline),
                shape = RoundedCornerShape(radius)
            ) else Border.None,
            focusedBorder = Border(
                border = NuvioTheme.focusRing.border(NuvioTheme.spacing.xxs),
                shape = RoundedCornerShape(radius)
            )
        ),
        shape = CardDefaults.shape(RoundedCornerShape(radius)),
        scale = CardDefaults.scale(focusedScale = 1f, pressedScale = 1f)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            val accent = NuvioTheme.colors.Primary
            val page = NuvioTheme.colors.Background
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(112.dp)
                    .clip(RoundedCornerShape(NuvioTheme.radii.sm))
                    .background(page)
            ) {
                val w = size.width
                val h = size.height
                val pad = w * 0.05f
                drawRoundRect(accent.copy(alpha = 0.38f), Offset(0f, 0f), Size(w, h * 0.84f))
                drawRoundRect(Color.White.copy(alpha = 0.55f), Offset(pad, h * 0.30f), Size(w * 0.30f, h * 0.09f), CornerRadius(h * 0.02f))
                drawRoundRect(Color.White.copy(alpha = 0.25f), Offset(pad, h * 0.44f), Size(w * 0.40f, h * 0.04f), CornerRadius(h * 0.02f))
                drawRoundRect(Color.White.copy(alpha = 0.25f), Offset(pad, h * 0.51f), Size(w * 0.34f, h * 0.04f), CornerRadius(h * 0.02f))
                drawRoundRect(Color.White, Offset(pad, h * 0.61f), Size(w * 0.13f, h * 0.08f), CornerRadius(h * 0.04f))
                drawRoundRect(Color.White.copy(alpha = 0.35f), Offset(pad + w * 0.15f, h * 0.61f), Size(w * 0.13f, h * 0.08f), CornerRadius(h * 0.04f))
                val cardW = w * 0.17f
                for (i in 0 until 6) {
                    drawRoundRect(
                        accent.copy(alpha = if (i == 0) 0.6f else 0.3f),
                        Offset(pad + i * (cardW + w * 0.03f), h * 0.90f),
                        Size(cardW, h * 0.10f),
                        CornerRadius(h * 0.03f)
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (isSelected) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = stringResource(R.string.cd_selected),
                        tint = NuvioTheme.colors.FocusRing,
                        modifier = Modifier.size(NuvioTheme.spacing.lg).padding(end = 6.dp)
                    )
                }
                Text(
                    text = stringResource(R.string.nuvio_c_layout_featured),
                    style = MaterialTheme.typography.labelLarge,
                    color = if (isSelected || focused) NuvioTheme.colors.TextPrimary else NuvioTheme.colors.TextSecondary
                )
            }
        }
    }
}

/** Settings: whether Featured is on, and a setter. Off-switch builds always answer false. */
@Composable
internal fun rememberNuvioCFeaturedSetting(): Pair<Boolean, (Boolean) -> Unit> {
    if (!NuvioCFeatures.HOME_FEATURED) return false to { _ -> }
    val viewModel: NuvioCHomeFeaturedViewModel = hiltViewModel()
    val featured by viewModel.featured.collectAsStateWithLifecycle()
    return (featured == true) to viewModel::setFeatured
}

// ---- [fork] round 66 FEATURED_V66 (option A) -------------------------------------------------------------------

/** Logo box shared by every title, so the logo is the same size whichever title shows. */
private val FEATURED_V66_LOGO_W = 300.dp
private val FEATURED_V66_LOGO_H = 74.dp

/**
 * [fork] round 66: what Left / Right do on the carousel buttons. Right on the last button = next title; Left on Play =
 * previous title once, a second Left in a row goes on to the sidebar. Pure, for tests.
 */
internal enum class NuvioCFeaturedKey { NEXT, PREVIOUS, PASS }

internal fun nuvioCFeaturedKey(right: Boolean, focusedButton: Int, lastButton: Int, leftArmed: Boolean, count: Int): NuvioCFeaturedKey = when {
    count < 2 -> NuvioCFeaturedKey.PASS
    right && focusedButton == lastButton -> NuvioCFeaturedKey.NEXT
    !right && focusedButton == 0 && !leftArmed -> NuvioCFeaturedKey.PREVIOUS
    else -> NuvioCFeaturedKey.PASS
}

@Composable
private fun NuvioCFeaturedRoundButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    description: String,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    IconButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.size(com.nuvio.tv.ui.screens.detail.NuvioCHeroRow65.round).focusProperties { up = FocusRequester.Cancel },
        colors = IconButtonDefaults.colors(
            containerColor = NuvioTheme.colors.BackgroundCard,
            focusedContainerColor = NuvioTheme.colors.Secondary,
            contentColor = NuvioTheme.colors.TextPrimary,
            focusedContentColor = NuvioTheme.colors.OnSecondary,
            disabledContainerColor = NuvioTheme.colors.BackgroundCard,
            disabledContentColor = NuvioTheme.colors.TextPrimary
        ),
        border = IconButtonDefaults.border(
            border = Border.None, disabledBorder = Border.None, focusedDisabledBorder = Border.None,
            focusedBorder = Border(border = NuvioTheme.focusRing.border(NuvioTheme.spacing.xxs), shape = CircleShape)
        ),
        shape = IconButtonDefaults.shape(shape = CircleShape)
    ) {
        Icon(imageVector = icon, contentDescription = description, modifier = Modifier.size(com.nuvio.tv.ui.screens.detail.NuvioCHeroRow65.glyph))
    }
}

@Composable
private fun NuvioCFeaturedChip(text: String, strong: Boolean = false) {
    Text(
        text = text.uppercase(),
        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold, letterSpacing = 0.8.sp),
        color = if (strong) NuvioTheme.colors.OnSecondary else Color.White.copy(alpha = 0.92f),
        maxLines = 1,
        modifier = Modifier
            .background(if (strong) NuvioTheme.colors.Secondary else Color.White.copy(alpha = 0.14f), RoundedCornerShape(4.dp))
            .padding(horizontal = 7.dp, vertical = 3.dp)
    )
}

@Composable
private fun NuvioCFeaturedSlideV66(
    items: List<MetaPreview>,
    index: Int,
    cw: ContinueWatchingItem?,
    infos: Map<String, com.nuvio.tv.core.di.NuvioCFeaturedInfo>,
    watchedFilms: Set<String> = emptySet(), // [fork] round 67
    focusable: Boolean,
    playRequester: FocusRequester,
    detailsRequester: FocusRequester,
    actions: NuvioCFeaturedActions?,
    onPlay: () -> Unit,
    onPlayLongPress: (() -> Unit)?,
    onDetails: () -> Unit,
    onButtonFocused: (Int) -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    timer: NuvioCFeaturedTimer?,
    quality: Map<String, List<String>> = emptyMap(), // [fork] round 66b
    textAlpha: () -> Float = { 1f }, // [fork] round 66b: the text leaves first when moving to the rows
    // [fork] round 66e: the ratings line, editions for the context line
    ratings: Map<String, MDBListRatings> = emptyMap(),
    ratingOrder: List<String> = emptyList(),
    ratingsPending: (String) -> Boolean = { false },
    editions: Map<String, List<String>> = emptyMap(),
    ground: NuvioCGround132? = null, // [fork] round 132
    footGone: (() -> Float)? = null, // [fork] round 134: how far the foot of the picture has faded away, 0 at rest
    footInset: androidx.compose.ui.unit.Dp = 0.dp
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val configuration = LocalConfiguration.current
    val item = items[index]
    val bg = NuvioTheme.colors.Background
    val margin = nuvioCHomeMargin
    // Picture: full height of the carousel, ~91% of the width, right-aligned; decoded at that size. No per-page layout pass.
    val screenW = configuration.screenWidthDp.dp
    val picW = screenW * 0.91f
    val picH = configuration.screenHeightDp.dp - PEEK
    val pw = with(density) { picW.roundToPx() }.coerceAtLeast(1)
    val ph = with(density) { picH.roundToPx() }.coerceAtLeast(1)

    LaunchedEffect(index, items) {
        if (items.size < 2) return@LaunchedEffect
        val next = items[NuvioCFeaturedRules.nextIndex(index, items.size)]
        runCatching {
            next.backdropUrl?.let { context.imageLoader.enqueue(backdropRequest(context, it, pw, ph)) }
            next.logo?.let { context.imageLoader.enqueue(logoRequest(context, it)) }
        }
    }

    Box(Modifier.fillMaxSize().then(if (ground != null) Modifier else Modifier.background(bg))) {
        Box(Modifier.align(Alignment.TopEnd).width(picW).fillMaxHeight().then(
            if (ground != null) Modifier.drawWithContent { drawContent(); with(ground.painter) { drawEdge() } } else // [fork] round 132: the picture melts into its own colours
            // [fork] round 66b: the picture's own left edge fades in, so no hard bar where it starts
            if (com.nuvio.tv.NuvioCFeatures.FEATURED_V66C) Modifier.drawWithCache {
                    // [fork] round 66c: the same edge fade as a page-colour overlay: no extra full-screen layer per frame
                    val edge = Brush.horizontalGradient(0f to bg, 0.22f to bg.copy(alpha = 0f), endX = size.width)
                    onDrawWithContent { drawContent(); drawRect(edge) }
                } else if (com.nuvio.tv.NuvioCFeatures.FEATURED_V66B) Modifier.graphicsLayer { compositingStrategy = androidx.compose.ui.graphics.CompositingStrategy.Offscreen }
                .drawWithCache {
                    val mask = Brush.horizontalGradient(0f to Color.Transparent, 0.22f to Color.Black, endX = size.width)
                    onDrawWithContent { drawContent(); drawRect(mask, blendMode = androidx.compose.ui.graphics.BlendMode.DstIn) }
                } else Modifier
        )) {
            // Keyed by the title itself: a reloaded list can't make the outgoing picture show another title.
            Crossfade(targetState = item, animationSpec = tween(420), label = "nuvioCFeaturedBackdrop66") { slide ->
                val model = remember(slide.backdropUrl, pw, ph) { backdropRequest(context, slide.backdropUrl, pw, ph) }
                AsyncImage(model = model, contentDescription = null, contentScale = ContentScale.Crop, alignment = Alignment.TopCenter, modifier = Modifier.fillMaxSize(), onSuccess = { ground?.loaded = slide.backdropUrl })
            }
        }
        // Left darkening close to round 64's, a little lighter and smooth; the old bottom fade into the rows.
        if (ground == null) Box(Modifier.fillMaxSize().drawWithCache {
            val left = Brush.horizontalGradient(
                0f to bg.copy(alpha = 0.92f), 0.30f to bg.copy(alpha = 0.74f), 0.52f to bg.copy(alpha = 0.28f), 0.70f to Color.Transparent,
                endX = size.width
            )
            val bottom = Brush.verticalGradient(0.55f to Color.Transparent, 0.86f to bg.copy(alpha = 0.75f), 1f to bg, endY = size.height)
            onDrawBehind { drawRect(left); drawRect(bottom) }
        })
        if (footGone != null) androidx.compose.foundation.layout.Spacer(Modifier.fillMaxSize().nuvioCFoot134(footGone, footInset)) // [fork] round 134; round 137: after Normal's fades, so it takes them away too

        val new123 = com.nuvio.tv.NuvioCFeatures.FEATURED_LOOK_123 // [fork] round 123: the details page's order and buttons
        com.nuvio.tv.ui.screens.detail.NuvioCHeroScope123(new123) {
        Column(
            modifier = Modifier.align(Alignment.BottomStart).padding(start = margin, bottom = 18.dp)
                .then(if (new123) Modifier.fillMaxWidth().padding(end = margin) else Modifier.fillMaxWidth(0.46f))
                .graphicsLayer {
                    alpha = textAlpha()
                    if (com.nuvio.tv.NuvioCFeatures.FEATURED_TURNS_135) compositingStrategy = androidx.compose.ui.graphics.CompositingStrategy.ModulateAlpha
                },
            verticalArrangement = Arrangement.Bottom
        ) {
            NuvioCFadeThrough(target = item, key = { it.id }, contentAlignment = Alignment.BottomStart) { slide ->
                if (com.nuvio.tv.NuvioCFeatures.FEATURED_V66E && com.nuvio.tv.NuvioCFeatures.FEATURED_C2_88) NuvioCFeaturedTextC2(slide, infos[slide.id], quality[slide.id].orEmpty(), ratings[slide.id], ratingOrder, ratingsPending(slide.id), editions[slide.id].orEmpty()) // [fork] round 88
                else if (com.nuvio.tv.NuvioCFeatures.FEATURED_V66E) NuvioCFeaturedTextV66e(slide, infos[slide.id], quality[slide.id].orEmpty(), ratings[slide.id], ratingOrder, ratingsPending(slide.id), editions[slide.id].orEmpty())
                else if (com.nuvio.tv.NuvioCFeatures.FEATURED_V66B) NuvioCFeaturedTextV66b(slide, infos[slide.id], quality[slide.id].orEmpty())
                else NuvioCFeaturedTextV66(slide, infos[slide.id], null)
            }
            Spacer(Modifier.height(if (new123) 10.dp else 12.dp))
            val label = NuvioCFeaturedRules.labelFor(cw)
            val isShow = item.apiType.equals("series", true) || item.apiType.equals("tv", true)
            val playText = when {
                label.season != null && label.episode != null -> stringResource(
                    if (label.resume) R.string.nuvio_c_featured_resume_episode else R.string.nuvio_c_featured_play_episode, label.season, label.episode
                )
                label.resume -> stringResource(R.string.nuvio_c_featured_resume)
                // [fork] round 66c: an unstarted show names its first episode, like the details page
                isShow && com.nuvio.tv.NuvioCFeatures.FEATURED_V66B -> stringResource(R.string.nuvio_c_featured_play_episode, 1, 1)
                else -> stringResource(R.string.nuvio_c_featured_play)
            }.let { old ->
                if (!com.nuvio.tv.NuvioCFeatures.FEATURED_PLAY_TEXT_V67) old
                else nuvioCPlayText67(NuvioCFeaturedRules.playText67(cw, isShow, item.id in watchedFilms || (item.imdbId != null && item.imdbId in watchedFilms)))
            }
            val latestNext by rememberUpdatedState(onNext)
            val latestPrevious by rememberUpdatedState(onPrevious)
            var focusedButton by remember { mutableIntStateOf(-1) }
            var leftArmed by remember { mutableStateOf(false) }
            val lastButton = 1 // Play, Details
            fun focused(i: Int) { focusedButton = i; onButtonFocused(i) }
            // [fork] round 67: one line, never two; the part after " · " drops first when the pill doesn't fit
            val nuvioCPlayShown = if (com.nuvio.tv.NuvioCFeatures.FEATURED_PLAY_TEXT_V67) nuvioCFitPlayText67(playText, stringResource(R.string.nuvio_c_featured_details)) else playText
            NuvioCFeaturedFoot123(new123, ratings = { // [fork] round 123: the ratings on the right of the buttons' line
                NuvioCFadeThrough(target = item, key = { it.id }, contentAlignment = Alignment.CenterEnd) { slide ->
                    com.nuvio.tv.ui.screens.detail.NuvioCRatings123(ratings[slide.id], ratingOrder)
                }
            }) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(if (com.nuvio.tv.NuvioCFeatures.FEATURED_V66B && !new123) 14.dp else com.nuvio.tv.ui.screens.detail.NuvioCHeroRow65.gap),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .padding(vertical = 6.dp)
                    .focusProperties { canFocus = focusable }
                    .onPreviewKeyEvent { event ->
                        if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                        val horizontal = event.key == Key.DirectionRight || event.key == Key.DirectionLeft
                        if (!horizontal) { leftArmed = false; return@onPreviewKeyEvent false }
                        when (nuvioCFeaturedKey(event.key == Key.DirectionRight, focusedButton, lastButton, leftArmed, items.size)) {
                            NuvioCFeaturedKey.NEXT -> { leftArmed = false; latestNext(); true }
                            NuvioCFeaturedKey.PREVIOUS -> { leftArmed = true; latestPrevious(); true }
                            NuvioCFeaturedKey.PASS -> { if (event.key == Key.DirectionRight) leftArmed = false; false }
                        }
                    }
            ) {
                com.nuvio.tv.ui.screens.detail.PlayButton(
                    text = nuvioCPlayShown,
                    enabled = focusable,
                    onClick = onPlay,
                    onLongPress = onPlayLongPress,
                    focusRequester = playRequester,
                    modifier = Modifier.onFocusChanged { if (it.isFocused) focused(0) else if (focusedButton == 0) focusedButton = -1 }
                )
                if (com.nuvio.tv.NuvioCFeatures.FEATURED_V66B) com.nuvio.tv.ui.screens.detail.PlayButton( // [fork] round 66b: Details as a pill, icon and text
                    text = stringResource(R.string.nuvio_c_featured_details),
                    enabled = focusable,
                    onClick = onDetails,
                    focusRequester = detailsRequester,
                    nuvioCIcon = androidx.compose.ui.graphics.vector.rememberVectorPainter(Icons.Outlined.Info),
                    nuvioCSecondary = true,
                    modifier = Modifier.onFocusChanged { if (it.isFocused) focused(1) else if (focusedButton == 1) focusedButton = -1 }
                ) else NuvioCFeaturedRoundButton(
                    icon = Icons.Outlined.Info, description = stringResource(R.string.nuvio_c_featured_details), enabled = focusable, onClick = onDetails,
                    modifier = Modifier.focusRequester(detailsRequester).onFocusChanged { if (it.isFocused) focused(1) else if (focusedButton == 1) focusedButton = -1 }
                )
            }
            }
            if (items.size > 1) {
                Spacer(Modifier.height(10.dp))
                NuvioCFeaturedDots(count = items.size, active = index, timer = timer)
            }
        }
        }
    }
}

@Composable
private fun NuvioCFeaturedTextV66(item: MetaPreview, info: com.nuvio.tv.core.di.NuvioCFeaturedInfo?, inWatchlist: Boolean?) {
    val context = LocalContext.current
    Column(verticalArrangement = Arrangement.Bottom) {
        // Tags: context ("NEW EPISODE…"), rank, new / new season, your rating; only those known, no empty gaps.
        val context66 = info?.contextTag?.takeIf { it.isNotBlank() && com.nuvio.tv.NuvioCFeatures.FEATURED_CONTEXT_TAGS }
        val rankEntry = NuvioCHeroSource.of(item.id)
        val rank = if (com.nuvio.tv.NuvioCFeatures.FEATURED_BADGES) NuvioCFeaturedBadgeRules.rank(rankEntry) else null
        val status = if (com.nuvio.tv.NuvioCFeatures.FEATURED_BADGES && context66 == null) NuvioCFeaturedBadgeRules.status(item, info) else null
        val tags = buildList {
            context66?.let { add(it to true) }
            if (rank != null && rankEntry != null) add(stringResource(R.string.nuvio_c_featured_rank, rank, rankEntry.catalogName) to false)
            status?.let { add(stringResource(if (it == NuvioCFeaturedBadgeRules.Status.NEW_SEASON) R.string.nuvio_c_featured_new_season else R.string.nuvio_c_featured_new) to false) }
        }
        if (tags.isNotEmpty()) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                tags.take(3).forEach { (t, strong) -> NuvioCFeaturedChip(t, strong) }
            }
            Spacer(Modifier.height(12.dp))
        }
        // Logo: one fixed box for every title, bottom-left aligned inside it.
        var logoFailed by remember(item.logo) { mutableStateOf(false) }
        Box(Modifier.width(FEATURED_V66_LOGO_W).height(FEATURED_V66_LOGO_H), contentAlignment = Alignment.BottomStart) {
            if (!item.logo.isNullOrBlank() && !logoFailed) {
                val model = remember(item.logo) { logoRequest(context, item.logo) }
                AsyncImage(
                    model = model, contentDescription = item.name, contentScale = ContentScale.Fit, alignment = Alignment.BottomStart,
                    onState = { if (it is AsyncImagePainter.State.Error) logoFailed = true },
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Text(item.name, style = MaterialTheme.typography.headlineLarge, color = NuvioTheme.colors.TextPrimary, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
        }
        // Certificate · genres · year · length | quality badges (cache only, nothing looked up here).
        val isSeries = item.apiType.equals("series", true) || item.apiType.equals("tv", true)
        val facts = remember(item.id, item.genres, item.releaseInfo, item.runtime, item.seasonCount) {
            listOfNotNull(
                item.genres.take(2).filter { it.isNotBlank() }.joinToString(" · ") { localizedGenreLabel(context, it) }.takeIf { it.isNotBlank() },
                NuvioCFeaturedRules.year(item.releaseInfo),
                if (isSeries) item.seasonCount?.takeIf { it > 0 }?.let { context.resources.getQuantityString(R.plurals.nuvio_c_featured_seasons, it, it) }
                else formatHeroRuntime(item.runtime)
            ).joinToString("  ·  ")
        }
        val certificate = info?.certificate ?: item.ageRating?.takeIf { it.isNotBlank() }
        val badges = remember(item.id) {
            com.nuvio.tv.data.quality.TitleQualityCache.shared(context).peekMetaStale(item.id)?.quality?.labels.orEmpty().take(3)
        }
        if (facts.isNotBlank() || certificate != null || badges.isNotEmpty()) {
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (certificate != null) Text(certificate, style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.85f), maxLines = 1,
                    modifier = Modifier.border(1.dp, Color.White.copy(alpha = 0.5f), RoundedCornerShape(3.dp)).padding(horizontal = 5.dp, vertical = 1.dp))
                if (facts.isNotBlank()) Text(facts, style = MaterialTheme.typography.labelMedium, color = NuvioTheme.colors.TextPrimary.copy(alpha = 0.78f),
                    maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                if (badges.isNotEmpty()) {
                    Box(Modifier.width(1.dp).height(14.dp).background(Color.White.copy(alpha = 0.3f)))
                    badges.forEach { b ->
                        Text(b, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 10.sp), color = Color.White, maxLines = 1,
                            modifier = Modifier.background(Color.White.copy(alpha = 0.16f), RoundedCornerShape(3.dp)).padding(horizontal = 5.dp, vertical = 1.dp))
                    }
                }
            }
        }
        val synopsis = item.description?.let { NuvioCHeroSpec.homeSynopsis(it) }
        if (!synopsis.isNullOrBlank()) {
            Spacer(Modifier.height(10.dp))
            Text(
                text = synopsis,
                style = NuvioCHeroSpec.detailSynopsisStyle(MaterialTheme.typography.bodyMedium),
                color = NuvioTheme.colors.TextPrimary.copy(alpha = NuvioCHeroSpec.DETAIL_SYNOPSIS_ALPHA),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth(0.95f)
            )
        }
    }
}

/**
 * [fork] round 66b featured_v66b: one context line in the round 65 style, 10 dp above the logo's real top (the logo
 * is sized to fit 300 x 74 dp and the box hugs it, so the gap is the same for wide and tall logos); genres; then the
 * details page's year • length | rating and badges line (max 4); two-line synopsis.
 */
@Composable
private fun NuvioCFeaturedTextV66b(item: MetaPreview, info: com.nuvio.tv.core.di.NuvioCFeaturedInfo?, labels: List<String>) {
    val context = LocalContext.current
    Column(verticalArrangement = Arrangement.Bottom) {
        val tag = info?.contextTag?.takeIf { it.isNotBlank() && com.nuvio.tv.NuvioCFeatures.FEATURED_CONTEXT_TAGS }
        if (tag != null) {
            NuvioCFeaturedContextLine(tag)
            Spacer(Modifier.height(10.dp))
        }
        var logoFailed by remember(item.logo) { mutableStateOf(false) }
        if (!item.logo.isNullOrBlank() && !logoFailed) {
            val model = remember(item.logo) { logoRequest(context, item.logo) }
            AsyncImage(
                model = model, contentDescription = item.name, contentScale = ContentScale.Fit, alignment = Alignment.BottomStart,
                onState = { if (it is AsyncImagePainter.State.Error) logoFailed = true },
                modifier = Modifier.sizeIn(maxWidth = FEATURED_V66_LOGO_W, maxHeight = FEATURED_V66_LOGO_H)
            )
        } else {
            Text(item.name, style = MaterialTheme.typography.headlineLarge, color = NuvioTheme.colors.TextPrimary, maxLines = 2, overflow = TextOverflow.Ellipsis,
                modifier = Modifier.widthIn(max = FEATURED_V66_LOGO_W * 1.4f))
        }
        val isSeries = item.apiType.equals("series", true) || item.apiType.equals("tv", true)
        val genres = remember(item.id, item.genres, item.seasonCount) {
            listOfNotNull(
                item.genres.take(3).filter { it.isNotBlank() }.joinToString(" · ") { localizedGenreLabel(context, it) }.takeIf { it.isNotBlank() },
                // [fork] round 66d: seasons move to the year line
                if (isSeries && !com.nuvio.tv.NuvioCFeatures.FEATURED_BADGES_V66D) item.seasonCount?.takeIf { it > 0 }?.let { context.resources.getQuantityString(R.plurals.nuvio_c_featured_seasons, it, it) } else null
            ).joinToString(" · ")
        }
        val rating = info?.certificate ?: item.ageRating?.takeIf { it.isNotBlank() }
        if (com.nuvio.tv.NuvioCFeatures.FEATURED_V66C) {
            // [fork] round 66c: the details facts line: its age rating chip, then genres · seasons in its own style
            if (genres.isNotBlank() || rating != null) {
                Spacer(Modifier.height(if (com.nuvio.tv.NuvioCFeatures.FEATURED_BADGES_V66D) 8.dp else 10.dp))
                val (factsStyle, factsColor) = com.nuvio.tv.ui.screens.detail.nuvioCFactsTextStyle()
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    rating?.let { com.nuvio.tv.ui.screens.detail.NuvioCAgeRatingChip(it) }
                    if (genres.isNotBlank()) Text(genres, style = factsStyle, color = factsColor, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        } else if (genres.isNotBlank()) {
            Spacer(Modifier.height(10.dp))
            Text(genres, style = MaterialTheme.typography.labelMedium, color = NuvioTheme.colors.TextPrimary.copy(alpha = 0.78f), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        val lead = remember(item.id, item.releaseInfo, item.runtime, item.seasonCount) {
            // [fork] round 66d: shows read "2022 • 5 seasons" (length when the season count is unknown); films keep the length
            val seasons = if (com.nuvio.tv.NuvioCFeatures.FEATURED_BADGES_V66D && isSeries) item.seasonCount?.takeIf { it > 0 }
                ?.let { context.resources.getQuantityString(R.plurals.nuvio_c_featured_seasons, it, it) } else null
            listOfNotNull(com.nuvio.tv.ui.screens.detail.nuvioCYearText(item.releaseInfo), seasons ?: com.nuvio.tv.ui.screens.detail.nuvioCRuntimeHrMin(item.runtime))
                .joinToString(" \u00B7 ").takeIf { it.isNotBlank() }
        }
        val lineRating = if (com.nuvio.tv.NuvioCFeatures.FEATURED_V66C) null else rating
        if (lead != null || labels.isNotEmpty() || lineRating != null) {
            Spacer(Modifier.height(8.dp))
            com.nuvio.tv.ui.screens.detail.NuvioCQualityLineStatic(lead = lead, labels = labels, max = 4, rating = lineRating, filled = com.nuvio.tv.NuvioCFeatures.FEATURED_V66C, compact = com.nuvio.tv.NuvioCFeatures.FEATURED_BADGES_V66D, lineColor = if (com.nuvio.tv.NuvioCFeatures.CAROUSEL_LINE_COLOUR) NuvioTheme.colors.TextPrimary.copy(alpha = if (com.nuvio.tv.NuvioCFeatures.FEATURED_BADGES_V66D) 0.64f else NuvioCHeroSpec.DETAIL_SYNOPSIS_ALPHA) else null) // [fork] round 71: the synopsis colour
        }
        val synopsis = item.description?.let { NuvioCHeroSpec.homeSynopsis(it) }
        if (!synopsis.isNullOrBlank()) {
            Spacer(Modifier.height(10.dp))
            Text(
                text = synopsis,
                // [fork] round 66d: a touch smaller and dimmer so the logo and Play lead
                style = NuvioCHeroSpec.detailSynopsisStyle(MaterialTheme.typography.bodyMedium).let { if (com.nuvio.tv.NuvioCFeatures.FEATURED_BADGES_V66D) it.copy(fontSize = 11.5.sp, lineHeight = 16.5.sp) else it },
                color = NuvioTheme.colors.TextPrimary.copy(alpha = if (com.nuvio.tv.NuvioCFeatures.FEATURED_BADGES_V66D) 0.64f else NuvioCHeroSpec.DETAIL_SYNOPSIS_ALPHA),
                maxLines = if (com.nuvio.tv.NuvioCFeatures.FEATURED_V66C) 3 else 2, // [fork] round 66c: three lines
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth(0.95f)
            )
        }
    }
}

/**
 * [fork] round 66e featured_v66e: the details page's order. Context line (when • what), logo; age rating chip + genres
 * on one line ("…" when long); ratings line (top 3, held while MDBList answers); synopsis, four lines; then
 * year • seasons | badges (resolutions filled).
 */
@Composable
private fun NuvioCFeaturedTextV66e(
    item: MetaPreview,
    info: com.nuvio.tv.core.di.NuvioCFeaturedInfo?,
    labels: List<String>,
    ratings: MDBListRatings?,
    ratingOrder: List<String>,
    ratingsPending: Boolean,
    editions: List<String>
) {
    val context = LocalContext.current
    val isSeries = item.apiType.equals("series", true) || item.apiType.equals("tv", true)
    Column(verticalArrangement = Arrangement.Bottom) {
        val first = info?.contextTag?.takeIf { it.isNotBlank() && com.nuvio.tv.NuvioCFeatures.FEATURED_CONTEXT_TAGS }
        val second = if (com.nuvio.tv.NuvioCFeatures.TAGS_SECOND_PART) {
            info?.identity
                ?: (if (!isSeries) com.nuvio.tv.core.nuvioc.NuvioCFeaturedTag66e.edition(editions) else null)
                ?: ratings?.let { com.nuvio.tv.core.nuvioc.NuvioCFeaturedTag66e.acclaimed(it.metacritic, it.tomatoes, it.tomatoesCertified) }
        } else null
        val full = com.nuvio.tv.core.nuvioc.NuvioCFeaturedTag66e.join(first, second)
        if (full != null) {
            // one line: when both parts don't fit, the second part goes
            var tooLong by remember(item.id, full) { mutableStateOf(false) }
            val shown = if (tooLong && first != null) first else full
            Text(
                text = shown,
                style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 1.2.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold),
                color = NuvioTheme.colors.Secondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                onTextLayout = { r -> if (!tooLong && r.hasVisualOverflow && shown == full && first != null && second != null) tooLong = true }
            )
            Spacer(Modifier.height(10.dp))
        }
        var logoFailed by remember(item.logo) { mutableStateOf(false) }
        if (!item.logo.isNullOrBlank() && !logoFailed) {
            val model = remember(item.logo) { logoRequest(context, item.logo) }
            AsyncImage(
                model = model, contentDescription = item.name, contentScale = ContentScale.Fit, alignment = Alignment.BottomStart,
                onState = { if (it is AsyncImagePainter.State.Error) logoFailed = true },
                modifier = Modifier.sizeIn(maxWidth = FEATURED_V66_LOGO_W, maxHeight = FEATURED_V66_LOGO_H)
            )
        } else {
            Text(item.name, style = MaterialTheme.typography.headlineLarge, color = NuvioTheme.colors.TextPrimary, maxLines = 2, overflow = TextOverflow.Ellipsis,
                modifier = Modifier.widthIn(max = FEATURED_V66_LOGO_W * 1.4f))
        }
        // genres line: the details facts line's age rating chip, then genres (one line, "…" when long)
        val genres = remember(item.id, item.genres) {
            item.genres.take(3).filter { it.isNotBlank() }.joinToString(" · ") { localizedGenreLabel(context, it) }
        }
        val rating = info?.certificate ?: item.ageRating?.takeIf { it.isNotBlank() }
        if (genres.isNotBlank() || rating != null) {
            Spacer(Modifier.height(8.dp))
            val (factsStyle, factsColor) = com.nuvio.tv.ui.screens.detail.nuvioCFactsTextStyle()
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                rating?.let { com.nuvio.tv.ui.screens.detail.NuvioCAgeRatingChip(it) }
                if (genres.isNotBlank()) Text(genres, style = factsStyle, color = factsColor, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        // ratings line: top 3 in MDBList order; while MDBList is answering the space is held so nothing jumps
        if (ratings != null) {
            Spacer(Modifier.height(8.dp))
            MDBListRatingsRow(ratings = ratings, order = ratingOrder, maxItems = 3)
        } else if (com.nuvio.tv.ui.screens.detail.rememberNuvioCRatingsHold(ratingsPending, item.id)) {
            Spacer(Modifier.height(8.dp))
            MDBListRatingsRow(ratings = com.nuvio.tv.ui.screens.detail.NUVIO_C_RATINGS_PLACEHOLDER, modifier = Modifier.alpha(0f))
        }
        val synopsis = item.description?.let { NuvioCHeroSpec.homeSynopsis(it) }
        if (com.nuvio.tv.NuvioCFeatures.FEATURED_TAGLINE_81) {
            // [fork] round 81: the TMDB tagline in place of the synopsis; no tagline = the synopsis's first sentence, 2 lines
            NuvioCFeaturedLine81(info = info, synopsis = synopsis)
        } else if (!synopsis.isNullOrBlank()) {
            Spacer(Modifier.height(8.dp))
            Text(
                text = synopsis,
                style = NuvioCHeroSpec.detailSynopsisStyle(MaterialTheme.typography.bodyMedium).copy(fontSize = 11.5.sp, lineHeight = 16.5.sp),
                color = NuvioTheme.colors.TextPrimary.copy(alpha = 0.64f),
                maxLines = 4,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth(0.95f)
            )
        }
        // year • seasons (TMDB, then the catalog; length when unknown) | badges
        val seasonCount = info?.seasons ?: info?.latestSeason ?: item.seasonCount
        val lead = remember(item.id, item.releaseInfo, item.runtime, seasonCount) {
            val seasons = if (isSeries) seasonCount?.takeIf { it > 0 }
                ?.let { context.resources.getQuantityString(R.plurals.nuvio_c_featured_seasons, it, it) } else null
            listOfNotNull(com.nuvio.tv.ui.screens.detail.nuvioCYearText(item.releaseInfo), seasons ?: com.nuvio.tv.ui.screens.detail.nuvioCRuntimeHrMin(item.runtime))
                .joinToString(" \u00B7 ").takeIf { it.isNotBlank() }
        }
        if (lead != null || labels.isNotEmpty()) {
            Spacer(Modifier.height(10.dp))
            com.nuvio.tv.ui.screens.detail.NuvioCQualityLineStatic(lead = lead, labels = labels, max = 4, compact = true, lineColor = if (com.nuvio.tv.NuvioCFeatures.CAROUSEL_LINE_COLOUR) NuvioTheme.colors.TextPrimary.copy(alpha = 0.64f) else null) // [fork] round 71: the synopsis colour
        }
    }
}

// ---- [fork] round 88 FEATURED_C2_88 / FEATURED_EYEBROW_SPLIT_88 -------------------------------------------------------
/**
 * Owner's pick C2: context line (live status in the accent, network part soft white), logo, tagline (TMDB; none = no
 * line, the synopsis is shown anyway), ratings line with the quality badges after a thin bar, synopsis in 3 lines, then
 * year • seasons | age rating chip + genres. The column is bottom-aligned, so the buttons, dots and rows stay put and
 * the block grows upward.
 */
@Composable
private fun NuvioCFeaturedTextC2(
    item: MetaPreview,
    info: com.nuvio.tv.core.di.NuvioCFeaturedInfo?,
    labels: List<String>,
    ratings: MDBListRatings?,
    ratingOrder: List<String>,
    ratingsPending: Boolean,
    editions: List<String>
) {
    val context = LocalContext.current
    val isSeries = item.apiType.equals("series", true) || item.apiType.equals("tv", true)
    val lineColor = NuvioTheme.colors.TextPrimary.copy(alpha = 0.64f)
    val new123 = com.nuvio.tv.NuvioCFeatures.FEATURED_LOOK_123 // [fork] round 123
    Column(verticalArrangement = Arrangement.Bottom) {
        // context line
        val first = info?.contextTag?.takeIf { it.isNotBlank() && com.nuvio.tv.NuvioCFeatures.FEATURED_CONTEXT_TAGS }
        val second = if (com.nuvio.tv.NuvioCFeatures.TAGS_SECOND_PART) {
            info?.identity
                ?: (if (!isSeries) com.nuvio.tv.core.nuvioc.NuvioCFeaturedTag66e.edition(editions) else null)
                ?: ratings?.let { com.nuvio.tv.core.nuvioc.NuvioCFeaturedTag66e.acclaimed(it.metacritic, it.tomatoes, it.tomatoesCertified) }
        } else null
        val parts = com.nuvio.tv.core.nuvioc.NuvioCRound88Rules.eyebrow(first, second)
        if (parts != null) {
            // one line: when both parts don't fit, the network part goes
            var tooLong by remember(item.id, parts) { mutableStateOf(false) }
            val accent = NuvioTheme.colors.Secondary
            val split = com.nuvio.tv.NuvioCFeatures.FEATURED_EYEBROW_SPLIT_88
            val restColor = if (split) NuvioTheme.colors.TextPrimary.copy(alpha = 0.7f) else accent
            val live = parts.live
            val rest = parts.rest?.takeIf { !(tooLong && live != null) }
            val text = buildAnnotatedString {
                if (live != null) withStyle(SpanStyle(color = accent)) { append(live) }
                if (rest != null) {
                    if (live != null) withStyle(SpanStyle(color = if (split) restColor.copy(alpha = 0.45f) else accent)) {
                        append(if (new123) "  \u2022  " else com.nuvio.tv.core.nuvioc.NuvioCFeaturedTag66e.SEPARATOR) // [fork] round 123: the thicker dot
                    }
                    withStyle(SpanStyle(color = restColor)) { append(rest) }
                }
            }
            val tagStyle = MaterialTheme.typography.labelMedium.copy(letterSpacing = 1.2.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)
            Text(
                text = text,
                style = if (new123) tagStyle.nuvioCStrong126() else tagStyle, // [fork] round 126
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                onTextLayout = { r -> if (!tooLong && r.hasVisualOverflow && rest != null && live != null) tooLong = true }
            )
            Spacer(Modifier.height(10.dp))
        }
        // logo
        var logoFailed by remember(item.logo) { mutableStateOf(false) }
        if (!item.logo.isNullOrBlank() && !logoFailed) {
            val model = remember(item.logo) { logoRequest(context, item.logo) }
            AsyncImage(
                model = model, contentDescription = item.name, contentScale = ContentScale.Fit, alignment = Alignment.BottomStart,
                onState = { if (it is AsyncImagePainter.State.Error) logoFailed = true },
                modifier = Modifier.sizeIn(maxWidth = FEATURED_V66_LOGO_W, maxHeight = FEATURED_V66_LOGO_H)
            )
        } else {
            Text(item.name, style = MaterialTheme.typography.headlineLarge, color = NuvioTheme.colors.TextPrimary, maxLines = 2, overflow = TextOverflow.Ellipsis,
                modifier = Modifier.widthIn(max = FEATURED_V66_LOGO_W * 1.4f))
        }
        // [fork] round 105 FEATURED_READY_105: no line is ever held empty. What is known in the slide's first moment is
        // drawn; a tagline or a ratings line that comes later waits for the slide's next turn, so nothing jumps.
        val ready105 = com.nuvio.tv.NuvioCFeatures.FEATURED_READY_105
        val known = info?.tagline?.let { com.nuvio.tv.ui.screens.detail.nuvioCTaglineText(it) }
        val late105 = ready105 && rememberNuvioCSlideSettled105(item.id)
        val taglineShown = remember(item.id) { booleanArrayOf(false) }
        val lineShown = remember(item.id) { booleanArrayOf(false) }
        val slideIn108 = ready105 && com.nuvio.tv.NuvioCFeatures.FEATURED_FIRST_108 // round 108: late lines slide in instead of waiting
        val tagline = if (!ready105 || !late105 || taglineShown[0] || slideIn108) known else null
        if (tagline != null) taglineShown[0] = true
        if (info == null && !ready105) {
            // [fork] round 90 FEATURED_TAGLINE_HOLD_90: held 1.2 s at most, so a slow or failed TMDB answer leaves no gap
            if (!com.nuvio.tv.NuvioCFeatures.FEATURED_TAGLINE_HOLD_90 || rememberNuvioCTaglineHold90(item.id)) Spacer(Modifier.height(8.dp + 18.dp))
        } else NuvioCLateLine108(item.id, tagline != null, slideIn108) {
            Spacer(Modifier.height(8.dp))
            CompositionLocalProvider(com.nuvio.tv.ui.screens.detail.LocalNuvioCTaglineSize provides (13f to 18f)) {
                com.nuvio.tv.ui.screens.detail.NuvioCTagline(tagline = tagline.orEmpty(), widthFraction = if (new123) com.nuvio.tv.ui.screens.detail.NuvioCHero123.TEXT_WIDTH else 0.95f)
            }
        }
        if (new123) { NuvioCFeaturedLines123(item, info, isSeries, slideIn108); return@Column } // [fork] round 123: facts, genres, two lines of synopsis
        // ratings | quality badges (ratings space held while MDBList answers, so nothing jumps)
        val holdRatings = !ready105 && ratings == null && com.nuvio.tv.ui.screens.detail.rememberNuvioCRatingsHold(ratingsPending, item.id)
        val showRatings = ratings != null || holdRatings
        val lineOpen = !ready105 || !late105 || lineShown[0] || slideIn108
        val lineOn = lineOpen && (showRatings || labels.isNotEmpty())
        if (lineOn) lineShown[0] = true
        NuvioCLateLine108(item.id, lineOn, slideIn108) {
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (ratings != null) {
                    // [fork] round 112: all of them, as many whole ones as the line holds
                    if (com.nuvio.tv.NuvioCFeatures.FEATURED_RATINGS_112 && labels.isEmpty()) MDBListRatingsRow(ratings = ratings, order = ratingOrder, fitOneLine = true)
                    else MDBListRatingsRow(ratings = ratings, order = ratingOrder, maxItems = 3)
                }
                else if (holdRatings) MDBListRatingsRow(ratings = com.nuvio.tv.ui.screens.detail.NUVIO_C_RATINGS_PLACEHOLDER, modifier = Modifier.alpha(0f))
                if (labels.isNotEmpty()) {
                    if (showRatings) NuvioCFeaturedBarC2(lineColor, visible = ratings != null || !com.nuvio.tv.NuvioCFeatures.FEATURED_BAR_90) // [fork] round 90: no lone bar during the hold
                    com.nuvio.tv.ui.screens.detail.NuvioCQualityLineStatic(lead = null, labels = labels, max = 4, compact = true, lineColor = lineColor)
                }
            }
        }
        // synopsis, 3 lines
        val synopsis = item.description?.let { NuvioCHeroSpec.homeSynopsis(it) }
        if (!synopsis.isNullOrBlank()) {
            Spacer(Modifier.height(10.dp))
            Text(
                text = synopsis,
                style = NuvioCHeroSpec.detailSynopsisStyle(MaterialTheme.typography.bodyMedium).copy(fontSize = 11.5.sp, lineHeight = 16.5.sp),
                color = lineColor,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth(0.95f)
            )
        }
        // year • seasons (TMDB, then the catalog; length when unknown) | age rating chip + genres
        val seasonCount = info?.seasons ?: info?.latestSeason ?: item.seasonCount
        val lead = remember(item.id, item.releaseInfo, item.runtime, seasonCount) {
            val seasons = if (isSeries) seasonCount?.takeIf { it > 0 }
                ?.let { context.resources.getQuantityString(R.plurals.nuvio_c_featured_seasons, it, it) } else null
            listOfNotNull(com.nuvio.tv.ui.screens.detail.nuvioCYearText(item.releaseInfo), seasons ?: com.nuvio.tv.ui.screens.detail.nuvioCRuntimeHrMin(item.runtime))
                .joinToString(" \u00B7 ").takeIf { it.isNotBlank() }
        }
        val genres = remember(item.id, item.genres) {
            item.genres.take(3).filter { it.isNotBlank() }.joinToString(" · ") { localizedGenreLabel(context, it) }
        }
        val rating = info?.certificate ?: item.ageRating?.takeIf { it.isNotBlank() }
        if (com.nuvio.tv.NuvioCFeatures.FEATURED_LINE_90) {
            // [fork] round 90 (owner's L1): age chip, then year · seasons / length · genres; missing parts drop with their dot
            val seasons = if (isSeries) seasonCount?.takeIf { it > 0 }
                ?.let { context.resources.getQuantityString(R.plurals.nuvio_c_featured_seasons, it, it) } else null
            val text = remember(item.id, item.releaseInfo, item.runtime, seasons, item.genres) {
                com.nuvio.tv.core.nuvioc.NuvioCRound90Rules.bottomLine(
                    com.nuvio.tv.ui.screens.detail.nuvioCYearText(item.releaseInfo),
                    seasons ?: com.nuvio.tv.ui.screens.detail.nuvioCRuntimeHrMin(item.runtime),
                    item.genres.take(3).filter { it.isNotBlank() }.map { localizedGenreLabel(context, it) }
                )
            }
            if (rating != null || text != null) {
                Spacer(Modifier.height(10.dp))
                val (factsStyle, factsColor) = com.nuvio.tv.ui.screens.detail.nuvioCFactsTextStyle()
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (rating != null) {
                        com.nuvio.tv.ui.screens.detail.NuvioCAgeRatingChip(rating)
                        if (text != null) Spacer(Modifier.width(10.dp))
                    }
                    if (text != null) Text(text, style = factsStyle, color = factsColor, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            return@Column
        }
        if (lead != null || rating != null || genres.isNotBlank()) {
            Spacer(Modifier.height(10.dp))
            val (factsStyle, factsColor) = com.nuvio.tv.ui.screens.detail.nuvioCFactsTextStyle()
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (lead != null) com.nuvio.tv.ui.screens.detail.NuvioCQualityLineStatic(lead = lead, labels = emptyList(), compact = true, lineColor = lineColor)
                if (lead != null && (rating != null || genres.isNotBlank())) NuvioCFeaturedBarC2(lineColor)
                if (rating != null) {
                    com.nuvio.tv.ui.screens.detail.NuvioCAgeRatingChip(rating)
                    if (genres.isNotBlank()) Spacer(Modifier.width(10.dp))
                }
                if (genres.isNotBlank()) Text(genres, style = factsStyle, color = factsColor, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

/** [fork] round 108 FEATURED_FIRST_108: a line of the block. There from the slide's first frame = drawn at once; later = it opens its space and fades in. */
@Composable
internal fun NuvioCLateLine108(key: Any?, visible: Boolean, slideIn: Boolean, content: @Composable () -> Unit) {
    if (!slideIn) { if (visible) content(); return }
    val state = remember(key) { androidx.compose.animation.core.MutableTransitionState(visible) }
    state.targetState = visible
    androidx.compose.animation.AnimatedVisibility(
        visibleState = state,
        enter = androidx.compose.animation.expandVertically(tween(320, easing = FastOutSlowInEasing), expandFrom = Alignment.Bottom) + androidx.compose.animation.fadeIn(tween(320, delayMillis = 60)),
        exit = androidx.compose.animation.ExitTransition.None
    ) { Column { content() } }
}

/** The thin bar between two parts of a carousel line, like the quality line's. */
@Composable
private fun NuvioCFeaturedBarC2(color: Color, visible: Boolean = true) {
    Spacer(Modifier.width(10.dp))
    Box(Modifier.width(1.dp).height(12.dp).background(color.copy(alpha = if (visible) 0.45f else 0f)))
    Spacer(Modifier.width(10.dp))
}

/** [fork] round 105 FEATURED_READY_105: whether the carousel itself is on screen yet (it fades in once on a cold start). */
private object NuvioCCarouselShown105 { var shown by mutableStateOf(true) }

/** True once a slide has been on screen for a moment: from then on nothing new joins its text block. */
@Composable
private fun rememberNuvioCSlideSettled105(key: Any?): Boolean {
    val shown = NuvioCCarouselShown105.shown
    var settled by remember(key) { mutableStateOf(false) }
    LaunchedEffect(key, shown) {
        if (!shown || settled) return@LaunchedEffect
        kotlinx.coroutines.delay(450L)
        settled = true
    }
    return settled
}

/** [fork] round 90 FEATURED_TAGLINE_HOLD_90: true for the first 1.2 s of a slide, while its TMDB answer is awaited. */
@Composable
private fun rememberNuvioCTaglineHold90(key: Any?): Boolean {
    var held by remember(key) { mutableStateOf(true) }
    LaunchedEffect(key) {
        kotlinx.coroutines.delay(1_200L)
        held = false
    }
    return held
}

// ---- [fork] round 67 FEATURED_PLAY_TEXT_V67 ------------------------------------------------------------------------
/** Separator between the Play text's main part and the part that drops first. */
internal const val NUVIO_C_PLAY_SEP = " · "

@Composable
private fun nuvioCMinutesLeft67(minutes: Int): String {
    val time = when {
        minutes < 60 -> stringResource(R.string.nuvio_c_featured_min, minutes)
        minutes % 60 == 0 -> stringResource(R.string.nuvio_c_featured_hr, minutes / 60)
        else -> stringResource(R.string.nuvio_c_featured_hr_min, minutes / 60, minutes % 60)
    }
    return stringResource(R.string.nuvio_c_featured_left, time)
}

/** The pill text for a [NuvioCFeaturedRules.PlayText67], main part and an optional " · " tail. */
@Composable
private fun nuvioCPlayText67(t: NuvioCFeaturedRules.PlayText67): String {
    val tail = t.minutesLeft?.let { nuvioCMinutesLeft67(it) }
    return when (t.kind) {
        NuvioCFeaturedRules.PlayKind67.PLAY -> stringResource(R.string.nuvio_c_featured_play)
        NuvioCFeaturedRules.PlayKind67.PLAY_FIRST_EPISODE -> stringResource(R.string.nuvio_c_featured_play_first_episode)
        NuvioCFeaturedRules.PlayKind67.RESUME_EPISODE -> stringResource(R.string.nuvio_c_featured_resume_episode, t.season ?: 1, t.episode ?: 1) + (tail?.let { NUVIO_C_PLAY_SEP + it } ?: "")
        NuvioCFeaturedRules.PlayKind67.PLAY_NEXT -> stringResource(R.string.nuvio_c_featured_play_next) + NUVIO_C_PLAY_SEP + stringResource(R.string.nuvio_c_featured_se, t.season ?: 1, t.episode ?: 1)
        NuvioCFeaturedRules.PlayKind67.START_SEASON -> stringResource(R.string.nuvio_c_featured_start_season, t.season ?: 1)
        NuvioCFeaturedRules.PlayKind67.PLAY_NEW_EPISODE -> stringResource(R.string.nuvio_c_featured_play_new_episode)
        NuvioCFeaturedRules.PlayKind67.RESUME_FILM -> stringResource(R.string.nuvio_c_featured_resume) + (tail?.let { NUVIO_C_PLAY_SEP + it } ?: "")
        NuvioCFeaturedRules.PlayKind67.WATCH_AGAIN -> stringResource(R.string.nuvio_c_featured_watch_again)
    }
}

/** [text] without its " · " tail. Pure, for tests. */
internal fun nuvioCPlayTextShort67(text: String): String = text.substringBefore(NUVIO_C_PLAY_SEP)

/**
 * Keeps the Play text on one line beside the Details pill: measured against the carousel's text column (46% of the
 * screen) less the Details pill, the gap and the Play pill's own icon and padding; too wide = the tail drops.
 */
@Composable
private fun nuvioCFitPlayText67(text: String, detailsText: String): String {
    if (!text.contains(NUVIO_C_PLAY_SEP)) return text
    val measurer = androidx.compose.ui.text.rememberTextMeasurer()
    val style = MaterialTheme.typography.labelLarge
    val density = LocalDensity.current
    val columnPx = with(density) { (LocalConfiguration.current.screenWidthDp.dp * 0.46f).toPx() }
    // pill chrome: 16 dp sides x2, 18 dp icon, 8 dp icon gap; focus growth room 6 dp; 14 dp between the pills
    val chromePx = with(density) { (16.dp * 2 + 18.dp + 8.dp + 6.dp).toPx() }
    val gapPx = with(density) { 14.dp.toPx() }
    return remember(text, detailsText, style, columnPx) {
        val full = measurer.measure(text, style, maxLines = 1).size.width
        val details = measurer.measure(detailsText, style, maxLines = 1).size.width
        if (full + chromePx + gapPx + details + chromePx <= columnPx) text else nuvioCPlayTextShort67(text)
    }
}

// ---- [fork] round 81 FEATURED_TAGLINE_81 ------------------------------------------------------------------------------
/**
 * The carousel's text line under the ratings: the TMDB tagline (details tagline style, 13 / 18 sp, up to 2 lines), or,
 * when TMDB has none, the synopsis's first sentence (synopsis style, 2 lines). While the title's TMDB info is still on
 * its way, one tagline line is held empty so the block doesn't jump when it lands.
 */
@Composable
private fun NuvioCFeaturedLine81(info: com.nuvio.tv.core.di.NuvioCFeaturedInfo?, synopsis: String?) {
    val tagline = info?.tagline?.let { com.nuvio.tv.ui.screens.detail.nuvioCTaglineText(it) }
    if (info == null) {
        Spacer(Modifier.height(8.dp + 18.dp))
        return
    }
    if (tagline != null) {
        Spacer(Modifier.height(8.dp))
        CompositionLocalProvider(com.nuvio.tv.ui.screens.detail.LocalNuvioCTaglineSize provides (13f to 18f)) {
            com.nuvio.tv.ui.screens.detail.NuvioCTagline(tagline = tagline, widthFraction = 0.95f)
        }
        return
    }
    val first = remember(synopsis) { com.nuvio.tv.core.nuvioc.NuvioCRound81Rules.firstSentence(synopsis) } ?: return
    Spacer(Modifier.height(8.dp))
    Text(
        text = first,
        style = NuvioCHeroSpec.detailSynopsisStyle(MaterialTheme.typography.bodyMedium).copy(fontSize = 11.5.sp, lineHeight = 16.5.sp),
        color = NuvioTheme.colors.TextPrimary.copy(alpha = 0.64f),
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.fillMaxWidth(0.95f)
    )
}
