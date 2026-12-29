package com.nuvio.tv.data.nuvioc.live

// [fork] Nuvio C round 111 LIVE_TV_111: games from ESPN's public scoreboards, and the search for the channel that shows each.
// A channel counts when its guide names both teams around kick-off, or its own name does, or it is the listed broadcaster.

import com.nuvio.tv.core.nuvioc.live.NuvioCLiveRules
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import java.time.Instant
import java.time.LocalDate
import java.time.OffsetDateTime
import java.time.ZoneId

data class LiveTeam(val name: String, val short: String, val abbr: String, val colour: String, val logo: String, val score: String, val second: String = "")

data class LiveGame(
    val id: String, val league: String, val leagueId: String, val start: Long, val home: LiveTeam, val away: LiveTeam?,
    /** "pre", "in" or "post". */
    val state: String, val clock: String, val networks: List<String>, val words: List<String> = emptyList(),
    /** Round 133: no time is known, or it lasts all day; [start] is then noon and is never shown. */
    val allDay: Boolean = false
) {
    val title: String get() = if (away == null) home.name else if (first == home) "${home.short} v ${away.short}" else "${away.short} at ${home.short}"
    /** American sports name the visitors first. */
    val first: LiveTeam get() = if (away != null && leagueId.substringBefore('/') in setOf("basketball", "football", "baseball", "hockey")) away else home
    val second: LiveTeam? get() = if (first == home) away else home
    val live get() = state == "in"
}

object NuvioCLiveSports {
    data class League(val id: String, val name: String, val sport: String)

    val LEAGUES = listOf(
        League("soccer/eng.1", "Premier League", "Football"), League("soccer/uefa.champions", "Champions League", "Football"), League("soccer/uefa.europa", "Europa League", "Football"),
        League("soccer/uefa.europa.conf", "Conference League", "Football"), League("soccer/esp.1", "LaLiga", "Football"), League("soccer/ita.1", "Serie A", "Football"), League("soccer/ger.1", "Bundesliga", "Football"), League("soccer/fra.1", "Ligue 1", "Football"),
        League("soccer/eng.fa", "FA Cup", "Football"), League("soccer/eng.league_cup", "Carabao Cup", "Football"), League("soccer/esp.copa_del_rey", "Copa del Rey", "Football"), League("soccer/eng.2", "Championship", "Football"),
        League("soccer/caf.nations", "Africa Cup of Nations", "Football"), League("soccer/caf.nations_qual", "AFCON qualifying", "Football"), League("soccer/caf.champions", "CAF Champions League", "Football"), League("soccer/caf.confed", "CAF Confederation Cup", "Football"),
        League("soccer/nga.1", "Nigeria Premier League", "Football"), League("soccer/fifa.friendly", "International friendlies", "Football"), League("soccer/fifa.world", "World Cup", "Football"),
        League("soccer/fifa.worldq.caf", "World Cup qualifying, Africa", "Football"), League("soccer/por.1", "Primeira Liga", "Football"), League("soccer/ned.1", "Eredivisie", "Football"),
        League("soccer/ksa.1", "Saudi Pro League", "Football"), League("soccer/usa.1", "MLS", "Football"),
        League("basketball/nba", "NBA", "Basketball"), League("basketball/wnba", "WNBA", "Basketball"), League("football/nfl", "NFL", "American football"),
        League("baseball/mlb", "MLB", "Baseball"), League("hockey/nhl", "NHL", "Ice hockey"), League("racing/f1", "Formula 1", "Racing"), League("mma/ufc", "UFC", "Fighting")
    ) + if (com.nuvio.tv.NuvioCFeatures.SPORTS_MORE_133) NuvioCLiveMore133.LEAGUES else emptyList()
    val DEFAULT = setOf("soccer/eng.1", "soccer/uefa.champions", "soccer/esp.1", "soccer/ita.1", "soccer/caf.nations", "soccer/caf.champions", "soccer/fifa.friendly", "basketball/nba", "racing/f1", "mma/ufc")

