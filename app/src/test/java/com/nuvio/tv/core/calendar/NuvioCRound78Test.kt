package com.nuvio.tv.core.calendar

import com.nuvio.tv.ui.screens.calendar.NuvioCArtRetry
import com.nuvio.tv.ui.screens.home.nuvioCPremiereCards
import java.time.ZoneOffset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NuvioCRound78Test {

    private val film = CalendarTitleType.MOVIE
    private val show = CalendarTitleType.SERIES

    @Test fun freshProfileFilterIsNotableWithTvMoviesLeftOut() {
        val filter = NuvioCSoonFilter.read(null, null, null)
        assertEquals(NuvioCSoonPicky.NOTABLE, filter.picky)
        assertEquals(setOf(NuvioCSoonGenre.TV_MOVIE), filter.leaveOut)
        assertEquals(NuvioCSoonShow.BOTH, filter.show)
    }

    @Test fun storedEmptyLeaveOutMeansNothingLeftOut() {
        assertEquals(emptySet<NuvioCSoonGenre>(), NuvioCSoonFilter.read("everything", emptySet(), "films").leaveOut)
    }

    @Test fun pickyLevels() {
        val notable = NuvioCSoonFilter(picky = NuvioCSoonPicky.NOTABLE, leaveOut = emptySet())
        val everything = notable.copy(picky = NuvioCSoonPicky.EVERYTHING)
        val big = notable.copy(picky = NuvioCSoonPicky.BIG)
        // A niche-service film passes Everything only.
        assertTrue(nuvioCSoonPasses(film, emptyList(), NuvioCSoonLevel.EVERYTHING, 5.0, false, everything))
        assertFalse(nuvioCSoonPasses(film, emptyList(), NuvioCSoonLevel.EVERYTHING, 5.0, false, notable))
        // Big needs popularity or Trakt anticipation on top of Notable.
        assertFalse(nuvioCSoonPasses(film, emptyList(), NuvioCSoonLevel.NOTABLE, 12.0, false, big))
        assertTrue(nuvioCSoonPasses(film, emptyList(), NuvioCSoonLevel.NOTABLE, 12.0, true, big))
        assertTrue(nuvioCSoonPasses(film, emptyList(), NuvioCSoonLevel.NOTABLE, 31.0, false, big))
        assertFalse(nuvioCSoonPasses(film, emptyList(), NuvioCSoonLevel.NO, 99.0, true, everything))
    }

    @Test fun genresAreLeftOutByTheirFilmOrShowId() {
        val filter = NuvioCSoonFilter(picky = NuvioCSoonPicky.EVERYTHING, leaveOut = setOf(NuvioCSoonGenre.TV_MOVIE, NuvioCSoonGenre.ANIMATION))
        assertFalse(nuvioCSoonPasses(film, listOf(10770), NuvioCSoonLevel.NOTABLE, 50.0, false, filter))
        assertFalse(nuvioCSoonPasses(show, listOf(16), NuvioCSoonLevel.NOTABLE, 50.0, false, filter))
        // TV Movie has no show genre id, so a show is never caught by it.
        assertTrue(nuvioCSoonPasses(show, listOf(18), NuvioCSoonLevel.NOTABLE, 50.0, false, filter))
    }

    @Test fun showChoiceKeepsOnlyThatKind() {
        val films = NuvioCSoonFilter(picky = NuvioCSoonPicky.EVERYTHING, leaveOut = emptySet(), show = NuvioCSoonShow.FILMS)
        assertTrue(nuvioCSoonPasses(film, emptyList(), NuvioCSoonLevel.NOTABLE, 1.0, false, films))
        assertFalse(nuvioCSoonPasses(show, emptyList(), NuvioCSoonLevel.NOTABLE, 1.0, false, films))
    }

    @Test fun extendedOffKeepsOnlyFollowedShows() {
        fun c(type: CalendarTitleType, origin: CalendarOrigin) = CalendarTitleCandidate(CalendarIds(imdb = "tt1"), type, origin)
        assertTrue(nuvioCExtendedKeeps(c(show, CalendarOrigin.LIBRARY), extended = false, films = true))
        assertFalse(nuvioCExtendedKeeps(c(film, CalendarOrigin.LIBRARY), extended = false, films = true))
        assertFalse(nuvioCExtendedKeeps(c(show, CalendarOrigin.TMDB_SOON), extended = false, films = true))
        assertFalse(nuvioCExtendedKeeps(c(show, CalendarOrigin.MDBLIST_CALENDAR), extended = false, films = true))
        // On: Films off drops library films but not Coming Soon films (Coming Soon has its own Show choice).
        assertFalse(nuvioCExtendedKeeps(c(film, CalendarOrigin.LIBRARY), extended = true, films = false))
        assertTrue(nuvioCExtendedKeeps(c(film, CalendarOrigin.TMDB_SOON), extended = true, films = false))
    }

    @Test fun artRetryAtMostOnceADay() {
        val key = "series:test-" + System.nanoTime()
        assertTrue(NuvioCArtRetry.due(key, 1_000L))
        assertFalse(NuvioCArtRetry.due(key, 1_000L + 60_000L))
        assertTrue(NuvioCArtRetry.due(key, 1_000L + 25L * 60 * 60 * 1000))
    }

    @Test fun premiereCardForAnEpisodeOneOutThisWeek() {
        val now = 10L * 24 * 60 * 60 * 1000
        val aired = now - 2L * 24 * 60 * 60 * 1000
        fun title(id: String, airAt: Long, season: Int = 1, episode: Int = 1, origins: Set<CalendarOrigin> = setOf(CalendarOrigin.LIBRARY)) = CalendarTitleRecord(
            key = id, type = show, ids = CalendarIds(imdb = id), name = "Show $id", contentId = id, origins = origins,
            sources = mapOf(CalendarSource.TVMAZE to listOf(CalendarEntry(season = season, episode = episode, airInstantMs = airAt)))
        )
        val cards = nuvioCPremiereCards(
            listOf(
                title("tt1", aired), title("tt2", now + 1000), title("tt3", now - 9L * 24 * 60 * 60 * 1000), title("tt4", aired, episode = 2), title("tt5", aired),
                // round 79: Coming Soon / MDBList extra calendar / Trakt calendar only = out; belled = in; dropped = out
                title("tt6", aired, origins = setOf(CalendarOrigin.TMDB_SOON)),
                title("tt7", aired, origins = setOf(CalendarOrigin.BELL)),
                title("tt8", aired, origins = setOf(CalendarOrigin.MDBLIST_CALENDAR_EXTRA, CalendarOrigin.TRAKT_CALENDAR)),
                title("tt9", aired, origins = setOf(CalendarOrigin.LIBRARY, CalendarOrigin.DROPPED)),
                title("tt10", aired, origins = setOf(CalendarOrigin.MDBLIST_WATCHLIST))
            ),
            now, ZoneOffset.UTC, dismissed = setOf("tt5")
        ) { false }
        assertEquals(listOf("tt1", "tt7", "tt10"), cards.map { it.info.contentId })
        assertTrue(cards.all { it.info.isPremiere })
        assertEquals(1, cards.first().info.season)
    }
}
