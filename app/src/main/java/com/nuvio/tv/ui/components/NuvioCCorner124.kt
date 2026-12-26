package com.nuvio.tv.ui.components

// [fork] Nuvio C round 124 NEW_COUNT_124: the left corner of a Continue Watching card. "+3" = three new episodes to watch,
// in the shape of the tags on the right. With shuffle on it stands beside the shuffle icon, on the same middle line; on
// narrow cards (posters) under it, so it never meets the tag on the right.

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.nuvio.tv.R
import com.nuvio.tv.ui.theme.NuvioTheme

@Composable
internal fun NuvioCCorner124(shuffled: Boolean, plus: Int, stacked: Boolean, modifier: Modifier = Modifier) {
    val gap = NuvioTheme.spacing.sm
    when {
        plus < 2 -> if (shuffled) EpisodeShuffleBadge(modifier)
        !shuffled -> Plus124(plus, modifier.padding(gap))
        stacked -> Column(modifier) {
            EpisodeShuffleBadge()
            Plus124(plus, Modifier.padding(start = gap))
        }
        else -> Row(modifier, verticalAlignment = Alignment.CenterVertically) {
            EpisodeShuffleBadge() // it brings its own 8 dp all round
            Plus124(plus)
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun Plus124(count: Int, modifier: Modifier = Modifier) {
    val said = stringResource(R.string.nuvio_c_cw113_line, count)
    Text(
        text = "+$count",
        style = MaterialTheme.typography.labelSmall,
        color = NuvioTheme.colors.TextPrimary,
        maxLines = 1,
        modifier = modifier
            .background(NuvioTheme.colors.Background.copy(alpha = 0.8f), RoundedCornerShape(NuvioTheme.radii.xs))
            .padding(horizontal = NuvioTheme.spacing.sm, vertical = NuvioTheme.spacing.xs)
            .semantics { contentDescription = said }
    )
}
