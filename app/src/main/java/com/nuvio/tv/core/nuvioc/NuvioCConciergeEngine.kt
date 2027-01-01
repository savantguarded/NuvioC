package com.nuvio.tv.core.nuvioc

import com.nuvio.tv.NuvioCFeatures
import kotlinx.serialization.Serializable
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

// [fork] Nuvio C round 109 CONCIERGE_109: how Concierge chooses. Pure (no Android, no network), so it can be tested.
// The weights come from a test on public film ratings (277 people): general quality leads, then "people who love X love
// this", the people who made it, closeness to what you loved, the cast and the subject, and a small minus for the very
// famous. Your scores are measured against your own average, and low ones count as much as high ones.
object NuvioCConciergeEngine {

    @Serializable
    data class Named(val id: Int, val name: String)

    /** What is known about one title (TMDB facts, the same for every profile). */
    @Serializable
    data class Fact(
        val tmdb: Int,
        val show: Boolean,
        val name: String,
        val imdb: String? = null,
        val year: Int? = null,
        val genres: List<String> = emptyList(),
        val makers: List<Named> = emptyList(),
        val crew: List<Int> = emptyList(),
        val cast: List<Named> = emptyList(),
        val keywords: List<Int> = emptyList(),
        val runtime: Int? = null,
        val episodes: Int? = null,
        val seasons: Int? = null,
        val ended: Boolean = false,
        val vote: Double = 0.0,
        val votes: Int = 0,
        val lang: String? = null,
        val poster: String? = null,
        val backdrop: String? = null,
        val logo: String? = null,
        val overview: String? = null,
        val setId: Int? = null,
        val setName: String? = null,
        /** The day it could first be watched at home (digital release or first episode), ISO; null = not known. */
        val homeAt: String? = null,
        /** Round 110: the rating your meta add-on gives (IMDb); 0 = asked and it has none, null = not asked. */
        val alt: Double? = null,
        /** Round 140: [keywords] in words, in the same order; empty on titles read before it. */
        val subjects: List<String> = emptyList(),
        val at: Long = 0L
    ) {
        val key: String get() = keyOf(show, tmdb)
        val type: String get() = if (show) "series" else "movie"
        val id: String get() = imdb ?: "tmdb:$tmdb"
    }

    fun keyOf(show: Boolean, tmdb: Int): String = (if (show) "tv:" else "movie:") + tmdb

    /** One title you watched or rated. [z] is how much you liked it: 0 = your average, 1 = clearly above, -1 = clearly below. */
    data class Signal(
        val key: String,
        val name: String,
        val show: Boolean,
        val z: Double,
        val score: Int?,
        val at: Long,
        val year: Int? = null,
        val genres: List<String> = emptyList(),
        val makers: List<Named> = emptyList(),
        val crew: List<Int> = emptyList(),
        val cast: List<Named> = emptyList(),
        val keywords: List<Int> = emptyList(),
        val setId: Int? = null
    ) {
        val rated: Boolean get() = score != null
        val loved: Boolean get() = if (score != null) z >= LOVED_Z else z >= FINISHED_Z
    }

    const val LOVED_Z = 0.45
    const val WATCHED_Z = 0.35
    const val FINISHED_Z = 0.5
    const val DROPPED_Z = -0.8
    const val BULK_Z = 0.05

    /** Your score against your own average; the 0.6 keeps a person who gives everything 8 or 9 from swinging wildly. */
    fun zOf(score: Int, all: List<Int>): Double {
        if (all.isEmpty()) return (score - 7) / 1.6
        // few ratings lean on a common average (7 out of 10), so three 9s don't read as three average films
        val n = all.size.toDouble()
        val mean = (all.sum() + 7.0 * PRIOR_RATINGS) / (n + PRIOR_RATINGS)
        val sd = sqrt((all.sumOf { (it - mean) * (it - mean) } + 2.2 * PRIOR_RATINGS) / (n + PRIOR_RATINGS))
        return ((score - mean) / (sd + 0.6)).coerceIn(-2.5, 2.5)
    }

    private const val PRIOR_RATINGS = 6.0
    private const val SIGNALS_MAX = 600

