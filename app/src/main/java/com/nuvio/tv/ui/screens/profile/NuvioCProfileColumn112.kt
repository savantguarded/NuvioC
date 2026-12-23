package com.nuvio.tv.ui.screens.profile

import android.view.KeyEvent as AndroidKeyEvent
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.nuvio.tv.NuvioCFeatures
import com.nuvio.tv.R
import com.nuvio.tv.core.nuvioc.NuvioCRound112Rules
import com.nuvio.tv.core.nuvioc.NuvioCRound114Rules
import com.nuvio.tv.domain.model.AppTheme
import com.nuvio.tv.domain.model.UserProfile
import com.nuvio.tv.ui.components.FocusMarqueeText
import com.nuvio.tv.ui.components.ProfileAvatarCircle
import com.nuvio.tv.ui.theme.NuvioFocusRingStyle
import com.nuvio.tv.ui.theme.NuvioTheme
import com.nuvio.tv.ui.theme.ThemeColors
import com.nuvio.tv.ui.theme.createFocusRingStyle
import com.nuvio.tv.ui.util.rememberLongPressKeyTracker

// [fork] Nuvio C round 112 PROFILE_PILL_112: choosing a profile. The profiles stand down the left; one see-through pill sits
// behind the one you are on and glides to the next, taking the width of its name. Where everything stands follows one
// number (which profile the pill is at), read only while drawing, so moving lays nothing out again. No live blur: it is what
// made the TV stutter elsewhere.

private const val GLIDE_MS = 280
private val GLIDE = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)
private const val REST = 0.78f

/** Every size on the page. [lift] and [drop] place the name and "Signed in" around the pill's middle. */
private class Sizes(
    val step: Dp, val pill: Dp, val rest: Dp, val circle: Dp, val circleX: Dp, val nameX: Dp, val nameMax: Dp, val rowW: Dp,
    val name: Int, val nameLine: Dp, val small: Int, val lift: Float, val drop: Float, val badge: Float, val top: Dp
)
private val R112 = Sizes(58.dp, 74.dp, 52.dp, 54.dp, 10.dp, 79.dp, 220.dp, 320.dp, 21, 26.dp, 12, 8f, 13f, 0.72f, 14.dp)
/** [fork] round 114 PROFILE_BIG_114: about a quarter larger; from six rows on they stand a little closer, so all of them fit. */
private val R114 = Sizes(72.dp, 92.dp, 72.dp, 68.dp, 12.dp, 97.dp, 289.dp, 420.dp, 26, 32.dp, 13, 9f, 15.5f, 0.9f, 10.dp)
private val R114_CLOSE = Sizes(63.dp, 92.dp, 63.dp, 68.dp, 12.dp, 97.dp, 289.dp, 420.dp, 26, 32.dp, 13, 9f, 15.5f, 0.9f, 10.dp)
private fun sizes(rows: Int) = if (!NuvioCFeatures.PROFILE_BIG_114) R112 else if (rows >= 6) R114_CLOSE else R114

/** 1 on the pill's own row, 0 a row away. */
private fun near(i: Int, at: Float): Float = (1f - kotlin.math.abs(i - at)).coerceIn(0f, 1f)

/** How far below its fixed place (a step each) row [i]'s middle stands: rows under the pill make room for it. */
private fun Sizes.sink(i: Int, at: Float): Float = rest.value / 2 + (pill.value - rest.value) * ((i - at).coerceIn(0f, 1f) + near(i, at) / 2)

