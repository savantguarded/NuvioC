package com.nuvio.tv.core.nuvioc

/** [fork] Nuvio C round 137, pure rules (tests in NuvioCRound137Test). [p] = 0 carousel, 1 rows. */
object NuvioCRound137Rules {
    /** FEATURED_STILL_137: what the rows' picture is moved by, so that it stands still while the rows around it still have [drop] to rise. */
    fun still(p: Float, drop: Float): Float = -(1f - p) * drop

    /** The rows' own colours: whole early, while the carousel still covers them, so the picture on them never shows its box. */
    fun colours(p: Float): Float = (p / 0.25f).coerceIn(0f, 1f)

    /** How far the carousel's foot has melted away: done when its text has gone, not before. */
    fun foot(p: Float): Float = (p / 0.35f).coerceIn(0f, 1f)

    /** Where the melting foot begins (share of the carousel's height): at its very end at first, a third from it once [gone] is 1. */
    fun footFrom(gone: Float): Float = 1f - 0.34f * gone.coerceIn(0f, 1f)

    /** CW_FIRST_137: the first card has the focus but the row does not stand at its beginning. */
    fun offStart(firstVisible: Int, offset: Int): Boolean = firstVisible > 0 || offset > 0

    /** SEEK_SIZE_137: height of a seek picture in dp, the same for every source, with or without a Seekr key. */
    const val SEEK_PICTURE_HEIGHT = 135
}
