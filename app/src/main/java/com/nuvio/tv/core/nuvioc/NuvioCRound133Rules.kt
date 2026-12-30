package com.nuvio.tv.core.nuvioc

/** [fork] Nuvio C round 133: the arithmetic of the round, without Android, so it can be tested. */
object NuvioCRound133Rules {
    // ---- LIVE_MOTION_133: where a list stands for its highlight ----

    /**
     * Gliding: the list stays until the highlight passes an edge. Fixed: the highlighted line keeps its height, in the middle, and the
     * list moves under it. All in lines; [now] = where the list stood.
     */
    fun aim(gliding: Boolean, now: Float, line: Int, count: Int, visible: Int): Float {
        val most = maxOf(0, count - visible).toFloat()
        val wanted = if (!gliding) (line - visible / 2).toFloat() else if (line < now) line.toFloat() else if (line > now + visible - 1) (line - visible + 1).toFloat() else now
        return wanted.coerceIn(0f, most)
    }

    /**
     * The same for a list whose lines differ in height (Sports). [top] and [foot] = the line with what belongs to it, [height] = the
     * whole list with its end, [view] = what is seen of it. Fixed: the line stands at the top.
     */
    fun aim(gliding: Boolean, now: Float, top: Float, foot: Float, height: Float, view: Float): Float {
        val wanted = if (!gliding) top else if (top < now) top else if (foot > now + view) foot - view else now
        return wanted.coerceIn(0f, maxOf(0f, height - view))
    }

    /**
     * SPORTS_FIXED_134, Fixed in Sports: how far the list moves so that the row at [top] stands where the [first] one does. Without a
     * stop at the list's end: there the list stood still and the highlight went on by itself, which with a few rows is most of the way.
     */
    fun standing(top: Float, first: Float): Float = maxOf(0f, top - first)

    /** How long one step takes: a held key's step fills the time to the next one and a little more, so the movement never stands still in between. */
    fun stepMs(gap: Long): Float = if (gap >= STEP_MS) STEP_MS.toFloat() else (gap * 1.15f).coerceIn(34f, STEP_MS.toFloat())
    const val STEP_MS = 180L

    /** A frame that took long to prepare moves things on by this much at most, so nothing leaps. */
    const val FRAME_MS = 34f

    // ---- SPORTS_BOARD_133: the saved scoreboard ----

    /** Whether a game saved [age] ms ago may still be shown while the scores are being read: one on then says little hours later. */
    fun stillShown(state: String, age: Long): Boolean = age < 24 * 3_600_000L && (state != "in" || age < 2 * 3_600_000L)

    /** New scores wait while the highlight is on the move. */
    const val QUIET_MS = 900L

    // ---- SPORTS_MORE_133 ----

    /** "245 & 156/2 (20.2/50 ov, target 453)" is "245 & 156/2". */
    fun runs(score: String): String = score.substringBefore('(').trim()

    /** Sets won so far, from the games of each set; [live] = the last set is still being played. */
    fun sets(mine: List<Int>, theirs: List<Int>, live: Boolean): Int {
        val done = minOf(mine.size, theirs.size).let { if (live) it - 1 else it }
        return (0 until maxOf(0, done)).count { mine[it] > theirs[it] }
    }

    /** The large score's size: cricket's are long. */
    fun scoreSize(text: String): Int = when { text.length <= 9 -> NuvioCRound131Rules.scoreSize(text); text.length <= 13 -> 28; else -> 19 }
}
