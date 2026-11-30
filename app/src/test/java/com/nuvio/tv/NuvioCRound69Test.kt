package com.nuvio.tv

import com.nuvio.tv.core.nuvioc.NuvioCRound69Rules
import com.nuvio.tv.core.nuvioc.health.HealthState
import com.nuvio.tv.core.nuvioc.health.HealthVerdict
import com.nuvio.tv.core.nuvioc.health.NuvioCHealth69
import com.nuvio.tv.core.nuvioc.health.NuvioCHealthParsers
import com.nuvio.tv.core.nuvioc.health.ServiceGroup
import com.nuvio.tv.core.nuvioc.health.ServiceHealth
import com.nuvio.tv.core.nuvioc.health.SourceService
import com.nuvio.tv.core.nuvioc.health.SourceState
import com.nuvio.tv.data.nuvioc.NuvioCCommentRules
import com.nuvio.tv.data.nuvioc.NuvioCTasteOnThisDayKind
import com.nuvio.tv.data.nuvioc.tasteOnThisDay
import com.nuvio.tv.domain.model.TraktCommentReview
import com.nuvio.tv.domain.model.WatchedItem
import com.nuvio.tv.ui.components.NuvioCBadge69Spec
import com.nuvio.tv.ui.components.NuvioCSidebarStyle
import com.nuvio.tv.ui.components.NuvioCSidebarStyleChoice
import com.nuvio.tv.ui.screens.calendar.NuvioCCalendar68
import com.nuvio.tv.ui.screens.detail.nuvioCLabels64
import com.nuvio.tv.ui.components.nuvioCReelNearDim
import com.nuvio.tv.ui.components.nuvioCReelTailNeeded
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

/** [fork] Nuvio C round 69. */
class NuvioCRound69Test {

    // ---- 21 sidebar fade ----
    @Test fun fadeStopsClearBy48() {
        val s = NuvioCRound69Rules.FADE_STOPS
        assertEquals(0.94f, s.first().second, 0.001f)
        assertEquals(0.48f, s.last().first, 0.001f)
        assertEquals(0f, s.last().second, 0.001f)
        assertTrue(s.zipWithNext().all { (a, b) -> b.first > a.first && b.second <= a.second })
    }

    @Test fun fadeStagger() {
        assertEquals(200 + 15 * 7, NuvioCRound69Rules.fadeOpenTotalMs(8))
        assertEquals(0f, NuvioCRound69Rules.fadeItemProgress(2, 30f, 0f), 0.001f) // item 2 starts at 30 ms
        assertEquals(1f, NuvioCRound69Rules.fadeItemProgress(2, 230f, 0f), 0.001f)
        assertEquals(0f, NuvioCRound69Rules.fadeItemProgress(0, 500f, 1f), 0.001f) // closed
        assertEquals(40f + 18f, NuvioCRound69Rules.fadeSlotY(1, 1, 40f, 18f), 0.001f) // Settings one gap lower
    }

    @Test fun sidebarChoiceRoundTrip() {
        NuvioCSidebarStyleChoice.entries.forEach { c ->
            val (modern, fade) = NuvioCSidebarStyle.store(c)
            assertEquals(c, NuvioCSidebarStyle.choice(modern, fade))
        }
        assertEquals(NuvioCSidebarStyleChoice.CLASSIC, NuvioCSidebarStyle.choice(false, true))
    }

    // ---- 4 health ----
    @Test fun healthWorkingOrDown() {
        assertEquals(HealthVerdict.WORKING, NuvioCHealth69.binary(HealthVerdict.RATE_LIMITED))
        assertEquals(HealthVerdict.WORKING, NuvioCHealth69.binary(HealthVerdict.WORKING_SOURCE_DISAGREES))
        listOf(HealthVerdict.TROUBLE, HealthVerdict.MAINTENANCE, HealthVerdict.CANT_REACH, HealthVerdict.BLOCKED, HealthVerdict.DOWN)
            .forEach { assertEquals(HealthVerdict.DOWN, NuvioCHealth69.binary(it)) }
        assertEquals(HealthVerdict.OFF, NuvioCHealth69.binary(HealthVerdict.OFF))
        val s = NuvioCHealth69.binary(HealthState(services = listOf(
            ServiceHealth("a", ServiceGroup.WEBSITE, "A", verdict = HealthVerdict.TROUBLE),
            ServiceHealth("b", ServiceGroup.WEBSITE, "B", verdict = HealthVerdict.RATE_LIMITED)
        )))
        assertEquals(1 to 1, NuvioCHealth69.counters(s))
        assertEquals(0, s.problems)
    }

