package com.nuvio.tv.core.nuvioc

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NuvioCRound117Test {
    @Test
    fun `only services that fit whole are shown`() {
        assertEquals(3, NuvioCRound117Rules.fits(listOf(100, 100, 100), 348, 24))
        assertEquals(2, NuvioCRound117Rules.fits(listOf(100, 100, 100), 347, 24))
        assertEquals(1, NuvioCRound117Rules.fits(listOf(500, 100), 347, 24)); assertEquals(0, NuvioCRound117Rules.fits(emptyList(), 347, 24))
    }

    @Test
    fun `initials have no brackets in them`() {
        assertEquals("CN", NuvioCRound117Rules.initials("CA Nickelodeon (")); assertEquals("CTE", NuvioCRound117Rules.initials("CA Treehouse (East)"))
        assertEquals("DX", NuvioCRound117Rules.initials("Disney XD")); assertEquals("ESPN", NuvioCRound117Rules.initials("ESPN")); assertEquals("", NuvioCRound117Rules.initials("--"))
    }

    @Test
    fun `two seek pictures download at once, none twice`() {
        assertTrue(NuvioCSeekThumbRules.fetchNow(5, setOf(4), emptyList(), making = 3))
        assertFalse(NuvioCSeekThumbRules.fetchNow(5, setOf(3, 4), emptyList(), null))
        assertFalse(NuvioCSeekThumbRules.fetchNow(5, setOf(5), emptyList(), null)); assertFalse(NuvioCSeekThumbRules.fetchNow(5, emptySet(), listOf(5), null)); assertFalse(NuvioCSeekThumbRules.fetchNow(5, emptySet(), emptyList(), 5))
        assertEquals("Loaded in 0.6 s, made in 1.9 s", NuvioCSeekThumbRules.timing(600, 1_900))
    }
}
