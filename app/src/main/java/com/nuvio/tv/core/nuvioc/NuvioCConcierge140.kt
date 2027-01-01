package com.nuvio.tv.core.nuvioc

import com.nuvio.tv.core.nuvioc.NuvioCConciergeEngine.Evidence
import com.nuvio.tv.core.nuvioc.NuvioCConciergeEngine.Fact
import com.nuvio.tv.core.nuvioc.NuvioCConciergeEngine.Kind
import com.nuvio.tv.core.nuvioc.NuvioCConciergeEngine.Role
import com.nuvio.tv.core.nuvioc.NuvioCConciergeEngine.Signal
import kotlinx.serialization.Serializable
import java.time.LocalDate
import kotlin.math.ln
import kotlin.math.roundToInt

/**
 * [fork] Nuvio C round 140 CONCIERGE_PICKS_140: a little more weight for recent taste, anime as a taste of its own, one memory
 * for everything you have been shown, reasons with two links, and what your best scores have in common. Pure, tested.
 */
object NuvioCConcierge140 {
    private const val DAY_MS = 86_400_000L

    // ---- recent taste ----

    private const val RECENT_DAYS = 180.0
    private const val FADED_DAYS = 365.0
    private const val RECENT_EXTRA = 0.25

    /** What you liked in the last half year counts up to a quarter more, fading out at a year. Nothing ever counts less. */
    fun recent(s: Signal, now: Long): Signal {
        if (!(if (s.rated) s.loved else s.z >= NuvioCConciergeEngine.WATCHED_Z) || s.at <= 0) return s
        val age = ((now - s.at) / DAY_MS).coerceAtLeast(0L).toDouble()
        val share = ((FADED_DAYS - age) / (FADED_DAYS - RECENT_DAYS)).coerceIn(0.0, 1.0)
        return if (share == 0.0) s else s.copy(z = s.z * (1 + RECENT_EXTRA * share))
    }

    fun isRecent(s: Signal, now: Long): Boolean = s.at > 0 && now - s.at <= RECENT_DAYS * DAY_MS

    /** The titles the "because" rows are built on: what you rated highly lately first, then the usual draw from everything you liked. */
    fun seedOrder(liked: List<Signal>, used: Map<String, String>, day: LocalDate, now: Long, who: String): List<Signal> {
        val all = NuvioCConciergeRows119.seedOrder(liked, used, day, now, who)
        val since = day.minusDays(29).toString()
        val late = all.filter { s -> isRecent(s, now) && s.loved && used[s.key]?.let { it >= since && it != day.toString() } != true }
            .sortedByDescending { it.z + NuvioCConciergeEngine.dayPush(who + "late|" + it.key, day) }.take(2)
        return late + all.filter { it !in late }
    }

    // ---- anime ----

    private const val ANIME_MIN = 2

    fun isAnime(genres: List<String>, lang: String?): Boolean = lang == "ja" && genres.any { it.equals("Animation", true) }
    fun isAnime(f: Fact): Boolean = isAnime(f.genres, f.lang)

    /** How much of what you liked is anime, 0..1; 0 = you don't watch it, so none is suggested. */
    fun animeShare(liked: Int, anime: Int): Double = if (anime < ANIME_MIN || liked == 0) 0.0 else anime.toDouble() / liked

    /** How many of [places] may be anime. [dice] (0..1) decides about the part between two whole numbers. */
    fun animeIn(share: Double, places: Int, dice: Double): Int = if (share <= 0.0) 0 else (share * places).let { n -> n.toInt() + if (n - n.toInt() > dice) 1 else 0 }

    /** [list] in its order, with no more than [most] anime. */
    fun <T> thin(list: List<T>, most: Int, fact: (T) -> Fact): List<T> {
        var n = 0
        return list.filter { !isAnime(fact(it)) || n++ < most }
    }

    // ---- one memory for everything shown ----

