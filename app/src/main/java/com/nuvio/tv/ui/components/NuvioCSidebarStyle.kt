package com.nuvio.tv.ui.components

// [fork] Nuvio C round 69 SIDEBAR_FADE: "Sidebar style" = Classic / Modern / Fade. Classic and Modern are official's
// "Modern sidebar" switch (off / on), untouched; Fade is that switch ON plus one fork value here, so an upstream merge
// stays safe. Kept in nuvio_c_prefs ("sidebar_fade"), which travels per profile with the fork's synced settings.
// Round 105: Prism is called Modern in Settings and official's own Modern is no longer offered (its code stays for merges;
// Fade shares its scaffold).
// Round 101 SIDEBAR_PRISM: Prism is the same switch ON plus "sidebar_prism" (synced the same way); Fade and Prism exclude each other.

import android.content.Context
import androidx.core.content.edit
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class NuvioCSidebarStyleChoice { CLASSIC, MODERN, FADE, PRISM }

object NuvioCSidebarStyle {
    const val PREFS = "nuvio_c_prefs"
    const val KEY = "sidebar_fade"
    const val KEY_PRISM = "sidebar_prism"

    private val _fade = MutableStateFlow(false)
    /** The Fade style is chosen (only means anything while official's Modern switch is on). */
    val fade: StateFlow<Boolean> = _fade.asStateFlow()

    private val _prism = MutableStateFlow(false)
    /** The Prism style is chosen (only means anything while official's Modern switch is on). */
    val prism: StateFlow<Boolean> = _prism.asStateFlow()

    fun reload(context: Context) {
        val prefs = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val fadeSaved = com.nuvio.tv.NuvioCFeatures.SIDEBAR_FADE && prefs.getBoolean(KEY, false)
        // round 105 SIDEBAR_MODERN_IS_PRISM_105: official's old Modern (neither value saved) now draws the new one
        _prism.value = com.nuvio.tv.NuvioCFeatures.SIDEBAR_PRISM && (prefs.getBoolean(KEY_PRISM, false) ||
            (com.nuvio.tv.NuvioCFeatures.SIDEBAR_MODERN_IS_PRISM_105 && !fadeSaved))
        _fade.value = fadeSaved && !_prism.value
    }

    fun setFade(context: Context, on: Boolean) = setStyle(context, fade = on, prism = false)

    fun setStyle(context: Context, fade: Boolean, prism: Boolean) {
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit {
            putBoolean(KEY, fade)
            putBoolean(KEY_PRISM, prism)
        }
        reload(context)
    }

    /** The styles offered in Settings, in order. */
    fun offered(): List<NuvioCSidebarStyleChoice> = when {
        !com.nuvio.tv.NuvioCFeatures.SIDEBAR_PRISM -> NuvioCSidebarStyleChoice.entries.filter { it != NuvioCSidebarStyleChoice.PRISM }
        com.nuvio.tv.NuvioCFeatures.SIDEBAR_MODERN_IS_PRISM_105 -> listOf(NuvioCSidebarStyleChoice.CLASSIC, NuvioCSidebarStyleChoice.PRISM, NuvioCSidebarStyleChoice.FADE)
        else -> NuvioCSidebarStyleChoice.entries
    }

    /** The choice shown in Settings from official's switch and the fork values. Pure, for tests. */
    fun choice(modern: Boolean, fade: Boolean, prism: Boolean = false): NuvioCSidebarStyleChoice = when {
        !modern -> NuvioCSidebarStyleChoice.CLASSIC
        prism -> NuvioCSidebarStyleChoice.PRISM
        fade -> NuvioCSidebarStyleChoice.FADE
        else -> NuvioCSidebarStyleChoice.MODERN
    }

    /** Official's switch and the fork values (fade, prism) for a choice. Pure, for tests. */
    fun store(choice: NuvioCSidebarStyleChoice): Triple<Boolean, Boolean, Boolean> = when (choice) {
        NuvioCSidebarStyleChoice.CLASSIC -> Triple(false, false, false)
        NuvioCSidebarStyleChoice.MODERN -> Triple(true, false, false)
        NuvioCSidebarStyleChoice.FADE -> Triple(true, true, false)
        NuvioCSidebarStyleChoice.PRISM -> Triple(true, false, true)
    }
}
