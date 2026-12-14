package com.nuvio.tv

// [fork] Nuvio C round 69 SIDEBAR_FADE (board 14c, design A "fade from the left"). The third Sidebar style.
// - Closed: nothing on screen. Open: a dark fade over the page from the left edge (page colour #08080A at 94% at 0%,
//   88% at 18%, 62% at 30%, 25% at 40%, clear by 48%), drawn once per size with drawWithCache and a dithered paint.
//   No blur, no box; the page never moves or resizes.
// - One vertical cluster centred on the screen height: profile, the pages, then Settings 18 dp further down. Rows 40 dp,
//   icon 22 dp, name 14 sp SemiBold, cluster 160 dp wide, 30 dp from the left edge. Unfocused names 62% white with a
//   soft text shadow; the focused name dark on one shared white pill.
// - Open: layer 0 -> 1 in 200 ms (cubic 0.2, 0.8, 0.2, 1); each item slides 16 dp -> 0 and fades in over 200 ms, 15 ms
//   apart. Close: items 120 ms ease-in (no stagger), the layer 150 ms ease-in 40 ms later.
// - The pill moves with graphicsLayer.translationY on a light spring; a held Up / Down (key repeat) snaps it.
// - Smoothness: only graphicsLayer alpha / translation change during motion, ModulateAlpha for fades, the cluster is
//   composed once (after Home settles) and kept built while hidden (alpha 0, not focusable).
// Keys and focus are the Modern scaffold's own (MainActivity.ModernSidebarScaffold): this file only draws.

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Icon
import androidx.tv.material3.Text
import com.nuvio.tv.core.nuvioc.NuvioCRound69Rules
import com.nuvio.tv.ui.components.ProfileAvatarCircle
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

// [fork] round 83 FADE_COMPACT_83: sizes from NuvioCRound83Rules.fadeSizes (off = the values below in brackets)
private val FADE_ROW get() = com.nuvio.tv.core.nuvioc.NuvioCRound83Rules.fadeSizes().rowDp.dp // (40 dp)
private val FADE_SETTINGS_GAP = 18.dp
private val FADE_WIDTH = 160.dp
// [fork] round 74 FADE_NAMES_74: page names 16 sp (was 14), profile name 18 sp (was 16)
private val FADE_PAGE_SP: Int get() = com.nuvio.tv.core.nuvioc.NuvioCRound83Rules.fadeSizes().pageSp
private val FADE_PROFILE_SP: Int get() = com.nuvio.tv.core.nuvioc.NuvioCRound83Rules.fadeSizes().profileSp
private val FADE_START = 30.dp
private val FADE_ICON get() = com.nuvio.tv.core.nuvioc.NuvioCRound83Rules.fadeSizes().iconDp.dp // (22 dp)
private val FADE_SLIDE = 16.dp
private val FADE_PAGE = Color(0xFF08080A)
private val FadeOpenEasing = CubicBezierEasing(0.2f, 0.8f, 0.2f, 1f)
// [fork] round 70 SIDEBAR_FADE_V70 (board 3): Profile row taller with a 38 dp avatar and a 16 sp name; a 1 dp hairline
// (14% white) block above the pages and inside the gap above Settings; names in the app font, medium weight.
private val FADE_PROFILE_ROW_70 get() = com.nuvio.tv.core.nuvioc.NuvioCRound83Rules.fadeSizes().profileRowDp.dp // (54 dp)
private val FADE_HAIR_BLOCK_70 = 13.dp
private val FADE_AVATAR_70 get() = com.nuvio.tv.core.nuvioc.NuvioCRound83Rules.fadeSizes().avatarDp.dp // (38 dp)

