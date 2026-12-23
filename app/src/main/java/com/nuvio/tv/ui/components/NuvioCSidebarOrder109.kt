package com.nuvio.tv.ui.components

import com.nuvio.tv.ui.navigation.Screen

// [fork] Nuvio C round 109 SIDEBAR_ORDER_109: one order for every sidebar style. Finding something first (Search,
// Concierge, Explore, Discover), then your own things (Library, Calendar, Activity, Insights), Settings last.
object NuvioCSidebarOrder109 {
    private val ORDER = listOf(
        Screen.Home, Screen.Search, Screen.Concierge, Screen.Explore, Screen.Discover, Screen.Library, Screen.Calendar, Screen.Activity, Screen.Taste
    ).map { it.route }

    /** Settings and anything unknown keep their place at the end. */
    fun <T> sort(items: List<T>, route: (T) -> String): List<T> = items.sortedBy { i -> ORDER.indexOf(route(i)).let { if (it < 0) ORDER.size else it } }

    /** Classic's row height in dp for this many pages above Settings; null = the usual 42 dp fits. */
    fun rowHeight(pages: Int): Int? = when {
        pages >= 9 -> 38
        pages == 8 -> 40
        else -> null
    }
}
