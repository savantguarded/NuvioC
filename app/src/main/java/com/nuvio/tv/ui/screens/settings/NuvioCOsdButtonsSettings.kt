package com.nuvio.tv.ui.screens.settings

// [fork] Nuvio C round 31 `osd_button_order`: Settings > Playback > Player buttons. A list of the player's
// buttons in their order. OK on a name picks it up (Up / Down then moves it, OK again puts it down); Right
// reaches its Main row / More switch. Reset puts back the fork's default layout.

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.nuvio.tv.NuvioCFeatures
import com.nuvio.tv.R

/** [fork] round 46 osd_clean: "Player controls style" (Nuvio C / Clean), picked from a list like the other settings (46b). */
@Composable
internal fun NuvioCOsdStyleRow() {
    if (!NuvioCFeatures.OSD_CLEAN) return
    val context = LocalContext.current
    LaunchedEffect(Unit) { com.nuvio.tv.ui.screens.player.NuvioCOsdStyle.load(context) }
    val style by com.nuvio.tv.ui.screens.player.NuvioCOsdStyle.style.collectAsState()
    var open by remember { mutableStateOf(false) }
    val nuvioC = com.nuvio.tv.ui.screens.player.NuvioCOsdStyle.NUVIO_C
    val clean = com.nuvio.tv.ui.screens.player.NuvioCOsdStyle.CLEAN
    val labels = mapOf(
        nuvioC to stringResource(R.string.nuvio_c_osd_style_nuvio_c),
        clean to stringResource(R.string.nuvio_c_osd_style_clean)
    )
    SettingsActionRow(
        title = stringResource(R.string.nuvio_c_osd_style),
        subtitle = stringResource(R.string.nuvio_c_osd_style_sub),
        value = labels[style],
        onClick = { open = true }
    )
    if (open) SettingsSingleChoiceDialog(
        title = stringResource(R.string.nuvio_c_osd_style),
        options = listOf(
            SettingsPickerOption(nuvioC, labels.getValue(nuvioC), stringResource(R.string.nuvio_c_osd_style_nuvio_c_desc)),
            SettingsPickerOption(clean, labels.getValue(clean), stringResource(R.string.nuvio_c_osd_style_clean_desc))
        ),
        selectedValue = style,
        onOptionSelected = {
            com.nuvio.tv.ui.screens.player.NuvioCOsdStyle.set(context, it)
            open = false
        },
        onDismiss = { open = false }
    )
}

@Composable
internal fun NuvioCOsdButtonsRow() {
    if (!NuvioCFeatures.OSD_BUTTON_ORDER) return
    var open by remember { mutableStateOf(false) }
    // [fork] round 47 osd_clean_v2: the list follows the controls style that's picked (each keeps its own order)
    val context = LocalContext.current
    LaunchedEffect(Unit) { com.nuvio.tv.ui.screens.player.NuvioCOsdStyle.load(context) }
    val style by com.nuvio.tv.ui.screens.player.NuvioCOsdStyle.style.collectAsState()
    val clean = NuvioCFeatures.OSD_CLEAN && style == com.nuvio.tv.ui.screens.player.NuvioCOsdStyle.CLEAN
    SettingsActionRow(
        title = stringResource(R.string.nuvio_c_osd_buttons),
        subtitle = stringResource(if (clean) R.string.nuvio_c_osd_buttons_clean_sub else R.string.nuvio_c_osd_buttons_sub),
        onClick = { open = true }
    )
    if (open) {
        NuvioCButtonsEditor69Dialog(modern = clean, onDismiss = { open = false })
    }
}

/** [fork] round 115 SEEK_THUMBS_115: "Seek thumbnails", per profile and synced with the other Nuvio C settings. */
@Composable
internal fun NuvioCSeekThumbsRow115(enabled: Boolean) {
    val context = LocalContext.current
    var on by remember { mutableStateOf(com.nuvio.tv.core.nuvioc.NuvioCPrefs.seekThumbs(context)) }
    SettingsToggleRow(
        title = stringResource(R.string.nuvio_c_seek115_title),
        subtitle = stringResource(if (NuvioCFeatures.SEEKR_136 && com.nuvio.tv.core.nuvioc.NuvioCApiKeys.seekr(context).isNotEmpty()) R.string.nuvio_c_seek136_sub else R.string.nuvio_c_seek115_sub), // round 136: Seekr covers the rest
        checked = on,
        onToggle = { on = !on; com.nuvio.tv.core.nuvioc.NuvioCPrefs.setSeekThumbs(context, on) },
        enabled = enabled
    )
}
