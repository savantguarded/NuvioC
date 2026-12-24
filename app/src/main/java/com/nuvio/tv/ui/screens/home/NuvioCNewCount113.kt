package com.nuvio.tv.ui.screens.home

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.nuvio.tv.NuvioCFeatures
import com.nuvio.tv.core.nuvioc.NuvioCRound113Rules
import com.nuvio.tv.core.nuvioc.NuvioCRound121Rules

/**
 * [fork] Nuvio C round 113 NEW_COUNT_113: how many episodes of a Continue Watching show are new. Home already keeps every
 * show's aired episodes and what you watched (for the watched ticks), so this only counts; nothing is asked or saved. Until
 * both are known the card says what it always said. Emptied when the profile changes.
 */
internal object NuvioCNewCount113 {
    private var aired: Map<String, Set<Pair<Int, Int>>?> = emptyMap()
    private var watched: Map<String, Set<Pair<Int, Int>>> = emptyMap()
    /** Round 121 NEW_COUNT_121: the episodes of each show that came out in the last 60 days. */
    private val recent = java.util.concurrent.ConcurrentHashMap<String, Set<Pair<Int, Int>>>()
    var version by mutableIntStateOf(0)
        private set

    /** A show's aired episodes were read: [released] holds each one's date as the add-on gives it. */
    fun note(contentId: String, released: List<Triple<Int, Int, String?>>) {
        if (!NuvioCFeatures.NEW_COUNT_121) return
        val now = System.currentTimeMillis()
        val fresh = released.filter { (_, _, d) -> NuvioCRound121Rules.recent(com.nuvio.tv.core.util.parseEpisodeReleaseInstant(d)?.toEpochMilli(), now) }.mapTo(HashSet()) { it.first to it.second }
        if (fresh.isEmpty()) recent.remove(contentId) else recent[contentId] = fresh
    }

    internal fun recentOf(contentId: String): Set<Pair<Int, Int>>? = recent[contentId]

    /** Home worked out its ticks again (at start, and after anything is watched or marked). */
    fun update(aired: Map<String, Set<Pair<Int, Int>>?>, watched: Map<String, Set<Pair<Int, Int>>>) {
        if (!NuvioCFeatures.NEW_COUNT_113) return
        this.aired = aired
        this.watched = watched
        androidx.compose.runtime.snapshots.Snapshot.withMutableSnapshot { version++ }
    }

    fun clear() {
        aired = emptyMap()
        watched = emptyMap()
        recent.clear()
        androidx.compose.runtime.snapshots.Snapshot.withMutableSnapshot { version++ }
    }

    /** New episodes of [i], or 0 when there is nothing to say beyond today's words. */
    fun of(i: NextUpInfo): Int {
        if (NuvioCFeatures.NEW_COUNT_121 && !i.isReleaseAlert) { // you are behind on it: the next episode came out before you last watched
            if (!i.hasAired || i.badgeLabel != null || i.isPremiere) return 0
            return NuvioCRound113Rules.newCount(recent[i.contentId] ?: return 0, watched[i.contentId].orEmpty(), i.season, i.episode).takeIf { it > 1 } ?: 0
        }
        if (!NuvioCFeatures.NEW_COUNT_113 || !i.isReleaseAlert || i.badgeLabel != null || i.isPremiere) return 0
        val map = aired
        val eps = synchronized(map) { map["series:${i.contentId}"] ?: map["tv:${i.contentId}"] } ?: return 0
        return NuvioCRound113Rules.newCount(eps, watched[i.contentId].orEmpty(), i.season, i.episode).takeIf { it > 1 } ?: 0
    }
}

@Composable
internal fun rememberNuvioCNew113(info: NextUpInfo?): Int {
    if (!NuvioCFeatures.NEW_COUNT_113 || info == null) return 0
    val v = NuvioCNewCount113.version
    return remember(info, v) { NuvioCNewCount113.of(info) }
}
