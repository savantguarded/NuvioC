package com.nuvio.tv.core.nuvioc

/** [fork] Nuvio C round 139: content warnings, and endings that no marker decides. Pure, tested. */
object NuvioCRound139Rules {
    /** Content warnings, from the first moment to the start of their exit. */
    const val WARNINGS_MS = 6_000L
    /** Once the controls were over them. */
    const val WARNINGS_BACK_MS = 2_000L
    private const val WARNINGS_LEAST_MS = 800L

    /** How long they come back for, with [leftMs] of their time left; 0 = not at all, a flash can't be read. */
    fun warningsBack(leftMs: Long): Long = if (leftMs < WARNINGS_LEAST_MS) 0L else minOf(leftMs, WARNINGS_BACK_MS)

    data class Part(val type: String, val startS: Double, val endS: Double)

    /** Is every known scene after the credits over? True without one. It counts in the second half only, and ends with the file at the latest. */
    fun sceneOver(parts: List<Part>, positionMs: Long, durationMs: Long): Boolean {
        if (durationMs <= 0L) return true
        val end = parts.filter {
            it.type == "post-credits" && it.startS.isFinite() && it.endS.isFinite() && it.endS > it.startS &&
                it.startS * 1000.0 >= durationMs / 2.0 && it.startS * 1000.0 < durationMs
        }.maxOfOrNull { it.endS } ?: return true
        return positionMs >= minOf((end * 1000.0).toLong(), durationMs)
    }
}
