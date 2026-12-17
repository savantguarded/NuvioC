package com.nuvio.tv.core.nuvioc

/** [fork] round 89: pure rules for the Watch Party panel and the OSD About line (tested in NuvioCRound89RulesTest). */
object NuvioCRound89Rules {
    /** A six-letter party code reads as two groups ("QGL GTJ"); anything else is left as it is. */
    fun spacedCode(code: String): String = if (code.length == 6) code.substring(0, 3) + " " + code.substring(3) else code

    /** The About meta line with up to three genres after it; null when there is nothing to show. */
    fun aboutLine(line: String?, genres: List<String>): String? {
        val parts = buildList {
            line?.takeIf { it.isNotBlank() }?.let { add(it) }
            addAll(genres.map { it.trim() }.filter { it.isNotEmpty() }.distinct().take(3))
        }
        return parts.joinToString(" · ").takeIf { it.isNotBlank() }
    }
}
