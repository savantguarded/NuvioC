package com.nuvio.tv

import com.nuvio.tv.core.nuvioc.NuvioCRound70Rules as R
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** [fork] Nuvio C round 70: the pure rules behind the round's tweaks. */
class NuvioCRound70Test {

    // ---- Reviews ----
    @Test fun ratingBands() {
        assertEquals(R.RatingBand.GREEN, R.ratingBand(10))
        assertEquals(R.RatingBand.GREEN, R.ratingBand(8))
        assertEquals(R.RatingBand.AMBER, R.ratingBand(7))
        assertEquals(R.RatingBand.AMBER, R.ratingBand(6))
        assertEquals(R.RatingBand.ORANGE, R.ratingBand(5))
        assertEquals(R.RatingBand.ORANGE, R.ratingBand(4))
        assertEquals(R.RatingBand.RED, R.ratingBand(3))
        assertEquals(R.RatingBand.RED, R.ratingBand(1))
    }

    @Test fun tabsInFixedOrderAndOnlyWithTwoSources() {
        assertEquals(listOf(R.TRAKT, R.IMDB, R.TMDB), R.reviewTabs(listOf(R.TMDB, R.TRAKT, R.IMDB)))
        assertEquals(listOf(R.IMDB, R.TMDB), R.reviewTabs(setOf(R.TMDB, R.IMDB)))
        assertTrue(R.reviewTabs(setOf(R.IMDB)).isEmpty())
        assertTrue(R.reviewTabs(emptySet()).isEmpty())
    }

    private data class Rv(val id: String, val likes: Int, val date: String?)

    @Test fun mostLikedSortsByTheShownNumberStably() {
        val items = listOf(Rv("a", 3, "2024-01-01"), Rv("b", 40, "2023-01-01"), Rv("c", 3, "2025-01-01"))
        val sorted = R.sortReviews(R.TRAKT, items, newest = false, likes = { it.likes }, date = { it.date })
        assertEquals(listOf("b", "a", "c"), sorted.map { it.id })
    }

    @Test fun newestAndTmdbSortByDate() {
        val items = listOf(Rv("a", 3, "2024-01-01"), Rv("b", 40, "2023-01-01T10:00:00Z"), Rv("c", 1, "2025-06-01"), Rv("d", 9, null))
        assertEquals(listOf("c", "a", "b", "d"), R.sortReviews(R.IMDB, items, newest = true, likes = { it.likes }, date = { it.date }).map { it.id })
        assertEquals(listOf("c", "a", "b", "d"), R.sortReviews(R.TMDB, items, newest = false, likes = { it.likes }, date = { it.date }).map { it.id })
    }

    @Test fun imdbSortPagesByDateForNewest() {
        assertTrue(R.imdbSort(true).contains("SUBMISSION_DATE"))
        assertTrue(R.imdbSort(false).contains("TOTAL_VOTES"))
    }

    @Test fun reviewDatesFromEverySource() {
        val d = LocalDate.of(2025, 3, 12)
        assertEquals(d, R.parseReviewDate("2025-03-12"))
        assertEquals(d, R.parseReviewDate("2025-03-12T08:30:00Z"))
        assertEquals(d, R.parseReviewDate("2025-03-12T08:30:00.123Z"))
        assertEquals(d, R.parseReviewDate("2025-03-12T08:30:00+00:00"))
        assertEquals(d, R.parseReviewDate("2025-03-12 08:30:00"))
        assertNotNull(R.parseReviewDate("1741768200"))
        assertNotNull(R.parseReviewDate("1741768200000"))
        assertNull(R.parseReviewDate("yesterday"))
        assertNull(R.parseReviewDate(null))
        assertEquals("12 Mar 2025", R.formatReviewDate("2025-03-12", java.util.Locale.UK))
    }

    @Test fun likesLabel() {
        assertEquals("1 like", R.likesLabel(1))
        assertEquals("1,204 likes", R.likesLabel(1204))
    }

