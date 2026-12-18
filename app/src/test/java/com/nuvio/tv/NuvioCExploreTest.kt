package com.nuvio.tv

import com.nuvio.tv.data.nuvioc.NuvioCExploreAge
import com.nuvio.tv.data.nuvioc.NuvioCExploreFilterId
import com.nuvio.tv.data.nuvioc.NuvioCExploreFilters
import com.nuvio.tv.data.nuvioc.NuvioCExploreGenre
import com.nuvio.tv.data.nuvioc.NuvioCExploreNamed
import com.nuvio.tv.data.nuvioc.NuvioCExplorePool
import com.nuvio.tv.data.nuvioc.NuvioCExploreQuery
import com.nuvio.tv.data.nuvioc.NuvioCExploreQuickPick
import com.nuvio.tv.data.nuvioc.NuvioCExploreRegion
import com.nuvio.tv.data.nuvioc.NuvioCExploreRules
import com.nuvio.tv.data.nuvioc.NuvioCExploreSavedCodec
import com.nuvio.tv.data.nuvioc.NuvioCExploreStatus
import com.nuvio.tv.data.nuvioc.NuvioCExploreTitle
import com.nuvio.tv.data.nuvioc.NuvioCExploreType
import com.nuvio.tv.data.nuvioc.NuvioCRouletteAcclaim
import com.nuvio.tv.data.nuvioc.NuvioCRouletteDecade
import com.nuvio.tv.data.nuvioc.NuvioCRouletteLength
import com.nuvio.tv.data.nuvioc.NuvioCRoulettePool
import com.nuvio.tv.data.nuvioc.NuvioCRouletteRefine
import com.nuvio.tv.data.nuvioc.NuvioCRouletteRegion
import com.nuvio.tv.data.nuvioc.NuvioCRouletteTheme
import com.nuvio.tv.data.nuvioc.NuvioCShuffleItem
import com.nuvio.tv.data.nuvioc.NuvioCWatchFilter
import com.nuvio.tv.ui.components.NuvioCHoldDir
import com.nuvio.tv.ui.components.nuvioCHoldStops
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

/** [fork] Nuvio C round 85 EXPLORE (plan claude/explore-build-plan.md C3). */
class NuvioCExploreTest {
    private val today = LocalDate.of(2026, 12, 17)
    private val ng = NuvioCExploreRegion("NG")
    private val themeIds: (NuvioCRouletteTheme) -> String? = { it.keyword ?: "k_${it.key}" }

    private fun slices(f: NuvioCExploreFilters, type: NuvioCExploreType = NuvioCExploreType.MOVIES, region: NuvioCExploreRegion = ng, sort: NuvioCExploreQuery.Sort = NuvioCExploreQuery.Sort.POPULAR) =
        NuvioCExploreQuery.slices(f, type, region, today, sort, themeIds)

    // ---- query builder (plan A3 table) ----

    @Test fun defaultsAreRoulettesWidePoolInTwoSlices() {
        val s = slices(NuvioCExploreFilters())!!
        assertEquals(2, s.size)
        val (oldVotes, _) = NuvioCRoulettePool.WIDE.floor("movie", false, 1970)
        val (newVotes, score) = NuvioCRoulettePool.WIDE.floor("movie", false, 2000)
        assertEquals(oldVotes.toString(), s[0]["vote_count.gte"])
        assertEquals("1979-12-31", s[0]["primary_release_date.lte"])
        assertEquals(newVotes.toString(), s[1]["vote_count.gte"])
        assertEquals("1980-01-01", s[1]["primary_release_date.gte"])
        assertEquals("2026-12-17", s[1]["primary_release_date.lte"])
        assertEquals(score.toString().removeSuffix(".0"), s[1]["vote_average.gte"]?.removeSuffix(".0"))
        // always on: no adult, films from 40 minutes
        assertEquals("false", s[1]["include_adult"])
        assertEquals("40", s[1]["with_runtime.gte"])
    }

    @Test fun poolValuesAndFloors() {
        val main = slices(NuvioCExploreFilters(pool = NuvioCExplorePool.MAINSTREAM.key))!!
        assertEquals(1, main.size)
        assertEquals("300", main[0]["vote_count.gte"])
        val everything = slices(NuvioCExploreFilters(pool = NuvioCExplorePool.EVERYTHING.key))!!
        assertNull(everything[0]["vote_count.gte"])
        assertNull(everything[0]["vote_average.gte"])
        assertTrue(NuvioCExplorePool.DEEP_CUTS.floor(true, false).first < NuvioCExplorePool.WIDE.floor(true, false).first)
        assertFalse(NuvioCExploreFilters(pool = NuvioCExplorePool.WIDE.key).isSet(NuvioCExploreFilterId.POOL))
        assertTrue(NuvioCExploreFilters(pool = NuvioCExplorePool.DEEP_CUTS.key).isSet(NuvioCExploreFilterId.POOL))
    }

