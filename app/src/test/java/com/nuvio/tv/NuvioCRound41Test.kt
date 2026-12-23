package com.nuvio.tv

import com.nuvio.tv.data.nuvioc.NuvioCTasteRange
import com.nuvio.tv.data.nuvioc.NuvioCTasteTitle
import com.nuvio.tv.data.nuvioc.computeTasteStats
import com.nuvio.tv.domain.model.WatchedItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

/** [fork] Nuvio C round 41: card titles, Month in review, recent backdrops and Spin posters. */
class NuvioCRound41Test {
    private val zone = ZoneId.of("Africa/Lagos")
    private val now = LocalDate.of(2026, 11, 12).atTime(21, 0).atZone(zone).toInstant().toEpochMilli()
    private val day = 24L * 60 * 60 * 1000

    private fun film(i: Int, genre: String, year: Int) = NuvioCTasteTitle(
        key = "movie:tt$i", isShow = false, tmdbId = i, imdbId = "tt$i", name = "Film $i", year = year,
        genres = listOf(genre), countries = listOf(if (i % 3 == 0) "GB" else "US"), runtime = 120,
        vote = 7.5, votes = 6_000, lang = if (i % 4 == 0) "ko" else "en", studios = listOf("A24"),
        poster = "https://image.tmdb.org/t/p/w342/p$i.jpg", backdrop = "https://image.tmdb.org/t/p/w1280/b$i.jpg", schema = 2
    )

    private fun history(n: Int, startDaysAgo: Long) = (1..n).map { i ->
        WatchedItem(contentId = "tt$i", contentType = "movie", title = "Film $i", watchedAt = now - (startDaysAgo - i) * day)
    }

    @Test fun statsKeepRecentBackdropsAndSpinPosters() {
        val titles = (1..20).associate { "movie:tt$it" to film(it, if (it <= 15) "Action" else "Drama", 2021) }
        val s = computeTasteStats(history(20, 30), titles, emptyMap(), NuvioCTasteRange.ALL, now, zone)
        assertEquals(5, s.recentBackdrops.size)
        assertTrue(s.recentBackdrops.first().endsWith("/b20.jpg")) // the most recent title first
        assertEquals(3, s.spinPosters.size)
        assertTrue(s.spinPosters.all { "/w154/" in it })
    }
}
