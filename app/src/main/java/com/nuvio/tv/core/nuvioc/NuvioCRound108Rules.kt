package com.nuvio.tv.core.nuvioc

import kotlin.math.PI
import kotlin.math.cos

// [fork] Nuvio C round 108: small rules kept apart from the screens so they can be tested.
object NuvioCRound108Rules {
    /** The most a loading animation moves in one frame, in ms: two frames at 60 Hz. */
    private const val MAX_STEP_MS = 34f
    fun frameStep(elapsedMs: Float): Float = elapsedMs.coerceIn(0f, MAX_STEP_MS)

    private const val IN_MS = 420f
    private const val CYCLE_MS = 2_300f
    private const val LOW = 0.32f

    /** The loading logo's opacity [ms] into the picture: it fades in, then breathes, starting from full with no corner between the two. */
    fun breath(ms: Float): Float {
        if (ms < IN_MS) return ease(ms / IN_MS)
        return LOW + (1f - LOW) * (0.5f + 0.5f * cos(2.0 * PI * ((ms - IN_MS) / CYCLE_MS)).toFloat())
    }

    /** Its size, swelling a little as it brightens; still while it fades in. */
    fun swell(ms: Float): Float = 1f + 0.03f * (if (ms < IN_MS) 1f else (breath(ms) - LOW) / (1f - LOW))

    /** Slow start, slow end. */
    fun ease(t: Float): Float = t.coerceIn(0f, 1f).let { it * it * (3f - 2f * it) }

    /** Fast start, slow end: for things that slide into place. */
    fun settle(t: Float): Float = (1f - t.coerceIn(0f, 1f)).let { 1f - it * it * it }

    /**
     * FILMOGRAPHY_108: "2019 · as Detective Mori · S1 E3" in parts, and whether each is a plain fact (year, episodes) or the
     * role, which is drawn quieter.
     */
    fun filmInfoParts(info: String): List<Pair<String, Boolean>> = info.split(" · ").filter { it.isNotBlank() }.map { p -> p to p.any(Char::isDigit) }
}