@Composable
internal fun NuvioCProfileColumn112(
    profiles: List<UserProfile>,
    activeProfileId: Int,
    isManagementMode: Boolean,
    enabled: Boolean,
    canAddProfile: Boolean,
    avatarImageUrlsById: Map<String, String>,
    profileThemes: Map<Int, AppTheme>,
    requesters: List<FocusRequester>,
    start: Int,
    onMoved: (Int) -> Unit,
    onProfileFocused: (UserProfile?) -> Unit,
    onProfileSelected: (UserProfile) -> Unit,
    onProfileLongPress: (UserProfile) -> Unit,
    onAddProfileClick: () -> Unit
) {
    val intro = LocalNuvioCProfileIntro.current
    val total = profiles.size + if (canAddProfile) 1 else 0
    if (total == 0) return
    var on by remember(total) { mutableIntStateOf(start.coerceIn(0, total - 1)) }
    val z = sizes(total)
    val at = animateFloatAsState(on.toFloat(), tween(GLIDE_MS, easing = GLIDE), label = "profilePillAt")
    val measurer = rememberTextMeasurer()
    val style = MaterialTheme.typography.labelLarge.copy(fontSize = z.name.sp, lineHeight = z.nameLine.value.sp, fontWeight = FontWeight.SemiBold)
    val add = stringResource(R.string.profile_add_new)
    val density = LocalDensity.current
    val widths = remember(profiles, add, style, density) {
        List(total) { i ->
            val name = with(density) { measurer.measure(profiles.getOrNull(i)?.name ?: add, style, maxLines = 1).size.width.toDp().value }
            if (NuvioCFeatures.PROFILE_BIG_114) NuvioCRound114Rules.pill(name) else NuvioCRound112Rules.pill(name)
        }
    }
    val width = animateFloatAsState(widths[on.coerceIn(0, widths.lastIndex)], tween(GLIDE_MS, easing = GLIDE), label = "profilePillWidth")

    Box(Modifier.verticalScroll(rememberScrollState()).padding(top = z.top, bottom = 20.dp).offset(x = (-4).dp)) {
        Box(
            Modifier.matchParentSize().nuvioCProfileIntroItem(intro, on).drawBehind {
                val size = Size(width.value.dp.toPx(), z.pill.toPx())
                val from = Offset(0f, at.value * z.step.toPx())
                val round = CornerRadius(size.height / 2)
                drawRoundRect(Color.White.copy(alpha = 0.14f), from, size, round)
                val line = 1.dp.toPx()
                drawRoundRect(Color.White.copy(alpha = 0.24f), from + Offset(line / 2, line / 2), Size(size.width - line, size.height - line), round, Stroke(line))
            }
        )
        Column {
            for (i in 0 until total) {
                val p = profiles.getOrNull(i)
                val used = p != null && !isManagementMode && p.id == activeProfileId
                Row112(
                    z, i == total - 1, enabled, requesters[i], Modifier.nuvioCProfileIntroItem(intro, i),
                    onFocused = { on = i; onMoved(i); onProfileFocused(p) },
                    onClick = { if (p != null) onProfileSelected(p) else onAddProfileClick() },
                    onHold = p?.let { { onProfileLongPress(it) } }
                ) {
                    if (p != null) Picture(z, p, p.avatarUrl?.takeIf { it.isNotBlank() } ?: p.avatarId?.let(avatarImageUrlsById::get), profileThemes[p.id], i, at, used)
                    else Plus(z, i, at)
                    Name(z, p?.name ?: add, if (used) stringResource(R.string.nuvio_c_profile_signed_in) else null, style, i, at, on == i)
                }
            }
        }
    }
}

@Composable
private fun Row112(
    z: Sizes, last: Boolean, enabled: Boolean, requester: FocusRequester, modifier: Modifier,
    onFocused: () -> Unit, onClick: () -> Unit, onHold: (() -> Unit)?, content: @Composable () -> Unit
) {
    val held = remember { booleanArrayOf(false) }
    val keys = rememberLongPressKeyTracker()
    val source = remember { MutableInteractionSource() }
    Box(
        modifier.width(z.rowW).height(if (last) z.pill + 6.dp else z.step) // the last one keeps the pill's whole height on screen
            .focusRequester(requester).focusProperties { canFocus = enabled }
            .onFocusChanged { if (it.isFocused) onFocused() }
            .onPreviewKeyEvent { e ->
                val hold = onHold ?: return@onPreviewKeyEvent false
                val n = e.nativeKeyEvent
                if (n.action == AndroidKeyEvent.ACTION_DOWN && n.repeatCount == 0) held[0] = false
                if (n.action == AndroidKeyEvent.ACTION_DOWN && n.keyCode == AndroidKeyEvent.KEYCODE_MENU) { held[0] = true; hold(); return@onPreviewKeyEvent true }
                if (keys.handle(n, ::isProfileSelectKey) { held[0] = true; hold() }) {
                    if (n.action == AndroidKeyEvent.ACTION_UP) held[0] = false
                    return@onPreviewKeyEvent true
                }
                if (n.action == AndroidKeyEvent.ACTION_UP && held[0] && (isProfileSelectKey(n.keyCode) || n.keyCode == AndroidKeyEvent.KEYCODE_MENU)) { held[0] = false; return@onPreviewKeyEvent true }
                false
            }
            .clickable(interactionSource = source, indication = null, enabled = enabled, onClick = onClick)
            .semantics { role = Role.Button }
    ) { content() }
}

