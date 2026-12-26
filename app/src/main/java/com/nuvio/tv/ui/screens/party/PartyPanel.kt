package com.nuvio.tv.ui.screens.party

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.nuvio.tv.ui.screens.player.nuvioCPanel70
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.nuvio.tv.R
import com.nuvio.tv.core.party.ActiveParty
import com.nuvio.tv.core.party.PartyMedia
import com.nuvio.tv.core.party.PartyMember
import com.nuvio.tv.core.party.PartyProfile
import com.nuvio.tv.core.party.PartyUiState
import com.nuvio.tv.ui.screens.detail.formatPlaybackTime
import com.nuvio.tv.ui.screens.detail.requestFocusAfterFrames
import com.nuvio.tv.ui.screens.player.DialogButton
import com.nuvio.tv.ui.theme.NuvioTheme

@Composable
fun PartyPanel(
    state: PartyUiState,
    profile: PartyProfile,
    playerMedia: PartyMedia,
    isSupported: Boolean,
    canStart: Boolean,
    canShareStream: Boolean,
    onStart: () -> Unit,
    onSwitchParty: () -> Unit,
    onWatchWithParty: () -> Unit,
    onLeave: () -> Unit,
    onEnd: () -> Unit,
    onRemove: (PartyMember) -> Unit,
    onHostOnlyChange: (Boolean) -> Unit,
    onSharingChange: (Boolean) -> Unit,
    behindMs: Long?,
    onCatchUp: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val p70 = com.nuvio.tv.ui.screens.player.NuvioCPanels70.on // [fork] round 70: 220-280 dp, content height, tiles, no Close button
    androidx.compose.runtime.CompositionLocalProvider(com.nuvio.tv.ui.screens.player.LocalNuvioCPanelTiles70 provides p70) {
    Box(
        modifier = if (p70) with(com.nuvio.tv.ui.screens.player.NuvioCPanels70) { modifier.padding(bottom = BOTTOM - com.nuvio.tv.ui.screens.player.NuvioCPanels69.EDGE).then(if (NuvioCParty125.on) NuvioCParty125.card() else Modifier.nuvioCPanel70(if (com.nuvio.tv.NuvioCFeatures.PANEL_WIDTHS_72) 380.dp /* [fork] round 72 */ else if (com.nuvio.tv.NuvioCFeatures.PARTY_WIDE) 420.dp else com.nuvio.tv.ui.screens.player.NuvioCPanelKind.TRACKS.max, maxHeight = 460.dp)) } // [fork] round 71 party_wide
        else if (com.nuvio.tv.ui.screens.player.NuvioCPanels69.active) with(com.nuvio.tv.ui.screens.player.NuvioCPanels69) { // [fork] round 69: the Modern card
            modifier.padding(EDGE).width(NARROW).clip(SHAPE).background(FILL).border(1.dp, BORDER, SHAPE)
        } else modifier
            .fillMaxHeight()
            .width(520.dp)
            .clip(RoundedCornerShape(topStart = NuvioTheme.spacing.lg, bottomStart = NuvioTheme.spacing.lg))
            .background(NuvioTheme.colors.BackgroundElevated),
    ) {
        Column(modifier = Modifier.padding(if (p70) 0.dp else NuvioTheme.spacing.xl)) {
            val p89 = NuvioCParty89.on && state.party != null // [fork] round 89: the party content draws its own heading line (with the code)
            if (p70 && !p89) Text(stringResource(R.string.party_title).uppercase(), style = com.nuvio.tv.ui.screens.player.nuvioCPanelHeadingStyle(), modifier = Modifier.padding(start = 4.dp, top = 2.dp, bottom = 8.dp))
            else Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.party_title),
                    style = (if (com.nuvio.tv.NuvioCFeatures.PARTY_WIDE && com.nuvio.tv.ui.screens.player.NuvioCPanels70.on) MaterialTheme.typography.titleSmall else MaterialTheme.typography.headlineSmall),
                    color = NuvioTheme.colors.TextPrimary,
                )
                DialogButton(
                    text = stringResource(R.string.action_close),
                    onClick = onClose,
                    isPrimary = false,
                )
            }
            if (!p70) Spacer(modifier = Modifier.height(NuvioTheme.spacing.lg))
            AnimatedContent(
                targetState = state.party,
                contentKey = { it != null },
                transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(150)) },
                label = "partyPanelContent",
                modifier = if (p70 && (!p89 || NuvioCParty125.on)) Modifier.fillMaxWidth() else Modifier.fillMaxSize(),
            ) { party ->
                if (party == null) {
                    StartContent(
                        profile = profile,
                        busy = state.busy,
                        isSupported = isSupported,
                        canStart = canStart,
                        onStart = onStart,
                    )
                } else if (NuvioCParty125.on) { // [fork] round 125 PARTY_SLIM_125: narrower, one line a person
                    NuvioCPartyContent125(
                        party = party,
                        playerMedia = playerMedia,
                        canShareStream = canShareStream,
                        behindMs = behindMs,
                        onCatchUp = onCatchUp,
                        onSwitchParty = onSwitchParty,
                        onWatchWithParty = onWatchWithParty,
                        onLeave = onLeave,
                        onEnd = onEnd,
                        onRemove = onRemove,
                        onHostOnlyChange = onHostOnlyChange,
                        onSharingChange = onSharingChange,
                    )
                } else if (NuvioCParty89.on) { // [fork] round 89 PARTY_PANEL_89: the panel look
                    NuvioCPartyContent89(
                        party = party,
                        playerMedia = playerMedia,
                        canShareStream = canShareStream,
                        behindMs = behindMs,
                        onCatchUp = onCatchUp,
                        onSwitchParty = onSwitchParty,
                        onWatchWithParty = onWatchWithParty,
                        onLeave = onLeave,
                        onEnd = onEnd,
                        onRemove = onRemove,
                        onHostOnlyChange = onHostOnlyChange,
                        onSharingChange = onSharingChange,
                    )
                } else {
                    PartyContent(
                        party = party,
                        playerMedia = playerMedia,
                        canShareStream = canShareStream,
                        behindMs = behindMs,
                        onCatchUp = onCatchUp,
                        onSwitchParty = onSwitchParty,
                        onWatchWithParty = onWatchWithParty,
                        onLeave = onLeave,
                        onEnd = onEnd,
                        onRemove = onRemove,
                        onHostOnlyChange = onHostOnlyChange,
                        onSharingChange = onSharingChange,
                    )
                }
            }
        }
    }
    }
}

