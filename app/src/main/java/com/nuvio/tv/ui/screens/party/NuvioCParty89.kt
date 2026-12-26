@file:OptIn(ExperimentalTvMaterial3Api::class)

package com.nuvio.tv.ui.screens.party

import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Card
import androidx.tv.material3.CardDefaults
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Icon
import androidx.tv.material3.Text
import com.nuvio.tv.R
import com.nuvio.tv.core.party.ActiveParty
import com.nuvio.tv.core.party.PartyMedia
import com.nuvio.tv.core.party.PartyMember
import com.nuvio.tv.ui.screens.detail.formatPlaybackTime
import com.nuvio.tv.ui.screens.detail.requestFocusAfterFrames
import com.nuvio.tv.ui.screens.player.NuvioCPanels70
import com.nuvio.tv.ui.screens.player.nuvioCPanelHeadingStyle

/**
 * [fork] round 89 PARTY_PANEL_89 (owner's option A, canvas "Nuvio C: Round 89"): the Modern Watch Party panel in the
 * look of Subtitles / Sources. The code sits in the heading line, a seats line under it, then people, Invite and
 * Leave as 44 dp tiles (accent ring on focus), host switches as tiles. Three people, Invite and Leave fit the 320 dp
 * frame; anything more scrolls with the panels' bottom fade. Same callbacks and dialogs as the official content.
 */
internal object NuvioCParty89 {
    val on: Boolean get() = com.nuvio.tv.NuvioCFeatures.PARTY_PANEL_89 && NuvioCPanels70.on

    /** "QGLGTJ" -> "QGL GTJ": two groups read faster from the sofa. */
    fun spaced(code: String): String = com.nuvio.tv.core.nuvioc.NuvioCRound89Rules.spacedCode(code)

    /** The tile colour over the panel card, for avatar rings. */
    val RING = Color(0xFF09090C)
    val SEAT_ON = Color(0xFF5B7CF0)
    val DIM = Color.White.copy(alpha = 0.62f)
}

