package com.nuvio.tv.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.History
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Icon
import androidx.tv.material3.Text
import com.nuvio.tv.ui.theme.NuvioTheme

// [fork] Nuvio C round 80 STREAM_MARK_TAB_80 (option B, chat mockups 2026-12-11): "Last played" / "Same release"
// as a filled accent pill in the stream card's top-right corner, in the stream list and the player's Sources.

private val InkOnAccent = Color(0xFF0A1E30)

@Composable
fun NuvioCStreamMarkTab80(text: String, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(NuvioTheme.focusRing.solidColor)
            .padding(start = 9.dp, end = 11.dp, top = 3.dp, bottom = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Icon(Icons.Rounded.History, contentDescription = null, tint = InkOnAccent, modifier = Modifier.size(13.dp))
        Text(text, fontSize = 11.sp, lineHeight = 14.sp, fontWeight = FontWeight.SemiBold, color = InkOnAccent, maxLines = 1, softWrap = false)
    }
}

/** [fork] round 116 PLAYING_CORNER_116: the source playing now: three small bars and the word, no box. */
@Composable
fun NuvioCPlayingMark116(text: String, modifier: Modifier = Modifier) {
    val color = NuvioTheme.focusRing.solidColor
    Row(modifier = modifier.padding(end = 2.dp, bottom = 3.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        androidx.compose.foundation.Canvas(Modifier.size(12.dp)) {
            val w = size.width / 4f
            listOf(0.6f, 1f, 0.75f).forEachIndexed { i, h ->
                drawRoundRect(
                    color, androidx.compose.ui.geometry.Offset(i * w * 1.5f, size.height * (1f - h)),
                    androidx.compose.ui.geometry.Size(w, size.height * h), androidx.compose.ui.geometry.CornerRadius(w / 3f)
                )
            }
        }
        Text(text, fontSize = 12.sp, lineHeight = 15.sp, fontWeight = FontWeight.SemiBold, color = color, maxLines = 1, softWrap = false)
    }
}
