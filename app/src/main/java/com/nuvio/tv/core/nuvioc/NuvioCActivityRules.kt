package com.nuvio.tv.core.nuvioc

// [fork] Nuvio C round 84 ACTIVITY: the pure rules behind the Activity page (what was watched and when). No Android,
// no I/O, so every rule is unit tested (NuvioCActivityTest): merging sources, pairing this TV's play log with the
// history, day groups and totals in the profile's time zone, the week line, filters, what Remove does for a rewatch.

import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.temporal.TemporalAdjusters

/** Where a row came from. TRAKT rows are single plays (they carry Trakt's history id); the others are the latest watch. */
enum class NuvioCActivitySource { TRAKT, TRACKER, NUVIO, UNFINISHED }

/** One play: a finished episode / film, or an unfinished one (Continue Watching). */
data class NuvioCActivityEntry(
    val key: String,
    val contentId: String,
    val isFilm: Boolean,
    val title: String,
    val season: Int? = null,
    val episode: Int? = null,
    val episodeTitle: String? = null,
    /** When it finished (or, for an unfinished play, when it was last watched). */
    val atMs: Long,
    /** When this TV started it (play log); null for plays from other devices or before round 84. */
    val startMs: Long? = null,
    /** 0..1 for an unfinished play, null when finished. */
    val progress: Float? = null,
    val positionMs: Long? = null,
    val durationMs: Long? = null,
    val source: NuvioCActivitySource,
    val traktHistoryId: Long? = null,
    val imdb: String? = null,
    val tmdb: Int? = null,
    val traktId: Int? = null,
    val poster: String? = null,
    val backdrop: String? = null,
    val logo: String? = null,
    /** Episode / film runtime from TMDB once known. */
    val runtimeMin: Int? = null
) {
    val finished: Boolean get() = progress == null
}

/** One play log record from this TV. */
data class NuvioCPlayRecord(val contentId: String, val season: Int?, val episode: Int?, val startMs: Long, val stopMs: Long)

data class NuvioCActivityDay(val date: LocalDate, val entries: List<NuvioCActivityEntry>, val count: Int, val minutes: Int)

data class NuvioCActivityWeek(val episodes: Int, val films: Int, val minutes: Int)

sealed interface NuvioCActivityFilter {
    data object Everything : NuvioCActivityFilter
    data object Episodes : NuvioCActivityFilter
    data object Films : NuvioCActivityFilter
    data object NotFinished : NuvioCActivityFilter
    data class OneShow(val titleKey: String, val name: String) : NuvioCActivityFilter
}

enum class NuvioCActivityRemove { ONLY_THIS_TRAKT_PLAY, EVERYWHERE }

object NuvioCActivityRules {
    /** Round 84b: the next older month is asked for when the last row on screen is this close to the list's end. */
    const val OLDER_AHEAD_84B = 24
    /** Round 84b: rows below the screen whose art is fetched ahead. */
    const val ART_AHEAD_84B = 10
    /** Round 84b: how long the side card waits for a row's clearlogo before it settles on the name (Calendar's 300 ms). */
    const val LOGO_WAIT_MS_84B = 300L

    /** Round 84b day total: films then episodes, each only when there is one ("1 film", "2 episodes"). */
    fun dayKinds(day: NuvioCActivityDay): Pair<Int, Int> {
        val films = day.entries.count { it.isFilm }
        return films to (day.entries.size - films)
    }

    /** Two rows of the same play from two sources are merged when they are this close. */
    const val SAME_PLAY_MS = 2 * 60_000L
    /** A play log record belongs to a history row when it stopped this close to the row's time. */
    const val LOG_PAIR_MS = 30 * 60_000L

    private val tmdbPrefix = Regex("^tmdb:(\\d+)", RegexOption.IGNORE_CASE)
    private val imdbId = Regex("^tt\\d+")

    /** Every id a title is known by (the IMDb id, "tmdb:<id>"), lower case. */
    fun aliases(contentId: String?, imdb: String? = null, tmdb: Int? = null): Set<String> {
        val out = LinkedHashSet<String>()
        val base = contentId?.trim().orEmpty()
        val head = if (base.startsWith("tmdb:", true)) base.split(':').take(2).joinToString(":") else base.substringBefore(':')
        if (head.isNotBlank()) out += head.lowercase()
        imdb?.trim()?.takeIf { imdbId.matches(it) }?.let { out += it.lowercase() }
        tmdb?.let { out += "tmdb:$it" }
        tmdbPrefix.find(head)?.groupValues?.get(1)?.let { out += "tmdb:$it" }
        return out
    }

