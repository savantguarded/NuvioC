@file:OptIn(
    androidx.tv.material3.ExperimentalTvMaterial3Api::class,
    androidx.compose.ui.ExperimentalComposeUiApi::class
)

package com.nuvio.tv.ui.screens.player

import com.nuvio.tv.ui.screens.player.nuvioCChipTarget
import com.nuvio.tv.ui.components.NUVIO_C_FOCUS_ROOM // [fork] focus room
import com.nuvio.tv.ui.components.nuvioCFocusRoom // [fork] focus room
import com.nuvio.tv.ui.components.nuvioCFocusRoomPadding // [fork] focus room
import com.nuvio.tv.ui.util.isRtlLayout
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics

import android.view.KeyEvent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.tv.material3.Border
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Card
import androidx.tv.material3.CardDefaults
import com.nuvio.tv.domain.model.Stream
import com.nuvio.tv.domain.model.Video
import com.nuvio.tv.ui.theme.NuvioPrimitives
import com.nuvio.tv.ui.theme.NuvioTheme
import com.nuvio.tv.ui.components.FocusScrollingText
import com.nuvio.tv.ui.components.LoadingIndicator
import com.nuvio.tv.ui.components.SourceChipStatus
import com.nuvio.tv.ui.screens.detail.EpisodeOptionsOverlay
import com.nuvio.tv.ui.screens.detail.adjacentEpisode
import com.nuvio.tv.ui.screens.detail.formatReleaseDate
import com.nuvio.tv.ui.screens.detail.requestFocusAfterFrames
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Visibility
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import coil3.request.transformations
import androidx.compose.ui.platform.LocalContext
import com.nuvio.tv.ui.util.contentTextDirection
import com.nuvio.tv.ui.util.localizeEpisodeTitle
import kotlinx.coroutines.delay
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.withFrameNanos
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.launch as coroutineLaunch
import androidx.compose.ui.res.stringResource
import com.nuvio.tv.R
import com.nuvio.tv.ui.util.toAbsoluteAlignment

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
internal fun EpisodesSidePanel(
    uiState: PlayerUiState,
    episodesFocusRequester: FocusRequester,
    streamsFocusRequester: FocusRequester,
    onClose: () -> Unit,
    onBackToEpisodes: () -> Unit,
    onReloadEpisodeStreams: () -> Unit,
    onSeasonSelected: (Int) -> Unit,
    onAddonFilterSelected: (String?) -> Unit,
    onEpisodeSelected: (Video) -> Unit,
    onEpisodeManualPlay: (Video) -> Unit,
    onStreamSelected: (Stream) -> Unit,
    modifier: Modifier = Modifier,
    nuvioCQueue: NuvioCEpisodeQueue121? = null // [fork] round 121: a held episode can join the queue
) {
    LaunchedEffect(
        uiState.showEpisodeStreams
    ) {
        try {
            if (!uiState.showEpisodeStreams) {
                episodesFocusRequester.requestFocus()
            }
        } catch (_: Exception) {
            // Focus requester may not be ready yet
        }
    }

    // Right panel only (scrim is handled in PlayerScreen)
    val p70 = nuvioCEpTiles // [fork] round 70: bottom-right card, width from the titles (320-400 dp), content height
    // [fork] round 79 EPISODES_HEADING_79: the official-size Episodes panel gets the shared small capitals heading and no Close button (Back closes), like the other panels
    val h79 = p70 || (nuvioCEpOfficial74 && com.nuvio.tv.NuvioCFeatures.EPISODES_HEADING_79)
    val w70 = if (p70 && com.nuvio.tv.NuvioCFeatures.PANEL_WIDTHS_72) 460.dp /* [fork] round 72 */ else if (p70) rememberNuvioCPanelWidth70(NuvioCPanelKind.WIDE, uiState.episodes.map { it.title }, extra = 132.dp) else 0.dp
    Box(
        modifier = if (p70) modifier.nuvioCPanel70(w70, tall = if (com.nuvio.tv.NuvioCFeatures.EPISODES_CARD_125) NuvioCPanels70.TALL_125 else null)
            else if (nuvioCEpOfficial74) modifier // [fork] round 74: official's panel on the fork's see-through card (90%, 1 dp edge)
                .fillMaxHeight()
                .width(520.dp)
                .clip(RoundedCornerShape(topStart = NuvioTheme.spacing.lg, bottomStart = NuvioTheme.spacing.lg))
                .background(NuvioCPanels69.FILL)
                .border(1.dp, NuvioCPanels69.BORDER, RoundedCornerShape(topStart = NuvioTheme.spacing.lg, bottomStart = NuvioTheme.spacing.lg))
            else if (NuvioCPanels69.active) modifier.nuvioCSidePanel69(NuvioCPanels69.WIDE) else modifier // [fork] round 69: the Modern panel card
            .fillMaxHeight()
            .width(520.dp)
            .clip(RoundedCornerShape(topStart = NuvioTheme.spacing.lg, bottomStart = NuvioTheme.spacing.lg))
            .background(NuvioTheme.colors.BackgroundElevated)
    ) {
        Column(modifier = Modifier.padding(if (p70) 0.dp else NuvioTheme.spacing.xl)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = (if (uiState.showEpisodeStreams) stringResource(R.string.episodes_panel_streams_title) else stringResource(R.string.episodes_panel_title)).let { if (h79) it.uppercase() else it },
                        style = if (h79) com.nuvio.tv.ui.screens.player.nuvioCPanelHeadingStyle() else MaterialTheme.typography.headlineSmall,
                        color = if (h79) NuvioCPanels70.headingStyle.color else NuvioTheme.colors.TextPrimary,
                        modifier = if (h79) Modifier.padding(start = 4.dp, top = if (p70) 0.dp else 2.dp) else Modifier
                    )

                    if (!h79) DialogButton( // [fork] round 70: no Close button (Back closes), as the mockup
                        text = stringResource(R.string.episodes_panel_close),
                        onClick = onClose,
                        isPrimary = false
                    )
                }

                Spacer(modifier = Modifier.height(if (h79) 8.dp else NuvioTheme.spacing.lg))

                if (uiState.showEpisodeStreams) {
                    EpisodeStreamsView(
                        uiState = uiState,
                        onBackToEpisodes = onBackToEpisodes,
                        onReload = onReloadEpisodeStreams,
                        onAddonFilterSelected = onAddonFilterSelected,
                        onStreamSelected = onStreamSelected
                    )
                } else {
                    EpisodesListView(
                        uiState = uiState,
                        episodesFocusRequester = episodesFocusRequester,
                        onSeasonSelected = onSeasonSelected,
                        onEpisodeSelected = onEpisodeSelected,
                        onEpisodeManualPlay = onEpisodeManualPlay,
                        nuvioCQueue = nuvioCQueue
                    )
                }
            }
        }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun EpisodeStreamsView(
    uiState: PlayerUiState,
    onBackToEpisodes: () -> Unit,
    onReload: () -> Unit,
    onAddonFilterSelected: (String?) -> Unit,
    onStreamSelected: (Stream) -> Unit
) {
    val isRtl = isRtlLayout()
    val streamListState = rememberLazyListState()
    var userMovedFromFirstResult by remember { mutableStateOf(false) }
    var firstResultFocusAssigned by remember { mutableStateOf(false) }
    var firstStreamFocusRequestId by remember { mutableStateOf(0) }
    var listHasFocus by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    var focusJob by remember { mutableStateOf<kotlinx.coroutines.Job?>(null) }
    val backButtonFocusRequester = remember { FocusRequester() }

    val orderedAddonNames = remember(uiState.episodeAvailableAddons, uiState.episodeSourceChips) {
        buildList {
            addAll(uiState.episodeAvailableAddons)
            uiState.episodeSourceChips.forEach { if (it.name !in this) add(it.name) }
        }
    }
    val refreshFocusRequester = remember { FocusRequester() }
    val allFocusRequester = remember { FocusRequester() }
    val addonFocusRequesters = remember { mutableMapOf<String, FocusRequester>() }
    val chipFocusRequesters = remember(orderedAddonNames) {
        // Remove stale entries for addons that no longer exist
        addonFocusRequesters.keys.retainAll(orderedAddonNames.toSet())
        buildList {
            add(refreshFocusRequester)
            add(allFocusRequester)
            orderedAddonNames.forEach { addon ->
                add(addonFocusRequesters.getOrPut(addon) { FocusRequester() })
            }
        }
    }

    val streamKeys = remember(uiState.episodeFilteredStreams) {
        val seen = mutableMapOf<String, Int>()
        uiState.episodeFilteredStreams.map { stream ->
            val base = stream.stableKey(0)
            val count = seen.getOrDefault(base, 0)
            seen[base] = count + 1
            stream.stableKey(count)
        }
    }
    val firstStreamKey = streamKeys.firstOrNull()
    val streamFocusRequesters = remember { mutableMapOf<String, FocusRequester>() }
    streamKeys.forEach { key ->
        streamFocusRequesters.getOrPut(key) { FocusRequester() }
    }
    var firstCardHasFocus by remember(firstStreamKey) { mutableStateOf(false) }

    var focusedStreamKey by remember { mutableStateOf<String?>(null) }
    var backButtonHasFocus by remember { mutableStateOf(false) }
    var chipsHasFocus by remember { mutableStateOf(false) }

    LaunchedEffect(streamKeys, focusedStreamKey, userMovedFromFirstResult) {
        if (!userMovedFromFirstResult) return@LaunchedEffect
        val key = focusedStreamKey ?: return@LaunchedEffect
        val newIndex = streamKeys.indexOf(key)
        if (newIndex < 0) return@LaunchedEffect
        val firstVisible = streamListState.firstVisibleItemIndex
        val lastVisible = streamListState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: firstVisible
        if (newIndex < firstVisible || newIndex > lastVisible) {
            streamListState.scrollToItem(newIndex)
        }
        if (backButtonHasFocus || chipsHasFocus) return@LaunchedEffect
        val requester = streamFocusRequesters[key]
        if (requester != null) {
            withFrameNanos { }
            runCatching { requester.requestFocus() }
        }
    }

    LaunchedEffect(uiState.isLoadingEpisodeStreams, firstStreamKey, userMovedFromFirstResult, firstResultFocusAssigned) {
        if (!uiState.isLoadingEpisodeStreams && firstStreamKey != null &&
            !userMovedFromFirstResult && !firstResultFocusAssigned
        ) {
            firstResultFocusAssigned = true
            firstStreamFocusRequestId += 1
        }
    }

    var trackedFirstStreamKey by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(firstStreamKey, uiState.episodeSelectedAddonFilter, listHasFocus) {
        if (uiState.episodeSelectedAddonFilter != null) {
            trackedFirstStreamKey = firstStreamKey
            return@LaunchedEffect
        }
        if (firstStreamKey != null && trackedFirstStreamKey != null &&
            firstStreamKey != trackedFirstStreamKey &&
            listHasFocus && !userMovedFromFirstResult
        ) {
            firstStreamFocusRequestId += 1
        }
        trackedFirstStreamKey = firstStreamKey
    }

    LaunchedEffect(firstStreamFocusRequestId) {
        val requestedKey = firstStreamKey
        if (firstStreamFocusRequestId <= 0 || requestedKey == null) return@LaunchedEffect
        streamListState.scrollToItem(0)
        repeat(30) {
            withFrameNanos { }
            if (firstCardHasFocus) return@LaunchedEffect
            runCatching { streamFocusRequesters.getValue(requestedKey).requestFocus() }
        }
    }

    val chipListState = rememberLazyListState()
    fun requestChipFocus(requested: Int) {
        val index = nuvioCChipTarget(requested, orderedAddonNames) // [fork] single_source_chip_focus
        if (index !in chipFocusRequesters.indices) return
        userMovedFromFirstResult = true
        focusJob?.cancel()
        focusJob = scope.coroutineLaunch {
            withFrameNanos { }
            chipListState.focusChip(index, chipFocusRequesters)
        }
    }

    fun onAddonFilterSelectedGuarded(addon: String?) {
        userMovedFromFirstResult = true
        val targetRequester = if (addon == null) {
            chipFocusRequesters.getOrNull(nuvioCChipTarget(1, orderedAddonNames)) // [fork] single_source_chip_focus
        } else {
            addonFocusRequesters[addon]
        }
        focusJob?.cancel()
        // Focus the chip before the results change: once the focused card is gone,
        // Compose would otherwise park focus on another chip first.
        focusJob = scope.coroutineLaunch(start = CoroutineStart.UNDISPATCHED) {
            chipListState.focusChip(chipFocusRequesters.indexOf(targetRequester), chipFocusRequesters)
        }
        onAddonFilterSelected(addon)
    }

    LaunchedEffect(uiState.episodeSelectedAddonFilter) {
        streamListState.scrollToItem(0)
    }

    // --- Header ---
    Row(
        horizontalArrangement = Arrangement.spacedBy(NuvioTheme.spacing.md),
        verticalAlignment = Alignment.CenterVertically
    ) {
        DialogButton(
            text = stringResource(R.string.episodes_panel_back),
            onClick = onBackToEpisodes,
            isPrimary = false,
            modifier = Modifier
                .focusRequester(backButtonFocusRequester)
                .onFocusChanged { backButtonHasFocus = it.isFocused }
                .onKeyEvent { event ->
                    if (event.nativeKeyEvent.action == KeyEvent.ACTION_DOWN &&
                        event.key == androidx.compose.ui.input.key.Key.DirectionDown
                    ) {
                        val activeIdx = if (uiState.episodeSelectedAddonFilter == null) 1
                            else (orderedAddonNames.indexOf(uiState.episodeSelectedAddonFilter) + 2).coerceAtLeast(1)
                        requestChipFocus(activeIdx)
                        true
                    } else false
                }
        )

        val season = uiState.episodeStreamsSeason
        val episode = uiState.episodeStreamsEpisode
        val title = uiState.episodeStreamsTitle
        Text(
            text = buildString {
                if (season != null && episode != null) append("S$season E$episode")
                if (!title.isNullOrBlank()) {
                    if (isNotEmpty()) append(" · ")
                    append(title)
                }
            },
            style = MaterialTheme.typography.bodyLarge,
            color = NuvioTheme.extendedColors.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }

    Spacer(modifier = Modifier.height(NuvioTheme.spacing.lg))

    // --- Filter chips ---
    AnimatedVisibility(
        visible = uiState.episodeSourceChips.isNotEmpty() || uiState.episodeAvailableAddons.isNotEmpty(),
        enter = fadeIn(animationSpec = tween(200)),
        exit = fadeOut(animationSpec = tween(120))
    ) {
        Box(modifier = Modifier.onFocusChanged { chipsHasFocus = it.hasFocus }) {
            AddonFilterChips(
                        nuvioCPanelLook = NuvioCPanels70.on, // [fork] round 76
                addons = uiState.episodeAvailableAddons,
                sourceChips = uiState.episodeSourceChips,
                selectedAddon = uiState.episodeSelectedAddonFilter,
                isStillFetching = uiState.isLoadingEpisodeStreams ||
                    uiState.episodeSourceChips.any { it.status == SourceChipStatus.LOADING },
                onRefresh = {
                    userMovedFromFirstResult = false
                    firstResultFocusAssigned = false
                    onReload()
                },
                onAddonSelected = { onAddonFilterSelected(it) },
                externalFocusRequesters = chipFocusRequesters,
                externalOrderedNames = orderedAddonNames,
                chipListState = chipListState,
                onUpKey = {
                    try { backButtonFocusRequester.requestFocus() } catch (_: Exception) {}
                },
                debugTag = "EpisodeSidePanel"
            )
        }
    }

    Spacer(modifier = Modifier.height(NuvioTheme.spacing.lg))

    // --- Content ---
    when {
        uiState.isLoadingEpisodeStreams -> {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = NuvioTheme.spacing.xl),
                contentAlignment = Alignment.Center
            ) {
                LoadingIndicator()
            }
        }

        uiState.episodeStreamsError != null -> {
            Text(
                text = uiState.episodeStreamsError,
                style = MaterialTheme.typography.bodyLarge,
                color = Color.White.copy(alpha = 0.85f)
            )
        }

        uiState.episodeFilteredStreams.isEmpty() -> {
            Text(
                text = stringResource(R.string.episodes_panel_no_streams),
                style = MaterialTheme.typography.bodyLarge,
                color = Color.White.copy(alpha = 0.7f)
            )
        }

        else -> {
            val lastKeyRepeatDispatchRef = remember { java.util.concurrent.atomic.AtomicLong(0L) }

            val p70 = nuvioCEpTiles // [fork] round 70: tiles, three and a half rows
            NuvioCPanelScroll70(streamListState, 70.dp) { LazyColumn(
                state = streamListState,
                verticalArrangement = Arrangement.spacedBy(if (p70) NuvioCPanels70.GAP else NuvioTheme.spacing.sm),
                contentPadding = if (p70) PaddingValues(vertical = NuvioCPanels70.LIST_PAD) else nuvioCFocusRoomPadding(horizontal = NUVIO_C_FOCUS_ROOM, bottom = 12.dp, officialTop = NuvioTheme.spacing.xs), // [fork] focus room
                modifier = Modifier
                    .then(if (p70) Modifier.nuvioCListCap70(streamListState, 70.dp) else Modifier.nuvioCFocusRoom(horizontal = NUVIO_C_FOCUS_ROOM, bottom = 12.dp).fillMaxHeight()) // [fork] focus room
                    .onFocusChanged { listHasFocus = it.hasFocus }
                    .onKeyEvent { event ->
                        if (event.nativeKeyEvent.action != KeyEvent.ACTION_DOWN) return@onKeyEvent false

                        if (event.nativeKeyEvent.repeatCount > 0) {
                            val now = android.os.SystemClock.uptimeMillis()
                            if (now - lastKeyRepeatDispatchRef.get() < 112L) return@onKeyEvent true
                            lastKeyRepeatDispatchRef.set(now)
                        }

                        if (event.key == androidx.compose.ui.input.key.Key.DirectionDown) {
                            userMovedFromFirstResult = true
                        }

                        if (orderedAddonNames.isEmpty()) return@onKeyEvent false
                        val allOptions = listOf<String?>(null) + orderedAddonNames
                        val currentIdx = allOptions.indexOf(uiState.episodeSelectedAddonFilter)
                        when (event.key) {
                            androidx.compose.ui.input.key.Key.DirectionLeft -> {
                                if (isRtl) {
                                    if (currentIdx < allOptions.lastIndex) {
                                        onAddonFilterSelectedGuarded(allOptions[currentIdx + 1])
                                        true
                                    } else { true }
                                } else {
                                    if (currentIdx > 0) {
                                        onAddonFilterSelectedGuarded(allOptions[currentIdx - 1])
                                        true
                                    } else {
                                        true
                                    }
                                }
                            }
                            androidx.compose.ui.input.key.Key.DirectionRight -> {
                                if (isRtl) {
                                    if (currentIdx > 0) {
                                        onAddonFilterSelectedGuarded(allOptions[currentIdx - 1])
                                        true
                                    } else {
                                        true
                                    }
                                } else {
                                    if (currentIdx < allOptions.lastIndex) {
                                        onAddonFilterSelectedGuarded(allOptions[currentIdx + 1])
                                        true
                                    } else { true }
                                }
                            }
                            else -> false
                        }
                    }
            ) {
                itemsIndexed(uiState.episodeFilteredStreams, key = { index, _ ->
                    streamKeys[index]
                }) { index, stream ->
                    StreamItem(
                        stream = stream,
                        focusRequester = streamFocusRequesters.getValue(streamKeys[index]),
                        showFileSizeBadges = uiState.showFileSizeBadges,
                        showAddonLogo = uiState.showAddonLogo,
                        badgePlacement = uiState.streamBadgePlacement,
                        onClick = { onStreamSelected(stream) },
                        onFocusChanged = { focused ->
                            if (focused) {
                                focusedStreamKey = streamKeys[index]
                            }
                            if (index == 0) {
                                firstCardHasFocus = focused
                            }
                        },
                        onUpKey = if (index == 0 && chipFocusRequesters.isNotEmpty()) {{
                            val idx = if (uiState.episodeSelectedAddonFilter == null) 1
                                      else orderedAddonNames.indexOf(uiState.episodeSelectedAddonFilter) + 2
                            requestChipFocus(idx)
                        }} else null
                    )
                }
            } }
        }
    }
}

