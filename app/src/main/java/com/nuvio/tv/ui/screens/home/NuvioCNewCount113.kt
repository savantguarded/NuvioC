package com.nuvio.tv.ui.screens.home

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.nuvio.tv.NuvioCFeatures
import com.nuvio.tv.core.nuvioc.NuvioCRound113Rules

/**
 * [fork] Nuvio C round 113 NEW_COUNT_113: how many episodes of a Continue Watching show are new. Home already keeps every
 * show's aired episodes and what you watched (for the watched ticks), so this only counts; nothing is asked or saved. Until
 * both are known the card says what it always said. Emptied when the profile changes.
 */
internal object NuvioCNewCount113 {
    private var aired: Map<String, Set<Pair<Int, Int>>?> = emptyMap()
    private var watched: Map<String, Set<Pair<Int, Int>>> = emptyMap()
    var version by mutableIntStateOf(0)
        private set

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
        androidx.compose.runtime.snapshots.Snapshot.withMutableSnapshot { version++ }
    }

    /** New episodes of [i], or 0 when there is nothing to say beyond today's words. */
    fun of(i: NextUpInfo): Int {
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
