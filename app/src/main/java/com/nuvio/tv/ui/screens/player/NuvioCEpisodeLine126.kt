package com.nuvio.tv.ui.screens.player

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.nuvio.tv.ui.components.NuvioCImdbRating
import com.nuvio.tv.ui.theme.NuvioTheme

/** [fork] round 126 EPISODE_LINE_126: date, length and rating of an episode in the player's Episodes panel: one size, one colour, a dot with even room between them. */
@Composable
internal fun NuvioCEpisodeLine126(date: String?, length: String?, rating: String?, ink: Color?, card: Boolean) {
    val parts = listOfNotNull(date?.ifBlank { null }, length)
    if (parts.isEmpty() && rating == null) return
    val style = MaterialTheme.typography.bodySmall.let { if (card) it.copy(fontSize = NuvioCPanels70.DETAIL_SP, lineHeight = 14.sp, letterSpacing = 0.sp) else it }
    val color = ink?.copy(alpha = 0.6f) ?: NuvioTheme.extendedColors.textTertiary
    Row(verticalAlignment = Alignment.CenterVertically) {
        parts.forEachIndexed { i, part ->
            if (i > 0) Dot(color)
            // the length and the rating always stand whole; a long date gives way
            Text(part, style = style, color = color, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis, modifier = if (part == date) Modifier.weight(1f, fill = false) else Modifier)
        }
        if (rating != null) {
            if (parts.isNotEmpty()) Dot(color)
            NuvioCImdbRating(rating, textStyle = style, textColor = color, markHeight = if (card) 10.dp else 12.dp)
        }
    }
}

@Composable
private fun Dot(color: Color) = Box(Modifier.padding(horizontal = 7.dp).size(3.dp).background(color, CircleShape))
