package com.nuvio.tv.data.nuvioc

import com.nuvio.tv.domain.model.MetaPreview

// [fork] Nuvio C round 77 RELATED_TOPUP_77: details "More like this" from Trakt topped up from TMDB
// recommendations when Trakt answers with fewer than 8 titles. Trakt's titles stay first, in Trakt's order.

object NuvioCRelatedTopUp77 {
    const val MIN_FROM_TRAKT = 8
    const val MAX_TOTAL = 20

    /** Pure merge (unit-tested): [first] then [extra] without repeats (id, IMDb id, title + year) or the title itself. */
    fun merge(first: List<MetaPreview>, extra: List<MetaPreview>, selfId: String?, selfImdb: String?): List<MetaPreview> {
        val seen = HashSet<String>()
        selfId?.let { seen += idKey(it) }
        selfImdb?.let { seen += idKey(it) }
        val out = ArrayList<MetaPreview>(MAX_TOTAL)
        fun keys(m: MetaPreview): List<String> = listOfNotNull(
            idKey(m.id),
            m.imdbId?.takeIf { it.isNotBlank() }?.let { idKey(it) },
            titleKey(m)
        )
        fun add(m: MetaPreview) {
            if (out.size >= MAX_TOTAL) return
            val k = keys(m)
            if (k.any { it in seen }) return
            seen += k
            out += m
        }
        first.forEach(::add)
        extra.forEach(::add)
        return out
    }

    private fun idKey(id: String): String = "id:" + id.trim().lowercase()

    private fun titleKey(m: MetaPreview): String? {
        val name = m.name.lowercase().replace(Regex("[^a-z0-9]+"), "").takeIf { it.isNotEmpty() } ?: return null
        val year = (m.releaseInfo ?: m.released)?.let { Regex("\\d{4}").find(it)?.value }.orEmpty()
        return "t:$name:$year:${m.apiType}"
    }
}