    // ---- Panels ----
    @Test fun focusGrowFitsInsideThePadding() {
        for (w in listOf(120f, 220f, 280f, 400f)) assertTrue("w=$w", R.growFits(w))
        assertEquals(220f, R.panelWidth(100f, 220f, 280f), 0f)
        assertEquals(280f, R.panelWidth(500f, 220f, 280f), 0f)
        assertEquals(250f, R.panelWidth(250f, 220f, 280f), 0f)
    }

    @Test fun listShowsThreeAndAHalfRows() {
        assertEquals(1f, R.visibleRows(1), 0f)
        assertEquals(3f, R.visibleRows(3), 0f)
        assertEquals(3.5f, R.visibleRows(8), 0f)
        val cap = R.listCap(row = 48f, gap = 4f, pad = 8f)
        assertTrue(cap > 48f * 3 + 4f * 3 && cap < 48f * 4 + 4f * 4 + 16f)
    }

    @Test fun scrollKeepsTheFocusedRowClearOfTheEdges() {
        assertEquals(0f, R.scrollDistance(offset = 50f, size = 40f, container = 200f, margin = 10f), 0f)
        assertTrue(R.scrollDistance(offset = 190f, size = 40f, container = 200f, margin = 10f) > 0f)
        assertTrue(R.scrollDistance(offset = -20f, size = 40f, container = 200f, margin = 10f) < 0f)
    }

    // ---- Aspect (Top modes removed) ----
    @Test fun savedTopModesFallBack() {
        assertEquals("ORIGINAL", R.aspectFallback("FIT_TOP"))
        assertEquals("SLIGHT_ZOOM", R.aspectFallback("FILL_TOP"))
        assertEquals("ZOOM", R.aspectFallback("ZOOM"))
    }

    // ---- Message spot ----
    @Test fun nightNoteGoesFirstAndSameKindReplaces() {
        val night: (String) -> Boolean = { it.startsWith("night") }
        var q = R.enqueueMessage(emptyList(), "sync1", night)
        q = R.enqueueMessage(q, "night1", night)
        q = R.enqueueMessage(q, "sync2", night)
        assertEquals(listOf("night1", "sync2"), q)
        assertEquals("night1", R.nextMessage(q, night))
        assertEquals("sync2", R.nextMessage(listOf("sync2"), night))
        assertNull(R.nextMessage(emptyList(), night))
    }

    // ---- Sync to audio ----
    @Test fun alreadySyncedSaysSoThenSyncsOnSecondPress() {
        assertEquals(R.SyncPress.SYNC, R.syncPressAction(synced = false, nowMs = 0, noteUntilMs = 0))
        assertEquals(R.SyncPress.SAY_ALREADY, R.syncPressAction(synced = true, nowMs = 10_000, noteUntilMs = 0))
        assertEquals(R.SyncPress.SYNC, R.syncPressAction(synced = true, nowMs = 10_000, noteUntilMs = 10_000 + R.ALREADY_NOTE_MS))
    }

    // ---- Sync memory ----
    @Test fun syncMemoryKeyIsPerProfileAndFile() {
        val a = R.syncMemoryKey(1, "tt1", "tt1:1:2", "http://s/sub.srt", "Movie.mkv", 1000L)
        val b = R.syncMemoryKey(2, "tt1", "tt1:1:2", "http://s/sub.srt", "Movie.mkv", 1000L)
        val c = R.syncMemoryKey(1, "tt1", "tt1:1:2", "http://s/sub.srt", "Movie.mkv", 2000L)
        assertNotNull(a); assertTrue(a != b); assertTrue(a != c)
        assertNull(R.syncMemoryKey(1, "tt1", null, "u", null, null))
        assertNull(R.syncMemoryKey(1, null, null, "u", "f", 1L))
        assertEquals(R.syncMemoryFileName(a!!), R.syncMemoryFileName(a))
        assertTrue(R.syncMemoryFileName(a) != R.syncMemoryFileName(b!!))
    }

