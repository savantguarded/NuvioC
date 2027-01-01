package com.nuvio.tv.ui.screens.settings

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.nuvio.tv.NuvioCFeatures
import com.nuvio.tv.R
import com.nuvio.tv.core.nuvioc.NuvioCPrefs

/** [fork] Nuvio C round 140 SPECIALS_140: "Show specials", with the other episode settings. Per profile, synced. */
@Composable
internal fun NuvioCSpecialsRow140() {
    if (!NuvioCFeatures.SPECIALS_140) return
    val context = LocalContext.current
    var on by remember { mutableStateOf(NuvioCPrefs.showSpecials(context)) }
    SettingsToggleRow(
        title = stringResource(R.string.nuvio_c_specials140),
        subtitle = stringResource(R.string.nuvio_c_specials140_sub),
        checked = on,
        onToggle = { on = !on; NuvioCPrefs.setShowSpecials(context, on) }
    )
}