    @Test fun ratingTrustRaisesTheVoteFloorForHighBars() {
        // Everything + 8+: films need 100 x (8 - 6.3) = 170 votes
        val f = NuvioCExploreFilters(pool = NuvioCExplorePool.EVERYTHING.key, ratingFrom = 8f, yearFrom = 1990)
        assertEquals("170", slices(f)!!.single()["vote_count.gte"])
        // shows: 60 x (8 - 7.0) = 60
        assertEquals("60", slices(f, NuvioCExploreType.SHOWS)!!.single()["vote_count.gte"])
        // before 1980 half as many
        assertEquals(85, NuvioCExploreQuery.trustVotes(f, movie = true, old = true))
        // a bar at or under the typical score adds nothing
        assertNull(slices(f.copy(ratingFrom = 6f))!!.single()["vote_count.gte"])
        // the pool's own floor wins when higher (Popular 300 > 170)
        assertEquals("300", slices(f.copy(pool = NuvioCExplorePool.MAINSTREAM.key))!!.single()["vote_count.gte"])
        // no Rating filter: Everything stays open, unless See all sorts by rating (bar 7.5 -> 120)
        val open = NuvioCExploreFilters(pool = NuvioCExplorePool.EVERYTHING.key, yearFrom = 1990)
        assertNull(slices(open)!!.single()["vote_count.gte"])
        assertEquals("120", slices(open, sort = NuvioCExploreQuery.Sort.RATED)!!.single()["vote_count.gte"])
    }

    @Test fun eachFilterMapsToItsParameter() {
        val f = NuvioCExploreFilters(
            genres = listOf("crime", "thriller"),
            themes = listOf(NuvioCRouletteTheme.HEIST.key),
            keywords = listOf(NuvioCExploreNamed(42, "chess")),
            yearFrom = 2000, yearTo = 2010,
            ratingFrom = 7f,
            languages = listOf("ko"),
            origins = listOf(NuvioCRouletteRegion.KOREAN.key),
            runtimeFrom = 90, runtimeTo = 150,
            leaveGenres = listOf("horror"),
            people = listOf(NuvioCExploreNamed(500, "Tom Cruise")),
            companies = listOf(NuvioCExploreNamed(7, "A24")),
            age = NuvioCExploreAge.ADULTS.key,
            atHome = true,
            providers = listOf("netflix")
        )
        val q = slices(f)!!.single() // a range after 1979 is one slice
        assertEquals("80|53", q["with_genres"])
        assertEquals("10051|42", q["with_keywords"])
        assertEquals("2000-01-01", q["primary_release_date.gte"])
        assertEquals("2010-12-31", q["primary_release_date.lte"])
        assertEquals("7", q["vote_average.gte"])
        assertEquals("ko", q["with_original_language"])
        assertEquals("KR", q["with_origin_country"])
        assertEquals("90", q["with_runtime.gte"])
        assertEquals("150", q["with_runtime.lte"])
        assertEquals("27", q["without_genres"])
        assertEquals("500", q["with_people"])
        assertEquals("7", q["with_companies"])
        assertEquals("US", q["certification_country"])
        assertEquals("R|NC-17", q["certification"])
        assertEquals("4|5", q["with_release_type"])
        assertEquals("US", q["region"]) // Nigeria has little release data: US
        assertEquals("8", q["with_watch_providers"])
        assertEquals("NG", q["watch_region"])
    }

    @Test fun genresAllUsesCommas() {
        val q = slices(NuvioCExploreFilters(genres = listOf("crime", "drama"), genresAll = true))!![1]
        assertEquals("80,18", q["with_genres"])
    }

