package com.nuvio.tv.core.nuvioc

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class NuvioCRound89RulesTest {

    @Test
    fun sixLetterCodeSplitsInTwo() {
        assertEquals("QGL GTJ", NuvioCRound89Rules.spacedCode("QGLGTJ"))
    }

    @Test
    fun otherCodesStayAsTheyAre() {
        assertEquals("AB12", NuvioCRound89Rules.spacedCode("AB12"))
        assertEquals("", NuvioCRound89Rules.spacedCode(""))
    }

    @Test
    fun aboutLineAddsUpToThreeGenres() {
        assertEquals(
            "2024 · 2h 46m · Sci-Fi · Adventure · Drama",
            NuvioCRound89Rules.aboutLine("2024 · 2h 46m", listOf("Sci-Fi", "Adventure", "Drama", "Action"))
        )
    }

    @Test
    fun aboutLineWithoutDateOrGenres() {
        assertEquals("Drama", NuvioCRound89Rules.aboutLine(null, listOf(" Drama ", "Drama", "")))
        assertEquals("S1 · E3", NuvioCRound89Rules.aboutLine("S1 · E3", emptyList()))
        assertNull(NuvioCRound89Rules.aboutLine("  ", emptyList()))
    }
}
