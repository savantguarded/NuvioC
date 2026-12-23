package com.nuvio.tv.core.nuvioc

/** [fork] Nuvio C round 110: where things stand when they wrap (Where to watch in the Information tiles). Pure, tested. */
object NuvioCRound110Rules {
    /** Line and left edge of each item when they fill lines [max] wide, [gap] apart. An item wider than a line has one to itself. */
    fun wrap(widths: List<Int>, max: Int, gap: Int): List<Pair<Int, Int>> {
        var line = 0
        var x = 0
        return widths.map { w ->
            if (x > 0 && x + w > max) { line++; x = 0 }
            (line to x).also { x += w + gap }
        }
    }

    /** How many of the items fit in [rows] lines; when not all do, room is kept at the end for a note [note] wide. */
    fun fit(widths: List<Int>, max: Int, gap: Int, rows: Int, note: Int): Int {
        if (widths.isEmpty() || wrap(widths, max, gap).last().first < rows) return widths.size
        for (n in widths.size - 1 downTo 1) if (wrap(widths.take(n) + note, max, gap).last().first < rows) return n
        return 0
    }
}
