package com.nuvio.tv.core.nuvioc

// [fork] Nuvio C round 136 SEEKR_136: ready-made seek pictures from Seekr (seekr.tv), with the owner's own key. Its library
// (tv.seekr:seekr-core, Apache-2.0) does the lookup; the picture sheets are downloaded and cut here, one picture at a time, so
// a sheet (3200 x 1800) is never opened whole. One lookup a film; a sheet only once a key is held.

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BitmapRegionDecoder
import android.graphics.Rect
import android.os.SystemClock
import android.util.Log
import java.io.ByteArrayOutputStream
import java.util.concurrent.TimeUnit
import kotlin.math.abs
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.cancel
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import tv.seekr.previews.core.PreviewTrack
import tv.seekr.previews.core.SeekrContent
import tv.seekr.previews.core.SeekrPreviews
import tv.seekr.previews.core.TrackResult

/** Seekr's pictures of one film. Nothing here throws, and nothing runs unless asked. */
internal class NuvioCSeekr136(
    private val key: String,
    private val title: () -> NuvioCRound136Rules.Title?,
    private val lengthMs: () -> Long,
    private val atMs: () -> Long,
    private val ratio: () -> Float?
) {
    class Shot(val bitmap: Bitmap, val timeMs: Long)

    @Volatile private var track: PreviewTrack? = null
    @Volatile private var askedFor = 0L
    @Volatile private var over = false
    private var asks = 0
    private var retryAt = 0L
    private var badSheets = 0
    private val asking = Mutex()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val sheets = LinkedHashMap<String, Deferred<BitmapRegionDecoder?>>(8, 0.75f, true)

    /** Its pictures are of this cut, as far as is known now. */
    fun fits(tvCanMake: Boolean): Boolean {
        val t = track ?: return false
        return NuvioCRound136Rules.fits(NuvioCRound136Rules.apart(t.sourceDurationMs, t.scale, lengthMs()), t.exact, tvCanMake)
    }

    /** Same, asking Seekr first if that hasn't happened. */
    suspend fun ready(tvCanMake: Boolean): Boolean {
        asking.withLock { look() }
        return fits(tvCanMake)
    }

    private suspend fun look() {
        val length = lengthMs()
        if (over || length < NuvioCRound136Rules.SHORTEST_MS) return
        // a length still that of the film before asks for the wrong version: once more with the right one
        if (track != null && abs(askedFor - length) <= NuvioCRound136Rules.SAME_CUT_MS) return
        val now = SystemClock.elapsedRealtime()
        if (now < retryAt || now < quietUntil || refused == key) return
        if (asks >= MOST_ASKS) { over = true; return }
        val content = when (val t = title()) {
            null -> { over = true; return }
            is NuvioCRound136Rules.Title.Movie -> SeekrContent.Movie(tmdbId = t.tmdb, imdbId = t.imdb)
            is NuvioCRound136Rules.Title.Episode -> SeekrContent.Episode(showTmdbId = t.tmdb, showImdbId = t.imdb, season = t.season, episode = t.episode)
            is NuvioCRound136Rules.Title.Anime -> SeekrContent.Anime(kitsuId = t.kitsu, episode = t.episode)
        }
        asks++
        askedFor = length
        track = null
        when (val r = client(key).lookupTrack(content, length, atMs().coerceIn(0L, length))) {
            is TrackResult.Found -> track = r.track
            is TrackResult.NoPreviews -> over = true
            is TrackResult.Rejected -> { over = true; refused = key }
            is TrackResult.RateLimited -> { over = true; quietUntil = now + (r.retryAfterSec ?: 600).coerceIn(60, 86_400) * 1000L }
            is TrackResult.Unavailable -> retryAt = now + RETRY_MS
        }
        Log.i(TAG, track?.let { "found, ${it.size} pictures, ${NuvioCRound136Rules.apart(it.sourceDurationMs, it.scale, length)} ms apart in length" } ?: "nothing for this one")
    }

    /** The picture nearest to [ms]; null when it can't be had or [wanted] says nobody waits for it any more. */
    suspend fun picture(ms: Long, wanted: () -> Boolean): Shot? {
        val t = track ?: return null
        val here = t.cueAt(ms) ?: return null
        val cue = if (NuvioCRound136Rules.nextIsNearer(ms, here.startMs, here.endMs)) t.cueAt(here.endMs) ?: here else here
        val sheet = sheet(cue.tile.sheetUrl) ?: return null
        if (!wanted()) return null
        return withContext(Dispatchers.Default) {
            runCatching {
                val tile = cue.tile
                val (x, y, w, h) = NuvioCRound136Rules.withoutBars(tile.w, tile.h, ratio())
                synchronized(sheet) {
                    if (sheet.isRecycled) return@runCatching null
                    val part = Rect(tile.x + x, tile.y + y, tile.x + x + w, tile.y + y + h)
                    if (!part.intersect(0, 0, sheet.width, sheet.height)) return@runCatching null
                    sheet.decodeRegion(part, BitmapFactory.Options())
                }?.let { Shot(it, cue.startMs) }
            }.onFailure { Log.i(TAG, "picture: ${it.message}") }.getOrNull()
        }
    }

    /** One download a sheet, however many wait for it; it goes on when a held key has moved past. */
    private suspend fun sheet(url: String): BitmapRegionDecoder? {
        val job = synchronized(sheets) {
            sheets.getOrPut(url) { scope.async { download(url) } }.also {
                while (sheets.size > KEPT_SHEETS) {
                    val oldest = sheets.entries.first()
                    sheets.remove(oldest.key)
                    drop(oldest.value)
                }
            }
        }
        val sheet = runCatching { job.await() }.getOrNull()
        if (sheet == null) synchronized(sheets) { if (sheets[url] === job) sheets.remove(url) }
        return sheet
    }

    private fun download(url: String): BitmapRegionDecoder? {
        val bytes = runCatching {
            http.newCall(Request.Builder().url(url).build()).execute().use { if (it.isSuccessful) it.body?.bytes() else null }
        }.getOrNull()
        @Suppress("DEPRECATION")
        val sheet = bytes?.let { runCatching { BitmapRegionDecoder.newInstance(it, 0, it.size, false) }.getOrNull() }
        if (sheet != null) badSheets = 0
        else if (++badSheets >= 2) { // the addresses run out after a while: a new lookup brings new ones
            badSheets = 0
            track = null
            retryAt = SystemClock.elapsedRealtime() + RETRY_MS
        }
        return sheet
    }

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    private fun drop(job: Deferred<BitmapRegionDecoder?>) = job.invokeOnCompletion { why ->
        if (why == null) job.getCompleted()?.let { d -> synchronized(d) { d.recycle() } }
    }

    fun close() {
        over = true
        track = null
        synchronized(sheets) {
            sheets.values.forEach { drop(it) }
            sheets.clear()
        }
        scope.cancel()
    }

    companion object {
        private const val TAG = "NuvioCSeekr"
        private const val KEPT_SHEETS = 3
        private const val MOST_ASKS = 4
        private const val RETRY_MS = 30_000L

        /** For every film until the app restarts: a key Seekr turned away, and how long to leave it alone after too many lookups. */
        @Volatile private var refused: String? = null
        @Volatile private var quietUntil = 0L

        private val http by lazy { OkHttpClient.Builder().connectTimeout(6, TimeUnit.SECONDS).readTimeout(8, TimeUnit.SECONDS).callTimeout(20, TimeUnit.SECONDS).build() }
        private var made: Pair<String, SeekrPreviews>? = null

        @Synchronized
        private fun client(key: String): SeekrPreviews =
            made?.takeIf { it.first == key }?.second ?: SeekrPreviews.create(apiKey = key, httpClient = http).also { made = key to it }

        fun jpeg(bitmap: Bitmap): ByteArray? = runCatching {
            ByteArrayOutputStream().also { bitmap.compress(Bitmap.CompressFormat.JPEG, 88, it) }.toByteArray().takeIf { it.isNotEmpty() }
        }.getOrNull()

        /** True / false as Seekr answers; null when it couldn't be reached. */
        suspend fun keyWorks(key: String): Boolean? = withContext(Dispatchers.IO) {
            runCatching {
                val ask = Request.Builder().url("https://api.seekr.tv/v1/keys/validate").header("X-API-Key", key).build()
                http.newCall(ask).execute().use { r ->
                    when {
                        r.isSuccessful -> JSONObject(r.body?.string().orEmpty()).optBoolean("valid", false)
                        r.code == 401 || r.code == 403 -> false
                        else -> null
                    }
                }
            }.getOrNull().also { if (it == true) { refused = null; quietUntil = 0L } }
        }
    }
}