    /**
     * A title without a rating. A show stopped under three episodes with nothing for 60 days was dropped (owner's rule);
     * a show seen to the end counts more than a film watched once; titles marked in bulk count for almost nothing.
     */
    fun unratedZ(show: Boolean, episodesSeen: Int, episodesTotal: Int?, idleDays: Long, bulk: Boolean, droppedAtTracker: Boolean): Double = when {
        droppedAtTracker -> DROPPED_Z
        bulk -> BULK_Z
        !show -> WATCHED_Z
        episodesSeen < 3 && idleDays >= 60 && (episodesTotal == null || episodesSeen < episodesTotal * 0.9) -> DROPPED_Z
        episodesTotal != null && episodesSeen >= episodesTotal * 0.9 -> FINISHED_Z
        episodesSeen >= 20 -> FINISHED_Z
        else -> WATCHED_Z
    }

    /** Times (ms) at which many different titles were marked within one minute: an import, not evenings of watching. */
    fun bulkMinutes(titlesByMinute: Map<Long, Int>): Set<Long> = titlesByMinute.filterValues { it >= 8 }.keys

    // ---- scoring -------------------------------------------------------------------------------------------

    data class Evidence(
        val kind: Kind,
        /** Your title it leans on. */
        val title: String,
        val score: Int?,
        /** The person or the set, when that is the link. */
        val detail: String? = null,
        val poster: String? = null
    )

    enum class Kind { MAKER, AUDIENCE, CAST, SET, CLOSE, /** Round 140: a subject both are about; detail = its name. */ SUBJECT }

    data class Scored(val fact: Fact, val score: Double, val evidence: List<Evidence>)

    /** General quality: the crowd's average, pulled to the middle while few have voted. */
    fun quality(f: Fact): Double = quality(f.vote, f.votes, f.show)
    fun quality(vote: Double, votes: Int, show: Boolean): Double {
        val m = if (show) 150.0 else 300.0
        val c = if (show) 7.0 else 6.2
        return (vote * votes + c * m) / (votes + m)
    }

    /** Quality among little-known titles, which the usual rule would bury (they are only compared with each other). */
    fun gemQuality(f: Fact): Double = (f.vote * f.votes + 6.4 * 60) / (f.votes + 60)

    private val W_HISTORY = doubleArrayOf(1.31, 0.19, 0.07, 0.20, 0.07, 0.02, -0.50)
    private val W_RATED = doubleArrayOf(0.85, 0.60, 0.25, 0.22, 0.25, 0.14, -0.20)

