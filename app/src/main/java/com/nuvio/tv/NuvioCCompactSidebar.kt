package com.nuvio.tv

// [fork] Nuvio C round 70 SIDEBAR_COMPACT (board 4): the compact Modern sidebar, replacing today's Modern style.
// - Closed: a 44 dp rail of icons in a rounded tile, 12 dp from the left edge, the current page lit. The rail shows
//   only at the top of a page (hero area): it fades out when focus goes down into the rows and comes back at the top
//   (pages report this through NuvioCCompactRail.atTop) or when the sidebar opens (Left from a row's first card).
// - Open: the tile widens to 160 dp with names and the page dims 35%. Rows 33 dp, icons 16 dp, names 12 sp, corners
//   16 dp; the focused row is a white pill with dark text.
// - Motion: 180 ms, GPU only: the tile's width is drawn (drawBehind), names fade with graphicsLayer alpha, nothing in
//   Home is laid out again; no blur.
// Keys and focus are the Modern scaffold's own (MainActivity.ModernSidebarScaffold): this file only draws.

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.foundation.onFocusedBoundsChanged
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Icon
import androidx.tv.material3.Text
import com.nuvio.tv.ui.components.ProfileAvatarCircle

/** Pages say whether focus is at their top (hero area); the closed rail shows only then. */
object NuvioCCompactRail {
    val atTop = mutableStateOf(true)
}

private val CS_RAIL = 44.dp
private val CS_OPEN = 160.dp
private val CS_EDGE = 12.dp
private val CS_ROW = 33.dp
private val CS_ICON = 16.dp
private val CS_PAD = 5.5.dp
private val CS_RADIUS = 16.dp
private val CS_TILE = Color(0xEB16171C)
private const val CS_MS = 180

@Composable
internal fun NuvioCCompactSidebar(
    open: Boolean,
    focusEnabled: Boolean,
    drawerItems: List<DrawerItem>,
    selectedDrawerRoute: String?,
    drawerItemFocusRequesters: Map<String, FocusRequester>,
    onDrawerItemFocused: (Int) -> Unit,
    profileFocusRequester: FocusRequester?,
    onDrawerItemClick: (String) -> Unit,
    activeProfileName: String,
    activeProfileColorHex: String,
    activeProfileAvatarImageUrl: String?,
    showProfileSelector: Boolean,
    onSwitchProfile: () -> Unit,
    modifier: Modifier = Modifier
) {
    val p by animateFloatAsState(if (open) 1f else 0f, tween(if (com.nuvio.tv.NuvioCFeatures.SIDEBAR_COMPACT_V72) 220 else CS_MS, easing = FastOutSlowInEasing), label = "compactOpen")
    val atTop by NuvioCCompactRail.atTop
    val rail by animateFloatAsState(if (open || atTop) 1f else 0f, if (com.nuvio.tv.NuvioCFeatures.SIDEBAR_COMPACT_V72) tween(260, easing = FastOutSlowInEasing) else tween(CS_MS), label = "compactRail") // [fork] round 72: softer
    val hasProfile = showProfileSelector && activeProfileName.isNotEmpty()
    var focusedKey by remember { mutableStateOf<String?>(null) }

    Box(modifier.fillMaxSize()) {
        // page dim 35%, drawn only (no layout change)
        Box(Modifier.fillMaxSize().drawBehind { if (p > 0f) drawRect(Color.Black.copy(alpha = 0.35f * p)) })
        Column(
            Modifier
                .align(Alignment.CenterStart)
                .padding(start = CS_EDGE)
                .width(CS_OPEN)
                .graphicsLayer { alpha = rail; compositingStrategy = CompositingStrategy.ModulateAlpha }
                .drawBehind {
                    val w = CS_RAIL.toPx() + (CS_OPEN.toPx() - CS_RAIL.toPx()) * p
                    drawRoundRect(CS_TILE, size = Size(w, size.height), cornerRadius = CornerRadius(CS_RADIUS.toPx()))
                }
                .padding(vertical = CS_PAD),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            if (hasProfile) {
                CompactRow(
                    key = "profile", label = activeProfileName, lit = false, focused = focusedKey == "profile", p = p, focusEnabled = focusEnabled,
                    requester = profileFocusRequester,
                    leading = { ProfileAvatarCircle(name = activeProfileName, colorHex = activeProfileColorHex, size = 20.dp, avatarImageUrl = activeProfileAvatarImageUrl, imageCrossfade = false) },
                    onFocused = { focusedKey = "profile"; onDrawerItemFocused(drawerItems.size) }, onBlur = { if (focusedKey == "profile") focusedKey = null },
                    onClick = onSwitchProfile
                )
                Box(Modifier.padding(horizontal = 10.dp, vertical = 3.dp).width(CS_RAIL - 20.dp).height(1.dp).background(Color.White.copy(alpha = if (com.nuvio.tv.NuvioCFeatures.SIDEBAR_COMPACT_V71) 0f else 0.14f)))
            }
            drawerItems.forEachIndexed { i, item ->
                val isSettings = item.route == com.nuvio.tv.ui.navigation.Screen.Settings.route && i == drawerItems.lastIndex && drawerItems.size > 1
                if (isSettings) Box(Modifier.padding(horizontal = 10.dp, vertical = 3.dp).width(CS_RAIL - 20.dp).height(1.dp).background(Color.White.copy(alpha = if (com.nuvio.tv.NuvioCFeatures.SIDEBAR_COMPACT_V71) 0f else 0.14f)))
                CompactRow(
                    key = item.route, label = item.label, lit = item.route == selectedDrawerRoute, focused = focusedKey == item.route, p = p, focusEnabled = focusEnabled,
                    requester = drawerItemFocusRequesters[item.route],
                    leading = {
                        when {
                            item.iconRes != null -> Icon(com.nuvio.tv.ui.util.rememberRawSvgPainter(item.iconRes), contentDescription = null, modifier = Modifier.size(CS_ICON))
                            item.icon != null -> Icon(item.icon, contentDescription = null, modifier = Modifier.size(CS_ICON))
                            else -> Spacer(Modifier.size(CS_ICON))
                        }
                    },
                    onFocused = { focusedKey = item.route; onDrawerItemFocused(i) }, onBlur = { if (focusedKey == item.route) focusedKey = null },
                    onClick = { onDrawerItemClick(item.route) }
                )
            }
        }
    }
}

