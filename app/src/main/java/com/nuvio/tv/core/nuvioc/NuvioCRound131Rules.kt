package com.nuvio.tv.core.nuvioc

/** [fork] Nuvio C round 131: the rules behind it. Pure, tested. */
object NuvioCRound131Rules {
    // ---- Live TV, Sports: what OK does on a game ----

    enum class GameKey { WATCH, SEARCHING, PICK, REMIND, NOTHING }

    /** [channels] = how many of yours show it; null while they are still being looked up. */
    fun gameKey(state: String, toCome: Boolean, channels: Int?): GameKey = when {
        state == "post" -> GameKey.NOTHING
        state == "pre" && toCome -> GameKey.REMIND
        channels == null -> GameKey.SEARCHING
        channels == 0 -> GameKey.PICK
        else -> GameKey.WATCH
    }

    /** Size of the large score, so "114 – 108" stands in the same place as "2 – 1". */
    fun scoreSize(text: String): Int = when { text.length <= 5 -> 72; text.length <= 7 -> 52; else -> 38 }

    /** Size of a team's name by its longest word, which can't be broken. */
    fun nameSize(name: String): Int = (name.split(' ').maxOfOrNull { it.length } ?: 0).let { n -> when { n <= 8 -> 28; n <= 11 -> 24; else -> 19 } }

    // ---- Live TV: the highlight ----

    /** Where the ring is drawn: its line's place, but never past the edges of its list while a held key outruns the scroll. */
    fun ringTop(wanted: Float, ring: Float, list: Float): Float = wanted.coerceIn(0f, maxOf(0f, list - ring))

    // ---- The first add-on subtitle ----

    /** How long the first subtitle add-on in your order may keep the others waiting. */
    const val FIRST_ADDON_WAIT_MS = 3_000L

    /** [items] in the order of your add-ons; add-ons that aren't in [order] last, each one's own order kept. */
    fun <T> inOrder(items: List<T>, order: List<String>, addon: (T) -> String): List<T> {
        if (order.isEmpty()) return items
        val at = order.withIndex().associate { (i, n) -> n to i }
        return items.sortedBy { at[addon(it)] ?: Int.MAX_VALUE }
    }

    /** May [pick]'s add-on be taken now? Yes once every add-on has answered, when it is the first one anyway, or after the wait. */
    fun mayTake(pick: String, order: List<String>, loading: Boolean, waitedMs: Long): Boolean =
        !loading || order.isEmpty() || pick == order.first() || waitedMs >= FIRST_ADDON_WAIT_MS

    // ---- HDR dim ----

    /** What is still to be taken off when official's own HDR style has already dimmed to [done]: never dimmed twice. */
    fun dimLeft(factor: Float, done: Float): Float = if (done >= 1f) factor else if (done <= factor) 1f else factor / done

    // ---- Settings ----

    /** Is a row still "New"? [seen] = when the update that brought it reached this TV. */
    fun stillNew(seen: Long, now: Long, forMs: Long): Boolean = now - seen < forMs

    /** Every word of [query] starts a word of [text], in any order: "sub sync" finds "Auto Sync Subtitles". */
    fun found(query: String, text: String): Boolean {
        val words = text.lowercase().split(Regex("[^\\p{L}\\p{N}]+"))
        return query.lowercase().split(Regex("[^\\p{L}\\p{N}]+")).filter { it.isNotEmpty() }.let { asked -> asked.isNotEmpty() && asked.all { q -> words.any { it.startsWith(q) } } }
    }
}