    /**
     * Scores [facts] for one side (films or shows). [related]: candidate key -> (your title's key -> 0..1, how high it
     * stands in that title's "people also liked" list). [rated]: how many titles the profile has rated.
     */
    fun score(facts: List<Fact>, signals: List<Signal>, related: Map<String, Map<String, Double>>, rated: Int): List<Scored> {
        if (facts.isEmpty()) return emptyList()
        val n = facts.size
        // the strongest opinions first; past a few hundred the rest changes nothing but the time it takes
        val sig = if (signals.size <= SIGNALS_MAX) signals else signals.sortedWith(compareByDescending<Signal> { kotlin.math.abs(it.z) }.thenByDescending { it.at }).take(SIGNALS_MAX)
        val byKey = sig.associateBy { it.key }
        val people = Overlap(sig.map { s -> s.makers.map { it.id } + s.crew }, facts.map { f -> f.makers.map { it.id } + f.crew })
        val cast = Overlap(sig.map { s -> s.cast.map { it.id } }, facts.map { f -> f.cast.map { it.id } })
        val words = Overlap(sig.map { it.keywords }, facts.map { it.keywords })
        val genres = Overlap(sig.map { s -> s.genres.map { it.hashCode() } }, facts.map { f -> f.genres.map { it.hashCode() } })
        val z = DoubleArray(sig.size) { sig[it].z }
        val cols = Array(7) { DoubleArray(n) }
        val close = arrayOfNulls<DoubleArray>(n)
        for (i in 0 until n) {
            val f = facts[i]
            val p = people.sims(i)
            val c = cast.sims(i)
            val w = words.sims(i)
            val g = genres.sims(i)
            val near = DoubleArray(sig.size) { j ->
                val era = if (f.year != null && sig[j].year != null && f.year / 10 == sig[j].year!! / 10) 1.0 else 0.0
                0.38 * w[j] + 0.27 * g[j] + 0.22 * p[j] + 0.08 * c[j] + 0.05 * era
            }
            close[i] = near
            cols[0][i] = quality(f)
            cols[1][i] = related[f.key]?.let { m ->
                var sum = 0.0
                var weight = 0.0
                m.forEach { (k, rank) -> byKey[k]?.let { sum += it.z * rank; weight += rank } }
                sum / (weight + 0.6) * (1 + 0.25 * ln(1 + weight))
            } ?: 0.0
            cols[2][i] = nearest(p, z, 15)
            cols[3][i] = nearest(near, z, 10)
            cols[4][i] = nearest(c, z, 15)
            cols[5][i] = nearest(w, z, 15)
            cols[6][i] = ln(f.votes + 10.0)
        }
        val common = HashMap<Int, Int>() // round 140: how often a subject comes up
        if (NuvioCFeatures.CONCIERGE_PICKS_140) { sig.forEach { s -> s.keywords.forEach { common.merge(it, 1, Int::plus) } }; facts.forEach { f -> f.keywords.forEach { common.merge(it, 1, Int::plus) } } }
        val t = ((rated - 5) / 35.0).coerceIn(0.0, 1.0)
        val weights = DoubleArray(7) { W_HISTORY[it] * (1 - t) + W_RATED[it] * t }
        val norm = cols.map { standard(it) }
        return facts.indices.map { i ->
            var s = 0.0
            for (k in 0 until 7) s += weights[k] * norm[k][i]
            Scored(facts[i], s, evidence(facts[i], sig, byKey, related[facts[i].key].orEmpty(), close[i]!!, common))
        }.sortedByDescending { it.score }
    }

    /** Round 124: how much you liked the ten titles closest to each of [facts] (key -> -2.5..2.5); under 0 = it leans to what you didn't like. */
    fun leaning(facts: List<Fact>, signals: List<Signal>): Map<String, Double> {
        if (facts.isEmpty() || signals.isEmpty()) return emptyMap()
        val sig = if (signals.size <= SIGNALS_MAX) signals else signals.sortedByDescending { kotlin.math.abs(it.z) }.take(SIGNALS_MAX)
        val people = Overlap(sig.map { s -> s.makers.map { it.id } + s.crew }, facts.map { f -> f.makers.map { it.id } + f.crew })
        val words = Overlap(sig.map { it.keywords }, facts.map { it.keywords })
        val genres = Overlap(sig.map { s -> s.genres.map { it.hashCode() } }, facts.map { f -> f.genres.map { it.hashCode() } })
        val z = DoubleArray(sig.size) { sig[it].z }
        return facts.indices.associate { i ->
            val p = people.sims(i); val w = words.sims(i); val g = genres.sims(i)
            facts[i].key to nearest(DoubleArray(sig.size) { j -> 0.45 * w[j] + 0.30 * g[j] + 0.25 * p[j] }, z, 10)
        }
    }

    private fun standard(v: DoubleArray): DoubleArray {
        val mean = v.average()
        val sd = sqrt(v.sumOf { (it - mean) * (it - mean) } / v.size)
        return DoubleArray(v.size) { if (sd < 1e-9) 0.0 else ((v[it] - mean) / sd).coerceIn(-3.0, 3.0) }
    }

    /** The liking of the [k] closest titles, weighted by how close they are; far from everything = 0. */
    private fun nearest(sims: DoubleArray, z: DoubleArray, k: Int): Double {
        val top = sims.indices.filter { sims[it] > 0.0 }.sortedByDescending { sims[it] }.take(k)
        if (top.isEmpty()) return 0.0
        var sum = 0.0
        var w = 0.0
        top.forEach { sum += sims[it] * z[it]; w += sims[it] }
        return sum / (w + 0.25)
    }