@Composable
internal fun NuvioCPartyContent89(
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
    // Exactly one tile carries the opening focus: the first one drawn that can take it.
    var firstUsed = false
    fun take(): FocusRequester? = if (firstUsed) null else { firstUsed = true; first }

    Column(Modifier.fillMaxSize()) {
        // Heading line: WATCH PARTY left, CODE QGL GTJ right (or Reconnecting while the link is down).
        Row(
            Modifier.fillMaxWidth().padding(start = 4.dp, end = 4.dp, top = 2.dp).height(18.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(stringResource(R.string.party_title).uppercase(), style = nuvioCPanelHeadingStyle(), modifier = Modifier.weight(1f))
            if (party.connected) {
                Text(stringResource(R.string.nuvio_c_party_code).uppercase(), style = nuvioCPanelHeadingStyle())
                Text(
                    NuvioCParty89.spaced(party.code), fontSize = 13.sp, fontWeight = FontWeight.Bold,
                    letterSpacing = 3.sp, color = Color.White, maxLines = 1, modifier = Modifier.padding(start = 6.dp)
                )
            } else {
                PulsingDot()
                Text(
                    stringResource(R.string.party_reconnecting), fontSize = NuvioCPanels70.DETAIL_SP, color = Color.White,
                    modifier = Modifier.padding(start = 6.dp)
                )
            }
        }
        // Seats line with the small seat bars.
        Row(
            Modifier.fillMaxWidth().padding(start = 4.dp, end = 4.dp, top = 6.dp, bottom = 2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                stringResource(R.string.party_seats, party.members.size, party.maxMembers),
                fontSize = NuvioCPanels70.DETAIL_SP, color = NuvioCParty89.DIM, modifier = Modifier.weight(1f)
            )
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                repeat(party.maxMembers.coerceIn(0, 12)) { i ->
                    Box(
                        Modifier.size(width = 14.dp, height = 4.dp)
                            .background(if (i < party.members.size) (if (com.nuvio.tv.NuvioCFeatures.PARTY_TOGGLES_105) com.nuvio.tv.ui.theme.NuvioTheme.colors.Secondary else NuvioCParty89.SEAT_ON) else Color.White.copy(alpha = 0.2f), RoundedCornerShape(2.dp))
                    )
                }
            }
        }
        val scroll = rememberScrollState()
        Column(
            Modifier.weight(1f).fillMaxWidth()
                .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                .drawWithContent {
                    drawContent()
                    if (scroll.canScrollForward) { // the panels' "more below" fade
                        val from = (1f - 40.dp.toPx() / size.height).coerceIn(0f, 1f)
                        drawRect(Brush.verticalGradient(0f to Color.Black, from to Color.Black, 1f to Color.Black.copy(alpha = 0.15f)), blendMode = BlendMode.DstIn)
                    }
                }
                .verticalScroll(scroll)
                .padding(vertical = NuvioCPanels70.LIST_PAD),
            verticalArrangement = Arrangement.spacedBy(NuvioCPanels70.GAP)
        ) {
            if (behindMs != null) {
                PartyTile89(
                    title = stringResource(R.string.party_catch_up),
                    detail = stringResource(R.string.party_behind_title, formatPlaybackTime(behindMs)),
                    onClick = onCatchUp, focusRequester = take()
                )
            }
            if (playerMedia.key != party.media.key) {
                PartyTile89(
                    title = stringResource(R.string.party_watch_with_party),
                    detail = stringResource(R.string.party_now_watching, party.media.displayTitle()),
                    onClick = onWatchWithParty, focusRequester = take()
                )
                if (party.isHost) PartyTile89(
                    title = stringResource(R.string.party_switch, playerMedia.displayTitle()),
                    onClick = { confirmSwitch = true }
                )
            }
            party.members.forEach { member ->
                val self = member.id == party.memberId
                val behind = if (self) behindMs else party.behindMs(member)
                val status = if (behind != null) stringResource(R.string.party_behind, formatPlaybackTime(behind)) else stringResource(party.statusRes(member))
                val canRemove = party.isHost && !self
                PartyTile89(
                    title = member.displayName,
                    titleSuffix = if (self) "(${stringResource(R.string.party_you)})" else null,
                    badge = if (member.id == party.hostMemberId) stringResource(R.string.party_host).uppercase() else null,
                    detail = status,
                    leading = { PartyAvatar(member = member, size = 28.dp, presence = party.presenceState(member), ringColor = NuvioCParty89.RING) },
                    trailingIcon = if (canRemove) Icons.Rounded.Close else null,
                    onClick = if (canRemove) ({ memberToRemove = member }) else null,
                    focusRequester = if (canRemove) take() else null
                )
            }
            if (party.members.size < party.maxMembers) {
                PartyTile89(
                    title = stringResource(R.string.party_open_seat),
                    value = stringResource(R.string.nuvio_c_party_invite_hint),
                    leading = { OpenSeat(size = 28.dp) },
                    onClick = { inviting = true }, focusRequester = take()
                )
            }
            PartyTile89(title = stringResource(R.string.party_leave), icon = Icons.AutoMirrored.Rounded.Logout, onClick = onLeave, focusRequester = take())
            if (party.isHost && party.members.size > 1) {
                PartyTile89(title = stringResource(R.string.party_end), icon = Icons.Rounded.StopCircle, onClick = { confirmEnd = true })
            }
            if (party.isHost) {
                val on = stringResource(R.string.nuvio_c_party_on)
                val off = stringResource(R.string.nuvio_c_party_off)
                PartyTile89(
                    title = stringResource(R.string.party_host_only_title),
                    value = if (party.hostOnly) on else off, toggle = party.hostOnly,
                    onClick = { onHostOnlyChange(!party.hostOnly) }
                )
                PartyTile89(
                    title = stringResource(R.string.party_share_title),
                    detail = if (party.sharing && !canShareStream) stringResource(R.string.party_share_unavailable) else null,
                    value = if (party.sharing) on else off, toggle = party.sharing,
                    onClick = { onSharingChange(!party.sharing) }
                )
            } else if (party.hostOnly) {
                Text(
                    stringResource(R.string.party_host_only_note), fontSize = NuvioCPanels70.DETAIL_SP, color = NuvioCParty89.DIM,
                    modifier = Modifier.padding(horizontal = 4.dp + NuvioCPanels70.ROOM)
                )
            }
            Text(
                stringResource(R.string.party_phone_chat_note), fontSize = NuvioCPanels70.DETAIL_SP,
                color = Color.White.copy(alpha = 0.5f), modifier = Modifier.padding(horizontal = 4.dp + NuvioCPanels70.ROOM)
            )
        }
    }

    if (confirmSwitch) ConfirmDialog(
        title = stringResource(R.string.party_switch_title),
        message = stringResource(R.string.party_switch_message, playerMedia.displayTitle()),
        confirmLabel = stringResource(R.string.party_switch_confirm),
        onConfirm = { confirmSwitch = false; onSwitchParty() },
        onDismiss = { confirmSwitch = false },
    )
    if (confirmEnd) ConfirmDialog(
        title = stringResource(R.string.party_end_title),
        message = stringResource(R.string.party_end_message),
        confirmLabel = stringResource(R.string.party_end),
        onConfirm = { confirmEnd = false; onEnd() },
        onDismiss = { confirmEnd = false },
    )
    memberToRemove?.let { member ->
        ConfirmDialog(
            title = stringResource(R.string.party_remove_title, member.displayName),
            message = stringResource(R.string.party_remove_message),
            confirmLabel = stringResource(R.string.party_remove),
            onConfirm = { memberToRemove = null; onRemove(member) },
            onDismiss = { memberToRemove = null },
        )
    }
    if (inviting) InviteDialog(code = party.code, link = party.inviteLink, onDismiss = { inviting = false })
}

