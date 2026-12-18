package com.nuvio.tv.core.nuvioc

// [fork] Nuvio C round 95 (2026-12-18, canvas "Nuvio C: Library panel" B2 + C tabs, L1): pure rules for the
// add-to-lists panel (LIST_PICKER_95) and the Library page slim bar (LIBRARY_SLIM_95).
object NuvioCRound95Rules {
    /** Lists shown at once in the panel before the list box scrolls. */
    const val VISIBLE_LISTS = 5

    /** Source order for the panel's tabs: your Library source first, the rest in official order. */
    fun <T> sourceOrder(sources: List<T>, preferred: T?): List<T> {
        val first = sources.firstOrNull { it == preferred } ?: return sources
        return listOf(first) + sources.filter { it != first }
    }

    /** How many lists are ticked among [keys]. */
    fun tickedCount(keys: List<String>, membership: Map<String, Boolean>): Int =
        keys.count { membership[it] == true }

    /** Lists below the box after the last one on screen (0 when everything fits). */
    fun moreBelow(total: Int, lastVisibleIndex: Int): Int =
        if (total <= 0 || lastVisibleIndex < 0) 0 else (total - 1 - lastVisibleIndex).coerceAtLeast(0)

    /** Grid edges for a poster at [index] of [count] posters in [columns] columns (held keys stop there). */
    fun gridEdges(index: Int, count: Int, columns: Int): Set<Edge> {
        if (index < 0 || index >= count || columns <= 0) return emptySet()
        val edges = mutableSetOf<Edge>()
        val col = index % columns
        if (col == 0) edges += Edge.LEFT
        if (col == columns - 1 || index == count - 1) edges += Edge.RIGHT
        if (index < columns) edges += Edge.UP
        val lastRowStart = ((count - 1) / columns) * columns
        if (index >= lastRowStart) edges += Edge.DOWN
        return edges
    }

    enum class Edge { LEFT, RIGHT, UP, DOWN }
}
