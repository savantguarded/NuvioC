package com.nuvio.tv.data.nuvioc

// [fork] Nuvio C round 84 ACTIVITY: the small per-profile stores behind the Activity page.
// - NuvioCActivityPrefs: "Show Activity in the sidebar" and the rows hidden with Hide from Activity. Kept per profile in
//   nuvio_c_activity ("p<id>:menu", "p<id>:hidden"); both travel with the profile's synced Nuvio C settings.
// - NuvioCActivityPlayLog: when this TV started and stopped each play (ACTIVITY_PLAY_LOG), one small file per profile,
//   written once at the start and once at the stop of a play, off the main thread.

import android.content.Context
import android.util.Log
import androidx.core.content.edit
import com.nuvio.tv.NuvioCFeatures
import com.nuvio.tv.core.nuvioc.NuvioCActiveProfile
import com.nuvio.tv.core.nuvioc.NuvioCActivityRules
import com.nuvio.tv.core.nuvioc.NuvioCPlayRecord
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

object NuvioCActivityPrefs {
    const val PREFS = "nuvio_c_activity"

    private val _menu = MutableStateFlow(true)
    /** The active profile shows Activity in the sidebar. */
    val menu: StateFlow<Boolean> = _menu.asStateFlow()

    private val _hidden = MutableStateFlow<Set<String>>(emptySet())
    /** The active profile's hidden rows ([NuvioCActivityRules.hideKey]). */
    val hidden: StateFlow<Set<String>> = _hidden.asStateFlow()

    private fun prefs(context: Context) = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
    private fun k(profile: Int, key: String) = "p$profile:$key"

    /** Reads the active profile's values (on start, on a profile switch and after a synced change). */
    fun reload(context: Context, profile: Int = NuvioCActiveProfile.id()) {
        val p = prefs(context)
        _menu.value = NuvioCFeatures.ACTIVITY && p.getBoolean(k(profile, "menu"), true)
        _hidden.value = p.getStringSet(k(profile, "hidden"), emptySet()).orEmpty().toSet()
    }

    fun setMenu(context: Context, on: Boolean, profile: Int = NuvioCActiveProfile.id()) {
        prefs(context).edit { putBoolean(k(profile, "menu"), on) }
        reload(context, profile)
    }

    fun hide(context: Context, key: String, profile: Int = NuvioCActiveProfile.id()) = setHidden(context, _hidden.value + key, profile)
    fun unhide(context: Context, key: String, profile: Int = NuvioCActiveProfile.id()) = setHidden(context, _hidden.value - key, profile)

    private fun setHidden(context: Context, keys: Set<String>, profile: Int) {
        // newest last; a long-lived profile keeps the last 1000 hidden rows
        val kept = if (keys.size > 1000) keys.toList().takeLast(1000).toSet() else keys
        prefs(context).edit { putStringSet(k(profile, "hidden"), kept) }
        reload(context, profile)
    }

    /** For the synced settings: this profile's values, encoded. */
    fun menuFor(context: Context, profile: Int): Boolean = prefs(context).getBoolean(k(profile, "menu"), true)
    fun hiddenEncoded(context: Context, profile: Int): String = encodeHidden(prefs(context).getStringSet(k(profile, "hidden"), emptySet()).orEmpty())

    fun applySynced(context: Context, profile: Int, menu: Boolean?, hiddenRaw: String?) {
        prefs(context).edit {
            menu?.let { putBoolean(k(profile, "menu"), it) }
            hiddenRaw?.let { putStringSet(k(profile, "hidden"), decodeHidden(it)) }
        }
        if (profile == NuvioCActiveProfile.id()) reload(context, profile)
    }

    /** Sorted, one per line, so equal sets give an equal string. Pure, for tests. */
    fun encodeHidden(keys: Set<String>): String = keys.sorted().joinToString("\n")
    fun decodeHidden(raw: String): Set<String> = raw.split('\n').map { it.trim() }.filter { it.isNotEmpty() }.toSet()
}

