package com.nuvio.tv.core.nuvioc

/** [fork] round 121 pure rules (tests in NuvioCRound121Test). The queue's own rules: NuvioCQueueRules. */
object NuvioCRound121Rules {
    private const val DAY_MS = 86_400_000L
    /** How long an episode counts as new on a Continue Watching card. */
    const val NEW_DAYS = 60

    /** Out, and not longer than [NEW_DAYS] days. */
    fun recent(releasedMs: Long?, nowMs: Long): Boolean = releasedMs != null && releasedMs <= nowMs && nowMs - releasedMs <= NEW_DAYS * DAY_MS
}