    /** Cosine likeness of small sets with rare members counting more, worked out through an index instead of pair by pair. */
    private class Overlap(private val mine: List<List<Int>>, private val theirs: List<List<Int>>) {
        private val idf = HashMap<Int, Double>()
        private val where = HashMap<Int, MutableList<Int>>()
        private val norms: DoubleArray

        init {
            val count = HashMap<Int, Int>()
            (mine + theirs).forEach { l -> l.toSet().forEach { count[it] = (count[it] ?: 0) + 1 } }
            val total = (mine.size + theirs.size).toDouble().coerceAtLeast(2.0)
            count.forEach { (k, v) -> idf[k] = ln(total / v).coerceAtLeast(0.05) }
            mine.forEachIndexed { j, l -> l.toSet().forEach { where.getOrPut(it) { ArrayList(2) }.add(j) } }
            norms = DoubleArray(mine.size) { norm(mine[it]) }
        }

        private fun norm(l: List<Int>): Double = sqrt(l.toSet().sumOf { val v = idf[it] ?: 0.0; v * v })

        fun sims(i: Int): DoubleArray {
            val out = DoubleArray(mine.size)
            val l = theirs[i].toSet()
            val nb = norm(theirs[i])
            if (nb <= 0.0) return out
            l.forEach { id -> val v = idf[id] ?: 0.0; where[id]?.forEach { j -> out[j] += v * v } }
            for (j in out.indices) if (out[j] > 0.0) out[j] /= (nb * norms[j])
            return out
        }
    }

    private fun evidence(f: Fact, sig: List<Signal>, byKey: Map<String, Signal>, related: Map<String, Double>, close: DoubleArray, common: Map<Int, Int> = emptyMap()): List<Evidence> {
        val out = ArrayList<Evidence>(3)
        val anyRated = sig.any { it.rated }
        fun good(s: Signal) = if (anyRated) s.rated && s.loved else s.z >= WATCHED_Z
        val used = HashSet<String>()
        fun add(kind: Kind, s: Signal, detail: String? = null) {
            if (out.size < 3 && used.add(s.key)) out += Evidence(kind, s.name, s.score, detail)
        }
        f.setId?.let { set -> sig.filter { it.setId == set && it.z > 0 }.maxByOrNull { it.at }?.let { add(Kind.SET, it, f.setName) } }
        val makers = f.makers.map { it.id }.toSet()
        if (makers.isNotEmpty()) sig.filter { s -> good(s) && s.makers.any { it.id in makers } }.maxWithOrNull(compareBy<Signal>({ it.z }, { it.at }))?.let { s ->
            add(Kind.MAKER, s, s.makers.first { it.id in makers }.name)
        }
        related.entries.mapNotNull { (k, r) -> byKey[k]?.takeIf(::good)?.let { it to r * (1 + it.z) } }.sortedByDescending { it.second }.take(2).let { l ->
            // round 140: a subject in common goes before a second list of fans, so a reason can name both
            if (NuvioCFeatures.CONCIERGE_PICKS_140) { l.take(1).forEach { add(Kind.AUDIENCE, it.first) }; subject(f, sig, common, used, ::good)?.let { (s, name) -> add(Kind.SUBJECT, s, name) } }
            l.forEach { add(Kind.AUDIENCE, it.first) }
        }
        val cast = f.cast.take(3).map { it.id }.toSet()
        if (out.size < 2 && cast.isNotEmpty()) sig.filter { s -> good(s) && s.cast.take(3).any { it.id in cast } }.maxByOrNull { it.z }?.let { s ->
            add(Kind.CAST, s, s.cast.first { it.id in cast }.name)
        }
        if (out.isEmpty()) sig.indices.filter { good(sig[it]) && close[it] >= 0.22 }.maxByOrNull { close[it] * (1 + sig[it].z) }?.let { add(Kind.CLOSE, sig[it]) }
        return out
    }

