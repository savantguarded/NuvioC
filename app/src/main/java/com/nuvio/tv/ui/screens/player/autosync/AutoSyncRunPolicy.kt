package com.nuvio.tv.ui.screens.player.autosync

internal enum class AutoSyncCandidateScope {
    STARTUP_SEARCH,
    SELECTED_ONLY,

    /**
     * A selection restored from an earlier episode: check it first and keep it if it fits;
     * only when it does not, search the other same-language subtitles like a startup run.
     */
    SELECTED_THEN_SEARCH,
}

/** Whether a failed check of the selected subtitle should be followed by a full search. */
internal fun AutoSyncCandidateScope.searchAfterSelectedFailed(
    outcome: AutoSyncAnalysisOutcome?,
): Boolean =
    // [fork] round 131 SUB_FIRST_131: a film's first run checks the chosen subtitle alone too, and the others only when it doesn't fit
    (this == AutoSyncCandidateScope.SELECTED_THEN_SEARCH || (this == AutoSyncCandidateScope.STARTUP_SEARCH && com.nuvio.tv.NuvioCFeatures.SUB_FIRST_131)) &&
        // [fork] round 140 SYNC_UNSURE_140: unsure is not "doesn't fit"
        (!com.nuvio.tv.NuvioCFeatures.SYNC_UNSURE_140 || outcome == AutoSyncAnalysisOutcome.NO_FIT || outcome == AutoSyncAnalysisOutcome.SUBTITLE_UNAVAILABLE) &&
        // Nothing in the video to compare with: other subtitles cannot fit either.
        outcome != AutoSyncAnalysisOutcome.NO_SUBTITLE_TRACKS &&
        outcome != AutoSyncAnalysisOutcome.NO_USABLE_REFERENCE

internal fun decideAutoSyncStart(enabled: Boolean): AutoSyncStartAction =
    if (enabled) AutoSyncStartAction.RUN else AutoSyncStartAction.ATTACH_ORIGINAL

internal enum class AutoSyncStartAction {
    RUN,
    ATTACH_ORIGINAL,
}

internal fun AutoSyncCandidateScope.alternativeCandidates(
    candidates: List<AutoSyncSubtitleCandidate>,
): List<AutoSyncSubtitleCandidate> =
    if (this == AutoSyncCandidateScope.STARTUP_SEARCH) candidates else emptyList()

internal val AutoSyncCandidateScope.usesAlternativeProvider: Boolean
    get() = this == AutoSyncCandidateScope.STARTUP_SEARCH

internal fun shouldRestoreOriginalSubtitle(
    activeSidecarSubtitleKey: String?,
): Boolean = activeSidecarSubtitleKey == null

