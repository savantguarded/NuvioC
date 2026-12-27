package com.nuvio.tv.core.nuvioc

/** [fork] Nuvio C round 126: the rules behind it. Pure, tested. */
object NuvioCRound126Rules {
    /**
     * Details page: how far to scroll so a row under the page's top is in place ([distance]) and no more than [room] of the top
     * is left; [heroEnd] = where the top ends now. The same resting place from above and from below, so nothing swings.
     */
    fun clear(distance: Float, heroEnd: Float, room: Float): Float =
        maxOf(distance, heroEnd - room)

    /** Round 127, the player's Info panel: the facts line ("S5 E4", date, length) and the genres. A part never breaks in two; a line may, after a dot. */
    fun aboutLines(line: String?, genres: List<String>): Pair<String?, String?> {
        var facts = line.orEmpty().split(" \u00B7 ").map { it.trim() }.filter { it.isNotEmpty() }
        if (facts.size > 1 && facts[0].matches(Regex("S\\d+")) && facts[1].matches(Regex("E\\d+"))) facts = listOf("${facts[0]} ${facts[1]}") + facts.drop(2)
        return spaced(facts) to spaced(genres.map { it.trim() }.filter { it.isNotEmpty() }.distinct().take(3))
    }

    private fun spaced(parts: List<String>): String? =
        parts.joinToString("\u00A0\u00A0\u00B7\u00A0 ") { it.replace(' ', '\u00A0') }.ifEmpty { null }
}