@Composable
private fun CompactRow(
    key: String, label: String, lit: Boolean, focused: Boolean, p: Float, focusEnabled: Boolean,
    requester: FocusRequester?, leading: @Composable () -> Unit,
    onFocused: () -> Unit, onBlur: () -> Unit, onClick: () -> Unit
) {
    val dark = Color(0xFF0D0D0D)
    val v71 = com.nuvio.tv.NuvioCFeatures.SIDEBAR_COMPACT_V71 // [fork] round 71: the Classic sidebar's focus behaviour
    val focusFill = com.nuvio.tv.ui.theme.NuvioTheme.colors.FocusBackground
    val accent = com.nuvio.tv.ui.theme.NuvioTheme.colors.Secondary
    val onAccent = com.nuvio.tv.ui.theme.NuvioTheme.colors.OnSecondary
    val content = if (v71) when {
        focused -> com.nuvio.tv.ui.theme.NuvioTheme.colors.TextPrimary
        lit && p > 0.5f -> onAccent
        lit -> accent
        else -> Color.White.copy(alpha = 0.7f)
    } else when { focused -> dark; lit -> Color.White; else -> Color.White.copy(alpha = 0.7f) }
    Box(
        Modifier
            .padding(horizontal = CS_PAD)
            .fillMaxWidth()
            .height(CS_ROW)
            .focusProperties { canFocus = focusEnabled }
            .then(if (requester != null) Modifier.focusRequester(requester) else Modifier)
            .onFocusChanged { if (it.isFocused) onFocused() else onBlur() }
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onClick)
            .graphicsLayer { if (v71 && !com.nuvio.tv.NuvioCFeatures.SIDEBAR_COMPACT_V72 && focused && p > 0.5f) { scaleX = 1.06f; scaleY = 1.06f } } // [fork] round 72: no grow, so the highlight keeps the tile's curve with an even gap
            .drawBehind {
                // highlight: focused = white pill as wide as the tile; lit page (closed) = a soft square under the icon
                val full = (CS_OPEN - CS_PAD * 2).toPx()
                val rail = (CS_RAIL - CS_PAD * 2).toPx()
                val w = rail + (full - rail) * p
                val r = CornerRadius((CS_RADIUS - CS_PAD).toPx())
                if (v71) {
                    if (focused) drawRoundRect(focusFill, size = Size(w, size.height), cornerRadius = r)
                    else if (lit && p > 0f) drawRoundRect(accent.copy(alpha = p), size = Size(w, size.height), cornerRadius = r)
                } else if (focused) drawRoundRect(Color.White, size = Size(w, size.height), cornerRadius = r)
                else if (lit) drawRoundRect(Color.White.copy(alpha = 0.14f), size = Size(rail, size.height), cornerRadius = r)
            }
    ) {
        Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.width(CS_RAIL - CS_PAD * 2), contentAlignment = Alignment.Center) {
                androidx.compose.runtime.CompositionLocalProvider(androidx.tv.material3.LocalContentColor provides content) { leading() }
            }
            Text(
                label,
                style = androidx.tv.material3.MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp, lineHeight = 15.sp, fontWeight = FontWeight.Medium),
                color = content, maxLines = 1, overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(end = 8.dp).graphicsLayer { alpha = p }
            )
        }
    }
}


/**
 * [fork] round 71 SIDEBAR_COMPACT_V71: pages other than Home. The rail counts as "at the top" while the focused item's top
 * edge is in the upper 42% of the window (filters, the first row, the search field) and hides once focus moves lower.
 */
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
internal fun Modifier.nuvioCCompactRailTracker(): Modifier {
    val heightPx = with(androidx.compose.ui.platform.LocalDensity.current) { androidx.compose.ui.platform.LocalConfiguration.current.screenHeightDp.dp.toPx() }
    androidx.compose.runtime.DisposableEffect(Unit) { onDispose { NuvioCCompactRail.atTop.value = true } }
    return this.onFocusedBoundsChanged { coords: androidx.compose.ui.layout.LayoutCoordinates? ->
        val top = coords?.takeIf { it.isAttached }?.boundsInWindow()?.top
        // [fork] round 72 SIDEBAR_COMPACT_V72: hidden whenever the page holds focus (no threshold, so scrolling can't flip it)
        val atTop = if (com.nuvio.tv.NuvioCFeatures.SIDEBAR_COMPACT_V72) com.nuvio.tv.core.nuvioc.NuvioCRound72Rules.railShown(top != null)
            else com.nuvio.tv.core.nuvioc.NuvioCRound71Rules.railAtTop(top, heightPx)
        if (NuvioCCompactRail.atTop.value != atTop) NuvioCCompactRail.atTop.value = atTop
    }
}
