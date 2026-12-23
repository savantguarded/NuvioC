package com.nuvio.tv.core.nuvioc

import android.app.ActivityManager
import android.content.Context
import android.graphics.BitmapFactory
import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import java.io.IOException
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.ThreadPoolExecutor
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.cancel
import kotlinx.coroutines.channels.Channel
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
    @JvmStatic external fun fetch(handle: Long, index: Int)
    /** The JPEG of the picture fetched last. Puts the calling thread below playback for good. */
    @JvmStatic external fun render(handle: Long): ByteArray
    /** Frees the decoders until the next picture. */
    @JvmStatic external fun release(handle: Long)
    @JvmStatic external fun close(handle: Long)
}

/** The pictures of one file. One request and one decode at a time; the newest place asked for always wins. */
internal class NuvioCSeekThumbs(context: Context, private val url: String, private val headers: Map<String, String>) {
    class Picture(val image: ImageBitmap, val timeMs: Long)

    var picture by mutableStateOf<Picture?>(null)
        private set

    /** False once seeking ended: a picture still on its way is kept, not shown. */
    @Volatile private var seeking = false
    private val app = context.applicationContext
    private val wants = Channel<Long>(Channel.CONFLATED)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO.limitedParallelism(1))

    fun start() { scope.launch { work() } }

    /** Reads the file's index, so the first picture only waits for itself. */
    fun prepare() { wants.trySend(PREPARE) }

    fun want(ms: Long) {
        seeking = true
        wants.trySend(ms.coerceAtLeast(0L))
    }

    /** Seeking is over: the next one must not open on this one's last picture. */
    fun clear() {
        seeking = false
        while (wants.tryReceive().isSuccess) Unit
        picture = null
    }

    fun stop() {
        seeking = false
        scope.cancel()
        picture = null
    }

    private suspend fun work() {
        var handle = 0L
        var times = LongArray(0)
        var warm = false
        var failures = 0
        var retryAt = 0L
        val kept = object : LinkedHashMap<Int, ByteArray>(16, 0.75f, true) {
            override fun removeEldestEntry(eldest: MutableMap.MutableEntry<Int, ByteArray>) = size > KEPT
        }
        try {
            while (true) {
                val ms = if (warm) withTimeoutOrNull(IDLE_MS) { wants.receive() } else wants.receive()
                if (ms == null) { // nobody has asked for a while: give the decoders' memory back
                    NuvioCSeekThumbsNative.release(handle)
                    warm = false
                    continue
                }
                if (System.nanoTime() / 1_000_000 < retryAt) continue
                if (shortOfMemory()) {
                    if (warm) NuvioCSeekThumbsNative.release(handle)
                    warm = false
                    kept.clear()
                    continue
                }
                try {
                    if (handle == 0L) {
                        handle = NuvioCSeekThumbsNative.open(url, headers.flatMap { listOf(it.key, it.value) }.toTypedArray(), WIDTH)
                        times = NuvioCSeekThumbsNative.times(handle)
                        Log.i(TAG, "index read: ${times.size} pictures")
                    }
                    if (ms == PREPARE) continue
                    val index = NuvioCSeekThumbRules.closest(times, ms)
                    if (index < 0 || picture?.timeMs == times[index]) continue
                    val jpeg = kept[index] ?: run {
                        NuvioCSeekThumbsNative.fetch(handle, index)
                        warm = true
                        withContext(renderer) { NuvioCSeekThumbsNative.render(handle) }.also { kept[index] = it }
                    }
                    if (seeking) BitmapFactory.decodeByteArray(jpeg, 0, jpeg.size)?.let { picture = Picture(it.asImageBitmap(), times[index]) }
                    failures = 0
                } catch (e: IOException) {
                    failures++
                    val message = e.message.orEmpty()
                    if (NuvioCSeekThumbRules.givesUp(message, opened = handle != 0L, failures)) {
                        Log.i(TAG, "no more pictures for this file: $message")
                        return
                    }
                    Log.i(TAG, "picture failed ($failures): $message")
                    if (handle == 0L) retryAt = System.nanoTime() / 1_000_000 + RETRY_MS
                }
            }
        } finally {
            if (handle != 0L) NuvioCSeekThumbsNative.close(handle)
        }
    }

    private fun shortOfMemory(): Boolean = runCatching {
        val info = ActivityManager.MemoryInfo()
        (app.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager).getMemoryInfo(info)
        info.lowMemory
    }.getOrDefault(false)

    private companion object {
        const val TAG = "NuvioCSeekThumbs"
        const val PREPARE = -1L
        const val WIDTH = 480
        /** JPEGs kept for going back, about 25 KB each. */
        const val KEPT = 64
        const val IDLE_MS = 8_000L
        const val RETRY_MS = 10_000L

        /** Pictures are decoded on a thread of their own, because it stays below playback; it ends when unused. */
        val renderer = ThreadPoolExecutor(1, 1, 15, TimeUnit.SECONDS, LinkedBlockingQueue()) { Thread(it, "nuvio-c-thumbs") }
            .apply { allowCoreThreadTimeOut(true) }.asCoroutineDispatcher()
    }
}
