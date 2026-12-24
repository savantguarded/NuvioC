package com.nuvio.tv.ui.screens.detail

// [fork] Nuvio C round 119 DETAILS_PARTS_119 / DETAILS_TRACE_119. What arrives after a details page has opened (ratings, reviews,
// watched marks, more like this) reaches the part that shows it by itself: read inside a row, it redraws that row. As
// parameters of the page they redrew the whole page each time. The trace notes the slowest frame of a visit and what had just come in.

import android.os.SystemClock
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import com.nuvio.tv.NuvioCFeatures
import kotlinx.coroutines.flow.StateFlow

@Stable
internal class NuvioCLate119(private val ui: State<MetaDetailsUiState>) {
    val mdbListRatings by derivedStateOf { ui.value.mdbListRatings }
    val mdbPending by derivedStateOf { ui.value.nuvioCMdbPending }
    val tmdbRating by derivedStateOf { ui.value.tmdbRating }
    val tagline by derivedStateOf { ui.value.nuvioCTagline }
    val relatedWatchedStatus by derivedStateOf { ui.value.relatedWatchedStatus }
    val isEpisodeRatingsLoading by derivedStateOf { ui.value.isEpisodeRatingsLoading }
    val episodeRatingsError by derivedStateOf { ui.value.episodeRatingsError }
    val moreLikeThis by derivedStateOf { ui.value.moreLikeThis }
    val hasMoreLikeThis by derivedStateOf { ui.value.moreLikeThis.isNotEmpty() }
    val comments by derivedStateOf { ui.value.comments }
    val canLoadMoreComments by derivedStateOf { ui.value.let { it.commentsCurrentPage in 1 until it.commentsPageCount } }
    val isCommentsLoading by derivedStateOf { ui.value.isCommentsLoading }
    val isCommentsLoadingMore by derivedStateOf { ui.value.isCommentsLoadingMore }
    val commentsError by derivedStateOf { ui.value.commentsError }
    val selectedCommentIndex by derivedStateOf { ui.value.let { s -> s.selectedComment?.let { review -> s.comments.indexOfFirst { it.id == review.id } } ?: -1 } }

    /** With the switch off the page reads everything at its top, as it always did. */
    fun all() {
        mdbListRatings; mdbPending; tmdbRating; tagline; relatedWatchedStatus; isEpisodeRatingsLoading; episodeRatingsError; moreLikeThis
        comments; canLoadMoreComments; isCommentsLoading; isCommentsLoadingMore; commentsError; selectedCommentIndex
    }
}

/** Settings, Diagnostics: one line about the last details page. */
object NuvioCDetailsTrace119 {
    private const val SLOW_MS = 34L
    private const val JUST_NOW_MS = 220L

    @Volatile private var on = false
    private var name = ""
    private var worst = 0L
    private var worstWith = ""
    private var slow = 0
    private var frames = 0
    private val news = ArrayDeque<Pair<Long, String>>()

    /** Null until a details page was open. */
    @Volatile var last: String? = null
        private set

    @Synchronized internal fun open() { name = ""; worst = 0; worstWith = ""; slow = 0; frames = 0; news.clear(); on = true }
    @Synchronized internal fun named(title: String) { name = title }

    @Synchronized internal fun came(what: String) {
        news.addLast(SystemClock.uptimeMillis() to what)
        while (news.size > 12) news.removeFirst()
    }

    /** Every drawn frame, from JankStats; costs one check while no details page is open. */
    fun frame(nanos: Long) {
        if (!on) return
        val ms = nanos / 1_000_000
        synchronized(this) {
            frames++
            if (ms >= SLOW_MS) slow++
            if (ms > worst) {
                worst = ms
                val from = SystemClock.uptimeMillis() - ms - JUST_NOW_MS
                worstWith = news.filter { it.first >= from }.map { it.second }.distinct().joinToString(", ")
            }
        }
    }

    @Synchronized internal fun close() {
        on = false
        if (frames > 0) last = line(name, worst, worstWith, slow, frames)
    }

    internal fun line(name: String, worst: Long, with: String, slow: Int, frames: Int): String =
        (if (name.isEmpty()) "" else "$name: ") + "slowest frame $worst ms" + (if (with.isEmpty()) "" else " as $with came in") + ", $slow of $frames slow"

    /** What differs between two states of the page, in words. */
    internal fun changes(a: MetaDetailsUiState, b: MetaDetailsUiState): List<String> = buildList {
        if (a.meta !== b.meta) add("the title")
        if (a.episodesForSeason !== b.episodesForSeason) add("episodes")
        if (a.mdbListRatings !== b.mdbListRatings || a.tmdbRating != b.tmdbRating) add("ratings")
        if (a.nuvioCTagline != b.nuvioCTagline) add("the tagline")
        if (a.moreLikeThis !== b.moreLikeThis) add("more like this")
        if (a.collection !== b.collection) add("the collection")
        if (a.comments !== b.comments) add("reviews")
        if (a.episodeImdbRatings !== b.episodeImdbRatings) add("episode ratings")
        if (a.trailerUrl != b.trailerUrl) add("the trailer")
        if (a.isBackgroundTrailerPlaying != b.isBackgroundTrailerPlaying) add("the trailer's start")
        if (a.episodeProgressMap !== b.episodeProgressMap || a.watchedEpisodes !== b.watchedEpisodes || a.relatedWatchedStatus !== b.relatedWatchedStatus || a.nextToWatch != b.nextToWatch) add("watched marks")
        if (a.isInLibrary != b.isInLibrary) add("the library mark")
    }
}

@Composable
internal fun NuvioCDetailsWatch119(state: StateFlow<MetaDetailsUiState>) {
    if (!NuvioCFeatures.DETAILS_TRACE_119) return
    DisposableEffect(state) { NuvioCDetailsTrace119.open(); onDispose { NuvioCDetailsTrace119.close() } }
    LaunchedEffect(state) {
        var before = state.value
        before.meta?.let { NuvioCDetailsTrace119.named(it.name) }
        state.collect { now ->
            NuvioCDetailsTrace119.changes(before, now).forEach(NuvioCDetailsTrace119::came)
            if (now.meta !== before.meta) now.meta?.let { NuvioCDetailsTrace119.named(it.name) }
            before = now
        }
    }
    LaunchedEffect(state) { NuvioCDetailInfoStore.current.collect { if (it?.loaded == true) NuvioCDetailsTrace119.came("Information") } }
}
