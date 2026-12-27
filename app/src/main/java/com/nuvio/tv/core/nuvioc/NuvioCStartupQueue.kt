package com.nuvio.tv.core.nuvioc

import com.nuvio.tv.NuvioCFeatures
import com.nuvio.tv.core.NuvioCPlayback
import kotlin.coroutines.AbstractCoroutineContextElement
import kotlin.coroutines.CoroutineContext
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

/**
 * [fork] Nuvio C round 50 `startup_job_queue`: the TCL's first minutes after a cold start were one long burst of
 * background work (watch-progress merge, calendar refresh, ratings for every Continue Watching show, the Taste
 * refresh) all competing with Home. Background jobs that are not needed to draw Home now line up here: each waits
 * until the start-up screen has gone and Home settled, then for its own delay, then for any film to stop, and then
 * takes its turn alone. Continue Watching itself is never queued: only the extras (episode ratings) are.
 */
object NuvioCStartupQueue {
    private val released = CompletableDeferred<Unit>()
    private val turn = Mutex()
    private val cards = Mutex()

    /** Home has settled: queued jobs may start. Called once by MainActivity; later calls do nothing. */
    fun release() { released.complete(Unit) }

    /**
     * Runs [block] in its turn. [afterMs] is the wait after the release. If the release never comes (an unusual
     * start path) the job runs after [maxWaitMs] anyway, so nothing is lost, only delayed.
     * [forCards]: Continue Watching's lookups, one at a time among themselves only.
     */
    suspend fun <T> inTurn(afterMs: Long = 0L, maxWaitMs: Long = 45_000L, forCards: Boolean = false, block: suspend () -> T): T {
        if (!NuvioCFeatures.STARTUP_JOB_QUEUE) return block()
        if (currentCoroutineContext()[Turn] != null) return block() // round 127: a job that already has its turn; asking again would wait for itself forever and hold up everyone behind it
        withTimeoutOrNull(maxWaitMs) { released.await() }
        if (afterMs > 0L) delay(afterMs)
        NuvioCPlayback.state.first { !it }
        // round 127 CW_OWN_LANE_127: a card waits for its rating before it shows its synopsis, so it must not stand behind Concierge
        return (if (forCards && NuvioCFeatures.CW_OWN_LANE_127) cards else turn).withLock { withContext(Turn()) { block() } }
    }

    /** Marks a coroutine whose job has its turn. */
    private class Turn : AbstractCoroutineContextElement(Turn) { companion object Key : CoroutineContext.Key<Turn> }
}
