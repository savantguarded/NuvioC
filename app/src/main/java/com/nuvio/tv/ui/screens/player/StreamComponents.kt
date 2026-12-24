@file:OptIn(
    androidx.tv.material3.ExperimentalTvMaterial3Api::class,
    androidx.compose.ui.ExperimentalComposeUiApi::class
)

package com.nuvio.tv.ui.screens.player

import com.nuvio.tv.ui.util.isRtlLayout
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material.icons.filled.Check
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.Key
import androidx.tv.material3.Border
import androidx.tv.material3.Card
import androidx.tv.material3.CardDefaults
import androidx.tv.material3.ExperimentalTvMaterial3Api
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import com.nuvio.tv.core.streams.StreamBadgePlacement
import com.nuvio.tv.domain.model.Stream
import com.nuvio.tv.ui.components.SourceChipItem
import com.nuvio.tv.ui.components.SourceChipStatus
import com.nuvio.tv.ui.components.SourceStatusFilterChip
import com.nuvio.tv.ui.components.StreamBadgeChips
import com.nuvio.tv.ui.theme.NuvioTheme
import com.nuvio.tv.ui.util.contentTextDirection
import com.nuvio.tv.ui.util.toAbsoluteAlignment
import androidx.compose.ui.res.stringResource
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.withFrameNanos
import kotlinx.coroutines.launch as coroutineLaunch
import com.nuvio.tv.ui.components.RefreshFilterChip
import com.nuvio.tv.R

