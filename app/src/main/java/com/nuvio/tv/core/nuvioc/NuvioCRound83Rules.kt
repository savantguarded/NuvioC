package com.nuvio.tv.core.nuvioc

/** [fork] Nuvio C round 83: pure numbers and rules behind the round's tweaks (tested in NuvioCRound83RulesTest). */
object NuvioCRound83Rules {
    /** Player seek bar knob radius (SEEK_KNOB_83): 5.5 dp = an 11 dp knob (was 7 dp = 14 dp). */
    const val SEEK_KNOB_RADIUS_DP = 5.5f

    // Fade sidebar, compact (FADE_COMPACT_83). Old values in brackets.
    /** Page and Settings names (16 sp). */
    const val FADE_PAGE_SP_83 = 14
    /** Profile name (18 sp). */
    const val FADE_PROFILE_SP_83 = 16
    /** Page icons (22 dp). */
    const val FADE_ICON_DP_83 = 20f
    /** Page and Settings rows (40 dp). */
    const val FADE_ROW_DP_83 = 36f
    /** Gap between page rows (14 dp). */
    const val FADE_PAGE_GAP_DP_83 = 8f
    /** Profile row (54 dp) and its avatar (38 dp). */
    const val FADE_PROFILE_ROW_DP_83 = 48f
    const val FADE_AVATAR_DP_83 = 34f
    /** Unchanged: gap above Settings, profile hairline block. */
    const val FADE_SETTINGS_GAP_DP = 18f
    const val FADE_HAIR_BLOCK_DP = 13f
    /** Focused rows scale this much (round 73 Classic focus). */
    const val FADE_FOCUS_SCALE = 1.06f

    /** Darker fade (round 70: 0 .97, .20 .93, .32 .72, .43 .32, .52 0). */
    val FADE_STOPS_83: List<Pair<Float, Float>> = listOf(0f to 1.0f, 0.24f to 0.97f, 0.36f to 0.86f, 0.48f to 0.46f, 0.58f to 0f)

    /** Sidebar sizes in dp: switch on = round 83, off = round 74 / 72 values. */
    data class FadeSizes(
        val pageSp: Int, val profileSp: Int, val iconDp: Float, val rowDp: Float, val pageGapDp: Float,
        val profileRowDp: Float, val avatarDp: Float
    )

    fun fadeSizes(compact: Boolean = com.nuvio.tv.NuvioCFeatures.FADE_COMPACT_83, names74: Boolean = com.nuvio.tv.NuvioCFeatures.FADE_NAMES_74): FadeSizes =
        if (compact) FadeSizes(FADE_PAGE_SP_83, FADE_PROFILE_SP_83, FADE_ICON_DP_83, FADE_ROW_DP_83, FADE_PAGE_GAP_DP_83, FADE_PROFILE_ROW_DP_83, FADE_AVATAR_DP_83)
        else FadeSizes(if (names74) 16 else 14, if (names74) 18 else 16, 22f, 40f, NuvioCRound72Rules.FADE_PAGE_GAP_DP, 54f, 38f)

    /** Height (dp) of the whole Fade cluster: profile row + hairline block, [pages] page rows with gaps, Settings gap + row. */
    fun fadeHeightDp(pages: Int, s: FadeSizes, hasProfile: Boolean = true, hasSettings: Boolean = true): Float {
        var h = if (hasProfile) s.profileRowDp + FADE_HAIR_BLOCK_DP else 0f
        if (pages > 0) h += pages * s.rowDp + (pages - 1) * s.pageGapDp
        if (hasSettings) h += FADE_SETTINGS_GAP_DP + s.rowDp
        return h
    }

    /** Clear space (dp) left between two neighbouring page rows when one is scaled by [scale] around its centre. */
    fun fadeClearGapDp(s: FadeSizes, scale: Float = FADE_FOCUS_SCALE): Float = s.pageGapDp - s.rowDp * (scale - 1f) / 2f
}
