@file:OptIn(ExperimentalTvMaterial3Api::class)

package com.nuvio.tv.ui.screens.party

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.StopCircle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Card
import androidx.tv.material3.CardDefaults
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Icon
import androidx.tv.material3.Text
import com.nuvio.tv.NuvioCFeatures
import com.nuvio.tv.R
import com.nuvio.tv.core.party.ActiveParty
import com.nuvio.tv.core.party.PartyMedia
import com.nuvio.tv.core.party.PartyMember
import com.nuvio.tv.ui.screens.detail.formatPlaybackTime
import com.nuvio.tv.ui.screens.detail.requestFocusAfterFrames
import com.nuvio.tv.ui.screens.player.NuvioCPanels69
import com.nuvio.tv.ui.screens.player.NuvioCPanels70
import com.nuvio.tv.ui.screens.player.nuvioCPanel70
import com.nuvio.tv.ui.screens.player.nuvioCPanelHeadingStyle
import com.nuvio.tv.ui.theme.NuvioTheme

/**
 * [fork] round 125 PARTY_SLIM_125 (board 2 of canvas "Nuvio C: Round 125"): 290 dp instead of 447, as tall as its content up to
 * the other panels' height. The seats stand in the heading beside the code, a person is one 36 dp line with the state on the
 * right, Invite and Leave share a line. The phone chat note moved into the Invite window. Same callbacks and dialogs as round 89.
 */
internal object NuvioCParty125 {
    val on: Boolean get() = NuvioCFeatures.PARTY_SLIM_125 && NuvioCParty89.on
    private val WIDTH = 290.dp // on screen
    val LINE = 36.dp
    /** Side room for a focused tile's grow and ring. */
    val ROOM = 7.dp

    /** The card: [WIDTH] on screen, whatever the panels' scale does to a given size. */
    fun card(): Modifier {
        val k = NuvioCPanels69.real(1.dp).value
        return Modifier.nuvioCPanel70(WIDTH / k, maxHeight = NuvioCPanels69.real(NuvioCPanels70.FRAME_H), frame = false)
    }
}

