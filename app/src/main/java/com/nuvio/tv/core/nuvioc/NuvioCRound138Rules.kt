package com.nuvio.tv.core.nuvioc

import kotlin.math.abs
import kotlin.math.ceil

/** [fork] Nuvio C round 138: the rules behind auto skip, emoji in subtitles and the kept frame rates. Pure, tested. */
object NuvioCRound138Rules {
    // ---- auto skip ----

    /** Skip this part by itself? [chosen] = the player's own choice for this show (intros, and recaps since round 139), null = as set in Settings. */
    fun skipsItself(intro: Boolean, chosen: Boolean?, inSettings: Boolean): Boolean = if (intro && chosen != null) chosen else inSettings

    /** The jump's target: never a hair before the part's end, or the part would count as playing again. */
    fun landing(endSeconds: Double): Long = ceil(endSeconds * 1000.0).toLong()

    /** A show's IMDb id, or where it can be looked up ([source] "imdb", "tmdb" or "tvdb"). */
    data class ShowId(val source: String, val id: String)

    /** From the episode's id, the show's, and the one in its details; an IMDb id anywhere comes first. */
    fun showId(video: String?, show: String?, details: String?): ShowId? {
        val all = listOfNotNull(video, show, details)
        all.forEach { raw -> raw.split(':').firstOrNull { it.matches(Regex("tt\\d+")) }?.let { return ShowId("imdb", it) } }
        for (source in listOf("tmdb", "tvdb")) all.forEach { raw ->
            val parts = raw.split(':')
            parts.getOrNull(parts.indexOf(source) + 1)?.takeIf { source in parts && it.toIntOrNull() != null }?.let { return ShowId(source, it) }
        }
        return null
    }

    enum class Skip { JUMP, WAIT, GIVE_UP }
    const val JUMP_WAIT_MS = 4_000L
    const val JUMPS = 2

    /** Still inside a part that is to be skipped: jump, wait for the last jump to arrive, or leave it to the button. */
    fun next(jumps: Int, sinceMs: Long): Skip = when {
        jumps == 0 -> Skip.JUMP
        sinceMs < JUMP_WAIT_MS -> Skip.WAIT
        jumps < JUMPS -> Skip.JUMP
        else -> Skip.GIVE_UP
    }

    // ---- emoji ----

    /** Signs below U+1F000 that are drawn as colour pictures without being asked to. */
    private val LOW = intArrayOf(
        0x231A, 0x231B, 0x23E9, 0x23EA, 0x23EB, 0x23EC, 0x23F0, 0x23F3, 0x25FD, 0x25FE, 0x2614, 0x2615, 0x267F, 0x2693, 0x26A1, 0x26AA, 0x26AB,
        0x26BD, 0x26BE, 0x26C4, 0x26C5, 0x26CE, 0x26D4, 0x26EA, 0x26F2, 0x26F3, 0x26F5, 0x26FA, 0x26FD, 0x2705, 0x270A, 0x270B, 0x2728, 0x274C,
        0x274E, 0x2753, 0x2754, 0x2755, 0x2757, 0x2795, 0x2796, 0x2797, 0x27B0, 0x27BF, 0x2B1B, 0x2B1C, 0x2B50, 0x2B55
    ).toSet() + (0x2648..0x2653)

    private fun colour(cp: Int) = cp in 0x1F1E6..0x1FAFF && cp !in 0x1F200..0x1F2FF || cp == 0x1F004 || cp == 0x1F0CF || cp == 0x1F18E || cp in LOW

    /** Where the colour pictures stand in [text], joined signs (families, flags, skin tones) as one. A music note is plain text. */
    fun emoji(text: CharSequence): List<IntRange> {
        var any = false
        for (c in text) if (c.code >= 0x231A && c.code != 0x266A && c.code != 0x266B) { any = true; break }
        if (!any) return emptyList()
        val out = ArrayList<IntRange>()
        var i = 0
        while (i < text.length) {
            val cp = Character.codePointAt(text, i)
            val n = Character.charCount(cp)
            val asked = i + n < text.length && text[i + n] == '\uFE0F'
            if (!colour(cp) && !(asked && cp > 0x7F)) { i += n; continue }
            var end = i + n
            while (end < text.length) {
                val next = Character.codePointAt(text, end)
                if (next == 0xFE0F || next == 0x200D || next == 0x20E3) end += 1
                else if (colour(next) || text[end - 1] == '\u200D') end += Character.charCount(next)
                else break
            }
            out.add(i until end)
            i = end
        }
        return out
    }

    // ---- frame rates ----

    /** A file by name and size ([size] unknown: by where it comes from); null = nothing sure to know it by. */
    fun rateKey(filename: String?, size: Long?, host: String?): String? {
        val name = filename?.trim()?.takeIf { it.length >= 8 } ?: return null
        val by = size?.takeIf { it > 0 }?.toString() ?: host?.takeIf { it.isNotBlank() } ?: return null
        return "$name|$by"
    }

    data class Rate(val raw: Float, val snapped: Float, val width: Int?, val height: Int?, val interlaced: Boolean, val at: Long)

    fun encode(r: Rate): String = listOf(r.raw, r.snapped, r.width ?: 0, r.height ?: 0, if (r.interlaced) 1 else 0, r.at).joinToString("|")
    fun decode(s: String?): Rate? {
        val p = s?.split('|')?.takeIf { it.size == 6 } ?: return null
        val raw = p[0].toFloatOrNull()?.takeIf { it in 10f..120f } ?: return null
        val snapped = p[1].toFloatOrNull()?.takeIf { it in 10f..120f } ?: return null
        return Rate(raw, snapped, p[2].toIntOrNull()?.takeIf { it > 0 }, p[3].toIntOrNull()?.takeIf { it > 0 }, p[4] == "1", p[5].toLongOrNull() ?: 0L)
    }

    /** The ones to forget, oldest first, once more than [max] are kept. */
    fun tooMany(all: Map<String, Long>, max: Int): List<String> = if (all.size <= max) emptyList() else all.entries.sortedBy { it.value }.take(all.size - max * 3 / 4).map { it.key }

    /**
     * Does the head of an MKV itself say [rate]? Its tracks may name the length of one frame (element 23E383, in ns); a rate that
     * was only measured over the two or three frames of a short head is not to be trusted.
     */
    fun declares(head: ByteArray, rate: Float): Boolean {
        if (rate <= 0f) return false
        for (i in 0 until head.size - 4) {
            if (head[i] != 0x23.toByte() || head[i + 1] != 0xE3.toByte() || head[i + 2] != 0x83.toByte()) continue
            val n = (head[i + 3].toInt() and 0xFF) - 0x80
            if (n !in 1..8 || i + 4 + n > head.size) continue
            var ns = 0L
            for (k in 0 until n) ns = (ns shl 8) or (head[i + 4 + k].toLong() and 0xFF)
            if (ns > 0 && abs(1_000_000_000.0 / ns - rate) <= rate * 0.0005) return true
        }
        return false
    }
}
