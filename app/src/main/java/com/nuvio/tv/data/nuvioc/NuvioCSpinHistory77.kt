package com.nuvio.tv.data.nuvioc

import android.content.Context
import com.nuvio.tv.NuvioCFeatures
import com.nuvio.tv.core.nuvioc.NuvioCActiveProfile
import org.json.JSONArray
import org.json.JSONObject

// [fork] Nuvio C round 77 (canvas "Nuvio C: Round 77", Spin history board): your last 20 picks on this profile
// and what happened to each (Played, Opened details, Shuffled past). Kept on this TV only, one small file per
// profile. Round 85: Explore's Recent spins (Roulette's entries carry over as they are); [mood] now holds a short
// label of the filters the spin used ("" = none; Roulette's entries hold a mood name, shown as nothing).

enum class NuvioCSpinOutcome77 { SHUFFLED_PAST, OPENED, PLAYED }

data class NuvioCSpinEntry77(
    val id: String,
    val type: String,
    val name: String,
    val poster: String?,
    val at: Long,
    val mood: String,
    val outcome: NuvioCSpinOutcome77
)

object NuvioCSpinHistory77 {
    const val MAX = 20
    private const val PREFS = "nuvio_c_spin_history_77"

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    private fun key() = "p" + NuvioCActiveProfile.id()

    fun list(context: Context): List<NuvioCSpinEntry77> {
        if (!NuvioCFeatures.EXPLORE) return emptyList()
        return decode(prefs(context).getString(key(), null))
    }

    /** A new landed pick, newest first; the same title again moves to the top. */
    fun add(context: Context, item: NuvioCShuffleItem, label: String) {
        if (!NuvioCFeatures.EXPLORE) return
        val entry = NuvioCSpinEntry77(item.id, item.type, item.name, item.poster, System.currentTimeMillis(), label, NuvioCSpinOutcome77.SHUFFLED_PAST)
        save(context, push(list(context), entry))
    }

    /** What happened to a pick; a stronger outcome is never replaced by a weaker one. */
    fun mark(context: Context, id: String, outcome: NuvioCSpinOutcome77) {
        if (!NuvioCFeatures.EXPLORE) return
        save(context, markIn(list(context), id, outcome))
    }

    fun clear(context: Context) = prefs(context).edit().remove(key()).apply()

    fun ids(context: Context): Set<String> = list(context).map { it.id }.toSet()

    // ---- pure (unit-tested) ----

    fun push(list: List<NuvioCSpinEntry77>, entry: NuvioCSpinEntry77): List<NuvioCSpinEntry77> =
        (listOf(entry) + list.filter { it.id != entry.id }).take(MAX)

    fun markIn(list: List<NuvioCSpinEntry77>, id: String, outcome: NuvioCSpinOutcome77): List<NuvioCSpinEntry77> =
        list.map { if (it.id == id && outcome.ordinal > it.outcome.ordinal) it.copy(outcome = outcome) else it }

    fun encode(list: List<NuvioCSpinEntry77>): String = JSONArray().apply {
        list.forEach { e ->
            put(JSONObject().put("id", e.id).put("type", e.type).put("name", e.name).put("poster", e.poster ?: "")
                .put("at", e.at).put("mood", e.mood).put("out", e.outcome.name))
        }
    }.toString()

    fun decode(raw: String?): List<NuvioCSpinEntry77> = runCatching {
        val a = JSONArray(raw ?: return emptyList())
        (0 until a.length()).mapNotNull { i ->
            val o = a.optJSONObject(i) ?: return@mapNotNull null
            NuvioCSpinEntry77(
                id = o.optString("id").takeIf { it.isNotBlank() } ?: return@mapNotNull null,
                type = o.optString("type", "movie"),
                name = o.optString("name"),
                poster = o.optString("poster").takeIf { it.isNotBlank() },
                at = o.optLong("at"),
                mood = o.optString("mood", ""),
                outcome = runCatching { NuvioCSpinOutcome77.valueOf(o.optString("out")) }.getOrDefault(NuvioCSpinOutcome77.SHUFFLED_PAST)
            )
        }.take(MAX)
    }.getOrDefault(emptyList())

    private fun save(context: Context, list: List<NuvioCSpinEntry77>) {
        prefs(context).edit().putString(key(), encode(list)).apply()
    }
}
