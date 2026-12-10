package com.nuvio.tv

import com.nuvio.tv.data.nuvioc.NuvioCLastStream77
import com.nuvio.tv.data.nuvioc.NuvioCLastStreamEntry77
import com.nuvio.tv.data.nuvioc.NuvioCRelatedTopUp77
import com.nuvio.tv.data.nuvioc.NuvioCRouletteAcclaim
import com.nuvio.tv.data.nuvioc.NuvioCRouletteDecade
import com.nuvio.tv.data.nuvioc.NuvioCRouletteLanguage
import com.nuvio.tv.data.nuvioc.NuvioCRouletteLeaveOut
import com.nuvio.tv.data.nuvioc.NuvioCRouletteLength
import com.nuvio.tv.data.nuvioc.NuvioCRouletteRefine
import com.nuvio.tv.data.nuvioc.NuvioCRouletteRegion
import com.nuvio.tv.data.nuvioc.NuvioCRouletteTheme
import com.nuvio.tv.data.nuvioc.NuvioCRouletteTonight77
import com.nuvio.tv.data.nuvioc.NuvioCSpinEntry77
import com.nuvio.tv.data.nuvioc.NuvioCSpinHistory77
import com.nuvio.tv.data.nuvioc.NuvioCSpinOutcome77
import com.nuvio.tv.data.nuvioc.NuvioCStreamMark77
import com.nuvio.tv.domain.model.ContentType
import com.nuvio.tv.ui.screens.player.NuvioCPauseShade77
import com.nuvio.tv.domain.model.MetaPreview
import com.nuvio.tv.domain.model.PosterShape
import com.nuvio.tv.ui.components.NuvioCLogoGrow77
import com.nuvio.tv.ui.components.NuvioCStarring77
import com.nuvio.tv.ui.screens.player.NuvioCPauseBright77
import com.nuvio.tv.ui.screens.shuffle.nuvioCPicksText77
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** [fork] Nuvio C round 77: the pure rules behind the round's tweaks. */
class NuvioCRound77Test {

    private fun meta(id: String, name: String, year: String? = null, imdb: String? = null, type: ContentType = ContentType.MOVIE) = MetaPreview(
        id = id, type = type, name = name, poster = null, posterShape = PosterShape.POSTER, background = null, logo = null,
        description = null, releaseInfo = year, imdbRating = null, genres = emptyList(), imdbId = imdb
    )

    // ---- Starring / Search suffix ----
    @Test fun starringTakesThreeDistinctNames() {
        assertEquals("A, B, C", NuvioCStarring77.line(listOf("A", " B ", "A", "", "C", "D")))
        assertNull(NuvioCStarring77.line(emptyList()))
        assertNull(NuvioCStarring77.line(listOf(" ")))
    }

    @Test fun searchSuffixQuotesQuery() {
        assertEquals("· results for “dune”", NuvioCStarring77.searchSuffix("  dune "))
        assertNull(NuvioCStarring77.searchSuffix("  "))
        assertTrue(NuvioCStarring77.searchSuffix("x".repeat(60))!!.endsWith("…”"))
    }

    // ---- Logo grow ----
    @Test fun logoGrowsIntoFreeHeightWithinLimits() {
        // 2.4:1 logo 173 x 72 with 160 free: grows to 120 tall? width cap 320 / 173 = 1.85, scale cap 1.4 -> 1.4
        val (w, h) = NuvioCLogoGrow77.grow(173f, 72f, freeH = 160f, maxH = 120f, maxW = 320f)
        assertEquals(173f * 1.4f, w, 0.01f); assertEquals(72f * 1.4f, h, 0.01f)
        // no free height: unchanged
        assertEquals(173f to 72f, NuvioCLogoGrow77.grow(173f, 72f, freeH = 60f, maxH = 120f, maxW = 320f))
        // wide 5:1 logo 250 x 50: width-limited to 320
        val (w2, _) = NuvioCLogoGrow77.grow(250f, 50f, freeH = 200f, maxH = 120f, maxW = 320f)
        assertEquals(320f, w2, 0.01f)
        // tall logo already 140 high: never shrinks
        assertEquals(140f to 140f, NuvioCLogoGrow77.grow(140f, 140f, freeH = 200f, maxH = 120f, maxW = 320f))
    }

