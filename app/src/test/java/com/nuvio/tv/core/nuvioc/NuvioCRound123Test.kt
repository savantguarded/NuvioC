package com.nuvio.tv.core.nuvioc

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** [fork] Nuvio C round 123. */
class NuvioCRound123Test {
    private val r = NuvioCRound123Rules

    @Test
    fun `the facts line keeps its order and drops what is not known`() {
        assertEquals(listOf("2019", "R", "2 hr 13 min"), r.facts("2019", "R", null, "2 hr 13 min").map { it.text })
        assertEquals(listOf(false, true, false), r.facts("2019", "R", null, "2 hr 13 min").map { it.chip })
        assertEquals(listOf("2023", "2 seasons"), r.facts("2023", " ", "2 seasons", "50 min").map { it.text })
        assertEquals(listOf("50 min"), r.facts(null, null, "", "50 min").map { it.text })
        assertEquals(listOf("2023", "2 seasons", "50 min"), r.facts("2023", null, "2 seasons", "50 min", both = true).map { it.text }) // round 126
        assertEquals(listOf("2019", "2 hr 13 min"), r.facts("2019", null, null, "2 hr 13 min", both = true).map { it.text })
        assertTrue(r.facts(null, "", null, " ").isEmpty())
    }

    @Test
    fun `ratings stand beside the buttons only when both fit`() {
        assertTrue(r.sameLine(880, 500, 356, 24))
        assertFalse(r.sameLine(880, 500, 357, 24))
    }

    @Test
    fun `the bottom fade is light over a trailer, full at rest and gone once scrolled`() {
        assertEquals(1f to 1f, r.bottomFade(1f, 0.75f))
        assertEquals(1f to 0f, r.bottomFade(0.75f, 0.75f))
        assertEquals(0f to 0f, r.bottomFade(0f, 0.75f))
        assertEquals(0.5f, r.bottomFade(0.375f, 0.75f).first, 0.001f)
        assertEquals(1f to 1f, r.bottomFade(1f, 1f))
    }
}