    /** Round 140: the rarest subject it shares with a title you liked, and that title. */
    private fun subject(f: Fact, sig: List<Signal>, common: Map<Int, Int>, used: Set<String>, good: (Signal) -> Boolean): Pair<Signal, String>? {
        if (f.subjects.size != f.keywords.size) return null
        val most = (sig.size / 12).coerceIn(6, 40)
        return f.keywords.zip(f.subjects).filter { (id, name) -> (common[id] ?: 0) in 2..most && NuvioCConcierge140.sayable(name) }.sortedBy { common[it.first] }.firstNotNullOfOrNull { (id, name) ->
            sig.filter { s -> s.key !in used && id in s.keywords && good(s) }.maxByOrNull { it.z }?.let { it to name }
        }
    }

    // ---- moods (rows on the page since round 110) -------------------------------------------------------------

    enum class Steer { SHORTER, LIGHTER, DARKER, OLDER, NEWER, STRANGER }

    private val LIGHT = setOf("comedy", "family", "animation", "romance", "music", "kids", "adventure")
    private val DARK = setOf("horror", "thriller", "crime", "war", "mystery")
    private val STRANGE_WORDS = setOf(10854, 4379, 1533, 6158, 14544, 310, 9951, 11800, 163053, 2343, 8201, 10123)

    fun tone(f: Fact): Int {
        val g = f.genres.map { it.lowercase() }
        return (g.count { it in LIGHT } - g.count { it in DARK }).coerceIn(-2, 2)
    }

    fun strange(f: Fact): Boolean {
        val g = f.genres.map { it.lowercase() }
        val odd = (if (g.any { it.startsWith("sci") || it == "fantasy" }) 1 else 0) + (if ("mystery" in g || "horror" in g) 1 else 0) +
            (if (f.keywords.any { it in STRANGE_WORDS }) 1 else 0) + (if (f.lang != null && f.lang != "en") 1 else 0)
        return odd >= 2
    }

    fun passes(f: Fact, steer: Set<Steer>, thisYear: Int): Boolean = steer.all { s ->
        when (s) {
            Steer.SHORTER -> if (f.show) (f.episodes ?: 99) <= 10 else (f.runtime ?: 999) in 1..100
            Steer.LIGHTER -> tone(f) >= 1
            Steer.DARKER -> tone(f) <= -1
            Steer.OLDER -> (f.year ?: thisYear) < if (f.show) 2014 else 2000
            Steer.NEWER -> (f.year ?: 0) >= thisYear - 5
            Steer.STRANGER -> strange(f)
        }
    }

    // ---- the five ------------------------------------------------------------------------------------------

    enum class Role { SURE, DEEP, WILD, NEW, SAVED, NEXT }
    enum class Adventure { SAFE, BALANCED, BOLD }

    data class Pick(val key: String, val role: Role)

    data class Pool(
        val scored: List<Scored>,
        /** Saved and never started. */
        val saved: Set<String>,
        /** Your most common genres (lower case). */
        val usual: Set<String>,
        val today: LocalDate,
        val adventure: Adventure = Adventure.BALANCED
    )

    private val P110 get() = NuvioCFeatures.CONCIERGE_PICKS_110

    /** Loved by the few who have seen it. */
    fun isGem(f: Fact): Boolean = if (P110) f.votes in (if (f.show) 60..300 else 150..900) && f.vote >= (if (f.show) 7.5 else 7.0)
        else f.votes in (if (f.show) 25..250 else 60..900) && f.vote >= (if (f.show) 7.4 else 6.9)

    /** A gem that a second rating agrees with. Without a second rating it needs more votes behind the first. */
    fun gemAgreed(f: Fact): Boolean = isGem(f) && (!P110 || (f.alt?.takeIf { it > 0 }?.let { it >= (if (f.show) 7.2 else 6.6) } ?: (f.votes >= (if (f.show) 120 else 300))))

    /** Good enough to be suggested at all. A new title is judged on its own score, as few have voted yet. */
    fun worthy(f: Fact, today: LocalDate): Boolean {
        if (!P110) return true
        val second = f.alt?.takeIf { it > 0 }
        if (second != null && second < (if (f.show) 6.8 else 6.2)) return false
        return when {
            isGem(f) -> gemAgreed(f)
            isNew(f, today) -> f.votes >= (if (f.show) 15 else 40) && f.vote >= (if (f.show) 7.2 else 6.7)
            else -> quality(f) >= (if (f.show) 7.2 else 6.6)
        }
    }

