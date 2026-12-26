package com.nuvio.tv.core.nuvioc

import java.text.Normalizer

/** [fork] Nuvio C round 113: the rules behind it. Pure, tested. */
object NuvioCRound113Rules {
    // ---- 1. how many episodes are new ----

    /**
     * New episodes of a show whose next one, [season] x [episode], came out after the last watch: that one and every later
     * aired one not watched yet. [aired] holds no specials and nothing in the future; those are left out here too.
     */
    fun newCount(aired: Collection<Pair<Int, Int>>, watched: Set<Pair<Int, Int>>, season: Int, episode: Int): Int =
        aired.count { (s, e) -> s > 0 && (s > season || (s == season && e >= episode)) && (s to e) !in watched }

    // ---- 2. finding an episode ----

    enum class Zone { GRAPH, TOGGLE, FIELD, RESULTS }
    enum class Way { UP, DOWN, LEFT, RIGHT }

    /** Where the page opens: on the graph, or in the field when there are no ratings or it was opened to search. */
    fun opens(graph: Boolean, search: Boolean): Zone = if (graph && !search) Zone.GRAPH else Zone.FIELD

    /** Where a press leads from [z]. [top]: the graph's first row; [mine]: the IMDb / Mine switch is there; [results]: matches on screen. */
    fun step(z: Zone, way: Way, top: Boolean, mine: Boolean, results: Boolean, graph: Boolean, typed: Boolean, search: Boolean = true): Zone = when (z) {
        Zone.GRAPH -> if (way == Way.UP && top) (if (search) Zone.FIELD else if (mine) Zone.TOGGLE else z) else z
        Zone.TOGGLE -> when (way) { Way.DOWN -> Zone.GRAPH; Way.UP -> if (search) Zone.FIELD else z; else -> z }
        Zone.FIELD -> when {
            way == Way.DOWN && results -> Zone.RESULTS
            way == Way.DOWN && !typed && graph -> Zone.GRAPH
            way == Way.LEFT && !typed && graph && mine -> Zone.TOGGLE
            else -> z
        }
        Zone.RESULTS -> if (way == Way.UP && top) Zone.FIELD else z
    }

    /** Back: out of a search to the graph (or the empty field without one); null = the page closes. */
    fun back(z: Zone, typed: Boolean, graph: Boolean): Zone? = when {
        typed -> if (graph) Zone.GRAPH else Zone.FIELD
        z == Zone.FIELD && graph -> Zone.GRAPH
        else -> null
    }

    data class Ep(val index: Int, val season: Int, val episode: Int, val name: String)

    /**
     * What [query] finds. 9 = episode 9 of every season, then the 9th of the whole show; s4e9 or 4x09 = that one; words = all of
     * them in the name, accents ignored. Specials last.
     */
    fun find(all: List<Ep>, query: String, max: Int = 80): List<Ep> {
        val q = query.trim().lowercase()
        if (q.isEmpty()) return emptyList()
        val eps = all.sortedWith(compareBy({ if (it.season == 0) Int.MAX_VALUE else it.season }, { it.episode }))
        Regex("""^s?\s*(\d{1,3})\s*[ex]\s*(\d{1,4})$""").find(q)?.let { m ->
            val s = m.groupValues[1].toInt(); val e = m.groupValues[2].toInt()
            return eps.filter { it.season == s && it.episode == e }
        }
        Regex("""^(?:e|ep|episode)?\s*(\d{1,4})$""").find(q)?.let { m ->
            val n = m.groupValues[1].toInt()
            val each = eps.filter { it.episode == n && it.season != 0 }
            val nth = eps.filter { it.season != 0 }.getOrNull(n - 1)
            return (if (nth != null && nth !in each) each + nth else each).take(max)
        }
        val words = fold(q).split(Regex("\\s+")).filter { it.isNotBlank() }
        return eps.filter { v -> fold(v.name).let { n -> words.all { it in n } } }.take(max)
    }

    private fun fold(s: String): String = Normalizer.normalize(s.lowercase(), Normalizer.Form.NFD).replace(Regex("\\p{M}+"), "")

    // ---- 4. whose skip time to use ----

    /** One source's answer for one part of one episode, in seconds; [end] may be the end of the file (Double.MAX_VALUE). */
    data class Skip(val source: String, val part: String, val start: Double, val end: Double)

    const val AGREE_SECONDS = 8.0
    val PARTS = listOf("intro", "recap", "outro")
    /** Round 125: IntroHater joins (SKIP_INTROHATER_125), Anime Skip leaves (NO_ANIMESKIP_125); a saved order loses and gains them by itself. */
    val DEFAULT_ORDER = listOfNotNull(
        "skipdb", "theintrodb", "introdb", if (com.nuvio.tv.NuvioCFeatures.SKIP_INTROHATER_125) "introhater" else null,
        "aniskip", if (com.nuvio.tv.NuvioCFeatures.NO_ANIMESKIP_125) null else "animeskip"
    )

    /** Saved order made whole: unknown names dropped, new ones at their usual place at the end. */
    fun order(saved: List<String>): List<String> = (saved.filter { it in DEFAULT_ORDER } + DEFAULT_ORDER).distinct()

    fun agree(a: Skip, b: Skip): Boolean {
        fun near(x: Double, y: Double) = x == y || kotlin.math.abs(x - y) <= AGREE_SECONDS
        return near(a.start, b.start) && near(a.end, b.end)
    }

    /**
     * For each part on its own: with [majority], the time most sources agree on (the highest source among them gives the
     * numbers; equal groups: the one holding the highest source); else the highest source that has one.
     */
    fun choose(all: List<Skip>, order: List<String>, majority: Boolean): List<Skip> {
        val rank = order.withIndex().associate { it.value to it.index }
        val known = all.filter { it.source in rank && it.end > it.start }.sortedBy { rank.getValue(it.source) }
        return known.map { it.part }.distinct().mapNotNull { part ->
            val l = known.filter { it.part == part }
            val first = l.firstOrNull() ?: return@mapNotNull null
            if (!majority) return@mapNotNull first
            val best = l.maxByOrNull { a -> l.filter { agree(a, it) }.map { it.source }.toSet().size * 100 - rank.getValue(a.source) } ?: first
            if (l.filter { agree(best, it) }.map { it.source }.toSet().size >= 2) best else first
        }
    }
}