    fun aliases(e: NuvioCActivityEntry): Set<String> = aliases(e.contentId, e.imdb, e.tmdb)

    /** Same title and the same episode (films: no episode). */
    fun samePlayable(a: NuvioCActivityEntry, b: NuvioCActivityEntry): Boolean =
        a.isFilm == b.isFilm && a.season == b.season && a.episode == b.episode && aliases(a).any { it in aliases(b) }

    /** The key a show (or film) is grouped by: its first alias. */
    fun titleKey(e: NuvioCActivityEntry): String = aliases(e).firstOrNull() ?: e.contentId.lowercase()

    /** A stable key for Hide from Activity, the same on every TV of the profile. */
    fun hideKey(e: NuvioCActivityEntry): String =
        e.traktHistoryId?.let { "t$it" } ?: "${titleKey(e)}|${e.season ?: -1}|${e.episode ?: -1}|${e.atMs / 60_000L}"

    /**
     * Finished plays from one source, duplicates of the same play (±2 min) merged, plus unfinished plays that are not
     * already covered by a finished play at or after them. Newest first.
     */
    fun merge(finished: List<NuvioCActivityEntry>, unfinished: List<NuvioCActivityEntry>): List<NuvioCActivityEntry> {
        val kept = ArrayList<NuvioCActivityEntry>()
        for (e in finished.sortedByDescending { it.atMs }) {
            if (kept.any { samePlayable(it, e) && kotlin.math.abs(it.atMs - e.atMs) <= SAME_PLAY_MS }) continue
            kept += e
        }
        val open = unfinished.filter { u -> kept.none { samePlayable(it, u) && it.atMs >= u.atMs - SAME_PLAY_MS } }
            .distinctBy { "${titleKey(it)}|${it.season}|${it.episode}" }
        return (kept + open).sortedByDescending { it.atMs }
    }

    // ---- round 103 ACTIVITY_FAST_103: same results as merge / pairPlayLog, without the n x n alias regexes --------
    // A Nuvio-Sync-only profile hands the page its whole watched history at once (thousands of episodes); the plain
    // versions compare every row with every kept row and re-run the id regexes each time, which froze the page (ANR).

    private fun playKeys(isFilm: Boolean, season: Int?, episode: Int?, names: Set<String>): List<String> =
        names.map { "$isFilm|${season ?: -1}|${episode ?: -1}|$it" }

    fun mergeFast(finished: List<NuvioCActivityEntry>, unfinished: List<NuvioCActivityEntry>): List<NuvioCActivityEntry> {
        val kept = ArrayList<NuvioCActivityEntry>()
        val times = HashMap<String, MutableList<Long>>()
        val newest = HashMap<String, Long>()
        for (e in finished.sortedByDescending { it.atMs }) {
            val keys = playKeys(e.isFilm, e.season, e.episode, aliases(e))
            if (keys.any { k -> times[k]?.any { kotlin.math.abs(it - e.atMs) <= SAME_PLAY_MS } == true }) continue
            kept += e
            keys.forEach { k ->
                times.getOrPut(k) { ArrayList() } += e.atMs
                if ((newest[k] ?: Long.MIN_VALUE) < e.atMs) newest[k] = e.atMs
            }
        }
        val open = unfinished.filter { u ->
            playKeys(u.isFilm, u.season, u.episode, aliases(u)).none { k -> (newest[k] ?: Long.MIN_VALUE) >= u.atMs - SAME_PLAY_MS }
        }.distinctBy { "${titleKey(it)}|${it.season}|${it.episode}" }
        return (kept + open).sortedByDescending { it.atMs }
    }