    // ---- More like this top-up ----
    @Test fun topUpKeepsTraktFirstAndDropsRepeats() {
        val trakt = listOf(meta("tt1", "Alpha", "2020"), meta("tt2", "Beta", "2019"))
        val tmdb = listOf(meta("tmdb:9", "Alpha", "2020"), meta("tmdb:10", "Gamma", "2018"), meta("tmdb:11", "Self", imdb = "tt0"))
        val out = NuvioCRelatedTopUp77.merge(trakt, tmdb, selfId = "tt0", selfImdb = "tt0")
        assertEquals(listOf("tt1", "tt2", "tmdb:10"), out.map { it.id })
        val many = (1..30).map { meta("tmdb:$it", "T$it") }
        assertEquals(NuvioCRelatedTopUp77.MAX_TOTAL, NuvioCRelatedTopUp77.merge(trakt, many, null, null).size)
    }

    // ---- Pause screen ----
    @Test fun pauseShadeAndLuminance() {
        // float steps: compare every field with a tolerance
        fun same(a: NuvioCPauseShade77, b: NuvioCPauseShade77) =
            listOf(a.all to b.all, a.left0 to b.left0, a.left1 to b.left1, a.left2 to b.left2, a.bottomStart to b.bottomStart,
                a.bottom to b.bottom, a.corner to b.corner, a.kicker to b.kicker, a.meta to b.meta)
                .forEach { (x, y) -> assertEquals(x, y, 0.001f) }
        same(NuvioCPauseBright77.NORMAL, NuvioCPauseBright77.shade(0f))
        same(NuvioCPauseBright77.BRIGHT, NuvioCPauseBright77.shade(1f))
        assertEquals(0.46f, NuvioCPauseBright77.shade(0.5f).all, 0.001f)
        assertEquals(1f, NuvioCPauseBright77.meanLuminance(IntArray(4) { 0xFFFFFFFF.toInt() }), 0.001f)
        assertEquals(0f, NuvioCPauseBright77.meanLuminance(IntArray(4) { 0xFF000000.toInt() }), 0.001f)
    }

    // ---- Last used stream ----
    @Test fun lastStreamMarks() {
        val entry = NuvioCLastStreamEntry77(videoId = "tt1:1:2", bingeGroup = "torrentio|FLUX", filename = "a.mkv", infoHash = "ABC", name = null)
        val streams = listOf(
            Triple("torrentio|NTb", "x.mkv", "x1"),
            Triple("torrentio|FLUX", "b.mkv", "def"),
            Triple(null, "a.mkv", "abc")
        )
        assertEquals(2 to NuvioCStreamMark77.LAST_PLAYED, NuvioCLastStream77.pick(entry, "tt1:1:2", streams))
        assertEquals(1 to NuvioCStreamMark77.SAME_RELEASE, NuvioCLastStream77.pick(entry, "tt1:1:3", streams))
        assertNull(NuvioCLastStream77.pick(entry, "tt1:1:3", listOf(Triple("other", null, null))))
        assertNull(NuvioCLastStream77.pick(null, "tt1", streams))
    }

