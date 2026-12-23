package com.nuvio.tv.core.nuvioc

// [fork] Nuvio C round 107: small rules kept apart from the screens so they can be tested.
object NuvioCRound107Rules {
    /** HOME_RETURN_107: "go to the top" is a request only once; [handled] is the last request the rows already carried out. */
    fun topWanted(trigger: Int, handled: Int): Boolean = trigger > 0 && trigger != handled

    /** RATINGS_ALL_107: one rating of one title from one place. [score] 0 = taken away. [at] 0 = when is not known. */
    data class Rated(val show: Boolean, val imdb: String?, val tmdb: Int?, val score: Int, val at: Long) {
        /** Every key the title can be looked up by; the first one names it. */
        val keys: List<String>
            get() {
                val p = if (show) "show:" else "movie:"
                return listOfNotNull(imdb?.let { p + it }, tmdb?.let { p + "tmdb" + it })
            }
    }

    /** "movie:tt123" / "show:tmdb456" -> a rating with that one id; null for anything else. */
    fun ratedFromKey(key: String, score: Int, at: Long): Rated? {
        val show = key.startsWith("show:")
        if (!show && !key.startsWith("movie:")) return null
        val raw = key.substringAfter(':')
        val tmdb = raw.takeIf { it.startsWith("tmdb") }?.removePrefix("tmdb")?.toIntOrNull()
        if (tmdb == null && !raw.startsWith("tt")) return null
        return Rated(show, raw.takeIf { tmdb == null }, tmdb, score, at)
    }

    /**
     * RATINGS_ALL_107: the same title rated in several places becomes one rating, the newest. Titles are matched by IMDb or
     * TMDB id, also when one place knows only the first and another only the second, as long as a third knows both. With no
     * dates to go by, the earlier list wins. A title whose newest entry is "taken away" is left out.
     */
    fun mergeRatings(lists: List<List<Rated>>): List<Rated> {
        val all = lists.flatten().filter { it.keys.isNotEmpty() }
        val parent = IntArray(all.size) { it }
        fun root(i: Int): Int { var r = i; while (parent[r] != r) { parent[r] = parent[parent[r]]; r = parent[r] }; return r }
        val owner = HashMap<String, Int>(all.size * 2)
        all.forEachIndexed { i, r ->
            r.keys.forEach { k ->
                val o = owner[k]
                if (o == null) owner[k] = i
                else { val a = root(o); val b = root(i); if (a != b) parent[maxOf(a, b)] = minOf(a, b) }
            }
        }
        val groups = LinkedHashMap<Int, MutableList<Rated>>()
        all.forEachIndexed { i, r -> groups.getOrPut(root(i)) { ArrayList(2) }.add(r) }
        return groups.values.mapNotNull { g ->
            val newest = g.maxBy { it.at } // the first of equals
            if (newest.score !in 1..10) null
            else newest.copy(imdb = newest.imdb ?: g.firstNotNullOfOrNull { it.imdb }, tmdb = newest.tmdb ?: g.firstNotNullOfOrNull { it.tmdb })
        }
    }

    /**
     * Scores by key for looking titles up, which also knows the rating of each title once: a title with two ids sits under two
     * keys, so counting the map's values counted it twice.
     */
    class Scores(private val byKey: Map<String, Int>, val perTitle: List<Int>) : Map<String, Int> by byKey

    fun scoresOf(rated: List<Rated>): Scores {
        val map = HashMap<String, Int>(rated.size * 2)
        rated.forEach { r -> r.keys.forEach { map[it] = r.score } }
        return Scores(map, rated.map { it.score })
    }

    /** One score per rated title. */
    fun perTitle(scores: Map<String, Int>): List<Int> = (scores as? Scores)?.perTitle ?: scores.values.toList()

    /** One rating as a line of the kept copy, and back. */
    fun ratedLine(r: Rated): String = listOf(if (r.show) "s" else "m", r.imdb.orEmpty(), r.tmdb?.toString().orEmpty(), r.score.toString(), r.at.toString()).joinToString("\t")

    fun ratedOfLine(line: String): Rated? {
        val p = line.split('\t')
        if (p.size != 5) return null
        return Rated(p[0] == "s", p[1].ifEmpty { null }, p[2].toIntOrNull(), p[3].toIntOrNull() ?: return null, p[4].toLongOrNull() ?: 0L)
            .takeIf { it.keys.isNotEmpty() }
    }

    /** INSIGHTS_107: how large the faces are and how many go on one line, by how many there are. */
    data class Faces(val size: Int, val perRow: Int)
    fun faces(count: Int): Faces = when (count) {
        0, 1 -> Faces(68, 1)
        2 -> Faces(56, 2)
        3 -> Faces(48, 3)
        else -> Faces(40, 2)
    }
}
