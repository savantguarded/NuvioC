package com.nuvio.tv.core.nuvioc

/** [fork] round 114 pure rules (tests in NuvioCRound114RulesTest): profile pills, the Information tiles, Live TV's band. */
object NuvioCRound114Rules {

    /** The larger profile pill's width (dp) for a name [name] dp wide; never under 190 or over 420. */
    fun pill(name: Float): Float = (97f + name + 34f).coerceIn(190f, 420f)

    /** "Best Picture, Best Director, ..." on one line: "Best" is said once, and past [keep] awards the rest are counted. */
    fun awards(line: String, keep: Int = 4): String {
        val all = line.split(", ").map { it.trim() }.filter { it.isNotEmpty() }
        val said = all.take(keep).mapIndexed { i, a -> if (i > 0 && all[0].startsWith("Best ") && a.startsWith("Best ")) a.removePrefix("Best ") else a }
        return said.joinToString(", ") + if (all.size > keep) " and ${all.size - keep} more" else ""
    }

    /** "in 5m", "in 2h 10m", for a programme that has not begun; minutes are rounded up. */
    fun startsIn(start: Long, now: Long): String = ((start - now + 59_999) / 60_000).coerceAtLeast(0).let { m ->
        if (m < 60) "in ${m}m" else if (m % 60 == 0L) "in ${m / 60}h" else "in ${m / 60}h ${m % 60}m"
    }
}