    /** The last day a title was in front of you, and on how many days it has been. */
    @Serializable
    data class Seen(val day: String, val times: Int = 1)

    private const val REST_DAYS = 30L
    private const val REST_TIMES = 4

    /** Shown once: 30 days off. Passed over again: 60, then 90, then 120. */
    fun rests(s: Seen?, today: LocalDate): Boolean {
        if (s == null || s.day >= today.toString()) return false
        return today.toString() < LocalDate.parse(s.day).plusDays(REST_DAYS * s.times.coerceIn(1, REST_TIMES)).toString()
    }

    fun mark(memory: Map<String, Seen>, keys: Collection<String>, today: LocalDate): Map<String, Seen> {
        val day = today.toString()
        return memory + keys.toSet().mapNotNull { k -> memory[k].let { s -> if (s != null && s.day >= day) null else k to Seen(day, (s?.times ?: 0) + 1) } }
    }

    /** What is past its rest for half a year is forgotten. */
    fun tidy(memory: Map<String, Seen>, today: LocalDate): Map<String, Seen> = today.minusDays(REST_DAYS * REST_TIMES + 180).toString().let { since -> memory.filterValues { it.day > since } }

    // ---- subjects in words ----

    private val VAGUE = setOf(
        "sequel", "prequel", "remake", "reboot", "spin off", "anime", "cartoon", "live action and animation", "aftercreditsstinger", "duringcreditsstinger", "independent film", "short film",
        "intense", "suspenseful", "tense", "dramatic", "hilarious", "amused", "admiring", "adoring", "excited", "exhilarated", "thoughtful", "complex", "serious", "cautionary", "critical", "bold",
        "powerful", "provocative", "inspirational", "playful", "witty", "sentimental", "romantic", "vibrant", "whimsical", "awestruck", "ambiguous", "anxious", "angry", "aggressive", "absurd",
        "sincere", "sympathetic", "urgent", "depressing", "horrified", "frightened", "foreboding", "gloomy", "ominous", "melodramatic", "comforting", "relaxed", "joyful", "lighthearted",
        "compassionate", "hopeful", "arrogant", "assertive", "audacious", "authoritarian", "baffled", "brisk", "callous", "candid", "celebratory", "clinical", "commanding", "condescending",
        "antagonistic", "appreciative", "ardent", "approving", "earnest", "empathetic", "enchant", "euphoric", "familiar", "farcical", "harsh", "informative", "introspective", "ironic", "joyous",
        "loving", "lovestruck", "malicious", "matter of fact", "mean spirited", "mischievous", "mocking", "nostalgic", "patronizing", "pessimistic", "philosophical", "practical", "pretentious", "satirical",
        "sexual", "sex", "nudity", "woman director", "miniseries", "based on novel", "gay theme", "lgbt", "religion", "christian", "islam", "suicide", "rape", "murder", "love", "friendship", "family"
    )

    /** A keyword of TMDB's that says something when it is read out: "heist", "small town". */
    fun sayable(word: String): Boolean {
        val w = word.trim().lowercase()
        return w.length in 4..26 && w !in VAGUE && !w.startsWith("based on") && !w.contains("film") && !w.contains("movie") && !w.contains("credits") && !w.contains("sexual") && w.any { it.isLetter() } && w.none { it in "()/" }
    }

    // ---- why this one ----

    /** Two different links when there are two: "From the director of Heat, your 9. Shares a subject with The Town: heist". */
    fun reason(role: Role, f: Fact, all: List<Evidence>): String {
        val first = all.firstOrNull() ?: return NuvioCConciergeEngine.reason(role, f, null)
        if (role == Role.WILD) return "Not your usual. " + NuvioCConciergeEngine.reason(Role.NEXT, f, first)
        val one = NuvioCConciergeEngine.reason(role, f, first)
        val two = all.drop(1).sortedBy { if (it.kind == Kind.SUBJECT) 0 else 1 }.firstOrNull { it.kind != first.kind && it.title != first.title } ?: return one
        return one + ". " + NuvioCConciergeEngine.reason(Role.NEXT, f, two)
    }