    @Test fun showsLeaveOutFilmOnlyFiltersAndUseShowParameters() {
        val f = NuvioCExploreFilters(
            people = listOf(NuvioCExploreNamed(1, "X")), age = NuvioCExploreAge.FAMILY.key, atHome = true,
            showStatus = listOf(NuvioCExploreStatus.ENDED.key, NuvioCExploreStatus.MINISERIES.key),
            networks = listOf("netflix"), genres = listOf("sci_fi")
        )
        val q = slices(f, NuvioCExploreType.SHOWS)!![1]
        assertNull(q["with_people"])
        assertNull(q["certification"])
        assertNull(q["with_release_type"])
        assertEquals("3|4", q["with_status"])
        assertEquals("2", q["with_type"])
        assertEquals("213", q["with_networks"])
        assertEquals("10765", q["with_genres"])
        assertNotNull(q["first_air_date.lte"])
        assertNull(q["with_runtime.gte"]) // no 40 minute floor for shows
        // films-only filter on shows: kept but greyed (not counted)
        assertFalse(NuvioCExploreFilterId.PEOPLE.applies(NuvioCExploreType.SHOWS))
        assertTrue(NuvioCExploreFilterId.PEOPLE !in f.setIds(NuvioCExploreType.SHOWS))
        assertTrue(NuvioCExploreFilterId.STATUS in f.setIds(NuvioCExploreType.SHOWS))
        assertTrue(NuvioCExploreFilterId.STATUS !in f.setIds(NuvioCExploreType.MOVIES))
    }

    @Test fun impossibleCombinationsGiveNull() {
        assertNull(slices(NuvioCExploreFilters(genres = listOf("horror")), NuvioCExploreType.SHOWS)) // no horror genre for shows
        assertNull(slices(NuvioCExploreFilters(runtimeFrom = 150, runtimeTo = 90)))
        assertNull(slices(NuvioCExploreFilters(yearFrom = 2030)))
    }

    @Test fun sortParameters() {
        assertEquals("vote_average.desc", slices(NuvioCExploreFilters(), sort = NuvioCExploreQuery.Sort.RATED)!![0]["sort_by"])
        assertEquals("name.asc", slices(NuvioCExploreFilters(), NuvioCExploreType.SHOWS, sort = NuvioCExploreQuery.Sort.AZ)!![0]["sort_by"])
    }

    @Test fun yearSlicesStayInsideTheFilters() {
        val s = slices(NuvioCExploreFilters(yearFrom = 1995, yearTo = 2005))!!.single()
        val y = NuvioCExploreQuery.withinYears(s, true, 2000, 2000)!!
        assertEquals("2000-01-01", y["primary_release_date.gte"])
        assertEquals("2000-12-31", y["primary_release_date.lte"])
        assertNull(NuvioCExploreQuery.withinYears(s, true, 2010, 2019))
        assertEquals(1995..2005, NuvioCExploreQuery.yearsOf(s, true, today))
    }

    @Test fun weightedPickFollowsSizes() {
        val r = java.util.Random(7)
        val parts = listOf("a" to 1, "b" to 0, "c" to 99)
        val picks = (1..1000).map { NuvioCExploreQuery.weighted(parts, r)!!.first }
        assertTrue(picks.count { it == "c" } > 900)
        assertTrue("b" !in picks)
        assertNull(NuvioCExploreQuery.weighted(listOf("x" to 0), r))
    }

    // ---- guards (plan A2b) ----

    @Test fun genreAndLeaveOutExcludeEachOther() {
        val f = NuvioCExploreFilters(leaveGenres = listOf("horror", "comedy")).withGenres(listOf("horror"))
        assertEquals(listOf("comedy"), f.leaveGenres)
        val g = f.withLeaveOut(listOf("horror", "drama"), emptyList())
        assertEquals(listOf("drama"), g.leaveGenres) // horror is wanted
        val t = NuvioCExploreFilters(leaveThemes = listOf("heist")).withThemes(listOf("heist"))
        assertTrue(t.leaveThemes.isEmpty())
    }

    @Test fun regionCoversItsCountries() {
        val f = NuvioCExploreFilters().withOriginToggled(NuvioCRouletteRegion.KOREAN).withOriginToggled(NuvioCRouletteRegion.JAPANESE)
        val e = f.withOriginToggled(NuvioCRouletteRegion.EAST_ASIA)
        assertEquals(listOf(NuvioCRouletteRegion.EAST_ASIA.key), e.origins) // the region replaces its countries
        assertEquals(e, e.withOriginToggled(NuvioCRouletteRegion.KOREAN)) // a covered country isn't added
        assertTrue(e.withOriginToggled(NuvioCRouletteRegion.EAST_ASIA).origins.isEmpty())
    }

    @Test fun rangesStayInOrder() {
        val f = NuvioCExploreFilters().withYears(2010, 2000, 1920, 2026)
        assertEquals(2000, f.yearFrom); assertEquals(2010, f.yearTo)
        val r = NuvioCExploreFilters().withRating(9f, 6.5f)
        assertEquals(6.5f, r.ratingFrom); assertEquals(9f, r.ratingTo)
        assertEquals(240, NuvioCExploreFilters().withRuntime(null, 999).runtimeTo)
    }

