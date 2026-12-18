package com.nuvio.tv.core.nuvioc

// [fork] Nuvio C round 91 (2026-12-18): pure rules for the Featured carousel's last set (FEATURED_LAST_SET_91).
// The carousel opens on the set saved on this TV for the profile; the fresh set takes over at the next slide change.
object NuvioCRound91Rules {
    /** Most titles kept in the saved set (the carousel shows far fewer; keeps the file small). */
    const val MAX_SAVED = 20

    /**
     * Where the fresh set starts when a slide change hands over from the last set.
     * The title on screen is in the fresh set: the slide after (or before) it there. Not in it: the first slide
     * going forward, the last going back.
     */
    fun entryIndex(freshIds: List<String>, currentId: String?, dir: Int): Int {
        val n = freshIds.size
        if (n == 0) return 0
        val at = if (currentId == null) -1 else freshIds.indexOf(currentId)
        if (at < 0) return if (dir < 0) n - 1 else 0
        return ((at + if (dir < 0) -1 else 1) % n + n) % n
    }

    /** Hand over at once (no slide change needed): the carousel is not on screen, or the last set has one title (no slide changes). */
    fun swapNow(carouselOnScreen: Boolean, lastSetSize: Int): Boolean = !carouselOnScreen || lastSetSize <= 1

    /** First decision at start: true = open on the last set (no fresh titles yet and a saved set exists). */
    fun openOnLast(freshEmpty: Boolean, lastEmpty: Boolean): Boolean? = when {
        !freshEmpty -> false
        !lastEmpty -> true
        else -> null // nothing yet, decide later
    }
}
