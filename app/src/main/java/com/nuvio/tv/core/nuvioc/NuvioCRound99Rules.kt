package com.nuvio.tv.core.nuvioc

/** [fork] round 99: pure rules for the Watch Party pill's names (tested in NuvioCRound99RulesTest). */
object NuvioCRound99Rules {
    /** The names the pill shows and how many people are left over. */
    data class PillNames(val names: List<String>, val extra: Int)

    /**
     * Up to [max] full names: the other people first, in party order, then you; blank names are skipped. [extra] counts
     * everyone not named (shown as "+N").
     */
    fun pillNames(members: List<Pair<String, String>>, selfId: String?, max: Int = 2): PillNames {
        val named = members.filter { it.second.isNotBlank() }
        val ordered = named.filter { it.first != selfId } + named.filter { it.first == selfId }
        val shown = ordered.take(max.coerceAtLeast(0)).map { it.second.trim() }
        return PillNames(shown, (members.size - shown.size).coerceAtLeast(0))
    }
}