    /** Made for television, not for cinemas or streaming. */
    fun isTvMovie(f: Fact): Boolean = !f.show && f.genres.any { it.equals("TV Movie", true) }

    /** From ten in the evening until the day turns over, films that end before too late come first. */
    fun isLate(hour: Int): Boolean = hour >= 22 || hour < 5

    fun isWild(f: Fact, usual: Set<String>, adventure: Adventure): Boolean =
        usual.isNotEmpty() && f.genres.isNotEmpty() && f.genres.none { it.lowercase() in usual } &&
            quality(f) >= (if (adventure == Adventure.BOLD) 6.9 else 7.3)

    fun isNew(f: Fact, today: LocalDate): Boolean {
        val d = f.homeAt?.let { runCatching { LocalDate.parse(it.take(10)) }.getOrNull() } ?: return false
        return !d.isAfter(today) && !d.isBefore(today.minusDays(90))
    }

    /** Can be watched at home by [today]. No date known = an old enough title. */
    fun isOut(f: Fact, today: LocalDate): Boolean {
        val d = f.homeAt?.let { runCatching { LocalDate.parse(it.take(10)) }.getOrNull() }
        return if (d != null) !d.isAfter(today) else (f.year ?: 0) < today.year - 1
    }

    /**
     * Five picks, one per job. [resting] and [used] titles are left out. Titles alike each other are pushed apart, and no
     * two share a maker or a film series. Fewer than five come back only when there is nothing left to choose from.
     */
    fun five(pool: Pool, resting: Set<String>, used: Set<String>, /** Round 140: one wildcard a day a side. */ wild: Boolean = true): List<Pick> {
        val fits = pool.scored.filter { it.fact.key !in resting && it.fact.key !in used }
        val out = ArrayList<Pair<Scored, Role>>(5)
        fun clash(a: Fact, b: Fact): Boolean = (a.setId != null && a.setId == b.setId) || a.makers.any { m -> b.makers.any { it.id == m.id } }
        fun take(role: Role, by: (Scored) -> Double = { it.score }, ok: (Scored) -> Boolean): Boolean {
            val c = fits.filter { s -> ok(s) && out.none { it.first.fact.key == s.fact.key } }
            val free = c.filter { s -> out.none { clash(it.first.fact, s.fact) } }.ifEmpty { if (role == Role.NEXT) c else emptyList() }
            val best = free.maxByOrNull { s -> by(s) - 1.6 * (out.maxOfOrNull { alike(it.first.fact, s.fact) } ?: 0.0) } ?: return false
            out += best to role
            return true
        }
        val linked = { s: Scored -> s.evidence.isNotEmpty() }
        val someLinked = fits.any(linked)
        val known = { s: Scored -> s.fact.key !in pool.saved && !isGem(s.fact) }
        take(Role.SURE) { known(it) && (!someLinked || linked(it)) } || take(Role.SURE) { true }
        val jobs = when (pool.adventure) {
            Adventure.SAFE -> listOf(Role.NEXT, Role.WILD, Role.NEW, Role.SAVED)
            Adventure.BALANCED -> listOf(Role.DEEP, Role.WILD, Role.NEW, Role.SAVED)
            Adventure.BOLD -> listOf(Role.DEEP, Role.WILD, Role.DEEP, Role.SAVED)
        }
        jobs.forEach { role ->
            val done = when (role) {
                Role.DEEP -> take(role, { gemQuality(it.fact) * 1.4 + 0.35 * it.score + if (linked(it)) 0.4 else 0.0 }) { gemAgreed(it.fact) && it.fact.key !in pool.saved }
                Role.WILD -> take(role, { quality(it.fact) * 1.6 + 0.2 * it.score }) { wild && isWild(it.fact, pool.usual, pool.adventure) && it.fact.key !in pool.saved && (!NuvioCFeatures.CONCIERGE_PICKS_140 || !someLinked || linked(it)) }
                Role.NEW -> take(role) { isNew(it.fact, pool.today) }
                Role.SAVED -> take(role) { it.fact.key in pool.saved }
                else -> false
            }
            if (!done) take(Role.NEXT) { known(it) && (!someLinked || linked(it)) } || take(Role.NEXT) { true }
        }
        return out.map { (s, r) -> Pick(s.fact.key, r) }
    }

