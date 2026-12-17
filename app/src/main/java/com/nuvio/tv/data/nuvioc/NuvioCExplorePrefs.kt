package com.nuvio.tv.data.nuvioc

// [fork] Nuvio C round 85 EXPLORE: Explore's per-profile settings on this TV (synced with the profile by
// NuvioCCloudSettings): sidebar on / off, region, type, the Unwatched chip, the current filters and Saved filters.
// On first read for a profile, Roulette's choices move over once (EXPLORE_MIGRATE_ROULETTE); Roulette's old keys
// are removed only after the new ones are written. Recent spins and the seen memory keep their own stores.

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import com.nuvio.tv.core.profile.ProfileManager
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

data class NuvioCExploreConfig(
    val menuVisible: Boolean = true,
    val region: String = NuvioCExploreRegion.DEFAULT,
    val type: NuvioCExploreType = NuvioCExploreType.MOVIES,
    val watch: NuvioCWatchFilter = NuvioCWatchFilter.UNWATCHED,
    val filters: NuvioCExploreFilters = NuvioCExploreFilters(),
    val saved: List<NuvioCExploreSaved> = emptyList(),
    /** Name of the saved set last loaded, while the filters still equal it ("IN USE"). */
    val inUse: String? = null
)

@Singleton
class NuvioCExplorePrefs @Inject constructor(
    @ApplicationContext private val context: Context,
    private val profiles: ProfileManager
) {
    private val prefs: SharedPreferences by lazy { context.getSharedPreferences(PREFS, Context.MODE_PRIVATE) }
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val _config = MutableStateFlow(NuvioCExploreConfig())
    val config: StateFlow<NuvioCExploreConfig> = _config.asStateFlow()

    // a profile sync (NuvioCCloudSettings) writes the store directly: read it again
    private val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
        if (key != null && key.startsWith("p$profile:")) scope.launch { val c = read(profile); if (c != _config.value) _config.value = c }
    }

    init {
        scope.launch { profiles.activeProfileId.collect { _config.value = read(it) } }
        prefs.registerOnSharedPreferenceChangeListener(listener)
    }

    private val profile: Int get() = profiles.activeProfileId.value

    /** Re-reads the active profile (after a sync wrote the store). */
    fun reload() { _config.value = read(profile) }

    private fun read(p: Int): NuvioCExploreConfig = runCatching {
        migrate(context, p)
        val filters = NuvioCExploreFilters.decode(prefs.getString(k(p, KEY_FILTERS), null))
        val inUse = prefs.getString(k(p, KEY_IN_USE), null)
        val saved = NuvioCExploreSavedCodec.decode(prefs.getString(k(p, KEY_SAVED), null))
        NuvioCExploreConfig(
            menuVisible = prefs.getBoolean(k(p, KEY_MENU), true),
            region = prefs.getString(k(p, KEY_REGION), null) ?: NuvioCExploreRegion.DEFAULT,
            type = NuvioCExploreType.of(prefs.getString(k(p, KEY_TYPE), null)),
            watch = NuvioCWatchFilter.entries.firstOrNull { it.key == prefs.getString(k(p, KEY_WATCH), null) } ?: NuvioCWatchFilter.UNWATCHED,
            filters = filters,
            saved = saved,
            inUse = inUse?.takeIf { name -> saved.firstOrNull { it.name == name }?.filters == filters }
        )
    }.getOrDefault(NuvioCExploreConfig())

    private fun update(block: SharedPreferences.Editor.(Int) -> Unit) {
        val p = profile
        prefs.edit { block(p) }
        _config.value = read(p)
    }

    fun setMenuVisible(on: Boolean) = update { putBoolean(k(it, KEY_MENU), on) }
    fun setRegion(code: String) = update { putString(k(it, KEY_REGION), code) }
    fun setType(type: NuvioCExploreType) = update { putString(k(it, KEY_TYPE), type.key) }
    fun setWatch(w: NuvioCWatchFilter) = update { putString(k(it, KEY_WATCH), w.key) }
    fun setFilters(f: NuvioCExploreFilters) = update { putString(k(it, KEY_FILTERS), f.encode()) }

    fun loadSaved(name: String) {
        val set = _config.value.saved.firstOrNull { it.name == name } ?: return
        update {
            putString(k(it, KEY_FILTERS), set.filters.encode())
            putString(k(it, KEY_IN_USE), name)
        }
    }

    fun saveCurrent(name: String) {
        val c = _config.value
        update {
            putString(k(it, KEY_SAVED), NuvioCExploreSavedCodec.encode(NuvioCExploreSavedCodec.saved(c.saved, name, c.filters, System.currentTimeMillis())))
            putString(k(it, KEY_IN_USE), name.trim())
        }
    }

    fun renameSaved(from: String, to: String) {
        val c = _config.value
        update {
            putString(k(it, KEY_SAVED), NuvioCExploreSavedCodec.encode(NuvioCExploreSavedCodec.renamed(c.saved, from, to)))
            if (c.inUse == from) putString(k(it, KEY_IN_USE), to.trim())
        }
    }

    fun updateSaved(name: String) {
        val c = _config.value
        update {
            putString(k(it, KEY_SAVED), NuvioCExploreSavedCodec.encode(NuvioCExploreSavedCodec.updated(c.saved, name, c.filters, System.currentTimeMillis())))
            putString(k(it, KEY_IN_USE), name)
        }
    }

    fun deleteSaved(name: String) {
        val c = _config.value
        update { putString(k(it, KEY_SAVED), NuvioCExploreSavedCodec.encode(NuvioCExploreSavedCodec.deleted(c.saved, name))) }
    }

    /** Puts a deleted set back (Undo). */
    fun restoreSaved(list: List<NuvioCExploreSaved>) = update { putString(k(it, KEY_SAVED), NuvioCExploreSavedCodec.encode(list)) }

    companion object {
        const val PREFS = "nuvio_c_explore"
        const val KEY_MENU = "menu"
        const val KEY_REGION = "region"
        const val KEY_TYPE = "type"
        const val KEY_WATCH = "watch"
        const val KEY_FILTERS = "filters"
        const val KEY_SAVED = "saved"
        const val KEY_IN_USE = "in_use"
        private const val KEY_MIGRATED = "migrated_roulette"
        private const val ROULETTE_PREFS = "nuvio_c_shuffle"
        /** Roulette keys (per profile) removed once Explore has its own. */
        private val ROULETTE_KEYS = listOf("menu", "kind", "mood", "unwatched", "watch_filter", "refine", "catalogs", "recent") +
            listOf("for_you", "trakt", "addon", "home", "library").map { "w_$it" }

        fun k(profile: Int, key: String) = "p$profile:$key"

        /** Once per profile: Roulette's choices become Explore's (plan A6). Safe to call often. */
        fun migrate(context: Context, profile: Int) {
            if (!com.nuvio.tv.NuvioCFeatures.EXPLORE_MIGRATE_ROULETTE) return
            val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            if (prefs.getBoolean(k(profile, KEY_MIGRATED), false)) return
            val old = context.getSharedPreferences(ROULETTE_PREFS, Context.MODE_PRIVATE)
            fun o(key: String) = k(profile, key)
            val had = ROULETTE_KEYS.any { old.contains(o(it)) }
            prefs.edit(commit = true) {
                if (had) {
                    val m = NuvioCExploreRules.fromRoulette(
                        refineEncoded = old.getString(o("refine"), null),
                        mood = old.getString(o("mood"), null),
                        kind = old.getString(o("kind"), null),
                        watch = old.getString(o("watch_filter"), null),
                        unwatched = old.getBoolean(o("unwatched"), true)
                    )
                    if (!prefs.contains(k(profile, KEY_MENU))) putBoolean(k(profile, KEY_MENU), old.getBoolean(o("menu"), true))
                    if (!prefs.contains(k(profile, KEY_TYPE))) putString(k(profile, KEY_TYPE), m.type.key)
                    if (!prefs.contains(k(profile, KEY_WATCH))) putString(k(profile, KEY_WATCH), m.watch.key)
                    if (!prefs.contains(k(profile, KEY_FILTERS))) putString(k(profile, KEY_FILTERS), m.filters.encode())
                }
                putBoolean(k(profile, KEY_MIGRATED), true)
            }
            // written (commit) first, then Roulette's keys go
            if (had) old.edit { ROULETTE_KEYS.forEach { remove(o(it)) } }
        }
    }
}