    /**
     * The scoreboard's days follow New York; these cover [day] here. Round 117: one address a day, since ESPN stopped
     * answering a range of days (error 400), and from Lagos every day touches two of theirs.
     */
    fun urls(league: String, day: LocalDate, zone: ZoneId): List<String> {
        val ny = ZoneId.of("America/New_York")
        fun d(i: Instant) = i.atZone(ny).toLocalDate().toString().replace("-", "")
        val a = d(day.atStartOfDay(zone).toInstant()); val b = d(day.plusDays(1).atStartOfDay(zone).toInstant().minusSeconds(60))
        return "https://site.api.espn.com/apis/site/v2/sports/$league/scoreboard?limit=300&dates=".let { u -> listOf(a, b).distinct().map { u + it } }
    }

    private fun JsonObject.o(k: String) = this[k] as? JsonObject
    private fun JsonObject.a(k: String) = (this[k] as? JsonArray).orEmpty().mapNotNull { it as? JsonObject }
    private fun JsonObject.s(k: String) = (this[k] as? JsonPrimitive)?.contentOrNull.orEmpty()

    fun parse(body: String, league: League): List<LiveGame> {
        val events = (runCatching { Json.parseToJsonElement(body) }.getOrNull() as? JsonObject)?.a("events").orEmpty()
        return events.mapNotNull { e -> runCatching { game(e, league) }.getOrNull() }
    }

    fun teams(body: String): List<String> = (runCatching { Json.parseToJsonElement(body) }.getOrNull() as? JsonObject)?.a("sports").orEmpty()
        .flatMap { it.a("leagues") }.flatMap { it.a("teams") }.mapNotNull { it.o("team")?.s("displayName")?.ifEmpty { null } }.distinct().sorted()

    internal fun game(e: JsonObject, league: League): LiveGame? {
        val comp = e.a("competitions").lastOrNull() ?: return null
        val start = runCatching { OffsetDateTime.parse(e.s("date")).toInstant().toEpochMilli() }.getOrNull() ?: return null
        val status = (comp.o("status") ?: e.o("status"))?.takeIf { it.isNotEmpty() }
        val type = status?.o("type")
        val single = league.sport == "Racing" || league.sport == "Fighting"
        val sides = if (single) emptyList() else comp.a("competitors").mapNotNull { c ->
            val t = c.o("team") ?: return@mapNotNull null
            (c.s("homeAway") == "home") to LiveTeam(t.s("displayName"), t.s("shortDisplayName").ifEmpty { t.s("displayName") }, t.s("abbreviation"), t.s("color"), t.s("logo"), c.s("score"), t.s("alternateColor"))
        }
        val nets = comp.a("broadcasts").flatMap { b -> (b["names"] as? JsonArray).orEmpty().mapNotNull { n: JsonElement -> (n as? JsonPrimitive)?.contentOrNull } } +
            comp.a("geoBroadcasts").map { it.o("media")?.s("shortName").orEmpty() }
        val home = sides.firstOrNull { it.first }?.second
        val away = sides.firstOrNull { !it.first }?.second
        if (!single && (home == null || away == null)) return null
        return LiveGame(
            "${league.id}:${e.s("id")}", league.name, league.id, start, home ?: LiveTeam(e.s("name"), e.s("shortName").ifEmpty { e.s("name") }, league.name.filter { it.isUpperCase() || it.isDigit() }.take(3), "", "", ""), away,
            type?.s("state").orEmpty().ifEmpty { "pre" }, type?.s("shortDetail").orEmpty().ifEmpty { status?.s("displayClock").orEmpty() }, nets.filter { it.isNotBlank() }.distinct(),
            if (!single) emptyList() else if (league.sport == "Racing") listOf("formula 1", "f1", "grand prix") else listOf("ufc")
        )
    }

    // ---- which channel ----

