package com.nuvio.tv.ui.screens.player

// [fork] Nuvio C round 120 SKIP_SURE_120: once the film's length is known the skip times are asked once more, with it. That
// is also the second chance for a source that was too slow the first time. And the jump itself.

import androidx.media3.exoplayer.SeekParameters
import com.nuvio.tv.NuvioCFeatures
import com.nuvio.tv.core.nuvioc.NuvioCRound120Rules
import com.nuvio.tv.data.repository.NuvioCSkip120
import com.nuvio.tv.data.repository.SkipInterval
import java.util.WeakHashMap

/** What was asked with its length already, per player. */
private val askedWithLength = WeakHashMap<PlayerRuntimeController, String>()

private var askingAgain = false

/** A first question, before the length is known: never with the length of what played before. */
internal fun nuvioCSkipFirst120() { if (!askingAgain) NuvioCSkip120.length = null }

/** From the playback tick; does its work once per file. */
internal fun PlayerRuntimeController.nuvioCSkipLength120() {
    if (!NuvioCFeatures.SKIP_SURE_120) return
    val first = skipIntroFetchedKey ?: return
    val ms = _playbackTimeline.value.duration.takeIf { it > 60_000L } ?: return
    val mark = "$currentVideoId|$currentStreamUrl"
    if (askedWithLength[this] == mark) return
    askedWithLength[this] = mark
    NuvioCSkip120.length = (ms / 1000L).toInt()
    skipIntroFetchedKey = null
    askingAgain = true
    try { fetchSkipIntervals(contentId, currentSeason, currentEpisode) } finally { askingAgain = false }
    if (skipIntroFetchedKey == null) skipIntroFetchedKey = first
}

internal fun PlayerRuntimeController.nuvioCSkipTo120(part: SkipInterval, targetMs: Long) {
    // exactly on the end, or on a key frame at most a second after it (quicker), never before it: the part would count as playing again
    seekPlaybackTo(targetMs, SeekParameters(0L, 1_000_000L), exact = true)
    val name = when (part.provider) {
        "skipdb" -> "SkipDB"; "theintrodb" -> "TheIntroDB"; "introdb" -> "IntroDB"; "aniskip" -> "AniSkip"; "introhater" -> "IntroHater"; "animeskip" -> "Anime-Skip"; "chapters" -> "The file\u2019s chapters"; else -> part.provider
    }
    NuvioCSkip120.last = NuvioCRound120Rules.skipNote(name, part.startTime, part.endTime, NuvioCSkip120.sources)
}