    /** 0..1: how alike two titles are by genre and subject. */
    fun alike(a: Fact, b: Fact): Double {
        fun jaccard(x: Set<Any>, y: Set<Any>): Double = if (x.isEmpty() || y.isEmpty()) 0.0 else (x intersect y).size.toDouble() / (x union y).size
        return 0.6 * jaccard(a.genres.toSet(), b.genres.toSet()) + 0.4 * min(1.0, 3 * jaccard(a.keywords.toSet(), b.keywords.toSet()))
    }

    // ---- days ----------------------------------------------------------------------------------------------

    /** The day a set belongs to: it turns over at 05:00, not in the middle of a late film. */
    fun dayOf(nowMs: Long, zone: ZoneId): LocalDate = Instant.ofEpochMilli(nowMs).atZone(zone).minusHours(5).toLocalDate()

    /** A small push that differs from day to day but not within one, so equals take turns. */
    fun dayPush(key: String, day: LocalDate): Double {
        var h = key.hashCode() * 31L + day.toEpochDay() * 1_000_003L
        h = h xor (h ushr 13)
        h *= -49064778989728563L // 0xff51afd7ed558ccd
        h = h xor (h ushr 33)
        return ((h and 0xffff).toDouble() / 65535.0 - 0.5) * 0.7
    }

    // ---- words ---------------------------------------------------------------------------------------------

    private val PLAIN_NAME = Regex("^(profile|user|guest|person|nuvio|me|main|default)?\\s*\\d*$", RegexOption.IGNORE_CASE)

    /** The bar's name: "Handpicked for Charles"; "Handpicked for you" for a profile without a real name, or one too long for a row title. */
    fun barName(profileName: String?): String {
        val n = profileName?.trim().orEmpty()
        return if (n.isEmpty() || n.length > 18 || PLAIN_NAME.matches(n)) "Handpicked for you" else "Handpicked for $n"
    }

    private fun an(score: Int) = if (score == 8) "an 8" else "a $score"

    /** Why this one, short: "From the director of Prisoners, your 9". */
    fun reason(role: Role, f: Fact, e: Evidence?): String {
        if (role == Role.WILD) return if (tone(f) > 0) "Lighter than your usual, and very well loved" else "Not your usual, and very well loved"
        if (e == null) return when (role) {
            Role.NEW -> "New at home"
            Role.SAVED -> "Saved, and still waiting"
            Role.DEEP -> "Few have seen it, and they rate it highly"
            else -> "Rated highly by nearly everyone"
        }
        val y = e.title + (e.score?.let { ", your $it" } ?: "")
        return when (e.kind) {
            Kind.SET -> "Next to ${e.title}, in a set you started"
            Kind.MAKER -> if (f.show) "From a maker of $y" else "From the director of $y"
            Kind.AUDIENCE -> "Loved by people who love $y"
            Kind.CAST -> "${e.detail}, from $y"
            Kind.CLOSE -> "Close to $y"
            Kind.SUBJECT -> "Shares a subject with ${e.title}: ${e.detail}"
        }
    }

