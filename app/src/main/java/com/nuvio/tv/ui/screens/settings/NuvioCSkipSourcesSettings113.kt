package com.nuvio.tv.ui.screens.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Reorder
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.tv.material3.Border
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import com.nuvio.tv.NuvioCFeatures
import com.nuvio.tv.R
import com.nuvio.tv.data.nuvioc.NuvioCSkipSources113
import com.nuvio.tv.ui.components.TvReorderList
import com.nuvio.tv.ui.screens.detail.requestFocusAfterFrames
import com.nuvio.tv.ui.theme.NuvioTheme

// [fork] Nuvio C round 113 SKIP_SOURCES_113: Settings > Playback > Skip: "Skip sources": the five sources in your order, each
// with a switch, and "Go with the majority". Moving is the app's own reorder list, as in Reorder Home Catalogs.

private fun sourceName(id: String) = when (id) {
    "skipdb" -> "SkipDB"
    "theintrodb" -> "TheIntroDB"
    "introdb" -> "IntroDB"
    "aniskip" -> "AniSkip"
    "introhater" -> "IntroHater"
    else -> "Anime Skip"
}

private fun sourceText(id: String) = when (id) {
    "skipdb" -> R.string.nuvio_c_skip113_skipdb
    "theintrodb" -> R.string.nuvio_c_skip113_theintrodb
    "introdb" -> R.string.nuvio_c_skip113_introdb
    "aniskip" -> R.string.nuvio_c_skip113_aniskip
    "introhater" -> R.string.nuvio_c_skip125_introhater
    else -> R.string.nuvio_c_skip113_animeskip
}

