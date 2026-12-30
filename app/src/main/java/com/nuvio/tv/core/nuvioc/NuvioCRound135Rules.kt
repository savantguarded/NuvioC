package com.nuvio.tv.core.nuvioc

/** [fork] Nuvio C round 135 FEATURED_TURNS_135: Featured and Continue Watching never show their logos and texts together. [p] = 0 carousel, 1 rows. */
object NuvioCRound135Rules {
    /** The carousel's text: gone after the first third of the way. */
    fun leaving(p: Float): Float = (1f - p / 0.35f).coerceIn(0f, 1f)

    /** The text above the rows: starts when the other has gone, whole shortly before the end. */
    fun coming(p: Float): Float = ((p - 0.4f) / 0.5f).coerceIn(0f, 1f)
}