@Composable
private fun EpisodesListView(
    uiState: PlayerUiState,
    episodesFocusRequester: FocusRequester,
    onSeasonSelected: (Int) -> Unit,
    onEpisodeSelected: (Video) -> Unit,
    onEpisodeManualPlay: (Video) -> Unit,
    nuvioCQueue: NuvioCEpisodeQueue121? = null // [fork] round 121
) {
    val seasonTabFocusRequester = remember { FocusRequester() }
    val episodesListState = rememberLazyListState()
    var seasonTabsFocused by remember { mutableStateOf(false) }
    // [fork] round 122 PANEL_TABS_122: Left / Right in the list go to the next season's tab, and the highlight stays there
    val tabs122 = nuvioCEpTiles && com.nuvio.tv.NuvioCFeatures.PANEL_TABS_122
    var tabWanted by remember { mutableStateOf<Int?>(null) }
    LaunchedEffect(tabWanted, uiState.episodesSelectedSeason) {
        if (tabWanted == null || tabWanted != uiState.episodesSelectedSeason) return@LaunchedEffect
        seasonTabFocusRequester.requestFocusAfterFrames(2)
        tabWanted = null
    }
    var detailsEpisode by remember { mutableStateOf<Video?>(null) }
    val isEpisodeWatched: (Video) -> Boolean = { episode ->
        val episodeKey = episode.season?.let { s -> episode.episode?.let { e -> s to e } }
        episodeKey != null && (
            uiState.episodeWatchProgressMap[episodeKey]?.isCompleted() == true ||
                uiState.watchedEpisodeKeys.contains(episodeKey)
            )
    }
    val lastOpenedEpisodeIndex = remember(
        uiState.episodes,
        uiState.episodeStreamsForVideoId
    ) {
        val targetId = uiState.episodeStreamsForVideoId
        if (targetId.isNullOrBlank()) -1
        else uiState.episodes.indexOfFirst { it.id == targetId }
    }
    val currentEpisodeIndex = remember(uiState.episodes, uiState.currentSeason, uiState.currentEpisode) {
        uiState.episodes.indexOfFirst { episode ->
            episode.season == uiState.currentSeason && episode.episode == uiState.currentEpisode
        }
    }

    LaunchedEffect(uiState.showEpisodeStreams, uiState.episodes, currentEpisodeIndex) {
        if (uiState.showEpisodeStreams || uiState.episodes.isEmpty()) return@LaunchedEffect

        val targetIndex = when {
            lastOpenedEpisodeIndex >= 0 -> lastOpenedEpisodeIndex
            currentEpisodeIndex >= 0 -> currentEpisodeIndex
            else -> 0
        }
        runCatching {
            episodesListState.scrollToItem(targetIndex)
            // Focusing a tab loads its season and re-runs this effect, so pulling focus down here would drag the user off the tab row while browsing.
            if (seasonTabsFocused) return@runCatching
            delay(32)
            episodesFocusRequester.requestFocus()
        }
    }

    when {
        uiState.isLoadingEpisodes -> {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = NuvioTheme.spacing.xl),
                contentAlignment = Alignment.Center
            ) {
                LoadingIndicator()
            }
        }

        uiState.episodesError != null -> {
            Text(
                text = uiState.episodesError,
                style = MaterialTheme.typography.bodyLarge,
                color = Color.White.copy(alpha = 0.85f)
            )
        }

        uiState.episodes.isEmpty() -> {
            Text(
                text = stringResource(R.string.episodes_panel_no_episodes),
                style = MaterialTheme.typography.bodyLarge,
                color = Color.White.copy(alpha = 0.7f)
            )
        }

        else -> {
            val sortedSeasons = remember(uiState.episodesAvailableSeasons) {
                val regular = uiState.episodesAvailableSeasons.filter { it > 0 }.sorted()
                val specials = uiState.episodesAvailableSeasons.filter { it == 0 }
                regular + specials
            }

            val p70 = nuvioCEpTiles
            Column(modifier = if (p70) Modifier else Modifier.fillMaxHeight()) {
                if (sortedSeasons.isNotEmpty()) {
                    // hasFocus covers the whole row, so this stays true while moving between tabs and clears only once focus leaves for the list.
                    Box(modifier = Modifier.onFocusChanged { seasonTabsFocused = it.hasFocus }) {
                        EpisodesSeasonTabs(
                            seasons = sortedSeasons,
                            selectedSeason = uiState.episodesSelectedSeason,
                            selectedTabFocusRequester = seasonTabFocusRequester,
                            onSeasonSelected = onSeasonSelected
                        )
                    }

                    Spacer(modifier = Modifier.height(if (p70) 2.dp else NuvioTheme.spacing.md))
                }

                NuvioCPanelScroll70(episodesListState, 84.dp) { LazyColumn(
                    state = episodesListState,
                    verticalArrangement = Arrangement.spacedBy(if (p70) NuvioCPanels70.GAP else NuvioTheme.spacing.md),
                    contentPadding = if (p70) PaddingValues(vertical = NuvioCPanels70.LIST_PAD) else nuvioCFocusRoomPadding(horizontal = NUVIO_C_FOCUS_ROOM, bottom = 12.dp, officialTop = NuvioTheme.spacing.xs), // [fork] focus room
                    modifier = Modifier
                        .then(if (p70) Modifier.nuvioCListCap70(episodesListState, 84.dp) else Modifier.nuvioCFocusRoom(horizontal = NUVIO_C_FOCUS_ROOM, bottom = 12.dp).fillMaxHeight()) // [fork] focus room
                        .focusProperties { up = seasonTabFocusRequester }
                ) {
                    itemsIndexed(uiState.episodes) { index, episode ->
                        val isCurrent = episode.season == uiState.currentSeason &&
                            episode.episode == uiState.currentEpisode
                        val requestInitialFocus = when {
                            lastOpenedEpisodeIndex >= 0 -> index == lastOpenedEpisodeIndex
                            currentEpisodeIndex >= 0 -> isCurrent
                            else -> index == 0
                        }
                        // [fork] round 48 episode_search_hint: auto source select still asking the add-ons for this episode
                        val nuvioCSearching = com.nuvio.tv.NuvioCFeatures.EPISODE_SEARCH_HINT &&
                            uiState.isLoadingEpisodeStreams && !uiState.showEpisodeStreams &&
                            uiState.episodeStreamsForVideoId == episode.id &&
                            uiState.episodeStreamsSeason == episode.season && uiState.episodeStreamsEpisode == episode.episode
                        EpisodeItem(
                            episode = episode,
                            isCurrent = isCurrent,
                            nuvioCSearching = nuvioCSearching,
                            isWatched = isEpisodeWatched(episode),
                            blurUnwatched = uiState.blurUnwatchedEpisodes,
                            focusRequester = episodesFocusRequester,
                            requestInitialFocus = requestInitialFocus,
                            availableSeasons = sortedSeasons,
                            currentSeason = uiState.episodesSelectedSeason,
                            onSeasonNavigate = { s ->
                                if (tabs122) { runCatching { seasonTabFocusRequester.requestFocus() }; tabWanted = s }
                                onSeasonSelected(s)
                            },
                            onPreviousFromFirstSeason = {
                                runCatching { seasonTabFocusRequester.requestFocus() }.isSuccess
                            },
                            onClick = { if (!nuvioCSearching) onEpisodeSelected(episode) }, // [fork] round 48: a second OK doesn't restart the search
                            onLongClick = { detailsEpisode = episode }
                        )
                    }
                } }
            }
        }
    }

    detailsEpisode?.let { episode ->
        EpisodeOptionsOverlay(
            episode = episode,
            isWatched = isEpisodeWatched(episode),
            blurUnwatchedEpisodes = uiState.blurUnwatchedEpisodes,
            style = uiState.episodeOptionsOverlayStyle,
            isPending = false,
            showWatchedActions = false,
            isCurrentlyPlaying = episode.season == uiState.currentSeason &&
                episode.episode == uiState.currentEpisode,
            showPlayManually = episode.season != uiState.currentSeason ||
                episode.episode != uiState.currentEpisode,
            onDismiss = { detailsEpisode = null },
            onNavigateEpisode = { step ->
                adjacentEpisode(uiState.episodes, episode, step)?.let { detailsEpisode = it }
            },
            onPlay = {
                detailsEpisode = null
                onEpisodeSelected(episode)
            },
            onPlayManually = {
                detailsEpisode = null
                onEpisodeManualPlay(episode)
            },
            onToggleWatched = {},
            nuvioCQueueLabel = nuvioCQueue?.takeIf { it.offers(episode) && !(episode.season == uiState.currentSeason && episode.episode == uiState.currentEpisode) }
                ?.let { stringResource(if (it.has(episode)) R.string.nuvio_c_queue_take_out else R.string.nuvio_c_queue_add) }, // [fork] round 121
            nuvioCOnQueue = { nuvioCQueue?.toggle(episode); detailsEpisode = null }
        )
    }
}

