package com.nuvio.tv.core.nuvioc

// [fork] Nuvio C round 130 SEEK_KEEP_130: seek pictures kept on the TV, one small JPEG each, in a folder per title and
// length. In the cache folder, so Android may clear them. Written only when a picture was made: never because a film plays.

import android.content.Context
import android.util.Log
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/** The pictures of one title. Reading is safe from any thread; everything that writes goes through one line of its own. */
internal class NuvioCSeekStore130 private constructor(private val dir: File) {
    /** The times there is a picture for. */
    @Volatile private var times: LongArray = LongArray(0)
    @Volatile private var closed = false

    fun closest(ms: Long): Long? = NuvioCSeekThumbRules.closest(times, ms).takeIf { it >= 0 }?.let { times[it] }

    fun has(timeMs: Long): Boolean = times.binarySearch(timeMs) >= 0

    /** Null when Android cleared it in the meantime. */
    fun read(timeMs: Long): ByteArray? = runCatching { File(dir, "$timeMs$END").readBytes().takeIf { it.isNotEmpty() } }.getOrNull()

    fun save(timeMs: Long, jpeg: ByteArray) {
        if (closed || has(timeMs)) return
        writer.launch {
            runCatching {
                if (closed || !dir.isDirectory && !dir.mkdirs() || dir.usableSpace < NuvioCRound130Rules.FREE_BYTES) return@launch
                val part = File(dir, "$timeMs.part") // renamed when whole, so a power cut leaves no half picture
                part.writeBytes(jpeg)
                if (part.renameTo(File(dir, "$timeMs$END"))) times = (times + timeMs).also { it.sort() } else part.delete()
            }.onFailure { Log.i(TAG, "not saved: ${it.message}") }
        }
    }

    /** [finished]: the film was seen to its end, its pictures go. */
    fun close(finished: Boolean) {
        closed = true
        writer.launch {
            runCatching {
                if (finished) dir.deleteRecursively() else if (dir.isDirectory) dir.setLastModified(System.currentTimeMillis())
                tidy(dir.parentFile ?: return@launch, open = null)
            }
        }
    }

    companion object {
        private const val TAG = "NuvioCSeekStore"
        private const val ROOT = "nuvio_c_seek"
        private const val END = ".jpg"
        private val writer = CoroutineScope(SupervisorJob() + Dispatchers.IO.limitedParallelism(1))

        /** Reads the folder's names; call it off the main thread. */
        fun open(context: Context, title: String, durationMs: Long): NuvioCSeekStore130 {
            val root = File(context.cacheDir, ROOT)
            val names = root.list().orEmpty().toList()
            val dir = File(root, NuvioCRound130Rules.sameCut(names, title, durationMs) ?: NuvioCRound130Rules.folder(title, durationMs))
            return NuvioCSeekStore130(dir).also { s ->
                s.times = dir.list().orEmpty().mapNotNull { n -> if (n.endsWith(END)) n.removeSuffix(END).toLongOrNull() else null }.toLongArray().also { it.sort() }
            }
        }

        private fun tidy(root: File, open: String?) {
            val folders = root.listFiles().orEmpty().filter { it.isDirectory }.map { d ->
                d.listFiles().orEmpty().forEach { if (it.name.endsWith(".part")) it.delete() }
                Triple(d.name, d.listFiles().orEmpty().sumOf { it.length() }, d.lastModified())
            }
            NuvioCRound130Rules.tooMany(folders, open).forEach { File(root, it).deleteRecursively() }
        }
    }
}