@Composable
internal fun StreamItem(
    stream: Stream,
    focusRequester: FocusRequester? = null,
    requestInitialFocus: Boolean = true,
    isCurrentStream: Boolean = false,
    showFileSizeBadges: Boolean = true,
    showAddonLogo: Boolean = true,
    badgePlacement: StreamBadgePlacement = StreamBadgePlacement.BOTTOM,
    onClick: () -> Unit,
    onFocusChanged: ((Boolean) -> Unit)? = null,
    onUpKey: (() -> Unit)? = null,
    nuvioCMark77: String? = null // [fork] round 77 STREAM_LAST_USED_77
) {
    if (NuvioCPanels70.on && !com.nuvio.tv.NuvioCFeatures.SOURCES_OFFICIAL_CARD) { // [fork] round 70: the panel tile look; same focus modifiers (round 71: official card again)
        StreamItemTile70(stream, focusRequester, requestInitialFocus, isCurrentStream, showFileSizeBadges, showAddonLogo, onClick, onFocusChanged, onUpKey)
        return
    }
    val context = LocalContext.current
    val density = LocalDensity.current
    val unknownStreamLabel = stringResource(R.string.stream_unknown)
    val streamName = remember(stream, unknownStreamLabel) { stream.getDisplayNameOrNull() ?: unknownStreamLabel }
    val streamDescription = remember(stream) { stream.getDisplayDescription() }
    val hasBadges = stream.badges.isNotEmpty() || (showFileSizeBadges && stream.behaviorHints?.videoSize != null)
    // Pre-upscale: decode at 2× target pixels so the hardware compositor
    // has enough pixel data for smooth edges inside Card RenderNodes.
    val logoDecodeSize = remember(density) {
        with(density) { NuvioTheme.spacing.xxl.roundToPx() } * 2
    }
    val addonLogoModel = remember(context, stream.addonLogo, logoDecodeSize) {
        stream.addonLogo?.let { logo ->
            ImageRequest.Builder(context)
                .data(logo)
                .size(width = logoDecodeSize, height = logoDecodeSize)
                .memoryCacheKey("${logo}_${logoDecodeSize}x${logoDecodeSize}")
                .crossfade(true)
                .build()
        }
    }

    val nuvioCInPanel = NuvioCPanels70.on // [fork] round 71: official card inside the panel frame
    Card(
        onClick = onClick,
        modifier = Modifier
            .padding(horizontal = if (nuvioCInPanel) NuvioCPanels70.ROOM + 2.dp else 0.dp) // room for the 1.04 grow and the ring
            .fillMaxWidth()
            .then(if (focusRequester != null && requestInitialFocus) Modifier.focusRequester(focusRequester) else Modifier)
            .onFocusChanged {
                onFocusChanged?.invoke(it.isFocused)
            }
            .then(if (onUpKey != null) Modifier.onKeyEvent { event ->
                if (event.nativeKeyEvent.action == android.view.KeyEvent.ACTION_DOWN &&
                    event.key == Key.DirectionUp) {
                    onUpKey(); true
                } else false
            } else Modifier),
        colors = CardDefaults.colors(
            containerColor = if (nuvioCInPanel) NuvioCPanels70.TILE else NuvioTheme.colors.BackgroundElevated,
            focusedContainerColor = if (nuvioCInPanel) NuvioCPanels70.focusFill else NuvioTheme.colors.BackgroundElevated
        ),
        shape = CardDefaults.shape(shape = RoundedCornerShape(NuvioTheme.radii.md)),
        border = CardDefaults.border(
            border = Border(
                border = BorderStroke(
                    NuvioTheme.spacing.hairline,
                    if (isCurrentStream) NuvioTheme.colors.Primary.copy(alpha = 0.65f) else Color.Transparent
                ),
                shape = RoundedCornerShape(NuvioTheme.radii.md)
            ),
            focusedBorder = Border(
                border = NuvioTheme.focusRing.border(NuvioTheme.spacing.xxs),
                shape = RoundedCornerShape(NuvioTheme.radii.md)
            )
        ),
        scale = CardDefaults.scale(focusedScale = 1.04f)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(NuvioTheme.spacing.lg),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(NuvioTheme.spacing.lg)
        ) {
            val nuvioCTab80 = if (com.nuvio.tv.NuvioCFeatures.STREAM_MARK_TAB_80) nuvioCMark77?.takeIf { !isCurrentStream } else null // [fork] round 80: mark as a bottom-right tab
            val nuvioCCorner116 = com.nuvio.tv.NuvioCFeatures.PLAYING_CORNER_116 && isCurrentStream // [fork] round 116: Playing sits where Last played does
            androidx.compose.foundation.layout.Box(modifier = Modifier.weight(1f)) { // [fork] round 80
            Column(
                modifier = Modifier.fillMaxWidth().padding(end = if (nuvioCTab80 != null) 132.dp else if (nuvioCCorner116) 92.dp else 0.dp),
                verticalArrangement = Arrangement.spacedBy(NuvioTheme.spacing.xs)
            ) {
                if (hasBadges && badgePlacement == StreamBadgePlacement.TOP) {
                    StreamBadgeChips(
                        badges = stream.badges,
                        fileSizeBytes = stream.behaviorHints?.videoSize,
                        showFileSizeBadge = showFileSizeBadges
                    )
                    Spacer(modifier = Modifier.height(NuvioTheme.spacing.xxs))
                }

                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Row(
                        modifier = Modifier.align(streamName.contentTextDirection().toAbsoluteAlignment()),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(NuvioTheme.spacing.sm)
                    ) {
                        Text(
                            text = streamName,
                            style = MaterialTheme.typography.titleMedium.copy(
                                textDirection = streamName.contentTextDirection()
                            ),
                            color = NuvioTheme.colors.TextPrimary
                        )

                        if (isCurrentStream && !nuvioCCorner116) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(NuvioTheme.colors.Primary.copy(alpha = 0.2f))
                                    .padding(horizontal = NuvioTheme.spacing.sm, vertical = NuvioTheme.spacing.xs)
                            ) {
                                Text(
                                    text = stringResource(R.string.sources_playing),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = NuvioTheme.colors.Primary
                                )
                            }
                        }
                        if (nuvioCMark77 != null && nuvioCTab80 == null && !isCurrentStream) { // [fork] round 77: Last played / Same release
                            Text(
                                text = nuvioCMark77,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.Bold),
                                color = NuvioTheme.focusRing.solidColor,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }

                streamDescription?.let { description ->
                    if (description != streamName) {
                        Text(
                            text = description,
                            modifier = Modifier.align(description.contentTextDirection().toAbsoluteAlignment()),
                            style = MaterialTheme.typography.bodySmall.copy(
                                textDirection = description.contentTextDirection()
                            ),
                            color = NuvioTheme.extendedColors.textSecondary
                        )
                    }
                }

                if (hasBadges && badgePlacement == StreamBadgePlacement.BOTTOM) {
                    StreamBadgeChips(
                        badges = stream.badges,
                        fileSizeBytes = stream.behaviorHints?.videoSize,
                        showFileSizeBadge = showFileSizeBadges,
                        modifier = Modifier.padding(top = NuvioTheme.spacing.xxs)
                    )
                }
            }
            if (nuvioCTab80 != null) com.nuvio.tv.ui.components.NuvioCStreamMarkTab80(nuvioCTab80, Modifier.align(Alignment.BottomEnd)) // [fork] round 80
            if (nuvioCCorner116) com.nuvio.tv.ui.components.NuvioCPlayingMark116(stringResource(R.string.sources_playing), Modifier.align(Alignment.BottomEnd)) // [fork] round 116
            } // [fork] round 80 Box

            if (showAddonLogo) {
                Column(
                    horizontalAlignment = Alignment.End
                ) {
                    if (addonLogoModel != null) {
                        AsyncImage(
                            model = addonLogoModel,
                            // Decorative: the addon name is announced by the sibling Text below,
                            // so naming the logo too would duplicate it in the merged card.
                            contentDescription = null,
                            modifier = Modifier
                                .size(NuvioTheme.spacing.xxl)
                                .clip(RoundedCornerShape(NuvioTheme.radii.xs)),
                            contentScale = ContentScale.Fit
                        )
                    }

                    Spacer(modifier = Modifier.height(NuvioTheme.spacing.xs))

                    Text(
                        text = stream.addonName,
                        style = MaterialTheme.typography.labelSmall.copy(
                            textDirection = stream.addonName.contentTextDirection()
                        ),
                        color = NuvioTheme.extendedColors.textTertiary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

/**
 * Chips sit in a LazyRow, so a chip scrolled out of view has no focus node and
 * requestFocus() on it fails without moving focus. Scroll it into the row first.
 */
internal suspend fun LazyListState.focusChip(index: Int, chipFocusRequesters: List<FocusRequester>): Boolean {
    val requester = chipFocusRequesters.getOrNull(index) ?: return false
    if (layoutInfo.visibleItemsInfo.none { it.index == index }) {
        scrollToItem(index)
        withFrameNanos {}
    }
    return runCatching { requester.requestFocus() }.getOrDefault(false)
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
internal fun AddonFilterChips(
    addons: List<String>,
    sourceChips: List<SourceChipItem> = emptyList(),
    selectedAddon: String?,
    isStillFetching: Boolean = false,
    onRefresh: (() -> Unit)? = null,
    onAddonSelected: (String?) -> Unit,
    externalFocusRequesters: List<FocusRequester>? = null,
    externalOrderedNames: List<String>? = null,
    onUpKey: (() -> Unit)? = null,
    onFocusIndexChanged: (Int) -> Unit = {},
    chipListState: LazyListState = rememberLazyListState(),
    debugTag: String = "AddonFilterChips",
    nuvioCPanelLook: Boolean = false // [fork] round 76 OSD_ACCENT_TABS_76: Modern OSD panels
) {
    val isRtl = isRtlLayout()
    val chipMap = sourceChips.associateBy { it.name }
    val orderedNames = externalOrderedNames ?: remember(addons, sourceChips) {
        buildList {
            addAll(addons)
            sourceChips.forEach { chip -> if (chip.name !in this) add(chip.name) }
        }
    }
    val hasRefresh = onRefresh != null
    val refreshFocusRequester = remember { FocusRequester() }
    val allFocusRequester = remember { FocusRequester() }
    val addonFocusRequesters = remember { mutableMapOf<String, FocusRequester>() }
    val focusRequesters = externalFocusRequesters ?: remember(orderedNames) {
        buildList {
            if (hasRefresh) add(refreshFocusRequester)
            add(allFocusRequester)
            orderedNames.forEach { addon ->
                add(addonFocusRequesters.getOrPut(addon) { FocusRequester() })
            }
        }
    }

    var chipRowHasFocus by remember { mutableStateOf(false) }
    var refreshHasFocus by remember { mutableStateOf(false) }
    // [fork] Nuvio C single_source_no_all (round 14): with only one source there is nothing for "All"
    // to add, so it isn't shown (Refresh and the source's own tab stay). The source tab then stands
    // for "All" (the filter stays unset), so if a second source turns up, "All" comes back already
    // selected and nothing is hidden.
    val allIdx = if (hasRefresh) 1 else 0
    val hideAll = com.nuvio.tv.NuvioCFeatures.SINGLE_SOURCE_NO_ALL && orderedNames.size == 1
    fun remapAll(i: Int): Int = if (hideAll && i == allIdx) allIdx + 1 else i
    var focusedChipIndex by remember { mutableStateOf(
        remapAll(if (hasRefresh) {
            if (selectedAddon == null) 1 else (orderedNames.indexOf(selectedAddon) + 2).coerceAtLeast(1)
        } else {
            if (selectedAddon == null) 0 else (orderedNames.indexOf(selectedAddon) + 1).coerceAtLeast(0)
        })
    ) }
    LaunchedEffect(selectedAddon, orderedNames) {
        if (refreshHasFocus || focusedChipIndex == 0) return@LaunchedEffect
        val maxIndex = if (hasRefresh) orderedNames.size + 1 else orderedNames.size
        if (focusedChipIndex > maxIndex) {
            focusedChipIndex = maxIndex.coerceAtLeast(if (hasRefresh) 1 else 0)
        }
        val currentAddonAtFocus = if (hideAll && focusedChipIndex == allIdx + 1) null else if (hasRefresh) { // [fork] single_source_no_all
            if (focusedChipIndex == 1) null else orderedNames.getOrNull(focusedChipIndex - 2)
        } else {
            if (focusedChipIndex == 0) null else orderedNames.getOrNull(focusedChipIndex - 1)
        }
        if (currentAddonAtFocus == selectedAddon) return@LaunchedEffect
        val idx = remapAll(if (hasRefresh) { // [fork] single_source_no_all
            if (selectedAddon == null) 1 else (orderedNames.indexOf(selectedAddon) + 2).coerceAtLeast(1)
        } else {
            if (selectedAddon == null) 0 else (orderedNames.indexOf(selectedAddon) + 1).coerceAtLeast(0)
        })
        focusedChipIndex = idx.coerceIn(0, maxIndex)
        // When orderedNames changed (new addon arrived) and chip row has focus,
        // move actual focus to the correct chip so highlight doesn't stick on the wrong one.
        if (chipRowHasFocus) {
            withFrameNanos {}
            chipListState.focusChip(idx, focusRequesters)
        }
    }
    val scope = rememberCoroutineScope()
    val lastKeyRepeatDispatchRef = remember { java.util.concurrent.atomic.AtomicLong(0L) }
    fun moveFocusTo(requestedIndex: Int) {
        val targetIndex = remapAll(requestedIndex) // [fork] single_source_no_all: the hidden "All" is skipped
        focusedChipIndex = targetIndex
        if (hasRefresh && targetIndex == 0) {
            refreshHasFocus = true
            scope.coroutineLaunch {
                withFrameNanos {}
                chipListState.focusChip(0, focusRequesters)
            }
            return
        }

        refreshHasFocus = false
        val selectedFilter = if (hideAll) null else if (hasRefresh) { // [fork] single_source_no_all: the lone source tab means "All"
            if (targetIndex == 1) null else orderedNames.getOrNull(targetIndex - 2)
        } else {
            if (targetIndex == 0) null else orderedNames.getOrNull(targetIndex - 1)
        }
        onAddonSelected(selectedFilter)
        scope.coroutineLaunch {
            withFrameNanos {}
            chipListState.focusChip(targetIndex, focusRequesters)
        }
    }

    // While focus is in the results, keep the selected chip in view so the row
    // shows it and it can take focus again.
    LaunchedEffect(focusedChipIndex) {
        val visibleItems = chipListState.layoutInfo.visibleItemsInfo
        if (focusedChipIndex >= 0 && !chipRowHasFocus &&
            visibleItems.isNotEmpty() && visibleItems.none { it.index == focusedChipIndex }
        ) {
            chipListState.scrollToItem(focusedChipIndex)
        }
    }

    // When the selected addon is removed, switch filter to the last available addon
    LaunchedEffect(selectedAddon, orderedNames) {
        if (selectedAddon != null && selectedAddon !in orderedNames) {
            val lastIndex = if (hasRefresh) orderedNames.size + 1 else orderedNames.size
            moveFocusTo(lastIndex.coerceAtLeast(if (hasRefresh) 1 else 0))
        }
    }

    LazyRow(
        state = chipListState,
        horizontalArrangement = Arrangement.spacedBy(NuvioTheme.spacing.lg),
        contentPadding = PaddingValues(horizontal = NuvioTheme.spacing.sm, vertical = NuvioTheme.spacing.xs),
        modifier = Modifier
            .onFocusChanged { focusState ->
                val hasFocus = focusState.hasFocus
                if (hasFocus && !chipRowHasFocus && isRtl) {
                    scope.coroutineLaunch {
                        withFrameNanos {}
                        chipListState.focusChip(focusedChipIndex, focusRequesters)
                    }
                }
                chipRowHasFocus = hasFocus
            }
            .onKeyEvent { event ->
                if (event.nativeKeyEvent.action != android.view.KeyEvent.ACTION_DOWN) return@onKeyEvent false

                // Throttle rapid key repeats (long-press)
                if (event.nativeKeyEvent.repeatCount > 0) {
                    val now = android.os.SystemClock.uptimeMillis()
                    if (now - lastKeyRepeatDispatchRef.get() < 112L) return@onKeyEvent true
                    lastKeyRepeatDispatchRef.set(now)
                }

                if (event.key == androidx.compose.ui.input.key.Key.DirectionUp && onUpKey != null) {
                    onUpKey()
                    return@onKeyEvent true
                }

                val lastIndex = if (hasRefresh) orderedNames.size + 1 else orderedNames.size
                val currentIdx = focusedChipIndex.coerceIn(0, lastIndex)
                // [fork] single_source_no_all: stepping back onto the hidden "All" lands one further
                fun back(i: Int): Int = if (hideAll && i - 1 == allIdx) i - 2 else i - 1
                val firstIdx = if (hideAll && !hasRefresh) allIdx + 1 else 0
                when (event.key) {
                    androidx.compose.ui.input.key.Key.DirectionLeft -> {
                        if (isRtl) {
                            if (currentIdx < lastIndex) { moveFocusTo(currentIdx + 1); true } else true
                        } else {
                            if (currentIdx > firstIdx && back(currentIdx) >= 0) { moveFocusTo(back(currentIdx)); true } else true
                        }
                    }
                    androidx.compose.ui.input.key.Key.DirectionRight -> {
                        if (isRtl) {
                            if (currentIdx > firstIdx && back(currentIdx) >= 0) { moveFocusTo(back(currentIdx)); true } else true
                        } else {
                            if (currentIdx < lastIndex) { moveFocusTo(currentIdx + 1); true } else true
                        }
                    }
                    else -> false
                }
            }
    ) {
        if (onRefresh != null) {
            item {
                RefreshFilterChip(
                    onClick = onRefresh,
                    isLoading = isStillFetching,
                    onFocusChanged = { isFocused ->
                        refreshHasFocus = isFocused
                        if (isFocused) {
                            focusedChipIndex = 0
                            onFocusIndexChanged(0)
                        }
                    },
                    modifier = Modifier
                        .focusRequester(focusRequesters[0])
                        .focusProperties { canFocus = focusedChipIndex == 0 }
                )
            }
        }

        if (!hideAll) item { // [fork] single_source_no_all
            val isAllSelected = selectedAddon == null && !refreshHasFocus
            val allChipIndex = if (hasRefresh) 1 else 0
            SourceStatusFilterChip(
                nuvioCSelectedWhite = nuvioCPanelLook && com.nuvio.tv.NuvioCFeatures.OSD_ACCENT_TABS_76,
                name = stringResource(R.string.stream_filter_all),
                isSelected = isAllSelected,
                status = SourceChipStatus.SUCCESS,
                isSelectable = true,
                onClick = { onAddonSelected(null) },
                modifier = Modifier
                    .focusRequester(focusRequesters[allChipIndex])
                    .onFocusChanged {
                        if (it.isFocused) {
                            focusedChipIndex = allChipIndex
                            refreshHasFocus = false
                            onFocusIndexChanged(allChipIndex)
                        }
                    }
            )
        }

        items(orderedNames.size) { i ->
            val addon = orderedNames[i]
            val chipStatus = chipMap[addon]?.status ?: SourceChipStatus.SUCCESS
            val isSelectable = addon in addons && chipStatus == SourceChipStatus.SUCCESS
            val requesterIdx = if (hasRefresh) i + 2 else i + 1
            SourceStatusFilterChip(
                nuvioCSelectedWhite = nuvioCPanelLook && com.nuvio.tv.NuvioCFeatures.OSD_ACCENT_TABS_76,
                name = addon,
                isSelected = selectedAddon == addon || (hideAll && selectedAddon == null && !refreshHasFocus), // [fork] single_source_no_all
                status = chipStatus,
                isSelectable = isSelectable,
                onClick = { if (isSelectable) onAddonSelected(if (hideAll) null else addon) }, // [fork] single_source_no_all
                modifier = Modifier
                    .focusRequester(focusRequesters[requesterIdx])
                    .onFocusChanged {
                        if (it.isFocused) {
                            focusedChipIndex = requesterIdx
                            refreshHasFocus = false
                            onFocusIndexChanged(requesterIdx)
                        }
                    }
            )
        }
    }
}

/**
 * [fork] round 27 `single_source_chip_focus`: chip index to focus when a screen asks for [requested]
 * (refresh = 0, "All" = 1, sources from 2). With one source the "All" tab isn't shown (single_source_no_all),
 * so a request for it goes to the source's tab instead of a chip that isn't there (focus went nowhere,
 * leaving the tabs and Refresh unreachable once sources had loaded).
 */
internal fun nuvioCChipTarget(requested: Int, orderedNames: List<String>): Int =
    if (com.nuvio.tv.NuvioCFeatures.SINGLE_SOURCE_CHIP_FOCUS &&
        com.nuvio.tv.NuvioCFeatures.SINGLE_SOURCE_NO_ALL &&
        orderedNames.size == 1 && requested == 1
    ) 2 else requested


/**
 * [fork] round 70 OSD_PANELS_V70: a source row as a panel tile (6% white; white with dark text at 1.03 on focus), name
 * on one line, the description's lines one line each, badges; text that doesn't fit scrolls on the focused row only.
 */
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun StreamItemTile70(
    stream: Stream,
    focusRequester: FocusRequester?,
    requestInitialFocus: Boolean,
    isCurrentStream: Boolean,
    showFileSizeBadges: Boolean,
    showAddonLogo: Boolean,
    onClick: () -> Unit,
    onFocusChanged: ((Boolean) -> Unit)?,
    onUpKey: (() -> Unit)?
) {
    var focused by remember { mutableStateOf(false) }
    val unknownStreamLabel = stringResource(R.string.stream_unknown)
    val streamName = remember(stream, unknownStreamLabel) { stream.getDisplayNameOrNull() ?: unknownStreamLabel }
    val lines = remember(stream) { stream.getDisplayDescription()?.split('\n')?.map { it.trim() }?.filter { it.isNotEmpty() && it != streamName }?.take(3).orEmpty() }
    val hasBadges = stream.badges.isNotEmpty() || (showFileSizeBadges && stream.behaviorHints?.videoSize != null)
    val dark = Color(0xFF0D0D0D)
    val fg = if (focused) dark else Color.White
    Card(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .then(if (focusRequester != null && requestInitialFocus) Modifier.focusRequester(focusRequester) else Modifier)
            .onFocusChanged {
                focused = it.isFocused
                onFocusChanged?.invoke(it.isFocused)
            }
            .then(if (onUpKey != null) Modifier.onKeyEvent { event ->
                if (event.nativeKeyEvent.action == android.view.KeyEvent.ACTION_DOWN && event.key == Key.DirectionUp) { onUpKey(); true } else false
            } else Modifier),
        colors = CardDefaults.colors(containerColor = NuvioCPanels70.TILE, focusedContainerColor = Color.White),
        shape = CardDefaults.shape(shape = NuvioCPanels70.TILE_SHAPE),
        border = CardDefaults.border(border = Border.None, focusedBorder = Border.None),
        scale = CardDefaults.scale(focusedScale = NuvioCPanels70.GROW, pressedScale = NuvioCPanels70.GROW)
    ) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 9.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    streamName, fontSize = NuvioCPanels70.TITLE_SP, fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold, color = fg, maxLines = 1,
                    overflow = if (focused) TextOverflow.Clip else TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false).then(if (focused) Modifier.basicMarquee(iterations = Int.MAX_VALUE) else Modifier)
                )
                if (isCurrentStream) androidx.tv.material3.Icon(androidx.compose.material.icons.Icons.Default.Check, contentDescription = stringResource(R.string.sources_playing),
                    tint = if (focused) dark else NuvioTheme.colors.Secondary, modifier = Modifier.size(16.dp))
                if (showAddonLogo) Text(stream.addonName, fontSize = NuvioCPanels70.DETAIL_SP, color = if (focused) dark.copy(alpha = 0.6f) else Color.White.copy(alpha = 0.5f), maxLines = 1,
                    overflow = TextOverflow.Ellipsis, modifier = Modifier.widthIn(max = 110.dp))
            }
            lines.forEach { line ->
                Text(
                    line, fontSize = NuvioCPanels70.DETAIL_SP, lineHeight = 14.sp, color = if (focused) dark.copy(alpha = 0.66f) else Color.White.copy(alpha = 0.65f), maxLines = 1,
                    overflow = if (focused) TextOverflow.Clip else TextOverflow.Ellipsis,
                    modifier = if (focused) Modifier.basicMarquee(iterations = Int.MAX_VALUE) else Modifier
                )
            }
            if (hasBadges) StreamBadgeChips(
                badges = stream.badges,
                fileSizeBytes = stream.behaviorHints?.videoSize,
                showFileSizeBadge = showFileSizeBadges,
                modifier = Modifier.padding(top = 3.dp)
            )
        }
    }
}
