package com.nuvio.tv.core.nuvioc

import android.os.SystemClock
import com.nuvio.tv.NuvioCFeatures
import com.nuvio.tv.core.NuvioCInput
import kotlinx.coroutines.delay

/**
 * [fork] Nuvio C round 112 DETAIL_STILL_112: a turn to change what the details page shows. Whatever was loaded waits here
 * until the page stands still, then the results come in one at a time, the row that is on screen first. Main thread only.
 */
object NuvioCStill112 {
    const val MORE = "more"
    const val COLLECTION = "collection"
    const val COMMENTS = "comments"
    private const val LOOK_MS = 40L
    private const val GIVE_UP_MS = 12_000L

    /** Names of the rows on screen now; set by the page while it shows. */
    var onScreen: () -> Set<String> = { emptySet() }
    private val waiting = ArrayList<String>()
    private var lastAt = 0L

    /** Returns when [name] may be drawn. Never longer than 12 s. */
    suspend fun turn(name: String) {
        if (!NuvioCFeatures.DETAIL_STILL_112) return
        val from = SystemClock.uptimeMillis()
        var waited = 0L // counted too, so it ends even where the clock stands still (unit tests)
        waiting += name
        try {
            while (true) {
                val now = SystemClock.uptimeMillis()
                if (maxOf(now - from, waited) > GIVE_UP_MS || NuvioCRound112Rules.mayDraw(
                        moving = NuvioCInput.pageScrolling, stillMs = now - NuvioCInput.pageStoppedAtMs, sinceKeyMs = NuvioCInput.sinceKeyMs(),
                        sinceLastMs = now - lastAt, name = name, waiting = waiting, onScreen = onScreen()
                    )
                ) { lastAt = now; return }
                delay(LOOK_MS)
                waited += LOOK_MS
            }
        } finally { waiting.remove(name) }
    }
}
