package com.nuvio.tv.core.nuvioc

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class NuvioCRound108Test {
    private val r = NuvioCRound108Rules

    @Test
    fun theBreathNeverJumps() {
        var ms = 0f
        var last = r.breath(0f)
        while (ms < 12_000f) {
            ms += 17f
            val now = r.breath(ms)
            assertTrue("at $ms", abs(now - last) < 0.08f)
            assertTrue(now in 0f..1.0001f)
            last = now
        }
    }

    @Test
    fun theLogoStartsHiddenAndReachesFullBeforeItDims() {
        assertEquals(0f, r.breath(0f), 0.001f)
        assertEquals(1f, r.breath(420f), 0.001f)
        assertEquals(1f, r.swell(421f) / 1.03f, 0.001f)
        assertEquals(0.32f, r.breath(420f + 1_150f), 0.001f)
    }

    @Test
    fun aBusyMomentCountsAsTwoFramesAtMost() {
        assertEquals(16f, r.frameStep(16f), 0f)
        assertEquals(34f, r.frameStep(700f), 0f)
        assertEquals(0f, r.frameStep(-5f), 0f)
    }

    @Test
    fun yearAndEpisodesAreFactsAndTheRoleIsNot() {
        assertEquals(listOf("2019" to true, "as Detective Mori" to false, "S1 E3" to true), r.filmInfoParts("2019 · as Detective Mori · S1 E3"))
        assertEquals(listOf("Director" to false), r.filmInfoParts("Director"))
    }
}
