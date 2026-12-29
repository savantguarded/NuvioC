package com.nuvio.tv.ui.components

// [fork] Nuvio C round 122 PAGE_ORDER_122: your own order of the sidebar's pages, the same in every sidebar style. Home stays
// first and Settings last. Kept in nuvio_c_prefs ("sidebar_order"), which travels with the profile's synced settings.

import android.content.Context
import androidx.core.content.edit
import com.nuvio.tv.NuvioCFeatures
import com.nuvio.tv.core.nuvioc.NuvioCRound122Rules
import com.nuvio.tv.ui.navigation.Screen
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

object NuvioCSidebarOrder122 {
    const val KEY = "sidebar_order"
    val STANDARD: List<String> = listOf(
        Screen.Search, Screen.Concierge, Screen.Explore, Screen.Discover, Screen.LiveTv, Screen.Sports, Screen.Library, Screen.Calendar, Screen.Activity, Screen.Taste
    ).map { it.route }

    private val _order = MutableStateFlow(STANDARD)
    val order: StateFlow<List<String>> = _order.asStateFlow()

    private fun prefs(context: Context) = context.applicationContext.getSharedPreferences(NuvioCSidebarStyle.PREFS, Context.MODE_PRIVATE)

    fun reload(context: Context) {
        _order.value = if (NuvioCFeatures.PAGE_ORDER_122) NuvioCRound122Rules.pages(NuvioCRound122Rules.decode(prefs(context).getString(KEY, null)), STANDARD) else STANDARD
    }

    fun save(context: Context, order: List<String>) {
        val whole = NuvioCRound122Rules.pages(order, STANDARD)
        prefs(context).edit { putString(KEY, NuvioCRound122Rules.encode(whole, STANDARD)) }
        _order.value = whole
    }
}
