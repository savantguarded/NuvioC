package com.nuvio.tv.core.nuvioc

/** [fork] round 122 pure rules (tests in NuvioCRound122Test). */
object NuvioCRound122Rules {
    // ---- tabs of the player's panels ----

    /** How long a tab has to be under the highlight before it opens: passing over it doesn't. */
    const val TAB_WAIT_MS = 150L

    /** The tab [by] steps from [at] among [count]; null at the ends. */
    fun step(count: Int, at: Int, by: Int): Int? = (at + by).takeIf { at in 0 until count && it in 0 until count }

    /** How strongly the top of a list fades, 0..1: not at all at its start, fully once [span] px have gone past. */
    fun topFade(firstIndex: Int, firstOffset: Int, span: Float): Float =
        if (firstIndex > 0) 1f else if (span <= 0f) 0f else (firstOffset / span).coerceIn(0f, 1f)

    // ---- the sidebar's page order ----

    /** The [saved] order over the [standard] one: unknown pages dropped, pages the save doesn't know after their usual neighbour. */
    fun pages(saved: List<String>, standard: List<String>): List<String> {
        val out = saved.filter { it in standard }.distinct().toMutableList()
        standard.forEachIndexed { i, page ->
            if (page in out) return@forEachIndexed
            val before = standard.take(i).lastOrNull { it in out }
            out.add(if (before == null) 0 else out.indexOf(before) + 1, page)
        }
        return out
    }

    /** What is written down; nothing for the usual order, so a later change to it still reaches you. */
    fun encode(order: List<String>, standard: List<String>): String = if (order == standard) "" else order.joinToString(",")
    fun decode(text: String?): List<String> = text.orEmpty().split(',').map { it.trim() }.filter { it.isNotEmpty() }

    // ---- Diagnostics ----

    /** "Controls 48 ms, Sources 62 ms", the slowest first. */
    fun slowest(worst: Map<String, Long>): String? =
        worst.entries.sortedByDescending { it.value }.joinToString(", ") { "${it.key} ${it.value} ms" }.ifEmpty { null }
}
