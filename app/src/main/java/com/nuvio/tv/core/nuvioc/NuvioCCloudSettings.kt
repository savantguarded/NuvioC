package com.nuvio.tv.core.nuvioc

import android.content.Context
import android.content.SharedPreferences
import android.util.Log
import androidx.core.content.edit
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.nuvio.tv.NuvioCFeatures
import com.nuvio.tv.core.calendar.CalendarSettings
import com.nuvio.tv.core.calendar.CalendarSettingsDataStore
import com.nuvio.tv.core.calendar.normalizeCalendarWindowDays
import com.nuvio.tv.core.calendar.normalizeCalendarZoneOverride
import com.nuvio.tv.core.profile.ProfileManager
import com.nuvio.tv.data.local.ProfileDataStoreFactory
import com.nuvio.tv.ui.screens.calendar.NuvioCCalendarStart
import com.nuvio.tv.ui.screens.calendar.NuvioCCalendarViewStore
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull

// [fork] Nuvio C nuvio_c_cloud_settings (round 19, 2026-10-22).
//
// Nuvio C's own settings (the toggles and choices in its settings screens, not hidden titles,
// reminders or remembered states) ride along with official's per-profile settings sync, so a new TV
// signed in to the same Nuvio profile gets them. No server change: they are written as ONE extra
// string entry, "nuvio_c_settings", in the profile's layout_settings store, which official already
// uploads and downloads as part of its settings blob. Official ignores entries it doesn't know and
// carries them along unchanged.
//
// The TV's own stores stay the source of truth:
// - a fork setting changes on this TV -> the entry is rewritten -> official's sync uploads it;
// - the entry arrives changed from the cloud (another TV) -> it is applied to the fork's stores;
// - the entry is missing (cloud never had it, or a push from an app without it wiped it) -> this
//   TV's settings are written back, unless they are all still at their defaults (a fresh install
//   before its first download must never overwrite the cloud copy with defaults).
@Singleton
@OptIn(ExperimentalCoroutinesApi::class, FlowPreview::class)
class NuvioCCloudSettings @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val profiles: ProfileManager,
    private val factory: ProfileDataStoreFactory,
    private val calendar: CalendarSettingsDataStore,
    private val calendarView: NuvioCCalendarViewStore
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val mutex = Mutex()
    private val prefs: SharedPreferences by lazy { context.getSharedPreferences(PREFS, Context.MODE_PRIVATE) }
    private val viewPrefs: SharedPreferences by lazy { context.getSharedPreferences(VIEW_PREFS, Context.MODE_PRIVATE) }
    private val osdPrefs: SharedPreferences by lazy { context.getSharedPreferences("nuvio_c_osd", Context.MODE_PRIVATE) } // [fork] round 51 cloud_settings_all
    private val audioPrefs: SharedPreferences by lazy { context.getSharedPreferences("nuvio_c_audio", Context.MODE_PRIVATE) }
    private val keyPrefs: SharedPreferences by lazy { context.getSharedPreferences("nuvio_c_api_keys", Context.MODE_PRIVATE) }
    private var started = false

    fun start() {
        if (!NuvioCFeatures.NUVIO_C_CLOUD_SETTINGS || started) return
        started = true
        scope.launch {
            runCatching {
                profiles.activeProfileId.flatMapLatest { profile ->
                    combine(
                        factory.get(profile, LAYOUT).data.map { it[ENTRY] }.let { entry -> // [fork] round 69 shuffle_sync: + this profile's episode shuffle choices
                            if (!NuvioCFeatures.SHUFFLE_SYNC) entry
                            else combine(entry, factory.get(profile, SHUFFLE_STORE).data) { e, shuffle ->
                                shuffleEncoded = NuvioCRound69Rules.encodeShuffle(
                                    com.nuvio.tv.data.local.readShuffleSettings(shuffle).mapValues { (_, v) -> v.enabled to v.includeWatched }
                                )
                                e
                            }
                        },
                        calendar.settings,
                        prefsTicks(prefs),
                        prefsTicks(viewPrefs),
                        combine(prefsTicks(osdPrefs), prefsTicks(audioPrefs), prefsTicks(keyPrefs), prefsTicks(explorePrefs), combine(prefsTicks(trendingPrefs), prefsTicks(healthPrefs), prefsTicks(activityPrefs), combine(prefsTicks(conciergePrefs), prefsTicks(queuePrefs)) { _, _ -> }) { _, _, _, _ -> }) { _, _, _, _, _ -> } // [fork] round 52: + Roulette; round 65: + profile background
                    ) { remote, _, _, _, _ -> profile to remote }
                }.debounce(400).collect { (profile, remote) -> reconcile(profile, remote) }
            }.onFailure { Log.w(TAG, "stopped", it) }
        }
    }

    // [fork] round 56 cloud_settings_per_profile: the profile whose settings are in the TV's stores right now
    @Volatile private var loadedFor: Int? = null

    private suspend fun reconcile(profile: Int, remote: String?) = mutex.withLock {
        if (NuvioCFeatures.CLOUD_SETTINGS_PER_PROFILE && loadedFor != profile) switchTo(profile, remote)
        val cal = calendar.current(profile)
        val local = encode(localValues(cal))
        if (NuvioCFeatures.CLOUD_SETTINGS_PER_PROFILE) prefs.edit { putString(localKey(profile), encode(localValues(cal) + localOnly())) }
        val lastKey = "cloud_last_p$profile"
        val last = prefs.getString(lastKey, null)
        when {
            remote == null -> {
                if (local == DEFAULTS) return@withLock
                write(profile, local)
                prefs.edit { putString(lastKey, local) }
                Log.i(TAG, "p$profile: cloud had no Nuvio C settings, wrote this TV's")
            }
            remote != last && remote != local -> {
                // Changed somewhere else: take it.
                val values = decode(remote) ?: return@withLock
                prefs.edit { putString(lastKey, remote) }
                apply(values)
                if (NuvioCFeatures.CLOUD_SETTINGS_PER_PROFILE) {
                    reloadCaches()
                    prefs.edit { putString(localKey(profile), encode(localValues(calendar.current(profile)) + localOnly())) }
                }
                Log.i(TAG, "p$profile: applied Nuvio C settings from the cloud")
            }
            remote != local -> {
                write(profile, local)
                prefs.edit { putString(lastKey, local) }
                Log.i(TAG, "p$profile: uploaded changed Nuvio C settings")
            }
            last != remote -> prefs.edit { putString(lastKey, remote) }
        }
    }

    /**
     * [fork] round 56 cloud_settings_per_profile. The fork's stores hold one set for the TV, so before this every profile
     * switch compared the new profile's cloud copy with the previous profile's values and uploaded those into it. Now
     * each profile keeps its own copy on this TV ("local_p<id>"), taken while it is active; on a switch that copy (else
     * the profile's cloud copy, else this TV's values the first time, else defaults) is put into the stores before any
     * comparison, and the player's remembered choices are read again. Calendar and Roulette choices were already per
     * profile, so a seed never touches them.
     */
    private suspend fun switchTo(profile: Int, remote: String?) {
        val own = prefs.getString(localKey(profile), null)
        val migrated = prefs.getBoolean(MIGRATED, false)
        val values = seedFor(own, remote, migrated)
        if (values != null) {
            apply(values)
            applyLocalOnly(values)
            if (values["seekr_key"] == null) NuvioCApiKeys.setSeekr(context, "") // [fork] round 136: a copy from before it: never the previous profile's key
        }
        if (!migrated) prefs.edit { putBoolean(MIGRATED, true) }
        loadedFor = profile
        reloadCaches()
        Log.i(TAG, "p$profile: settings loaded from " + when { own != null -> "this TV's copy"; remote != null -> "the cloud"; !migrated -> "this TV (first run)"; else -> "defaults" })
    }

    /** Values kept per profile on this TV but never uploaded (the saved night mode level). */
    private fun localOnly(): Map<String, JsonPrimitive> =
        mapOf("local_night_level" to JsonPrimitive(audioPrefs.getString("night_mode", "") ?: ""))

    private fun applyLocalOnly(v: Map<String, JsonPrimitive>) {
        v["local_night_level"]?.contentOrNull?.let { lvl -> audioPrefs.edit { if (lvl.isBlank()) remove("night_mode") else putString("night_mode", lvl) } }
    }

    private fun reloadCaches() = runCatching {
        com.nuvio.tv.ui.screens.player.NuvioCOsdStyle.reload(context)
        com.nuvio.tv.ui.screens.player.NuvioCOsdOrder.reload(context)
        com.nuvio.tv.ui.screens.player.NuvioCCleanOrder.reload(context)
        com.nuvio.tv.ui.screens.player.NuvioCNight.reload(context)
    }.onFailure { Log.w(TAG, "cache reload", it) }

    private fun localKey(profile: Int) = "local_p$profile"

    private suspend fun write(profile: Int, value: String) {
        factory.get(profile, LAYOUT).edit { it[ENTRY] = value }
    }

    // ---- which settings travel -----------------------------------------------------------------
    private fun localValues(cal: CalendarSettings): Map<String, JsonPrimitive> = sortedMapOf(
        "bg_trailer_muted" to JsonPrimitive(prefs.getBoolean("bg_trailer_muted", true)),
        "prefer_imdb_trailers" to JsonPrimitive(prefs.getBoolean("prefer_imdb_trailers", false)),
        "prefer_sdh_subtitles" to JsonPrimitive(prefs.getBoolean("prefer_sdh_subtitles", false)),
        "subtitle_font" to JsonPrimitive(prefs.getString("subtitle_font", "") ?: ""),
        "calendar_start" to JsonPrimitive(calendarView.start.value.name),
        "calendar_menu_visible" to JsonPrimitive(cal.menuVisible),
        "calendar_include_personal_lists" to JsonPrimitive(cal.includePersonalLists),
        "calendar_follow_other_services" to JsonPrimitive(cal.followOtherServices),
        "calendar_window_days" to JsonPrimitive(cal.windowDays),
        "calendar_zone_override" to JsonPrimitive(cal.zoneOverride ?: ""),
        "calendar_corner_message" to JsonPrimitive(cal.cornerMessage),
        "calendar_coming_up_row" to JsonPrimitive(cal.comingUpRow),
        "calendar_mdblist" to JsonPrimitive(cal.useMdbListCalendar),
        "calendar_tmdb_soon" to JsonPrimitive(cal.useTmdbSoonCalendar)
    ) + (if (NuvioCFeatures.CLOUD_SETTINGS_ALL) extraLocal() else emptyMap()) +
        (if (NuvioCFeatures.SYNC_PILL_CLOUD_74) mapOf("sub_sync_pill" to JsonPrimitive(prefs.getBoolean("sub_sync_pill", true))) else emptyMap()) + // [fork] round 74
        // [fork] round 105: the default subtitle source and the idle full-screen trailer
        mapOf("addon_subs_first" to JsonPrimitive(prefs.getBoolean("addon_subs_first", false)), "trailer_idle_full" to JsonPrimitive(prefs.getInt("trailer_idle_full", NuvioCPrefs.TRAILER_IDLE_DEFAULT))) +
        (if (NuvioCFeatures.SIDEBAR_FADE) mapOf("sidebar_fade" to JsonPrimitive(prefs.getBoolean(com.nuvio.tv.ui.components.NuvioCSidebarStyle.KEY, false))) else emptyMap()) + // [fork] round 69
        (if (NuvioCFeatures.SIDEBAR_PRISM) mapOf("sidebar_prism" to JsonPrimitive(prefs.getBoolean(com.nuvio.tv.ui.components.NuvioCSidebarStyle.KEY_PRISM, false))) else emptyMap()) + // [fork] round 101
        mapOf("sidebar_order" to JsonPrimitive(prefs.getString("sidebar_order", "") ?: "")) + // [fork] round 122: the sidebar's page order
        mapOf("insights_menu" to JsonPrimitive(prefs.getBoolean("insights_menu", true))) + // [fork] round 124
        mapOf("skip_sources" to JsonPrimitive(prefs.getString("skip_sources", "") ?: "")) + // [fork] round 113: skip sources, their order and switches
        mapOf("seek_thumbs" to JsonPrimitive(prefs.getBoolean("seek_thumbs", true))) + // [fork] round 115
        mapOf("show_specials" to JsonPrimitive(prefs.getBoolean("show_specials", true))) + // [fork] round 140
        mapOf(com.nuvio.tv.ui.components.NuvioCFocusMove106.KEY to JsonPrimitive(prefs.getBoolean(com.nuvio.tv.ui.components.NuvioCFocusMove106.KEY, false))) + // [fork] round 106
        (if (NuvioCFeatures.COMMENTS_V69B) mapOf("comment_sources" to JsonPrimitive(prefs.getString(com.nuvio.tv.ui.screens.settings.NuvioCCommentSourcesPref.KEY, null) ?: "trakt,imdb,tmdb")) else emptyMap()) // [fork] round 69b

    /** [fork] round 51 cloud_settings_all: controls style and button orders, night mode switches, the TheTVDB key. Never the passthrough switches (this TV only). */
    private fun extraLocal(): Map<String, JsonPrimitive> = mapOf(
        "osd_style" to JsonPrimitive(osdPrefs.getString("controls_style", "nuvio_c") ?: "nuvio_c"),
        "osd_order" to JsonPrimitive(osdPrefs.getString("button_order", "") ?: ""),
        "clean_order" to JsonPrimitive(osdPrefs.getString("clean_order", "") ?: ""),
        "night_enabled" to JsonPrimitive(audioPrefs.getBoolean("night_enabled", true)),
        "night_persist" to JsonPrimitive(audioPrefs.getBoolean("night_persist", false)),
        "tvdb_key" to JsonPrimitive(keyPrefs.getString("tvdb", "") ?: ""),
        "seekr_key" to JsonPrimitive(keyPrefs.getString("seekr", "") ?: "") // [fork] round 136
    ) + (if (NuvioCFeatures.CLOUD_SETTINGS_MORE) moreLocal() else emptyMap())

    // [fork] round 52 cloud_settings_more: the night mode schedule and this profile's Explore choices travel too (Roulette's until round 85)
    // [fork] round 85 EXPLORE: Explore's per-profile choices (Roulette's travelled the same way before)
    private val explorePrefs: SharedPreferences by lazy { context.getSharedPreferences(com.nuvio.tv.data.nuvioc.NuvioCExplorePrefs.PREFS, Context.MODE_PRIVATE) }
    /** An Explore value of the active profile (Roulette's choices moved over first). */
    private fun ex(key: String): String {
        com.nuvio.tv.data.nuvioc.NuvioCExplorePrefs.migrate(context, profiles.activeProfileId.value)
        return explorePrefs.getString(rk(key), "") ?: ""
    }
    private fun rk(key: String) = "p${profiles.activeProfileId.value}:$key"
    private fun moreLocal(): Map<String, JsonPrimitive> = mapOf(
        "night_auto" to JsonPrimitive(audioPrefs.getBoolean("night_auto", false)),
        "night_from_min" to JsonPrimitive(audioPrefs.getInt("night_from_min", 18 * 60)),
        "night_until_min" to JsonPrimitive(audioPrefs.getInt("night_until_min", 8 * 60)),
        "night_auto_level" to JsonPrimitive(audioPrefs.getString("night_auto_level", "medium") ?: "medium"),
        "explore_type" to JsonPrimitive(ex("type")),
        "explore_watch" to JsonPrimitive(ex("watch")),
        "explore_filters" to JsonPrimitive(ex("filters"))
    ) + (if (NuvioCFeatures.CLOUD_SETTINGS_65) syncLocal65() else emptyMap())

    // [fork] round 65 cloud_settings_65: the profile background's "from catalogs" and catalogs, and Roulette's sidebar,
    // catalogs / Automatic and source weights (all per profile already on the TV) travel with the profile
    private val trendingPrefs: SharedPreferences by lazy { context.getSharedPreferences("nuvio_c_trending", Context.MODE_PRIVATE) }
    private fun syncLocal65(): Map<String, JsonPrimitive> {
        val p = profiles.activeProfileId.value
        return mapOf(
            "profile_bg_catalogs_on" to JsonPrimitive(com.nuvio.tv.ui.components.NuvioCTrendingBg.catalogOnFor(context, p)),
            "profile_bg_catalog_keys" to JsonPrimitive(com.nuvio.tv.ui.components.NuvioCTrendingBg.catalogKeysFor(context, p).joinToString("|")),
            "explore_menu" to JsonPrimitive(ex("").let { explorePrefs.getBoolean(rk("menu"), true) }),
            "explore_region" to JsonPrimitive(ex("region")),
            "explore_saved" to JsonPrimitive(ex("saved"))
        ) + (if (NuvioCFeatures.SHUFFLE_SYNC) mapOf( // [fork] round 69: per-show episode shuffle on / off and include watched
            "episode_shuffle" to JsonPrimitive(shuffleEncoded)
        ) else emptyMap()) + (if (NuvioCFeatures.ADDON_HEALTH) mapOf( // [fork] round 67: status source addresses and on / off only
            "health_sources" to JsonPrimitive(com.nuvio.tv.core.nuvioc.health.NuvioCHealthSources.encoded(context, p))
        ) else emptyMap()) + (if (NuvioCFeatures.ACTIVITY) mapOf( // [fork] round 84: Activity in the sidebar, rows hidden from it
            "activity_menu" to JsonPrimitive(com.nuvio.tv.data.nuvioc.NuvioCActivityPrefs.menuFor(context, p)),
            "activity_hidden" to JsonPrimitive(com.nuvio.tv.data.nuvioc.NuvioCActivityPrefs.hiddenEncoded(context, p))
        ) else emptyMap()) + (if (NuvioCFeatures.CONCIERGE_109) mapOf( // [fork] round 109: Concierge's settings
            "concierge_home" to JsonPrimitive(com.nuvio.tv.data.nuvioc.NuvioCConciergePrefs.homeFor(context, p)),
            "concierge_menu" to JsonPrimitive(com.nuvio.tv.data.nuvioc.NuvioCConciergePrefs.menuFor(context, p)),
            "concierge_adventure" to JsonPrimitive(com.nuvio.tv.data.nuvioc.NuvioCConciergePrefs.adventureFor(context, p)),
            "concierge_leave_out" to JsonPrimitive(com.nuvio.tv.data.nuvioc.NuvioCConciergePrefs.leaveOutFor(context, p))
        ) else emptyMap()) + (if (NuvioCFeatures.QUEUE_120 || NuvioCFeatures.AUTO_SKIP_KEPT_120) mapOf( // [fork] round 120: the queue and Auto skip intro as chosen in the player
            "queues_128" to JsonPrimitive(com.nuvio.tv.data.nuvioc.NuvioCQueue.queueEncoded(context, p)),
            "auto_intros_128" to JsonPrimitive(com.nuvio.tv.data.nuvioc.NuvioCQueue.introEncoded(context, p))
        ).filterValues { it.content.isNotEmpty() } else emptyMap())
    }

    private val queuePrefs: SharedPreferences by lazy { context.getSharedPreferences(com.nuvio.tv.data.nuvioc.NuvioCQueue.PREFS, Context.MODE_PRIVATE) } // [fork] round 120

    // [fork] round 109 CONCIERGE_109: Concierge's per-profile settings
    private val conciergePrefs: SharedPreferences by lazy { context.getSharedPreferences(com.nuvio.tv.data.nuvioc.NuvioCConciergePrefs.PREFS, Context.MODE_PRIVATE) }

    // [fork] round 84 ACTIVITY: the Activity page's per-profile values
    private val activityPrefs: SharedPreferences by lazy { context.getSharedPreferences(com.nuvio.tv.data.nuvioc.NuvioCActivityPrefs.PREFS, Context.MODE_PRIVATE) }

    // [fork] round 67 addon_health: Service health status sources (per profile)
    private val healthPrefs: SharedPreferences by lazy { context.getSharedPreferences(com.nuvio.tv.core.nuvioc.health.NuvioCHealthSources.PREFS, Context.MODE_PRIVATE) }

    // [fork] round 69 shuffle_sync: the active profile's episode shuffle choices, encoded (kept fresh by start()'s flow)
    @Volatile private var shuffleEncoded: String = ""

    private suspend fun applyShuffle(profile: Int, raw: String) {
        if (raw == shuffleEncoded) return
        val wanted = NuvioCRound69Rules.decodeShuffle(raw)
        factory.get(profile, SHUFFLE_STORE).edit { prefs ->
            prefs.asMap().keys.filter { it.name.startsWith("enabled:") || it.name.startsWith("watched:") }.forEach { prefs.remove(it) }
            wanted.forEach { (id, v) ->
                prefs[androidx.datastore.preferences.core.booleanPreferencesKey("enabled:$id")] = v.first
                prefs[androidx.datastore.preferences.core.booleanPreferencesKey("watched:$id")] = v.second
            }
        }
        shuffleEncoded = raw
    }

    private suspend fun applySynced65(v: Map<String, JsonPrimitive>) {
        val p = profiles.activeProfileId.value
        if (NuvioCFeatures.SHUFFLE_SYNC) v["episode_shuffle"]?.contentOrNull?.let { applyShuffle(p, it) } // [fork] round 69
        if (NuvioCFeatures.ADDON_HEALTH) v["health_sources"]?.contentOrNull?.let { com.nuvio.tv.core.nuvioc.health.NuvioCHealthSources.applyEncoded(context, p, it) } // [fork] round 67
        if (NuvioCFeatures.ACTIVITY) com.nuvio.tv.data.nuvioc.NuvioCActivityPrefs.applySynced( // [fork] round 84
            context, p, v["activity_menu"]?.booleanOrNull, v["activity_hidden"]?.contentOrNull
        )
        if (NuvioCFeatures.CONCIERGE_109) com.nuvio.tv.data.nuvioc.NuvioCConciergePrefs.applySynced( // [fork] round 109
            context, p, v["concierge_home"]?.booleanOrNull, v["concierge_menu"]?.booleanOrNull, v["concierge_adventure"]?.contentOrNull, v["concierge_leave_out"]?.contentOrNull
        )
        if (NuvioCFeatures.QUEUE_120 || NuvioCFeatures.AUTO_SKIP_KEPT_120) com.nuvio.tv.data.nuvioc.NuvioCQueue.applySynced(context, p, (v["queues_128"] ?: v["queue_120"])?.contentOrNull, (v["auto_intros_128"] ?: v["auto_intro_120"])?.contentOrNull) // [fork] round 120: the newest change wins
        com.nuvio.tv.ui.components.NuvioCTrendingBg.applySynced(
            context, p,
            v["profile_bg_catalogs_on"]?.booleanOrNull,
            v["profile_bg_catalog_keys"]?.contentOrNull?.split('|')?.filter { it.isNotBlank() }
        )
        explorePrefs.edit {
            v["explore_menu"]?.booleanOrNull?.let { putBoolean(rk("menu"), it) }
            listOf("region", "saved").forEach { key ->
                v["explore_$key"]?.contentOrNull?.let { if (it.isBlank()) remove(rk(key)) else putString(rk(key), it) }
            }
        }
    }

    private suspend fun apply(v: Map<String, JsonPrimitive>) {
        prefs.edit {
            v["bg_trailer_muted"]?.booleanOrNull?.let { putBoolean("bg_trailer_muted", it) }
            v["prefer_imdb_trailers"]?.booleanOrNull?.let { putBoolean("prefer_imdb_trailers", it) }
            v["prefer_sdh_subtitles"]?.booleanOrNull?.let { putBoolean("prefer_sdh_subtitles", it) }
            v["subtitle_font"]?.contentOrNull?.let { putString("subtitle_font", it) }
            // [fork] round 105: a copy saved before these existed means their defaults, never the previous profile's choice
            v["addon_subs_first"]?.booleanOrNull.let { if (it == null) remove("addon_subs_first") else putBoolean("addon_subs_first", it) }
            v["trailer_idle_full"]?.intOrNull.let { if (it == null) remove("trailer_idle_full") else putInt("trailer_idle_full", it.coerceIn(0, 120)) }
            v["sidebar_order"]?.contentOrNull.let { if (it.isNullOrBlank()) remove("sidebar_order") else putString("sidebar_order", it) } // [fork] round 122
            v["insights_menu"]?.booleanOrNull.let { if (it == null) remove("insights_menu") else putBoolean("insights_menu", it) } // [fork] round 124
            v["skip_sources"]?.contentOrNull.let { if (it.isNullOrBlank()) remove("skip_sources") else putString("skip_sources", it) } // [fork] round 113
            v["seek_thumbs"]?.booleanOrNull.let { if (it == null) remove("seek_thumbs") else putBoolean("seek_thumbs", it) } // [fork] round 115
            v["show_specials"]?.booleanOrNull.let { if (it == null) remove("show_specials") else putBoolean("show_specials", it) } // [fork] round 140
            com.nuvio.tv.ui.components.NuvioCFocusMove106.KEY.let { k -> v[k]?.booleanOrNull.let { if (it == null) remove(k) else putBoolean(k, it) } } // [fork] round 106
            if (NuvioCFeatures.SYNC_PILL_CLOUD_74) v["sub_sync_pill"]?.booleanOrNull?.let { putBoolean("sub_sync_pill", it) } // [fork] round 74
            if (NuvioCFeatures.SIDEBAR_FADE) v["sidebar_fade"]?.booleanOrNull?.let { putBoolean(com.nuvio.tv.ui.components.NuvioCSidebarStyle.KEY, it) } // [fork] round 69
            if (NuvioCFeatures.SIDEBAR_PRISM) v["sidebar_prism"]?.booleanOrNull?.let { putBoolean(com.nuvio.tv.ui.components.NuvioCSidebarStyle.KEY_PRISM, it) } // [fork] round 101
            if (NuvioCFeatures.COMMENTS_V69B) v["comment_sources"]?.contentOrNull?.let { putString(com.nuvio.tv.ui.screens.settings.NuvioCCommentSourcesPref.KEY, it) } // [fork] round 69b
        }
        com.nuvio.tv.ui.components.NuvioCFocusMove106.reload(context) // [fork] round 106
        com.nuvio.tv.ui.components.NuvioCSidebarOrder122.reload(context) // [fork] round 122
        com.nuvio.tv.ui.components.NuvioCInsightsMenu124.reload(context) // [fork] round 124
        if (NuvioCFeatures.SIDEBAR_FADE || NuvioCFeatures.SIDEBAR_PRISM) com.nuvio.tv.ui.components.NuvioCSidebarStyle.reload(context)
        v["calendar_start"]?.contentOrNull
            ?.let { runCatching { NuvioCCalendarStart.valueOf(it) }.getOrNull() }
            ?.let { if (it != calendarView.start.value) calendarView.setStart(it) }
        val cal = calendar.current()
        v["calendar_menu_visible"]?.booleanOrNull?.let { if (it != cal.menuVisible) calendar.setMenuVisible(it) }
        v["calendar_include_personal_lists"]?.booleanOrNull?.let { if (it != cal.includePersonalLists) calendar.setIncludePersonalLists(it) }
        v["calendar_follow_other_services"]?.booleanOrNull?.let { if (it != cal.followOtherServices) calendar.setFollowOtherServices(it) }
        v["calendar_window_days"]?.intOrNull?.let { if (normalizeCalendarWindowDays(it) != cal.windowDays) calendar.setWindowDays(it) }
        v["calendar_zone_override"]?.contentOrNull?.let { zone ->
            val wanted = normalizeCalendarZoneOverride(zone)
            if (wanted != cal.zoneOverride) calendar.setZoneOverride(wanted)
        }
        v["calendar_corner_message"]?.booleanOrNull?.let { if (it != cal.cornerMessage) calendar.setCornerMessage(it) }
        v["calendar_coming_up_row"]?.booleanOrNull?.let { if (it != cal.comingUpRow) calendar.setComingUpRow(it) }
        v["calendar_mdblist"]?.booleanOrNull?.let { if (it != cal.useMdbListCalendar) calendar.setUseMdbListCalendar(it) }
        v["calendar_tmdb_soon"]?.booleanOrNull?.let { if (it != cal.useTmdbSoonCalendar) calendar.setUseTmdbSoonCalendar(it) }
        if (NuvioCFeatures.CLOUD_SETTINGS_ALL) {
            osdPrefs.edit {
                v["osd_style"]?.contentOrNull?.takeIf { it == "nuvio_c" || it == "clean" }?.let { putString("controls_style", it) }
                v["osd_order"]?.contentOrNull?.let { if (it.isBlank()) remove("button_order") else putString("button_order", it) }
                v["clean_order"]?.contentOrNull?.let { if (it.isBlank()) remove("clean_order") else putString("clean_order", it) }
            }
            audioPrefs.edit {
                v["night_enabled"]?.booleanOrNull?.let { putBoolean("night_enabled", it) }
                v["night_persist"]?.booleanOrNull?.let { putBoolean("night_persist", it) }
            }
            v["tvdb_key"]?.contentOrNull?.let { com.nuvio.tv.core.nuvioc.NuvioCApiKeys.setTvdb(context, it) }
            v["seekr_key"]?.contentOrNull?.let { NuvioCApiKeys.setSeekr(context, it) } // [fork] round 136: a TV with an older build doesn't send it: this one stays
        }
        if (NuvioCFeatures.CLOUD_SETTINGS_MORE) { // [fork] round 52: a key the entry doesn't have keeps this TV's value
            audioPrefs.edit {
                v["night_auto"]?.booleanOrNull?.let { putBoolean("night_auto", it) }
                v["night_from_min"]?.intOrNull?.let { putInt("night_from_min", it.coerceIn(0, 24 * 60 - 1)) }
                v["night_until_min"]?.intOrNull?.let { putInt("night_until_min", it.coerceIn(0, 24 * 60 - 1)) }
                v["night_auto_level"]?.contentOrNull?.takeIf { it in setOf("light", "medium", "strong") }?.let { putString("night_auto_level", it) }
            }
            explorePrefs.edit {
                listOf("type", "watch", "filters").forEach { key ->
                    v["explore_$key"]?.contentOrNull?.let { if (it.isBlank()) remove(rk(key)) else putString(rk(key), it) }
                }
            }
            if (NuvioCFeatures.CLOUD_SETTINGS_65) applySynced65(v) // [fork] round 65
        }
    }

    companion object {
        private const val TAG = "NuvioCCloudSettings"
        private const val PREFS = "nuvio_c_prefs"
        private const val VIEW_PREFS = "nuvio_c_calendar_view"
        private const val LAYOUT = "layout_settings"
        private val ENTRY = stringPreferencesKey("nuvio_c_settings")
        private const val SHUFFLE_STORE = "episode_shuffle" // [fork] round 69: EpisodeShuffleStore's per-profile store
        private const val MIGRATED = "per_profile_migrated" // [fork] round 56

        /** Same keys and order every time, so equal settings give an equal string. */
        fun encode(values: Map<String, JsonPrimitive>): String =
            JsonObject(values.toSortedMap() + ("v" to JsonPrimitive(1))).toString()

        fun decode(text: String): Map<String, JsonPrimitive>? = runCatching {
            (Json.parseToJsonElement(text) as JsonObject).mapNotNull { (k, v) -> (v as? JsonPrimitive)?.let { k to it } }.toMap()
        }.getOrNull()

        /**
         * [fork] round 56: what a profile's settings start from when it becomes active: its own copy on this TV, else
         * its cloud copy, else (first run with this build) nothing, so this TV's current values stay, else the defaults
         * without Calendar and Roulette keys (those stores are already per profile). Pure, for tests.
         */
        fun seedFor(own: String?, remote: String?, migrated: Boolean): Map<String, JsonPrimitive>? = when {
            own != null -> decode(own)
            remote != null -> decode(remote)
            !migrated -> null
            else -> decode(DEFAULTS)?.filterKeys { !it.startsWith("calendar_") && !it.startsWith("roulette_") && !it.startsWith("explore_") }
        }

        /**
         * [fork] round 74: keys of the fork's own settings files that stay on this TV on purpose (tests check every
         * setting key in NuvioCPrefs is either travelling, in [DEFAULTS], or listed here).
         */
        val THIS_TV_ONLY: Set<String> = emptySet()

        /** Every travelling setting at its default (fresh install). */
        val DEFAULTS: String = encode(
            sortedMapOf(
                "bg_trailer_muted" to JsonPrimitive(true),
                "prefer_imdb_trailers" to JsonPrimitive(false),
                "prefer_sdh_subtitles" to JsonPrimitive(false),
                "addon_subs_first" to JsonPrimitive(false), // [fork] round 105
                "focus_glide" to JsonPrimitive(false), // [fork] round 106
                "skip_sources" to JsonPrimitive(""), // [fork] round 113
                "sidebar_order" to JsonPrimitive(""), // [fork] round 122
                "insights_menu" to JsonPrimitive(true), // [fork] round 124
                "seek_thumbs" to JsonPrimitive(true), // [fork] round 115
                "show_specials" to JsonPrimitive(true), // [fork] round 140
                "trailer_idle_full" to JsonPrimitive(NuvioCPrefs.TRAILER_IDLE_DEFAULT),
                "subtitle_font" to JsonPrimitive(""),
                "calendar_start" to JsonPrimitive(NuvioCCalendarStart.LAST_USED.name),
                "calendar_menu_visible" to JsonPrimitive(CalendarSettings().menuVisible),
                "calendar_include_personal_lists" to JsonPrimitive(CalendarSettings().includePersonalLists),
                "calendar_follow_other_services" to JsonPrimitive(CalendarSettings().followOtherServices),
                "calendar_window_days" to JsonPrimitive(CalendarSettings().windowDays),
                "calendar_zone_override" to JsonPrimitive(""),
                "calendar_corner_message" to JsonPrimitive(CalendarSettings().cornerMessage),
                "calendar_coming_up_row" to JsonPrimitive(CalendarSettings().comingUpRow),
                "calendar_mdblist" to JsonPrimitive(CalendarSettings().useMdbListCalendar),
                "calendar_tmdb_soon" to JsonPrimitive(CalendarSettings().useTmdbSoonCalendar)
            ) + (if (NuvioCFeatures.SYNC_PILL_CLOUD_74) mapOf("sub_sync_pill" to JsonPrimitive(true)) else emptyMap()) +
                (if (NuvioCFeatures.SIDEBAR_FADE) mapOf("sidebar_fade" to JsonPrimitive(false)) else emptyMap()) + (if (NuvioCFeatures.COMMENTS_V69B) mapOf("comment_sources" to JsonPrimitive("trakt,imdb,tmdb")) else emptyMap()) + (if (NuvioCFeatures.CLOUD_SETTINGS_ALL) mapOf(
                "osd_style" to JsonPrimitive("nuvio_c"),
                "osd_order" to JsonPrimitive(""),
                "clean_order" to JsonPrimitive(""),
                "night_enabled" to JsonPrimitive(true),
                "night_persist" to JsonPrimitive(false),
                "tvdb_key" to JsonPrimitive(""),
                "seekr_key" to JsonPrimitive("") // [fork] round 136
            ) else emptyMap()) + (if (NuvioCFeatures.CLOUD_SETTINGS_MORE) mapOf(
                "night_auto" to JsonPrimitive(false),
                "night_from_min" to JsonPrimitive(18 * 60),
                "night_until_min" to JsonPrimitive(8 * 60),
                "night_auto_level" to JsonPrimitive("medium"),
                "explore_type" to JsonPrimitive(""),
                "explore_watch" to JsonPrimitive(""),
                "explore_filters" to JsonPrimitive("")
            ) else emptyMap())
        )

        private fun prefsTicks(p: SharedPreferences) = callbackFlow {
            val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
                if (key == null || !(key.startsWith("cloud_last_") || key.startsWith("local_p") || key.startsWith("fmt:") || key == MIGRATED)) trySend(Unit)
            }
            p.registerOnSharedPreferenceChangeListener(listener)
            awaitClose { p.unregisterOnSharedPreferenceChangeListener(listener) }
        }.onStart { emit(Unit) }
    }
}
