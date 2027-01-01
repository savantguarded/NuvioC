package com.nuvio.tv.core.nuvioc

import com.nuvio.tv.core.nuvioc.NuvioCRound139Rules.Part
import com.nuvio.tv.data.local.NextEpisodeThresholdMode
import com.nuvio.tv.data.repository.SkipInterval
import com.nuvio.tv.ui.screens.player.nuvioCNextCard139
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NuvioCRound139Test {
    private val length = 2_700_000L // 45 minutes
    private fun card(atS: Int, percent: Float, vararg marks: SkipInterval) =
        nuvioCNextCard139(atS * 1000L, length, marks.toList(), NextEpisodeThresholdMode.PERCENTAGE, percent, 2f)

    @Test
    fun `warnings come back for two seconds at most, or not at all`() {
        assertEquals(2_000L, NuvioCRound139Rules.warningsBack(4_500))
        assertEquals(1_200L, NuvioCRound139Rules.warningsBack(1_200))
        assertEquals(0L, NuvioCRound139Rules.warningsBack(500)); assertEquals(0L, NuvioCRound139Rules.warningsBack(-10))
    }

    @Test
    fun `an ending marker starts nothing`() {
        val ending = SkipInterval(2_500.0, 2_699.0, "outro", "introdb")
        assertFalse(card(2_510, 100f, ending)); assertFalse(card(2_698, 100f, ending)); assertTrue(card(2_700, 100f, ending))
        assertFalse(card(2_510, 99f, ending)); assertTrue(card(2_673, 99f, ending))
        assertEquals(card(2_600, 97f), card(2_600, 97f, ending))
    }

    @Test
    fun `a known scene after the credits holds the card back, never brings it forward`() {
        val scene = SkipInterval(2_660.0, 2_690.0, "post-credits", "introdb")
        assertFalse(card(2_675, 99f, scene)); assertTrue(card(2_690, 99f, scene))
        assertFalse(card(2_695, 100f, SkipInterval(2_600.0, 2_640.0, "post-credits", "introdb")))
        assertTrue(card(2_700, 99f, SkipInterval(2_660.0, 2_900.0, "post-credits", "introdb"))) // longer than this file
    }

    @Test
    fun `a scene counts only near the end`() {
        assertTrue(NuvioCRound139Rules.sceneOver(listOf(Part("post-credits", 10.0, 50.0)), 20_000, length))
        assertTrue(NuvioCRound139Rules.sceneOver(listOf(Part("outro", 2_600.0, 2_699.0)), 2_610_000, length))
        assertTrue(NuvioCRound139Rules.sceneOver(emptyList(), 0, 0))
    }
}