    fun pairPlayLogFast(entries: List<NuvioCActivityEntry>, log: List<NuvioCPlayRecord>): List<NuvioCActivityEntry> {
        if (log.isEmpty()) return entries
        val logNames = log.map { aliases(it.contentId) }
        val bySlot = log.indices.groupBy { log[it].season to log[it].episode }
        val used = HashSet<Int>()
        return entries.sortedByDescending { it.atMs }.map { e ->
            val names = aliases(e)
            var best = -1
            var bestGap = Long.MAX_VALUE
            for (i in bySlot[e.season to e.episode].orEmpty()) {
                if (i in used) continue
                val r = log[i]
                if ((e.isFilm) != (r.season == null && r.episode == null)) continue
                if (logNames[i].none { it in names }) continue
                val gap = kotlin.math.abs(r.stopMs - e.atMs)
                if (gap <= LOG_PAIR_MS && r.startMs <= e.atMs && gap < bestGap) { best = i; bestGap = gap }
            }
            if (best < 0) e else { used += best; e.copy(startMs = log[best].startMs) }
        }
    }

    /**
     * Gives rows the start time this TV logged: the record of the same title / episode that stopped closest to the row's
     * time (within 30 min) and started before it. Each record is used once, the newest rows first.
     */
    fun pairPlayLog(entries: List<NuvioCActivityEntry>, log: List<NuvioCPlayRecord>): List<NuvioCActivityEntry> {
        if (log.isEmpty()) return entries
        val used = HashSet<Int>()
        return entries.sortedByDescending { it.atMs }.map { e ->
            val names = aliases(e)
            var best = -1
            var bestGap = Long.MAX_VALUE
            log.forEachIndexed { i, r ->
                if (i in used) return@forEachIndexed
                if (r.season != e.season || r.episode != e.episode) return@forEachIndexed
                if ((e.isFilm) != (r.season == null && r.episode == null)) return@forEachIndexed
                if (aliases(r.contentId).none { it in names }) return@forEachIndexed
                val gap = kotlin.math.abs(r.stopMs - e.atMs)
                if (gap <= LOG_PAIR_MS && r.startMs <= e.atMs && gap < bestGap) { best = i; bestGap = gap }
            }
            if (best < 0) e else { used += best; e.copy(startMs = log[best].startMs) }
        }
    }

    /** Minutes a row counts for in the totals: the runtime, else how long this TV played it, else the unfinished position. */
    fun minutes(e: NuvioCActivityEntry): Int {
        if (!e.finished) return ((e.positionMs ?: 0L) / 60_000L).toInt()
        e.runtimeMin?.let { return it }
        val start = e.startMs ?: return 0
        return ((e.atMs - start).coerceIn(0L, 4 * 60 * 60_000L) / 60_000L).toInt()
    }

    /** Rows grouped by local day, newest day first, rows newest first; each day with its count and minutes. */
    fun days(entries: List<NuvioCActivityEntry>, zone: ZoneId): List<NuvioCActivityDay> =
        entries.groupBy { Instant.ofEpochMilli(it.atMs).atZone(zone).toLocalDate() }
            .toSortedMap(compareByDescending { it })
            .map { (date, list) ->
                val sorted = list.sortedByDescending { it.atMs }
                NuvioCActivityDay(date, sorted, sorted.size, sorted.sumOf { minutes(it) })
            }

    /** This week (Monday on) in the profile's zone: episodes, films and minutes. */
    fun week(entries: List<NuvioCActivityEntry>, nowMs: Long, zone: ZoneId): NuvioCActivityWeek {
        val monday = Instant.ofEpochMilli(nowMs).atZone(zone).toLocalDate().with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        val from = monday.atStartOfDay(zone).toInstant().toEpochMilli()
        val inWeek = entries.filter { it.atMs >= from && it.atMs <= nowMs + 60_000L }
        return NuvioCActivityWeek(
            episodes = inWeek.count { !it.isFilm },
            films = inWeek.count { it.isFilm },
            minutes = inWeek.sumOf { minutes(it) }
        )
    }

    fun filter(entries: List<NuvioCActivityEntry>, f: NuvioCActivityFilter, hidden: Set<String>): List<NuvioCActivityEntry> =
        entries.filter { hideKey(it) !in hidden }.filter { e ->
            when (f) {
                NuvioCActivityFilter.Everything -> true
                NuvioCActivityFilter.Episodes -> !e.isFilm
                NuvioCActivityFilter.Films -> e.isFilm
                NuvioCActivityFilter.NotFinished -> !e.finished
                is NuvioCActivityFilter.OneShow -> titleKey(e) == f.titleKey || f.titleKey in aliases(e)
            }
        }

