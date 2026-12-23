package com.nuvio.tv.core.nuvioc

import com.nuvio.tv.core.nuvioc.NuvioCRound70Rules.WatchProvider

/** [fork] Nuvio C round 112: the decisions of the round that need no screen. Pure, tested in NuvioCRound112Test. */
object NuvioCRound112Rules {
    // ---- Details: when a late row may be drawn ----
    private const val REST_MS = 150L
    private const val LONG_REST_MS = 1_000L
    private const val APART_MS = 120L

    /**
     * The page rests (a key held at the very end of it counts as rest after a second), nothing else was drawn just now, and
     * no other waiting row is the one being looked at.
     */
    fun mayDraw(moving: Boolean, stillMs: Long, sinceKeyMs: Long, sinceLastMs: Long, name: String, waiting: List<String>, onScreen: Set<String>): Boolean {
        if (moving || stillMs < REST_MS || sinceLastMs < APART_MS) return false
        if (sinceKeyMs < REST_MS && stillMs < LONG_REST_MS) return false
        return name in onScreen || waiting.none { it in onScreen }
    }

    /** Ms until held-back load number [place] may start: [stepMs] apart from the end of the wait, or from the first scroll when that came sooner. */
    fun startsIn(now: Long, waitUntil: Long, scrolledAt: Long?, place: Int, stepMs: Long): Long =
        (minOf(waitUntil, scrolledAt ?: Long.MAX_VALUE) + place * stepMs - now).coerceAtLeast(0L)

    // ---- Information: each service once ----

    /** A service as shown: its own name, and the other apps that sell it. */
    data class Service(val provider: WatchProvider, val name: String, val inside: List<String>)

    private val RESELLERS = listOf(
        " Amazon Channel" to "Prime Video", " on Amazon" to "Prime Video", " Apple TV Channel" to "Apple TV", " Apple TV channel" to "Apple TV",
        " Roku Premium Channel" to "Roku", " Roku Channel" to "Roku"
    )
    private val PLANS = listOf(" Standard with Ads", " Basic with Ads", " with Ads", " Essential")

    /** The service's own name and, when this entry is a channel inside another app, that app. "The Roku Channel" is itself. */
    fun serviceName(raw: String): Pair<String, String?> {
        var name = raw.trim()
        var inside: String? = null
        for ((tail, app) in RESELLERS) if (name.endsWith(tail, ignoreCase = true) && name.length > tail.length && !name.equals("The Roku Channel", true)) {
            name = name.dropLast(tail.length).trim(); inside = app; break
        }
        for (tail in PLANS) if (name.endsWith(tail, ignoreCase = true) && name.length > tail.length) { name = name.dropLast(tail.length).trim(); break }
        if (name.startsWith("Peacock Premium", ignoreCase = true)) name = "Peacock"
        return name to inside
    }

    private fun key(name: String) = name.lowercase().replace("plus", "+").filter { it.isLetterOrDigit() || it == '+' }

    /** Every service once, in the order given; the entry that is the service itself lends its logo when there is one. */
    fun services(list: List<WatchProvider>): List<Service> {
        class Found(var provider: WatchProvider, var name: String, var own: Boolean, val inside: LinkedHashSet<String>)
        val found = LinkedHashMap<String, Found>()
        for (p in list) {
            val (name, app) = serviceName(p.name)
            val at = found.getOrPut(key(name)) { Found(p, name, app == null, LinkedHashSet()) }
            if (app != null) at.inside += app
            else if (!at.own) { at.provider = p; at.name = name; at.own = true }
        }
        return found.values.map { Service(it.provider, it.name, it.inside.toList()) }
    }

    /** The profile pill's width (dp) for a name [name] dp wide: picture, name, room at the end; never under 150 or over 320. */
    fun pill(name: Float): Float = (79f + name + 28f).coerceIn(150f, 320f)
}
