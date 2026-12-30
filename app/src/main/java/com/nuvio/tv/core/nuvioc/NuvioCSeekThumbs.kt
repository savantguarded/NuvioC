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
import kotlin.math.abs
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.async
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
internal class NuvioCSeekThumbs(
    context: Context, private val url: String, private val headers: Map<String, String>,
    private val maker: Boolean = true, // round 136: this TV can make pictures of this file
    private val seekr: NuvioCSeekr136? = null, // round 136 SEEKR_136
    private val playing: () -> Boolean
) {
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
    var gaveUp by mutableStateOf(!maker)
        private set
    /** Round 118: width over height of this file's pictures, known as soon as the index is read. */
    var shape by mutableStateOf<Float?>(null)
        private set

    private sealed interface Event {
        data object Prepare : Event
        data object Want : Event
        /** Round 130: the film is paused and nobody looks: these are worth having. Empty = it plays again. */
        class Idle(val places: List<Long>) : Event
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
    /** Round 130 SEEK_KEEP_130: this title's pictures on the TV; null until its length is known. */
    @Volatile private var store: NuvioCSeekStore130? = null
    @Volatile private var lengthMs = 0L
    @Volatile private var lastMs = -1L
    private val lock = Any() // who sets [picture]
    private var nearing: Job? = null
    /** Given up for this file. */
    @Volatile private var over = false
    private val app = context.applicationContext
    private val events = Channel<Event>(Channel.UNLIMITED)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO.limitedParallelism(1))

    fun start() { if (maker) scope.launch { work() } }

    private val makes: Boolean get() = maker && !over
    /** Round 136: the place Seekr's picture is up for; the TV's own, begun because Seekr was slow, no longer takes its place. */
    @Volatile private var served = -1L
    private var seeking: Job? = null

    /** The newest place: Seekr's picture where there is one, else the TV's own. */
    private fun send(ms: Long) {
        val from = seekr ?: run { events.trySend(Event.Want); return }
        served = -1L
        seeking?.cancel()
        seeking = scope.launch(Dispatchers.IO) {
            fun open() = latest == ms && loading
            fun serve(image: ImageBitmap, timeMs: Long) = synchronized(lock) {
                if (!open()) return@synchronized false
                picture = Picture(image, timeMs)
                loading = false
                served = ms
                true
            }
            store?.let { s -> // kept from before and close enough: nobody is asked
                val time = s.closest(ms)?.takeIf { abs(it - ms) <= NuvioCRound136Rules.KEPT_NEAR_MS } ?: return@let null
                s.read(time)?.let { BitmapFactory.decodeByteArray(it, 0, it.size) }?.let { it to time }
            }?.let { (image, time) -> serve(image.asImageBitmap(), time); return@launch }
            val coming = scope.async(Dispatchers.IO) { if (from.ready(makes)) from.picture(ms) { latest == ms } else null }
            val quick = withTimeoutOrNull(NuvioCRound136Rules.SLOW_MS) { coming.await() }
            if (quick == null && open() && makes) events.trySend(Event.Want)
            val shot = quick ?: coming.await()
            if (shot == null) { if (latest == ms && !makes) loading = false; return@launch }
            if (!serve(shot.bitmap.asImageBitmap(), shot.timeMs)) return@launch
            gaveUp = false
            // a stand-in from a slightly different cut is not kept: a file the TV can read may come later
            if (from.fits(tvCanMake = true)) NuvioCSeekr136.jpeg(shot.bitmap)?.let { store?.save(shot.timeMs, it) }
        }
    }

    /** Reads the file's index, so the first picture only waits for itself. */
    fun prepare() {
        val from = seekr ?: run { events.trySend(Event.Prepare); return }
        scope.launch(Dispatchers.IO) { // round 136: with Seekr's pictures the file's index isn't read at all
            if (from.ready(makes)) gaveUp = false else if (makes) events.trySend(Event.Prepare)
        }
    }

    fun want(ms: Long) {
        if (over && seekr == null) return
        if (NuvioCFeatures.SEEK_FAST_118) { settle(ms.coerceAtLeast(0L)); return }
        latest = ms.coerceAtLeast(0L)
        loading = true
        send(latest)
        near(latest)
    }

    /** Round 130: which film this is, once it plays and its length is known. */
    fun keep(title: String, durationMs: Long) {
        if (!NuvioCFeatures.SEEK_KEEP_130 || store != null) return
        scope.launch(Dispatchers.IO) {
            if (lastMs > durationMs + 5_000L) return@launch // not this file's length
            lengthMs = durationMs
            store = NuvioCSeekStore130.open(app, title, durationMs)
        }
    }

    /** Round 130 SEEK_PAUSED_130: a few pictures while the film is paused; an empty list stops it. */
    fun whilePaused(wanted: List<Long>) {
        val places = if (seekr?.fits(makes) == true) emptyList() else wanted // round 136: Seekr has them
        resting = places.isNotEmpty()
        if (!over) events.trySend(Event.Idle(places))
    }
    /** False from the moment Play is pressed: what was only downloaded by then is not made. */
    @Volatile private var resting = false

    /** Round 130 SEEK_NEAR_130: the nearest picture there is, at once, until the exact one comes. Never waits for the download. */
    private fun near(ms: Long) {
        if (!NuvioCFeatures.SEEK_NEAR_130) return
        val from = store ?: return
        nearing?.cancel()
        nearing = scope.launch(Dispatchers.IO) {
            val time = from.closest(ms)?.takeIf { NuvioCRound130Rules.near(it, ms) } ?: return@launch
            fun better() = latest == ms && loading && picture.let { it == null || abs(it.timeMs - ms) > abs(time - ms) }
            if (!better()) return@launch
            val image = from.read(time)?.let { BitmapFactory.decodeByteArray(it, 0, it.size) } ?: return@launch
            synchronized(lock) { if (better()) picture = Picture(image.asImageBitmap(), time) }
        }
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
        send(latest)
        near(latest)
        if (moving) settling = scope.launch(Dispatchers.Default) {
            delay(NuvioCRound118Rules.MOVING_MS)
            exact = true
            latest = ms
            loading = true
            send(ms)
            near(ms)
        }
    }

    /** Seeking is over: the next one must not open on this one's last picture. */
    fun clear() {
        settling?.cancel()
        nearing?.cancel()
        seeking?.cancel()
        served = -1L
        asked = -1L
        synchronized(lock) {
            latest = -1L
            loading = false
            picture = null
        }
    }

    /** [finished]: round 130, the film was seen to its end. */
    fun stop(finished: Boolean = false) {
        synchronized(lock) {
            latest = -1L
            picture = null
        }
        scope.cancel()
        seekr?.close()
        store?.close(finished)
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

        val idle = ArrayDeque<Int>() // round 130 SEEK_PAUSED_130: still to be made while the film is paused
        var idling = -1 // the one of them being made

        fun show(index: Int, jpeg: ByteArray, newest: Boolean) {
            if (latest < 0 || served == latest) return
            // round 130: a place passed on the way never replaces a picture that is nearer
            if (NuvioCFeatures.SEEK_NEAR_130 && !newest && picture.let { p -> p != null && latest.let { w -> w < 0 || abs(p.timeMs - w) < abs(times[index] - w) } }) return
            val image = if (picture?.timeMs != times[index]) BitmapFactory.decodeByteArray(jpeg, 0, jpeg.size)?.asImageBitmap() else null
            synchronized(lock) {
                if (latest < 0 || served == latest) return
                if (image != null) picture = Picture(image, times[index])
                if (newest) loading = false
            }
        }

        /** Made before, now or in an earlier playback. */
        fun had(index: Int): ByteArray? = kept[index] ?: store?.takeIf { it.has(times[index]) }?.read(times[index])?.also { kept[index] = it }
        fun made(index: Int) = kept[index] != null || store?.has(times[index]) == true

        /** True = no more pictures for this file. */
        fun failure(e: IOException): Boolean {
            failures++
            val message = e.message.orEmpty()
            val stop = NuvioCSeekThumbRules.givesUp(message, opened = handle != 0L, failures)
            Log.i(TAG, if (stop) "no more pictures for this file: $message" else "picture failed ($failures): $message")
            if (stop) gaveUp = seekr?.fits(tvCanMake = false) != true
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
                if (e is Event.Idle && e.places.isEmpty() && handle == 0L) continue // round 130: nothing to stop
                when (e) {
                    is Event.Idle -> idle.clear()
                    is Event.Fetched -> if (stocking.remove(e.index)) {
                        fetching.remove(e.index)
                        if (e.error == null) stock += e.index else noStock += e.index
                    } else {
                        fetching.remove(e.index)
                        if (e.error == null) { fetched.add(e.index); fetchMs = e.ms } else if (e.index != ahead && e.index != idling) { failed = e.index; if (failure(e.error)) return }
                    }
                    is Event.Made -> {
                        making = null
                        if (e.jpeg != null) {
                            failures = 0
                            kept[e.index] = e.jpeg
                            store?.save(times[e.index], e.jpeg)
                            lastMade = NuvioCSeekThumbRules.timing(fetchMs, e.ms)
                            if (e.index != ahead) show(e.index, e.jpeg, newest = false)
                        } else if (e.error != null && e.index != ahead && e.index != idling) { failed = e.index; if (failure(e.error)) return }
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
                        lastMs = times.lastOrNull() ?: -1L
                        // round 130: a length that can't be this file's (the film before it) names the wrong folder
                        if (store != null && lastMs > lengthMs + 5_000L) store = null
                        failures = 0
                        Log.i(TAG, "index read: ${times.size} pictures")
                    } catch (x: IOException) {
                        if (failure(x)) return
                        retryAt = System.nanoTime() / 1_000_000 + RETRY_MS
                        loading = false
                        continue
                    }
                }
                if (e is Event.Idle) idle.addAll(e.places.map { NuvioCSeekThumbRules.closest(times, it) }.filter { it >= 0 && !made(it) }.distinct())
                val ms = latest
                if (ms >= 0) { idle.clear(); idling = -1 }
                val index = if (ms < 0) -1 else NuvioCSeekThumbRules.closest(times, ms)
                if (index != failed) failed = -1
                if (index >= 0) {
                    val ready = had(index)
                    if (ready == null && stock.remove(index)) fetched.add(index) // round 119: here already, only to be made
                    if (ready != null) {
                        show(index, ready, newest = true)
                        if (NuvioCFeatures.SEEK_FAST_118 && exact && making == null && fetching.isEmpty() && fetched.isEmpty()) {
                            val next = NuvioCSeekThumbRules.closest(times, NuvioCRound118Rules.ahead(ms, way))
                            if (next != index && next != ahead && !made(next) && !shortOfMemory()) {
                                ahead = next
                                if (stock.remove(next)) fetched.add(next) else fetching[next] = fetch(jobs, handle, next)
                            } else if (NuvioCFeatures.SEEK_STOCK_119) {
                                val further = NuvioCRound119Rules.further(times, ms, way).filter { it != index && it != next }
                                stock.filter { it !in further && it != next }.forEach { stock.remove(it); NuvioCSeekThumbsNative.discard(handle, it) }
                                further.firstOrNull { it !in stock && it !in noStock && !made(it) }?.takeIf { !shortOfMemory() }?.let {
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
                // round 130: one at a time, and only while nobody looks
                if (ms < 0 && making == null && fetching.isEmpty() && fetched.isEmpty()) {
                    val next = idle.removeFirstOrNull()?.takeIf { !shortOfMemory() }
                    idling = next ?: -1
                    if (next != null) fetching[next] = fetch(jobs, handle, next)
                }
                if (making == null && fetched.isNotEmpty()) {
                    val pick = if (index in fetched) index else fetched.last()
                    // the others are older than this one: making them would only hold up the next
                    fetched.forEach { if (it != pick) NuvioCSeekThumbsNative.discard(handle, it) }
                    fetched.clear()
                    val quietly = pick == idling && ms < 0 && resting
                    if (ms < 0 && !quietly) NuvioCSeekThumbsNative.discard(handle, pick)
                    else {
                        making = pick
                        warm = true
                        val file = handle
                        jobs.launch(renderer) {
                            val from = System.nanoTime()
                            var error: IOException? = null
                            val jpeg = try { NuvioCSeekThumbsNative.render(file, pick, quietly || playing()) } catch (x: IOException) { error = x; null }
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
