package com.nuvio.tv.data.nuvioc

// [fork] Nuvio C round 120 QUEUE_120 / AUTO_SKIP_KEPT_120, round 128 QUEUE_KEPT_128: the queue and the player's Auto skip
// intro choice. Both belong to the title they were made in (for a show, the show), under every id it goes by. Each title keeps
// its own, whatever is played in between; they go when the title is removed from Continue Watching. Per profile; they travel
// with the profile's Nuvio C settings (NuvioCCloudSettings), and for each title the one changed last wins.

import android.content.Context
import androidx.core.content.edit
import com.nuvio.tv.NuvioCFeatures
import com.nuvio.tv.core.nuvioc.NuvioCActiveProfile
import com.nuvio.tv.core.nuvioc.NuvioCIntroSaved
import com.nuvio.tv.core.nuvioc.NuvioCQueueItem
import com.nuvio.tv.core.nuvioc.NuvioCQueueRules
import com.nuvio.tv.core.nuvioc.NuvioCQueueSaved
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

object NuvioCQueue {
    const val PREFS = "nuvio_c_queue"
    private val Q = NuvioCQueueRules.queues
    private val I = NuvioCQueueRules.intros
    /** Every change, so an open player reads again. */
    private val _turn = MutableStateFlow(0)
    val turn: StateFlow<Int> = _turn.asStateFlow()
    /** While a player is open another TV's copy waits, so nothing changes under your hands. */
    @Volatile private var inPlayer = false
    /** Profile, queues, choices. */
    private var waiting: Triple<Int, List<NuvioCQueueSaved>, List<NuvioCIntroSaved>>? = null
    /** For Diagnostics: the last queue that was emptied, and why. */
    @Volatile var lastCleared: String? = null
        private set

    private fun prefs(context: Context) = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
    private fun queueKey(p: Int) = "p$p:queues"
    private fun introKey(p: Int) = "p$p:intros"
    // up to round 127 there was one queue and one choice; each reads as a shelf with one title on it
    private fun oldQueueKey(p: Int) = "p$p:queue"
    private fun oldIntroKey(p: Int) = "p$p:intro"

    /** As last read, per profile: the player asks on every position update. */
    private val readQ = ConcurrentHashMap<Int, List<NuvioCQueueSaved>>()
    private val readI = ConcurrentHashMap<Int, List<NuvioCIntroSaved>>()
    private fun queues(context: Context, p: Int = NuvioCActiveProfile.id()): List<NuvioCQueueSaved> =
        readQ.getOrPut(p) { prefs(context).let { Q.decode(it.getString(queueKey(p), null) ?: it.getString(oldQueueKey(p), null)) } }
    private fun intros(context: Context, p: Int = NuvioCActiveProfile.id()): List<NuvioCIntroSaved> =
        readI.getOrPut(p) { prefs(context).let { I.decode(it.getString(introKey(p), null) ?: it.getString(oldIntroKey(p), null)) } }

    @Synchronized private fun keepQueues(context: Context, all: List<NuvioCQueueSaved>, p: Int = NuvioCActiveProfile.id()) {
        if (all == queues(context, p)) return
        val text = Q.encode(all)
        prefs(context).edit { putString(queueKey(p), text); remove(oldQueueKey(p)) }
        readQ[p] = Q.decode(text)
        _turn.value++
    }
    @Synchronized private fun keepIntros(context: Context, all: List<NuvioCIntroSaved>, p: Int = NuvioCActiveProfile.id()) {
        if (all == intros(context, p)) return
        val text = I.encode(all)
        prefs(context).edit { putString(introKey(p), text); remove(oldIntroKey(p)) }
        readI[p] = I.decode(text)
        _turn.value++
    }

    /** The line of the title known by any of [ids]. */
    fun items(context: Context, ids: Set<String>): List<NuvioCQueueItem> = Q.find(queues(context), ids)?.items.orEmpty()

    /** Whether there is nothing in line for any title. */
    fun empty(context: Context): Boolean = queues(context).none { it.live }

    fun set(context: Context, ids: Set<String>, items: List<NuvioCQueueItem>) {
        val owner = ids.firstOrNull() ?: return
        keepQueues(context, Q.put(queues(context), NuvioCQueueSaved(owner, System.currentTimeMillis(), items.take(NuvioCQueueRules.MAX), ids - owner)))
    }

    fun introFor(context: Context, ids: Set<String>): Boolean? = I.find(intros(context), ids)?.on

    fun setIntro(context: Context, ids: Set<String>, on: Boolean) {
        val owner = ids.firstOrNull() ?: return
        keepIntros(context, I.put(intros(context), NuvioCIntroSaved(owner, System.currentTimeMillis(), on, ids - owner)))
    }

