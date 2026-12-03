package com.nuvio.tv.data.nuvioc

// [fork] Nuvio C round 73 LIBRARY_NAMES_73: watch history from some trackers (MDBList most of all) arrives without a
// title, and the Watched tabs then showed the bare ID ("tt45368240"), like official does in its own lists. A nameless
// title gets its name from TMDB once (find by IMDb ID); names are kept in memory and in one small file on the TV
// (ID -> name only, nothing personal), so it is never asked again. Lookups run one at a time in the background.

import android.content.Context
import android.util.Log
import com.nuvio.tv.NuvioCFeatures
import com.nuvio.tv.domain.model.LibraryEntry
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.json.JSONObject
import java.io.File
import java.util.concurrent.ConcurrentHashMap

object NuvioCTitleNames {
    private const val TAG = "NuvioCNames"
    private const val FILE = "nuvio_c_title_names.json"
    private const val MAX = 2000

    private val _names = MutableStateFlow<Map<String, String>>(emptyMap())
    /** IMDb ID -> title, for titles that came without a name. */
    val names: StateFlow<Map<String, String>> = _names.asStateFlow()

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val queued = ConcurrentHashMap.newKeySet<String>()
    private val failed = ConcurrentHashMap.newKeySet<String>() // asked once this run without an answer
    private val lock = Mutex()
    @Volatile private var loaded = false
    @Volatile private var appContext: Context? = null
    @Volatile private var lookup: (suspend (imdbId: String, show: Boolean) -> String?)? = null

    /** Set once by [NuvioCWatchedLibrary]: where the file lives and how a name is looked up. */
    fun install(context: Context, fetch: suspend (imdbId: String, show: Boolean) -> String?) {
        appContext = context.applicationContext
        lookup = fetch
        load()
    }

    /** True when [e] shows an ID instead of a name. Pure, for tests. */
    fun nameless(e: LibraryEntry): Boolean = e.name.isBlank() || e.name == e.id || e.name.matches(Regex("tt\\d+"))

    /** The IMDb ID to look a nameless entry up by, if it has one. Pure, for tests. */
    fun imdbOf(e: LibraryEntry): String? =
        e.imdbId?.takeIf { it.matches(Regex("tt\\d+")) } ?: e.id.takeIf { it.matches(Regex("tt\\d+")) }

    /** [list] with names filled in from [known]; nameless titles not known yet are looked up in the background. */
    fun fill(list: List<LibraryEntry>, known: Map<String, String> = _names.value): List<LibraryEntry> {
        if (!NuvioCFeatures.LIBRARY_NAMES_73 || list.isEmpty()) return list
        var changed = false
        val out = list.map { e ->
            if (!nameless(e)) return@map e
            val imdb = imdbOf(e) ?: return@map e
            val name = known[imdb]
            if (name != null) { changed = true; e.copy(name = name) } else { request(imdb, e.type == "series"); e }
        }
        return if (changed) out else list
    }

    private fun request(imdb: String, show: Boolean) {
        if (lookup == null || imdb in failed || !queued.add(imdb)) return
        scope.launch {
            lock.withLock {
                load()
                if (_names.value.containsKey(imdb)) return@withLock
                val name = runCatching { lookup?.invoke(imdb, show) }.getOrNull()?.trim()?.takeIf { it.isNotBlank() }
                if (name == null) { failed += imdb; return@withLock }
                val next = LinkedHashMap(_names.value).apply { put(imdb, name) }
                while (next.size > MAX) next.remove(next.keys.first())
                _names.value = next
                save(next)
            }
            queued.remove(imdb)
        }
    }

    private fun load() {
        if (loaded) return
        val ctx = appContext ?: return
        loaded = true
        runCatching {
            val f = File(ctx.filesDir, FILE)
            if (!f.exists()) return
            val o = JSONObject(f.readText())
            val m = LinkedHashMap<String, String>()
            o.keys().forEach { k -> o.optString(k).takeIf { it.isNotBlank() }?.let { m[k] = it } }
            _names.value = m
        }.onFailure { Log.w(TAG, "names file unreadable: ${it.message}") }
    }

    private fun save(m: Map<String, String>) {
        val ctx = appContext ?: return
        runCatching { File(ctx.filesDir, FILE).writeText(JSONObject(m as Map<*, *>).toString()) }
    }
}
