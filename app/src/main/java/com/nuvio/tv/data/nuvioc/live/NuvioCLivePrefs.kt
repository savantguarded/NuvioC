package com.nuvio.tv.data.nuvioc.live

// [fork] Nuvio C round 111 LIVE_TV_111: Live TV's settings. Providers belong to this TV and are stored encrypted; favourites,
// recent channels and choices belong to the profile. Nothing here is synced.

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import com.nuvio.tv.core.nuvioc.NuvioCActiveProfile
import com.nuvio.tv.core.nuvioc.live.LiveProvider
import com.nuvio.tv.core.nuvioc.live.NuvioCLiveRules.Prefer
import com.nuvio.tv.core.profile.ProtectedProfilePreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class NuvioCLiveConfig(
    val menu: Boolean = true,
    val openGuide: Boolean = false,
    val startLast: Boolean = false,
    val prefer: Prefer = Prefer.BEST,
    val bigBuffer: Boolean = false,
    val reverse: Boolean = false,
    val matchRate: Boolean = false,
    val hideScores: Boolean = false,
    val remindEarly: Boolean = false,
    val leagues: Set<String> = emptySet(),
    val teams: Set<String> = emptySet(),
    val favourites: List<String> = emptyList(),
    val recent: List<String> = emptyList(),
    val hidden: Set<String> = emptySet(),
    val group: String = "",
    /** Round 116: the provider whose channels are shown; empty = all of them. */
    val playlist: String = ""
)

object NuvioCLivePrefs {
    private const val NAME = "nuvio_c_live"
    private const val SHARED = 0 // providers: one set for every profile on this TV

    private val _config = MutableStateFlow(NuvioCLiveConfig())
    val config: StateFlow<NuvioCLiveConfig> = _config.asStateFlow()
    private val _providers = MutableStateFlow<List<LiveProvider>>(emptyList())
    val providers: StateFlow<List<LiveProvider>> = _providers.asStateFlow()
    @Volatile private var profile = 1
    @Volatile private var secret: ProtectedProfilePreferences? = null

    private fun p(c: Context): SharedPreferences = c.applicationContext.getSharedPreferences(NAME, Context.MODE_PRIVATE)
    private fun box(c: Context) = secret ?: ProtectedProfilePreferences(c.applicationContext, "nuvio_c_live_login", "nuvio_c_live").also { secret = it }
    private fun k(key: String) = "p$profile:$key"

    fun load(c: Context, id: Int = NuvioCActiveProfile.id()) {
        profile = id
        if (_providers.value.isEmpty()) _providers.value = runCatching { LiveProvider.decode(box(c).read(SHARED)) }.getOrDefault(emptyList())
        val p = p(c)
        fun set(key: String) = p.getString(k(key), "").orEmpty().split('\n').filter { it.isNotEmpty() }
        _config.value = NuvioCLiveConfig(
            menu = p.getBoolean(k("menu"), true), openGuide = p.getBoolean(k("guide"), false), startLast = p.getBoolean(k("last"), false),
            prefer = Prefer.entries.firstOrNull { it.name == p.getString(k("prefer"), null) } ?: Prefer.BEST,
            bigBuffer = p.getBoolean(k("buffer"), false), reverse = p.getBoolean(k("reverse"), false), matchRate = p.getBoolean(k("rate"), false),
            hideScores = p.getBoolean(k("scores"), false), remindEarly = p.getBoolean(k("early"), false),
            leagues = if (p.contains(k("leagues"))) set("leagues").toSet() else NuvioCLiveSports.DEFAULT, teams = set("teams").toSet(),
            favourites = set("fav"), recent = set("recent"), hidden = set("hidden").toSet(), group = p.getString(k("group"), "").orEmpty(),
            playlist = p.getString(k("playlist"), "").orEmpty()
        )
    }

    private fun put(c: Context, change: SharedPreferences.Editor.() -> Unit) { p(c).edit { change() }; load(c, profile) }
    fun flag(c: Context, key: String, on: Boolean) = put(c) { putBoolean(k(key), on) }
    fun prefer(c: Context, v: Prefer) = put(c) { putString(k("prefer"), v.name) }
    fun group(c: Context, v: String) = put(c) { putString(k("group"), v) }
    fun playlist(c: Context, v: String) = put(c) { putString(k("playlist"), v) }
    /** The chosen playlist, or null for all: also when it was removed, or it is the only one. */
    fun shownPlaylist(): String? = _config.value.playlist.takeIf { com.nuvio.tv.NuvioCFeatures.LIVE_PLAYLISTS_116 && _providers.value.size > 1 && _providers.value.any { p -> p.id == it } }
    fun list(c: Context, key: String, v: Collection<String>) = put(c) { putString(k(key), v.joinToString("\n")) }

    fun toggleFavourite(c: Context, key: String) = _config.value.favourites.let { f -> list(c, "fav", if (key in f) f - key else f + key) }
    fun watched(c: Context, key: String) = list(c, "recent", (listOf(key) + (_config.value.recent - key)).take(20))
    fun toggleTeam(c: Context, team: String) = _config.value.teams.let { t -> list(c, "teams", if (team in t) t - team else t + team) }

    fun saveProviders(c: Context, list: List<LiveProvider>) {
        _providers.value = list
        runCatching { box(c).write(SHARED, LiveProvider.encode(list)) }
    }

    // ---- this TV ----
    fun dns(c: Context): String = p(c).getString("dns", "system").orEmpty()
    fun setDns(c: Context, v: String) = p(c).edit { putString("dns", v) }
    fun panes(c: Context): Int = p(c).getInt("panes", 0)
    fun setPanes(c: Context, v: Int) = p(c).edit { putInt("panes", v) }
    fun extraGuide(c: Context): String = p(c).getString("extra", "").orEmpty()
    fun setExtraGuide(c: Context, v: String) = p(c).edit { putString("extra", v) }

    // ---- kept per channel or team ----
    fun note(c: Context, kind: String, key: String): String = p(c).getString("$kind:$key", "").orEmpty()
    fun setNote(c: Context, kind: String, key: String, v: String) = p(c).edit { if (v.isEmpty()) remove("$kind:$key") else putString("$kind:$key", v) }
    fun clearNotes(c: Context, kind: String) = p(c).let { s -> s.edit { s.all.keys.filter { it.startsWith("$kind:") }.forEach(::remove) } }

    // ---- reminders: "start|title|channel key" ----
    fun reminders(c: Context): List<String> = p(c).getString(k("bells"), "").orEmpty().split('\n').filter { it.isNotEmpty() }
    fun toggleReminder(c: Context, start: Long, title: String, channel: String): Boolean {
        val id = "$start|${title.replace('|', ' ').replace('\n', ' ')}|$channel"
        val now = System.currentTimeMillis()
        val old = reminders(c).filter { (it.substringBefore('|').toLongOrNull() ?: 0) > now - 600_000L }
        val same = old.firstOrNull { it.startsWith("$start|") && it.split('|').getOrNull(1) == id.split('|')[1] }
        p(c).edit { putString(k("bells"), (if (same != null) old - same else old + id).joinToString("\n")) }
        return same == null
    }
    fun dropReminder(c: Context, id: String) = p(c).edit { putString(k("bells"), (reminders(c) - id).joinToString("\n")) }
}
