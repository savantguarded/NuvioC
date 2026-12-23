package com.nuvio.tv.ui.screens.home

// [fork] Nuvio C round 106: three ways Home does less work on a 2 GB TV (ideas from ysosrs123's Arc, written for our pipeline).
//  - WATCHED_OFF_MAIN_106: the watched marks for every poster are merged off the main thread; the page is only told when a
//    mark really changed.
//  - HOME_BATCH_106: rows loaded quietly further down (NuvioCHomeCatalogSweep) are shown together, one rebuild a second at
//    most. A row you are looking at, or any first load, keeps its quick turn (see HomeViewModel.scheduleUpdateCatalogRows).
//  - HOME_HOLD_PLAYER_106: an add-on list that changes during playback reloads the rows once the player closes.

import com.nuvio.tv.core.player.PlayerSessionTracker
import com.nuvio.tv.domain.model.Addon
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withContext

internal const val NUVIO_C_SWEEP_BATCH_MS_106 = 1_000L

/** [status] in place of [replaced] keys in [current]; null when nothing changes. Pure, for tests. */
internal fun nuvioCMergeWatched106(current: Map<String, Boolean>, replaced: Set<String>, status: Map<String, Boolean>): Map<String, Boolean>? {
    val merged = current.filterKeys { it !in replaced } + status
    return if (merged == current) null else merged
}

internal suspend fun HomeViewModel.nuvioCApplyWatched106(replaced: Set<String>, status: Map<String, Boolean>) {
    val base = _uiState.value.movieWatchedStatus
    val prepared = withContext(Dispatchers.Default) { nuvioCMergeWatched106(base, replaced, status) }
    _uiState.update { state ->
        // someone else changed the marks meanwhile: merge again on what is there now
        val merged = if (state.movieWatchedStatus === base) prepared else nuvioCMergeWatched106(state.movieWatchedStatus, replaced, status)
        if (merged == null) state else state.copy(movieWatchedStatus = merged)
    }
}

/** The newest list, and only while no film is open. */
internal fun Flow<List<Addon>>.nuvioCHoldWhilePlaying106(): Flow<List<Addon>> =
    combine(this, PlayerSessionTracker.isSessionOpen) { addons, playing -> addons.takeUnless { playing } }
        .filterNotNull()
        .distinctUntilChanged { old, new -> old === new }
