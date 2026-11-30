package com.nuvio.tv.core.nuvioc

// [fork] Nuvio C round 69: pure rules shared by the round 69 items, kept here so NuvioCRound69Test can check them
// without Android. Each function names the item it belongs to.

object NuvioCRound69Rules {

    // ---- Item 8 DETAIL_EMPTY_FACTS ----
    /** The details facts line has nothing to draw: no age rating, no genres, no seasons. */
    fun factsEmpty(ageRating: String?, genreCount: Int, seasonCount: Int): Boolean =
        ageRating.isNullOrBlank() && genreCount <= 0 && seasonCount <= 0

    // ---- Item 10 SHUFFLE_SYNC ----
    /**
     * Per-show episode shuffle choices as one stable string: "id\ton\twatched" lines, sorted by id, only shows that
     * differ from the default (off, watched excluded). Ids with a tab or newline are skipped.
     */
    fun encodeShuffle(shows: Map<String, Pair<Boolean, Boolean>>): String =
        shows.filter { (id, v) -> id.isNotBlank() && '\t' !in id && '\n' !in id && (v.first || v.second) }
            .toSortedMap()
            .entries.joinToString("\n") { (id, v) -> "$id\t${if (v.first) 1 else 0}\t${if (v.second) 1 else 0}" }

    fun decodeShuffle(raw: String): Map<String, Pair<Boolean, Boolean>> =
        raw.split('\n').mapNotNull { line ->
            val p = line.split('\t')
            if (p.size != 3 || p[0].isBlank()) null else p[0] to ((p[1] == "1") to (p[2] == "1"))
        }.toMap()

    // ---- Item 16 BAR_TICKS_V69 ----
    /** Centre (px) of bar [i] of [n] bars spread over [width] with [gap] between bars (Arrangement.spacedBy + weight 1). */
    fun barCentre(i: Int, n: Int, width: Float, gap: Float): Float {
        if (n <= 0) return 0f
        val bar = (width - gap * (n - 1)) / n
        return i * (bar + gap) + bar / 2f
    }

    /**
     * Which tick labels to draw. All labels present: every Nth bar from the first, N the smallest step that keeps
     * neighbours [minGap] apart. Some labels blank (the caller already picked them): those, dropping any that would
     * touch the one kept before it. Labels are never clamped inwards, so the first and last sit on their bars' centres.
     */
    fun visibleTicks(widths: List<Float>, n: Int, width: Float, gap: Float, minGap: Float): List<Int> {
        if (n <= 0 || widths.size != n) return emptyList()
        val present = (0 until n).filter { widths[it] > 0f }
        if (present.isEmpty()) return emptyList()
        val slot = (width - gap * (n - 1)) / n + gap
        if (present.size == n) {
            val maxW = widths.max()
            var step = 1
            while (step < n && step * slot < maxW + minGap) step++
            return (0 until n step step).toList()
        }
        val kept = mutableListOf<Int>()
        var lastRight = Float.NEGATIVE_INFINITY
        present.forEach { i ->
            val c = barCentre(i, n, width, gap)
            val left = c - widths[i] / 2f
            if (left >= lastRight + minGap) { kept += i; lastRight = c + widths[i] / 2f }
        }
        return kept
    }

    // ---- Item 22 ASPECT_TOP ----
    /** How far a centred picture of [pictureHeight] moves up to sit at the top of a [screenHeight] view (0 when it already fills it). */
    fun topShift(screenHeight: Float, pictureHeight: Float): Float = ((screenHeight - pictureHeight) / 2f).coerceAtLeast(0f)

    /** mpv's video-zoom (log2 of the scale) for a Top mode: 0 for Fit (Top), log2(1.15) for Fill (Top). */
    fun mpvZoom(fill: Boolean): Double = if (fill) kotlin.math.ln(1.15) / kotlin.math.ln(2.0) else 0.0

    // ---- Item 5 FOCUS_RETURN_V69 ----
    /** Time budget for a focus restore after a return (keep asking every frame until it lands). */
    const val RESTORE_BUDGET_MS = 3_000L
    /** The late player release waits at most this long for the restore. */
    const val RELEASE_MAX_WAIT_MS = 1_500L

    fun keepTrying(startedMs: Long, nowMs: Long): Boolean = nowMs - startedMs < RESTORE_BUDGET_MS

