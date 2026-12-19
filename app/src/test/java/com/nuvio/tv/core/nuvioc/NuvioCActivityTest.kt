package com.nuvio.tv.core.nuvioc

import com.nuvio.tv.core.nuvioc.NuvioCActivityRules as R
import com.nuvio.tv.data.nuvioc.NuvioCActivityPrefs
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.ZonedDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** [fork] Nuvio C round 84: the Activity page's rules. */
class NuvioCActivityTest {
    private val lagos = ZoneId.of("Africa/Lagos")
    private fun at(y: Int, mo: Int, d: Int, h: Int, mi: Int = 0, zone: ZoneId = lagos) =
        ZonedDateTime.of(y, mo, d, h, mi, 0, 0, zone).toInstant().toEpochMilli()

    private fun ep(
        key: String, id: String, s: Int, e: Int, atMs: Long,
        source: NuvioCActivitySource = NuvioCActivitySource.TRAKT, hist: Long? = null, tmdb: Int? = null
    ) = NuvioCActivityEntry(key = key, contentId = id, isFilm = false, title = "Show", season = s, episode = e, atMs = atMs,
        source = source, traktHistoryId = hist, imdb = id.takeIf { it.startsWith("tt") }, tmdb = tmdb)

    private fun film(key: String, id: String, atMs: Long, progress: Float? = null, pos: Long? = null) =
        NuvioCActivityEntry(key = key, contentId = id, isFilm = true, title = "Film", atMs = atMs, progress = progress,
            positionMs = pos, source = if (progress == null) NuvioCActivitySource.TRAKT else NuvioCActivitySource.UNFINISHED)

    @Test fun daysGroupAcrossMidnightInTheProfileZone() {
        // 23:30 and 00:30 Lagos time are two days, even though both are the same UTC day
        val late = ep("a", "tt1", 1, 1, at(2026, 12, 13, 23, 30))
        val early = ep("b", "tt1", 1, 2, at(2026, 12, 14, 0, 30))
        val days = R.days(listOf(late, early), lagos)
        assertEquals(listOf(LocalDate.of(2026, 12, 14), LocalDate.of(2026, 12, 13)), days.map { it.date })
        assertEquals(1, days[0].count)
        // the same two plays in UTC fall on one day
        assertEquals(1, R.days(listOf(late, early), ZoneId.of("Asia/Tokyo")).size)
    }

    @Test fun dayTotalsUseRuntimeThenPlayedTime() {
        val a = ep("a", "tt1", 1, 1, at(2026, 12, 14, 21)).copy(runtimeMin = 45)
        val b = ep("b", "tt1", 1, 2, at(2026, 12, 14, 22)).copy(startMs = at(2026, 12, 14, 21, 10))
        val day = R.days(listOf(a, b), lagos).single()
        assertEquals(2, day.count)
        assertEquals(45 + 50, day.minutes)
        assertEquals(listOf("b", "a"), day.entries.map { it.key }) // newest first
    }

    @Test fun dayKindsSplitFilmsAndEpisodes84b() {
        val a = ep("a", "tt1", 1, 1, at(2026, 12, 14, 20))
        val b = ep("b", "tt1", 1, 2, at(2026, 12, 14, 21))
        val c = film("c", "tt2", at(2026, 12, 14, 22))
        assertEquals(1 to 2, R.dayKinds(R.days(listOf(a, b, c), lagos).single()))
        assertEquals(1 to 0, R.dayKinds(R.days(listOf(c), lagos).single()))
        assertEquals(0 to 1, R.dayKinds(R.days(listOf(a), lagos).single()))
    }

    @Test fun mergeDropsTheSamePlayFromTwoSourcesAndCoveredUnfinished() {
        val t = at(2026, 12, 14, 21)
        val trakt = ep("t1", "tt1", 2, 7, t, hist = 1)
        val dup = ep("w1", "tmdb:99", 2, 7, t + 60_000L, NuvioCActivitySource.TRACKER).copy(imdb = "tt1")
        val rewatch = ep("t2", "tt1", 2, 7, t - 3 * 24 * 3_600_000L, hist = 2)
        val stale = ep("u1", "tt1", 2, 7, t - 600_000L).copy(progress = 0.5f, source = NuvioCActivitySource.UNFINISHED)
        val open = film("u2", "tt9", t + 1_000L, progress = 0.4f, pos = 6_000_000L)
        val out = R.merge(listOf(trakt, dup, rewatch), listOf(stale, open))
        assertEquals(listOf("w1", "u2", "t2"), out.map { it.key }) // the rewatch three days ago stays its own row
    }

