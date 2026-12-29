@file:OptIn(ExperimentalTvMaterial3Api::class)

package com.nuvio.tv.ui.screens.detail

// [fork] Nuvio C round 133 EPISODE_MENU_133 (canvas "Nuvio C: Round 133", board 8): what holding OK on an episode opens, in the look of the
// other pop-ups: one panel, rows with a small picture, the accent ring, nothing grows. The page, its artwork and its actions are official's.

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.PlaylistPlay
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Border
import androidx.tv.material3.Button
import androidx.tv.material3.ButtonColors
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Icon
import androidx.tv.material3.LocalTextStyle
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.ProvideTextStyle
import androidx.tv.material3.Surface
import com.nuvio.tv.NuvioCFeatures
import com.nuvio.tv.ui.components.WindowShape131
import com.nuvio.tv.ui.components.windowFill131
import com.nuvio.tv.ui.theme.NuvioTheme

internal object Icons133 {
    val check get() = Icons.Default.Check
    val all get() = Icons.Default.DoneAll
    val before get() = Icons.Default.SkipPrevious
    val star get() = Icons.Default.StarBorder
    val play get() = Icons.Default.PlayArrow
    val add get() = Icons.Default.Add
    val talk get() = Icons.Outlined.ChatBubbleOutline
    val list get() = Icons.AutoMirrored.Filled.PlaylistPlay
    val again get() = Icons.Default.Replay
}

/** The panel the rows stand in. It scrolls when there are more than fit. */
@Composable
internal fun Modifier.episodePanel133(): Modifier {
    if (!NuvioCFeatures.EPISODE_MENU_133) return this
    val shape = RoundedCornerShape(18.dp)
    return clip(shape).background(NuvioTheme.colors.BackgroundElevated).border(NuvioTheme.spacing.hairline, NuvioTheme.colors.Border, shape).verticalScroll(rememberScrollState()).padding(11.dp)
}

/** One action; official's button without the switch. */
@Composable
internal fun EpisodeRow133(icon: ImageVector?, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true, colors: ButtonColors, content: @Composable RowScope.() -> Unit) {
    if (!NuvioCFeatures.EPISODE_MENU_133) { Button(onClick = onClick, modifier = modifier, enabled = enabled, colors = colors, content = content); return }
    val ink = NuvioTheme.colors.TextPrimary
    Surface(
        onClick = onClick, modifier = modifier, enabled = enabled,
        shape = ClickableSurfaceDefaults.shape(WindowShape131), scale = ClickableSurfaceDefaults.scale(focusedScale = 1f, pressedScale = 1f),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = Color.Transparent, contentColor = ink, focusedContainerColor = windowFill131(), focusedContentColor = ink,
            pressedContainerColor = windowFill131(), pressedContentColor = ink, disabledContainerColor = Color.Transparent, disabledContentColor = ink.copy(alpha = 0.4f)
        ),
        border = ClickableSurfaceDefaults.border(focusedBorder = Border(NuvioTheme.focusRing.border(2.dp), shape = WindowShape131))
    ) {
        Row(Modifier.padding(horizontal = 14.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            if (icon != null) Icon(icon, contentDescription = null, modifier = Modifier.size(17.dp))
            Spacer(Modifier.width(if (icon != null) 13.dp else 30.dp))
            ProvideTextStyle(LocalTextStyle.current.merge(MaterialTheme.typography.bodyLarge)) { content() }
        }
    }
}