object NuvioCActivityPlayLog {
    private const val TAG = "NuvioCActivityLog"
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val lock = Mutex()
    @Volatile private var appContext: Context? = null

    /** The play this player is on (profile, content, season, episode), so a stop closes the right record. */
    private data class Open(val profile: Int, val contentId: String, val season: Int?, val episode: Int?)
    @Volatile private var open: Open? = null
    @Volatile private var lastSeenMs: Long = 0L

    fun install(context: Context) { appContext = context.applicationContext }

    private fun file(context: Context, profile: Int) = File(context.filesDir, "nuvio_c_activity_log_p$profile.json")

    /** Player start (first frame on the way): opens a record. */
    fun start(contentId: String?, season: Int?, episode: Int?) {
        if (!NuvioCFeatures.ACTIVITY || !NuvioCFeatures.ACTIVITY_PLAY_LOG || contentId.isNullOrBlank()) return
        val profile = NuvioCActiveProfile.id()
        val now = System.currentTimeMillis()
        val previous = open
        open = Open(profile, contentId, season, episode)
        lastSeenMs = now
        write(profile) { log ->
            val closed = previous?.let { NuvioCActivityRules.logStop(log, it.contentId, it.season, it.episode, now) } ?: log
            NuvioCActivityRules.logStart(closed, contentId, season, episode, now)
        }
    }

    /** Progress saved: the play is still on. A different episode in the same player (Next) closes one and opens the next. */
    fun touch(contentId: String?, season: Int?, episode: Int?) {
        if (!NuvioCFeatures.ACTIVITY || !NuvioCFeatures.ACTIVITY_PLAY_LOG || contentId.isNullOrBlank()) return
        val o = open
        if (o == null || o.contentId != contentId || o.season != season || o.episode != episode) {
            start(contentId, season, episode)
            return
        }
        lastSeenMs = System.currentTimeMillis()
    }

    /** Player released: closes the open record at the last moment it was seen playing. */
    fun stop() {
        val o = open ?: return
        open = null
        val at = lastSeenMs.takeIf { it > 0L } ?: System.currentTimeMillis()
        write(o.profile) { log -> NuvioCActivityRules.logStop(log, o.contentId, o.season, o.episode, at) }
    }

    private fun write(profile: Int, change: (List<NuvioCPlayRecord>) -> List<NuvioCPlayRecord>) {
        val context = appContext ?: return
        scope.launch {
            lock.withLock {
                runCatching {
                    val f = file(context, profile)
                    val next = change(readFile(f))
                    f.writeText(encode(next))
                }.onFailure { Log.w(TAG, "write failed: ${it.message}") }
            }
        }
    }

    /** This profile's records (oldest first). */
    suspend fun read(context: Context, profile: Int): List<NuvioCPlayRecord> = lock.withLock {
        runCatching { readFile(file(context, profile)) }.getOrDefault(emptyList())
    }

    private fun readFile(f: File): List<NuvioCPlayRecord> = if (!f.exists()) emptyList() else decode(f.readText())

    fun encode(log: List<NuvioCPlayRecord>): String = JSONArray().apply {
        log.forEach { r ->
            put(JSONObject().apply {
                put("c", r.contentId); r.season?.let { put("s", it) }; r.episode?.let { put("e", it) }
                put("a", r.startMs); put("b", r.stopMs)
            })
        }
    }.toString()

    fun decode(text: String): List<NuvioCPlayRecord> = runCatching {
        val arr = JSONArray(text)
        (0 until arr.length()).mapNotNull { i ->
            val o = arr.optJSONObject(i) ?: return@mapNotNull null
            NuvioCPlayRecord(
                contentId = o.optString("c").takeIf { it.isNotBlank() } ?: return@mapNotNull null,
                season = if (o.has("s")) o.optInt("s") else null,
                episode = if (o.has("e")) o.optInt("e") else null,
                startMs = o.optLong("a"),
                stopMs = o.optLong("b")
            )
        }
    }.getOrDefault(emptyList())
}
