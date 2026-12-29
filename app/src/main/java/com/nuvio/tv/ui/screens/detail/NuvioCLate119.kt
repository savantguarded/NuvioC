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
