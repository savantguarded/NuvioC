@file:OptIn(ExperimentalTvMaterial3Api::class)

package com.nuvio.tv.ui.components

// [fork] Nuvio C round 131 WINDOWS_131 (canvas "Nuvio C: Settings", boards 3 and 4): one look for every pop-up and every list you put
// in order. A row or button is a quiet card with 12 dp corners; focus is the accent ring and a lighter fill, and nothing grows, so
// nothing reaches past the window's edge. The dialogs keep their own code: they take [WindowButton131] for the TV library's Button by
// their import, and it is that Button outside a window.

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Reorder
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Border
import androidx.tv.material3.Button
import androidx.tv.material3.ButtonBorder
import androidx.tv.material3.ButtonColors
import androidx.tv.material3.ButtonDefaults
import androidx.tv.material3.ButtonGlow
import androidx.tv.material3.ButtonScale
import androidx.tv.material3.ButtonShape
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import com.nuvio.tv.NuvioCFeatures
import com.nuvio.tv.ui.theme.NuvioTheme

internal val WindowShape131 = RoundedCornerShape(12.dp)

/** True inside a pop-up. */
internal val LocalWindow131 = staticCompositionLocalOf { false }

/** What stands behind a focused row in a window. */
@Composable
@ReadOnlyComposable
internal fun windowFill131(): Color = lerp(NuvioTheme.colors.BackgroundCard, Color.White, 0.09f)

// for the windows official draws by hand: our value with the switch, theirs without
@Composable @ReadOnlyComposable internal fun windowGround131(theirs: Color): Color = if (NuvioCFeatures.WINDOWS_131) NuvioTheme.colors.BackgroundElevated else theirs
@Composable @ReadOnlyComposable internal fun windowRow131(theirs: Color): Color = if (NuvioCFeatures.WINDOWS_131) NuvioTheme.colors.BackgroundCard else theirs
@Composable @ReadOnlyComposable internal fun windowFocus131(theirs: Color): Color = if (NuvioCFeatures.WINDOWS_131) windowFill131() else theirs
@Composable @ReadOnlyComposable internal fun windowInk131(theirs: Color): Color = if (NuvioCFeatures.WINDOWS_131) NuvioTheme.colors.TextPrimary else theirs
internal fun windowGrow131(theirs: Float): Float = if (NuvioCFeatures.WINDOWS_131) 1f else theirs

/** The hairline round a window drawn by hand. */
@Composable
internal fun Modifier.windowEdge131(): Modifier =
    if (NuvioCFeatures.WINDOWS_131) this.border(NuvioTheme.spacing.hairline, NuvioTheme.colors.Border, RoundedCornerShape(NuvioTheme.radii.xl)) else this

/** Marks what is inside as a pop-up. */
@Composable
internal fun InWindow131(content: @Composable () -> Unit) = CompositionLocalProvider(
    LocalWindow131 provides true, com.nuvio.tv.ui.screens.settings.LocalPanels132 provides null, content = content // round 132: the page behind draws no panels here
)

/** The TV library's Button; inside a pop-up it wears the one look, whatever colours it was given. */
@Composable
fun WindowButton131(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onLongClick: (() -> Unit)? = null,
    enabled: Boolean = true,
    scale: ButtonScale = ButtonDefaults.scale(),
    glow: ButtonGlow = ButtonDefaults.glow(),
    shape: ButtonShape = ButtonDefaults.shape(),
    colors: ButtonColors = ButtonDefaults.colors(),
    border: ButtonBorder = ButtonDefaults.border(),
    contentPadding: PaddingValues = ButtonDefaults.ContentPadding,
    content: @Composable RowScope.() -> Unit
) {
    val ours = NuvioCFeatures.WINDOWS_131 && LocalWindow131.current
    if (!ours) {
        Button(onClick = onClick, modifier = modifier, onLongClick = onLongClick, enabled = enabled, scale = scale, glow = glow, shape = shape, colors = colors, border = border, contentPadding = contentPadding, content = content)
        return
    }
    val ink = NuvioTheme.colors.TextPrimary
    val row = NuvioTheme.colors.BackgroundCard
    Button(
        onClick = onClick, modifier = modifier, onLongClick = onLongClick, enabled = enabled, content = content,
        scale = ButtonDefaults.scale(focusedScale = 1f, pressedScale = 1f),
        shape = ButtonDefaults.shape(shape = WindowShape131),
        colors = ButtonDefaults.colors(
            containerColor = row, contentColor = ink, focusedContainerColor = windowFill131(), focusedContentColor = ink, pressedContainerColor = windowFill131(), pressedContentColor = ink,
            disabledContainerColor = row.copy(alpha = 0.5f), disabledContentColor = ink.copy(alpha = 0.4f)
        ),
        border = ButtonDefaults.border(focusedBorder = Border(NuvioTheme.focusRing.border(2.dp), shape = WindowShape131)),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 9.dp)
    )
}

