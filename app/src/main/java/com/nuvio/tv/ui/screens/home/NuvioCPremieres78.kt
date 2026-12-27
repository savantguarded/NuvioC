package com.nuvio.tv.ui.screens.home

import com.nuvio.tv.core.calendar.CalendarEntryKind
import com.nuvio.tv.core.calendar.CalendarState
import com.nuvio.tv.core.calendar.CalendarTitleRecord
import com.nuvio.tv.core.calendar.CalendarTitleType
import com.nuvio.tv.domain.model.ContinueWatchingSortMode
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.transformLatest

// [fork] round 78 PREMIERES_CW_78: official beta.6's "Show Premieres in Continue Watching", fed from our Calendar
// (official's own Calendar is not in Nuvio C). Episode 1 of season 1 of a show the Calendar follows, out in the last
// 7 days and not watched, joins Continue Watching as a premiere card, unless the row already shows that title.

internal const val NUVIO_C_PREMIERE_WINDOW_MS = 7L * 24 * 60 * 60 * 1000
private const val NUVIO_C_PREMIERE_TICK_MS = 15L * 60 * 1000

/** Pure, unit tested: the premiere cards for the Calendar's titles at [nowMs]. */
internal fun nuvioCPremiereCards(
    titles: List<CalendarTitleRecord>,
    nowMs: Long,
    zone: ZoneId,
    dismissed: Set<String>,
    isWatched: (CalendarTitleRecord) -> Boolean
): List<ContinueWatchingItem.NextUp> = titles.mapNotNull { title ->
    if (title.type != CalendarTitleType.SERIES) return@mapNotNull null
    if (!nuvioCPremiereFollowed79(title)) return@mapNotNull null
    val contentId = title.contentId?.takeIf(String::isNotBlank) ?: return@mapNotNull null
    val entry = title.sources.values.asSequence().flatten()
        .firstOrNull { it.kind == CalendarEntryKind.EPISODE && it.season == 1 && it.episode == 1 } ?: return@mapNotNull null
    val releasedAt = entry.airInstantMs
        ?: entry.airDate?.let { runCatching { LocalDate.parse(it).atStartOfDay(zone).toInstant().toEpochMilli() }.getOrNull() }
        ?: return@mapNotNull null
    if (releasedAt > nowMs || nowMs - releasedAt > NUVIO_C_PREMIERE_WINDOW_MS) return@mapNotNull null
    if (nextUpDismissKey(contentId, 1, 0) in dismissed) return@mapNotNull null
    if (isWatched(title)) return@mapNotNull null
    ContinueWatchingItem.NextUp(
        NextUpInfo(
            contentId = contentId,
            contentType = "series",
            name = title.name.orEmpty(),
            poster = title.poster,
            backdrop = title.backdrop,
            logo = title.logo,
            videoId = "$contentId:1:1",
            season = 1,
            episode = 1,
            episodeTitle = entry.title,
            thumbnail = null,
            released = java.time.Instant.ofEpochMilli(releasedAt).toString(),
            hasAired = true,
            lastWatched = 0L,
            sortTimestamp = releasedAt,
            releaseTimestamp = releasedAt,
            isReleaseAlert = true,
            isPremiere = true,
            seedSeason = 1,
            seedEpisode = 0
        )
    )
}

/**
 * [fork] round 79 PREMIERES_FOLLOWED_79: only shows you saved (library, watchlist, your own lists) or belled
 * become premiere cards. Titles the Calendar shows only because of the Extended parts (Coming Soon, MDBList's
 * calendar, Trakt's calendar) and dropped shows stay out. Off = every Calendar show (round 78).
 */
internal fun nuvioCPremiereFollowed79(title: CalendarTitleRecord): Boolean {
    if (!com.nuvio.tv.NuvioCFeatures.PREMIERES_FOLLOWED_79) return true
    if (com.nuvio.tv.core.calendar.CalendarOrigin.DROPPED in title.origins) return false
    return title.origins.any { it.savesFilms }
}

/** Adds the premiere cards the row does not already show (same id, or the same name). */
internal fun nuvioCApplyPremieres(
    state: HomeUiState,
    premieres: List<ContinueWatchingItem.NextUp>,
    sortMode: ContinueWatchingSortMode
): HomeUiState {
    if (premieres.isEmpty() || !state.continueWatchingEnabled) return state
    val shown = state.continueWatchingItems + state.upcomingItems
    val shownIds = shown.mapTo(HashSet()) { it.contentId() }
    val shownNames = shown.mapTo(HashSet()) { nuvioCPremiereName(it) }
    val added = premieres.filterNot { it.info.contentId in shownIds || nuvioCPremiereName(it) in shownNames }
    if (added.isEmpty()) return state
    val (main, upcoming) = splitUpcomingItems(sortContinueWatchingItems(shown + added, sortMode), sortMode)
    return state.copy(continueWatchingItems = main, upcomingItems = upcoming)
}

