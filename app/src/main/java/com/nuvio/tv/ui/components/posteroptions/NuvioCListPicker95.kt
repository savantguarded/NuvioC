package com.nuvio.tv.ui.components.posteroptions

// [fork] Nuvio C round 95 LIST_PICKER_95 (canvas "Nuvio C: Library panel", B2 with C's tabs): the add-to-lists
// panel (details +, Home and poster long-press). Source tabs as pills on top, your Library source first with an
// accent dot and its tick count; the chosen source's lists in one column below, in a box that scrolls on its own
// past five lists so the tabs and Save never move. Focus opens on the first list, Up from it reaches the tabs.
// Nothing grows on focus (ring only) and every scrolling box keeps room for the ring, so no focus is clipped.

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import com.nuvio.tv.R
import com.nuvio.tv.core.nuvioc.NuvioCRound95Rules
import com.nuvio.tv.domain.model.LibraryListTab
import com.nuvio.tv.domain.model.localizedTitle
import com.nuvio.tv.domain.model.trackingSourceTitle
import com.nuvio.tv.ui.components.NuvioCHoldDir
import com.nuvio.tv.ui.components.NuvioDialog
import com.nuvio.tv.ui.components.nuvioCHoldStop
import com.nuvio.tv.ui.theme.NuvioTheme

