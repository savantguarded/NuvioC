package com.nuvio.tv.ui.screens.settings

// [fork] Nuvio C round 108 SETTINGS_ORDER_108: the parts of Settings > Layout that were gathered from several places.

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.res.stringResource
import androidx.hilt.navigation.compose.hiltViewModel
import com.nuvio.tv.NuvioCFeatures
import com.nuvio.tv.R
import com.nuvio.tv.core.build.AppFeaturePolicy
import com.nuvio.tv.domain.model.HomeLayout

/** Layout > Sidebar, under its look: which pages the menu shows. */
@Composable
internal fun SidebarPagesRows108() {
    if (!NuvioCFeatures.ACTIVITY && !NuvioCFeatures.EXPLORE && !NuvioCFeatures.LIBRARY_CALENDAR) return
    SettingsSectionLabel(text = stringResource(R.string.nuvio_c_sidebar_pages))
    if (NuvioCFeatures.LIBRARY_CALENDAR) CalendarMenuRow108()
    if (NuvioCFeatures.CONCIERGE_109) ConciergeMenuRow109() // [fork] round 109
    if (NuvioCFeatures.EXPLORE) ExploreMenuRow108()
    if (NuvioCFeatures.LIVE_TV_111) LiveMenuRow111() // [fork] round 111
    ActivityMenuRow()
    NuvioCPageOrderRow122() // [fork] round 122
}

@Composable
private fun CalendarMenuRow108(viewModel: CalendarSettingsViewModel = hiltViewModel()) {
    val settings by viewModel.settings.collectAsState()
    val current = settings ?: return
    SettingsToggleRow(
        title = stringResource(R.string.nuvio_c_calendar_menu_108),
        subtitle = stringResource(R.string.nuvio_c_calendar_menu_sub_108),
        checked = current.menuVisible,
        onToggle = { viewModel.setMenuVisible(!current.menuVisible) }
    )
}

@Composable
private fun ExploreMenuRow108(viewModel: NuvioCExploreSettingsViewModel = hiltViewModel()) {
    val config by viewModel.config.collectAsState()
    SettingsToggleRow(
        title = stringResource(R.string.nuvio_c_explore_setting_menu),
        subtitle = stringResource(R.string.nuvio_c_explore_setting_menu_sub),
        checked = config.menuVisible,
        onToggle = { viewModel.setMenuVisible(!config.menuVisible) }
    )
}

/** Layout > Trailers: the details page, focused posters, then what holds for every trailer. */
@Composable
internal fun LayoutTrailersSection108(uiState: LayoutSettingsUiState, onEvent: (LayoutSettingsEvent) -> Unit) {
    SettingsSectionLabel(text = stringResource(R.string.layout_section_detail))
    DetailTrailerRows(uiState, onEvent, quality = false)
    if (!AppFeaturePolicy.inAppTrailerPlaybackEnabled) return
    if (uiState.selectedLayout != HomeLayout.GRID) {
        SettingsSectionLabel(text = stringResource(R.string.layout_section_focused))
        val landscape = uiState.selectedLayout == HomeLayout.MODERN && uiState.modernLandscapePostersEnabled
        if (uiState.focusedPosterBackdropExpandEnabled || landscape) FocusedPosterTrailerRows(uiState, onEvent)
        else SettingsNote(text = stringResource(R.string.nuvio_c_trailers_poster_note)) // they play in the expanded poster
    }
    if (AppFeaturePolicy.youTubeTrailerPlaybackEnabled) SettingsSectionLabel(text = stringResource(R.string.nuvio_c_trailers_all))
    DetailTrailerQualityRows(uiState, onEvent)
}
