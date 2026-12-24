package com.nuvio.tv.core.nuvioc

import android.app.ActivityManager
import android.content.Context
import android.graphics.BitmapFactory
import android.os.SystemClock
import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.nuvio.tv.NuvioCFeatures
import java.io.IOException
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.ThreadPoolExecutor
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.cancel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

// [fork] round 115 SEEK_THUMBS_115: pictures while seeking, made on the TV. The film's own file is opened a second time,
// only its index and the one picture asked for are read, and the picture is decoded in software, so neither the player nor
// the TV's video decoder is touched. Engine: AIOStreams/media (AGPL-3.0), wrapped in native/seekthumbs.

/** The calls into libnuvio_c_seekthumbs.so. All of them block. A failure is an IOException: "net: …" or "file: …". */
internal object NuvioCSeekThumbsNative {
    val loaded: Boolean by lazy {
        runCatching { System.loadLibrary("nuvio_c_seekthumbs") }
            .onFailure { Log.w("NuvioCSeekThumbs", "library missing", it) }.isSuccess
    }

    /** [headers] alternates names and values. */
    @JvmStatic external fun open(url: String, headers: Array<String>, width: Int): Long
    @JvmStatic external fun times(handle: Long): LongArray
    /** How tall this file's pictures are; the width is the one given to [open]. */
    @JvmStatic external fun height(handle: Long): Int
    /** Downloads one picture's data; two threads may be in here at once. */
    @JvmStatic external fun fetch(handle: Long, index: Int)
    /** The JPEG of a picture fetched before. Puts the calling thread below playback, far below when the film is [playing]. */
    @JvmStatic external fun render(handle: Long, index: Int, playing: Boolean): ByteArray
    /** Forgets a fetched picture that is no longer wanted. */
    @JvmStatic external fun discard(handle: Long, index: Int)
    /** Frees the decoders until the next picture. */
    @JvmStatic external fun release(handle: Long)
    @JvmStatic external fun close(handle: Long)
}

/**
 * The pictures of one file; the newest place asked for always wins. Round 117: up to two downloads at once, and the next
 * one runs while a picture is being made (it was one step after the other, too slow for 4K on a TV).
 */
internal class NuvioCSeekThumbs(context: Context, private val url: String, private val headers: Map<String, String>, private val playing: () -> Boolean) {
    class Picture(val image: ImageBitmap, val timeMs: Long)

    var picture by mutableStateOf<Picture?>(null)
        private set
    /** True while the picture for the newest place is still on its way. */
    var loading by mutableStateOf(false)
        private set
    /** The file's index is read and pictures can be made. */
    var usable by mutableStateOf(false)
        private set

    /** Round 118: no pictures for this file, for good. */
    var gaveUp by mutableStateOf(false)
        private set
    /** Round 118: width over height of this file's pictures, known as soon as the index is read. */
    var shape by mutableStateOf<Float?>(null)
        private set

    private sealed interface Event {
        data object Prepare : Event
        data object Want : Event
        class Fetched(val index: Int, val ms: Long, val error: IOException?) : Event
        class Made(val index: Int, val ms: Long, val jpeg: ByteArray?, val error: IOException?) : Event
    }

