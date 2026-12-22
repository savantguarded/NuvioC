package com.nuvio.tv.ui.screens.settings

// [fork] Nuvio C round 105 SUB_SETTINGS_105 (canvas "Nuvio C: Round 105"): the subtitle settings in the order you meet
// them. Choosing (which subtitle starts), Sync (its timing), Look (how it is drawn), Advanced (the renderer). "Prefer
// SDH" and "Strip SDH" are one choice of three; the default source is new and travels with the profile.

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
import com.nuvio.tv.core.nuvioc.NuvioCRound105Rules
import com.nuvio.tv.data.local.AVAILABLE_SUBTITLE_LANGUAGES
import com.nuvio.tv.data.local.LibassRenderMode
import com.nuvio.tv.data.local.PlayerSettings
import com.nuvio.tv.data.local.displayName

@Composable
internal fun NuvioCSubtitlesSection105(
    settings: PlayerSettings,
    onUpdate: PlaybackSettingsUpdate,
    onOpenDialog: (PlaybackDialog) -> Unit,
    enabled: Boolean,
    languageSelectionEnabled: Boolean
) {
    val style = settings.subtitleStyle

    SettingsSectionLabel(text = stringResource(R.string.nuvio_c_sub_group_choosing))
    SettingsActionRow(
        title = stringResource(R.string.sub_preferred_lang),
        subtitle = null,
        value = subtitleLanguageLabel(style),
        enabled = languageSelectionEnabled,
        onClick = { onOpenDialog(PlaybackDialog.SUBTITLE_LANGUAGE) }
    )
    SettingsActionRow(
        title = stringResource(R.string.sub_secondary_lang),
        subtitle = null,
        value = style.secondaryPreferredLanguage
            ?.let { code -> AVAILABLE_SUBTITLE_LANGUAGES.find { it.code == code }?.displayName }
            ?: stringResource(R.string.sub_not_set),
        enabled = languageSelectionEnabled,
        onClick = { onOpenDialog(PlaybackDialog.SECONDARY_SUBTITLE_LANGUAGE) }
    )
    if (NuvioCFeatures.SUB_SOURCE_105) SourceRow(enabled)
    SdhRow(enabled, strip = style.stripSdh, onStrip = { on -> onUpdate { setSubtitleStripSdh(on) } })
    SettingsToggleRow(
        title = stringResource(R.string.sub_use_forced_subtitles),
        subtitle = stringResource(R.string.sub_use_forced_subtitles_desc),
        checked = style.useForcedSubtitles,
        onToggle = { onUpdate { setUseForcedSubtitles(!style.useForcedSubtitles) } },
        enabled = enabled
    )
    SettingsToggleRow(
        title = stringResource(R.string.sub_show_only_preferred_languages),
        subtitle = stringResource(
            if (style.hasPreferredSubtitleLanguage) R.string.sub_show_only_preferred_languages_desc
            else R.string.sub_show_only_preferred_languages_needs_language
        ),
        checked = style.filtersToPreferredLanguages,
        onToggle = { onUpdate { setSubtitleShowOnlyPreferredLanguages(!style.filtersToPreferredLanguages) } },
        enabled = enabled && style.hasPreferredSubtitleLanguage
    )

    SettingsSectionLabel(text = stringResource(R.string.nuvio_c_sub_group_sync))
    autoSyncSettingsItems(enabled = enabled)
    audioSyncSettingsItems(enabled = enabled)
    NuvioCSubSyncPillRow(enabled = enabled)

    SettingsSectionLabel(text = stringResource(R.string.nuvio_c_sub_group_look))
    SettingsActionRow(
        title = stringResource(R.string.sub_appearance),
        subtitle = stringResource(R.string.sub_appearance_desc),
        onClick = { onOpenDialog(PlaybackDialog.SUBTITLE_APPEARANCE) },
        enabled = enabled
    )
    val ass = settings.assSubtitleStyle
    SettingsToggleRow(
        title = stringResource(R.string.nuvio_c_sub_look_styled),
        subtitle = stringResource(R.string.nuvio_c_sub_look_styled_desc),
        checked = ass.customizeAss,
        onToggle = { onUpdate { setSubtitleCustomizeAss(!ass.customizeAss) } },
        enabled = enabled
    )

    SettingsSectionLabel(text = stringResource(R.string.sub_advanced_section))
    SettingsToggleRow(
        title = stringResource(R.string.sub_libass),
        subtitle = stringResource(R.string.sub_libass_sub),
        checked = settings.useLibass,
        onToggle = { onUpdate { setUseLibass(!settings.useLibass) } },
        enabled = enabled
    )
    if (settings.useLibass) {
        val tunneled = settings.effectiveTunnelingEnabled
        SettingsActionRow(
            title = stringResource(R.string.sub_libass_render_mode),
            subtitle = stringResource(if (tunneled) R.string.sub_libass_render_mode_tunneled_sub else R.string.sub_libass_render_mode_sub),
            value = libassRenderModeLabel(if (tunneled) LibassRenderMode.OVERLAY else settings.libassRenderMode),
            onClick = { onOpenDialog(PlaybackDialog.LIBASS_RENDER_MODE) },
            enabled = !tunneled
        )
        SettingsActionRow(
            title = stringResource(R.string.sub_libass_render_scale),
            subtitle = stringResource(R.string.sub_libass_render_scale_sub),
            value = settings.libassRenderScale.label,
            onClick = { onOpenDialog(PlaybackDialog.LIBASS_RENDER_SCALE) }
        )
    }
}