    /** One sentence for the Home bar. [seed] picks the wording, the same all day. */
    fun sentence(role: Role, f: Fact, e: Evidence?, seed: Int): String {
        fun <T> pick(vararg o: T): T = o[seed.mod(o.size)]
        val gave = e?.let { if (it.score != null) ", which you gave ${an(it.score)}" else ", which you watched" }.orEmpty()
        val link = e?.let {
            when (it.kind) {
                Kind.MAKER -> if (f.show) "it\u2019s from a maker of ${it.title}$gave" else "it\u2019s from the director of ${it.title}$gave"
                Kind.AUDIENCE -> "people who love ${it.title} tend to love it too"
                Kind.CAST -> "it has ${it.detail}, from ${it.title}"
                Kind.SET -> "it belongs with ${it.title}$gave"
                Kind.CLOSE -> "it\u2019s close to ${it.title}$gave"
                Kind.SUBJECT -> "it shares a subject with ${it.title}: ${it.detail}"
            }
        }
        val cap = link?.replaceFirstChar { it.uppercase() }
        return when (role) {
            Role.SURE -> if (link != null) pick("Start here: $link.", "The safest bet today: $link.", "$cap. Start with this one.")
            else pick("Start here. Nearly everyone rates it highly.", "The safest bet today, and very well loved.")
            Role.DEEP -> if (link != null) pick("Few people have seen this one, but $link.", "A quiet one: $link.", "Easy to miss. $cap.")
            else pick("Few people have seen this one, and they rate it highly.", "Easy to miss, and well worth finding.")
            Role.WILD -> if (tone(f) > 0) pick("Lighter than your usual, and very well loved.", "Something lighter tonight? This one is very well loved.")
            else pick("Not your usual, on purpose. Very well loved.", "A change of pace that nearly everyone rates highly.")
            Role.NEW -> if (link != null) pick("New at home, and $link.", "Just out. $cap.") else pick("New at home in the last few weeks.", "Just out to watch at home.")
            Role.SAVED -> pick("You saved this and never pressed play.", "Still waiting in your Library.", "You wanted to see this one. Tonight could be the night.")
            Role.NEXT -> if (cap != null) "$cap." else pick("Another strong match for tonight.", "Very well loved, and new to you.")
        }
    }

    // ---- how well it knows you -----------------------------------------------------------------------------

    /** Counts per ten picks. [plain] is what a list of the best rated titles would have scored. */
    data class Report(val rated: Int, val tests: Int, val loved: Double, val disliked: Double, val plain: Double, val luck: Double, val order: Double)

    /**
     * Hides a quarter of the profile's rated titles, four times over, and lets the engine choose five of them each time.
     * Null with fewer than 20 rated titles whose facts are known.
     */
    fun report(rated: List<Pair<Signal, Fact>>, others: List<Signal>, related: Map<String, Map<String, Double>>): Report? {
        if (rated.size < 20) return null
        // the same mix every time, and truly mixed (sorting by a hash of the key split odd and even ids apart)
        val order = rated.sortedBy { it.first.key }.shuffled(kotlin.random.Random(109))
        val scores = rated.mapNotNull { it.first.score }
        var loved = 0.0; var bad = 0.0; var plain = 0.0; var luck = 0.0; var auc = 0.0; var aucN = 0
        for (fold in 0 until 4) {
            val hidden = order.filterIndexed { i, _ -> i % 4 == fold }
            val gone = hidden.map { it.first.key }.toSet()
            val kept = order.filter { it.first.key !in gone }.map { it.first }
            val truth = hidden.associate { it.second.key to zOf(it.first.score ?: 7, scores) }
            val rel = related.mapValues { (_, m) -> m.filterKeys { it !in gone } }
            val s = score(hidden.map { it.second }, kept + others, rel, kept.size)
            val k = min(5, max(1, hidden.size / 2))
            fun share(keys: List<String>, ok: (Double) -> Boolean) = keys.count { ok(truth[it] ?: 0.0) }.toDouble() / k
            val top = s.take(k).map { it.fact.key }
            loved += share(top) { it >= LOVED_Z }
            bad += share(top) { it <= -LOVED_Z }
            plain += share(hidden.sortedByDescending { quality(it.second) }.take(k).map { it.second.key }) { it >= LOVED_Z }
            luck += truth.values.count { it >= LOVED_Z }.toDouble() / truth.size
            val rank = s.mapIndexed { i, x -> x.fact.key to -i }.toMap()
            val up = truth.filterValues { it >= LOVED_Z }.keys
            val down = truth.filterValues { it <= -LOVED_Z }.keys
            if (up.isNotEmpty() && down.isNotEmpty()) {
                auc += up.sumOf { a -> down.count { b -> rank.getValue(a) > rank.getValue(b) } }.toDouble() / (up.size * down.size)
                aucN++
            }
        }
        return Report(rated.size, 4, loved / 4 * 10, bad / 4 * 10, plain / 4 * 10, luck / 4 * 10, if (aucN == 0) 0.5 else auc / aucN)
    }
}
