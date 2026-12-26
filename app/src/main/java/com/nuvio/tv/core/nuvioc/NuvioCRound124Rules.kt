package com.nuvio.tv.core.nuvioc

/** [fork] Nuvio C round 124: the rules behind it. Pure, tested. */
object NuvioCRound124Rules {
    // ---- Continue Watching: "+3" ----

    /** False when [released] is a plain date before [from] ("2026-10-26"), so it needs no closer look. */
    fun maybeRecent(released: String?, from: String): Boolean {
        if (released.isNullOrBlank()) return false
        val dated = released.length >= 10 && released[4] == '-' && released[7] == '-'
        return !dated || released.substring(0, 10) >= from
    }

    private const val SHOWS_MAX = 100
    private const val EPISODES_MAX = 60

    /** One line per show: "tt123=2.4,2.5". Only shows with something to count. */
    fun encodeCounts(left: Map<String, Set<Pair<Int, Int>>>): String = left.filter { it.value.size > 1 && it.key.isNotBlank() && '\n' !in it.key && '=' !in it.key }.toSortedMap()
        .entries.take(SHOWS_MAX).joinToString("\n") { (id, eps) -> id + "=" + eps.sortedWith(compareBy({ it.first }, { it.second })).take(EPISODES_MAX).joinToString(",") { "${it.first}.${it.second}" } }

    fun decodeCounts(text: String): Map<String, Set<Pair<Int, Int>>> = text.lineSequence().mapNotNull { line ->
        val at = line.lastIndexOf('=')
        if (at <= 0) return@mapNotNull null
        val eps = line.substring(at + 1).split(',').mapNotNullTo(HashSet()) { e ->
            val s = e.substringBefore('.').toIntOrNull(); val n = e.substringAfter('.', "").toIntOrNull()
            if (s == null || n == null) null else s to n
        }
        if (eps.isEmpty()) null else line.substring(0, at) to eps
    }.toMap()

    // ---- lists that slide under a fixed header ----

    /** 0 at the very top, 1 once [reach] pixels have gone up. */
    fun headFade(firstIndex: Int, offset: Int, reach: Float): Float = if (firstIndex > 0 || reach <= 0f) 1f else (offset / reach).coerceIn(0f, 1f)

    // ---- the sidebar's pages, moved in place ----

    /** [order] with [page] moved [by] places; null when it stands at the end already. */
    fun moved(order: List<String>, page: String, by: Int): List<String>? {
        val from = order.indexOf(page)
        val to = from + by
        if (from < 0 || to !in order.indices) return null
        return order.toMutableList().apply { add(to, removeAt(from)) }
    }
}