    @Test fun torBoxStatusPage() {
        val body = """{"data":{"id":"1","type":"status_page","attributes":{"company_name":"TorBox","aggregate_state":"operational"}},
            "included":[{"id":"2","type":"status_page_resource","attributes":{"public_name":"API","status":"operational"}},
            {"id":"3","type":"status_page_resource","attributes":{"public_name":"Usenet Downloads","status":"downtime"}},
            {"id":"4","type":"status_page_resource","attributes":{"public_name":"Website","status":"degraded"}}]}"""
        val resources = NuvioCHealthParsers.parseBetterStack(body)!!.services
        assertEquals(SourceState.DOWN, NuvioCHealth69.torBoxState(SourceState.UP, resources))
        assertEquals(SourceState.UP, NuvioCHealth69.torBoxState(SourceState.UP, emptyList()))
        assertNull(NuvioCHealth69.torBoxState(null, emptyList()))
        assertEquals(SourceState.UP, NuvioCHealth69.torBoxState(SourceState.DEGRADED, listOf(SourceService("WebDAV", null, null, SourceState.UP))))
    }

    @Test fun tvMazeProbeIsARealPath() {
        assertEquals("https://api.tvmaze.com/shows/1", NuvioCHealth69.TVMAZE_PROBE)
        assertEquals("https://status.torbox.app/index.json", NuvioCHealth69.TORBOX_STATUS_URL)
    }

    // ---- 1 calendar ----
    @Test fun calendarLines() {
        assertEquals(3, NuvioCCalendar68.synopsisLines69(hasNext = true))
        assertEquals(5, NuvioCCalendar68.synopsisLines69(hasNext = false))
    }

    // ---- 6 reel ----
    @Test fun reelTailFillsToEdge() {
        assertEquals(6, nuvioCReelTailNeeded(half = 5, stripSize = 1)) // pick alone: half + 1 after it
        assertEquals(4, nuvioCReelTailNeeded(half = 5, stripSize = 3)) // pick + 2 already after it
        assertEquals(0, nuvioCReelTailNeeded(half = 2, stripSize = 10))
        assertTrue(nuvioCReelNearDim(0f) < nuvioCReelNearDim(2f))
    }

    // ---- 13 badges ----
    @Test fun badgeRules() {
        assertTrue(NuvioCBadge69Spec.filled("4K"))
        assertFalse(NuvioCBadge69Spec.filled("1080P"))
        assertEquals("dts", NuvioCBadge69Spec.logo("DTS:X"))
        assertNull(NuvioCBadge69Spec.logo("WEB-DL"))
        if (NuvioCFeatures.BADGES_V69) {
            assertTrue("SDR" in nuvioCLabels64(listOf("1080P", "WEB-DL")))
            assertFalse("SDR" in nuvioCLabels64(listOf("4K", "BLURAY", "HDR10")))
        }
    }

    // ---- 12 on this day ----
    private val zone = ZoneId.of("Africa/Lagos")
    private val today = LocalDate.of(2026, 11, 30)
    private fun watched(id: String, date: LocalDate, season: Int? = null) = WatchedItem(
        contentId = id, contentType = if (season != null) "series" else "movie", title = id,
        season = season, episode = if (season != null) 1 else null,
        watchedAt = date.atTime(20, 0).atZone(zone).toInstant().toEpochMilli()
    )

