package com.nuvio.tv.core.nuvioc

/** [fork] Nuvio C round 138: when subtitle matching may read from the video. Pure, tested. */
object NuvioCSync138Rules {
    /** This much of the film loaded ahead is enough for the small read the matching needs. */
    const val AHEAD_MS = 4_000L
    /** It begins anyway after this long. */
    const val WAIT_MAX_MS = 25_000L
    /** Between the two tries at reading the index: a busy server gets a moment. */
    const val RETRY_AFTER_MS = 1_000L
    /** The next episode's index: only with this much of the running episode loaded. */
    const val NEXT_AHEAD_MS = 20_000L

    /** [picture] = the film's first picture is on screen; [loading] false = the player has all it wants for now. */
    fun mayStart(picture: Boolean, ready: Boolean, aheadMs: Long, loading: Boolean, waitedMs: Long): Boolean =
        waitedMs >= WAIT_MAX_MS || (picture && ready && (aheadMs >= AHEAD_MS || !loading))

    /** May the next episode's index be read now, beside the one that plays? */
    fun mayReadNext(ready: Boolean, aheadMs: Long, loading: Boolean): Boolean = ready && (aheadMs >= NEXT_AHEAD_MS || !loading)

    /** Is the add-on subtitle the one on screen? Not while the built-in one is [held] there in its place. */
    fun addonOnScreen(attached: Boolean, held: Boolean): Boolean = attached && !held
}