@Composable
internal fun NuvioCFadeSidebar(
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
    // composed once Home has settled (or at once when opened before that), then kept built while hidden
    var built by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { delay(1_200); built = true }
    if (open) built = true
    if (!built) return

    val density = LocalDensity.current
    val v70 = NuvioCFeatures.SIDEBAR_FADE_V70 // [fork] round 70: see FADE_70 below
    val v71 = v70 && NuvioCFeatures.SIDEBAR_FADE_V71 // [fork] round 71: Classic focus behaviour, no lines
    val v72 = v71 && NuvioCFeatures.SIDEBAR_FADE_V72 // [fork] round 72: room between page rows, eased glide
    val layer = remember { Animatable(0f) }
    val openClock = remember { Animatable(0f) } // ms since the open began (stagger timeline)
    val closeP = remember { Animatable(0f) } // 0..1 while closing
    val settings = drawerItems.lastOrNull()?.takeIf { it.route == com.nuvio.tv.ui.navigation.Screen.Settings.route && drawerItems.size > 1 }
    val pages = if (settings != null) drawerItems.dropLast(1) else drawerItems
    val hasProfile = showProfileSelector && activeProfileName.isNotEmpty()
    val slots = (if (hasProfile) 1 else 0) + pages.size + (if (settings != null) 1 else 0)
    val openTotal = NuvioCRound69Rules.fadeOpenTotalMs(slots)

    LaunchedEffect(open) {
        if (open) {
            traceBegin("NuvioC sidebar open")
            closeP.snapTo(0f)
            coroutineScope {
                launch { layer.animateTo(1f, tween(NuvioCRound69Rules.FADE_LAYER_IN_MS, easing = FadeOpenEasing)) }
                launch { openClock.snapTo(0f); openClock.animateTo(openTotal.toFloat(), tween(openTotal, easing = LinearEasing)) }
            }
            traceEnd("NuvioC sidebar open")
        } else if (layer.value > 0f || openClock.value > 0f) {
            traceBegin("NuvioC sidebar close")
            coroutineScope {
                launch { closeP.animateTo(1f, tween(NuvioCRound69Rules.FADE_ITEMS_OUT_MS, easing = FastOutLinearInEasing)) }
                launch {
                    delay(NuvioCRound69Rules.FADE_LAYER_OUT_DELAY_MS)
                    layer.animateTo(0f, tween(NuvioCRound69Rules.FADE_LAYER_OUT_MS, easing = FastOutLinearInEasing))
                }
            }
            openClock.snapTo(0f)
            traceEnd("NuvioC sidebar close")
        }
    }

    Box(modifier.fillMaxSize()) {
        // the fade layer: built once per size, dithered, alpha only
        Box(
            Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = layer.value; compositingStrategy = CompositingStrategy.ModulateAlpha }
                .drawWithCache {
                    val stops = if (v70 && NuvioCFeatures.FADE_COMPACT_83) com.nuvio.tv.core.nuvioc.NuvioCRound83Rules.FADE_STOPS_83 // round 83: darker still
                        else if (v70) com.nuvio.tv.core.nuvioc.NuvioCRound70Rules.FADE_STOPS_70 else NuvioCRound69Rules.FADE_STOPS // round 70: darker
                    val r = (FADE_PAGE.red * 255f).toInt(); val g = (FADE_PAGE.green * 255f).toInt(); val b = (FADE_PAGE.blue * 255f).toInt()
                    val paint = android.graphics.Paint().apply {
                        isDither = true
                        shader = android.graphics.LinearGradient(
                            0f, 0f, size.width, 0f,
                            stops.map { android.graphics.Color.argb((it.second * 255f + 0.5f).toInt(), r, g, b) }.toIntArray(),
                            stops.map { it.first }.toFloatArray(),
                            android.graphics.Shader.TileMode.CLAMP
                        )
                    }
                    val w = size.width * stops.last().first
                    onDrawBehind { drawIntoCanvas { it.nativeCanvas.drawRect(0f, 0f, w, size.height, paint) } }
                }
        )

        var focusedSlot by remember { mutableIntStateOf(-1) }
        var repeating by remember { mutableStateOf(false) }
        val pillY = remember { Animatable(0f) }
        val rowPx = with(density) { FADE_ROW.toPx() }
        val gapPx = with(density) { FADE_SETTINGS_GAP.toPx() }
        val profilePx = with(density) { FADE_PROFILE_ROW_70.toPx() }
        val hairPx = with(density) { FADE_HAIR_BLOCK_70.toPx() }
        val pageGapPx = with(density) { com.nuvio.tv.core.nuvioc.NuvioCRound83Rules.fadeSizes().pageGapDp.dp.toPx() } // [fork] round 72; round 83 size
        val settingsSlot = if (settings != null) slots - 1 else -1
        // round 70: the first placement after opening is tracked by its own flag (Profile sits at 0, so "pillY == 0"
        // made Profile -> Home snap instead of travel)
        var placed by remember { mutableStateOf(false) }
        LaunchedEffect(open) { if (!open) placed = false }
        LaunchedEffect(focusedSlot) {
            if (focusedSlot < 0) return@LaunchedEffect
            if (v70) {
                val target = if (v72) com.nuvio.tv.core.nuvioc.NuvioCRound72Rules.fadeSlotY(focusedSlot, hasProfile, settingsSlot, rowPx, profilePx, hairPx, gapPx, pageGapPx)
                    else com.nuvio.tv.core.nuvioc.NuvioCRound70Rules.fadeSlotY70(focusedSlot, hasProfile, settingsSlot, rowPx, profilePx, hairPx, gapPx)
                val snap = com.nuvio.tv.core.nuvioc.NuvioCRound70Rules.fadeSnap(!placed, repeating)
                placed = true
                // [fork] round 72: one eased glide (about a fifth of a second) instead of the springy hop
                if (snap) pillY.snapTo(target) else if (v72) pillY.animateTo(target, tween(220, easing = androidx.compose.animation.core.FastOutSlowInEasing))
                else pillY.animateTo(target, spring(dampingRatio = 0.9f, stiffness = Spring.StiffnessMediumLow))
                return@LaunchedEffect
            }
            val target = NuvioCRound69Rules.fadeSlotY(focusedSlot, settingsSlot, rowPx, gapPx)
            if (repeating || pillY.value == 0f && focusedSlot != 0) pillY.snapTo(target)
            else pillY.animateTo(target, spring(dampingRatio = 0.9f, stiffness = Spring.StiffnessMediumLow))
        }
        val pillOnProfile = v70 && hasProfile && focusedSlot == 0
        val pillH = if (pillOnProfile) FADE_PROFILE_ROW_70 else FADE_ROW
        val accent = com.nuvio.tv.ui.theme.NuvioTheme.colors.Secondary
        val onAccent = com.nuvio.tv.ui.theme.NuvioTheme.colors.OnSecondary
        val slideMax = with(density) { FADE_SLIDE.toPx() }

        Box(
            Modifier
                .align(Alignment.CenterStart)
                .padding(start = FADE_START)
                .width(FADE_WIDTH)
                .onPreviewKeyEvent { e -> repeating = e.nativeKeyEvent.repeatCount > 0; false }
        ) {
            // the one shared highlight pill
            Box(
                Modifier
                    .width(FADE_WIDTH)
                    .height(pillH)
                    .graphicsLayer {
                        translationY = pillY.value
                        alpha = (if (focusedSlot >= 0 && !(v71 && NuvioCFeatures.SIDEBAR_FADE_FOCUS_73)) 1f else 0f) * layer.value // [fork] round 73: rows draw their own highlight
                        if (v71) { scaleX = 1.06f; scaleY = 1.06f } // [fork] round 71: grows with the focused row
                        compositingStrategy = CompositingStrategy.ModulateAlpha
                    }
                    .background(if (v71) com.nuvio.tv.ui.theme.NuvioTheme.colors.FocusBackground else if (pillOnProfile) accent else Color.White, RoundedCornerShape(50))
            )
            if (v70) {
                // round 70: the light names, then the same cluster in dark drawn only inside the highlight's shape, so the
                // name's colour follows the highlight exactly (no colour animation, no grey flash)
                FadeCluster70(hasProfile, pages, settings, focusEnabled, openClock, closeP, slideMax, activeProfileName, activeProfileColorHex, activeProfileAvatarImageUrl,
                    drawerItemFocusRequesters, profileFocusRequester, dark = null,
                    onFocusedSlot = { s, idx -> focusedSlot = s; onDrawerItemFocused(idx) }, onBlurSlot = { s -> if (focusedSlot == s) focusedSlot = -1 },
                    onSwitchProfile = onSwitchProfile, onDrawerItemClick = onDrawerItemClick, drawerCount = drawerItems.size,
                    v71 = v71, selectedRoute = selectedDrawerRoute, focusedSlot = focusedSlot)
                if (!v71) Box(
                    Modifier.graphicsLayer { alpha = (if (focusedSlot >= 0) 1f else 0f) }
                        .drawWithContent {
                            val h = (if (pillOnProfile) FADE_PROFILE_ROW_70 else FADE_ROW).toPx()
                            val path = androidx.compose.ui.graphics.Path().apply {
                                addRoundRect(androidx.compose.ui.geometry.RoundRect(0f, pillY.value, size.width, pillY.value + h, androidx.compose.ui.geometry.CornerRadius(h / 2f, h / 2f)))
                            }
                            clipPath(path) { this@drawWithContent.drawContent() }
                        }
                ) {
                    FadeCluster70(hasProfile, pages, settings, focusEnabled, openClock, closeP, slideMax, activeProfileName, activeProfileColorHex, activeProfileAvatarImageUrl,
                        drawerItemFocusRequesters, profileFocusRequester, dark = if (pillOnProfile) onAccent else Color(0xFF111114),
                        onFocusedSlot = { _, _ -> }, onBlurSlot = { }, onSwitchProfile = { }, onDrawerItemClick = { }, drawerCount = drawerItems.size)
                }
            } else Column {
                var slot = 0
                if (hasProfile) {
                    val s = slot++
                    FadeRow(
                        index = s, focused = focusedSlot == s, focusEnabled = focusEnabled, openClock = openClock, closeP = closeP, slideMax = slideMax,
                        label = activeProfileName,
                        leading = {
                            ProfileAvatarCircle(name = activeProfileName, colorHex = activeProfileColorHex, size = FADE_ICON, avatarImageUrl = activeProfileAvatarImageUrl, imageCrossfade = false)
                        },
                        requester = profileFocusRequester,
                        onFocused = { focusedSlot = s; onDrawerItemFocused(drawerItems.size) },
                        onBlur = { if (focusedSlot == s) focusedSlot = -1 },
                        onClick = onSwitchProfile
                    )
                }
                pages.forEachIndexed { i, item ->
                    val s = slot++
                    FadeRow(
                        index = s, focused = focusedSlot == s, focusEnabled = focusEnabled, openClock = openClock, closeP = closeP, slideMax = slideMax,
                        label = item.label, leading = { FadeIcon(item) },
                        requester = drawerItemFocusRequesters[item.route],
                        onFocused = { focusedSlot = s; onDrawerItemFocused(i) },
                        onBlur = { if (focusedSlot == s) focusedSlot = -1 },
                        onClick = { onDrawerItemClick(item.route) }
                    )
                }
                if (settings != null) {
                    Spacer(Modifier.height(FADE_SETTINGS_GAP))
                    val s = slot
                    FadeRow(
                        index = s, focused = focusedSlot == s, focusEnabled = focusEnabled, openClock = openClock, closeP = closeP, slideMax = slideMax,
                        label = settings.label, leading = { FadeIcon(settings) },
                        requester = drawerItemFocusRequesters[settings.route],
                        onFocused = { focusedSlot = s; onDrawerItemFocused(drawerItems.lastIndex) },
                        onBlur = { if (focusedSlot == s) focusedSlot = -1 },
                        onClick = { onDrawerItemClick(settings.route) }
                    )
                }
            }
        }
    }
}