// The panel clips descriptions to two lines, so it starts revealing the rest a little sooner than the default.
private const val EpisodeDescriptionScrollDelayMillis = 5000L

// Matches the debounce the details screen uses for the same focus-driven season switch.
private const val SeasonFocusSelectDelayMillis = 150L

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun EpisodesSeasonTabs(
    seasons: List<Int>,
    selectedSeason: Int?,
    selectedTabFocusRequester: FocusRequester,
    onSeasonSelected: (Int) -> Unit
) {
    val seasonTabsListState = rememberLazyListState()
    // Falls back to the first tab for an unknown season, so the focus requester always has a tab to attach to.
    val focusEntryIndex = remember(seasons, selectedSeason) {
        seasons.indexOf(selectedSeason).coerceAtLeast(0)
    }

    LaunchedEffect(selectedSeason, seasons) {
        val targetIndex = seasons.indexOf(selectedSeason)
        if (seasonTabsListState.layoutInfo.visibleItemsInfo.any { it.index == targetIndex }) return@LaunchedEffect
        if (targetIndex >= 0) {
            runCatching { seasonTabsListState.animateScrollToItem(targetIndex) }
        }
    }

    // Debounced so holding the D-pad across the row does not load every season it passes through.
    var pendingSeason by remember { mutableStateOf<Int?>(null) }
    LaunchedEffect(pendingSeason) {
        val target = pendingSeason ?: return@LaunchedEffect
        delay(SeasonFocusSelectDelayMillis)
        onSeasonSelected(target)
        pendingSeason = null
    }

    LazyRow(
        state = seasonTabsListState,
        modifier = Modifier
            .fillMaxWidth()
            .focusRestorer(selectedTabFocusRequester),
        horizontalArrangement = Arrangement.spacedBy(NuvioTheme.spacing.md),
        contentPadding = PaddingValues(horizontal = NuvioTheme.spacing.xs, vertical = NuvioTheme.spacing.xs)
    ) {
        itemsIndexed(seasons, key = { _, season -> season }) { index, season ->
            val isSelected = selectedSeason == season
            val look122 = nuvioCEpTiles && com.nuvio.tv.NuvioCFeatures.PANEL_TABS_122
            var isFocused by remember { mutableStateOf(false) }

            Card(
                onClick = { onSeasonSelected(season) },
                modifier = Modifier
                    .then(if (index == focusEntryIndex) Modifier.focusRequester(selectedTabFocusRequester) else Modifier)
                    .semantics {
                        role = Role.Tab
                        this.selected = isSelected
                    }
                    .onFocusChanged {
                        isFocused = it.isFocused
                        if (it.isFocused && season != selectedSeason) pendingSeason = season
                    }
                    .semantics {
                        role = Role.Tab
                        this.selected = isSelected
                    },
                shape = CardDefaults.shape(shape = RoundedCornerShape(NuvioTheme.spacing.xl)),
                colors = if (nuvioCEpTiles) CardDefaults.colors( // [fork] round 70: panel pills
                    containerColor = if (isSelected) (if (look122) Color.White else Color.White.copy(alpha = 0.24f)) else NuvioCPanels70.TILE,
                    focusedContainerColor = if (look122) NuvioTheme.colors.Secondary else NuvioCPanels70.focusFill // [fork] round 71: accent focus; round 122: the other panels' tabs
                ) else CardDefaults.colors(
                    containerColor = if (isSelected) NuvioPrimitives.neutral100 else NuvioTheme.colors.BackgroundCard,
                    focusedContainerColor = if (isSelected) Color.White else NuvioTheme.colors.Secondary
                ),
                border = if (nuvioCEpTiles) CardDefaults.border(border = Border.None, focusedBorder = if (look122) Border.None else NuvioCPanels70.focusBorder(RoundedCornerShape(NuvioTheme.spacing.xl))) else CardDefaults.border(
                    border = Border(
                        border = BorderStroke(NuvioTheme.spacing.hairline, if (isSelected) Color.Transparent else NuvioTheme.colors.Border),
                        shape = RoundedCornerShape(NuvioTheme.spacing.xl)
                    ),
                    focusedBorder = Border(
                        border = NuvioTheme.focusRing.border(NuvioTheme.spacing.xxs),
                        shape = RoundedCornerShape(NuvioTheme.spacing.xl)
                    )
                ),
                scale = CardDefaults.scale(focusedScale = 1.0f)
            ) {
                Text(
                    text = if (season == 0) stringResource(R.string.episodes_specials) else stringResource(R.string.episodes_season, season),
                    style = MaterialTheme.typography.labelLarge,
                    color = when {
                        look122 -> if (isFocused) NuvioTheme.colors.OnSecondary else if (isSelected) Color.Black else Color.White // [fork] round 122
                        nuvioCEpTiles -> if (isFocused) NuvioCPanels70.ink else Color.White // [fork] round 70
                        isSelected -> Color.Black
                        isFocused -> NuvioTheme.colors.OnSecondary
                        else -> NuvioTheme.extendedColors.textSecondary
                    },
                    modifier = Modifier.padding(vertical = if (nuvioCEpTiles) 6.dp else 10.dp, horizontal = if (nuvioCEpTiles) 13.dp else 20.dp)
                )
            }
        }
    }
}

