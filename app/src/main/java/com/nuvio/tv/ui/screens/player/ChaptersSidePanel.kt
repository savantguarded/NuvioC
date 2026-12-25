@file:OptIn(androidx.tv.material3.ExperimentalTvMaterial3Api::class)

package com.nuvio.tv.ui.screens.player

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.material.icons.filled.Check
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Border
import androidx.tv.material3.Card
import androidx.tv.material3.CardDefaults
import com.nuvio.tv.R
import com.nuvio.tv.ui.theme.NuvioTheme
import kotlinx.coroutines.delay

/**
 * The file's chapters, from the right edge like the episodes panel. Focus opens on the chapter
 * playing, so the next and previous ones are one key away; selecting one seeks to its start.
 */
@Composable
internal fun ChaptersSidePanel(
    chapters: List<PlayerChapter>,
    positionMs: () -> Long, // [fork] round 122: read in the playing chapter's row only, so a tick doesn't redraw the panel
    durationMs: () -> Long,
    focusRequester: FocusRequester,
    onChapterSelected: (Int) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val listState = rememberLazyListState()
    // Fixed while the panel is open: it marks where focus starts, not a live highlight.
    val openedAtIndex = remember(chapters) {
        PlayerChapters.indexAt(chapters, positionMs()).coerceAtLeast(0)
    }
    val latestPosition by androidx.compose.runtime.rememberUpdatedState(positionMs)
    val currentIndex by remember(chapters) { androidx.compose.runtime.derivedStateOf { PlayerChapters.indexAt(chapters, latestPosition()) } }

    LaunchedEffect(chapters) {
        runCatching {
            listState.scrollToItem((openedAtIndex - 2).coerceAtLeast(0))
            delay(32)
            focusRequester.requestFocus()
        }
    }

    val p70 = NuvioCPanels70.on // [fork] round 70: tiles, 220-280 dp from the titles, three and a half rows
    val w70 = if (p70 && com.nuvio.tv.NuvioCFeatures.PANEL_WIDTHS_72) 400.dp /* [fork] round 72 */ else if (p70) rememberNuvioCPanelWidth70(NuvioCPanelKind.TRACKS, chapters.mapIndexed { i, c -> c.title ?: "Chapter ${i + 1}" }, extra = 74.dp) else 0.dp
    Box(
        modifier = if (p70) modifier.nuvioCPanel70(w70) else if (NuvioCPanels69.active) modifier.nuvioCSidePanel69(if (com.nuvio.tv.NuvioCFeatures.PANELS_V69B) NuvioCPanels69.WIDE else NuvioCPanels69.NARROW) else modifier // [fork] round 69: the Modern panel card; 69b wider
            .fillMaxHeight()
            .width(520.dp)
            .clip(RoundedCornerShape(topStart = NuvioTheme.spacing.lg, bottomStart = NuvioTheme.spacing.lg))
            .background(NuvioTheme.colors.BackgroundElevated)
    ) {
        Column(modifier = Modifier.padding(if (p70) 0.dp else NuvioTheme.spacing.xl)) {
            if (p70) Text(stringResource(R.string.player_chapters_title, chapters.size).uppercase(), style = com.nuvio.tv.ui.screens.player.nuvioCPanelHeadingStyle(), modifier = Modifier.padding(start = 4.dp, top = 2.dp))
            else Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.player_chapters_title, chapters.size),
                    style = MaterialTheme.typography.headlineSmall,
                    color = NuvioTheme.colors.TextPrimary
                )
                DialogButton(
                    text = stringResource(R.string.episodes_panel_close),
                    onClick = onClose,
                    isPrimary = false
                )
            }

            Spacer(modifier = Modifier.height(if (p70) 6.dp else NuvioTheme.spacing.lg))

            NuvioCPanelScroll70(listState, if (com.nuvio.tv.NuvioCFeatures.CHAPTERS_OFFICIAL_78) 46.dp else 40.dp) { LazyColumn(
                state = listState,
                verticalArrangement = Arrangement.spacedBy(if (p70) NuvioCPanels70.GAP else NuvioTheme.spacing.sm),
                contentPadding = PaddingValues(vertical = if (p70) NuvioCPanels70.LIST_PAD else NuvioTheme.spacing.xs),
                modifier = if (p70) Modifier.nuvioCListCap70(listState, if (com.nuvio.tv.NuvioCFeatures.CHAPTERS_OFFICIAL_78) 46.dp else 40.dp) else Modifier.fillMaxHeight()
            ) {
                itemsIndexed(chapters, key = { _, chapter -> chapter.startMs }) { index, chapter ->
                    val nowMs = if (index == currentIndex) positionMs() else 0L
                    val endMs = chapters.getOrNull(index + 1)?.startMs ?: durationMs()
                    ChapterItem(
                        number = index + 1,
                        chapter = chapter,
                        isCurrent = index == currentIndex,
                        progress = if (index == currentIndex && endMs > chapter.startMs) {
                            ((nowMs - chapter.startMs).toFloat() / (endMs - chapter.startMs)).coerceIn(0f, 1f)
                        } else {
                            null
                        },
                        remainingMs = if (index == currentIndex) (endMs - nowMs).coerceAtLeast(0L) else null,
                        modifier = if (index == openedAtIndex) Modifier.focusRequester(focusRequester) else Modifier,
                        onClick = { onChapterSelected(index) }
                    )
                }
            } }
        }
    }
}