private val ROW_HEIGHT = 48.dp
private val ROW_GAP = 8.dp
private val RING_ROOM = 6.dp

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
internal fun NuvioCListPicker95(
    title: String,
    tabs: List<LibraryListTab>,
    membership: Map<String, Boolean>,
    isPending: Boolean,
    error: String?,
    onToggle: (String) -> Unit,
    onSave: () -> Unit,
    onDismiss: () -> Unit,
    preferredSourceId: String?
) {
    val grouped = remember(tabs) { tabs.groupBy(LibraryListTab::trackingProviderId) }
    val sourceIds = remember(grouped, preferredSourceId) {
        NuvioCRound95Rules.sourceOrder(grouped.keys.toList(), preferredSourceId)
    }
    val librarySourceId = preferredSourceId?.takeIf { it in grouped.keys }
    var selectedSourceId by remember(sourceIds) { mutableStateOf(sourceIds.firstOrNull()) }
    val tabRequesters = remember(sourceIds) { sourceIds.associateWith { FocusRequester() } }
    val firstListRequester = remember { FocusRequester() }
    val showTabs = sourceIds.size > 1
    val lists = grouped[selectedSourceId].orEmpty()

    // Focus always opens on the first list of your Library source (never on a tab).
    LaunchedEffect(Unit) {
        repeat(12) {
            if (runCatching { firstListRequester.requestFocus() }.getOrDefault(false)) return@LaunchedEffect
            withFrameNanos { }
        }
        tabRequesters[selectedSourceId]?.let { runCatching { it.requestFocus() } }
    }

    val ticked = NuvioCRound95Rules.tickedCount(tabs.map { it.key }, membership)
    // beta.10 merge: the panel now opens before the lists have answered, so "waiting" is no longer only "saving"
    var saving by remember { mutableStateOf(false) }
    val reading = isPending && !saving
    val summary = if (reading) " " else if (ticked == 0) stringResource(R.string.nuvio_c_lists_none)
        else pluralStringResource(R.plurals.nuvio_c_lists_in, ticked, ticked)

    NuvioDialog(
        onDismiss = onDismiss,
        title = title,
        subtitle = summary,
        width = 560.dp,
        usePlatformDefaultWidth = false,
        contentPadding = NuvioTheme.spacing.xl,
        contentSpacing = NuvioTheme.spacing.md
    ) {
        if (!error.isNullOrBlank()) {
            Text(text = error, style = MaterialTheme.typography.bodyMedium, color = Color(0xFFFFB6B6))
        }

        if (showTabs) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                sourceIds.forEachIndexed { index, sourceId ->
                    val keys = grouped[sourceId].orEmpty().map { it.key }
                    SourceTab(
                        label = trackingSourceTitle(sourceId),
                        isLibrarySource = sourceId == librarySourceId,
                        count = NuvioCRound95Rules.tickedCount(keys, membership),
                        selected = sourceId == selectedSourceId,
                        onFocused = { selectedSourceId = sourceId },
                        onClick = { runCatching { firstListRequester.requestFocus() } },
                        modifier = Modifier
                            .focusRequester(tabRequesters.getValue(sourceId))
                            .focusProperties { down = firstListRequester }
                            .nuvioCHoldStop(NuvioCHoldDir.LEFT) { index == 0 }
                            .nuvioCHoldStop(NuvioCHoldDir.RIGHT) { index == sourceIds.lastIndex }
                            .nuvioCHoldStop(NuvioCHoldDir.UP) { true }
                    )
                }
            }
        }

        key(selectedSourceId) {
            val listState = rememberLazyListState()
            val more by remember {
                derivedStateOf {
                    val last = listState.layoutInfo.visibleItemsInfo.lastOrNull()
                    val fullyShown = last != null &&
                        last.offset + last.size <= listState.layoutInfo.viewportEndOffset - listState.layoutInfo.afterContentPadding
                    val lastIndex = when {
                        last == null -> -1
                        fullyShown -> last.index
                        else -> last.index - 1
                    }
                    NuvioCRound95Rules.moreBelow(listState.layoutInfo.totalItemsCount, lastIndex)
                }
            }
            val boxMax = ROW_HEIGHT * NuvioCRound95Rules.VISIBLE_LISTS + ROW_GAP * (NuvioCRound95Rules.VISIBLE_LISTS - 1) + RING_ROOM * 2
            Box(modifier = Modifier.fillMaxWidth()) {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxWidth().heightIn(max = boxMax),
                    contentPadding = PaddingValues(RING_ROOM),
                    verticalArrangement = Arrangement.spacedBy(ROW_GAP)
                ) {
                    itemsIndexed(lists, key = { _, tab -> tab.key }) { index, tab ->
                        val selectedTab = tabRequesters[selectedSourceId]
                        ListRow(
                            label = tab.localizedTitle(),
                            checked = membership[tab.key] == true,
                            enabled = !isPending || reading, // a row keeps its look and the highlight while its tick is on the way
                            onClick = { if (!isPending) onToggle(tab.key) },
                            modifier = Modifier
                                .then(if (index == 0) Modifier.focusRequester(firstListRequester) else Modifier)
                                .then(if (index == 0 && showTabs && selectedTab != null) Modifier.focusProperties { up = selectedTab } else Modifier)
                                .nuvioCHoldStop(NuvioCHoldDir.UP) { index == 0 }
                                .nuvioCHoldStop(NuvioCHoldDir.DOWN) { index == lists.lastIndex }
                                .nuvioCHoldStop(NuvioCHoldDir.LEFT) { true }
                                .nuvioCHoldStop(NuvioCHoldDir.RIGHT) { true }
                        )
                    }
                }
                if (more > 0) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .height(28.dp)
                            .background(Brush.verticalGradient(listOf(Color.Transparent, NuvioTheme.colors.BackgroundElevated)))
                    )
                }
            }
            if (more > 0) {
                Text(
                    text = "↓ " + pluralStringResource(R.plurals.nuvio_c_lists_more, more, more),
                    style = MaterialTheme.typography.labelMedium,
                    color = NuvioTheme.colors.TextSecondary,
                    modifier = Modifier.padding(start = RING_ROOM)
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth().padding(RING_ROOM),
            horizontalArrangement = Arrangement.End
        ) {
            Surface(
                onClick = { if (!isPending) { saving = true; onSave() } },
                modifier = Modifier
                    .height(40.dp)
                    .nuvioCHoldStop(NuvioCHoldDir.DOWN) { true }
                    .nuvioCHoldStop(NuvioCHoldDir.RIGHT) { true },
                shape = ClickableSurfaceDefaults.shape(com.nuvio.tv.ui.components.WindowShape131), // round 131
                scale = ClickableSurfaceDefaults.scale(focusedScale = 1f),
                border = ClickableSurfaceDefaults.border(focusedBorder = androidx.tv.material3.Border(NuvioTheme.focusRing.border(2.dp), shape = com.nuvio.tv.ui.components.WindowShape131)),
                colors = ClickableSurfaceDefaults.colors(
                    containerColor = NuvioTheme.colors.BackgroundCard,
                    contentColor = NuvioTheme.colors.TextPrimary,
                    focusedContainerColor = com.nuvio.tv.ui.components.windowFocus131(Color.White),
                    focusedContentColor = com.nuvio.tv.ui.components.windowInk131(Color.Black)
                )
            ) {
                Box(Modifier.padding(horizontal = 28.dp).height(40.dp), contentAlignment = Alignment.Center) {
                    Text(
                        text = if (isPending && saving) stringResource(R.string.action_saving) else stringResource(R.string.action_save),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun SourceTab(
    label: String,
    isLibrarySource: Boolean,
    count: Int,
    selected: Boolean,
    onFocused: () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val description = if (isLibrarySource) stringResource(R.string.nuvio_c_library_source_cd, label) else label
    Surface(
        onClick = onClick,
        modifier = modifier
            .height(36.dp)
            .onFocusChanged { if (it.isFocused) onFocused() }
            .semantics {
                role = Role.Tab
                this.selected = selected
                contentDescription = description
            },
        shape = ClickableSurfaceDefaults.shape(RoundedCornerShape(50)),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1f),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = if (selected) Color.White.copy(alpha = 0.92f) else Color.White.copy(alpha = 0.08f),
            contentColor = if (selected) Color.Black else NuvioTheme.colors.TextPrimary,
            focusedContainerColor = Color.White,
            focusedContentColor = Color.Black
        ),
        border = ClickableSurfaceDefaults.border(
            focusedBorder = androidx.tv.material3.Border(
                border = NuvioTheme.focusRing.border(2.dp),
                shape = RoundedCornerShape(50)
            )
        )
    ) {
        Row(
            modifier = Modifier.height(36.dp).padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            if (isLibrarySource) {
                Box(Modifier.size(7.dp).background(NuvioTheme.colors.Secondary, CircleShape))
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (count > 0) {
                Text(
                    text = count.toString(),
                    style = MaterialTheme.typography.labelMedium,
                    color = androidx.tv.material3.LocalContentColor.current.copy(alpha = 0.6f)
                )
            }
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun ListRow(
    label: String,
    checked: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(16.dp)
    Surface(
        onClick = { if (enabled) onClick() },
        modifier = modifier
            .fillMaxWidth()
            .height(ROW_HEIGHT)
            .semantics {
                role = Role.Checkbox
                toggleableState = if (checked) ToggleableState.On else ToggleableState.Off
            },
        shape = ClickableSurfaceDefaults.shape(shape),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1f),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = if (checked) NuvioTheme.colors.Secondary.copy(alpha = 0.12f) else Color.White.copy(alpha = 0.05f),
            contentColor = NuvioTheme.colors.TextPrimary,
            focusedContainerColor = Color.White.copy(alpha = 0.14f),
            focusedContentColor = NuvioTheme.colors.TextPrimary
        ),
        border = ClickableSurfaceDefaults.border(
            focusedBorder = androidx.tv.material3.Border(border = NuvioTheme.focusRing.border(2.dp), shape = shape)
        )
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().height(ROW_HEIGHT).padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (checked) {
                Box(
                    Modifier.size(20.dp).background(NuvioTheme.colors.Secondary, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.Check, contentDescription = null, tint = NuvioTheme.colors.OnSecondary, modifier = Modifier.size(13.dp))
                }
            } else {
                Box(Modifier.size(18.dp).border(BorderStroke(1.5.dp, NuvioTheme.colors.TextTertiary), CircleShape))
            }
            Spacer(Modifier.width(14.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = if (checked) FontWeight.SemiBold else FontWeight.Normal,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