    @Test fun syncTimingRoundTrips() {
        val body = R.encodeSyncTiming("k", longArrayOf(0, 1500, 4000), longArrayOf(1000, 2000, 500))
        val back = R.decodeSyncTiming(body)!!
        assertEquals("k", back.key)
        assertEquals(listOf(0L, 1500L, 4000L), back.starts.toList())
        assertEquals(listOf(1000L, 2000L, 500L), back.durations.toList())
    }

    // ---- Where to watch ----
    @Test fun streamingFirstThenRentBuyOnce() {
        val s = listOf(R.WatchProvider(8, "Netflix", null, 2, false), R.WatchProvider(337, "Disney+", null, 1, false))
        val r = listOf(R.WatchProvider(8, "Netflix", null, 5, false), R.WatchProvider(2, "Apple TV", null, 3, false))
        val out = R.orderWatchProviders(s, r)
        assertEquals(listOf(337, 8, 2), out.map { it.id })
        assertTrue(out.last().rentBuy)
        assertFalse(out.first().rentBuy)
    }

    // ---- Company cards ----
    @Test fun whiteLogosAreSpotted() {
        val white = IntArray(100) { 0xFFFFFFFF.toInt() }
        val dark = IntArray(100) { 0xFF101010.toInt() }
        val clear = IntArray(100) { 0x00FFFFFF }
        assertTrue(R.mostlyWhite(white))
        assertFalse(R.mostlyWhite(dark))
        assertFalse(R.mostlyWhite(clear))
    }

    // ---- Roulette ----
    @Test fun shortsAreFilmsUnderFortyMinutes() {
        assertEquals(95, R.runtimeMinutes("1h 35m"))
        assertEquals(22, R.runtimeMinutes("22 min"))
        assertNull(R.runtimeMinutes(null))
        assertTrue(R.isShort(false, 22, emptyList()))
        assertFalse(R.isShort(false, 95, emptyList()))
        assertTrue(R.isShort(false, null, listOf("Short")))
        assertFalse(R.isShort(true, 22, emptyList()))
    }

    // ---- Calendar ----
    @Test fun posterStacksNeverTouchTheDate() {
        for (w in listOf(60f, 80f, 110f, 140f)) for (h in listOf(30f, 50f, 70f, 90f, 120f)) for (n in 1..6) {
            val st = R.posterStack(w, h, n)
            st.posters.forEach { b ->
                assertTrue("w=$w h=$h n=$n $b", R.clearOfDate(b))
                assertTrue("inside w=$w h=$h $b", b.x >= 0f && b.y >= 0f && b.x + b.w <= w + 0.01f && b.y + b.h <= h + 0.01f)
                assertTrue(b.w <= R.STACK_POSTER_W + 0.01f)
            }
            assertTrue(st.posters.size <= 3)
            if (st.posters.isNotEmpty()) assertEquals(n - st.posters.size, st.more)
        }
    }

    @Test fun posterStackShowsThreeInATallCell() {
        val st = R.posterStack(140f, 110f, 5)
        assertEquals(3, st.posters.size)
        assertEquals(2, st.more)
        assertNotNull(st.moreAt)
        assertEquals(R.STACK_POSTER_H, st.posters.last().h, 0.01f)
    }

    @Test fun reReleasesMeasuredFromTheRealFirstRelease() {
        assertEquals("1999-08-06", R.firstRelease(listOf("2026-03-01T00:00:00.000Z", "1999-08-06T00:00:00.000Z", null, "junk")))
        val first = LocalDate.of(1999, 8, 6)
        assertTrue(R.isReRelease(LocalDate.of(2026, 3, 1), firstKnown = LocalDate.of(2026, 3, 1), tmdbFirst = first))
        assertFalse(R.isReRelease(LocalDate.of(2000, 2, 1), firstKnown = first, tmdbFirst = null))
        assertFalse(R.isReRelease(LocalDate.of(2026, 3, 1), firstKnown = null, tmdbFirst = null))
    }
}
