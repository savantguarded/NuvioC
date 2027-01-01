package com.nuvio.tv.ui.screens.addon

// [fork] Nuvio C round 67 `ADDON_HEALTH`, board 5c; round 67b: Status sources. This TV (built in) plus up to 4 you add;
// each row is only the name, when it was checked and an on / off switch (Remove on the ones you added). Only one is on at a
// time: switching one on switches the others off; switching yours off hands back to This TV. "Add a status source" opens
// a field with Test and add, which reads the page once and shows what it found, or why it refused.

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Switch
import androidx.tv.material3.Text
import com.nuvio.tv.core.nuvioc.health.SourceTestResult
import com.nuvio.tv.ui.theme.NuvioTheme

/** "Read it: Uptime Kuma status page · 31 services · 4 match your add-ons", or the refusal. Pure, for tests. */
internal fun nuvioCHealthTestLine(r: SourceTestResult): String =
    if (!r.ok) r.reason ?: "Not a readable status page"
    else "Read it: ${r.format?.label ?: "status page"} · ${r.services} services · " + when (r.matches) { 0 -> "none match your add-ons"; 1 -> "1 matches your add-ons"; else -> "${r.matches} match your add-ons" }

@Composable
fun NuvioCHealthSourcesScreen(viewModel: NuvioCHealthViewModel = hiltViewModel()) {
    NuvioCHealthSources68(viewModel); return
}

/** "Checked 2 min ago" or "Not checked yet". Pure, for tests. */
internal fun nuvioCCheckedLine(at: Long?, now: Long): String = if (at == null) "Not checked yet" else "Checked " + NuvioCHealthText.ago(at, now)

/** [fork] round 67b: an on / off switch you can see focus on: accent ring, focus background, a slight lift, ON / OFF beside it. */
@OptIn(androidx.tv.material3.ExperimentalTvMaterial3Api::class)
@Composable
internal fun NuvioCHealthSwitch(checked: Boolean, modifier: Modifier, onToggle: () -> Unit) {
    androidx.tv.material3.Surface(
        onClick = onToggle,
        modifier = modifier.semantics {
            role = androidx.compose.ui.semantics.Role.Switch
            toggleableState = if (checked) androidx.compose.ui.state.ToggleableState.On else androidx.compose.ui.state.ToggleableState.Off
        },
        colors = androidx.tv.material3.ClickableSurfaceDefaults.colors(containerColor = androidx.compose.ui.graphics.Color.Transparent, focusedContainerColor = NuvioTheme.colors.FocusBackground),
        border = androidx.tv.material3.ClickableSurfaceDefaults.border(focusedBorder = androidx.tv.material3.Border(border = NuvioTheme.focusRing.border(3.dp), shape = RoundedCornerShape(16.dp))),
        shape = androidx.tv.material3.ClickableSurfaceDefaults.shape(RoundedCornerShape(16.dp)),
        scale = androidx.tv.material3.ClickableSurfaceDefaults.scale(focusedScale = 1.06f)
    ) {
        Row(Modifier.padding(horizontal = 12.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(if (checked) "ON" else "OFF", style = MaterialTheme.typography.labelMedium.copy(fontFamily = com.nuvio.tv.ui.theme.NuvioCStatusFontFamily, fontWeight = FontWeight.Bold),
                color = if (checked) NuvioTheme.colors.TextPrimary else NuvioTheme.colors.TextTertiary)
            Switch(
                checked = checked,
                onCheckedChange = null,
                colors = androidx.tv.material3.SwitchDefaults.colors(
                    checkedThumbColor = NuvioTheme.colors.Secondary,
                    checkedTrackColor = NuvioTheme.colors.Secondary.copy(alpha = 0.3f)
                )
            )
        }
    }
}
