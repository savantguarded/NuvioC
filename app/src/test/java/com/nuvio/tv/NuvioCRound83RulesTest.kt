package com.nuvio.tv

import com.nuvio.tv.core.nuvioc.NuvioCRound70Rules
import com.nuvio.tv.core.nuvioc.NuvioCRound72Rules
import com.nuvio.tv.core.nuvioc.NuvioCRound83Rules as R
import com.nuvio.tv.ui.screens.detail.NuvioCAwardBodies
import com.nuvio.tv.ui.screens.detail.NuvioCAwardBody
import com.nuvio.tv.ui.screens.detail.NuvioCAwardLine
import com.nuvio.tv.ui.screens.detail.NuvioCAwards
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** [fork] Nuvio C round 83: Fade sidebar sizes and fade, award lines, Where to watch order. */
class NuvioCRound83RulesTest {

    private val compact = R.fadeSizes(compact = true)
    private val old = R.fadeSizes(compact = false, names74 = true)

    @Test fun oldSizesMatchRound74() {
        assertEquals(16, old.pageSp); assertEquals(18, old.profileSp)
        assertEquals(40f, old.rowDp, 0f); assertEquals(NuvioCRound72Rules.FADE_PAGE_GAP_DP, old.pageGapDp, 0f)
        assertEquals(435f, R.fadeHeightDp(6, old), 0.01f)
    }

    @Test fun compactFadeFitsSixAndSevenPages() {
        assertEquals(14, compact.pageSp); assertEquals(16, compact.profileSp)
        assertEquals(371f, R.fadeHeightDp(6, compact), 0.01f)
        assertEquals(415f, R.fadeHeightDp(7, compact), 0.01f)
        assertTrue(R.fadeHeightDp(8, compact) <= 540f) // room for one more after round 84
    }

    @Test fun focusedRowNeverTouchesItsNeighbour() {
        // a focused row grows 1.06 around its centre: about 1 dp each side of a 36 dp row
        assertTrue(R.fadeClearGapDp(compact) > 6.9f)
        assertTrue(R.fadeClearGapDp(compact) < compact.pageGapDp)
    }

    @Test fun slotPositionsUseTheCompactSizes() {
        val row = compact.rowDp; val profile = compact.profileRowDp; val hair = R.FADE_HAIR_BLOCK_DP
        val gap = R.FADE_SETTINGS_GAP_DP; val pageGap = compact.pageGapDp
        // profile, 6 pages (1..6), Settings (7)
        assertEquals(profile + hair + 3 * (row + pageGap), NuvioCRound72Rules.fadeSlotY(4, true, 7, row, profile, hair, gap, pageGap), 0.01f)
        val settingsTop = NuvioCRound72Rules.fadeSlotY(7, true, 7, row, profile, hair, gap, pageGap)
        assertEquals(R.fadeHeightDp(6, compact) - row, settingsTop, 0.01f) // Settings is the last row
    }

    @Test fun fadeStopsAscendAndDarken() {
        val s = R.FADE_STOPS_83
        for (i in 1 until s.size) {
            assertTrue(s[i].first > s[i - 1].first)
            assertTrue(s[i].second <= s[i - 1].second)
        }
        assertEquals(0f, s.last().second, 0f)
        // darker than round 70 at every round 70 stop
        NuvioCRound70Rules.FADE_STOPS_70.forEach { (x, a) -> assertTrue(alphaAt(s, x) >= a) }
    }

    private fun alphaAt(stops: List<Pair<Float, Float>>, x: Float): Float {
        val i = stops.indexOfFirst { it.first >= x }
        if (i <= 0) return stops.first().second
        val (x0, a0) = stops[i - 1]; val (x1, a1) = stops[i]
        return a0 + (a1 - a0) * (x - x0) / (x1 - x0)
    }

    private val names = mapOf(
        NuvioCAwardBody.OSCARS to "Academy Awards", NuvioCAwardBody.EMMYS to "Primetime Emmys",
        NuvioCAwardBody.GLOBES to "Golden Globes", NuvioCAwardBody.BAFTA to "BAFTA", NuvioCAwardBody.FESTIVALS to "Festivals"
    )

    @Test fun winsLinesKeepOrderAndNameFestivals() {
        val awards = NuvioCAwards(mapOf(
            NuvioCAwardBody.FESTIVALS to NuvioCAwardLine(1, 0, listOf("Palme d'Or")),
            NuvioCAwardBody.BAFTA to NuvioCAwardLine(1, 0, listOf("Best Special Visual Effects")),
            NuvioCAwardBody.OSCARS to NuvioCAwardLine(2, 0, listOf("Best Visual Effects", "Best Sound")),
            NuvioCAwardBody.GLOBES to NuvioCAwardLine(0, 2, listOf("Best Score"))
        ))
        val lines = NuvioCAwardBodies.winsLines(awards, names)
        assertEquals(listOf(
            "Academy Awards" to "Best Visual Effects, Best Sound",
            "BAFTA" to "Best Special Visual Effects",
            "Festivals" to "Palme d'Or"
        ), lines)
        assertTrue(NuvioCAwardBodies.winsLines(null, names).isEmpty())
        assertTrue(NuvioCAwardBodies.winsLines(NuvioCAwards(emptyMap()), names).isEmpty())
    }

    @Test fun whereToWatchOrderUnchanged() {
        fun p(id: Int, pr: Int) = NuvioCRound70Rules.WatchProvider(id, "S$id", null, pr, rentBuy = false)
        val out = NuvioCRound70Rules.orderWatchProviders(listOf(p(2, 5), p(1, 1)), listOf(p(3, 2), p(1, 9)))
        assertEquals(listOf(1, 2, 3), out.map { it.id })
        assertFalse(out[0].rentBuy); assertTrue(out[2].rentBuy) // the flag stays in the data, just not drawn
    }

    @Test fun seekKnobIsElevenDp() {
        assertEquals(11f, R.SEEK_KNOB_RADIUS_DP * 2, 0f)
    }
}
