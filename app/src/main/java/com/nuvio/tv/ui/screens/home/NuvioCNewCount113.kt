package com.nuvio.tv.ui.screens.home

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.nuvio.tv.NuvioCFeatures
import com.nuvio.tv.core.nuvioc.NuvioCRound113Rules
import com.nuvio.tv.core.nuvioc.NuvioCRound121Rules
import com.nuvio.tv.core.nuvioc.NuvioCRound124Rules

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

    // ---- round 124 NEW_COUNT_124: counted from the episodes the card itself was made with, and kept on the TV ----
    @Volatile private var watchedKnown = false
    /** Each show's new episodes not watched yet, as last saved: what the cards say until this start has counted for itself. */
    @Volatile private var saved: Map<String, Set<Pair<Int, Int>>> = emptyMap()
    @Volatile private var savedFor = -1
    @Volatile private var savedText = ""

    private fun prefs(context: android.content.Context) = context.applicationContext.getSharedPreferences("nuvio_c_new_count", android.content.Context.MODE_PRIVATE)

    /** Reads what was saved for [profile], once. Off the main thread, beside Home's own work and never waited for. */
    fun load(context: android.content.Context, profile: Int, active: () -> Int) {
        if (!NuvioCFeatures.NEW_COUNT_124 || savedFor == profile) return
        val text = prefs(context).getString("p$profile", null).orEmpty()
        val read = NuvioCRound124Rules.decodeCounts(text)
        if (active() != profile) return
        saved = read
        savedText = text
        savedFor = profile
        if (read.isNotEmpty()) bump()
    }

    /** What you watched is known: from here on the counts are this start's own. Nothing is asked. */
    fun watched(watched: Map<String, Set<Pair<Int, Int>>>) {
        if (!NuvioCFeatures.NEW_COUNT_124) return
        this.watched = watched
        watchedKnown = true
        bump()
    }

    /** Keeps the counts for the next start; written only when they changed. */
    fun save(context: android.content.Context, profile: Int) {
        if (!NuvioCFeatures.NEW_COUNT_124 || !watchedKnown || savedFor != profile) return
        val mine = recent.mapValues { (id, eps) -> eps - watched[id].orEmpty() }
        val text = NuvioCRound124Rules.encodeCounts(saved.filterKeys { it !in mine } + mine)
        if (text == savedText) return
        savedText = text
        prefs(context).edit().putString("p$profile", text).apply()
    }

    /** As [note], without reading every date: only the ones that can be recent are looked at closely. */
    fun note124(contentId: String, episodes: List<Triple<Int, Int, String?>>) {
        val now = System.currentTimeMillis()
        val from = java.time.LocalDate.now().minusDays(NuvioCRound121Rules.NEW_DAYS + 1L).toString()
        val fresh = episodes.filter { (_, _, d) -> NuvioCRound124Rules.maybeRecent(d, from) && NuvioCRound121Rules.recent(com.nuvio.tv.core.util.parseEpisodeReleaseInstant(d)?.toEpochMilli(), now) }
            .mapTo(HashSet()) { it.first to it.second }
        if (recent.put(contentId, fresh) != fresh && watchedKnown) bump()
    }

    private fun bump() = androidx.compose.runtime.snapshots.Snapshot.withMutableSnapshot { version++ }

    private fun of124(i: NextUpInfo): Int {
        if (!i.hasAired || i.badgeLabel != null || i.isPremiere) return 0
        val left = recent[i.contentId]?.takeIf { watchedKnown }?.let { it - watched[i.contentId].orEmpty() } ?: saved[i.contentId] ?: return 0
        return NuvioCRound113Rules.newCount(left, emptySet(), i.season, i.episode).takeIf { it > 1 } ?: 0
    }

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
        watchedKnown = true
        androidx.compose.runtime.snapshots.Snapshot.withMutableSnapshot { version++ }
    }

    fun clear() {
        aired = emptyMap()
        watched = emptyMap()
        recent.clear()
        watchedKnown = false
        saved = emptyMap()
        savedFor = -1
        savedText = ""
        androidx.compose.runtime.snapshots.Snapshot.withMutableSnapshot { version++ }
    }

    /** The show a card counts for: with shuffle on its episode is a random one, so everything new counts, not only what follows it. */
    fun whole(item: ContinueWatchingItem.NextUp): NextUpInfo =
        if (NuvioCFeatures.NEW_COUNT_124 && item.shufflePlayback) item.info.copy(season = 0, episode = 0) else item.info

    /** New episodes of [i], or 0 when there is nothing to say beyond today's words. */
    fun of(i: NextUpInfo): Int {
        if (NuvioCFeatures.NEW_COUNT_124) return of124(i)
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
