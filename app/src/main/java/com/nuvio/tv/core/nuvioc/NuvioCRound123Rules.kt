package com.nuvio.tv.core.nuvioc

/** [fork] round 123 pure rules (tests in NuvioCRound123Test). */
object NuvioCRound123Rules {
    /** One part of the facts line; [chip] = drawn in a small box (the age rating). */
    data class Fact(val text: String, val chip: Boolean = false)

    /** Year, age rating, then seasons for a show or the length ([both]: seasons and length); what isn't known goes, together with its dot. */
    fun facts(year: String?, ageRating: String?, seasons: String?, length: String?, both: Boolean = false): List<Fact> = listOfNotNull(
        year.known()?.let { Fact(it) },
        ageRating.known()?.let { Fact(it, chip = true) },
        (seasons.known() ?: length.known())?.let { Fact(it) },
        length.known()?.takeIf { both && seasons.known() != null }?.let { Fact(it) }
    )

    /** Whether the ratings stand on the buttons' line: both fit with [gap] between them. */
    fun sameLine(width: Int, buttons: Int, ratings: Int, gap: Int): Boolean = buttons + gap + ratings <= width

    /**
     * The soft fade along the bottom of the picture, from how strong the left shade is ([shade]: 1 at rest, [overTrailer]
     * over a background trailer, 0 scrolled down or in a full-screen trailer). First the light part, then what a still
     * picture gets on top of it.
     */
    fun bottomFade(shade: Float, overTrailer: Float): Pair<Float, Float> {
        val s = shade.coerceIn(0f, 1f)
        if (overTrailer <= 0f || overTrailer >= 1f) return s to s
        return (s / overTrailer).coerceAtMost(1f) to ((s - overTrailer) / (1f - overTrailer)).coerceIn(0f, 1f)
    }

    private fun String?.known(): String? = this?.trim()?.takeIf { it.isNotEmpty() }
}
