package com.nuvio.tv.core.nuvioc

/** [fork] round 120 QUEUE_120: one title in line. Nothing else is kept about it. */
data class NuvioCQueueItem(val id: String, val type: String, val name: String, val year: Int?, val poster: String?) {
    val series: Boolean get() = type.trim().lowercase() in setOf("series", "tv", "show", "tvshow")
    val title: String get() = NuvioCRound120Rules.titled(name, year)
}

/** A line and the title it belongs to; [at] = when it last changed. An empty one with an owner means "cleared", so that travels too. */
data class NuvioCQueueSaved(val owner: String, val at: Long, val items: List<NuvioCQueueItem>)

/** Auto skip intro as chosen in the player, and the title it belongs to; [on] null = cleared. */
data class NuvioCIntroSaved(val owner: String, val at: Long, val on: Boolean?)

/** Pure, tests in NuvioCRound120Test. */
object NuvioCQueueRules {
    const val MAX = 20
    private const val F = "\u001F"
    private const val L = "\n"
    private fun clean(s: String?) = s.orEmpty().replace(F, " ").replace(L, " ").trim()

    fun encode(q: NuvioCQueueSaved?): String = if (q == null) "" else
        (listOf(listOf("1", q.at.toString(), clean(q.owner)).joinToString(F)) +
            q.items.map { listOf(clean(it.id), clean(it.type), clean(it.name), it.year?.toString().orEmpty(), clean(it.poster)).joinToString(F) }).joinToString(L)

    fun decode(raw: String?): NuvioCQueueSaved? {
        val lines = raw?.split(L)?.takeIf { it.isNotEmpty() } ?: return null
        val head = lines.first().split(F)
        if (head.size != 3 || head[0] != "1") return null
        val items = lines.drop(1).mapNotNull { l ->
            val p = l.split(F)
            if (p.size != 5 || p[0].isEmpty() || p[1].isEmpty()) null else NuvioCQueueItem(p[0], p[1], p[2], p[3].toIntOrNull(), p[4].ifEmpty { null })
        }
        return NuvioCQueueSaved(head[2], head[1].toLongOrNull() ?: return null, items.distinctBy { it.id }.take(MAX))
    }

    fun encodeIntro(i: NuvioCIntroSaved?): String = if (i == null) "" else listOf("1", i.at.toString(), clean(i.owner), when (i.on) { true -> "on"; false -> "off"; null -> "" }).joinToString(F)

    fun decodeIntro(raw: String?): NuvioCIntroSaved? {
        val p = raw?.split(F) ?: return null
        if (p.size != 4 || p[0] != "1") return null
        return NuvioCIntroSaved(p[2], p[1].toLongOrNull() ?: return null, when (p[3]) { "on" -> true; "off" -> false; else -> null })
    }

    /** What stays when another TV's copy arrives: the one changed last. */
    fun newer(here: NuvioCQueueSaved?, there: NuvioCQueueSaved?): NuvioCQueueSaved? = if (there == null || (here != null && here.at >= there.at)) here else there
    fun newerIntro(here: NuvioCIntroSaved?, there: NuvioCIntroSaved?): NuvioCIntroSaved? = if (there == null || (here != null && here.at >= there.at)) here else there

    /** OK on a poster: in at the end, or out. Null when the line is full. */
    fun toggled(items: List<NuvioCQueueItem>, item: NuvioCQueueItem): List<NuvioCQueueItem>? = when {
        items.any { it.id == item.id } -> items.filterNot { it.id == item.id }
        items.size >= MAX -> null
        else -> items + item
    }

    fun moved(items: List<NuvioCQueueItem>, id: String, by: Int): List<NuvioCQueueItem> {
        val at = items.indexOfFirst { it.id == id }
        if (at < 0) return items
        val to = (at + by).coerceIn(0, items.lastIndex)
        return if (to == at) items else items.toMutableList().apply { add(to, removeAt(at)) }
    }

    /** 1 for the next one; null when it isn't in line. */
    fun place(items: List<NuvioCQueueItem>, id: String): Int? = items.indexOfFirst { it.id == id }.takeIf { it >= 0 }?.plus(1)

    /** Every search add-on's answer as one list: titles named exactly so first, then those starting with it, each title once. */
    fun found(query: String, answers: List<List<NuvioCQueueItem>>): List<NuvioCQueueItem> {
        val q = query.trim().lowercase()
        val out = ArrayList<NuvioCQueueItem>()
        for (i in 0 until (answers.maxOfOrNull { it.size } ?: 0)) answers.forEach { a -> a.getOrNull(i)?.let { out += it } }
        return out.distinctBy { it.id }.distinctBy { Triple(it.name.lowercase(), it.year, it.series) }
            .sortedBy { val n = it.name.lowercase(); if (n == q) 0 else if (n.startsWith(q)) 1 else 2 }.take(40)
    }

    /** TMDB's 185 px wide picture; any other address as it is. */
    fun small(poster: String?): String? = poster?.takeIf { it.isNotBlank() }?.let { p -> if ("image.tmdb.org/t/p/" in p) p.replace(Regex("/t/p/[^/]+/"), "/t/p/w185/") else p }

    fun year(releaseInfo: String?): Int? = releaseInfo?.let { Regex("(18|19|20)\\d\\d").find(it)?.value?.toIntOrNull() }

    /**
     * Whether the film is over: its credits run with nothing after them, or its last seconds. [creditsAt] = where they start
     * (null = not known, or a scene follows).
     */
    fun over(positionMs: Long, durationMs: Long, creditsAt: Long?, countdownS: Int): Boolean =
        durationMs > 0L && (durationMs - positionMs <= countdownS * 1000L || (creditsAt != null && creditsAt > durationMs / 2 && positionMs >= creditsAt))
}
