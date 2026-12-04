package com.nuvio.tv.ui.components

// [fork] Nuvio C round 69 BADGES_V69 (board 7): one quality badge look for the details page, the Featured carousel and
// the player: 12 dp tall, outlined (1 dp, 55% white) for everything; only 4K filled (white 90%, dark text). Text 9 sp
// bold caps; Dolby / DTS logos 8 dp inside their outlined box (DTS:X / DTS-HD keep their suffix).

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Text
import com.nuvio.tv.R

object NuvioCBadge69Spec {
    val HEIGHT = 12.dp
    val LOGO = 8.dp
    val BORDER = 1.dp
    const val BORDER_ALPHA = 0.55f
    const val FILL_ALPHA = 0.90f
    const val TEXT_SP = 9f
    val SHAPE = RoundedCornerShape(2.dp)
    val PAD = 3.5.dp
    val DARK = Color(0xFF151515)

    /** Only 4K is filled. Pure, for tests. */
    fun filled(label: String): Boolean = label.equals("4K", ignoreCase = true) || label.equals("2160P", ignoreCase = true)

    /** Logo drawable name for a label, or null for a word badge. Pure, for tests. */
    fun logo(label: String): String? = when {
        label == "DOLBY VISION" -> "dolby_vision"
        label == "ATMOS" -> "dolby_atmos"
        label == "DOLBY DIGITAL" -> "dolby_digital"
        label == "DOLBY DIGITAL PLUS" -> "dolby_digital_plus"
        label.startsWith("DTS") -> "dts"
        else -> null
    }

    fun dtsSuffix(label: String): String? = when (label) {
        "DTS:X" -> ":X"
        "DTS-HD" -> "HD"
        "DTS-HD MA" -> "HD MA"
        else -> null
    }

    fun logoRes(name: String): Int = when (name) {
        "dolby_vision" -> R.drawable.nuvio_c_logo_dolby_vision
        "dolby_atmos" -> R.drawable.nuvio_c_logo_dolby_atmos
        "dolby_digital" -> R.drawable.nuvio_c_logo_dolby_digital
        "dolby_digital_plus" -> R.drawable.nuvio_c_logo_dolby_digital_plus
        else -> R.drawable.nuvio_c_logo_dts
    }
}

/**
 * One badge. [color] is the line's own colour (white on the player, the synopsis colour on the details page); its
 * alpha is multiplied in. [softFill] = the soft see-through fill (the player's file size), never mistaken for 4K.
 */
/**
 * [large] = round 70 BADGES_V70's 14 dp badge (details quality line, Home hero / Featured: 10 sp semibold); the OSD
 * keeps 12 dp. [dim] multiplies the 4K fill (the player passes its HDR dim so the filled badge dims with the rest).
 */
@Composable
fun NuvioCBadge69(label: String, color: Color = Color.White, logo: String? = NuvioCBadge69Spec.logo(label), suffix: String? = NuvioCBadge69Spec.dtsSuffix(label), softFill: Boolean = false, softFillAlpha: Float = 0.17f, large: Boolean = false, dim: Float = 1f) {
    val s = NuvioCBadge69Spec
    val big = large && com.nuvio.tv.NuvioCFeatures.BADGES_V70 && !com.nuvio.tv.NuvioCFeatures.BADGES_SIZE_69 // [fork] round 71: back to 12 dp
    val height = if (big) 14.dp else s.HEIGHT
    val textSp = if (big) 10f else s.TEXT_SP
    val style = TextStyle(fontSize = textSp.sp, lineHeight = (textSp * 1.15f).sp, fontWeight = if (big) FontWeight.SemiBold else FontWeight.Bold, letterSpacing = 0.3.sp)
    val filled = logo == null && !softFill && s.filled(label)
    val outline = color.copy(alpha = color.alpha * s.BORDER_ALPHA)
    val box = when {
        filled -> Modifier.background(if (com.nuvio.tv.NuvioCFeatures.OSD_4K_DIM_72 && dim < 1f) Color(dim, dim, dim, s.FILL_ALPHA) else Color.White.copy(alpha = s.FILL_ALPHA * dim), s.SHAPE) // [fork] round 72: dimmed like the OSD's other whites
        softFill -> Modifier.background(color.copy(alpha = color.alpha * softFillAlpha), s.SHAPE)
        else -> Modifier.border(s.BORDER, outline, s.SHAPE)
    }
    // round 70: a logo scales to fit inside a box exactly as tall as the word badges (2 dp clear above and below)
    val logoH = if (com.nuvio.tv.NuvioCFeatures.BADGES_V70) height - 4.dp else s.LOGO
    Box(Modifier.height(height).then(box).padding(horizontal = s.PAD), contentAlignment = Alignment.Center) {
        if (logo == null) {
            Text(nuvioCBadgeText(label.uppercase()), style = style, color = if (filled) (if (com.nuvio.tv.NuvioCFeatures.OSD_4K_DIM_72) s.DARK else s.DARK.copy(alpha = if (dim < 1f) 0.4f + 0.6f * dim else 1f)) else color, maxLines = 1, softWrap = false)
        } else {
            val painter = painterResource(s.logoRes(logo))
            val ratio = painter.intrinsicSize.let { if (it.height > 0f) it.width / it.height else 2.5f }
            Row {
                Image(
                    painter = painter, contentDescription = label, colorFilter = ColorFilter.tint(color),
                    modifier = Modifier.height(logoH).width(logoH * ratio).alignBy { it.measuredHeight }
                )
                if (!suffix.isNullOrEmpty()) Text(
                    suffix, style = style.copy(fontSize = (textSp * 0.9f).sp), color = color, maxLines = 1, softWrap = false,
                    modifier = Modifier.padding(start = 1.5.dp).alignByBaseline()
                )
            }
        }
    }
}

/** [fork] round 74 BADGE_LOWER_P_74: resolutions read 1080p / 720p / 480p (display only; saved badge results keep their labels). */
fun nuvioCBadgeText(label: String): String =
    if (!com.nuvio.tv.NuvioCFeatures.BADGE_LOWER_P_74) label else NUVIO_C_RES_P.replace(label) { it.groupValues[1] + "p" }

private val NUVIO_C_RES_P = Regex("""\b(\d{3,4})P\b""")