/** Default source: Built-in or Add-on (per profile, synced). */
@Composable
private fun SourceRow(enabled: Boolean) {
    val context = LocalContext.current
    var addonFirst by remember { mutableStateOf(NuvioCPrefs.addonSubsFirst(context)) }
    var dialogOpen by remember { mutableStateOf(false) }
    val builtIn = stringResource(R.string.nuvio_c_sub_source_builtin)
    val addon = stringResource(R.string.nuvio_c_sub_source_addon)
    SettingsActionRow(
        title = stringResource(R.string.nuvio_c_sub_source),
        subtitle = stringResource(if (addonFirst) R.string.nuvio_c_sub_source_addon_desc else R.string.nuvio_c_sub_source_builtin_desc),
        value = if (addonFirst) addon else builtIn,
        enabled = enabled,
        onClick = { dialogOpen = true }
    )
    if (dialogOpen) SettingsSingleChoiceDialog(
        title = stringResource(R.string.nuvio_c_sub_source),
        options = listOf(
            SettingsPickerOption(false, builtIn, stringResource(R.string.nuvio_c_sub_source_builtin_desc)),
            SettingsPickerOption(true, addon, stringResource(R.string.nuvio_c_sub_source_addon_desc))
        ),
        selectedValue = addonFirst,
        onOptionSelected = { choice ->
            addonFirst = choice
            NuvioCPrefs.setAddonSubsFirst(context, choice)
            dialogOpen = false
        },
        onDismiss = { dialogOpen = false }
    )
}

/** Sound descriptions: No preference / Prefer / Hide, in place of the "Prefer SDH" and "Strip SDH" switches. */
@Composable
private fun SdhRow(enabled: Boolean, strip: Boolean, onStrip: (Boolean) -> Unit) {
    val context = LocalContext.current
    var prefer by remember { mutableStateOf(NuvioCPrefs.preferSdh(context)) }
    var dialogOpen by remember { mutableStateOf(false) }
    val current = NuvioCRound105Rules.sdh(prefer, strip)
    val names = mapOf(
        NuvioCRound105Rules.Sdh.NO_PREFERENCE to (stringResource(R.string.nuvio_c_sub_sdh_none) to stringResource(R.string.nuvio_c_sub_sdh_none_desc)),
        NuvioCRound105Rules.Sdh.PREFER to (stringResource(R.string.nuvio_c_sub_sdh_prefer) to stringResource(R.string.nuvio_c_sub_sdh_prefer_desc)),
        NuvioCRound105Rules.Sdh.HIDE to (stringResource(R.string.nuvio_c_sub_sdh_hide) to stringResource(R.string.nuvio_c_sub_sdh_hide_desc))
    )
    SettingsActionRow(
        title = stringResource(R.string.nuvio_c_sub_sdh),
        subtitle = names.getValue(current).second,
        value = names.getValue(current).first,
        enabled = enabled,
        onClick = { dialogOpen = true }
    )
    if (dialogOpen) SettingsSingleChoiceDialog(
        title = stringResource(R.string.nuvio_c_sub_sdh),
        options = NuvioCRound105Rules.Sdh.entries.map { SettingsPickerOption(it, names.getValue(it).first, names.getValue(it).second) },
        selectedValue = current,
        onOptionSelected = { choice ->
            prefer = choice == NuvioCRound105Rules.Sdh.PREFER
            NuvioCPrefs.setPreferSdh(context, prefer)
            val hide = choice == NuvioCRound105Rules.Sdh.HIDE
            if (hide != strip) onStrip(hide)
            dialogOpen = false
        },
        onDismiss = { dialogOpen = false }
    )
}
