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
