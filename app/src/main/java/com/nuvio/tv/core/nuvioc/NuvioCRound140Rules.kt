package com.nuvio.tv.core.nuvioc

import com.nuvio.tv.core.nuvioc.NuvioCRound113Rules.Ep

/** [fork] Nuvio C round 140: the rules behind it. Pure, tested. */
object NuvioCRound140Rules {
    // ---- specials ----

    /**
     * The seasons to offer. Without [specials] season 0 goes, unless the show has nothing else or one of them is playing
     * ([now]).
     */
    fun seasons(all: List<Int>, specials: Boolean, now: Int? = null): List<Int> =
        if (specials || now == 0 || all.none { it > 0 }) all else all.filter { it > 0 }

    // ---- finding an episode above the seasons ----

    /**
     * What [query] finds: numbers as in round 113 (9, s4e9, 4x09); words in the name first, then those found with the plot's
     * help. [told]: an episode's name and plot together, already folded; null = no plot.
     */
    fun find(all: List<Ep>, query: String, max: Int = 60, told: (Ep) -> String?): List<Ep> {
        val named = NuvioCRound113Rules.find(all, query, max)
        val words = NuvioCRound113Rules.fold(query.trim()).split(' ').filter { it.isNotBlank() }
        if (words.isEmpty() || words.all { w -> w.all(Char::isDigit) } || (named.isNotEmpty() && NUMBER.matches(query.trim().lowercase())) || query.trim().length < 3) return named
        val have = named.mapTo(HashSet()) { it.index }
        val more = all.sortedWith(compareBy({ if (it.season == 0) Int.MAX_VALUE else it.season }, { it.episode })).filter { e ->
            e.index !in have && told(e)?.let { t -> words.all { it in t } } == true
        }
        return (named + more).take(max)
    }

    private val NUMBER = Regex("""^(?:s?\s*\d{1,3}\s*[ex]|e|ep|episode)\s*\d{1,4}$""")
}
