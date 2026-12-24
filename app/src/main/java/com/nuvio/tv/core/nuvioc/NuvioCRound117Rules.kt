package com.nuvio.tv.core.nuvioc

/** [fork] round 117 pure rules (tests in NuvioCRound117Test). */
object NuvioCRound117Rules {
    /** How many items, in order, fit whole on one line; at least one, which may then be cut. */
    fun fits(widths: List<Int>, max: Int, gap: Int): Int {
        var x = 0
        widths.forEachIndexed { i, w ->
            if (x + w > max) return maxOf(i, 1)
            x += w + gap
        }
        return widths.size
    }

    /** Two or three letters for a channel without a logo; brackets and dashes are not letters. */
    fun initials(name: String): String {
        val words = name.split(' ', '-').map { w -> w.filter { it.isLetterOrDigit() } }.filter { it.isNotEmpty() }
        return (if (words.size == 1) words[0].take(6) else words.take(3).joinToString("") { it.take(1) }).uppercase()
    }
}