    /** Release the stopped player now: the restore landed, or 1.5 s have passed since Back. */
    fun releaseNow(exitMs: Long, nowMs: Long, landed: Boolean): Boolean = landed || nowMs - exitMs >= RELEASE_MAX_WAIT_MS

    /** Of the cards on screen, the one nearest [index]; null when none are. */
    fun nearestVisible(index: Int, visible: List<Int>): Int? = visible.minByOrNull { kotlin.math.abs(it - index) }

    /** Where a cast-row restore lands: [lazyIndex] in the row (leading cards, a divider when both lists show, cast). */
    data class CastTarget(val lazyIndex: Int, val leading: Boolean, val listIndex: Int)

    /**
     * The cast card to return to after a filmography. Person in the leading (crew) list or the cast list: that card.
     * Gone from both: the first cast card (or the first leading card when there is no cast). Nothing at all: null.
     */
    fun castRestoreTarget(leadingIndex: Int, castIndex: Int, leadingSize: Int, castSize: Int): CastTarget? {
        val castStart = leadingSize + if (leadingSize > 0 && castSize > 0) 1 else 0
        return when {
            leadingIndex in 0 until leadingSize -> CastTarget(leadingIndex, true, leadingIndex)
            castIndex in 0 until castSize -> CastTarget(castStart + castIndex, false, castIndex)
            castSize > 0 -> CastTarget(castStart, false, 0)
            leadingSize > 0 -> CastTarget(0, true, 0)
            else -> null
        }
    }

    // ---- Item 11 SUB_SYNC_PILL ----
    enum class SubSyncPhase { SYNCING, SYNCED, FAILED }

    /** "Syncing…" waits this long: 1.5 s the first time for a subtitle, 5 s for a re-check (quiet unless slow). */
    fun syncingQuietMs(alreadyAnnounced: Boolean): Long = if (alreadyAnnounced) 5_000L else 1_500L

    /** A result shows the first time for a subtitle, or after a re-check whose "Syncing…" was showing. */
    fun announceResult(alreadyAnnounced: Boolean, syncingWasShown: Boolean): Boolean = !alreadyAnnounced || syncingWasShown

    /** How long a result stays on screen (counted only while the corner is free). */
    fun resultMs(phase: SubSyncPhase): Long = when (phase) {
        SubSyncPhase.SYNCED -> 2_500L
        SubSyncPhase.FAILED -> 3_000L
        SubSyncPhase.SYNCING -> 0L
    }

    // ---- Item 21 SIDEBAR_FADE ----
    /** The fade's stops: (share of the screen width, alpha of the page colour). Clear by 48%. */
    val FADE_STOPS: List<Pair<Float, Float>> = listOf(0f to 0.94f, 0.18f to 0.88f, 0.30f to 0.62f, 0.40f to 0.25f, 0.48f to 0f)
    const val FADE_LAYER_IN_MS = 200
    const val FADE_ITEM_IN_MS = 200
    const val FADE_STAGGER_MS = 15
    const val FADE_ITEMS_OUT_MS = 120
    const val FADE_LAYER_OUT_DELAY_MS = 40L
    const val FADE_LAYER_OUT_MS = 150

    /** The open timeline: the last item starts [FADE_STAGGER_MS] x (n - 1) in and takes [FADE_ITEM_IN_MS]. */
    fun fadeOpenTotalMs(items: Int): Int = FADE_ITEM_IN_MS + FADE_STAGGER_MS * (items - 1).coerceAtLeast(0)

    /** How far item [index] has come in (0..1): its own eased 200 ms after its stagger, times what the close left. */
    fun fadeItemProgress(index: Int, openClockMs: Float, closeProgress: Float): Float {
        val t = ((openClockMs - FADE_STAGGER_MS * index) / FADE_ITEM_IN_MS).coerceIn(0f, 1f)
        val eased = 1f - (1f - t) * (1f - t) * (1f - t) // ease-out
        return eased * (1f - closeProgress.coerceIn(0f, 1f))
    }

    /** Top of row [slot] in the cluster; Settings ([settingsSlot]) sits one gap further down. */
    fun fadeSlotY(slot: Int, settingsSlot: Int, rowPx: Float, gapPx: Float): Float =
        slot * rowPx + if (settingsSlot >= 0 && slot >= settingsSlot) gapPx else 0f
}
