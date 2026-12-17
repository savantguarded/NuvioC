package com.nuvio.tv.core.nuvioc

/**
 * [fork] round 88 pure rules (tests in NuvioCRound88RulesTest): the Featured carousel C2 layout's context line split.
 */
object NuvioCRound88Rules {

    /** The context line in two parts: [live] (the status, e.g. NEW EPISODE TUESDAY) keeps the accent, [rest] (network / identity) is soft white. */
    data class Eyebrow(val live: String?, val rest: String?)

    /**
     * Same choice as [NuvioCFeaturedTag66e.join] (the second part is dropped when the first already says it), kept as
     * two parts so each can have its own colour. Null when there is nothing to show.
     */
    fun eyebrow(first: String?, second: String?): Eyebrow? {
        val a = first?.takeIf { it.isNotBlank() }
        val b = second?.takeIf { it.isNotBlank() && (a == null || !a.contains(it, ignoreCase = true)) }
        if (a == null && b == null) return null
        return Eyebrow(a, b)
    }
}
