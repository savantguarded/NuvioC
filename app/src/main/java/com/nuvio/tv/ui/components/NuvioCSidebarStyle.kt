package com.nuvio.tv.ui.components

// [fork] Nuvio C round 69 SIDEBAR_FADE: "Sidebar style" = Classic / Modern / Fade. Classic and Modern are official's
// "Modern sidebar" switch (off / on), untouched; Fade is that switch ON plus one fork value here, so an upstream merge
// stays safe. Kept in nuvio_c_prefs ("sidebar_fade"), which travels per profile with the fork's synced settings.

import android.content.Context
import androidx.core.content.edit
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class NuvioCSidebarStyleChoice { CLASSIC, MODERN, FADE }

object NuvioCSidebarStyle {
    const val PREFS = "nuvio_c_prefs"
    const val KEY = "sidebar_fade"

    private val _fade = MutableStateFlow(false)
    /** The Fade style is chosen (only means anything while official's Modern switch is on). */
    val fade: StateFlow<Boolean> = _fade.asStateFlow()

    fun reload(context: Context) {
        _fade.value = com.nuvio.tv.NuvioCFeatures.SIDEBAR_FADE &&
            context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(KEY, false)
    }

    fun setFade(context: Context, on: Boolean) {
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit { putBoolean(KEY, on) }
        reload(context)
    }

    /** The choice shown in Settings from official's switch and the fork value. Pure, for tests. */
    fun choice(modern: Boolean, fade: Boolean): NuvioCSidebarStyleChoice = when {
        !modern -> NuvioCSidebarStyleChoice.CLASSIC
        fade -> NuvioCSidebarStyleChoice.FADE
        else -> NuvioCSidebarStyleChoice.MODERN
    }

    /** Official's switch and the fork value for a choice. Pure, for tests. */
    fun store(choice: NuvioCSidebarStyleChoice): Pair<Boolean, Boolean> = when (choice) {
        NuvioCSidebarStyleChoice.CLASSIC -> false to false
        NuvioCSidebarStyleChoice.MODERN -> true to false
        NuvioCSidebarStyleChoice.FADE -> true to true
    }
}