    @Test fun playLogPairsTheClosestStopOnceAndOnlyBeforeTheRow() {
        val t = at(2026, 12, 14, 22)
        val rows = listOf(ep("a", "tt1", 1, 1, t), ep("b", "tt1", 1, 1, t - 3 * 3_600_000L))
        val log = listOf(
            NuvioCPlayRecord("tt1", 1, 1, t - 50 * 60_000L, t - 2 * 60_000L),
            NuvioCPlayRecord("tt1", 1, 1, t - 4 * 3_600_000L, t - 3 * 3_600_000L + 60_000L),
            NuvioCPlayRecord("tt2", 1, 1, t - 40 * 60_000L, t) // another show
        )
        val paired = R.pairPlayLog(rows, log).associateBy { it.key }
        assertEquals(t - 50 * 60_000L, paired.getValue("a").startMs)
        assertEquals(t - 4 * 3_600_000L, paired.getValue("b").startMs)
        // a record that stopped an hour away is not this play
        assertNull(R.pairPlayLog(listOf(ep("c", "tt1", 1, 1, t + 3_600_000L * 5)), log).single().startMs)
    }

    // round 103 ACTIVITY_FAST_103: the indexed merge / pairing give exactly the plain results, and stay quick on a
    // Nuvio-Sync-only profile's whole history (the plain versions froze the page there)
    @Test fun fastMergeAndPairingMatchThePlainRules103() {
        val rnd = java.util.Random(103)
        val ids = listOf("tt1", "tt2", "tmdb:7", "tt3:1:2", "TT4", "", "tmdb:8:extra")
        repeat(40) {
            val t0 = 1_800_000_000_000L
            fun row(i: Int, unfinished: Boolean): NuvioCActivityEntry {
                val id = ids[rnd.nextInt(ids.size)]
                val atMs = t0 + rnd.nextInt(200) * 60_000L
                return if (rnd.nextInt(4) == 0) film("f$it-$i-$unfinished", id, atMs, if (unfinished) 0.5f else null)
                else ep("e$it-$i-$unfinished", id, 1 + rnd.nextInt(2), 1 + rnd.nextInt(3), atMs,
                    if (unfinished) NuvioCActivitySource.UNFINISHED else NuvioCActivitySource.NUVIO,
                    tmdb = if (rnd.nextBoolean()) 7 else null)
            }
            val finished = (0 until 60).map { i -> row(i, false) }
            val open = (0 until 15).map { i -> row(i, true) }
            assertEquals(R.merge(finished, open), R.mergeFast(finished, open))
            val log = (0 until 30).map {
                val stop = t0 + rnd.nextInt(200) * 60_000L
                val film = rnd.nextInt(4) == 0
                NuvioCPlayRecord(ids[rnd.nextInt(ids.size)], if (film) null else 1 + rnd.nextInt(2),
                    if (film) null else 1 + rnd.nextInt(3), stop - rnd.nextInt(60) * 60_000L, stop)
            }
            assertEquals(R.pairPlayLog(finished, log), R.pairPlayLogFast(finished, log))
        }
    }

    @Test fun fastMergeHandlesAWholeHistoryQuickly103() {
        val big = (0 until 6_000).map { i -> ep("k$i", "tt${i % 400}", 1 + i % 9, 1 + i % 23, 1_800_000_000_000L - i * 600_000L, NuvioCActivitySource.NUVIO) }
        val log = (0 until 800).map { i -> NuvioCPlayRecord("tt${i % 400}", 1 + i % 9, 1 + i % 23, 1_800_000_000_000L - i * 700_000L, 1_800_000_000_000L - i * 600_000L) }
        val start = System.nanoTime()
        val merged = R.mergeFast(big, emptyList())
        R.pairPlayLogFast(merged, log)
        assertTrue((System.nanoTime() - start) / 1_000_000L < 3_000L)
    }

    @Test fun playLogMatchesTmdbAndImdbIds() {
        val row = ep("a", "tt1", 1, 1, 1_000_000L, tmdb = 42)
        val log = listOf(NuvioCPlayRecord("tmdb:42", 1, 1, 100_000L, 990_000L))
        assertEquals(100_000L, R.pairPlayLog(listOf(row), log).single().startMs)
    }

    @Test fun playLogStartStopAndQuickRestart() {
        var log = R.logStart(emptyList(), "tt1", 1, 1, 1_000L)
        log = R.logStop(log, "tt1", 1, 1, 50_000L)
        assertEquals(listOf(NuvioCPlayRecord("tt1", 1, 1, 1_000L, 50_000L)), log)
        // a source switch two minutes later continues the same play
        log = R.logStart(log, "tt1", 1, 1, 170_000L)
        assertEquals(1, log.size)
        log = R.logStop(log, "tt1", 1, 1, 900_000L)
        assertEquals(900_000L, log.single().stopMs)
        // the next episode is a new record
        log = R.logStart(log, "tt1", 1, 2, 905_000L)
        assertEquals(2, log.size)
        assertEquals(R.LOG_MAX, (1..R.LOG_MAX + 5).fold(emptyList<NuvioCPlayRecord>()) { l, i -> R.logStart(l, "tt$i", null, null, i * 1_000_000L) }.size)
    }