@Composable
private fun StartContent(
    profile: PartyProfile,
    busy: Boolean,
    isSupported: Boolean,
    canStart: Boolean,
    onStart: () -> Unit,
) {
    val startFocusRequester = remember { FocusRequester() }
    val canPress = isSupported && canStart
    LaunchedEffect(canPress) {
        if (canPress) startFocusRequester.requestFocusAfterFrames()
    }
    val p70 = com.nuvio.tv.ui.screens.player.NuvioCPanels70.on
    Column(
        modifier = Modifier
            .then(if (p70) Modifier.fillMaxWidth() else Modifier.fillMaxSize()) // [fork] round 70: as tall as its content
            .verticalScroll(rememberScrollState())
            .padding(bottom = if (p70) 4.dp else NuvioTheme.spacing.xl),
        verticalArrangement = Arrangement.spacedBy(NuvioTheme.spacing.md),
    ) {
        SeatsHero(
            profile = profile,
            size = 56.dp,
            ringColor = NuvioTheme.colors.BackgroundElevated,
            modifier = Modifier.padding(bottom = NuvioTheme.spacing.sm),
        )
        Text(
            text = stringResource(R.string.party_start_title),
            style = (if (com.nuvio.tv.NuvioCFeatures.PARTY_WIDE && com.nuvio.tv.ui.screens.player.NuvioCPanels70.on) MaterialTheme.typography.titleSmall else MaterialTheme.typography.headlineSmall),
            fontWeight = FontWeight.SemiBold,
            color = NuvioTheme.colors.TextPrimary,
        )
        Text(
            text = stringResource(R.string.party_start_description),
            style = (if (com.nuvio.tv.NuvioCFeatures.PARTY_WIDE && com.nuvio.tv.ui.screens.player.NuvioCPanels70.on) MaterialTheme.typography.bodySmall else MaterialTheme.typography.bodyMedium),
            color = NuvioTheme.colors.TextSecondary,
        )
        when {
            !isSupported -> PartyNote(stringResource(R.string.party_unavailable))
            !canStart -> PartyNote(stringResource(R.string.party_sign_in_required))
            else -> DialogButton(
                text = stringResource(R.string.party_start_action),
                onClick = onStart,
                isPrimary = true,
                enabled = !busy,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = NuvioTheme.spacing.sm)
                    .focusRequester(startFocusRequester),
            )
        }
        ExperimentalNote()
    }
}