/** [fork] round 105 PARTY_TOGGLES_105: the settings switch at panel size, accent when on. */
@Composable
internal fun PartySwitch105(on: Boolean, label: String) {
    val accent = com.nuvio.tv.ui.theme.NuvioTheme.colors.Secondary
    val place by androidx.compose.animation.core.animateFloatAsState(if (on) 1f else 0f, androidx.compose.animation.core.tween(140), label = "partySwitch")
    val off = Color(0xFF3A3A40)
    androidx.compose.foundation.Canvas(Modifier.size(width = 36.dp, height = 20.dp).semantics { contentDescription = label }) {
        val r = size.height / 2f
        drawRoundRect(androidx.compose.ui.graphics.lerp(off, accent, place), cornerRadius = androidx.compose.ui.geometry.CornerRadius(r, r))
        val knob = r - 2.dp.toPx()
        drawCircle(Color.White, radius = knob, center = androidx.compose.ui.geometry.Offset(r + (size.width - 2 * r) * place, r))
    }
}

/** One 44 dp party tile: the panels' tile, ring and grow when it can be pressed; a plain tile when it can't. */
@Composable
private fun PartyTile89(
    title: String,
    onClick: (() -> Unit)?,
    focusRequester: FocusRequester? = null,
    detail: String? = null,
    titleSuffix: String? = null,
    badge: String? = null,
    value: String? = null,
    toggle: Boolean? = null, // [fork] round 105 PARTY_TOGGLES_105: a switch in place of the On / Off text
    icon: ImageVector? = null,
    trailingIcon: ImageVector? = null,
    leading: (@Composable () -> Unit)? = null,
) {
    var focused by remember { mutableStateOf(false) }
    val fg = if (focused) NuvioCPanels70.ink else Color.White
    val content: @Composable RowScope.() -> Unit = {
        if (leading != null) leading()
        if (icon != null) Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(16.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    title, fontSize = NuvioCPanels70.TITLE_SP, fontWeight = FontWeight.SemiBold, color = fg, maxLines = 1,
                    overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false)
                )
                if (titleSuffix != null) Text(
                    " $titleSuffix", fontSize = NuvioCPanels70.TITLE_SP, fontWeight = FontWeight.Medium,
                    color = fg.copy(alpha = 0.6f), maxLines = 1
                )
                if (badge != null) Text(
                    badge, fontSize = if (com.nuvio.tv.NuvioCFeatures.PANEL_TAGS_105) 10.sp else 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp,
                    color = if (com.nuvio.tv.NuvioCFeatures.PARTY_TOGGLES_105) com.nuvio.tv.ui.theme.NuvioTheme.colors.Secondary else Color(0xFF8FB3FF), maxLines = 1, modifier = Modifier.padding(start = 6.dp)
                )
            }
            if (!detail.isNullOrBlank()) Text(
                detail, fontSize = NuvioCPanels70.DETAIL_SP, color = fg.copy(alpha = 0.62f), maxLines = 1,
                overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 2.dp)
            )
        }
        if (toggle != null && com.nuvio.tv.NuvioCFeatures.PARTY_TOGGLES_105) PartySwitch105(on = toggle, label = value.orEmpty())
        else if (value != null) Text(value, fontSize = NuvioCPanels70.DETAIL_SP, color = fg.copy(alpha = 0.62f), maxLines = 1)
        if (trailingIcon != null) Icon(trailingIcon, contentDescription = null, tint = fg.copy(alpha = 0.62f), modifier = Modifier.size(16.dp))
    }
    val rowModifier = Modifier.fillMaxWidth().height(44.dp).padding(horizontal = 12.dp)
    val outer = Modifier.padding(horizontal = NuvioCPanels70.ROOM).fillMaxWidth()
    if (onClick == null) {
        Row(
            outer.background(NuvioCPanels70.TILE, NuvioCPanels70.TILE_SHAPE).then(rowModifier),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            content = content
        )
        return
    }
    Card(
        onClick = onClick,
        modifier = outer
            .then(if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier)
            .onFocusChanged { focused = it.isFocused },
        colors = CardDefaults.colors(containerColor = NuvioCPanels70.TILE, focusedContainerColor = NuvioCPanels70.focusFill),
        shape = CardDefaults.shape(NuvioCPanels70.TILE_SHAPE),
        border = CardDefaults.border(focusedBorder = NuvioCPanels70.focusBorder()),
        scale = CardDefaults.scale(focusedScale = NuvioCPanels70.GROW, pressedScale = NuvioCPanels70.GROW),
    ) {
        Row(rowModifier, horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically, content = content)
    }
}

