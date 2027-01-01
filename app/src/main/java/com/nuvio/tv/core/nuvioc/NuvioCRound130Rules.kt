package com.nuvio.tv.core.nuvioc

import kotlin.math.abs
import kotlin.random.Random

/** [fork] round 130 pure rules (tests in NuvioCRound130Test). */
object NuvioCRound130Rules {
    // ---- seek pictures kept on the TV ----

    /** All films together. */
    const val KEEP_BYTES = 250L * 1024 * 1024
    /** With less than this free on the TV nothing is saved. */
    const val FREE_BYTES = 1024L * 1024 * 1024
    /** A picture this close stands in while the exact one is on its way; a held key stops on every full minute. */
    const val NEAR_MS = 60_000L
    /** Another release this close in length is taken for the same cut. */
    const val SAME_LENGTH_MS = 2_000L
    private const val FINISHED = 0.93f
    private const val PER_PAUSE = 6

    /** The folder's name: which title, and how long it runs. The link plays no part, it changes every time. */
    fun folder(title: String, durationMs: Long): String = "${title.hashCode().toUInt().toString(16)}${title.reversed().hashCode().toUInt().toString(16)}_$durationMs"

    /** Among [names], the folder of the same title nearest in length; null = none close enough. */
    fun sameCut(names: List<String>, title: String, durationMs: Long): String? {
        val start = folder(title, 0L).substringBeforeLast('_') + "_"
        return names.filter { it.startsWith(start) }
            .mapNotNull { n -> n.removePrefix(start).toLongOrNull()?.let { n to abs(it - durationMs) } }
            .filter { it.second <= SAME_LENGTH_MS }.minByOrNull { it.second }?.first
    }

    /** What has to go, longest unused first, so the rest fits in [limit]: (name, bytes, last used). [open] stays. */
    fun tooMany(folders: List<Triple<String, Long, Long>>, open: String?, limit: Long = KEEP_BYTES): List<String> {
        var total = folders.sumOf { it.second }
        return buildList {
            for (f in folders.sortedBy { it.third }) {
                if (total <= limit) break
                if (f.first == open) continue
                add(f.first)
                total -= f.second
            }
        }
    }

    fun finished(positionMs: Long, durationMs: Long): Boolean = durationMs > 0 && positionMs >= durationMs * FINISHED

    /** Whether the picture on screen will do until the exact one is there. */
    fun near(shownMs: Long, wantedMs: Long): Boolean = abs(shownMs - wantedMs) <= NEAR_MS

    /** What is worth making while the film is paused at [at]: the next chapter, the full minutes around, the chapter before. */
    fun whilePaused(at: Long, durationMs: Long, nextChapter: Long?, previousChapter: Long?): List<Long> {
        val minute = NuvioCRound118Rules.stop(at)
        return listOfNotNull(nextChapter, minute + 60_000L, minute - 60_000L, minute + 120_000L, minute + 180_000L, previousChapter)
            .filter { it in 0 until durationMs }.distinct().take(PER_PAUSE)
    }

    // ---- Concierge ----

    /** Rows whose order says something: today's picks, what you left unfinished, titles to rate, this day's anniversaries. */
    private val IN_ORDER = setOf("today", "rate", "left", "otd", "top")

    fun mixes(row: String): Boolean = row !in IN_ORDER

    /**
     * A row's order for this visit. [before] = the order it already has in this visit: it stays, and what is new follows.
     * Otherwise a loose shuffle: a title moves about half a row, so the best ones still tend to stand early.
     */
    fun visitOrder(keys: List<String>, before: List<String>?, dice: Random): List<String> {
        if (before != null) return before.filter { it in keys } + keys.filter { it !in before }
        val reach = (keys.size * 0.6).coerceAtLeast(4.0)
        return keys.mapIndexed { i, k -> k to i + dice.nextDouble() * reach }.sortedBy { it.second }.map { it.first }
    }
}
