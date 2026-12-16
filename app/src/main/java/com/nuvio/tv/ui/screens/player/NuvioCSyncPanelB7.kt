@file:OptIn(androidx.tv.material3.ExperimentalTvMaterial3Api::class)

package com.nuvio.tv.ui.screens.player

import android.view.KeyEvent
import androidx.compose.foundation.background
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Text
import com.nuvio.tv.R
import com.nuvio.tv.ui.screens.player.autosync.AutoSyncSyncedSubtitle
import kotlinx.coroutines.delay

/**
 * [fork] beta.7 SYNC_PANEL_B7: official's subtitle Sync panel in our Modern panel look (canvas "Nuvio C: Beta 7 merge",
 * board S1). It opens where the Subtitles panel was (bottom left, same card, frame, rows and accent ring), heading in
 * our panel heading style with the subtitle's name under it, no Close button (Back closes), the status line, a box of
 * official's numbers (rows only when there is a value), then official's options as our two-line rows. Options follow
 * official's rules ([subtitleSyncActions]), so Sync to audio is hidden when the player can't do it.
 */
internal object NuvioCSyncPanelB7 {
    /** Switch on, Modern style with the round 70 panels. Otherwise official's right side panel is used. */
    val on: Boolean get() = com.nuvio.tv.NuvioCFeatures.SYNC_PANEL_B7 && NuvioCPanels70.on && NuvioCPanelLook.v3
    val WIDTH = 300.dp

    /** "English · OpenSubtitles · release name" for the line under the heading. */
    fun name(subtitle: com.nuvio.tv.domain.model.Subtitle?): String? = subtitle?.let { s ->
        listOfNotNull(
            s.getDisplayLanguage().takeIf { it.isNotBlank() },
            s.addonName.takeIf { it.isNotBlank() },
            s.label?.takeIf { it.isNotBlank() }
        ).distinct().joinToString(" · ").ifBlank { null }
    }
}

@Composable
internal fun NuvioCSyncPanelB7(
    panel: SubtitleSyncPanelState,
    subtitleName: String?,
    positionMs: Long,
    userDelayMs: Int,
    isOpen: Boolean,
    focusRequester: FocusRequester,
    onAction: (SubtitleSyncAction) -> Unit,
    modifier: Modifier = Modifier
) {
    val status by AutoSyncSyncedSubtitle.status.collectAsState()
    val embeddedSyncedUrls by AutoSyncSyncedSubtitle.embeddedSyncedUrls.collectAsState()
    val details by AutoSyncSyncedSubtitle.details.collectAsState()
    val currentStatus = status?.takeIf { it.url == panel.subtitleUrl }
    val currentDetails = details?.takeIf { it.url == panel.subtitleUrl && it.via == currentStatus?.via }
    val actions = subtitleSyncActions(
        panel = panel,
        state = currentStatus?.state,
        via = currentStatus?.via,
        embeddedSynced = panel.subtitleUrl in embeddedSyncedUrls,
    )
    val disabled = panel.override == AutoSyncOverride.DISABLED
    val rows = subtitleSyncStatRows(
        via = currentStatus?.via?.takeIf { !disabled },
        details = currentDetails?.takeIf { !disabled },
        positionMs = positionMs,
        userDelayMs = userDelayMs
    )

    // As official: the OK press that opened the panel must not also press its first row
    var freshSelectPressed by remember(panel) { mutableStateOf(false) }
    val trapFocus by rememberUpdatedState(isOpen)
    LaunchedEffect(panel) {
        delay(32)
        runCatching { focusRequester.requestFocus() }
    }

    Column(
        modifier = modifier
            .nuvioCPanel70(NuvioCSyncPanelB7.WIDTH)
            .focusProperties { onExit = { if (trapFocus) cancelFocusChange() } }
            .onPreviewKeyEvent { event ->
                val native = event.nativeKeyEvent
                val isSelect = native.keyCode == KeyEvent.KEYCODE_DPAD_CENTER ||
                    native.keyCode == KeyEvent.KEYCODE_ENTER ||
                    native.keyCode == KeyEvent.KEYCODE_NUMPAD_ENTER
                when {
                    !isSelect -> false
                    native.action == KeyEvent.ACTION_DOWN && native.repeatCount == 0 -> {
                        freshSelectPressed = true
                        false
                    }
                    else -> !freshSelectPressed
                }
            }
            .focusGroup()
    ) {
        Text(
            stringResource(R.string.subtitle_sync_panel_title).uppercase(),
            style = nuvioCPanelHeadingStyle(),
            modifier = Modifier.padding(start = 4.dp, top = 2.dp)
        )
        if (subtitleName != null) Text(
            subtitleName,
            fontSize = 11.sp,
            color = Color.White.copy(alpha = 0.6f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(start = 4.dp, top = 4.dp, bottom = 4.dp)
        )
        // Scrolls only if a long stats box ever outgrows the frame; nothing is cut
        Column(
            modifier = Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(NuvioCPanels70.GAP)
        ) {
            NuvioCSubSyncFooter74(panel.subtitleUrl, divider = false)
            if (rows.isNotEmpty()) Column(
                modifier = Modifier
                    .padding(horizontal = NuvioCPanels70.ROOM)
                    .fillMaxWidth()
                    .background(NuvioCPanels70.TILE, NuvioCPanels70.TILE_SHAPE)
                    .padding(horizontal = 10.dp, vertical = 7.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                rows.forEach { (label, value) ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(label, fontSize = 11.sp, color = Color.White.copy(alpha = 0.6f), maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false).padding(end = 8.dp))
                        Text(value, fontSize = 11.sp, color = Color.White, maxLines = 1)
                    }
                }
            }
            Spacer(Modifier.height(2.dp))
            actions.forEachIndexed { index, action ->
                val (title, description) = subtitleSyncActionText(action)
                NuvioCPanelTile70(
                    title = stringResource(title),
                    detail = stringResource(description),
                    selected = false,
                    focusRequester = if (index == 0) focusRequester else null,
                    onClick = { onAction(action) }
                )
            }
            Spacer(Modifier.height(NuvioCPanels70.LIST_PAD))
        }
    }
}
