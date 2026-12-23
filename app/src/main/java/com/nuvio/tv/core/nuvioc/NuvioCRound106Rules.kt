package com.nuvio.tv.core.nuvioc

// [fork] Nuvio C round 106: small rules kept apart from the screens so they can be tested.
object NuvioCRound106Rules {
    /**
     * SETTINGS_STOPS_106: a settings description with its closing full stop. Short labels (under three words), links,
     * addresses and text that already ends in a mark stay as they are; Chinese and Japanese get their own stop.
     */
    fun fullStop(text: String): String {
        val t = text.trimEnd()
        val last = t.lastOrNull() ?: return text
        val cjk = last.code in 0x3040..0x30FF || last.code in 0x4E00..0x9FFF
        if (cjk) return if (t.length >= 6) "$t。" else text
        if (!last.isLetterOrDigit() && last !in ")]\"'”’»%") return text
        // a stop already inside the closing bracket or quote is enough
        if (last in ")]\"'”’»" && t.dropLast(1).lastOrNull()?.let { it in ".!?…" } == true) return text
        if (t.split(' ').count { it.isNotBlank() } < 3) return text
        val end = t.substringAfterLast(' ')
        if ('/' in end && '.' in end || '@' in end || "://" in end) return text
        return "$t."
    }

    /**
     * FOCUS_GLIDE_106: how far a row scrolls for a card at [offset] (from the row's left edge), [size] wide, in a row
     * [container] wide with [margin] on both sides. Nothing while the card is in full view, so only the focus moves; past
     * an edge, just enough to bring it in. A card wider than the space lines up with the side reading starts from.
     */
    fun glideScroll(offset: Float, size: Float, container: Float, margin: Float, rtl: Boolean): Float {
        val low = margin
        val high = container - margin
        val move = when {
            size > high - low -> if (rtl) offset + size - high else offset - low
            offset < low -> offset - low
            offset + size > high -> offset + size - high
            else -> 0f
        }
        return if (kotlin.math.abs(move) < 1f) 0f else move
    }

    /** FILMOGRAPHY_106: the sort choices. */
    enum class FilmSort { NEWEST, OLDEST, BEST_KNOWN, HIGHEST, A_TO_Z }

    /** One title as the filmography sorts it. [date] is yyyy-MM-dd or a year. */
    data class FilmKey(val name: String, val date: String?, val votes: Int, val rating: Float?)

    /** Highest rated ignores titles with too few votes to mean anything (they go last). */
    const val MIN_VOTES = 50

    fun <T> sortFilms(items: List<T>, sort: FilmSort, key: (T) -> FilmKey): List<T> = when (sort) {
        // titles with no date yet are announced ones: first when newest is first, last when oldest is
        FilmSort.NEWEST -> items.sortedByDescending { key(it).date?.takeIf(String::isNotBlank) ?: "9999" }
        FilmSort.OLDEST -> items.sortedBy { key(it).date?.takeIf(String::isNotBlank) ?: "9999" }
        FilmSort.BEST_KNOWN -> items.sortedByDescending { key(it).votes }
        FilmSort.HIGHEST -> items.sortedWith(
            compareByDescending<T> { key(it).votes >= MIN_VOTES }.thenByDescending { key(it).rating ?: 0f }.thenByDescending { key(it).votes }
        )
        FilmSort.A_TO_Z -> items.sortedBy { key(it).name.lowercase().removePrefix("the ").removePrefix("a ").trim() }
    }

    /**
     * FILMOGRAPHY_106: "S1 E3", "S1 E3, E5" or "S1 E3, S2 E1" from the episodes TMDB lists for one credit. Null when the list
     * is empty, longer than [max], or doesn't match [count] (TMDB's list can be incomplete, and a wrong one is worse than none).
     */
    fun episodeLabel(episodes: List<Pair<Int, Int>>, count: Int?, max: Int = 3): String? {
        val list = episodes.distinct().sortedWith(compareBy({ it.first }, { it.second }))
        if (list.isEmpty() || list.size > max || (count != null && count > 0 && count != list.size)) return null
        val out = StringBuilder()
        var season: Int? = null
        for ((s, e) in list) {
            if (out.isNotEmpty()) out.append(", ")
            if (s != season) out.append("S").append(s).append(' ')
            out.append("E").append(e)
            season = s
        }
        return out.toString()
    }

    /** SUB_HOLD_106: what the sync of the add-on subtitle is doing, and what the hold does next. */
    enum class HoldSync { NONE, RUNNING, BAD }
    enum class HoldStep { WAIT, SHOW_ADDON, KEEP_BUILT_IN }

    /** A sync that is still going after this long no longer keeps the add-on subtitle back. */
    const val HOLD_SYNC_MAX_MS = 60_000L
    private const val HOLD_LOAD_MAX_MS = 30_000L
    private const val HOLD_FAIL_GRACE_MS = 1_500L

    fun holdStep(loaded: Boolean, loadFailed: Boolean, sync: HoldSync, elapsedMs: Long): HoldStep = when {
        sync == HoldSync.BAD -> HoldStep.KEEP_BUILT_IN
        sync == HoldSync.RUNNING && elapsedMs < HOLD_SYNC_MAX_MS -> HoldStep.WAIT
        loaded -> HoldStep.SHOW_ADDON
        loadFailed && elapsedMs >= HOLD_FAIL_GRACE_MS -> HoldStep.KEEP_BUILT_IN
        elapsedMs >= HOLD_LOAD_MAX_MS -> HoldStep.KEEP_BUILT_IN
        else -> HoldStep.WAIT
    }
}