    /** The shows and films in [entries] for the "One show…" list, most recent first, one each. */
    fun titles(entries: List<NuvioCActivityEntry>): List<Pair<String, String>> =
        entries.sortedByDescending { it.atMs }.distinctBy { titleKey(it) }.map { titleKey(it) to it.title }

    /**
     * Remove from watch history. A Trakt play of an episode / film that has another finished play left removes only
     * that play (the other services only know "watched or not", so they stay watched). Otherwise it goes everywhere.
     */
    fun removePlan(e: NuvioCActivityEntry, all: List<NuvioCActivityEntry>): NuvioCActivityRemove {
        val id = e.traktHistoryId ?: return NuvioCActivityRemove.EVERYWHERE
        val others = all.any { it.finished && it.traktHistoryId != null && it.traktHistoryId != id && samePlayable(it, e) }
        return if (others) NuvioCActivityRemove.ONLY_THIS_TRAKT_PLAY else NuvioCActivityRemove.EVERYWHERE
    }

    /** The month a time falls in, in [zone]. */
    fun month(ms: Long, zone: ZoneId): YearMonth = YearMonth.from(Instant.ofEpochMilli(ms).atZone(zone))

    /** A month's start (inclusive) and end (exclusive) as instants, for Trakt's start_at / end_at. */
    fun monthRange(m: YearMonth, zone: ZoneId): Pair<Instant, Instant> =
        m.atDay(1).atStartOfDay(zone).toInstant() to m.plusMonths(1).atDay(1).atStartOfDay(zone).toInstant()

    /** Months from [newest] back to [oldest], newest first (for the month jump list). */
    fun monthsBetween(newest: YearMonth, oldest: YearMonth): List<YearMonth> {
        if (oldest.isAfter(newest)) return listOf(newest)
        val out = ArrayList<YearMonth>()
        var m = newest
        while (!m.isBefore(oldest)) { out += m; m = m.minusMonths(1) }
        return out
    }

    /** The next episode after [season] / [episode], given the season's episode numbers and whether a later season exists. */
    fun nextEpisode(season: Int, episode: Int, seasonEpisodes: List<Int>, hasLaterSeason: Boolean): Pair<Int, Int>? {
        val next = seasonEpisodes.filter { it > episode }.minOrNull()
        return when {
            next != null -> season to next
            hasLaterSeason -> (season + 1) to 1
            else -> null
        }
    }

    /** "1h 42m", "45m", "2h". */
    fun duration(minutes: Int): String = when {
        minutes <= 0 -> "0m"
        minutes < 60 -> "${minutes}m"
        minutes % 60 == 0 -> "${minutes / 60}h"
        else -> "${minutes / 60}h ${minutes % 60}m"
    }

    /** Play log records kept per profile on the TV. */
    const val LOG_MAX = 2000

    /** A play of the same episode restarted this soon after it stopped (a source switch, a player rebuild) continues it. */
    const val LOG_RESUME_MS = 10 * 60_000L

    /** Adds or closes a play log record: a new start opens one; a stop closes the newest open one of the same play. Pure, for tests. */
    fun logStart(log: List<NuvioCPlayRecord>, contentId: String, season: Int?, episode: Int?, nowMs: Long): List<NuvioCPlayRecord> {
        val last = log.lastOrNull()
        if (last != null && last.contentId == contentId && last.season == season && last.episode == episode && nowMs - last.stopMs in 0..LOG_RESUME_MS) return log
        return (log + NuvioCPlayRecord(contentId, season, episode, nowMs, nowMs)).takeLast(LOG_MAX)
    }

    fun logStop(log: List<NuvioCPlayRecord>, contentId: String, season: Int?, episode: Int?, nowMs: Long): List<NuvioCPlayRecord> {
        val i = log.indexOfLast { it.contentId == contentId && it.season == season && it.episode == episode }
        if (i < 0) return log
        return log.toMutableList().also { it[i] = it[i].copy(stopMs = maxOf(it[i].startMs, nowMs)) }
    }
}
