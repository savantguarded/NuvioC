package com.nuvio.tv.core.nuvioc

import com.nuvio.tv.core.nuvioc.NuvioCRound95Rules.Edge
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class NuvioCRound95RulesTest {

    @Test fun librarySourceGoesFirst() {
        assertEquals(listOf("mdblist", null, "trakt", "simkl"),
            NuvioCRound95Rules.sourceOrder(listOf(null, "trakt", "simkl", "mdblist"), "mdblist"))
    }

    @Test fun unknownOrMissingSourceKeepsOrder() {
        val src = listOf(null, "trakt")
        assertEquals(src, NuvioCRound95Rules.sourceOrder(src, "simkl"))
        assertEquals(listOf(null, "trakt"), NuvioCRound95Rules.sourceOrder(src, null))
        assertEquals(emptyList<String?>(), NuvioCRound95Rules.sourceOrder(emptyList<String?>(), "x"))
    }

    @Test fun ticksCounted() {
        assertEquals(2, NuvioCRound95Rules.tickedCount(listOf("a", "b", "c"), mapOf("a" to true, "c" to true, "b" to false)))
        assertEquals(0, NuvioCRound95Rules.tickedCount(listOf("a"), emptyMap()))
    }

    @Test fun moreBelowNeverNegative() {
        assertEquals(8, NuvioCRound95Rules.moreBelow(13, 4))
        assertEquals(0, NuvioCRound95Rules.moreBelow(5, 4))
        assertEquals(0, NuvioCRound95Rules.moreBelow(5, 9))
        assertEquals(0, NuvioCRound95Rules.moreBelow(0, -1))
    }

    @Test fun gridEdgesFullAndPartialRows() {
        // 12 posters, 5 columns: rows 0-4, 5-9, 10-11
        assertEquals(setOf(Edge.LEFT, Edge.UP), NuvioCRound95Rules.gridEdges(0, 12, 5))
        assertEquals(setOf(Edge.RIGHT, Edge.UP), NuvioCRound95Rules.gridEdges(4, 12, 5))
        assertEquals(emptySet<Edge>(), NuvioCRound95Rules.gridEdges(6, 12, 5))
        assertEquals(setOf(Edge.RIGHT), NuvioCRound95Rules.gridEdges(9, 12, 5))
        assertEquals(setOf(Edge.LEFT, Edge.DOWN), NuvioCRound95Rules.gridEdges(10, 12, 5))
        assertEquals(setOf(Edge.RIGHT, Edge.DOWN), NuvioCRound95Rules.gridEdges(11, 12, 5))
    }

    @Test fun gridEdgesSingleRowAndBadInput() {
        assertEquals(setOf(Edge.LEFT, Edge.RIGHT, Edge.UP, Edge.DOWN), NuvioCRound95Rules.gridEdges(0, 1, 5))
        assertTrue(NuvioCRound95Rules.gridEdges(3, 3, 5).isEmpty())
        assertTrue(NuvioCRound95Rules.gridEdges(0, 3, 0).isEmpty())
    }
}
