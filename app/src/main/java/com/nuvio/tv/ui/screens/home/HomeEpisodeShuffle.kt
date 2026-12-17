package com.nuvio.tv.ui.screens.home

import androidx.lifecycle.viewModelScope
import com.nuvio.tv.data.local.EpisodeShuffleProfile
import com.nuvio.tv.domain.model.ContinueWatchingSortMode
import com.nuvio.tv.domain.model.EpisodeShuffle
import com.nuvio.tv.domain.model.ShuffleSurface
import com.nuvio.tv.domain.model.Video
import com.nuvio.tv.domain.model.WatchProgress
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

internal data class HomeShuffleRefresh(val visit: Long = System.nanoTime(), val metadata: Int = 0)

@OptIn(ExperimentalCoroutinesApi::class)
internal fun HomeViewModel.createShuffleHomeState(): StateFlow<HomeUiState> {
    // During a profile switch the store can still emit the previous profile's settings. They map to an
    // empty profile of the active one, so they are never paired with the new profile's seeds or watched map.
    val activeShuffleProfile = combine(
        profileManager.activeProfileId,
        episodeShuffleStore.profiles
    ) { activeProfileId, profile ->
        if (profile.profileId == activeProfileId) profile else EpisodeShuffleProfile(activeProfileId)
    }.distinctUntilChanged()
    val shuffleEnabled = activeShuffleProfile
        .map { it.available && it.shows.values.any { show -> show.enabled } }
        .distinctUntilChanged()
    val finished = shuffleEnabled
        .flatMapLatest { enabled ->
            if (!enabled) flowOf(emptyList()) else finishedShuffleSeeds(activeShuffleProfile)
        }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    viewModelScope.launch {
        finished.collectLatest { seeds -> seeds.forEach { resolveCwMeta(it) } }
    }
    val profileAndWatched = activeShuffleProfile
        .flatMapLatest { profile ->
        if (!profile.available || profile.shows.values.none { show -> show.enabled }) {
            nuvioCLastPlayed.value = emptyMap() // [fork] round 87
            flowOf(profile to emptyMap())
        } else {
            combine(watchProgressRepository.watchedItems, watchProgressRepository.allProgress) { watched, progress ->
                val keys = watched.mapNotNull { item ->
                    item.season?.let { season -> item.episode?.let { item.contentId to (season to it) } }
                } + progress.filter { it.isCompleted() }.mapNotNull { item ->
                    item.season?.let { season -> item.episode?.let { item.contentId to (season to it) } }
                }
                // [fork] round 87 SHUFFLE_KEEP_PICK: when each show was last played, so a kept pick ends once played
                if (com.nuvio.tv.NuvioCFeatures.SHUFFLE_KEEP_PICK) nuvioCLastPlayed.value =
                    progress.groupBy { it.contentId }.mapValues { (_, items) -> items.maxOf { it.lastWatched } }
                keys.groupBy({ it.first }, { it.second }).mapValues { it.value.toSet() }
            }
                .flowOn(shuffleComputeDispatcher)
                .distinctUntilChanged()
                .map { watched -> profile to watched }
        }
    }
    return combine(
        _uiState,
        profileAndWatched,
        shuffleHomeRefresh,
        finished
    ) { state, (profile, watched), refresh, seeds ->
        val cards = seeds.mapNotNull { seed -> cachedCwMeta(seed.contentType, seed.contentId)?.let(seed::toShuffleCard) }
        val keep = if (!com.nuvio.tv.NuvioCFeatures.SHUFFLE_KEEP_PICK) null else NuvioCHomeShuffleKeep(nuvioCLastPlayed.value) { id, videoId ->
            com.nuvio.tv.domain.model.NuvioCShuffleKeep.remember(profile.profileId, id, videoId)
            viewModelScope.launch { runCatching { episodeShuffleStore.savePick(id, videoId, profile.profileId) } }
        }
        applyHomeShuffle(state, profile, watched, episodeShuffle, refresh.visit, continueWatchingSortMode, cards, keep) { id, type ->
            cachedCwMeta(type, id)?.videos?.map { video ->
                Video(video.id, video.title.orEmpty(), video.released, video.thumbnail,
                    season = video.season, episode = video.episode, overview = video.overview, available = video.available)
            }
        }
    }.let { shuffled -> // [fork] round 78 PREMIERES_CW_78: premiere cards from our Calendar
        if (!com.nuvio.tv.NuvioCFeatures.PREMIERES_CW_78) shuffled
        else combine(shuffled, nuvioCPremiereCardsFlow()) { state, premieres -> nuvioCApplyPremieres(state, premieres, continueWatchingSortMode) }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, HomeUiState())
}