    @Test fun quickPicksOnlySetGenres() {
        val f = NuvioCExploreFilters(themes = listOf("heist"), genresAll = true).withQuickPick(NuvioCExploreQuickPick.EDGE)
        assertEquals(listOf("thriller", "action", "crime"), f.genres)
        assertFalse(f.genresAll)
        assertEquals(listOf("heist"), f.themes)
        assertEquals(NuvioCExploreQuickPick.EDGE, NuvioCExploreQuickPick.matching(f.genres.toSet(), false))
        assertNull(NuvioCExploreQuickPick.matching(setOf("crime"), false))
    }

    // ---- defaults, Clear all, persistence ----

    @Test fun clearAllAndWithout() {
        val f = NuvioCExploreFilters(pool = NuvioCExplorePool.MAINSTREAM.key, genres = listOf("crime"), hideLibrary = true)
        assertEquals(NuvioCExploreFilters(), f.cleared())
        assertEquals(NuvioCExplorePool.WIDE, f.cleared().poolValue)
        assertEquals(NuvioCExplorePool.WIDE, f.without(NuvioCExploreFilterId.POOL).poolValue)
        assertFalse(f.without(NuvioCExploreFilterId.GENRES).isSet(NuvioCExploreFilterId.GENRES))
        assertEquals(3, f.setIds(NuvioCExploreType.MOVIES).size)
        assertEquals(1, f.moreSetCount(NuvioCExploreType.MOVIES)) // Hide titles in my library
    }

    @Test fun filtersRoundTripAndBadInputFallsBack() {
        val f = NuvioCExploreFilters(genres = listOf("crime"), yearFrom = 2000, ratingFrom = 7.5f, keywords = listOf(NuvioCExploreNamed(1, "chess")))
        assertEquals(f, NuvioCExploreFilters.decode(f.encode()))
        assertEquals(NuvioCExploreFilters(), NuvioCExploreFilters.decode("not json"))
        assertEquals(NuvioCExploreFilters(), NuvioCExploreFilters.decode(null))
        // unknown values (a removed theme) are dropped on use, the rest loads
        val old = NuvioCExploreFilters(themes = listOf("heist", "gone"))
        assertEquals(1, old.themeValues.size)
    }

    @Test fun savedSetsSaveLoadUpdateDelete() {
        val a = NuvioCExploreFilters(genres = listOf("crime"))
        val b = NuvioCExploreFilters(genres = listOf("comedy"))
        var list = NuvioCExploreSavedCodec.saved(emptyList(), "Heists", a, 1)
        list = NuvioCExploreSavedCodec.saved(list, "Laughs", b, 2)
        assertEquals(listOf("Laughs", "Heists"), list.map { it.name })
        list = NuvioCExploreSavedCodec.saved(list, "heists", b, 3) // same name replaces
        assertEquals(2, list.size)
        list = NuvioCExploreSavedCodec.renamed(list, "Laughs", "Comedy")
        assertTrue(list.any { it.name == "Comedy" })
        list = NuvioCExploreSavedCodec.updated(list, "Comedy", a, 4)
        assertEquals(a, list.first { it.name == "Comedy" }.filters)
        assertEquals(list, NuvioCExploreSavedCodec.decode(NuvioCExploreSavedCodec.encode(list)))
        list = NuvioCExploreSavedCodec.deleted(list, "Comedy")
        assertEquals(listOf("heists"), list.map { it.name })
        assertTrue(NuvioCExploreSavedCodec.decode("garbage").isEmpty())
    }

    // ---- region ----

    @Test fun regionFallsBackToTheUs() {
        assertEquals("US", ng.releaseRegion)
        assertTrue(ng.releaseFallback)
        assertEquals("NG", ng.watchRegion)
        assertTrue(ng.ageFallback)
        val gb = NuvioCExploreRegion("GB")
        assertEquals("GB", gb.releaseRegion)
        assertFalse(gb.watchFallback)
        assertEquals("NG", NuvioCExploreRegion.DEFAULT)
    }

    // ---- cutting the most, MATCHED ----

    @Test fun cuttingTheMost() {
        val pick = NuvioCExploreRules.cuttingMost(mapOf(NuvioCExploreFilterId.LANGUAGE to 3200, NuvioCExploreFilterId.ORIGIN to 410, NuvioCExploreFilterId.YEAR to 0))
        assertEquals(NuvioCExploreFilterId.LANGUAGE to 3200, pick)
        assertNull(NuvioCExploreRules.cuttingMost(mapOf(NuvioCExploreFilterId.YEAR to 0)))
        val f = NuvioCExploreFilters(languages = listOf("ko"), hideLibrary = true)
        assertEquals(listOf(NuvioCExploreFilterId.LANGUAGE), NuvioCExploreRules.countable(f, NuvioCExploreType.MOVIES))
    }