@Composable
internal fun NuvioCSkipSourcesRow113() {
    if (!NuvioCFeatures.SKIP_SOURCES_113) return
    val context = LocalContext.current
    var open by remember { mutableStateOf(false) }
    var config by remember { mutableStateOf(NuvioCSkipSources113.read(context)) }
    SettingsActionRow(
        title = stringResource(R.string.nuvio_c_skip113_title), subtitle = stringResource(R.string.nuvio_c_skip113_sub),
        value = config.order.firstOrNull { it !in config.off }?.let { sourceName(it) },
        onClick = { open = true }
    )
    if (open) Page(config, { config = it; NuvioCSkipSources113.save(context, it) }) { open = false }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun Page(config: NuvioCSkipSources113.Config, onChange: (NuvioCSkipSources113.Config) -> Unit, onDismiss: () -> Unit) {
    var moving by remember { mutableStateOf<String?>(null) }
    // the order while a source is being moved; saved when it is put down
    var order by remember { mutableStateOf(config.order) }
    val first = remember { FocusRequester() }
    LaunchedEffect(Unit) { first.requestFocusAfterFrames() }
    fun putBack() { order = config.order; moving = null }
    Dialog(onDismissRequest = { if (moving != null) putBack() else onDismiss() }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Box(Modifier.fillMaxSize().background(NuvioTheme.colors.Background)) {
            TvReorderList(
                items = order, key = { it }, canMove = { moving == null }, movingKey = moving,
                onStartMove = { moving = it },
                onMoveBy = { key, by ->
                    val from = order.indexOf(key)
                    val to = from + by
                    if (from < 0 || to !in order.indices) null else { order = order.toMutableList().apply { add(to, removeAt(from)) }; to }
                },
                onConfirmMove = { moving = null; onChange(config.copy(order = order)) },
                onCancelMove = { putBack() },
                modifier = Modifier.fillMaxSize(), rowSpacing = 10.dp,
                contentPadding = PaddingValues(start = 180.dp, end = 180.dp, top = 24.dp, bottom = 40.dp),
                header = {
                    Column(Modifier.fillMaxWidth().padding(bottom = 14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(stringResource(R.string.nuvio_c_skip113_title), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.SemiBold, color = NuvioTheme.colors.TextPrimary)
                        Text(stringResource(R.string.nuvio_c_skip113_note), style = MaterialTheme.typography.bodyMedium, color = NuvioTheme.colors.TextSecondary)
                        Row(Modifier.fillMaxWidth().padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(stringResource(R.string.nuvio_c_skip113_major), style = MaterialTheme.typography.titleMedium, color = NuvioTheme.colors.TextPrimary)
                                Text(stringResource(R.string.nuvio_c_skip113_major_sub), style = MaterialTheme.typography.bodySmall, color = NuvioTheme.colors.TextSecondary)
                            }
                            Toggle(config.majority, stringResource(R.string.nuvio_c_skip113_major), Modifier.focusRequester(first)) { if (moving == null) onChange(config.copy(majority = !config.majority)) }
                        }
                    }
                },
                useHeaderAwareBringIntoView = true, scrollToTopOnEdgeItem = true
            ) { id, isMoving, onStart, onConfirm ->
                val shape = RoundedCornerShape(10.dp)
                val off = id in config.off
                if (com.nuvio.tv.NuvioCFeatures.WINDOWS_131) com.nuvio.tv.ui.components.ReorderRow131( // round 131
                    name = sourceName(id), note = stringResource(sourceText(id)), lifted = isMoving, on = !off, dim = moving != null && !isMoving, moveLabel = stringResource(R.string.nuvio_c_skip113_move),
                    onTurn = { if (moving == null) onChange(config.copy(off = if (off) config.off - id else config.off + id)) }, onMove = { if (isMoving) onConfirm() else onStart() }
                ) else Row(
                    Modifier.fillMaxWidth().height(60.dp).background(if (isMoving) NuvioTheme.colors.FocusBackground else NuvioTheme.colors.BackgroundCard, shape)
                        .then(if (isMoving) Modifier.border(BorderStroke(2.dp, NuvioTheme.colors.FocusRing), shape) else Modifier).padding(start = 18.dp, end = 10.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(sourceName(id), style = MaterialTheme.typography.titleSmall, color = if (off) NuvioTheme.colors.TextSecondary else NuvioTheme.colors.TextPrimary)
                        Text(stringResource(sourceText(id)), style = MaterialTheme.typography.bodySmall, color = NuvioTheme.colors.TextSecondary, maxLines = 1)
                    }
                    Toggle(!off, sourceName(id)) { if (moving == null) onChange(config.copy(off = if (off) config.off - id else config.off + id)) }
                    val label = stringResource(R.string.nuvio_c_skip113_move)
                    Surface(
                        onClick = { if (isMoving) onConfirm() else onStart() }, modifier = Modifier.semantics { contentDescription = label },
                        colors = ClickableSurfaceDefaults.colors(containerColor = Color.Transparent, contentColor = NuvioTheme.colors.TextSecondary, focusedContainerColor = Color.White, focusedContentColor = Color.Black),
                        shape = ClickableSurfaceDefaults.shape(RoundedCornerShape(50)), scale = ClickableSurfaceDefaults.scale(focusedScale = 1f)
                    ) { Icon(Icons.Default.Reorder, contentDescription = null, modifier = Modifier.padding(9.dp)) }
                }
            }
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun Toggle(on: Boolean, label: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val shape = RoundedCornerShape(10.dp)
    Surface(
        onClick = onClick, modifier = modifier.semantics { role = Role.Switch; contentDescription = label },
        colors = ClickableSurfaceDefaults.colors(containerColor = Color.Transparent, focusedContainerColor = NuvioTheme.colors.FocusBackground),
        border = ClickableSurfaceDefaults.border(focusedBorder = Border(NuvioTheme.focusRing.border(2.dp), shape = shape)),
        shape = ClickableSurfaceDefaults.shape(shape), scale = ClickableSurfaceDefaults.scale(focusedScale = 1f)
    ) {
        Box(Modifier.padding(horizontal = 10.dp, vertical = 4.dp), contentAlignment = Alignment.Center) {
            Switch(checked = on, onCheckedChange = null, colors = SwitchDefaults.colors(checkedThumbColor = NuvioTheme.colors.Secondary, checkedTrackColor = NuvioTheme.colors.Secondary.copy(alpha = 0.3f)))
        }
    }
}
