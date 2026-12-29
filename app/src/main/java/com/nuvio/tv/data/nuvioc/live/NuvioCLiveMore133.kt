package com.nuvio.tv.data.nuvioc.live

// [fork] Nuvio C round 133 SPORTS_MORE_133: cricket, rugby, tennis, golf and darts, whose scoreboards are laid out differently from the
// team leagues'; and SPORTS_BOARD_133: today's games kept on the TV, so Sports opens with them instead of an empty page.
// Cricket and rugby: ESPN gives a whole sport in one answer. Golf: ESPN's short list (the full one is over a megabyte).
// Darts: ESPN has none; TheSportsDB gives one line a day per tournament, without a time and without scores.

import android.content.Context
import com.nuvio.tv.core.nuvioc.NuvioCRound133Rules
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import java.io.File
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.ZoneOffset

object NuvioCLiveMore133 {
    val LEAGUES = listOf(
        NuvioCLiveSports.League("soccer/eng.w.1", "Women's Super League", "Football"), NuvioCLiveSports.League("soccer/uefa.wchampions", "Women's Champions League", "Football"),
        NuvioCLiveSports.League("cricket/all", "Cricket", "Cricket"), NuvioCLiveSports.League("rugby/all", "Rugby", "Rugby"),
        NuvioCLiveSports.League("tennis/atp", "Men's tennis", "Tennis"), NuvioCLiveSports.League("tennis/wta", "Women's tennis", "Tennis"),
        NuvioCLiveSports.League("golf/pga", "PGA Tour", "Golf"), NuvioCLiveSports.League("darts/pdc", "Darts", "Darts")
    )
    private val OWN = setOf("Cricket", "Rugby", "Tennis", "Golf", "Darts")
    /** Read here instead of with the team leagues. */
    fun has(league: NuvioCLiveSports.League) = league.sport in OWN
    /** No list of teams to choose from in Settings; a side can still be followed from its game. */
    val NO_TEAMS = OWN + setOf("Racing", "Fighting")
    /** Large answers, or ones without a score: these are not asked for every half minute. */
    fun slow(leagueId: String) = leagueId.substringBefore('/').let { it == "cricket" || it == "tennis" || it == "rugby" }
    fun once(leagueId: String) = leagueId.substringBefore('/').let { it == "golf" || it == "darts" }

    fun urls(league: NuvioCLiveSports.League, day: LocalDate, zone: ZoneId): List<String> {
        val sport = league.id.substringBefore('/')
        return when (league.sport) {
            "Darts" -> listOf("https://www.thesportsdb.com/api/v1/json/123/eventsday.php?d=$day&s=Darts")
            "Golf" -> listOf("https://site.web.api.espn.com/apis/v2/scoreboard/header?sport=golf&league=${league.id.substringAfter('/')}&dates=${day.toString().replace("-", "")}")
            else -> NuvioCLiveSports.urls(league.id, day, zone).map { if (league.sport == "Tennis") it else it.replace("/${league.id}/scoreboard?", "/$sport/scorepanel?") }
        }
    }

    private fun JsonObject.o(k: String) = this[k] as? JsonObject
    private fun JsonObject.a(k: String) = (this[k] as? JsonArray).orEmpty().mapNotNull { it as? JsonObject }
    private fun JsonObject.s(k: String) = (this[k] as? JsonPrimitive)?.contentOrNull.orEmpty()
    private fun time(text: String): Long? = runCatching { OffsetDateTime.parse(text).toInstant().toEpochMilli() }.getOrNull()