    /** Names a guide may use for a team, normalised; the plain city is only used when it is long enough to mean something. */
    fun names(t: LiveTeam): Set<String> {
        val full = NuvioCLiveRules.norm(t.name); val short = NuvioCLiveRules.norm(t.short)
        val out = linkedSetOf(full, short)
        val bare = full.split(' ').filter { it !in FILLER }.joinToString(" ")
        out += bare
        ALIAS[full]?.let(out::addAll); ALIAS[short]?.let(out::addAll)
        return out.filter { it.length >= 3 }.toSet()
    }

    private val FILLER = setOf("fc", "cf", "afc", "sc", "ac", "as", "ss", "ssc", "cd", "ud", "rcd", "club", "de", "the")
    private val ALIAS = mapOf(
        "manchester united" to listOf("man utd", "man united", "manchester utd"), "manchester city" to listOf("man city"), "tottenham hotspur" to listOf("tottenham", "spurs"),
        "wolverhampton wanderers" to listOf("wolves"), "newcastle united" to listOf("newcastle"), "west ham united" to listOf("west ham"), "nottingham forest" to listOf("nottm forest", "forest"),
        "brighton and hove albion" to listOf("brighton"), "leeds united" to listOf("leeds"), "paris saint germain" to listOf("psg", "paris sg"), "bayern munich" to listOf("bayern"),
        "borussia dortmund" to listOf("dortmund"), "borussia monchengladbach" to listOf("gladbach", "monchengladbach"), "atletico madrid" to listOf("atletico", "atl madrid"), "internazionale" to listOf("inter", "inter milan"),
        "ac milan" to listOf("milan"), "athletic club" to listOf("athletic bilbao"), "real betis" to listOf("betis"), "bayer leverkusen" to listOf("leverkusen"), "united states" to listOf("usa"),
        "ivory coast" to listOf("cote d ivoire"), "dr congo" to listOf("congo dr", "congo"), "philadelphia 76ers" to listOf("sixers"), "la clippers" to listOf("los angeles clippers")
    )

    data class Hit(val gid: Boolean, val id: String, val score: Int)

    /** A listing that shows a game starts at most this long before or after kick-off. */
    const val BEFORE = 150 * 60_000L
    const val AFTER = 45 * 60_000L

    /** The stretches of time in which such listings start, put together where they touch. */
    fun windows(starts: List<Long>, slack: Long): List<LongRange> {
        val out = ArrayList<LongRange>()
        starts.sorted().forEach { s ->
            val from = s - BEFORE - slack; val to = s + AFTER + slack
            val last = out.lastOrNull()
            if (last != null && from <= last.last) out[out.lastIndex] = last.first..maxOf(last.last, to) else out += from..to
        }
        return out
    }

    /** Offered every guide row and channel name once; keeps the best few channels per game. */
    class Matcher(private val games: List<LiveGame>) {
        private class Side(val game: LiveGame, val home: Boolean, val name: List<String>)
        private val first = HashMap<String, MutableList<Side>>()
        private val hits = HashMap<String, HashMap<String, Hit>>()
        private val nets = HashMap<String, MutableList<LiveGame>>()

        init {
            games.forEach { g ->
                if (g.away == null) g.words.forEach { w -> put(Side(g, true, w.split(' '))) }
                else { names(g.home).forEach { put(Side(g, true, it.split(' '))) }; names(g.away).forEach { put(Side(g, false, it.split(' '))) } }
                g.networks.forEach { n -> NuvioCLiveRules.name(n).let { nets.getOrPut(NuvioCLiveRules.norm(it.base)) { ArrayList() }.add(g) } }
            }
        }

        private fun put(s: Side) { first.getOrPut(s.name.first()) { ArrayList() }.add(s) }

        /** Round 125: a quick look before the slow one: does any word of [text] begin a team's name? Accents: always look. */
        private fun maybe(text: String): Boolean {
            var from = -1
            for (i in 0..text.length) {
                val c = if (i < text.length) text[i] else ' '
                if (c.code >= 128) return true
                if (c.isLetterOrDigit()) { if (from < 0) from = i }
                else { if (from >= 0 && text.substring(from, i).lowercase() in first) return true; from = -1; if (c == '&' && "and" in first || c == '+' && "plus" in first) return true }
            }
            return false
        }