    @Test fun onThisDayFallbacks() {
        assertEquals(NuvioCTasteOnThisDayKind.YEAR_AGO, tasteOnThisDay(listOf(watched("tt0000001", today.minusYears(1))), emptyMap(), today, zone).kind)
        assertEquals(NuvioCTasteOnThisDayKind.WEEK_YEAR_AGO, tasteOnThisDay(listOf(watched("tt0000001", today.minusYears(1).plusDays(2))), emptyMap(), today, zone).kind)
        assertEquals(NuvioCTasteOnThisDayKind.TWO_YEARS_AGO, tasteOnThisDay(listOf(watched("tt0000001", today.minusYears(2))), emptyMap(), today, zone).kind)
        val none = tasteOnThisDay(listOf(watched("tt0000001", today.minusDays(3))), emptyMap(), today, zone)
        assertEquals(NuvioCTasteOnThisDayKind.NOTHING, none.kind)
        assertTrue(none.lines.isEmpty())
    }

    // ---- 16 ticks ----
    @Test fun tickCentresAndThinning() {
        assertEquals(5f, NuvioCRound69Rules.barCentre(0, 10, 100f, 0f), 0.001f)
        assertEquals(95f, NuvioCRound69Rules.barCentre(9, 10, 100f, 0f), 0.001f)
        // 30 bars over 300 px, labels 20 px wide: every 3rd bar (slot 10 px)
        assertEquals((0 until 30 step 3).toList(), NuvioCRound69Rules.visibleTicks(List(30) { 20f }, 30, 300f, 0f, 4f))
        // caller-picked labels that would touch are dropped
        val w = List(10) { if (it == 0 || it == 1 || it == 9) 30f else 0f }
        assertEquals(listOf(0, 9), NuvioCRound69Rules.visibleTicks(w, 10, 100f, 0f, 4f))
    }

    // ---- 22 aspect ----
    @Test fun aspectOffsets() {
        assertEquals(135f, NuvioCRound69Rules.topShift(1080f, 810f), 0.001f)
        assertEquals(0f, NuvioCRound69Rules.topShift(1080f, 1200f), 0.001f)
        assertEquals(0.0, NuvioCRound69Rules.mpvZoom(false), 1e-9)
        assertEquals(1.15, Math.pow(2.0, NuvioCRound69Rules.mpvZoom(true)), 1e-9)
    }

    // ---- 5 focus ----
    @Test fun focusReturnRules() {
        assertTrue(NuvioCRound69Rules.keepTrying(0, 2_999))
        assertFalse(NuvioCRound69Rules.keepTrying(0, 3_000))
        assertTrue(NuvioCRound69Rules.releaseNow(0, 200, landed = true))
        assertFalse(NuvioCRound69Rules.releaseNow(0, 1_000, landed = false))
        assertTrue(NuvioCRound69Rules.releaseNow(0, 1_500, landed = false))
        assertEquals(4, NuvioCRound69Rules.nearestVisible(5, listOf(1, 2, 3, 4)))
        // leading (crew) 2, divider, cast from 3
        assertEquals(NuvioCRound69Rules.CastTarget(1, true, 1), NuvioCRound69Rules.castRestoreTarget(1, -1, 2, 5))
        assertEquals(NuvioCRound69Rules.CastTarget(7, false, 4), NuvioCRound69Rules.castRestoreTarget(-1, 4, 2, 5))
        assertEquals(NuvioCRound69Rules.CastTarget(3, false, 0), NuvioCRound69Rules.castRestoreTarget(-1, -1, 2, 5)) // gone: first cast card
        assertEquals(NuvioCRound69Rules.CastTarget(0, false, 0), NuvioCRound69Rules.castRestoreTarget(-1, -1, 0, 5))
        assertNull(NuvioCRound69Rules.castRestoreTarget(-1, -1, 0, 0))
    }

