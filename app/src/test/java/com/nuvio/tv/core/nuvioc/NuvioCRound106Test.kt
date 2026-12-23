package com.nuvio.tv.core.nuvioc

import com.nuvio.tv.core.nuvioc.NuvioCRound106Rules.FilmKey
import com.nuvio.tv.core.nuvioc.NuvioCRound106Rules.FilmSort
import com.nuvio.tv.core.nuvioc.NuvioCRound106Rules.HoldStep
import com.nuvio.tv.core.nuvioc.NuvioCRound106Rules.HoldSync
import com.nuvio.tv.core.tmdb.NuvioCFilmography
import com.nuvio.tv.ui.screens.home.nuvioCMergeWatched106
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class NuvioCRound106Test {
    private fun stop(s: String) = NuvioCRound106Rules.fullStop(s)

    @Test
    fun descriptionsEndWithOneFullStop() {
        assertEquals("Order of the player's buttons.", stop("Order of the player's buttons"))
        assertEquals("Already has one.", stop("Already has one."))
        assertEquals("Is it on right now?", stop("Is it on right now?"))
        assertEquals("Classic, Modern or Fade (no box).", stop("Classic, Modern or Fade (no box)"))
        assertEquals("A closing note (like this.)", stop("A closing note (like this.)"))
        assertEquals("Wait a little while…", stop("Wait a little while…"))
        assertEquals("Not set", stop("Not set"))
        assertEquals("Signed in as me@example.com", stop("Signed in as me@example.com"))
        assertEquals("Get a key at https://example.com/api", stop("Get a key at https://example.com/api"))
        assertEquals("", stop(""))
    }

    @Test
    fun glidingRowMovesOnlyPastAnEdge() {
        fun g(offset: Float, size: Float = 200f, rtl: Boolean = false) = NuvioCRound106Rules.glideScroll(offset, size, 1920f, 80f, rtl)
        assertEquals(0f, g(80f), 0f)
        assertEquals(0f, g(900f), 0f)
        assertEquals(0f, g(1640f), 0f)
        assertEquals(212f, g(1852f), 0f)
        assertEquals(-132f, g(-52f), 0f)
        assertEquals(20f, g(100f, size = 1900f), 0f) // wider than the row: its start lines up
    }

    private val films = listOf(
        FilmKey("The Old One", "1999-05-01", 900, 7.1f),
        FilmKey("A New One", "2025-02-01", 20, 9.8f),
        FilmKey("Announced", null, 0, null),
        FilmKey("Big Hit", "2010-07-16", 30_000, 8.4f)
    )
    private fun sorted(s: FilmSort) = NuvioCRound106Rules.sortFilms(films, s) { it }.map { it.name }

    @Test
    fun filmographySorts() {
        assertEquals(listOf("Announced", "A New One", "Big Hit", "The Old One"), sorted(FilmSort.NEWEST))
        assertEquals(listOf("The Old One", "Big Hit", "A New One", "Announced"), sorted(FilmSort.OLDEST))
        assertEquals("Big Hit", sorted(FilmSort.BEST_KNOWN).first())
        assertEquals(listOf("Big Hit", "The Old One", "A New One", "Announced"), sorted(FilmSort.HIGHEST)) // 20 votes don't beat 30,000
        assertEquals(listOf("Announced", "Big Hit", "A New One", "The Old One"), sorted(FilmSort.A_TO_Z))
    }

    @Test
    fun episodesAreNamedOnlyWhenTheListIsWhole() {
        fun l(count: Int?, vararg e: Pair<Int, Int>) = NuvioCRound106Rules.episodeLabel(e.toList(), count)
        assertEquals("S1 E3", l(1, 1 to 3))
        assertEquals("S1 E3, E5", l(2, 1 to 5, 1 to 3))
        assertEquals("S1 E3, S2 E1", l(2, 2 to 1, 1 to 3))
        assertNull(l(2, 1 to 3))
        assertNull(l(4, 1 to 1, 1 to 2, 1 to 3, 1 to 4))
        assertNull(l(null))
    }

    @Test
    fun filmographyExtras() {
        val e = NuvioCFilmography.extra106(listOf(
            NuvioCFilmography.Row106("tv:1", 40, "aa", 1), NuvioCFilmography.Row106("tv:1", 40, "bb", 3), NuvioCFilmography.Row106("movie:2", 7, "cc", null)
        ))
        assertEquals(mapOf("tv:1" to 40, "movie:2" to 7), e.votes)
        assertEquals(mapOf("tv:1" to listOf("aa", "bb")), e.creditIds)
        assertEquals(mapOf("tv:1" to 3), e.episodeCounts)
    }

    @Test
    fun builtInSubtitleStaysUntilTheAddonOneIsReady() {
        fun s(loaded: Boolean, failed: Boolean, sync: HoldSync, ms: Long) = NuvioCRound106Rules.holdStep(loaded, failed, sync, ms)
        assertEquals(HoldStep.WAIT, s(false, false, HoldSync.NONE, 500))
        assertEquals(HoldStep.WAIT, s(true, false, HoldSync.RUNNING, 20_000))
        assertEquals(HoldStep.SHOW_ADDON, s(true, false, HoldSync.NONE, 500))
        assertEquals(HoldStep.SHOW_ADDON, s(true, false, HoldSync.RUNNING, 61_000))
        assertEquals(HoldStep.KEEP_BUILT_IN, s(true, false, HoldSync.BAD, 5_000))
        assertEquals(HoldStep.WAIT, s(false, true, HoldSync.NONE, 400))
        assertEquals(HoldStep.KEEP_BUILT_IN, s(false, true, HoldSync.NONE, 2_000))
        assertEquals(HoldStep.KEEP_BUILT_IN, s(false, false, HoldSync.NONE, 31_000))
    }

    @Test
    fun watchedMarksOnlyChangeWhenTheyDiffer() {
        val now = mapOf("a" to true, "b" to false)
        assertNull(nuvioCMergeWatched106(now, setOf("a"), mapOf("a" to true)))
        assertEquals(mapOf("b" to true), nuvioCMergeWatched106(now, setOf("a", "b"), mapOf("b" to true)))
    }

    @Test
    fun focusMovementTravelsAndStartsFixed() {
        assertEquals("false", NuvioCCloudSettings.decode(NuvioCCloudSettings.DEFAULTS)!!["focus_glide"]?.content)
    }
}