@Composable
private fun PartyContent(
    party: ActiveParty,
    playerMedia: PartyMedia,
    canShareStream: Boolean,
    behindMs: Long?,
    onCatchUp: () -> Unit,
    onSwitchParty: () -> Unit,
    onWatchWithParty: () -> Unit,
    onLeave: () -> Unit,
    onEnd: () -> Unit,
    onRemove: (PartyMember) -> Unit,
    onHostOnlyChange: (Boolean) -> Unit,
    onSharingChange: (Boolean) -> Unit,
) {
    val contentFocusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) { contentFocusRequester.requestFocusAfterFrames() }
    val p70 = com.nuvio.tv.ui.screens.player.NuvioCPanels70.on
    Column(modifier = if (p70) Modifier.fillMaxWidth() else Modifier.fillMaxSize()) { // [fork] round 70: as tall as its content
        CodeSection(code = party.code, connected = party.connected)
        Spacer(modifier = Modifier.height(NuvioTheme.spacing.sidePanel.inner))
        PartyDetailsList(
            party = party,
            playerMedia = playerMedia,
            canShareStream = canShareStream,
            behindMs = behindMs,
            onCatchUp = onCatchUp,
            onSwitchParty = onSwitchParty,
            onWatchWithParty = onWatchWithParty,
            onLeave = onLeave,
            onEnd = onEnd,
            onRemove = onRemove,
            onHostOnlyChange = onHostOnlyChange,
            onSharingChange = onSharingChange,
            modifier = Modifier
                .weight(1f, fill = !p70)
                .focusRequester(contentFocusRequester),
        )
    }
}

