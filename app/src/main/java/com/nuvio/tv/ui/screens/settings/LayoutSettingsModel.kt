package com.nuvio.tv.ui.screens.settings

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ViewList
import androidx.compose.material.icons.automirrored.filled.ViewSidebar
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.RoundedCorner
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ViewAgenda
import androidx.compose.material.icons.filled.ViewInAr
import androidx.compose.ui.graphics.vector.ImageVector
import com.nuvio.tv.R

internal enum class LayoutSection(
    @param:StringRes val title: Int,
    @param:StringRes val description: Int,
    val icon: ImageVector
) {
    HOME_LAYOUT(R.string.layout_section_home, R.string.layout_section_home_desc, Icons.Default.Dashboard),
    SEARCH_LAYOUT(R.string.layout_section_search, R.string.layout_section_search_desc, Icons.Default.Search),
    DISCOVER_LAYOUT(R.string.layout_section_discover, R.string.layout_section_discover_desc, Icons.Default.Explore),
    HOME_CONTENT(R.string.layout_section_content, R.string.layout_section_content_desc, Icons.Default.ViewAgenda),
    SIDEBAR(R.string.layout_section_sidebar, R.string.layout_section_sidebar_desc, Icons.AutoMirrored.Filled.ViewSidebar),
    CALENDAR(R.string.calendar_settings_title, R.string.calendar_settings_desc, Icons.Default.CalendarMonth), // [fork] library_calendar
    EXPLORE(R.string.nuvio_c_explore_title, R.string.nuvio_c_explore_settings_desc, if (com.nuvio.tv.NuvioCFeatures.EXPLORE_ICON) com.nuvio.tv.ui.components.NuvioCExploreIcon.vector else Icons.Default.Explore), // [fork] round 85 EXPLORE (Roulette's slot); round 86 own icon
    CONTINUE_WATCHING(R.string.layout_section_continue_watching, R.string.layout_section_continue_watching_desc, Icons.Default.History),
    FOCUSED_POSTER(R.string.layout_section_focused, R.string.layout_section_focused_desc, Icons.Default.CenterFocusStrong),
    POSTER_CARD(R.string.layout_section_card_style, R.string.layout_section_card_style_desc, Icons.Default.RoundedCorner),
    CARD_DEPTH(R.string.settings_card_depth_title, R.string.layout_section_card_depth_desc, Icons.Default.ViewInAr),
    CUSTOM_POSTERS(R.string.layout_custom_poster_title, R.string.layout_section_custom_poster_desc, Icons.Default.PhotoLibrary),
    DETAIL_PAGE(R.string.layout_section_detail, R.string.layout_section_detail_desc, Icons.Default.Description),
    STREAMS(R.string.layout_section_streams, R.string.layout_section_streams_desc, Icons.AutoMirrored.Filled.ViewList)
}

internal fun visibleLayoutSections(
    essentialMode: Boolean,
    focusedPosterHasOptions: Boolean
): List<LayoutSection> =
    if (essentialMode) {
        listOf(LayoutSection.HOME_LAYOUT)
    } else {
        LayoutSection.entries.filter { section ->
            (section != LayoutSection.FOCUSED_POSTER || focusedPosterHasOptions) &&
                (section != LayoutSection.CALENDAR || com.nuvio.tv.NuvioCFeatures.LIBRARY_CALENDAR) && // [fork]
                (section != LayoutSection.EXPLORE || com.nuvio.tv.NuvioCFeatures.EXPLORE) && // [fork] round 85
                (section != LayoutSection.SEARCH_LAYOUT || com.nuvio.tv.NuvioCFeatures.SEARCH_PR4981) && // [fork] round 71: PR #4981 Search layouts
                section != LayoutSection.DISCOVER_LAYOUT // [fork] round 71: PR #4981 ported for Search only
        }
    }

internal object LayoutSettingsTestTags {
    fun section(section: LayoutSection): String = "layout_section_${section.name.lowercase()}"
}