    @Test fun hideVersusRemove() {
        val t = 5_000_000L
        val a = ep("t1", "tt1", 2, 7, t, hist = 11)
        val b = ep("t2", "tt1", 2, 7, t - 999_999L, hist = 12)
        val other = ep("t3", "tt1", 2, 8, t, hist = 13)
        // a rewatch: only this Trakt play goes
        assertEquals(NuvioCActivityRemove.ONLY_THIS_TRAKT_PLAY, R.removePlan(a, listOf(a, b, other)))
        // the last play of that episode: everywhere
        assertEquals(NuvioCActivityRemove.EVERYWHERE, R.removePlan(other, listOf(a, b, other)))
        // non-Trakt rows have one row per episode: everywhere
        assertEquals(NuvioCActivityRemove.EVERYWHERE, R.removePlan(a.copy(traktHistoryId = null), listOf(a, b)))
        // Hide uses a key that is the same on every TV and only drops that row
        assertEquals("t11", R.hideKey(a))
        val shown = R.filter(listOf(a, b, other), NuvioCActivityFilter.Everything, setOf(R.hideKey(a)))
        assertEquals(listOf("t2", "t3"), shown.map { it.key })
        assertEquals("tt1|2|7|${t / 60_000L}", R.hideKey(a.copy(traktHistoryId = null)))
    }

    @Test fun filters() {
        val e1 = ep("a", "tt1", 1, 1, 10L)
        val f1 = film("b", "tt2", 20L)
        val u1 = film("c", "tt3", 30L, progress = 0.3f)
        val all = listOf(e1, f1, u1)
        assertEquals(listOf("a"), R.filter(all, NuvioCActivityFilter.Episodes, emptySet()).map { it.key })
        assertEquals(listOf("b", "c"), R.filter(all, NuvioCActivityFilter.Films, emptySet()).map { it.key })
        assertEquals(listOf("c"), R.filter(all, NuvioCActivityFilter.NotFinished, emptySet()).map { it.key })
        assertEquals(listOf("a"), R.filter(all, NuvioCActivityFilter.OneShow("tt1", "Show"), emptySet()).map { it.key })
        assertEquals(listOf("tt3", "tt2", "tt1"), R.titles(all).map { it.first })
    }

    @Test fun weekStartsMondayInTheZone() {
        val now = at(2026, 12, 16, 20) // Wednesday
        val list = listOf(
            ep("a", "tt1", 1, 1, at(2026, 12, 14, 0, 10)).copy(runtimeMin = 40), // Monday just after midnight
            ep("b", "tt1", 1, 2, at(2026, 12, 13, 23, 50)), // Sunday: last week
            film("c", "tt2", at(2026, 12, 15, 21)).copy(runtimeMin = 110)
        )
        assertEquals(NuvioCActivityWeek(episodes = 1, films = 1, minutes = 150), R.week(list, now, lagos))
    }

    @Test fun monthsAndNextEpisode() {
        val (from, to) = R.monthRange(YearMonth.of(2026, 12), lagos)
        assertEquals("2026-11-30T23:00:00Z", from.toString())
        assertEquals("2026-12-31T23:00:00Z", to.toString())
        assertEquals(listOf(YearMonth.of(2026, 12), YearMonth.of(2026, 11), YearMonth.of(2026, 10)),
            R.monthsBetween(YearMonth.of(2026, 12), YearMonth.of(2026, 10)))
        assertEquals(2 to 8, R.nextEpisode(2, 7, listOf(1, 2, 3, 7, 8, 9), hasLaterSeason = true))
        assertEquals(3 to 1, R.nextEpisode(2, 9, listOf(7, 8, 9), hasLaterSeason = true))
        assertNull(R.nextEpisode(2, 9, listOf(7, 8, 9), hasLaterSeason = false))
        assertEquals("1h 42m", R.duration(102)); assertEquals("45m", R.duration(45)); assertEquals("2h", R.duration(120))
    }

    @Test fun aliasesCoverTheIdSchemes() {
        assertEquals(setOf("tt123"), R.aliases("tt123:2:7"))
        assertEquals(setOf("tmdb:99"), R.aliases("tmdb:99:1:2"))
        assertTrue("tmdb:5" in R.aliases("tt1", "tt1", 5))
    }

    @Test fun hiddenKeysTravelAsOneStableString() {
        val keys = setOf("t2", "tt1|1|1|5", "t1")
        val raw = NuvioCActivityPrefs.encodeHidden(keys)
        assertEquals("t1\nt2\ntt1|1|1|5", raw)
        assertEquals(keys, NuvioCActivityPrefs.decodeHidden(raw))
        assertEquals(emptySet<String>(), NuvioCActivityPrefs.decodeHidden(""))
    }
}