    // ---- Refine ----
    @Test fun refinePicksVariantsAndCodec() {
        val r = NuvioCRouletteRefine().withPicks(
            decades = setOf(NuvioCRouletteDecade.D2000, NuvioCRouletteDecade.D2010),
            regions = setOf(NuvioCRouletteRegion.KOREAN, NuvioCRouletteRegion.JAPANESE),
            languages = setOf(NuvioCRouletteLanguage.KOREAN),
            leaveOut = setOf(NuvioCRouletteLeaveOut.HORROR),
            acclaims = setOf(NuvioCRouletteAcclaim.GEMS, NuvioCRouletteAcclaim.CULT),
            themes = setOf(NuvioCRouletteTheme.WAR, NuvioCRouletteTheme.HEIST)
        )
        assertEquals(NuvioCRouletteDecade.ANY, r.decade) // several picks: the single field says Any
        assertEquals("KR|JP", r.originCountries())
        assertEquals(6, r.active)
        // 2 decades x 2 acclaims x (war, keywords) = 8
        assertEquals(8, r.variants().size)
        assertTrue(r.variants().all { it.decade != NuvioCRouletteDecade.ANY })
        val back = NuvioCRouletteRefine.decode(r.copy(tonight = 240).encode())
        assertEquals(r.copy(tonight = 240), back)
        // older saves still read
        val old = NuvioCRouletteRefine.decode("2010s,kr,long,gems,wide,heist,any,any")
        assertEquals(setOf(NuvioCRouletteRegion.KOREAN), old.regionPicks)
        assertEquals(setOf(NuvioCRouletteLength.LONG), old.lengthPicks)
        // Clear all keeps popularity and Tonight
        assertEquals(240, r.copy(tonight = 240).cleared().tonight)
        assertEquals(0, r.cleared().active)
    }

    @Test fun picksText() {
        val none = "Any"
        assertEquals("Any", nuvioCPicksText77(emptyList(), none) { a, n -> "$a +$n" })
        assertEquals("Korean, Japanese", nuvioCPicksText77(listOf("Korean", "Japanese"), none) { a, n -> "$a +$n" })
        assertEquals("Korean, Japanese +1", nuvioCPicksText77(listOf("Korean", "Japanese", "Nigerian"), none) { a, n -> "$a +$n" })
    }

    // ---- Roulette extras ----
    @Test fun tonightFitAndDuration() {
        assertEquals(1 to 112, NuvioCRouletteTonight77.fit(false, 112, emptyMap()))
        assertEquals(5 to 330, NuvioCRouletteTonight77.fit(true, 66, mapOf(0 to 3, 1 to 5)))
        assertNull(NuvioCRouletteTonight77.fit(true, null, mapOf(1 to 5)))
        assertEquals("5 h 30", NuvioCRouletteTonight77.duration(330))
        assertEquals("1 h 52", NuvioCRouletteTonight77.duration(112))
        assertEquals("2 h", NuvioCRouletteTonight77.duration(120))
        assertEquals("45 min", NuvioCRouletteTonight77.duration(45))
    }

    @Test fun spinHistoryRules() {
        fun e(id: String, out: NuvioCSpinOutcome77 = NuvioCSpinOutcome77.SHUFFLED_PAST) = NuvioCSpinEntry77(id, "movie", id, null, 1L, "ANY", out)
        var list = (1..25).fold(emptyList<NuvioCSpinEntry77>()) { acc, i -> NuvioCSpinHistory77.push(acc, e("t$i")) }
        assertEquals(NuvioCSpinHistory77.MAX, list.size)
        assertEquals("t25", list.first().id)
        list = NuvioCSpinHistory77.push(list, e("t10"))
        assertEquals("t10", list.first().id); assertEquals(NuvioCSpinHistory77.MAX, list.size)
        list = NuvioCSpinHistory77.markIn(list, "t10", NuvioCSpinOutcome77.PLAYED)
        list = NuvioCSpinHistory77.markIn(list, "t10", NuvioCSpinOutcome77.OPENED) // weaker: kept Played
        assertEquals(NuvioCSpinOutcome77.PLAYED, list.first().outcome)
        assertEquals(list, NuvioCSpinHistory77.decode(NuvioCSpinHistory77.encode(list)))
    }
}
