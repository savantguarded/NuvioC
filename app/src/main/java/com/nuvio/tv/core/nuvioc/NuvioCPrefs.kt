package com.nuvio.tv.core.nuvioc

import android.content.Context
import androidx.core.content.edit

// [fork] Nuvio C: small app-wide settings that official Nuvio has no place for. Plain
// SharedPreferences, so reading them costs nothing on the player's hot paths.
object NuvioCPrefs {
    private const val FILE = "nuvio_c_prefs"
    private const val KEY_PREFER_SDH = "prefer_sdh_subtitles"
    private const val KEY_SUBTITLE_FONT = "subtitle_font"

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    /** Player: prefer the SDH version of an embedded subtitle in your language. Off by default. */
    fun preferSdh(context: Context): Boolean = prefs(context).getBoolean(KEY_PREFER_SDH, false)

    /** [fork] round 69 SUB_SYNC_PILL: Settings › Subtitles "Show sync status" (on by default). */
    fun subSyncPill(context: Context): Boolean = prefs(context).getBoolean("sub_sync_pill", true)
    fun setSubSyncPill(context: Context, value: Boolean) { prefs(context).edit { putBoolean("sub_sync_pill", value) } }

    // [fork] round 105 SUB_SOURCE_105: which subtitle starts by itself when both exist in your language
    fun addonSubsFirst(context: Context): Boolean = prefs(context).getBoolean("addon_subs_first", false)
    fun setAddonSubsFirst(context: Context, value: Boolean) { prefs(context).edit { putBoolean("addon_subs_first", value) } }

    /** [fork] round 140 SPECIALS_140: season 0 on the details page, in its search and in the player's lists (on by default). */
    fun showSpecials(context: Context): Boolean = !com.nuvio.tv.NuvioCFeatures.SPECIALS_140 || prefs(context).getBoolean("show_specials", true)
    fun setShowSpecials(context: Context, value: Boolean) { prefs(context).edit { putBoolean("show_specials", value) } }

    /** [fork] round 115 SEEK_THUMBS_115: pictures while Left / Right is held in the player (on by default). */
    fun seekThumbs(context: Context): Boolean = prefs(context).getBoolean("seek_thumbs", true)
    fun setSeekThumbs(context: Context, value: Boolean) { prefs(context).edit { putBoolean("seek_thumbs", value) } }

    /** [fork] round 105 TRAILER_IDLE_FULL_105: seconds without a key, on Play, before a background trailer goes full screen; 0 = never. */
    fun trailerIdleFull(context: Context): Int = prefs(context).getInt("trailer_idle_full", TRAILER_IDLE_DEFAULT)
    fun setTrailerIdleFull(context: Context, seconds: Int) { prefs(context).edit { putInt("trailer_idle_full", seconds) } }
    const val TRAILER_IDLE_DEFAULT = 20

    fun setPreferSdh(context: Context, value: Boolean) {
        prefs(context).edit { putBoolean(KEY_PREFER_SDH, value) }
    }

    /** Player: subtitle font id (NuvioCSubtitleFont), "" = official default. */
    fun subtitleFont(context: Context): String = prefs(context).getString(KEY_SUBTITLE_FONT, "") ?: ""

    fun setSubtitleFont(context: Context, id: String) {
        prefs(context).edit { putString(KEY_SUBTITLE_FONT, id) }
    }
}