@Composable
private fun ChapterItem(
    number: Int,
    chapter: PlayerChapter,
    isCurrent: Boolean,
    progress: Float?,
    remainingMs: Long?,
    modifier: Modifier,
    onClick: () -> Unit
) {
    val p70 = NuvioCPanels70.on // [fork] round 70: tile look
    var focused by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
    val dark = NuvioCPanels70.ink // [fork] round 71: accent focus
    Card(
        onClick = onClick,
        modifier = modifier.padding(horizontal = if (NuvioCPanels70.on && NuvioCPanels70.accent) NuvioCPanels70.ROOM else 0.dp).fillMaxWidth().onFocusChanged { focused = it.isFocused }, // [fork] round 71: room for the ring
        colors = if (p70) CardDefaults.colors(containerColor = NuvioCPanels70.TILE, focusedContainerColor = NuvioCPanels70.focusFill) else CardDefaults.colors(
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
        if (p70 && com.nuvio.tv.NuvioCFeatures.CHAPTERS_OFFICIAL_78) {
            // [fork] round 78 CHAPTERS_OFFICIAL_78: official's row content (number slot with a play mark on the current
            // chapter, title in the accent colour, start time, bar plus "N left") on our tile, focus and spacing.
            val accent = if (NuvioCPanels70.accent) NuvioTheme.focusRing.solidColor else NuvioTheme.colors.Primary
            val markColor = if (focused && !NuvioCPanels70.accent) dark else accent
            Column(Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(Modifier.width(28.dp), contentAlignment = Alignment.Center) {
                        if (isCurrent) Icon(Icons.Default.PlayArrow, contentDescription = stringResource(R.string.cd_current), tint = markColor, modifier = Modifier.size(20.dp))
                        else Text(number.toString(), style = MaterialTheme.typography.labelLarge, color = if (focused) dark.copy(alpha = 0.6f) else NuvioTheme.extendedColors.textTertiary)
                    }
                    Text(
                        chapter.title ?: stringResource(R.string.player_chapter_number, number),
                        style = MaterialTheme.typography.titleMedium,
                        color = when { isCurrent -> markColor; focused -> dark; else -> Color.White },
                        maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f)
                    )
                    Text(formatTime(chapter.startMs), style = MaterialTheme.typography.bodyMedium, color = if (focused) dark.copy(alpha = 0.7f) else NuvioTheme.extendedColors.textSecondary)
                }
                if (progress != null && remainingMs != null) {
                    Spacer(Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(start = 38.dp)) {
                        Box(Modifier.weight(1f).height(4.dp).clip(RoundedCornerShape(2.dp)).background(if (focused) dark.copy(alpha = 0.15f) else Color.White.copy(alpha = 0.2f))) {
                            Box(Modifier.fillMaxHeight().fillMaxWidth(progress).background(accent))
                        }
                        Text(
                            stringResource(R.string.player_chapter_remaining, formatTime(remainingMs)),
                            style = MaterialTheme.typography.bodySmall,
                            color = if (focused) dark.copy(alpha = 0.7f) else NuvioTheme.extendedColors.textSecondary,
                            maxLines = 1
                        )
                    }
                }
            }
            return@Card
        }
        if (p70) {
            Column(Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(number.toString(), fontSize = NuvioCPanels70.DETAIL_SP, color = if (focused) dark.copy(alpha = 0.6f) else Color.White.copy(alpha = 0.5f), modifier = Modifier.width(18.dp))
                    Text(chapter.title ?: stringResource(R.string.player_chapter_number, number), fontSize = NuvioCPanels70.TITLE_SP, fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold,
                        color = if (focused) dark else Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                    Text(formatTime(chapter.startMs), fontSize = NuvioCPanels70.DETAIL_SP, color = if (focused) dark.copy(alpha = 0.6f) else Color.White.copy(alpha = 0.6f))
                    if (isCurrent) Icon(Icons.Default.Check, contentDescription = stringResource(R.string.cd_current), tint = if (focused) dark else NuvioTheme.colors.Secondary, modifier = Modifier.size(16.dp))
                }
                if (progress != null && remainingMs != null) {
                    Spacer(Modifier.height(5.dp))
                    Box(Modifier.padding(start = 26.dp).fillMaxWidth().height(3.dp).clip(RoundedCornerShape(2.dp)).background(if (focused) dark.copy(alpha = 0.15f) else Color.White.copy(alpha = 0.2f))) {
                        Box(Modifier.fillMaxHeight().fillMaxWidth(progress).background(NuvioTheme.colors.Secondary))
                    }
                }
            }
            return@Card
        }
        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(modifier = Modifier.width(28.dp), contentAlignment = Alignment.Center) {
                    if (isCurrent) {
                        Icon(
                            imageVector = Icons.Default.PlayArrow,
                            contentDescription = stringResource(R.string.cd_current),
                            tint = NuvioTheme.colors.Primary,
                            modifier = Modifier.size(20.dp)
                        )
                    } else {
                        Text(
                            text = number.toString(),
                            style = MaterialTheme.typography.labelLarge,
                            color = NuvioTheme.extendedColors.textTertiary
                        )
                    }
                }
                Text(
                    text = chapter.title ?: stringResource(R.string.player_chapter_number, number),
                    style = MaterialTheme.typography.titleMedium,
                    color = if (isCurrent) NuvioTheme.colors.Primary else NuvioTheme.colors.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = formatTime(chapter.startMs),
                    style = MaterialTheme.typography.bodyMedium,
                    color = NuvioTheme.extendedColors.textSecondary
                )
            }
            if (progress != null && remainingMs != null) {
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.padding(start = 40.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(4.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(Color.White.copy(alpha = 0.2f))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .fillMaxWidth(progress)
                                .background(NuvioTheme.colors.Primary)
                        )
                    }
                    Text(
                        text = stringResource(R.string.player_chapter_remaining, formatTime(remainingMs)),
                        style = MaterialTheme.typography.bodySmall,
                        color = NuvioTheme.extendedColors.textTertiary
                    )
                }
            }
        }
    }
}