/**
 * [fork] round 70: the cluster (profile, hairline, pages, gap with hairline, Settings). [dark] = null draws the light,
 * focusable cluster; a colour draws the dark copy (not focusable, no clicks) that is shown inside the highlight only.
 */
@Composable
private fun FadeCluster70(
    hasProfile: Boolean, pages: List<DrawerItem>, settings: DrawerItem?, focusEnabled: Boolean,
    openClock: Animatable<Float, *>, closeP: Animatable<Float, *>, slideMax: Float,
    profileName: String, profileColorHex: String, profileAvatar: String?,
    requesters: Map<String, FocusRequester>, profileRequester: FocusRequester?, dark: Color?,
    onFocusedSlot: (Int, Int) -> Unit, onBlurSlot: (Int) -> Unit, onSwitchProfile: () -> Unit, onDrawerItemClick: (String) -> Unit, drawerCount: Int,
    v71: Boolean = false, selectedRoute: String? = null, focusedSlot: Int = -1
) {
    // [fork] round 71: with v71 the hair blocks are spacing only, no lines (they showed while the sidebar was closed)
    val hair = @Composable { h: androidx.compose.ui.unit.Dp ->
        Box(Modifier.width(FADE_WIDTH).height(h), contentAlignment = Alignment.Center) {
            if (dark == null && !v71) Box(Modifier.padding(horizontal = 14.dp).fillMaxWidth().height(1.dp).background(Color.White.copy(alpha = 0.14f)))
        }
    }
    Column {
        var slot = 0
        if (hasProfile) {
            val s = slot++
            FadeRow70(s, FADE_PROFILE_ROW_70, FADE_PROFILE_SP, focusEnabled && dark == null, openClock, closeP, slideMax, profileName, dark,
                leading = { ProfileAvatarCircle(name = profileName, colorHex = profileColorHex, size = FADE_AVATAR_70, avatarImageUrl = profileAvatar, imageCrossfade = false) },
                requester = if (dark == null) profileRequester else null,
                onFocused = { onFocusedSlot(s, drawerCount) }, onBlur = { onBlurSlot(s) }, onClick = onSwitchProfile,
                v71 = v71, focused = focusedSlot == s)
            hair(FADE_HAIR_BLOCK_70)
        }
        pages.forEachIndexed { i, item ->
            if (i > 0 && v71 && NuvioCFeatures.SIDEBAR_FADE_V72) Spacer(Modifier.height(com.nuvio.tv.core.nuvioc.NuvioCRound83Rules.fadeSizes().pageGapDp.dp)) // [fork] round 72; round 83 size
            val s = slot++
            FadeRow70(s, FADE_ROW, FADE_PAGE_SP, focusEnabled && dark == null, openClock, closeP, slideMax, item.label, dark,
                leading = { FadeIcon(item) }, requester = if (dark == null) requesters[item.route] else null,
                onFocused = { onFocusedSlot(s, i) }, onBlur = { onBlurSlot(s) }, onClick = { onDrawerItemClick(item.route) },
                v71 = v71, selected = item.route == selectedRoute, focused = focusedSlot == s)
        }
        if (settings != null) {
            hair(FADE_SETTINGS_GAP)
            val s = slot
            FadeRow70(s, FADE_ROW, FADE_PAGE_SP, focusEnabled && dark == null, openClock, closeP, slideMax, settings.label, dark,
                leading = { FadeIcon(settings) }, requester = if (dark == null) requesters[settings.route] else null,
                onFocused = { onFocusedSlot(s, drawerCount - 1) }, onBlur = { onBlurSlot(s) }, onClick = { onDrawerItemClick(settings.route) },
                v71 = v71, selected = settings.route == selectedRoute, focused = focusedSlot == s)
        }
    }
}

