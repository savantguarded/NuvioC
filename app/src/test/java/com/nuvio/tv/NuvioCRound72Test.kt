package com.nuvio.tv

import com.nuvio.tv.core.nuvioc.NuvioCRound72Rules as R
import com.nuvio.tv.domain.model.HomeLayout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** [fork] Nuvio C round 72: the pure rules behind the round's tweaks. */
class NuvioCRound72Test {

    @Test fun searchHasModernAndDefaultOnly() {
        assertEquals(HomeLayout.MODERN, R.searchLayout(HomeLayout.MODERN, featureOn = true))
        assertEquals(HomeLayout.CLASSIC, R.searchLayout(HomeLayout.CLASSIC, featureOn = true))
        assertEquals(HomeLayout.CLASSIC, R.searchLayout(HomeLayout.GRID, featureOn = true))
        assertEquals(HomeLayout.GRID, R.searchLayout(HomeLayout.GRID, featureOn = false))
    }

    @Test fun compactRailHidesWheneverThePageHasFocus() {
        assertFalse(R.railShown(pageHasFocus = true))
        assertTrue(R.railShown(pageHasFocus = false))
    }

    @Test fun fadeHighlightFollowsTheGaps() {
        val row = 40f; val profile = 54f; val hair = 13f; val gap = 18f; val pageGap = 14f
        // profile, 5 pages (slots 1..5), Settings (slot 6)
        assertEquals(0f, R.fadeSlotY(0, true, 6, row, profile, hair, gap, pageGap), 0.01f)
        assertEquals(profile + hair, R.fadeSlotY(1, true, 6, row, profile, hair, gap, pageGap), 0.01f)
        assertEquals(profile + hair + 2 * (row + pageGap), R.fadeSlotY(3, true, 6, row, profile, hair, gap, pageGap), 0.01f)
        // Settings: right under the last page plus its own gap (no page gap after the last page)
        assertEquals(profile + hair + 5 * row + 4 * pageGap + gap, R.fadeSlotY(6, true, 6, row, profile, hair, gap, pageGap), 0.01f)
        // no profile
        assertEquals(row + pageGap, R.fadeSlotY(1, false, -1, row, profile, hair, gap, pageGap), 0.01f)
    }

    @Test fun profileRampIsSmoothAndMonotone() {
        val r = R.profileRamp()
        assertEquals(1f, r.first().second, 0.0001f)
        assertEquals(0f, r.last().second, 0.0001f)
        for (i in 1 until r.size) {
            assertTrue(r[i].first >= r[i - 1].first)
            assertTrue(r[i].second <= r[i - 1].second + 1e-6f)
        }
        // no big jump between neighbouring stops (the old ramp's straight pieces stepped by up to 0.28)
        val maxStep = (1 until r.size).maxOf { r[it - 1].second - r[it].second }
        assertTrue(maxStep < 0.06f)
    }
}