/**
 * [fork] round 89 PARTY_PILL_89 (owner's option A): the top-centre party pill in the panels' look (card fill and
 * border), 24 dp avatars, "Watch party", a dot and one status line. No news: green dot, "All in sync". News
 * (waiting, behind, reconnecting, someone paused): amber dot and the news in place of the status, same box.
 */
@Composable
internal fun NuvioCPartyPill89(
    visible: Boolean,
    members: List<PartyMember>,
    message: String?,
    modifier: Modifier = Modifier,
    selfId: String? = null,
) {
    // [fork] round 99 PARTY_NAMES_99: tell the message spot whether the pill is on screen, so it can sit under it
    if (com.nuvio.tv.NuvioCFeatures.PARTY_NAMES_99) {
        androidx.compose.runtime.SideEffect { com.nuvio.tv.ui.screens.player.NuvioCPartyPillSpot99.shown = visible }
        androidx.compose.runtime.DisposableEffect(Unit) { onDispose { com.nuvio.tv.ui.screens.player.NuvioCPartyPillSpot99.shown = false } }
    }
    androidx.compose.animation.AnimatedVisibility(
        visible = visible,
        enter = androidx.compose.animation.fadeIn(),
        exit = androidx.compose.animation.fadeOut(),
        modifier = modifier,
    ) {
        val shape = RoundedCornerShape(50)
        Row(
            Modifier
                .background(com.nuvio.tv.ui.screens.player.NuvioCPanels69.FILL, shape)
                .border(1.dp, com.nuvio.tv.ui.screens.player.NuvioCPanels69.BORDER, shape)
                .animateContentSize()
                .height(40.dp)
                .padding(start = 8.dp, end = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AvatarStack(members = members, size = 24.dp, ringColor = com.nuvio.tv.ui.screens.player.NuvioCPanels69.FILL)
            if (com.nuvio.tv.NuvioCFeatures.PARTY_NAMES_99) {
                // [fork] round 99: up to two full names (others first, then you), "+N" for the rest
                val pick = com.nuvio.tv.core.nuvioc.NuvioCRound99Rules.pillNames(members.map { it.id to it.displayName }, selfId)
                if (pick.names.isNotEmpty() || pick.extra > 0) Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                    pick.names.forEachIndexed { i, name ->
                        Text(
                            if (i < pick.names.lastIndex) "$name," else name, fontSize = 12.sp, fontWeight = FontWeight.SemiBold,
                            color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.widthIn(max = 150.dp),
                        )
                    }
                    if (pick.extra > 0) Text("+${pick.extra}", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = Color.White.copy(alpha = 0.7f), maxLines = 1)
                } else Text(stringResource(R.string.party_title), fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = Color.White, maxLines = 1)
            } else Text(stringResource(R.string.party_title), fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = Color.White, maxLines = 1)
            Box(Modifier.size(width = 1.dp, height = 14.dp).background(Color.White.copy(alpha = 0.2f)))
            Box(Modifier.size(7.dp).background(if (message == null) Color(0xFF4ADE80) else Color(0xFFF0A640), RoundedCornerShape(50)))
            androidx.compose.animation.AnimatedContent(
                targetState = message,
                transitionSpec = {
                    androidx.compose.animation.fadeIn(androidx.compose.animation.core.tween(200)) togetherWith
                        androidx.compose.animation.fadeOut(androidx.compose.animation.core.tween(120))
                },
                label = "partyPill89",
            ) { text ->
                Text(
                    text ?: stringResource(R.string.nuvio_c_party_in_sync), fontSize = 12.sp,
                    color = Color.White.copy(alpha = 0.85f), maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