    @Test fun matchedLine() {
        val f = NuvioCExploreFilters(genres = listOf("crime", "thriller", "drama"), yearFrom = 2000, ratingFrom = 7f, languages = listOf("en", "ko"), runtimeFrom = 90)
        val t = NuvioCExploreTitle(NuvioCShuffleItem("tmdb:1", "movie", "Heat", year = "1995", score = 8.3f), genreIds = setOf(80, 18), language = "en")
        val m = NuvioCExploreRules.matched(f, NuvioCExploreType.MOVIES, t)
        assertEquals(4, m.size)
        assertEquals(NuvioCExploreRules.Match.Genre(NuvioCExploreGenre.CRIME), m[0])
        assertEquals(NuvioCExploreRules.Match.Genre(NuvioCExploreGenre.DRAMA), m[1])
        assertEquals(NuvioCExploreRules.Match.Year(1995), m[2])
        assertEquals(NuvioCExploreRules.Match.Rating(8.3f), m[3])
        assertTrue(NuvioCExploreRules.matched(NuvioCExploreFilters(), NuvioCExploreType.MOVIES, t).isEmpty())
    }

    @Test fun picksText() {
        assertEquals("Any", NuvioCExploreRules.picksText(emptyList(), "Any"))
        assertEquals("Crime, Thriller +2", NuvioCExploreRules.picksText(listOf("Crime", "Thriller", "Drama", "War"), "Any"))
    }

    // ---- migration from Roulette (plan A6) ----

    @Test fun rouletteMigrationMapping() {
        val r = NuvioCRouletteRefine(pool = NuvioCRoulettePool.CURATED).withPicks(
            decades = setOf(NuvioCRouletteDecade.D1990, NuvioCRouletteDecade.D2000),
            lengths = setOf(NuvioCRouletteLength.STANDARD),
            acclaims = setOf(NuvioCRouletteAcclaim.TOP),
            regions = setOf(NuvioCRouletteRegion.KOREAN),
            themes = setOf(NuvioCRouletteTheme.HEIST)
        )
        val m = NuvioCExploreRules.fromRoulette(r.encode(), "gripping", "movies", "watched", unwatched = false)
        assertEquals(NuvioCExploreType.MOVIES, m.type)
        assertEquals(NuvioCWatchFilter.WATCHED, m.watch)
        val f = m.filters
        assertEquals(NuvioCExplorePool.MAINSTREAM, f.poolValue)
        assertEquals(1990, f.yearFrom); assertEquals(2009, f.yearTo)
        assertEquals(90, f.runtimeFrom); assertEquals(120, f.runtimeTo)
        assertEquals(8f, f.ratingFrom)
        assertEquals(listOf("kr"), f.origins)
        assertEquals(listOf("heist"), f.themes)
        assertEquals(NuvioCExploreQuickPick.EDGE.genres.map { it.key }, f.genres)
        // True story mood becomes the theme; shows and an empty save
        val t = NuvioCExploreRules.fromRoulette(null, "true_story", "shows", null, unwatched = true)
        assertEquals(NuvioCExploreType.SHOWS, t.type)
        assertEquals(NuvioCWatchFilter.UNWATCHED, t.watch)
        assertEquals(listOf("true_story"), t.filters.themes)
        assertEquals(NuvioCExplorePool.WIDE, t.filters.poolValue)
        // Deep / Deep cuts -> Deep cuts
        assertEquals(NuvioCExplorePool.DEEP_CUTS, NuvioCExploreRules.fromRoulette(NuvioCRouletteRefine(pool = NuvioCRoulettePool.DEEP).encode(), null, null, null, true).filters.poolValue)
    }

    // ---- hold stops ----

    @Test fun holdStops() {
        val down = android.view.KeyEvent.ACTION_DOWN
        val right = android.view.KeyEvent.KEYCODE_DPAD_RIGHT
        assertTrue(nuvioCHoldStops(right, down, 3, NuvioCHoldDir.RIGHT, atEdge = true))
        assertFalse(nuvioCHoldStops(right, down, 0, NuvioCHoldDir.RIGHT, atEdge = true)) // a fresh press moves on
        assertFalse(nuvioCHoldStops(right, down, 3, NuvioCHoldDir.RIGHT, atEdge = false))
        assertFalse(nuvioCHoldStops(right, down, 3, NuvioCHoldDir.LEFT, atEdge = true))
    }
}