    /** The newest place asked for; -1 once seeking ended: a picture still on its way is kept, not shown. */
    @Volatile private var latest = -1L
    /** Round 118: [latest] is the exact place, not a stop on the way of a held key; and which way it last moved. */
    @Volatile private var exact = true
    @Volatile private var way = 1
    private var asked = -1L
    private var askedAt = 0L
    private var settling: Job? = null
    /** Given up for this file. */
    @Volatile private var over = false
    private val app = context.applicationContext
    private val events = Channel<Event>(Channel.UNLIMITED)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO.limitedParallelism(1))

    fun start() { scope.launch { work() } }

    /** Reads the file's index, so the first picture only waits for itself. */
    fun prepare() { events.trySend(Event.Prepare) }

    fun want(ms: Long) {
        if (over) return
        if (NuvioCFeatures.SEEK_FAST_118) { settle(ms.coerceAtLeast(0L)); return }
        latest = ms.coerceAtLeast(0L)
        loading = true
        events.trySend(Event.Want)
    }

    /**
     * Round 118 SEEK_FAST_118: while a held key runs, only pictures a minute apart are asked for (each is a download); the
     * exact one follows as soon as the key rests.
     */
    private fun settle(ms: Long) {
        val now = SystemClock.uptimeMillis()
        val moving = now - askedAt < NuvioCRound118Rules.MOVING_MS
        askedAt = now
        if (asked >= 0 && ms != asked) way = if (ms > asked) 1 else -1
        asked = ms
        settling?.cancel()
        exact = !moving
        latest = if (moving) NuvioCRound118Rules.stop(ms) else ms
        loading = true
        events.trySend(Event.Want)
        if (moving) settling = scope.launch(Dispatchers.Default) {
            delay(NuvioCRound118Rules.MOVING_MS)
            exact = true
            latest = ms
            loading = true
            events.trySend(Event.Want)
        }
    }

    /** Seeking is over: the next one must not open on this one's last picture. */
    fun clear() {
        settling?.cancel()
        asked = -1L
        latest = -1L
        loading = false
        picture = null
    }

    fun stop() {
        latest = -1L
        scope.cancel()
        picture = null
        usable = false
    }

    private suspend fun work() {
        var handle = 0L
        var times = LongArray(0)
        var warm = false
        var failures = 0
        var retryAt = 0L
        val fetching = HashMap<Int, Job>()
        val fetched = ArrayList<Int>() // downloaded, oldest first
        var fetchMs = 0L
        var making: Int? = null
        var failed = -1
        val stocking = HashSet<Int>() // round 119 SEEK_STOCK_119: on their way, only to be kept
        val stock = LinkedHashSet<Int>() // downloaded further ahead and not made: making is the slow part on a TV
        val noStock = HashSet<Int>()
        var ahead = -1 // round 118: the next one in the same direction, fetched while you look; never shown by itself
        val kept = object : LinkedHashMap<Int, ByteArray>(16, 0.75f, true) {
            override fun removeEldestEntry(eldest: MutableMap.MutableEntry<Int, ByteArray>) = size > KEPT
        }

        fun show(index: Int, jpeg: ByteArray, newest: Boolean) {
            if (latest < 0) return
            if (picture?.timeMs != times[index]) BitmapFactory.decodeByteArray(jpeg, 0, jpeg.size)?.let { picture = Picture(it.asImageBitmap(), times[index]) }
            if (newest) loading = false
        }

        /** True = no more pictures for this file. */
        fun failure(e: IOException): Boolean {
            failures++
            val message = e.message.orEmpty()
            val stop = NuvioCSeekThumbRules.givesUp(message, opened = handle != 0L, failures)
            Log.i(TAG, if (stop) "no more pictures for this file: $message" else "picture failed ($failures): $message")
            if (stop) gaveUp = true
            if (stop) lastMade = "None: ${message.substringBefore("http").trim().trimEnd(':').take(60)}"
            return stop
        }

        val jobs = CoroutineScope(scope.coroutineContext + SupervisorJob()) // so the file is closed only after the last call into it
        try {
            while (true) {
                val quiet = warm && making == null && fetching.isEmpty()
                val e = if (quiet) withTimeoutOrNull(IDLE_MS) { events.receive() } else events.receive()
                if (e == null) { // nobody has asked for a while: give the decoders' memory back
                    NuvioCSeekThumbsNative.release(handle)
                    stock.clear() // the engine forgot them too
                    warm = false
                    continue
                }
                when (e) {
                    is Event.Fetched -> if (stocking.remove(e.index)) {
                        fetching.remove(e.index)
                        if (e.error == null) stock += e.index else noStock += e.index
                    } else {
                        fetching.remove(e.index)
                        if (e.error == null) { fetched.add(e.index); fetchMs = e.ms } else if (e.index != ahead) { failed = e.index; if (failure(e.error)) return }
                    }
                    is Event.Made -> {
                        making = null
                        if (e.jpeg != null) {
                            failures = 0
                            kept[e.index] = e.jpeg
                            lastMade = NuvioCSeekThumbRules.timing(fetchMs, e.ms)
                            if (e.index != ahead) show(e.index, e.jpeg, newest = false)
                        } else if (e.error != null && e.index != ahead) { failed = e.index; if (failure(e.error)) return }
                    }
                    else -> Unit
                }
                if (handle == 0L) {
                    if (System.nanoTime() / 1_000_000 < retryAt) { loading = false; continue }
                    try {
                        handle = NuvioCSeekThumbsNative.open(url, headers.flatMap { listOf(it.key, it.value) }.toTypedArray(), WIDTH)
                        shape = NuvioCSeekThumbsNative.height(handle).takeIf { it > 0 }?.let { WIDTH / it.toFloat() }
                        times = NuvioCSeekThumbsNative.times(handle)
                        usable = times.isNotEmpty()
                        failures = 0
                        Log.i(TAG, "index read: ${times.size} pictures")
                    } catch (x: IOException) {
                        if (failure(x)) return
                        retryAt = System.nanoTime() / 1_000_000 + RETRY_MS
                        loading = false
                        continue
                    }
                }
                val ms = latest
                val index = if (ms < 0) -1 else NuvioCSeekThumbRules.closest(times, ms)
                if (index != failed) failed = -1
                if (index >= 0) {
                    val ready = kept[index]
                    if (ready == null && stock.remove(index)) fetched.add(index) // round 119: here already, only to be made
                    if (ready != null) {
                        show(index, ready, newest = true)
                        if (NuvioCFeatures.SEEK_FAST_118 && exact && making == null && fetching.isEmpty() && fetched.isEmpty()) {
                            val next = NuvioCSeekThumbRules.closest(times, NuvioCRound118Rules.ahead(ms, way))
                            if (next != index && next != ahead && kept[next] == null && !shortOfMemory()) {
                                ahead = next
                                if (stock.remove(next)) fetched.add(next) else fetching[next] = fetch(jobs, handle, next)
                            } else if (NuvioCFeatures.SEEK_STOCK_119) {
                                val further = NuvioCRound119Rules.further(times, ms, way).filter { it != index && it != next }
                                stock.filter { it !in further && it != next }.forEach { stock.remove(it); NuvioCSeekThumbsNative.discard(handle, it) }
                                further.firstOrNull { it !in stock && it !in noStock && kept[it] == null }?.takeIf { !shortOfMemory() }?.let {
                                    stocking += it
                                    fetching[it] = fetch(jobs, handle, it)
                                }
                            }
                        }
                    }
                    else if (index == failed) loading = false
                    else if (shortOfMemory()) loading = false
                    else if (NuvioCSeekThumbRules.fetchNow(index, fetching.keys, fetched, making)) {
                        fetching[index] = fetch(jobs, handle, index)
                    }
                }
                if (making == null && fetched.isNotEmpty()) {
                    val pick = if (index in fetched) index else fetched.last()
                    // the others are older than this one: making them would only hold up the next
                    fetched.forEach { if (it != pick) NuvioCSeekThumbsNative.discard(handle, it) }
                    fetched.clear()
                    if (ms < 0) NuvioCSeekThumbsNative.discard(handle, pick)
                    else {
                        making = pick
                        warm = true
                        val file = handle
                        jobs.launch(renderer) {
                            val from = System.nanoTime()
                            var error: IOException? = null
                            val jpeg = try { NuvioCSeekThumbsNative.render(file, pick, playing()) } catch (x: IOException) { error = x; null }
                            events.trySend(Event.Made(pick, (System.nanoTime() - from) / 1_000_000, jpeg, error))
                        }
                    }
                }
            }
        } finally {
            over = true
            usable = false
            loading = false
            if (handle != 0L) withContext(NonCancellable) {
                jobs.coroutineContext[Job]?.children?.toList()?.joinAll()
                NuvioCSeekThumbsNative.close(handle)
            }
        }
    }

    private fun fetch(jobs: CoroutineScope, file: Long, index: Int): Job = jobs.launch(Dispatchers.IO) {
        val from = System.nanoTime()
        val error = try { NuvioCSeekThumbsNative.fetch(file, index); null } catch (x: IOException) { x }
        events.trySend(Event.Fetched(index, (System.nanoTime() - from) / 1_000_000, error))
    }

    private fun shortOfMemory(): Boolean = runCatching {
        val info = ActivityManager.MemoryInfo()
        (app.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager).getMemoryInfo(info)
        info.lowMemory
    }.getOrDefault(false)

    companion object {
        /** Round 117: how long the last picture took, for Diagnostics; until the app restarts. */
        @Volatile var lastMade: String? = null

        private const val TAG = "NuvioCSeekThumbs"
        /** Round 118: the box is 320 dp wide; 480 is enough for it and lighter to make and keep (was 640). */
        private val WIDTH = if (NuvioCFeatures.SEEK_FAST_118) 480 else 640
        /** JPEGs kept for going back, about 40 KB each. */
        private const val KEPT = 64
        private const val IDLE_MS = 8_000L
        private const val RETRY_MS = 10_000L

        /** Pictures are decoded on a thread of their own, because it stays below playback; it ends when unused. */
        private val renderer = ThreadPoolExecutor(1, 1, 15, TimeUnit.SECONDS, LinkedBlockingQueue()) { Thread(it, "nuvio-c-thumbs") }
            .apply { allowCoreThreadTimeOut(true) }.asCoroutineDispatcher()
    }
}