@Composable
internal fun NuvioCPartyContent125(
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
    val first = remember { FocusRequester() }
    LaunchedEffect(Unit) { first.requestFocusAfterFrames() }
    var confirmSwitch by remember { mutableStateOf(false) }
    var confirmEnd by remember { mutableStateOf(false) }
    var inviting by remember { mutableStateOf(false) }
    var memberToRemove by remember { mutableStateOf<PartyMember?>(null) }
    val open = party.members.size < party.maxMembers
    val elsewhere = playerMedia.key != party.media.key
    // what the panel opens on: getting back in step, else Invite, else Leave
    val opensOn = when { behindMs != null -> 0; elsewhere -> 1; open -> 2; else -> 3 }
    fun at(i: Int) = if (opensOn == i) Modifier.focusRequester(first) else Modifier

    Column(Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth().padding(start = NuvioCParty125.ROOM, end = NuvioCParty125.ROOM, top = 2.dp).height(18.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.party_title).uppercase(), style = nuvioCPanelHeadingStyle(), maxLines = 1, softWrap = false)
            Text(
                stringResource(R.string.nuvio_c_party_seats_125, party.members.size, party.maxMembers), fontSize = NuvioCPanels70.DETAIL_SP,
                color = NuvioCParty89.DIM, maxLines = 1, softWrap = false, modifier = Modifier.padding(start = 8.dp).weight(1f)
            )
            if (party.connected) Text(NuvioCParty89.spaced(party.code), fontSize = 13.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.5.sp, color = Color.White, maxLines = 1, softWrap = false)
            else {
                PulsingDot()
                Text(stringResource(R.string.party_reconnecting), fontSize = NuvioCPanels70.DETAIL_SP, color = Color.White, maxLines = 1, modifier = Modifier.padding(start = 6.dp))
            }
        }
        val scroll = rememberScrollState()
        Column(
            Modifier.weight(1f, fill = false).fillMaxWidth()
                .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                .drawWithContent {
                    drawContent()
                    if (scroll.canScrollForward) { // the panels' "more below" fade
                        val from = (1f - 32.dp.toPx() / size.height).coerceIn(0f, 1f)
                        drawRect(Brush.verticalGradient(0f to Color.Black, from to Color.Black, 1f to Color.Black.copy(alpha = 0.15f)), blendMode = BlendMode.DstIn)
                    }
                }
                .verticalScroll(scroll).padding(vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (behindMs != null) Tile125(onCatchUp, at(0)) {
                Name125(stringResource(R.string.party_catch_up)); State125(stringResource(R.string.party_behind, formatPlaybackTime(behindMs)), BEHIND)
            }
            if (elsewhere) {
                Tile125(onWatchWithParty, at(1), tall = true) {
                    Column(Modifier.weight(1f)) {
                        Text(stringResource(R.string.party_watch_with_party), fontSize = NuvioCPanels70.TITLE_SP, fontWeight = FontWeight.SemiBold, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(party.media.displayTitle(), fontSize = NuvioCPanels70.DETAIL_SP, color = NuvioCParty89.DIM, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                if (party.isHost) Tile125({ confirmSwitch = true }) { Name125(stringResource(R.string.party_switch, playerMedia.displayTitle())) }
            }
            party.members.forEach { member ->
                val self = member.id == party.memberId
                val behind = if (self) behindMs else party.behindMs(member)
                val canRemove = party.isHost && !self
                Tile125(if (canRemove) ({ memberToRemove = member }) else null, start = 7.dp) {
                    PartyAvatar(member = member, size = 23.dp, presence = party.presenceState(member), ringColor = NuvioCParty89.RING)
                    Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                        Text(member.displayName, fontSize = NuvioCPanels70.TITLE_SP, fontWeight = FontWeight.SemiBold, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                        if (member.id == party.hostMemberId) Text(stringResource(R.string.party_host).uppercase(), fontSize = 9.5.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.7.sp, color = NuvioTheme.colors.Secondary, maxLines = 1, softWrap = false, modifier = Modifier.padding(start = 6.dp))
                        else if (self) Text("(${stringResource(R.string.party_you)})", fontSize = NuvioCPanels70.DETAIL_SP, color = NuvioCParty89.DIM, maxLines = 1, softWrap = false, modifier = Modifier.padding(start = 5.dp))
                    }
                    if (behind != null) State125(stringResource(R.string.party_behind, formatPlaybackTime(behind)), BEHIND) else State125(stringResource(party.statusRes(member)), NuvioCParty89.DIM)
                    if (canRemove) Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.nuvio_c_party_remove_125, member.displayName), tint = NuvioCParty89.DIM, modifier = Modifier.size(14.dp))
                }
            }
            Row(Modifier.fillMaxWidth().padding(horizontal = NuvioCParty125.ROOM), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (open) Tile125({ inviting = true }, at(2).weight(1f), room = 0.dp, centred = true) { Label125(Icons.Rounded.Add, stringResource(R.string.nuvio_c_party_invite_125)) }
                Tile125(onLeave, at(3).weight(1f), room = 0.dp, centred = true) { Label125(Icons.AutoMirrored.Rounded.Logout, stringResource(R.string.nuvio_c_party_leave_125)) }
            }
            if (party.isHost && party.members.size > 1) Tile125({ confirmEnd = true }, centred = true) { Label125(Icons.Rounded.StopCircle, stringResource(R.string.party_end)) }
            if (party.isHost) {
                val on = stringResource(R.string.nuvio_c_party_on); val off = stringResource(R.string.nuvio_c_party_off)
                Tile125({ onHostOnlyChange(!party.hostOnly) }) { Name125(stringResource(R.string.party_host_only_title)); PartySwitch105(party.hostOnly, if (party.hostOnly) on else off) }
                Tile125({ onSharingChange(!party.sharing) }, tall = party.sharing && !canShareStream) {
                    Column(Modifier.weight(1f)) {
                        Text(stringResource(R.string.party_share_title), fontSize = NuvioCPanels70.TITLE_SP, fontWeight = FontWeight.Medium, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        if (party.sharing && !canShareStream) Text(stringResource(R.string.party_share_unavailable), fontSize = NuvioCPanels70.DETAIL_SP, color = NuvioCParty89.DIM, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    PartySwitch105(party.sharing, if (party.sharing) on else off)
                }
            } else if (party.hostOnly) Text(
                stringResource(R.string.party_host_only_note), fontSize = NuvioCPanels70.DETAIL_SP, color = NuvioCParty89.DIM,
                modifier = Modifier.padding(horizontal = NuvioCParty125.ROOM + 4.dp)
            )
        }
    }

    if (confirmSwitch) ConfirmDialog(
        title = stringResource(R.string.party_switch_title), message = stringResource(R.string.party_switch_message, playerMedia.displayTitle()),
        confirmLabel = stringResource(R.string.party_switch_confirm), onConfirm = { confirmSwitch = false; onSwitchParty() }, onDismiss = { confirmSwitch = false },
    )
    if (confirmEnd) ConfirmDialog(
        title = stringResource(R.string.party_end_title), message = stringResource(R.string.party_end_message),
        confirmLabel = stringResource(R.string.party_end), onConfirm = { confirmEnd = false; onEnd() }, onDismiss = { confirmEnd = false },
    )
    memberToRemove?.let { member ->
        ConfirmDialog(
            title = stringResource(R.string.party_remove_title, member.displayName), message = stringResource(R.string.party_remove_message),
            confirmLabel = stringResource(R.string.party_remove), onConfirm = { memberToRemove = null; onRemove(member) }, onDismiss = { memberToRemove = null },
        )
    }
    if (inviting) InviteDialog(code = party.code, link = party.inviteLink, onDismiss = { inviting = false })
}

private val BEHIND = Color(0xFFF0B45C)

@Composable
private fun RowScope.Name125(text: String) = Text(text, fontSize = NuvioCPanels70.TITLE_SP, fontWeight = FontWeight.Medium, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))

@Composable
private fun State125(text: String, color: Color) = Text(text, fontSize = 11.sp, color = color, maxLines = 1, softWrap = false)

@Composable
private fun Label125(icon: ImageVector, text: String) {
    Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(15.dp))
    Text(text, fontSize = NuvioCPanels70.TITLE_SP, fontWeight = FontWeight.SemiBold, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
}

/** One line of the panel; without [onClick] it takes no focus. */
@Composable
private fun Tile125(
    onClick: (() -> Unit)?, modifier: Modifier = Modifier, tall: Boolean = false, room: Dp = NuvioCParty125.ROOM, start: Dp = 11.dp, centred: Boolean = false,
    content: @Composable RowScope.() -> Unit
) {
    val outer = modifier.padding(horizontal = room).fillMaxWidth()
    val inner = Modifier.fillMaxWidth().height(if (tall) 46.dp else NuvioCParty125.LINE).padding(start = start, end = 11.dp)
    val gaps = if (centred) Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally) else Arrangement.spacedBy(8.dp)
    if (onClick == null) { Row(outer.background(NuvioCPanels70.TILE, NuvioCPanels70.TILE_SHAPE).then(inner), gaps, Alignment.CenterVertically, content); return }
    Card(
        onClick = onClick, modifier = outer,
        colors = CardDefaults.colors(containerColor = NuvioCPanels70.TILE, focusedContainerColor = NuvioCPanels70.focusFill),
        shape = CardDefaults.shape(NuvioCPanels70.TILE_SHAPE), border = CardDefaults.border(focusedBorder = NuvioCPanels70.focusBorder()),
        scale = CardDefaults.scale(focusedScale = NuvioCPanels70.GROW, pressedScale = NuvioCPanels70.GROW)
    ) { Row(inner, gaps, Alignment.CenterVertically, content) }
}
