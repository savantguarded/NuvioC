package com.nuvio.tv.core.nuvioc

/** [fork] Round 81 pure rules (unit-tested in NuvioCRound81Test). */
object NuvioCRound81Rules {

    /**
     * The synopsis's first sentence, for the Featured carousel when a title has no tagline. A sentence ends at
     * ". ", "! " or "? " followed by a capital, digit or quote, and must be at least [minChars] long (so "Dr. No"
     * or "U.S. Marshal" don't end it). No such end: the whole text (the caller clamps it to 2 lines).
     */
    fun firstSentence(text: String?, minChars: Int = 24): String? {
        val t = text?.trim()?.replace(Regex("\\s+"), " ")?.takeIf { it.isNotEmpty() } ?: return null
        var i = 0
        while (i < t.length - 2) {
            val c = t[i]
            if ((c == '.' || c == '!' || c == '?') && t[i + 1] == ' ') {
                val next = t[i + 2]
                if (i + 1 >= minChars && (next.isUpperCase() || next.isDigit() || next == '"' || next == '“' || next == '\'')) {
                    return t.substring(0, i + 1)
                }
            }
            i++
        }
        return t
    }

    /** Parental guide bar colour key: the worst severity among the rows (3 severe, 2 moderate, 1 mild, 0 unknown). */
    fun worstSeverity(severities: List<String>): Int = severities.maxOfOrNull { level(it) } ?: 0

    fun level(severity: String): Int {
        val s = severity.trim().lowercase()
        return when {
            s.startsWith("severe") || s.startsWith("high") -> 3
            s.startsWith("moderate") || s.startsWith("medium") -> 2
            s.startsWith("mild") || s.startsWith("low") -> 1
            else -> 0
        }
    }

    /**
     * Stats panel value tidy (HUD_FIT_81): the live stats join their parts with runs of spaces
     * ("9%   avg 16%", "85 / 384 MB   native 73 / 232 MB"). An "avg" part goes in brackets after the value,
     * any other run of spaces becomes " · ".
     */
    fun tidyHudValue(value: String): String =
        value.trim()
            .replace(Regex("\\s{2,}avg\\s+(\\S+)"), " (avg $1)")
            .replace(Regex("\\s{2,}"), " \u00B7 ")
}
