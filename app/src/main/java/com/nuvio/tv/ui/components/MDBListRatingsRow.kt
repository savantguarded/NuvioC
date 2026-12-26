package com.nuvio.tv.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import com.nuvio.tv.R
import com.nuvio.tv.domain.model.MDBListRatings
import com.nuvio.tv.domain.model.MDBListSettings
import com.nuvio.tv.domain.model.RottenTomatoesStatus
import com.nuvio.tv.ui.theme.NuvioTheme
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.sp

@Composable
fun MDBListRatingsRow(
    ratings: MDBListRatings,
    modifier: Modifier = Modifier,
    maxItems: Int = Int.MAX_VALUE,
    order: List<String> = MDBListSettings.DEFAULT_RATING_ORDER,
    iconSize: Dp = NuvioTheme.spacing.xl,
    fitOneLine: Boolean = false, // [fork] round 38 roulette_ratings_all: one line, as many whole badges as fit
    nuvioCV62: Boolean = false, // [fork] round 62 ratings_row_v62 (details hero): even icons, tabular digits, TMDB whole, 16 dp gaps
    nuvioCSmall: Boolean = false // [fork] round 123: beside the buttons: 14 dp marks, 11 sp, 12 dp gaps
) {
    // [fork] round 65 ratings_line_everywhere: every ratings line (Home hero, Featured, Roulette, OSD About, loading,
    // post-play) uses the details hero's round 62 look
    val nuvioCV62 = nuvioCV62 || com.nuvio.tv.NuvioCFeatures.RATINGS_LINE_EVERYWHERE
    val orderedProviders = remember(ratings, maxItems, order) {
        order.filter { provider -> getRatingValue(ratings, provider) != null }
            .take(maxItems)
    }

    if (fitOneLine) {
        NuvioCFitOneLine(modifier = modifier, gap = if (nuvioCV62) 16.dp else 14.dp) {
            orderedProviders.forEach { provider ->
                val rating = getRatingValue(ratings, provider) ?: return@forEach
                RatingBadge(provider = provider, rating = rating, ratings = ratings, iconSize = iconSize, nuvioCV62 = nuvioCV62)
            }
        }
        return
    }

    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(if (nuvioCSmall) 12.dp else if (nuvioCV62) 16.dp else 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        orderedProviders.forEach { provider ->
            val rating = getRatingValue(ratings, provider) ?: return@forEach
            RatingBadge(provider = provider, rating = rating, ratings = ratings, iconSize = iconSize, nuvioCV62 = nuvioCV62, nuvioCSmall = nuvioCSmall)
        }
    }
}

/**
 * [fork] round 38: a single line that never wraps. Children keep their natural width and are placed in order while
 * they fit whole; the first one that would overflow, and everything after it, is left out (no half-cut badges).
 */
@Composable
private fun NuvioCFitOneLine(modifier: Modifier, gap: Dp, content: @Composable () -> Unit) {
    androidx.compose.ui.layout.Layout(content = content, modifier = modifier) { measurables, constraints ->
        val gapPx = gap.roundToPx()
        val loose = androidx.compose.ui.unit.Constraints(maxHeight = constraints.maxHeight)
        val maxW = constraints.maxWidth
        val placed = ArrayList<androidx.compose.ui.layout.Placeable>(measurables.size)
        var used = 0
        for (m in measurables) {
            val p = m.measure(loose)
            val next = if (placed.isEmpty()) p.width else used + gapPx + p.width
            if (maxW != androidx.compose.ui.unit.Constraints.Infinity && next > maxW) break
            placed += p
            used = next
        }
        val height = placed.maxOfOrNull { it.height } ?: 0
        layout(used.coerceAtLeast(constraints.minWidth), height.coerceAtLeast(constraints.minHeight)) {
            var x = 0
            placed.forEach { p ->
                p.placeRelative(x, (height - p.height) / 2)
                x += p.width + gapPx
            }
        }
    }
}

@Composable
private fun RatingBadge(
    provider: String,
    rating: Double,
    ratings: MDBListRatings,
    iconSize: Dp = NuvioTheme.spacing.xl,
    nuvioCV62: Boolean = false,
    nuvioCSmall: Boolean = false // [fork] round 123
) {
    // [fork] round 62: square marks 16 dp, the wide IMDb mark 13 dp tall (26 dp box), so all read the same size
    val squareIconSize = if (nuvioCSmall) 14.dp else if (nuvioCV62) 16.dp else iconSize * 0.75f

    val context = LocalContext.current
    Row(
        horizontalArrangement = Arrangement.spacedBy(if (nuvioCSmall) 4.5.dp else 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        val iconRes = when (provider) {
            "audience" -> when (ratings.audienceStatus) {
                RottenTomatoesStatus.VERIFIED_HOT -> R.drawable.mdblist_audience_verified_hot
                RottenTomatoesStatus.STALE -> R.drawable.mdblist_audience_stale
                else -> R.drawable.mdblist_audience
            }
            "metacritic" -> R.drawable.mdblist_metacritic
            "trakt" -> R.raw.mdblist_trakt
            "imdb" -> R.raw.imdb_logo_2016
            "tmdb" -> R.raw.mdblist_tmdb
            "letterboxd" -> R.raw.mdblist_letterboxd
            "mal" -> R.raw.mdblist_mal
            "tomatoes" -> when (ratings.tomatoesStatus) {
                RottenTomatoesStatus.CERTIFIED_FRESH -> R.raw.mdblist_tomatoes_certified
                RottenTomatoesStatus.ROTTEN -> R.raw.mdblist_tomatoes_rotten
                else -> R.raw.mdblist_tomatoes
            }
            else -> return
        }
        // Every badge goes through Coil, which decodes off the main thread and keeps the icon in memory.
        val model = remember(context, iconRes) {
            ImageRequest.Builder(context)
                .data(iconRes)
                .build()
        }
        AsyncImage(
            model = model,
            contentDescription = null,
            modifier = if (nuvioCSmall && provider == "imdb") Modifier.size(width = 23.dp, height = 11.5.dp) else if (nuvioCV62 && provider == "imdb") Modifier.size(width = 26.dp, height = 13.dp) else Modifier.size(if (provider == "imdb") iconSize else squareIconSize), // [fork] round 62
            contentScale = ContentScale.Fit
        )
        Text(
            text = if (nuvioCV62 && provider == "tmdb") kotlin.math.round(rating).toInt().toString() else formatMDBListRating(provider, rating),
            style = if (nuvioCSmall) MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum", fontSize = 11.sp, lineHeight = 14.sp, letterSpacing = 0.sp) else if (nuvioCV62) MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum") else MaterialTheme.typography.labelMedium,
            color = if (nuvioCSmall) androidx.compose.ui.graphics.Color.White.copy(alpha = 0.82f) else NuvioTheme.extendedColors.textSecondary
        )
    }
}

private fun getRatingValue(ratings: MDBListRatings, provider: String): Double? = when (provider) {
    "trakt" -> ratings.trakt
    "imdb" -> ratings.imdb
    "tmdb" -> ratings.tmdb
    "letterboxd" -> ratings.letterboxd
    "tomatoes" -> ratings.tomatoes
    "audience" -> ratings.audience
    "metacritic" -> ratings.metacritic
    "mal" -> ratings.mal
    else -> null
}

private fun formatMDBListRating(provider: String, rating: Double): String {
    return when (provider) {
        "imdb", "tmdb", "letterboxd" -> String.format("%.1f", rating)
        else -> {
            if (rating % 1.0 == 0.0) rating.toInt().toString() else String.format("%.1f", rating)
        }
    }
}
