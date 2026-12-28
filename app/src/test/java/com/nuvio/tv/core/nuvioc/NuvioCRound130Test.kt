package com.nuvio.tv.core.nuvioc

import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NuvioCRound130Test {
    private val r = NuvioCRound130Rules

    @Test
    fun `another link of the same length finds the pictures, another cut or title does not`() {
        val film = r.folder("tt1160419", 9_360_000L)
        val names = listOf(film, r.folder("tt1160419", 9_900_000L), r.folder("tt15239678", 9_360_000L))
        assertEquals(film, r.sameCut(names, "tt1160419", 9_360_000L))
        assertEquals(film, r.sameCut(names, "tt1160419", 9_361_500L))
        assertNull(r.sameCut(names, "tt1160419", 9_365_000L))
        assertNull(r.sameCut(names, "tt0000001", 9_360_000L))
        assertNull(r.sameCut(listOf("something else"), "tt1160419", 9_360_000L))
        assertNotEquals(r.folder("tt1:1:1", 1L), r.folder("tt1:1:2", 1L))
    }

    @Test
    fun `the longest unused go first, only as many as needed, never the open one`() {
        val all = listOf(Triple("old", 40L, 1L), Triple("older", 40L, 0L), Triple("new", 40L, 9L))
        assertEquals(emptyList<String>(), r.tooMany(all, null, 120))
        assertEquals(listOf("older"), r.tooMany(all, null, 100))
        assertEquals(listOf("old"), r.tooMany(all, "older", 100))
        assertEquals(listOf("older", "old"), r.tooMany(all, null, 50))
    }

    @Test
    fun `a film is finished in its credits, not before and not without a length`() {
        assertTrue(r.finished(95, 100))
        assertFalse(r.finished(80, 100))
        assertFalse(r.finished(0, 0))
    }

    @Test
    fun `a picture up to a minute away stands in`() {
        assertTrue(r.near(60_000, 120_000))
        assertFalse(r.near(59_999, 120_000))
    }

    @Test
    fun `a pause makes the next chapter first and at most six, all inside the film`() {
        val places = r.whilePaused(at = 605_000, durationMs = 7_200_000, nextChapter = 900_000, previousChapter = 300_000)
        assertEquals(listOf(900_000L, 660_000L, 540_000L, 720_000L, 780_000L, 300_000L), places)
        assertEquals(listOf(60_000L), r.whilePaused(at = 1_000, durationMs = 100_000, nextChapter = null, previousChapter = null))
        assertTrue(r.whilePaused(at = 0, durationMs = 0, nextChapter = null, previousChapter = null).isEmpty())
    }

    @Test
    fun `a visit mixes a row once and then keeps it`() {
        val row = ('a'..'t').map { it.toString() }
        val first = r.visitOrder(row, null, Random(1))
        assertEquals(row.toSet(), first.toSet())
        assertEquals(row.size, first.size)
        assertNotEquals(row, first)
        assertNotEquals(first, r.visitOrder(row, null, Random(2)))
        assertEquals(first, r.visitOrder(row, first, Random(3)))
        // one hidden, one new: the rest stays where it is
        assertEquals(first - "c" + "new", r.visitOrder(row - "c" + "new", first, Random(3)))
        // the best ones never fall to the end
        repeat(50) { assertTrue(r.visitOrder(row, null, Random(it)).indexOf("a") < 14) }
        assertEquals(emptyList<String>(), r.visitOrder(emptyList(), null, Random(1)))
    }

    @Test
    fun `rows whose order says something are left alone`() {
        assertFalse(r.mixes("today"))
        assertFalse(r.mixes("otd"))
        assertTrue(r.mixes("gems"))
    }
}