@Composable
private fun EpisodeItem(
    episode: Video,
    isCurrent: Boolean,
    nuvioCSearching: Boolean = false, // [fork] round 48
    isWatched: Boolean = false,
    blurUnwatched: Boolean = false,
    focusRequester: FocusRequester,
    requestInitialFocus: Boolean,
    availableSeasons: List<Int> = emptyList(),
    currentSeason: Int? = null,
    onSeasonNavigate: (Int) -> Unit = {},
    onPreviousFromFirstSeason: () -> Boolean = { false },
    onClick: () -> Unit,
    onLongClick: () -> Unit = {}
) {
    val shouldBlur = blurUnwatched && !isWatched
    var isFocused by remember { mutableStateOf(false) }
    val p70 = nuvioCEpTiles // [fork] round 70: tile look, 120 x 68 still
    val fg70 = if (p70 && isFocused) NuvioCPanels70.ink else null
    val isRtl = isRtlLayout()
    val context = LocalContext.current
    val episodeTitle = episode.title.localizeEpisodeTitle(context).ifBlank { context.getString(R.string.episodes_episode) }
    val formattedDate = remember(episode.released) {
        episode.released?.let { formatReleaseDate(it, short = com.nuvio.tv.NuvioCFeatures.EPISODE_LINE_126) }?.takeIf { it.isNotBlank() }
    }
    val episodeCode = remember(episode.season, episode.episode) {
        val s = episode.season
        val e = episode.episode
        if (s != null && e != null) {
            context.getString(R.string.season_episode_format, s, e)
        } else {
            null
        }
    }

    Card(
        onClick = onClick,
        onLongClick = onLongClick,
        modifier = Modifier.padding(horizontal = if (nuvioCEpTiles && NuvioCPanels70.accent) NuvioCPanels70.ROOM else 0.dp) // [fork] round 71: room for the ring
            .fillMaxWidth()
            .then(if (requestInitialFocus) Modifier.focusRequester(focusRequester) else Modifier)
            .onFocusChanged { isFocused = it.isFocused }
            .onPreviewKeyEvent { keyEvent ->
                if (keyEvent.nativeKeyEvent.action == KeyEvent.ACTION_DOWN) {
                    // In RTL, DPAD_LEFT visually moves toward later items and
                    // DPAD_RIGHT toward earlier items (mirrors the season tabs row).
                    val isPreviousKey = if (isRtl) {
                        keyEvent.nativeKeyEvent.keyCode == KeyEvent.KEYCODE_DPAD_RIGHT
                    } else {
                        keyEvent.nativeKeyEvent.keyCode == KeyEvent.KEYCODE_DPAD_LEFT
                    }
                    val isNextKey = if (isRtl) {
                        keyEvent.nativeKeyEvent.keyCode == KeyEvent.KEYCODE_DPAD_LEFT
                    } else {
                        keyEvent.nativeKeyEvent.keyCode == KeyEvent.KEYCODE_DPAD_RIGHT
                    }

                    if (isPreviousKey) {
                        // Navigate to previous season
                        if (currentSeason != null && availableSeasons.isNotEmpty()) {
                            val currentIndex = availableSeasons.indexOf(currentSeason)
                            if (currentIndex > 0) {
                                val previousSeason = availableSeasons[currentIndex - 1]
                                onSeasonNavigate(previousSeason)
                                return@onPreviewKeyEvent true
                            }
                            if (onPreviousFromFirstSeason()) return@onPreviewKeyEvent true
                        }
                    } else if (isNextKey) {
                        // Navigate to next season
                        if (currentSeason != null && availableSeasons.isNotEmpty()) {
                            val currentIndex = availableSeasons.indexOf(currentSeason)
                            if (currentIndex < availableSeasons.size - 1) {
                                val nextSeason = availableSeasons[currentIndex + 1]
                                onSeasonNavigate(nextSeason)
                                return@onPreviewKeyEvent true
                            }
                        }
                        if (nuvioCEpTiles && com.nuvio.tv.NuvioCFeatures.PANEL_TABS_122) return@onPreviewKeyEvent true // [fork] round 122: nothing past the last season
                    }
                }
                false
            },
        colors = if (p70) CardDefaults.colors(containerColor = NuvioCPanels70.TILE, focusedContainerColor = NuvioCPanels70.focusFill)
        else if (nuvioCEpOfficial74) CardDefaults.colors(containerColor = NuvioCPanels70.TILE, focusedContainerColor = Color.White.copy(alpha = 0.16f)) // [fork] round 74: our dark rows
        else CardDefaults.colors(
            containerColor = NuvioTheme.colors.BackgroundCard,
            focusedContainerColor = NuvioTheme.colors.FocusBackground
        ),
        border = if (p70) CardDefaults.border(border = Border.None, focusedBorder = NuvioCPanels70.focusBorder()) else CardDefaults.border(
            focusedBorder = Border(
                border = NuvioTheme.focusRing.border(NuvioTheme.spacing.xxs),
                shape = RoundedCornerShape(NuvioTheme.radii.xl)
            )
        ),
        scale = CardDefaults.scale(focusedScale = if (p70) NuvioCPanels70.GROW else 1.01f),
        shape = CardDefaults.shape(shape = if (p70) NuvioCPanels70.TILE_SHAPE else RoundedCornerShape(NuvioTheme.radii.xl))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(if (p70) 8.dp else 10.dp),
            horizontalArrangement = Arrangement.spacedBy(if (p70) 12.dp else 14.dp),
            verticalAlignment = if (p70) Alignment.CenterVertically else Alignment.Top
        ) {
            // Thumbnail with episode badge
            val stillDensity = androidx.compose.ui.platform.LocalDensity.current
            val context = LocalContext.current
            val thumbnailRequest = remember(context, episode.thumbnail, shouldBlur, p70, stillDensity) {
                ImageRequest.Builder(context)
                    .data(episode.thumbnail)
                    .apply { if (p70) with(stillDensity) { size(120.dp.roundToPx(), 68.dp.roundToPx()) } } // [fork] round 70: decoded at its size
                    .crossfade(true)
                    .apply {
                        if (shouldBlur) {
                            transformations(com.nuvio.tv.ui.util.BlurTransformation())
                        }
                    }
                    .build()
            }
            Box(
                modifier = Modifier
                    .width(if (p70) 120.dp else 130.dp)
                    .height(if (p70) 68.dp else 90.dp)
                    .clip(RoundedCornerShape(if (p70) 8.dp else NuvioTheme.radii.md))
                    .background(NuvioTheme.colors.SurfaceVariant)
            ) {
                AsyncImage(
                    model = thumbnailRequest,
                    contentDescription = episodeTitle,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )

                if (episodeCode != null) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(NuvioTheme.spacing.sm)
                            .clip(RoundedCornerShape(6.dp))
                            .background(Color.Black.copy(alpha = 0.75f))
                            .padding(horizontal = NuvioTheme.spacing.sm, vertical = NuvioTheme.spacing.xs)
                    ) {
                        Text(
                            text = episodeCode,
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White
                        )
                    }
                }

                if (isCurrent) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(6.dp)
                            .size(22.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .background(Color.Black.copy(alpha = 0.7f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Visibility,
                            contentDescription = stringResource(R.string.cd_current),
                            tint = if (com.nuvio.tv.NuvioCFeatures.OSD_ACCENT_TABS_76 && NuvioCPanels70.on) NuvioTheme.colors.Secondary else NuvioTheme.colors.Primary, // [fork] round 76: accent marks
                            modifier = Modifier.size(14.dp)
                        )
                    }
                } else if (isWatched) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(6.dp)
                            .size(22.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .background(Color.Black.copy(alpha = 0.7f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = null,
                            tint = if (com.nuvio.tv.NuvioCFeatures.OSD_ACCENT_TABS_76 && NuvioCPanels70.on) NuvioTheme.colors.Secondary else NuvioTheme.colors.Primary, // [fork] round 76: accent marks
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
                if (nuvioCSearching) NuvioCEpisodeSearching() // [fork] round 48: inside the thumbnail, nothing shifts
            }

            // Episode info
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(NuvioTheme.spacing.xs)
            ) {
                val nuvioCTitleScroll = com.nuvio.tv.NuvioCFeatures.EPISODE_TITLE_MARQUEE && isFocused // [fork] round 48
                Text(
                    text = episodeTitle,
                    style = if (p70) MaterialTheme.typography.titleMedium.copy(fontSize = NuvioCPanels70.TITLE_SP, fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold, textDirection = episodeTitle.contentTextDirection()) else MaterialTheme.typography.titleMedium.copy(textDirection = episodeTitle.contentTextDirection()),
                    color = fg70 ?: NuvioTheme.colors.TextPrimary,
                    maxLines = 1,
                    overflow = if (nuvioCTitleScroll) TextOverflow.Clip else TextOverflow.Ellipsis,
                    modifier = Modifier.align(episodeTitle.contentTextDirection().toAbsoluteAlignment()).then(if (nuvioCTitleScroll) Modifier.basicMarquee(
                        iterations = Int.MAX_VALUE,
                        initialDelayMillis = 1_200,
                        repeatDelayMillis = 1_200
                    ) else Modifier)
                )

                // [fork] round 31 player_episode_ratings: the episode's IMDb rating joins the date line (same height)
                val nuvioCRating = NuvioCEpisodeRatingsHolder.map.takeIf { com.nuvio.tv.NuvioCFeatures.PLAYER_EPISODE_RATINGS }?.let { map ->
                    val s = episode.season; val e = episode.episode
                    if (s != null && e != null) map[s to e]?.takeIf { it > 0.0 }?.let { String.format(java.util.Locale.US, "%.1f", it) } else null
                }
                // [fork] round 125 EPISODE_LENGTH_125: how long it is, after the date
                val nuvioCDateLine = if (com.nuvio.tv.NuvioCFeatures.EPISODE_LENGTH_125) com.nuvio.tv.core.nuvioc.NuvioCRound125Rules.dateLine(formattedDate, episode.runtime) else formattedDate
                if (com.nuvio.tv.NuvioCFeatures.EPISODE_LINE_126) NuvioCEpisodeLine126(formattedDate, com.nuvio.tv.core.nuvioc.NuvioCRound125Rules.length(episode.runtime), nuvioCRating, fg70, p70) // [fork] round 126
                else if (nuvioCDateLine != null || nuvioCRating != null) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (nuvioCDateLine != null) {
                            Text(
                                text = nuvioCDateLine,
                                style = if (p70) MaterialTheme.typography.bodySmall.copy(fontSize = NuvioCPanels70.DETAIL_SP) else MaterialTheme.typography.bodySmall,
                                color = fg70?.copy(alpha = 0.6f) ?: NuvioTheme.extendedColors.textTertiary
                            )
                        }
                        if (nuvioCRating != null) {
                            if (nuvioCDateLine != null) {
                                Text(" · ", style = MaterialTheme.typography.bodySmall, color = NuvioTheme.extendedColors.textTertiary)
                            }
                            if (com.nuvio.tv.NuvioCFeatures.IMDB_LOGO_EVERYWHERE) {
                                com.nuvio.tv.ui.components.NuvioCImdbRating(nuvioCRating, iconSize = 20.dp, textStyle = MaterialTheme.typography.bodySmall) // [fork] round 32
                            } else {
                            Text(
                                text = "IMDb",
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.Bold),
                                color = Color(0xFFF5C518)
                            )
                            Text(
                                text = " $nuvioCRating",
                                style = MaterialTheme.typography.bodySmall,
                                color = NuvioTheme.extendedColors.textSecondary
                            )
                            }
                        }
                    }
                }

                episode.overview?.takeIf { it.isNotBlank() }?.let {
                    FocusScrollingText(
                        text = it,
                        focused = isFocused,
                        style = MaterialTheme.typography.bodySmall.copy(
                            textDirection = it.contentTextDirection()
                        ).let { st -> if (p70) st.copy(fontSize = NuvioCPanels70.DETAIL_SP, lineHeight = 13.sp) else st },
                        maxLines = 2,
                        color = fg70?.copy(alpha = 0.7f) ?: NuvioTheme.extendedColors.textSecondary,
                        startDelayMillis = EpisodeDescriptionScrollDelayMillis
                    )
                }
            }
        }
    }
}

// [fork] round 31 player_episode_ratings: IMDb episode ratings for the Episodes panel, filled by PlayerScreen
// (NuvioCPlayerInfoViewModel) while the panel is open.
internal object NuvioCEpisodeRatingsHolder {
    var map by androidx.compose.runtime.mutableStateOf<Map<Pair<Int, Int>, Double>>(emptyMap())
}

// [fork] round 74 EPISODES_PANEL_OFFICIAL_74: Modern style shows official's Episodes panel content on the fork's card; the
// round 70 tile look only when the switch is off.
private val nuvioCEpOfficial74: Boolean get() = com.nuvio.tv.NuvioCFeatures.EPISODES_PANEL_OFFICIAL_74 && !com.nuvio.tv.NuvioCFeatures.EPISODES_CARD_125 && NuvioCPanels70.on
private val nuvioCEpTiles: Boolean get() = NuvioCPanels70.on && (com.nuvio.tv.NuvioCFeatures.EPISODES_CARD_125 || !com.nuvio.tv.NuvioCFeatures.EPISODES_PANEL_OFFICIAL_74)