    fun parse(body: String, league: NuvioCLiveSports.League, day: LocalDate, zone: ZoneId): List<LiveGame> {
        val top = runCatching { Json.parseToJsonElement(body) }.getOrNull() as? JsonObject ?: return emptyList()
        fun <T> safe(list: List<T>, read: (T) -> LiveGame?) = list.mapNotNull { x -> runCatching { read(x) }.getOrNull() }
        return when (league.sport) {
            "Tennis" -> top.a("events").flatMap { e ->
                val want = if (league.id.endsWith("wta")) "womens-singles" else "mens-singles"
                e.a("groupings").filter { it.o("grouping")?.s("slug").orEmpty().let { s -> s.isEmpty() || s == want } }.flatMap { g -> safe(g.a("competitions")) { tennis(it, e, league) } }
            }
            "Golf" -> safe(top.a("sports").flatMap { it.a("leagues") }.flatMap { it.a("events") }) { golf(it, league, day, zone) }
            "Darts" -> safe(top.a("events")) { darts(it, league, day, zone) }
            else -> top.a("scores").flatMap { part ->
                val of = part.a("leagues").firstOrNull()
                val name = of?.s("name").orEmpty().ifEmpty { of?.s("shortName").orEmpty() }.ifEmpty { league.name }
                safe(part.a("events")) { e ->
                    val whole = if (e.a("competitions").isEmpty()) JsonObject(e + ("competitions" to JsonArray(listOf(e)))) else e
                    NuvioCLiveSports.game(whole, league.copy(name = name))?.let { g -> if (league.sport != "Cricket") g else g.copy(home = g.home.runs(), away = g.away?.runs()) }
                }
            }
        }
    }

    private fun LiveTeam.runs() = copy(score = NuvioCRound133Rules.runs(score))

    private fun tennis(c: JsonObject, event: JsonObject, league: NuvioCLiveSports.League): LiveGame? {
        val start = time(c.s("date")) ?: return null
        val type = c.o("status")?.o("type")
        val state = type?.s("state").orEmpty().ifEmpty { "pre" }
        val two = c.a("competitors")
        val names = two.map { it.o("athlete")?.s("displayName").orEmpty() }
        if (two.size != 2 || names.any { it.isBlank() || it == "TBD" }) return null
        val games = two.map { s -> s.a("linescores").map { it.s("value").toDoubleOrNull()?.toInt() ?: 0 } }
        fun side(i: Int): LiveTeam {
            val a = two[i].o("athlete")!!
            val sets = if (state == "pre") "" else NuvioCRound133Rules.sets(games[i], games[1 - i], live = state == "in").toString()
            return LiveTeam(names[i], a.s("shortName").ifEmpty { names[i] }, names[i].substringAfterLast(' ').take(3).uppercase(), "", a.o("flag")?.s("href").orEmpty(), sets)
        }
        val now = games.map { it.lastOrNull() }
        val detail = type?.s("shortDetail").orEmpty()
        return LiveGame("${league.id}:${c.s("id")}", event.s("shortName").ifEmpty { event.s("name") }.ifEmpty { league.name }, league.id, start, side(0), side(1), state,
            if (state == "in" && now.all { it != null }) "$detail, ${now[0]}\u2013${now[1]}" else detail, emptyList(), listOf("tennis"))
    }

    /** A tournament runs for days: one card on each of them. */
    private fun golf(e: JsonObject, league: NuvioCLiveSports.League, day: LocalDate, zone: ZoneId): LiveGame? {
        fun date(k: String) = time(e.s(k))?.let { Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate() }
        val from = date("date") ?: return null
        val to = date("endDate") ?: from
        if (day < from || day > to) return null
        val state = e.s("status").ifEmpty { "pre" }
        val today = LocalDate.now(zone)
        return LiveGame("${league.id}:${e.s("id")}", league.name, league.id, noon(day, zone), LiveTeam(e.s("name"), e.s("shortName").ifEmpty { e.s("name") }, "PGA", "", "", ""), null,
            if (day > today) "pre" else if (day < today) "post" else state, e.s("summary"), e.a("broadcasts").map { it.s("shortName").ifEmpty { it.s("name") } }.filter { it.isNotBlank() }.distinct(), listOf("golf", "pga tour"), allDay = true)
    }