@Composable
private fun FadeRow70(
    index: Int, height: androidx.compose.ui.unit.Dp, nameSp: Int, focusable: Boolean,
    openClock: Animatable<Float, *>, closeP: Animatable<Float, *>, slideMax: Float,
    label: String, dark: Color?, leading: @Composable () -> Unit, requester: FocusRequester?,
    onFocused: () -> Unit, onBlur: () -> Unit, onClick: () -> Unit,
    v71: Boolean = false, selected: Boolean = false, focused: Boolean = false
) {
    // [fork] round 71: the Classic sidebar's behaviour: focused = focus tint (the shared pill) + white name + grow;
    // the current page filled with the accent and its name in the accent's ink
    val selFill = v71 && selected && !focused
    val color = if (v71) when {
        focused -> com.nuvio.tv.ui.theme.NuvioTheme.colors.TextPrimary
        selected -> com.nuvio.tv.ui.theme.NuvioTheme.colors.OnSecondary
        else -> Color.White.copy(alpha = 0.62f)
    } else dark ?: Color.White.copy(alpha = 0.62f)
    val accentFill = com.nuvio.tv.ui.theme.NuvioTheme.colors.Secondary
    // [fork] round 73 SIDEBAR_FADE_FOCUS_73: every row draws its own highlight with the Classic sidebar's animations
    // (colour on official's default spring, grow on its fast tween), so the tint and the grow arrive together; no
    // shared gliding highlight that a fast scroll outran
    val v73 = v71 && dark == null && NuvioCFeatures.SIDEBAR_FADE_FOCUS_73
    val rowFill by animateColorAsState(
        when { !v73 -> Color.Transparent; focused -> com.nuvio.tv.ui.theme.NuvioTheme.colors.FocusBackground; selected -> accentFill; else -> Color.Transparent },
        label = "fadeRowFill73"
    )
    val rowScale by androidx.compose.animation.core.animateFloatAsState(
        if (v73 && focused) 1.06f else 1f,
        animationSpec = tween(com.nuvio.tv.ui.theme.NuvioMotion.tokens.durations.fast, easing = com.nuvio.tv.ui.theme.NuvioMotion.tokens.easings.standard),
        label = "fadeRowScale73"
    )
    val style = androidx.tv.material3.MaterialTheme.typography.bodyMedium.copy( // the app font
        fontSize = nameSp.sp, lineHeight = (nameSp + 4).sp, fontWeight = FontWeight.Medium,
        shadow = if (dark != null || selFill) null else Shadow(Color.Black.copy(alpha = 0.6f), Offset(0f, 1f), 6f)
    )
    Row(
        Modifier
            .width(FADE_WIDTH)
            .height(height)
            .graphicsLayer {
                val p = NuvioCRound69Rules.fadeItemProgress(index, openClock.value, closeP.value)
                alpha = p
                translationX = (1f - p) * slideMax
                if (v73) { scaleX = rowScale; scaleY = rowScale } else if (v71 && focused) { scaleX = 1.06f; scaleY = 1.06f }
                compositingStrategy = CompositingStrategy.ModulateAlpha
            }
            .then(if (v73) Modifier.background(rowFill, RoundedCornerShape(50)) else if (selFill) Modifier.background(accentFill, RoundedCornerShape(50)) else Modifier)
            .then(if (dark == null) Modifier
                .focusProperties { canFocus = focusable }
                .then(if (requester != null) Modifier.focusRequester(requester) else Modifier)
                .onFocusChanged { if (it.isFocused) onFocused() else onBlur() }
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onClick)
            else Modifier.focusProperties { canFocus = false })
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        androidx.compose.runtime.CompositionLocalProvider(androidx.tv.material3.LocalContentColor provides color) { leading() }
        Text(label, style = style, color = color, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.fillMaxWidth())
    }
}