    // ---- 10, 8, 11 ----
    @Test fun shuffleRoundTrip() {
        val shows = mapOf("tt1" to (true to false), "tmdb:2" to (false to true), "tt3" to (false to false))
        val enc = NuvioCRound69Rules.encodeShuffle(shows)
        assertEquals(mapOf("tt1" to (true to false), "tmdb:2" to (false to true)), NuvioCRound69Rules.decodeShuffle(enc))
        assertEquals("", NuvioCRound69Rules.encodeShuffle(emptyMap()))
    }

    @Test fun emptyFacts() {
        assertTrue(NuvioCRound69Rules.factsEmpty(null, 0, 0))
        assertFalse(NuvioCRound69Rules.factsEmpty("PG-13", 0, 0))
        assertFalse(NuvioCRound69Rules.factsEmpty(" ", 1, 0))
    }

    @Test fun subSyncTimings() {
        assertEquals(1_500L, NuvioCRound69Rules.syncingQuietMs(false))
        assertEquals(5_000L, NuvioCRound69Rules.syncingQuietMs(true))
        assertTrue(NuvioCRound69Rules.announceResult(alreadyAnnounced = false, syncingWasShown = false))
        assertFalse(NuvioCRound69Rules.announceResult(alreadyAnnounced = true, syncingWasShown = false))
        assertEquals(2_500L, NuvioCRound69Rules.resultMs(NuvioCRound69Rules.SubSyncPhase.SYNCED))
        assertEquals(3_000L, NuvioCRound69Rules.resultMs(NuvioCRound69Rules.SubSyncPhase.FAILED))
    }

    // ---- 18 comments ----
    private fun r(id: Long, src: String, at: String) = TraktCommentReview(id, "a", comment = "c", createdAt = at, source = src)

    @Test fun commentsMergeAndTabs() {
        val t = listOf(r(1, "trakt", "2024"), r(2, "trakt", "2026"))
        val i = listOf(r(3, "imdb", "2025"))
        assertEquals(listOf(1L, 3L, 2L), NuvioCCommentRules.mergeAll(listOf(t, i), newest = false).map { it.id })
        assertEquals(listOf(2L, 3L, 1L), NuvioCCommentRules.mergeAll(listOf(t, i), newest = true).map { it.id })
        assertEquals(emptyList<String>(), NuvioCCommentRules.tabs(mapOf("imdb" to 12)))
        assertEquals(listOf("all", "trakt", "imdb"), NuvioCCommentRules.tabs(mapOf("trakt" to 3, "imdb" to 12, "tmdb" to 0)))
        assertTrue(NuvioCCommentRules.shouldLoadMore(95, 100, true))
        assertFalse(NuvioCCommentRules.shouldLoadMore(10, 100, true))
        assertTrue(NuvioCCommentRules.idOf("imdb", "rw1") != NuvioCCommentRules.idOf("tmdb", "rw1"))
    }

    @Test fun commentsParse() {
        val imdb = """{"data":{"title":{"reviews":{"total":240,"pageInfo":{"endCursor":"abc","hasNextPage":true},"edges":[
            {"node":{"id":"rw1","spoiler":true,"authorRating":8,"submissionDate":"2024-01-02","author":{"nickName":"bob"},
            "summary":{"originalText":"Great"},"text":{"originalText":{"plainText":"Long text"}},"helpfulness":{"upVotes":42}}}]}}}}"""
        val p = NuvioCCommentRules.parseImdb(imdb)!!
        assertEquals(240, p.total)
        assertEquals("abc", p.next)
        assertEquals(42, p.items.single().likes)
        assertEquals("Great", p.items.single().title)
        assertTrue(p.items.single().hasSpoilerContent)
        val tmdb = """{"page":1,"total_pages":2,"total_results":23,"results":[{"id":"x","author":"A","author_details":{"username":"a","rating":7.0},
            "content":"Good [spoiler]twist[/spoiler]","created_at":"2023-05-01T00:00:00Z"}]}"""
        val q = NuvioCCommentRules.parseTmdb(tmdb)!!
        assertEquals(23, q.total)
        assertEquals("2", q.next)
        assertTrue(q.items.single().containsInlineSpoilers)
        assertEquals(7, q.items.single().rating)
    }
}
