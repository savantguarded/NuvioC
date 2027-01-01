package com.nuvio.tv.ui.screens.player

// [fork] Nuvio C round 139 ENDING_MARKS_139: a marker for the ending can be wrong, or a scene can follow the credits. So nothing
// starts because of one: the next episode's card, auto-play, the queue and the recommendations go by the thresholds in Settings.

import com.nuvio.tv.NuvioCFeatures
import com.nuvio.tv.core.nuvioc.NuvioCRound139Rules
import com.nuvio.tv.data.local.NextEpisodeThresholdMode
import com.nuvio.tv.data.repository.SkipInterval

/** The markers as the "is it over" rules may see them: none. */
internal fun nuvioCEndMarks139(all: List<SkipInterval>): List<SkipInterval> = if (NuvioCFeatures.ENDING_MARKS_139) emptyList() else all

/** False while a known scene after the credits still has to play. */
internal fun nuvioCSceneOver139(all: List<SkipInterval>, positionMs: Long, durationMs: Long): Boolean =
    !NuvioCFeatures.ENDING_MARKS_139 || all.none { it.type == "post-credits" } ||
        NuvioCRound139Rules.sceneOver(all.map { NuvioCRound139Rules.Part(it.type, it.startTime, it.endTime) }, positionMs, durationMs)

/** Official's rule for the next episode's card, by the threshold alone. */
internal fun nuvioCNextCard139(
    positionMs: Long, durationMs: Long, skipIntervals: List<SkipInterval>, thresholdMode: NextEpisodeThresholdMode, thresholdPercent: Float, thresholdMinutesBeforeEnd: Float
): Boolean = PlayerNextEpisodeRules.shouldShowNextEpisodeCard(
    positionMs = positionMs, durationMs = durationMs, skipIntervals = nuvioCEndMarks139(skipIntervals),
    thresholdMode = thresholdMode, thresholdPercent = thresholdPercent, thresholdMinutesBeforeEnd = thresholdMinutesBeforeEnd
) && nuvioCSceneOver139(skipIntervals, positionMs, durationMs)
