package com.nuvio.tv.core.nuvioc

import com.nuvio.tv.domain.model.HomeLayout

/** [fork] Nuvio C round 72: pure rules behind the round's tweaks (tested in NuvioCRound72Test). */
object NuvioCRound72Rules {
    /** Search has two layouts: Modern, or Default (stored as CLASSIC). A saved or followed Grid reads as Default. */
    fun searchLayout(resolved: HomeLayout, featureOn: Boolean = com.nuvio.tv.NuvioCFeatures.SEARCH_TWO_LAYOUTS): HomeLayout =
        if (!featureOn || resolved == HomeLayout.MODERN) resolved else HomeLayout.CLASSIC

    /** Compact rail on pages other than Home: shown only while nothing in the page holds focus (sidebar open or idle). */
    fun railShown(pageHasFocus: Boolean): Boolean = !pageHasFocus

    /** Fade sidebar: space between page rows (Settings keeps its own gap). */
    const val FADE_PAGE_GAP_DP = 14f

    /** Top of the Fade sidebar's highlight for [slot], with [pageGapPx] between page rows. Settings sits [gapPx] below the last page. */
    fun fadeSlotY(slot: Int, hasProfile: Boolean, settingsSlot: Int, rowPx: Float, profilePx: Float, hairPx: Float, gapPx: Float, pageGapPx: Float): Float {
        if (hasProfile && slot == 0) return 0f
        val firstPage = if (hasProfile) profilePx + hairPx else 0f
        val pageIndex = slot - (if (hasProfile) 1 else 0)
        if (settingsSlot >= 0 && slot >= settingsSlot) {
            val pages = pageIndex // Settings comes right after the last page
            return firstPage + pages * rowPx + (pages - 1).coerceAtLeast(0) * pageGapPx + gapPx
        }
        return firstPage + pageIndex * (rowPx + pageGapPx)
    }

    /** Profile shade, left ramp: one smooth curve (no straight pieces, whose corners read as bands) from full shade at
     * [start] to clear at [end] (screen-width fractions), sampled at [steps] stops. Smootherstep: zero slope at both ends. */
    fun profileRamp(start: Float = 0.10f, end: Float = 0.64f, steps: Int = 40): List<Pair<Float, Float>> {
        val out = ArrayList<Pair<Float, Float>>(steps + 2)
        out += 0f to 1f
        for (i in 0..steps) {
            val t = i / steps.toFloat()
            val x = start + (end - start) * t
            val s = t * t * t * (t * (t * 6f - 15f) + 10f)
            out += x to (1f - s)
        }
        if (out.last().first < 1f) out += 1f to 0f
        return out
    }
}
