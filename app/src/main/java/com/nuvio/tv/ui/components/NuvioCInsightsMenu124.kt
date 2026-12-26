package com.nuvio.tv.ui.components

// [fork] Nuvio C round 124 SIDEBAR_SETTINGS_124: Insights in the sidebar or not, like the other pages. Kept in nuvio_c_prefs
// ("insights_menu"), which travels with the profile's synced settings.

import android.content.Context
import androidx.core.content.edit
import com.nuvio.tv.NuvioCFeatures
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

object NuvioCInsightsMenu124 {
    const val KEY = "insights_menu"

    private val _on = MutableStateFlow(true)
    val on: StateFlow<Boolean> = _on.asStateFlow()

    private fun prefs(context: Context) = context.applicationContext.getSharedPreferences(NuvioCSidebarStyle.PREFS, Context.MODE_PRIVATE)

    fun reload(context: Context) { _on.value = !NuvioCFeatures.SIDEBAR_SETTINGS_124 || prefs(context).getBoolean(KEY, true) }

    fun set(context: Context, on: Boolean) {
        prefs(context).edit { putBoolean(KEY, on) }
        reload(context)
    }
}
