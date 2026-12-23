package com.nuvio.tv.core.nuvioc

import com.nuvio.tv.core.nuvioc.NuvioCRound107Rules.Rated
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NuvioCRound107Test {
    private val r = NuvioCRound107Rules

    @Test
    fun goToTopIsAskedOnlyOnce() {
        assertFalse(r.topWanted(0, 0))
        assertTrue(r.topWanted(1, 0))
        assertFalse(r.topWanted(1, 1)) // back from a details page: the old request is not a new one
        assertTrue(r.topWanted(2, 1))
    }

    @Test
    fun newestRatingWinsAndEachTitleCountsOnce() {
        val trakt = listOf(Rated(false, "tt1", 11, 7, 100), Rated(true, "tt2", 22, 9, 100))
        val simkl = listOf(Rated(false, null, 11, 8, 200))
        val mdb = listOf(Rated(false, "tt1", null, 6, 50), Rated(false, "tt3", 33, 5, 10))
        val out = r.mergeRatings(listOf(trakt, simkl, mdb))
        assertEquals(3, out.size)
        assertEquals(Rated(false, "tt1", 11, 8, 200), out.first { it.tmdb == 11 })
        val scores = r.scoresOf(out)
        assertEquals(8, scores["movie:tt1"])
        assertEquals(8, scores["movie:tmdb11"])
        assertEquals(6, scores.size)
        assertEquals(listOf(5, 8, 9), r.perTitle(scores).sorted())
    }

    @Test
    fun idsJoinThroughAThirdPlace() {
        val out = r.mergeRatings(listOf(listOf(Rated(false, "tt1", null, 4, 1)), listOf(Rated(false, null, 11, 5, 2)), listOf(Rated(false, "tt1", 11, 6, 3))))
        assertEquals(listOf(Rated(false, "tt1", 11, 6, 3)), out)
    }

    @Test
    fun aFilmAndAShowWithOneTmdbNumberStayApart() {
        assertEquals(2, r.mergeRatings(listOf(listOf(Rated(false, null, 5, 7, 1), Rated(true, null, 5, 8, 1)))).size)
    }

    @Test
    fun takenAwayRatingsStayAwayUntilRatedAgain() {
        val old = listOf(Rated(false, "tt1", 11, 7, 100))
        assertEquals(emptyList<Rated>(), r.mergeRatings(listOf(listOf(Rated(false, "tt1", null, 0, 200)), old)))
        assertEquals(1, r.mergeRatings(listOf(listOf(Rated(false, "tt1", null, 0, 50)), old)).size)
    }

    @Test
    fun withoutDatesTheFirstListWins() {
        assertEquals(9, r.mergeRatings(listOf(listOf(Rated(false, "tt1", null, 9, 0)), listOf(Rated(false, "tt1", null, 3, 0)))).single().score)
    }

    @Test
    fun keysAndLinesGoBothWays() {
        assertEquals(Rated(false, "tt9", null, 7, 5), r.ratedFromKey("movie:tt9", 7, 5))
        assertEquals(Rated(true, null, 44, 7, 5), r.ratedFromKey("show:tmdb44", 7, 5))
        assertNull(r.ratedFromKey("asked:movie:tt9", 7, 5))
        val x = Rated(true, null, 44, 7, 5)
        assertEquals(x, r.ratedOfLine(r.ratedLine(x)))
        assertNull(r.ratedOfLine("broken"))
    }

    @Test
    fun fewerFacesAreLargerAndSitOnOneLine() {
        assertEquals(1, r.faces(1).perRow)
        assertEquals(3, r.faces(3).perRow)
        assertEquals(NuvioCRound107Rules.Faces(40, 2), r.faces(4))
        assertTrue(r.faces(1).size > r.faces(2).size && r.faces(2).size > r.faces(3).size)
    }

    private fun preview(id: Int, tv: Boolean = false) = com.nuvio.tv.domain.model.MetaPreview(
        id = "tmdb:$id", type = if (tv) com.nuvio.tv.domain.model.ContentType.SERIES else com.nuvio.tv.domain.model.ContentType.MOVIE, name = "T$id",
        poster = null, posterShape = com.nuvio.tv.domain.model.PosterShape.POSTER, background = null, logo = null, description = null,
        releaseInfo = null, imdbRating = null, genres = emptyList()
    )
    private fun part(id: Int, character: String) = com.nuvio.tv.data.remote.api.TmdbPersonCreditCast(id = id, mediaType = "movie", character = character)
    private fun work(id: Int, department: String, job: String) = com.nuvio.tv.data.remote.api.TmdbPersonCreditCrew(id = id, mediaType = "movie", department = department, job = job)

    @Test
    fun aPersonWithTwoKindsOfWorkGetsRoles() {
        val f = com.nuvio.tv.core.tmdb.NuvioCFilmography
        val cast = listOf(part(1, "Mori"), part(2, "Sam"))
        val crew = listOf(work(2, "Directing", "Director"), work(3, "Directing", "Director"), work(3, "Writing", "Screenplay"))
        val roles = f.roleViews(cast, crew, listOf(preview(1), preview(2)), emptyList(), listOf(preview(2), preview(3)), emptyList())
        assertEquals(listOf(f.ROLE_ACTING, f.ROLE_DIRECTING, f.ROLE_WRITING, f.ROLE_ALL), roles.map { it.role })
        assertEquals(listOf(2, 2, 1, 3), roles.map { it.count })
        assertEquals("Sam", roles.last().roleLines["movie:2"])
        assertEquals("Director", roles.last().alsoJobs["movie:2"])
        assertEquals("Director · Writer", roles.last().roleLines["movie:3"])
        assertEquals(f.ROLE_ACTING, f.openingRole(roles, false, "Directing"))
        assertEquals(f.ROLE_DIRECTING, f.openingRole(roles, true, "Directing"))
        assertEquals(f.ROLE_DIRECTING, f.openingRole(roles, true, "Acting"))
    }

    @Test
    fun oneKindOfWorkHasNoRolePill() {
        val f = com.nuvio.tv.core.tmdb.NuvioCFilmography
        val roles = f.roleViews(listOf(part(1, "Mori")), emptyList(), listOf(preview(1)), emptyList(), emptyList(), emptyList())
        assertTrue(roles.isEmpty())
        assertNull(f.openingRole(roles, false, "Acting"))
    }
}
