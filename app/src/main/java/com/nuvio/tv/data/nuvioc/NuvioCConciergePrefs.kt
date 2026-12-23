package com.nuvio.tv.data.nuvioc

// [fork] Nuvio C round 109 CONCIERGE_109: Concierge's settings, kept per profile and synced with the profile's Nuvio C
// settings: the bar on Home, the page in the sidebar, how adventurous the picks are, and genres to leave out.

import android.content.Context
import androidx.core.content.edit
import com.nuvio.tv.NuvioCFeatures
import com.nuvio.tv.core.nuvioc.NuvioCActiveProfile
import com.nuvio.tv.core.nuvioc.NuvioCConciergeEngine.Adventure
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class NuvioCConciergeConfig(
    val home: Boolean = true,
    val menu: Boolean = true,
    val adventure: Adventure = Adventure.BALANCED,
    /** Genre names in lower case, as Insights words them. */
    val leaveOut: Set<String> = emptySet()
)

object NuvioCConciergePrefs {
    const val PREFS = "nuvio_c_concierge"
    val GENRES = listOf("Action", "Adventure", "Animation", "Comedy", "Crime", "Documentary", "Drama", "Family", "Fantasy", "History", "Horror", "Music", "Mystery", "Romance", "Sci-fi", "Thriller", "War", "Western")

    private val _config = MutableStateFlow(NuvioCConciergeConfig())
    /** The active profile's choices. */
    val config: StateFlow<NuvioCConciergeConfig> = _config.asStateFlow()

    private fun prefs(context: Context) = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
    private fun k(profile: Int, key: String) = "p$profile:$key"

    fun read(context: Context, profile: Int): NuvioCConciergeConfig = prefs(context).let { p ->
        NuvioCConciergeConfig(
            home = NuvioCFeatures.CONCIERGE_109 && NuvioCFeatures.CONCIERGE_HOME_109 && p.getBoolean(k(profile, "home"), true),
            menu = NuvioCFeatures.CONCIERGE_109 && p.getBoolean(k(profile, "menu"), true),
            adventure = adventureOf(p.getString(k(profile, "adventure"), null)),
            leaveOut = decodeGenres(p.getString(k(profile, "leave_out"), null))
        )
    }

    fun reload(context: Context, profile: Int = NuvioCActiveProfile.id()) { _config.value = read(context, profile) }

    fun setHome(context: Context, on: Boolean, profile: Int = NuvioCActiveProfile.id()) = put(context, profile) { putBoolean(k(profile, "home"), on) }
    fun setMenu(context: Context, on: Boolean, profile: Int = NuvioCActiveProfile.id()) = put(context, profile) { putBoolean(k(profile, "menu"), on) }
    fun setAdventure(context: Context, a: Adventure, profile: Int = NuvioCActiveProfile.id()) = put(context, profile) { putString(k(profile, "adventure"), a.name) }
    fun setLeaveOut(context: Context, genres: Set<String>, profile: Int = NuvioCActiveProfile.id()) = put(context, profile) { putString(k(profile, "leave_out"), encodeGenres(genres)) }

    private fun put(context: Context, profile: Int, change: android.content.SharedPreferences.Editor.() -> Unit) {
        prefs(context).edit { change() }
        if (profile == NuvioCActiveProfile.id()) reload(context, profile)
    }

    // ---- synced settings ----
    fun homeFor(context: Context, profile: Int): Boolean = prefs(context).getBoolean(k(profile, "home"), true)
    fun menuFor(context: Context, profile: Int): Boolean = prefs(context).getBoolean(k(profile, "menu"), true)
    fun adventureFor(context: Context, profile: Int): String = adventureOf(prefs(context).getString(k(profile, "adventure"), null)).name
    fun leaveOutFor(context: Context, profile: Int): String = encodeGenres(decodeGenres(prefs(context).getString(k(profile, "leave_out"), null)))

    fun applySynced(context: Context, profile: Int, home: Boolean?, menu: Boolean?, adventure: String?, leaveOut: String?) = put(context, profile) {
        home?.let { putBoolean(k(profile, "home"), it) }
        menu?.let { putBoolean(k(profile, "menu"), it) }
        adventure?.let { putString(k(profile, "adventure"), adventureOf(it).name) }
        leaveOut?.let { putString(k(profile, "leave_out"), encodeGenres(decodeGenres(it))) }
    }

    /** Pure, for tests. */
    fun adventureOf(raw: String?): Adventure = Adventure.entries.firstOrNull { it.name == raw } ?: Adventure.BALANCED
    fun encodeGenres(genres: Set<String>): String = genres.map { it.lowercase() }.sorted().joinToString("|")
    fun decodeGenres(raw: String?): Set<String> = raw.orEmpty().split('|').map { it.trim().lowercase() }.filter { it.isNotEmpty() }.toSet()
}