/** The circle: smaller at rest, full size with its ring and glow in the pill. */
@Composable
private fun Circle(z: Sizes, i: Int, at: androidx.compose.runtime.State<Float>, ring: NuvioFocusRingStyle, glow: Color?, content: @Composable () -> Unit) {
    Box(
        Modifier.offset(x = z.circleX).size(z.circle)
            .graphicsLayer {
                translationY = z.sink(i, at.value).dp.toPx() - size.height / 2
                val s = REST + (1f - REST) * near(i, at.value)
                scaleX = s; scaleY = s
                clip = false
            }
            .then(if (glow != null) Modifier.nuvioCProfileGlow(glow, z.circle + 8.dp) { near(i, at.value) } else Modifier)
            .drawBehind {
                val k = near(i, at.value)
                if (k > 0.01f) drawCircle(ring.brush(), radius = size.width / 2 + 3.dp.toPx(), style = Stroke(2.dp.toPx()), alpha = k)
            },
        contentAlignment = Alignment.Center
    ) { content() }
}

@Composable
private fun Picture(z: Sizes, p: UserProfile, url: String?, theme: AppTheme?, i: Int, at: androidx.compose.runtime.State<Float>, used: Boolean) {
    val own = remember(theme) { theme?.let { createFocusRingStyle(ThemeColors.getColorPalette(it)) } }
    val glow = remember(p.avatarColorHex) { parseProfileColor(p.avatarColorHex) }
    Circle(z, i, at, own ?: NuvioTheme.focusRing, glow) {
        ProfileAvatarCircle(name = p.name, colorHex = p.avatarColorHex, size = z.circle, avatarImageUrl = url, nuvioCDecodeSize = z.circle)
        val spot = nuvioCProfileBadgeOffset(z.circle)
        val check by animateFloatAsState(if (used) 1f else 0f, tween(140), label = "profileCheck112")
        NuvioCProfileInUseBadge(Modifier.offset(x = spot, y = spot).graphicsLayer { alpha = check; scaleX = z.badge; scaleY = z.badge })
        if (LocalNuvioCManageMode.current) NuvioCProfileEditBadge(Modifier.offset(x = spot, y = spot).graphicsLayer { alpha = near(i, at.value); scaleX = z.badge; scaleY = z.badge })
    }
}

@Composable
private fun Plus(z: Sizes, i: Int, at: androidx.compose.runtime.State<Float>) {
    Circle(z, i, at, NuvioTheme.focusRing, null) {
        Box(Modifier.size(z.circle).background(Color.White.copy(alpha = 0.10f), CircleShape), contentAlignment = Alignment.Center) {
            Icon(Icons.Default.Add, contentDescription = null, tint = Color.White.copy(alpha = 0.9f), modifier = Modifier.size(z.circle * 0.44f))
        }
    }
}

/** The name, and "Signed in" under the one in use while the pill is on it. A long name is cut, and slides while it is focused. */
@Composable
private fun Name(z: Sizes, name: String, under: String?, style: TextStyle, i: Int, at: androidx.compose.runtime.State<Float>, here: Boolean) {
    val lift = if (under != null) z.lift else 0f
    Box(
        Modifier.offset(x = z.nameX).widthIn(max = z.nameMax).height(z.nameLine).graphicsLayer {
            val k = near(i, at.value)
            translationY = (z.sink(i, at.value) - lift * k).dp.toPx() - size.height / 2
            val s = 0.76f + 0.24f * k
            scaleX = s; scaleY = s
            alpha = 0.78f + 0.22f * k
            transformOrigin = TransformOrigin(0f, 0.5f)
        },
        contentAlignment = Alignment.CenterStart
    ) { FocusMarqueeText(name, here, style, color = NuvioTheme.colors.TextPrimary) }
    if (under != null) Text(
        under, style = style.copy(fontSize = z.small.sp, lineHeight = (z.small + 4).sp, fontWeight = FontWeight.Medium), color = Color.White.copy(alpha = 0.7f), maxLines = 1,
        modifier = Modifier.offset(x = z.nameX).graphicsLayer {
            val k = near(i, at.value)
            translationY = (z.sink(i, at.value) + z.drop).dp.toPx() - size.height / 2
            alpha = ((k - 0.5f) * 2f).coerceIn(0f, 1f)
        }
    )
}