internal object MenuIcons131 {
    val info get() = Icons.Outlined.Info
    val list get() = Icons.AutoMirrored.Filled.List
    val again get() = Icons.Default.Refresh
    val check get() = Icons.Default.Check
    val hide get() = Icons.Default.VisibilityOff
    val remove get() = Icons.Default.Close
    val add get() = Icons.Default.Add
}

/** The small picture before a menu row's words. */
@Composable
internal fun MenuIcon131(icon: ImageVector) {
    if (!NuvioCFeatures.WINDOWS_131) return
    Icon(icon, contentDescription = null, modifier = Modifier.size(17.dp))
    Spacer(Modifier.width(11.dp))
}

/**
 * One row of a list you put in order (board 4): name, switch, handle. OK on the handle picks the row up, OK drops it, Back returns it;
 * the list around it does the moving. [on] null = nothing to switch, [always] says why.
 */
@Composable
internal fun ReorderRow131(
    name: String,
    lifted: Boolean,
    onMove: () -> Unit,
    moveLabel: String,
    modifier: Modifier = Modifier,
    note: String? = null,
    on: Boolean? = null,
    always: String? = null,
    enabled: Boolean = true,
    canMove: Boolean = true,
    dim: Boolean = false,
    locked: Boolean = false,
    switchLabel: String = name,
    onTurn: () -> Unit = {},
    mover: FocusRequester? = null,
    extra: @Composable RowScope.() -> Unit = {}
) {
    val ring = if (lifted) Modifier.border(NuvioTheme.focusRing.border(2.dp), WindowShape131) else Modifier
    Row(
        modifier.fillMaxWidth().heightIn(min = 44.dp).graphicsLayer { alpha = if (dim) 0.62f else 1f }.clip(WindowShape131)
            .background(if (lifted) windowFill131() else NuvioTheme.colors.BackgroundElevated).then(ring).padding(start = 18.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Column(Modifier.weight(1f)) {
            Text(name, style = MaterialTheme.typography.bodyLarge, color = if (on == false || !enabled) NuvioTheme.colors.TextSecondary else NuvioTheme.colors.TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (!note.isNullOrEmpty()) Text(note, style = MaterialTheme.typography.bodySmall, color = NuvioTheme.colors.TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        if (always != null) Text(always, style = MaterialTheme.typography.bodySmall, color = NuvioTheme.colors.TextTertiary, maxLines = 1)
        if (on != null) ReorderKey131(onClick = { if (!lifted && !dim) onTurn() }, enabled = enabled, modifier = Modifier.semantics { role = Role.Switch; contentDescription = switchLabel; toggleableState = if (on) ToggleableState.On else ToggleableState.Off }) {
            com.nuvio.tv.ui.screens.settings.SettingsTogglePill(checked = on, enabled = enabled)
        }
        extra()
        ReorderKey131(
            onClick = onMove, enabled = lifted || locked || canMove, filled = lifted,
            modifier = Modifier.semantics { contentDescription = moveLabel }.then(if (mover != null) Modifier.focusRequester(mover) else Modifier)
        ) { Icon(if (locked) Icons.Rounded.Lock else Icons.Default.Reorder, contentDescription = null, modifier = Modifier.size(20.dp)) }
    }
}

/** A key on such a row: the switch, the handle, Edit, Delete. */
@Composable
internal fun ReorderKey131(onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true, filled: Boolean = false, content: @Composable () -> Unit) {
    val shape = RoundedCornerShape(10.dp)
    val ring = Border(NuvioTheme.focusRing.border(2.dp), shape = shape)
    Surface(
        onClick = onClick, modifier = modifier, enabled = enabled,
        shape = ClickableSurfaceDefaults.shape(shape), scale = ClickableSurfaceDefaults.scale(focusedScale = 1f, pressedScale = 1f),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = if (filled) NuvioTheme.colors.Secondary else Color.Transparent, contentColor = if (filled) NuvioTheme.colors.OnSecondary else NuvioTheme.colors.TextSecondary,
            focusedContainerColor = if (filled) NuvioTheme.colors.Secondary else windowFill131(), focusedContentColor = if (filled) NuvioTheme.colors.OnSecondary else NuvioTheme.colors.TextPrimary,
            pressedContainerColor = if (filled) NuvioTheme.colors.Secondary else windowFill131(), pressedContentColor = if (filled) NuvioTheme.colors.OnSecondary else NuvioTheme.colors.TextPrimary,
            disabledContainerColor = Color.Transparent, disabledContentColor = NuvioTheme.colors.TextTertiary
        ),
        border = ClickableSurfaceDefaults.border(focusedBorder = ring, focusedDisabledBorder = tvReorderDisabledFocusBorder(shape))
    ) { Box(Modifier.padding(horizontal = 9.dp, vertical = 7.dp), contentAlignment = Alignment.Center) { content() } }
}