    /** What stands under a top pick: both links, or one in a full sentence. */
    fun under(role: Role, f: Fact, all: List<Evidence>, day: LocalDate): String {
        val two = reason(role, f, all)
        return if (all.size > 1 && ". " in two) two else NuvioCConciergeWords112.sentence(role, f, all.firstOrNull(), day, seed = role.ordinal * 7 + f.tmdb)
    }

    // ---- what your best scores share ----

    data class Pattern(val key: String, val title: String, val note: String, /** TMDB keyword id. */ val word: Int? = null, val genre: String? = null, val decade: Int? = null)

    private const val TOP_Z = 0.8
    private const val TOP_MIN = 8

    /**
     * Subjects and decades that stand out among the titles you scored highest, against the others you scored; clearest first.
     * Each is in three of them or more, and at least nearly twice as common there.
     */
    fun patterns(rated: List<Pair<Signal, Fact>>): List<Pattern> {
        val best = rated.filter { it.first.rated && it.first.z >= TOP_Z }.sortedByDescending { it.first.z }
        if (best.size < TOP_MIN) return emptyList()
        val rest = rated.filter { it.first.rated && it.first.z < TOP_Z }.map { it.second }
        val found = ArrayList<Pair<Double, Pattern>>()
        fun weigh(min: Int, has: (Fact) -> Boolean): Pair<Double, List<String>>? {
            val mine = best.filter { has(it.second) }
            if (mine.size < min) return null
            val here = mine.size.toDouble() / best.size
            val there = (rest.count(has) + 0.5) / (rest.size + 1.0)
            return if (here < 1.8 * there) null else mine.size * ln(here / there) to mine.map { it.second.name }
        }
        val words = HashMap<Int, String>()
        best.forEach { (_, f) -> f.keywords.zip(f.subjects).forEach { (id, name) -> if (sayable(name)) words[id] = name } }
        words.forEach { (id, name) -> weigh(3) { id in it.keywords }?.let { (w, l) -> found += w * 1.4 to Pattern("w$id", "What your best scores share: $name", note(l), word = id) } }
        val years = best.mapNotNull { it.second.year?.let { y -> y / 10 * 10 } }.toSet()
        val genres = best.flatMap { it.second.genres }.toSet() - setOf("Drama", "Animation")
        for (d in years) for (g in genres) weigh(4) { it.year?.let { y -> y / 10 * 10 } == d && g in it.genres }?.let { (w, l) ->
            found += w to Pattern("$d|$g", "What your best scores share: ${g.lowercase()}, ${d}s", note(l), genre = g.lowercase(), decade = d)
        }
        return found.sortedByDescending { it.first }.map { it.second }.take(12)
    }

    private fun note(names: List<String>): String = names.distinct().take(3).let { l -> if (l.size < 2) "" else "As in " + l.dropLast(1).joinToString(", ") + " and " + l.last() }

    /** Among [list], the one not used for longest. [used]: pattern -> its last day; 14 days' rest. */
    fun turn(list: List<Pattern>, used: Map<String, String>, day: LocalDate): List<Pattern> {
        val since = day.minusDays(13).toString()
        return list.filter { p -> (used[PATTERN + p.key] ?: "").let { it < since || it == day.toString() } }
    }

    const val PATTERN = "pattern|"

    // ---- where the lists are read ----

    /** Another page every day, and another one for every profile; [deep] pages in all. */
    fun page(day: LocalDate, profile: Int, deep: Int, step: Int = 0): Int = 1 + (day.toEpochDay() * 3 + profile * 5 + step).mod(deep.toLong()).toInt()

    /** How many cards of a focused row have been in front of you: up to [at] and the ones beside it. */
    fun looked(at: Int, size: Int): Int = (at + 3).coerceAtMost(size)
}