private fun HomeViewModel.finishedShuffleSeeds(profiles: Flow<EpisodeShuffleProfile>) = combine(
    watchProgressRepository.observeNextUpSeeds(),
    traktSettingsDataStore.continueWatchingDaysCap,
    traktSettingsDataStore.dismissedNextUpKeys,
    profiles
) { seeds, daysCap, dismissed, profile ->
    val cutoff = watchProgressRepository.activeProviderContinueWatchingCutoffEpochMs(daysCap, System.currentTimeMillis())
    seeds.filter { seed ->
        profile.settings(seed.contentId, seed.contentType).enabled &&
            (seed.season ?: 0) > 0 && seed.episode != null &&
            (cutoff == null || seed.lastWatched >= cutoff) &&
            nextUpDismissKey(seed.contentId, seed.season, seed.episode) !in dismissed &&
            !watchProgressRepository.isDroppedShow(seed.contentId) &&
            shouldUseAsCompletedSeed(seed)
    }.sortedByDescending { it.lastWatched }.distinctBy { it.contentId }
}.distinctUntilChanged()

private fun HomeViewModel.cachedCwMeta(type: String, id: String) =
    cwMetaCache["$type:$id"] ?: cwMetaCache["series:$id"] ?: cwMetaCache["tv:$id"]

private fun WatchProgress.toShuffleCard(meta: CwMetaSummary) = ContinueWatchingItem.NextUp(NextUpInfo(
    contentId = contentId, contentType = contentType, name = name.ifBlank { meta.name },
    poster = poster ?: meta.poster, backdrop = backdrop ?: meta.backdropUrl, logo = logo ?: meta.logo,
    videoId = videoId, season = season ?: 1, episode = episode ?: 1, episodeTitle = null, thumbnail = null,
    lastWatched = lastWatched, sortTimestamp = lastWatched, seedSeason = season, seedEpisode = episode
))

internal fun applyHomeShuffle(
    state: HomeUiState,
    profile: EpisodeShuffleProfile,
    watched: Map<String, Set<Pair<Int, Int>>>,
    shuffle: EpisodeShuffle,
    visit: Long,
    sortMode: ContinueWatchingSortMode,
    finished: List<ContinueWatchingItem.NextUp> = emptyList(),
    keep: NuvioCHomeShuffleKeep? = null, // [fork] round 87 SHUFFLE_KEEP_PICK (null = official: new pick per visit)
    videos: (String, String) -> List<Video>?
): HomeUiState {
    if (!profile.available || profile.shows.values.none { it.enabled }) return state
    val native = state.continueWatchingItems + state.upcomingItems
    val items = native + finished.filter { card ->
        profile.settings(card.info.contentId, card.info.contentType).enabled &&
            native.none { it.contentId() == card.info.contentId }
    }
    val resumable = items.filterIsInstance<ContinueWatchingItem.InProgress>()
        .filter { profile.settings(it.progress.contentId, it.progress.contentType).enabled }
        .groupBy { it.progress.contentId }
        .mapValues { (_, episodes) -> episodes.maxBy { it.progress.lastWatched } }
    val projected = items.mapNotNull { item ->
        when (item) {
            is ContinueWatchingItem.InProgress -> {
                val latest = resumable[item.progress.contentId]
                if (latest != null && latest != item) null else item.copy(shufflePlayback = latest != null)
            }
            is ContinueWatchingItem.NextUp -> {
                val info = item.info
                if (info.contentId in resumable) return@mapNotNull null
                val settings = profile.settings(info.contentId, info.contentType)
                if (!settings.enabled) item else {
                    val catalogue = videos(info.contentId, info.contentType) ?: return@mapNotNull null
                    val kept = keep?.let { k -> // [fork] round 87 SHUFFLE_KEEP_PICK: the show's kept episode, if it still counts
                        com.nuvio.tv.domain.model.NuvioCShuffleKeep.keptVideo(
                            com.nuvio.tv.domain.model.NuvioCShuffleKeep.current(profile.profileId, info.contentId, profile.picks[info.contentId]),
                            catalogue, settings.includeWatched, watched[info.contentId].orEmpty(), k.lastPlayed[info.contentId]
                        )
                    }
                    if (keep != null && kept == null) shuffle.clearSelection(profile.profileId, info.contentId, ShuffleSurface.HOME)
                    val selected = kept ?: shuffle.select(
                        profile.profileId, info.contentId, catalogue, settings.includeWatched,
                        watched[info.contentId].orEmpty(), surface = ShuffleSurface.HOME, visit = visit
                    )?.also { picked -> keep?.onPicked?.invoke(info.contentId, picked.id) } ?: return@mapNotNull null
                    item.copy(shufflePlayback = true, info = info.copy(
                        videoId = selected.id, season = selected.season!!, episode = selected.episode!!,
                        episodeTitle = selected.title, episodeDescription = selected.overview,
                        thumbnail = selected.thumbnail, released = selected.released,
                        hasAired = true, airDateLabel = null, releaseTimestamp = null,
                        isReleaseAlert = false, isNewSeasonRelease = false
                    ))
                }
            }
        }
    }
    val unique = projected.distinctBy { it.shuffleFocusKey ?: continueWatchingItemKey(it) }
    val (current, upcoming) = splitUpcomingItems(unique, sortMode)
    return state.copy(continueWatchingItems = current, upcomingItems = upcoming)
}

/** [fork] round 87 SHUFFLE_KEEP_PICK: when each show was last played, and where a new pick is saved. */
internal class NuvioCHomeShuffleKeep(
    val lastPlayed: Map<String, Long>,
    val onPicked: (contentId: String, videoId: String) -> Unit
)
