package com.nuvio.tv.ui.screens.detail

// [fork] Nuvio C round 120 HOLD_PLAY_120: what the pop-up of a held Play says under the title: the episode, and where it
// resumes. Nothing for a film from its beginning.

import com.nuvio.tv.core.nuvioc.NuvioCRound120Rules
import com.nuvio.tv.domain.model.Meta
import com.nuvio.tv.domain.model.NextToWatch
import com.nuvio.tv.domain.model.WatchProgress

internal fun nuvioCHoldPlay120(next: NextToWatch?, meta: Meta): String? {
    val season = next?.nextSeason
    val episode = next?.nextEpisode
    val name = if (season != null && episode != null) meta.videos.firstOrNull { it.season == season && it.episode == episode }?.title else null
    return lines(season, episode, name, next?.watchProgress?.takeIf { next.isResume })
}

internal fun nuvioCHoldPlay120(progress: WatchProgress, name: String?): String? = lines(progress.season, progress.episode, name ?: progress.episodeTitle, progress)

private fun lines(season: Int?, episode: Int?, name: String?, progress: WatchProgress?): String? = listOfNotNull(
    if (season != null && episode != null) listOfNotNull("S$season E$episode", name?.trim()?.takeIf { it.isNotEmpty() }).joinToString(" \u00B7 ") else null,
    progress?.let { NuvioCRound120Rules.resumes(it.position, it.duration) }
).joinToString("\n").ifEmpty { null }