        private val kickOffs = games.flatMap(NuvioCLiveMore133::starts).distinct() // round 133: a game without a time has the whole day
        /** Round 133: tennis; a guide names the tournament far more often than the players. */
        private val loose = games.filter { it.away != null && "tennis" in it.words }

        /** Games whose two sides are both in [text]. */
        private fun both(text: String): Set<LiveGame> {
            if (com.nuvio.tv.NuvioCFeatures.SPORTS_FAST_125 && !maybe(text)) return emptySet()
            val words = NuvioCLiveRules.norm(text).split(' ')
            var home: MutableSet<LiveGame>? = null; var away: MutableSet<LiveGame>? = null
            words.forEachIndexed { i, w ->
                first[w]?.forEach { s ->
                    if (i + s.name.size <= words.size && s.name.indices.all { words[i + it] == s.name[it] }) {
                        if (s.home) (home ?: HashSet<LiveGame>().also { home = it }).add(s.game)
                        if (!s.home || s.game.away == null) (away ?: HashSet<LiveGame>().also { away = it }).add(s.game)
                    }
                }
            }
            val h = home ?: return emptySet(); val a = away ?: return emptySet()
            return h intersect a
        }

        private fun keep(g: LiveGame, hit: Hit) { hits.getOrPut(g.id) { HashMap() }.let { m -> if ((m[hit.id]?.score ?: 0) < hit.score) m[hit.id] = hit } }

        fun guide(gid: String, start: Long, end: Long, title: String, text: String) {
            if (com.nuvio.tv.NuvioCFeatures.SPORTS_FAST_125 && kickOffs.none { start <= it + AFTER && start >= it - BEFORE && end > it + 20 * 60_000L }) return
            fun fits(g: LiveGame) = if (g.allDay) kotlin.math.abs(start - g.start) <= 12 * 3_600_000L && end > start + 20 * 60_000L else start <= g.start + 45 * 60_000L && start >= g.start - 150 * 60_000L && end > g.start + 20 * 60_000L
            val inTitle = both(title).filter(::fits)
            val old = listOf("highlights", "replay", "classic", "review", "repeat").any { it in title.lowercase() }
            if (old) return
            if (loose.isNotEmpty() && title.contains("tennis", ignoreCase = true) && !title.contains("table tennis", ignoreCase = true)) loose.filter { fits(it) && it !in inTitle }.forEach { g -> keep(g, Hit(true, gid, 50)) }
            inTitle.forEach { g -> keep(g, Hit(true, gid, if (g.allDay) (if (title.contains("live", ignoreCase = true)) 90 else 70) else 100 - (kotlin.math.abs(start - g.start) / 600_000L).toInt())) }
            if (inTitle.isEmpty() && text.isNotEmpty()) both(text.take(220)).filter(::fits).forEach { g -> keep(g, Hit(true, gid, 60)) }
        }

        fun channel(key: String, name: String) {
            both(name).filter { it.away != null }.forEach { keep(it, Hit(false, key, 90)) }
            nets[NuvioCLiveRules.norm(name)]?.forEach { keep(it, Hit(false, key, 40)) }
        }

        fun gids() = hits.values.flatMap { m -> m.values.filter { it.gid }.map { it.id } }.distinct()
        fun keys() = hits.values.flatMap { m -> m.values.filter { !it.gid }.map { it.id } }.distinct()
        fun found(id: String): List<Hit> = hits[id]?.values.orEmpty().sortedByDescending { it.score }.take(12)
    }

    /** What to show while a score is hidden. */
    fun safeClock(g: LiveGame) = if (g.live) "Live" else if (g.state == "post") "Finished" else ""

    /** Teams you follow first, then the order given. */
    fun order(games: List<LiveGame>, mine: Set<String>) = games.sortedBy { if (isMine(it, mine)) 0 else 1 }
    fun isMine(g: LiveGame, mine: Set<String>) = g.home.name in mine || g.away?.name in mine
}
