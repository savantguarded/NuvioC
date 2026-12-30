package com.nuvio.tv.core.nuvioc

// [fork] Nuvio C round 37 `api_keys`: your own TheTVDB key (round 47: OMDb removed, any saved OMDb key is deleted), entered in Settings > Integrations.
//
// Kept in the fork's own private file, and with the profile: both keys travel in the fork's per-profile settings sync
// (NuvioCCloudSettings, TheTVDB's since round 51), so each profile has its own and other TVs get them. Round 136: + Seekr's key.
// A key built into the app (TVDB_API_KEY in local.properties) still works when no key is entered here.
//  - TheTVDB: Calendar air times only (TvdbCalendarClient).

import android.content.Context
import androidx.core.content.edit
import com.nuvio.tv.BuildConfig
import com.nuvio.tv.NuvioCFeatures
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

object NuvioCApiKeys {
    private const val PREFS = "nuvio_c_api_keys"
    private const val TVDB = "tvdb"
    private const val OMDB_OLD = "omdb" // round 47: only used to delete a leftover key

    private const val SEEKR = "seekr"

    data class Keys(val tvdb: String = "", val seekr: String = "")

    private val _keys = MutableStateFlow<Keys?>(null)
    val keys: StateFlow<Keys?> = _keys.asStateFlow()

    private fun prefs(context: Context) = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    private fun load(context: Context): Keys = _keys.value ?: prefs(context).let {
        if (it.contains(OMDB_OLD)) it.edit { remove(OMDB_OLD) }
        Keys(it.getString(TVDB, "").orEmpty(), it.getString(SEEKR, "").orEmpty())
    }.also { _keys.value = it }

    fun ensureLoaded(context: Context) { load(context) }

    /** The key TheTVDB calls use: yours, else the built-in one, else blank (TheTVDB off). */
    fun tvdb(context: Context): String {
        val own = if (NuvioCFeatures.API_KEYS) load(context).tvdb else ""
        return own.ifBlank { BuildConfig.TVDB_API_KEY }
    }

    fun setTvdb(context: Context, key: String) = save(context) { it.copy(tvdb = key.trim()) }

    /** Round 136: blank = Seekr is off. */
    fun seekr(context: Context): String = load(context).seekr

    fun setSeekr(context: Context, key: String) = save(context) { it.copy(seekr = key.trim()) }

    private fun save(context: Context, change: (Keys) -> Keys) {
        val next = change(load(context))
        prefs(context).edit { putString(TVDB, next.tvdb); putString(SEEKR, next.seekr) }
        _keys.value = next
    }

    /** "Not set" or the last four characters, like the MDBList and Anime-Skip rows. */
    fun masked(key: String, notSet: String): String =
        if (key.isBlank()) notSet else "••••" + key.takeLast(4)
}