    /** The title on screen turned out to go by more ids: what is kept with it learns them. The panels look again. */
    fun learn(context: Context, ids: Set<String>) {
        Q.find(queues(context), ids)?.let { q -> if (!q.ids.containsAll(ids)) keepQueues(context, Q.put(queues(context), q.copy(names = q.names + ids - q.owner))) }
        I.find(intros(context), ids)?.let { i -> if (!i.ids.containsAll(ids)) keepIntros(context, I.put(intros(context), i.copy(names = i.names + ids - i.owner))) }
        _turn.value++
    }

    /** [next] starts from the line: the rest goes along with it, before what it had of its own; so does Auto skip intro. */
    fun movedOn(context: Context, ids: Set<String>, next: NuvioCQueueItem) {
        val now = System.currentTimeMillis()
        val to = setOf(next.id)
        Q.find(queues(context), ids)?.takeIf { it.live }?.let { q ->
            val left = Q.put(queues(context), q.copy(at = now, items = emptyList()))
            val own = Q.find(left, to)
            val rest = (q.items + own?.items.orEmpty()).distinctBy { it.key }.filterNot { it.key == next.key }.take(NuvioCQueueRules.MAX)
            keepQueues(context, if (rest.isEmpty() && own == null) left else Q.put(left, NuvioCQueueSaved(next.id, now, rest)))
        }
        I.find(intros(context), ids)?.on?.let { on -> keepIntros(context, I.put(intros(context), NuvioCIntroSaved(next.id, now, on))) }
    }

    /** The title known by [ids] has played for a minute: this episode is no longer in its line. Other titles keep theirs. */
    fun playedAMinute(context: Context, ids: Set<String>, season: Int? = null, episode: Int? = null) {
        val now = System.currentTimeMillis()
        Q.find(queues(context), ids)?.let { q ->
            val rest = NuvioCQueueRules.without(q.items, ids, season, episode)
            if (rest.size != q.items.size) keepQueues(context, Q.put(queues(context), q.copy(at = now, items = rest)))
        }
        if (NuvioCFeatures.QUEUE_KEPT_128) return
        fun other(k: com.nuvio.tv.core.nuvioc.NuvioCKept) = k.live && k.ids.none { it in ids }
        keepQueues(context, queues(context).map { if (other(it)) it.copy(at = now, items = emptyList()) else it })
        keepIntros(context, intros(context).map { if (other(it)) it.copy(at = now, on = null) else it })
    }

    /** Taken out of Continue Watching. */
    fun removedTitle(context: Context, id: String) {
        val now = System.currentTimeMillis()
        Q.find(queues(context), setOf(id))?.takeIf { it.live }?.let {
            keepQueues(context, Q.put(queues(context), it.copy(at = now, items = emptyList())))
            lastCleared = "$id: removed from Continue Watching"
        }
        I.find(intros(context), setOf(id))?.takeIf { it.live }?.let { keepIntros(context, I.put(intros(context), it.copy(at = now, on = null))) }
    }

    /** For Diagnostics. */
    fun report(context: Context): String =
        listOfNotNull("${queues(context).count { it.live }} kept", lastCleared?.let { "last cleared $it" }).joinToString("; ")

    // ---- the profile's synced settings ----

    /** With the copy that waits counted in, so an open player never sends its older one over it. */
    @Synchronized fun queueEncoded(context: Context, p: Int): String = Q.encode(Q.merge(queues(context, p), waiting?.takeIf { it.first == p }?.second.orEmpty()))
    @Synchronized fun introEncoded(context: Context, p: Int): String = I.encode(I.merge(intros(context, p), waiting?.takeIf { it.first == p }?.third.orEmpty()))

    /** What the profile's settings hold; a copy from before round 128 has one title and reads the same way. */
    fun applySynced(context: Context, p: Int, queue: String?, intro: String?) = takeIn(context, p, Q.decode(queue), I.decode(intro))

    @Synchronized private fun takeIn(context: Context, p: Int, queue: List<NuvioCQueueSaved>, intro: List<NuvioCIntroSaved>) {
        if (inPlayer) {
            val w = waiting?.takeIf { it.first == p }
            waiting = Triple(p, Q.merge(w?.second.orEmpty(), queue), I.merge(w?.third.orEmpty(), intro))
            return
        }
        if (queue.isNotEmpty()) keepQueues(context, Q.merge(queues(context, p), queue), p)
        if (intro.isNotEmpty()) keepIntros(context, I.merge(intros(context, p), intro), p)
    }

    fun playerOpen() { inPlayer = true }
    @Synchronized fun playerClosed(context: Context) {
        inPlayer = false
        val w = waiting ?: return
        waiting = null
        takeIn(context, w.first, w.second, w.third)
    }
}
