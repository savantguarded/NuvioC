package com.nuvio.tv.core.nuvioc

import com.nuvio.tv.core.nuvioc.NuvioCRound70Rules.WatchProvider

/** [fork] Nuvio C round 112: the decisions of the round that need no screen. Pure, tested in NuvioCRound112Test. */
object NuvioCRound112Rules {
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
}
