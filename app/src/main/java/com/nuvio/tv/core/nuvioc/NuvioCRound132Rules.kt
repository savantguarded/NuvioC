package com.nuvio.tv.core.nuvioc

// [fork] Nuvio C round 132: small rules kept apart from the screens so they can be tested.
object NuvioCRound132Rules {
    /** SETTINGS_PANELS_132: [rows] as top and foot; rows no further than [gap] apart stand in one panel. */
    fun panels(rows: List<Pair<Float, Float>>, gap: Float): List<List<Pair<Float, Float>>> {
        val out = ArrayList<MutableList<Pair<Float, Float>>>()
        rows.filter { it.second > it.first }.sortedBy { it.first }.forEach { row ->
            val last = out.lastOrNull()
            if (last != null && row.first - last.last().second <= gap) last += row else out += mutableListOf(row)
        }
        return out
    }

    /** SETTINGS_PLAIN_132: the line under a setting ends without a full stop; dots that mean "more" stay. */
    fun noStop(text: String): String {
        val t = text.trimEnd()
        return if (t.endsWith("。")) t.dropLast(1) else if (t.endsWith('.') && !t.endsWith("..")) t.dropLast(1) else text
    }

    /** RATINGS_SHADE_132: how dark the corner behind the ratings gets, 0 to 1, by how bright the picture is there (0 to 1). */
    fun shade(brightness: Float): Float = ((brightness - 0.12f) / 0.38f).coerceIn(0f, 1f) * 0.78f

    /** How bright the corner under the ratings is, 0 to 1: the right 42% (left in [rtl]) of the lowest 20%. A quarter of it brighter than this counts, so a lamp in the dark doesn't. */
    fun corner(pixels: IntArray, width: Int, height: Int, rtl: Boolean): Float {
        if (width <= 0 || height <= 0) return 0f
        val columns = if (rtl) 0 until (width * 0.42f).toInt() else (width * 0.58f).toInt() until width
        val counts = IntArray(256); var all = 0
        for (y in (height * 0.8f).toInt() until height) for (x in columns) {
            val p = pixels[y * width + x]
            counts[((p shr 16 and 0xFF) * 54 + (p shr 8 and 0xFF) * 183 + (p and 0xFF) * 19) shr 8]++; all++
        }
        var left = all / 4
        for (i in 255 downTo 0) { left -= counts[i]; if (left < 0) return i / 255f }
        return 0f
    }
}