@Composable
private fun FadeIcon(item: DrawerItem) {
    when {
        item.iconRes != null -> Icon(com.nuvio.tv.ui.util.rememberRawSvgPainter(item.iconRes), contentDescription = null, modifier = Modifier.size(FADE_ICON)) // raw SVGs, like the Modern panel (painterResource crashed on them)
        item.icon != null -> Icon(item.icon, contentDescription = null, modifier = Modifier.size(FADE_ICON))
        else -> Spacer(Modifier.size(FADE_ICON))
    }
}

@Composable
private fun FadeRow(
    index: Int,
    focused: Boolean,
    focusEnabled: Boolean,
    openClock: Animatable<Float, *>,
    closeP: Animatable<Float, *>,
    slideMax: Float,
    label: String,
    leading: @Composable () -> Unit,
    requester: FocusRequester?,
    onFocused: () -> Unit,
    onBlur: () -> Unit,
    onClick: () -> Unit
) {
    val nameColor by animateColorAsState(
        if (focused) Color(0xFF111114) else Color.White.copy(alpha = 0.62f), tween(120), label = "fadeName"
    )
    val style = TextStyle(
        fontSize = 14.sp, lineHeight = 18.sp, fontWeight = FontWeight.SemiBold,
        shadow = if (focused) null else Shadow(Color.Black.copy(alpha = 0.6f), Offset(0f, 1f), 6f)
    )
    Row(
        Modifier
            .width(FADE_WIDTH)
            .height(FADE_ROW)
            .graphicsLayer {
                val p = NuvioCRound69Rules.fadeItemProgress(index, openClock.value, closeP.value)
                alpha = p
                translationX = (1f - p) * slideMax
                compositingStrategy = CompositingStrategy.ModulateAlpha
            }
            .focusProperties { canFocus = focusEnabled }
            .then(if (requester != null) Modifier.focusRequester(requester) else Modifier)
            .onFocusChanged { if (it.isFocused) onFocused() else onBlur() }
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onClick)
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        androidx.compose.runtime.CompositionLocalProvider(androidx.tv.material3.LocalContentColor provides nameColor) { leading() }
        Text(label, style = style, color = nameColor, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.fillMaxWidth())
    }
}

private fun traceBegin(name: String) {
    if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) runCatching { android.os.Trace.beginAsyncSection(name, 69) }
}

private fun traceEnd(name: String) {
    if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) runCatching { android.os.Trace.endAsyncSection(name, 69) }
}
