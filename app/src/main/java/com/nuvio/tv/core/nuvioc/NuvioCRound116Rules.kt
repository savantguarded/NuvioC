package com.nuvio.tv.core.nuvioc

/** [fork] round 116 pure rules (tests in NuvioCRound116Test): the calm start of a film and the retry of a source. */
object NuvioCRound116Rules {
    /** This much of the video loaded ahead is enough for other downloads to begin. */
    const val CALM_AHEAD_MS = 15_000L
    /** They begin anyway after this long. */
    const val CALM_MAX_MS = 25_000L

    /** [loading] false = the player has all it wants for now, which on a TV with little memory can be under [CALM_AHEAD_MS]. */
    fun calm(ready: Boolean, aheadMs: Long, loading: Boolean, waitedMs: Long): Boolean =
        waitedMs >= CALM_MAX_MS || (ready && (aheadMs >= CALM_AHEAD_MS || !loading))

    /** A source gets one more try before the next one, unless its server gave an answer that will not change. */
    fun retrySource(alreadyRetried: Boolean, httpCode: Int?): Boolean = !alreadyRetried && httpCode !in setOf(401, 404, 410, 451)

    /** One short line, without addresses. */
    fun reason(raw: String): String = raw.lineSequence().firstOrNull().orEmpty().replace(Regex("""https?://\S+"""), "").trim().trimEnd('.').let { if (it.length > 90) it.take(89).trimEnd() + "\u2026" else it }.ifEmpty { "no reason given" }
}
