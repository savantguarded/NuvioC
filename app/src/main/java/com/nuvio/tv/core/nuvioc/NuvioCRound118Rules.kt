package com.nuvio.tv.core.nuvioc

/** [fork] round 118 pure rules (tests in NuvioCRound118Test). */
object NuvioCRound118Rules {
    // ---- seek pictures ----

    /** Two asks closer together than this are a held key (a remote repeats about every 50 ms). */
    const val MOVING_MS = 160L
    private const val STOP_MS = 60_000L
    private const val STEP_MS = 10_000L

    /** While a held key runs: the nearest full minute, so passing over a stretch asks for one picture a minute. */
    fun stop(ms: Long): Long = (ms + STOP_MS / 2) / STOP_MS * STOP_MS

    /** Where one more press in the same direction leads. */
    fun ahead(ms: Long, way: Int): Long = (ms + way * STEP_MS).coerceAtLeast(0L)

    /** Width over height, or null when the player doesn't know it or it makes no sense. */
    fun ratio(width: Int?, height: Int?): Float? =
        if (width == null || height == null || width <= 0 || height <= 0) null else (width / height.toFloat()).takeIf { it in 0.4f..4f }

    // ---- Home: letting go of a held key ----

    /**
     * Which row a held Up / Down lands on. [tops] and [sizes] are the rows on screen, top to bottom. The row whose top is
     * nearest the line rows stop at wins, so one that has only just passed it (a press held a moment too long) is not skipped.
     */
    fun landing(tops: List<Int>, sizes: List<Int>): Int {
        if (tops.isEmpty()) return -1
        return tops.indices.minBy { i -> if (tops[i] >= 0) tops[i] else if (-tops[i] <= sizes[i] / 2) -tops[i] else Int.MAX_VALUE }
    }

    // ---- Live TV, Sports ----

    /** Live games first, then those to come, then the finished ones. */
    fun turn(state: String): Int = when (state) { "in" -> 0; "post" -> 2; else -> 1 }

    /** "5 live, 7 later", "3 finished", "" for none. */
    fun count(states: List<String>): String {
        val live = states.count { it == "in" }; val over = states.count { it == "post" }; val later = states.size - live - over
        return listOfNotNull(if (live > 0) "$live live" else null, if (later > 0) "$later later" else null, if (over > 0) "$over finished" else null).joinToString(", ")
    }

    // ---- Information ----

    /** "Best Picture, Best Director" with "Best" said once; nothing is left out. */
    fun awards(line: String): String {
        val all = line.split(", ").map { it.trim() }.filter { it.isNotEmpty() }
        return all.mapIndexed { i, a -> if (i > 0 && all[0].startsWith("Best ") && a.startsWith("Best ")) a.removePrefix("Best ") else a }.joinToString(", ")
    }
}