    private fun darts(e: JsonObject, league: NuvioCLiveSports.League, day: LocalDate, zone: ZoneId): LiveGame? {
        if (e.s("strPostponed") == "yes" || e.s("dateEvent") != day.toString()) return null
        val name = e.s("strEvent").replace(Regex("\\s+"), " ").trim().ifEmpty { return null }
        // midnight stands for "not known"
        val known = e.s("strTime").takeIf { it.isNotEmpty() && !it.startsWith("00:00") }?.let { runCatching { LocalDateTime.parse("${day}T${it.take(8)}").toInstant(ZoneOffset.UTC).toEpochMilli() }.getOrNull() }
        val over = e.s("strResult").isNotBlank() || day < LocalDate.now(zone)
        return LiveGame("${league.id}:${e.s("idEvent")}", e.s("strLeague").ifEmpty { league.name }, league.id, known ?: noon(day, zone), LiveTeam(name, name, "PDC", "", e.s("strLeagueBadge"), ""), null,
            if (over) "post" else "pre", "", emptyList(), listOf("darts", "pdc"), allDay = known == null)
    }

    private fun noon(day: LocalDate, zone: ZoneId) = day.atTime(12, 0).atZone(zone).toInstant().toEpochMilli()

    /** Every time of the day a listing could start at, for [NuvioCLiveSports.windows]: a game without a time has the whole day. */
    fun starts(g: LiveGame): List<Long> = if (!g.allDay) listOf(g.start) else (-4..4).map { g.start + it * 3 * 3_600_000L }

    // ---- the saved scoreboard ----

    fun pack(day: LocalDate, at: Long, games: List<LiveGame>): String {
        fun t(x: LiveTeam?) = if (x == null) JsonArray(emptyList()) else JsonArray(listOf(x.name, x.short, x.abbr, x.colour, x.logo, x.score, x.second).map(::JsonPrimitive))
        fun list(x: List<String>) = JsonArray(x.map(::JsonPrimitive))
        return JsonObject(mapOf("day" to JsonPrimitive(day.toString()), "at" to JsonPrimitive(at), "games" to JsonArray(games.map { g ->
            JsonArray(listOf(JsonPrimitive(g.id), JsonPrimitive(g.league), JsonPrimitive(g.leagueId), JsonPrimitive(g.start), t(g.home), t(g.away), JsonPrimitive(g.state), JsonPrimitive(g.clock), list(g.networks), list(g.words), JsonPrimitive(g.allDay)))
        }))).toString()
    }

    /** What may still be shown of it on [day]. */
    fun unpack(text: String, day: LocalDate, now: Long): List<LiveGame> = runCatching {
        val top = Json.parseToJsonElement(text) as JsonObject
        if (top.s("day") != day.toString()) return emptyList()
        val age = now - top.s("at").toLong()
        (top["games"] as JsonArray).mapNotNull { row ->
            val c = row as JsonArray
            fun s(i: Int) = (c[i] as JsonPrimitive).content
            fun l(i: Int) = (c[i] as JsonArray).map { (it as JsonPrimitive).content }
            fun t(i: Int) = l(i).takeIf { it.size == 7 }?.let { LiveTeam(it[0], it[1], it[2], it[3], it[4], it[5], it[6]) }
            LiveGame(s(0), s(1), s(2), s(3).toLong(), t(4)!!, t(5), s(6), s(7), l(8), l(9), s(10).toBoolean()).takeIf { NuvioCRound133Rules.stillShown(it.state, age) }
        }
    }.getOrDefault(emptyList())

    private fun file(context: Context) = File(context.cacheDir, "nuvio_c_board133.json")
    fun save(context: Context, day: LocalDate, games: List<LiveGame>) {
        if (games.isEmpty()) return
        runCatching { val f = file(context); val part = File(f.path + ".part"); part.writeText(pack(day, System.currentTimeMillis(), games)); part.renameTo(f) }
    }
    fun saved(context: Context, day: LocalDate): List<LiveGame> = runCatching { unpack(file(context).readText(), day, System.currentTimeMillis()) }.getOrDefault(emptyList())
}
