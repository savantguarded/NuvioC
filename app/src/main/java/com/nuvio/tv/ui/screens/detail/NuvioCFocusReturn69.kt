package com.nuvio.tv.ui.screens.detail

// [fork] Nuvio C round 69 FOCUS_RETURN_V69: the details page tells the player's late release (PLAYER_EXIT_FAST) when
// the focus restore after Back has landed, so the release hitch (~190 ms in ExoPlayer.release()) can't fall inside
// the restore. The release waits for this or 1.5 s, whichever comes first.

object NuvioCFocusReturn69 {
    @Volatile private var landedAt = 0L

    /** The restore after a return has put focus on its target (or given up). */
    fun landed() { landedAt = System.currentTimeMillis() }

    /** Whether a restore landed after [sinceMs]. */
    fun landedSince(sinceMs: Long): Boolean = landedAt >= sinceMs
}


/**
 * [fork] round 70 EPISODE_FOCUS_V70: closing playback with an episode to return to. For the first moments after the
 * return the saved episode card is asked for focus every frame, and Play may not take focus meanwhile.
 */
object NuvioCEpisodeReturn70 {
    @Volatile private var until = 0L
    /** [fork] round 71 EPISODE_FOCUS_V71: the episode card that really has focus now (set by the card itself). */
    @Volatile var focusedEpisodeId: String? = null
    private val v71 get() = com.nuvio.tv.NuvioCFeatures.EPISODE_FOCUS_V71
    fun begin(ms: Long = 1_600L) { if (com.nuvio.tv.NuvioCFeatures.EPISODE_FOCUS_V70) until = System.currentTimeMillis() + (if (v71) maxOf(ms, 3_000L) else ms) }
    fun end() { until = 0L }
    /** True while Play must leave focus alone. */
    val holding: Boolean get() = com.nuvio.tv.NuvioCFeatures.EPISODE_FOCUS_V70 && System.currentTimeMillis() < until
}
