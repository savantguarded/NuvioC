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
import androidx.compose.material.icons.filled.Movie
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
    SIDEBAR(R.string.layout_section_sidebar, if (com.nuvio.tv.NuvioCFeatures.SETTINGS_ORDER_108) R.string.nuvio_c_sidebar_section_desc else R.string.layout_section_sidebar_desc, Icons.AutoMirrored.Filled.ViewSidebar),
    CALENDAR(R.string.calendar_settings_title, if (com.nuvio.tv.NuvioCFeatures.SETTINGS_ORDER_108) R.string.nuvio_c_calendar_section_desc else R.string.calendar_settings_desc, Icons.Default.CalendarMonth), // [fork] library_calendar
    CONCIERGE(R.string.nuvio_c_concierge, R.string.nuvio_c_concierge_section_desc, com.nuvio.tv.ui.components.NuvioCConciergeIcon.vector), // [fork] round 109
    EXPLORE(R.string.nuvio_c_explore_title, if (com.nuvio.tv.NuvioCFeatures.SETTINGS_ORDER_108) R.string.nuvio_c_explore_section_desc else R.string.nuvio_c_explore_settings_desc, if (com.nuvio.tv.NuvioCFeatures.EXPLORE_ICON) com.nuvio.tv.ui.components.NuvioCExploreIcon.vector else Icons.Default.Explore), // [fork] round 85 EXPLORE (Roulette's slot); round 86 own icon
    CONTINUE_WATCHING(R.string.layout_section_continue_watching, R.string.layout_section_continue_watching_desc, Icons.Default.History),
    FOCUSED_POSTER(R.string.layout_section_focused, R.string.layout_section_focused_desc, Icons.Default.CenterFocusStrong),
    POSTER_CARD(R.string.layout_section_card_style, if (com.nuvio.tv.NuvioCFeatures.SETTINGS_ORDER_108) R.string.nuvio_c_card_section_desc else R.string.layout_section_card_style_desc, Icons.Default.RoundedCorner),
    CARD_DEPTH(R.string.settings_card_depth_title, R.string.layout_section_card_depth_desc, Icons.Default.ViewInAr),
    CUSTOM_POSTERS(R.string.layout_custom_poster_title, R.string.layout_section_custom_poster_desc, Icons.Default.PhotoLibrary),
    DETAIL_PAGE(R.string.layout_section_detail, R.string.layout_section_detail_desc, Icons.Default.Description),
    TRAILERS(R.string.layout_detail_group_trailers, R.string.nuvio_c_trailers_section_desc, Icons.Default.Movie), // [fork] round 108 SETTINGS_ORDER_108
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
                (section != LayoutSection.CONCIERGE || com.nuvio.tv.NuvioCFeatures.CONCIERGE_109) && // [fork] round 109
                (section != LayoutSection.SEARCH_LAYOUT || com.nuvio.tv.NuvioCFeatures.SEARCH_PR4981) && // [fork] round 71: PR #4981 Search layouts
                (section != LayoutSection.TRAILERS || com.nuvio.tv.NuvioCFeatures.SETTINGS_ORDER_108) && // [fork] round 108
                section != LayoutSection.DISCOVER_LAYOUT // [fork] round 71: PR #4981 ported for Search only
        }.let { sections ->
            // [fork] round 108 SETTINGS_ORDER_108: Continue Watching is a Home row, so it follows Home content
            if (!com.nuvio.tv.NuvioCFeatures.SETTINGS_ORDER_108) sections
            else sections.filter { it != LayoutSection.CONTINUE_WATCHING }.flatMap {
                if (it == LayoutSection.HOME_CONTENT) listOf(it, LayoutSection.CONTINUE_WATCHING) else listOf(it)
            }
        }
    }

internal object LayoutSettingsTestTags {
    fun section(section: LayoutSection): String = "layout_section_${section.name.lowercase()}"
}
