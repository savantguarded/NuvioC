package com.nuvio.tv

import com.nuvio.tv.data.nuvioc.NuvioCRoulettePool
import com.nuvio.tv.data.nuvioc.NuvioCRouletteRefine
import com.nuvio.tv.data.nuvioc.NuvioCTasteTitle
import com.nuvio.tv.data.nuvioc.NuvioCRatingService
import com.nuvio.tv.domain.model.WatchedItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

/** [fork] Nuvio C round 40: Taste insights, recaps, month windows, Roulette popularity, Trakt rating dates. */
class NuvioCRound40Test {
    private val zone = ZoneId.of("Africa/Lagos")
    private val now = LocalDate.of(2026, 11, 12).atTime(21, 0).atZone(zone).toInstant().toEpochMilli()
    private val day = 24L * 60 * 60 * 1000

    private fun film(i: Int, genre: String, year: Int, collection: Int? = null) = NuvioCTasteTitle(
        key = "movie:tt$i", isShow = false, tmdbId = i, imdbId = "tt$i", name = "Film $i", year = year,
        genres = listOf(genre), countries = listOf(if (i % 3 == 0) "GB" else "US"), runtime = 100 + (i % 5) * 10,
        vote = 7.5, votes = 6_000, lang = if (i % 4 == 0) "ko" else "en", studios = listOf("A24"),
        collectionId = collection, schema = 2
    )

    private fun history(n: Int, startDaysAgo: Long) = (1..n).map { i ->
        WatchedItem(contentId = "tt$i", contentType = "movie", title = "Film $i", watchedAt = now - (startDaysAgo - i) * day)
    }



    @Test fun popularityLevelsLowerTheFloor() {
        val wide = NuvioCRoulettePool.WIDE.floor("movie", false, 1990)
        val cuts = NuvioCRoulettePool.CUTS.floor("movie", false, 1990)
        assertTrue(cuts.first < NuvioCRoulettePool.DEEP.floor("movie", false, 1990).first)
        assertTrue(cuts.first < wide.first && cuts.second < wide.second)
        val r = NuvioCRouletteRefine(pool = NuvioCRoulettePool.CUTS)
        assertEquals(NuvioCRoulettePool.CUTS, NuvioCRouletteRefine.decode(r.encode()).pool)
        assertEquals(0, r.active) // popularity isn't a filter
    }

    @Test fun traktRatedAtIsParsedPerTitle() {
        val body = """[{"rated_at":"2026-11-02T20:00:00.000Z","rating":9,"type":"movie","movie":{"ids":{"imdb":"tt0113277","tmdb":949}}},
            {"rating":7,"type":"show","show":{"ids":{"tmdb":1}}}]"""
        val dates = NuvioCRatingService.parseTraktRatedAt(body)
        assertNotNull(dates["movie:tt0113277"])
        assertNull(dates["show:tmdb1"])
        assertEquals(1, dates.size)
    }
}