private fun nuvioCPremiereName(item: ContinueWatchingItem): String = when (item) {
    is ContinueWatchingItem.InProgress -> item.progress.name
    is ContinueWatchingItem.NextUp -> item.info.name
}.lowercase().filter { it.isLetterOrDigit() }

/** The premiere cards for Home, re-read every 15 minutes so a premiere shows the day it airs. */
@OptIn(ExperimentalCoroutinesApi::class)
internal fun HomeViewModel.nuvioCPremiereCardsFlow(): Flow<List<ContinueWatchingItem.NextUp>> {
    val source = calendarComingUp
    if (!com.nuvio.tv.NuvioCFeatures.PREMIERES_CW_78 || !com.nuvio.tv.NuvioCFeatures.LIBRARY_CALENDAR || source == null) {
        return flowOf(emptyList())
    }
    val ticks = flow { while (true) { emit(System.currentTimeMillis()); delay(NUVIO_C_PREMIERE_TICK_MS) } }
    val filled = HashMap<String, NextUpInfo>() // round 126: looked up once per title
    return layoutPreferenceDataStore.showPremieresInCw
        .distinctUntilChanged()
        .flatMapLatest { enabled ->
            if (!enabled) flowOf(emptyList())
            else combine(source.calendarState(), source.zone(), traktSettingsDataStore.dismissedNextUpKeys, ticks) { state, zone, dismissed, now ->
                nuvioCPremieresFrom(state, now, zone, dismissed)
            }
        }
        .distinctUntilChanged()
        .transformLatest { cards ->
            if (!com.nuvio.tv.NuvioCFeatures.PREMIERE_SYNOPSIS_126) { emit(cards); return@transformLatest }
            fun known() = cards.map { card -> filled[card.info.contentId]?.let { card.copy(info = nuvioCPremiereFilled126(card.info, it)) } ?: card }
            emit(known())
            val missing = cards.filter { it.info.contentId !in filled }
            if (missing.isEmpty()) return@transformLatest
            missing.forEach { card ->
                val found = runCatching { nuvioCPremiereInfo126(card) } // round 127: not in the start-up queue, its rating lookup takes a turn there itself
                    .onFailure { if (it is kotlinx.coroutines.CancellationException) throw it }.getOrNull()
                if (found?.episodeDescription != null) filled[card.info.contentId] = found // nothing found: asked again at the next change
            }
            emit(known())
        }
        .onStart { emit(emptyList()) }
        .distinctUntilChanged()
}

/** The episode's own details from your metadata add-on or TMDB; no synopsis for the episode yet = the show's. */
private suspend fun HomeViewModel.nuvioCPremiereInfo126(card: ContinueWatchingItem.NextUp): NextUpInfo {
    val info = enrichPremiereNextUpItem(card) { meta -> meta.videos.firstOrNull { it.season == card.info.season && it.episode == card.info.episode } }.info
    val show = synchronized(cwMetaCache) { cwMetaCache["series:${card.info.contentId}"] }
    return info.copy(episodeDescription = info.episodeDescription?.takeIf { it.isNotBlank() } ?: show?.description?.takeIf { it.isNotBlank() })
}

/** Pure, unit tested: only words and marks are taken over; date, order and the premiere tag stay the Calendar's. */
internal fun nuvioCPremiereFilled126(card: NextUpInfo, found: NextUpInfo): NextUpInfo = card.copy(
    episodeDescription = found.episodeDescription,
    episodeTitle = card.episodeTitle?.takeIf { it.isNotBlank() } ?: found.episodeTitle,
    poster = card.poster ?: found.poster, backdrop = card.backdrop ?: found.backdrop, logo = card.logo ?: found.logo,
    thumbnail = card.thumbnail ?: found.thumbnail, genres = card.genres.ifEmpty { found.genres },
    releaseInfo = card.releaseInfo ?: found.releaseInfo, imdbRating = card.imdbRating ?: found.imdbRating
)

private fun nuvioCPremieresFrom(state: CalendarState, now: Long, zone: ZoneId, dismissed: Set<String>): List<ContinueWatchingItem.NextUp> {
    val watched = state.watched
    if (!state.loaded || watched == null) return emptyList()
    return nuvioCPremiereCards(state.titles, now, zone, dismissed) { title ->
        title.sources.values.asSequence().flatten()
            .firstOrNull { it.kind == CalendarEntryKind.EPISODE && it.season == 1 && it.episode == 1 }
            ?.let { watched.isWatched(title, it) } == true
    }
}
