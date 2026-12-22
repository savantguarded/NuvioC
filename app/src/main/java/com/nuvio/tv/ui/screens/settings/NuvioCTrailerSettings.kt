package com.nuvio.tv.ui.screens.settings

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.nuvio.tv.NuvioCFeatures
import com.nuvio.tv.R
import com.nuvio.tv.data.local.NuvioCTrailerPrefs
import com.nuvio.tv.data.local.rememberNuvioCBackgroundTrailerMuted

// [fork] "Play Trailer Muted" for background trailers, shown under official's "Pause When Scrolling".
@Composable
internal fun NuvioCBackgroundTrailerMutedRow() {
    if (!NuvioCFeatures.BG_TRAILER_SOUND_TOGGLE || !NuvioCFeatures.BACKGROUND_TRAILERS) return
    val context = LocalContext.current
    val muted = rememberNuvioCBackgroundTrailerMuted()
    SettingsToggleRow(
        title = stringResource(R.string.layout_trailer_muted),
        subtitle = stringResource(R.string.nuvio_c_bg_trailer_muted_sub),
        checked = muted,
        onToggle = { NuvioCTrailerPrefs.setBackgroundTrailerMuted(context, !muted) }
    )
}

/** [fork] round 105 TRAILER_IDLE_FULL_105: "Open full screen when idle" (Off, 10, 20 or 30 s). */
@Composable
internal fun NuvioCTrailerIdleRow() {
    if (!NuvioCFeatures.TRAILER_IDLE_FULL_105 || !NuvioCFeatures.BACKGROUND_TRAILERS) return
    val context = LocalContext.current
    var seconds by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(com.nuvio.tv.core.nuvioc.NuvioCPrefs.trailerIdleFull(context)) }
    var dialogOpen by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
    val off = stringResource(R.string.nuvio_c_trailer_idle_off)
    val labels = listOf(0, 10, 20, 30).associateWith { if (it <= 0) off else stringResource(R.string.nuvio_c_trailer_idle_after, it) }
    val current = if (seconds <= 0) off else stringResource(R.string.nuvio_c_trailer_idle_after, seconds)
    SettingsActionRow(
        title = stringResource(R.string.nuvio_c_trailer_idle),
        subtitle = stringResource(R.string.nuvio_c_trailer_idle_sub),
        value = current,
        onClick = { dialogOpen = true }
    )
    if (dialogOpen) SettingsSingleChoiceDialog(
        title = stringResource(R.string.nuvio_c_trailer_idle),
        options = labels.map { (value, name) -> SettingsPickerOption(value, name) },
        selectedValue = seconds,
        onOptionSelected = { choice ->
            seconds = choice
            com.nuvio.tv.core.nuvioc.NuvioCPrefs.setTrailerIdleFull(context, choice)
            dialogOpen = false
        },
        onDismiss = { dialogOpen = false }
    )
}

// [fork] "Prefer IMDb Trailers" (2026-10-11): IMDb first for every trailer, YouTube only when IMDb
// has nothing at 720p or better. Shown with the other trailer settings.
@Composable
internal fun NuvioCPreferImdbTrailersRow() {
    if (!NuvioCFeatures.IMDB_TRAILER_BACKUP || NuvioCFeatures.NO_PREFER_IMDB) return // [fork] no_prefer_imdb (round 21)
    val context = LocalContext.current
    var on by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(NuvioCTrailerPrefs.preferImdb(context)) }
    SettingsToggleRow(
        title = stringResource(R.string.nuvio_c_prefer_imdb_trailers),
        subtitle = stringResource(R.string.nuvio_c_prefer_imdb_trailers_sub),
        checked = on,
        onToggle = {
            on = !on
            NuvioCTrailerPrefs.setPreferImdb(context, on)
        }
    )
}