@Composable
private fun PartyDetailsList(
    party: ActiveParty,
    playerMedia: PartyMedia,
    canShareStream: Boolean,
    behindMs: Long?,
    onCatchUp: () -> Unit,
    onSwitchParty: () -> Unit,
    onWatchWithParty: () -> Unit,
    onLeave: () -> Unit,
    onEnd: () -> Unit,
    onRemove: (PartyMember) -> Unit,
    onHostOnlyChange: (Boolean) -> Unit,
    onSharingChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    var confirmSwitch by remember { mutableStateOf(false) }
    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(bottom = NuvioTheme.spacing.xl),
        verticalArrangement = Arrangement.spacedBy(NuvioTheme.spacing.sidePanel.inner),
    ) {
        var lastBehindMs by remember { mutableStateOf(0L) }
        if (behindMs != null) lastBehindMs = behindMs
        AnimatedVisibility(
            visible = behindMs != null,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically(),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(NuvioTheme.spacing.md)) {
                Text(
                    text = stringResource(R.string.party_behind_title, formatPlaybackTime(lastBehindMs)),
                    style = (if (com.nuvio.tv.NuvioCFeatures.PARTY_WIDE && com.nuvio.tv.ui.screens.player.NuvioCPanels70.on) MaterialTheme.typography.bodySmall else MaterialTheme.typography.bodyLarge),
                    color = NuvioTheme.colors.TextPrimary,
                )
                DialogButton(
                    text = stringResource(R.string.party_catch_up),
                    onClick = onCatchUp,
                    isPrimary = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
        AnimatedVisibility(
            visible = playerMedia.key != party.media.key,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically(),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(NuvioTheme.spacing.md)) {
                Text(
                    text = stringResource(R.string.party_now_watching, party.media.displayTitle()),
                    style = (if (com.nuvio.tv.NuvioCFeatures.PARTY_WIDE && com.nuvio.tv.ui.screens.player.NuvioCPanels70.on) MaterialTheme.typography.bodySmall else MaterialTheme.typography.bodyLarge),
                    color = NuvioTheme.colors.TextPrimary,
                )
                DialogButton(
                    text = stringResource(R.string.party_watch_with_party),
                    onClick = onWatchWithParty,
                    isPrimary = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (party.isHost) {
                    DialogButton(
                        text = stringResource(R.string.party_switch, playerMedia.displayTitle()),
                        onClick = { confirmSwitch = true },
                        isPrimary = false,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
        MembersSection(
            party = party,
            ringColor = NuvioTheme.colors.BackgroundElevated,
            onRemove = onRemove,
            selfBehindMs = behindMs,
        )
        if (party.isHost) {
            HostSettings(
                party = party,
                onHostOnlyChange = onHostOnlyChange,
                onSharingChange = onSharingChange,
                sharingNote = stringResource(R.string.party_share_unavailable).takeUnless { canShareStream },
            )
        }
        AnimatedVisibility(
            visible = !party.isHost && party.hostOnly,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically(),
        ) {
            HostOnlyNote()
        }
        PartyActions(
            party = party,
            onLeave = onLeave,
            onEnd = onEnd,
        )
    }
    if (confirmSwitch) {
        ConfirmDialog(
            title = stringResource(R.string.party_switch_title),
            message = stringResource(R.string.party_switch_message, playerMedia.displayTitle()),
            confirmLabel = stringResource(R.string.party_switch_confirm),
            onConfirm = {
                confirmSwitch = false
                onSwitchParty()
            },
            onDismiss = { confirmSwitch = false },
        )
    }
}

@Composable
fun PartyStatusPill(
    visible: Boolean,
    members: List<PartyMember>,
    message: String?,
    modifier: Modifier = Modifier,
    nuvioCSelfId: String? = null, // [fork] round 99
) {
    if (com.nuvio.tv.NuvioCFeatures.PARTY_PILL_89) { NuvioCPartyPill89(visible, members, message, modifier, nuvioCSelfId); return } // [fork] round 89
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(),
        exit = fadeOut(),
        modifier = modifier,
    ) {
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(NuvioTheme.radii.full))
                .background(Color.Black.copy(alpha = 0.6f))
                .animateContentSize()
                .padding(start = 6.dp, top = 6.dp, bottom = 6.dp, end = if (message != null) 16.dp else 6.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AvatarStack(
                members = members,
                size = 30.dp,
                ringColor = Color.Black.copy(alpha = 0.6f),
            )
            AnimatedContent(
                targetState = message,
                transitionSpec = {
                    (fadeIn(tween(200)) + slideInVertically(tween(240)) { it / 2 }) togetherWith
                        (fadeOut(tween(120)) + slideOutVertically(tween(160)) { -it / 2 })
                },
                label = "partyStatusMessage",
            ) { text ->
                if (text != null) {
                    Text(
                        text = text,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            shadow = Shadow(color = Color.Black.copy(alpha = 0.8f), blurRadius = 12f),
                        ),
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}
