package com.nuvio.tv.data.nuvioc

// [fork] Nuvio C round 120 QUEUE_120 / AUTO_SKIP_KEPT_120: the queue and the player's Auto skip intro choice. Both belong to the
// title they were made in (for a show, the show): there again when it is resumed, gone when the title is removed from
// Continue Watching or something else has played for a minute. One of each per profile; they travel with the profile's
// Nuvio C settings (NuvioCCloudSettings) and the one changed last wins.

import android.content.Context
import androidx.core.content.edit
import com.nuvio.tv.core.nuvioc.NuvioCActiveProfile
import com.nuvio.tv.core.nuvioc.NuvioCIntroSaved
import com.nuvio.tv.core.nuvioc.NuvioCQueueItem
import com.nuvio.tv.core.nuvioc.NuvioCQueueRules
import com.nuvio.tv.core.nuvioc.NuvioCQueueSaved
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

object NuvioCQueue {
    const val PREFS = "nuvio_c_queue"
    /** Every change, so an open player reads again. */
    private val _turn = MutableStateFlow(0)
    val turn: StateFlow<Int> = _turn.asStateFlow()
    /** While a player is open another TV's copy waits, so nothing changes under your hands. */
    @Volatile private var inPlayer = false
    private var waiting: Triple<Int, String?, String?>? = null

    private fun prefs(context: Context) = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
    private fun queueKey(p: Int) = "p$p:queue"
    private fun introKey(p: Int) = "p$p:intro"

    /** The line as last read, per profile: the player asks on every position update. */
    private val read = java.util.concurrent.ConcurrentHashMap<Int, java.util.Optional<NuvioCQueueSaved>>()
    private fun saved(context: Context, p: Int = NuvioCActiveProfile.id()): NuvioCQueueSaved? =
        read.getOrPut(p) { java.util.Optional.ofNullable(NuvioCQueueRules.decode(prefs(context).getString(queueKey(p), null))) }.orElse(null)
    private fun intro(context: Context, p: Int = NuvioCActiveProfile.id()) = NuvioCQueueRules.decodeIntro(prefs(context).getString(introKey(p), null))

    @Synchronized private fun put(context: Context, q: NuvioCQueueSaved, p: Int = NuvioCActiveProfile.id()) {
        val text = NuvioCQueueRules.encode(q)
        prefs(context).edit { putString(queueKey(p), text) }
        read[p] = java.util.Optional.ofNullable(NuvioCQueueRules.decode(text))
        _turn.value++
    }
    @Synchronized private fun put(context: Context, i: NuvioCIntroSaved, p: Int = NuvioCActiveProfile.id()) {
        prefs(context).edit { putString(introKey(p), NuvioCQueueRules.encodeIntro(i)) }
        _turn.value++
    }

    /** The line of the title known by any of [ids]. */
    fun items(context: Context, ids: Set<String>): List<NuvioCQueueItem> = saved(context)?.takeIf { it.owner in ids }?.items.orEmpty()

    /** Whether there is nothing in line for any title. */
    fun empty(context: Context): Boolean = saved(context)?.items.isNullOrEmpty()

    fun set(context: Context, ids: Set<String>, items: List<NuvioCQueueItem>) {
        val owner = ids.firstOrNull() ?: return
        put(context, NuvioCQueueSaved(owner, System.currentTimeMillis(), items.take(NuvioCQueueRules.MAX)))
    }

    fun introFor(context: Context, ids: Set<String>): Boolean? = intro(context)?.takeIf { it.owner in ids }?.on

    fun setIntro(context: Context, ids: Set<String>, on: Boolean) {
        val owner = ids.firstOrNull() ?: return
        put(context, NuvioCIntroSaved(owner, System.currentTimeMillis(), on))
    }

    /** [next] starts from the line: the rest, and Auto skip intro, go along with it. */
    fun movedOn(context: Context, ids: Set<String>, next: NuvioCQueueItem) {
        val now = System.currentTimeMillis()
        saved(context)?.takeIf { it.owner in ids }?.let { q -> put(context, NuvioCQueueSaved(next.id, now, q.items.filterNot { it.key == next.key })) }
        intro(context)?.takeIf { it.owner in ids && it.on != null }?.let { put(context, NuvioCIntroSaved(next.id, now, it.on)) }
    }

    /** The title known by [ids] has played for a minute: what belongs to another one is over. */
    fun playedAMinute(context: Context, ids: Set<String>, season: Int? = null, episode: Int? = null) {
        val now = System.currentTimeMillis()
        saved(context)?.let { q ->
            if (q.owner in ids) {
                val rest = NuvioCQueueRules.without(q.items, ids, season, episode)
                if (rest.size != q.items.size) put(context, q.copy(at = now, items = rest))
                return@let
            }
            if (q.items.isEmpty()) return@let
            // a title out of the line itself, opened from somewhere else: that is moving on too
            val own = q.items.firstOrNull { it.id in ids && (!it.single || (it.season == season && it.episode == episode)) }
            if (own != null) movedOn(context, setOf(q.owner), own) else put(context, NuvioCQueueSaved(q.owner, now, emptyList()))
        }
        intro(context)?.let { i -> if (i.owner !in ids && i.on != null) put(context, NuvioCIntroSaved(i.owner, now, null)) }
    }

    /** Taken out of Continue Watching. */
    fun removedTitle(context: Context, id: String) {
        val now = System.currentTimeMillis()
        saved(context)?.let { if (it.owner == id && it.items.isNotEmpty()) put(context, NuvioCQueueSaved(id, now, emptyList())) }
        intro(context)?.let { if (it.owner == id && it.on != null) put(context, NuvioCIntroSaved(id, now, null)) }
    }

    // ---- the profile's synced settings ----

    /** With the copy that waits counted in, so an open player never sends its older one over it. */
    @Synchronized fun queueEncoded(context: Context, p: Int): String =
        NuvioCQueueRules.encode(NuvioCQueueRules.newer(saved(context, p), waiting?.takeIf { it.first == p }?.let { NuvioCQueueRules.decode(it.second) }))
    @Synchronized fun introEncoded(context: Context, p: Int): String =
        NuvioCQueueRules.encodeIntro(NuvioCQueueRules.newerIntro(intro(context, p), waiting?.takeIf { it.first == p }?.let { NuvioCQueueRules.decodeIntro(it.third) }))

    @Synchronized fun applySynced(context: Context, p: Int, queue: String?, intro: String?) {
        if (inPlayer) { waiting = Triple(p, queue ?: waiting?.takeIf { it.first == p }?.second, intro ?: waiting?.takeIf { it.first == p }?.third); return }
        val q = saved(context, p)
        NuvioCQueueRules.newer(q, NuvioCQueueRules.decode(queue))?.let { if (it != q) put(context, it, p) }
        val i = intro(context, p)
        NuvioCQueueRules.newerIntro(i, NuvioCQueueRules.decodeIntro(intro))?.let { if (it != i) put(context, it, p) }
    }

    fun playerOpen() { inPlayer = true }
    fun playerClosed(context: Context) {
        inPlayer = false
        val w = waiting ?: return
        waiting = null
        applySynced(context, w.first, w.second, w.third)
    }
}
