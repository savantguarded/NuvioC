package com.nuvio.tv.ui.components

// [fork] Nuvio C round 28: the poster reel shared by Shuffle and Library Random pick.
//
// A strip of posters slides past a fixed centre frame, fast at first and then slowing down
// continuously until the chosen title sits in the frame. Why it's smooth on a 2 GB TV:
//  - every poster is fetched and decoded at its exact on-screen size BEFORE the strip moves
//    (same memory key the strip uses, so drawing them is an instant memory hit);
//  - the whole strip moves as one layer (graphicsLayer translationX read from an Animatable),
//    so nothing is laid out or recomposed while it moves, and no image is swapped;
//  - the slow-down is one exponential ease-out curve, so speed falls without steps.
// The pick is decided before the reel starts; the reel only shows it.

import androidx.compose.animation.core.Easing
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.pow

/**
 * One spin of the reel: [strip] posters left to right, landing on [landIndex]. A new [token] starts a new spin.
 * [fork] round 65: [pending] = the pick isn't known yet, [strip] loops; [continues] = the landing of a pending spin.
 */
@Immutable
data class NuvioCReelSpin(
    val token: Int,
    val strip: List<String?>,
    val landIndex: Int,
    val pending: Boolean = false,
    val continues: Boolean = false
)

private const val REEL_FILLERS = 12

/**
 * Builds a spin that starts on [from] (the poster showing now, so a re-roll continues from it), runs past
 * up to 12 [others] and lands on [pick], with two more posters after it so the strip doesn't end at the frame.
 * With fewer than 3 others there's nothing to spin through, so it lands at once.
 */
fun nuvioCReelSpin(token: Int, pick: String?, others: List<String?>, from: String?): NuvioCReelSpin {
    val pool = others.filter { !it.isNullOrBlank() && it != pick }.distinct()
    if (pool.size < 3) return NuvioCReelSpin(token, listOf(pick), 0)
    val shuffled = pool.shuffled()
    val fillers = List(REEL_FILLERS) { shuffled[it % shuffled.size] }
    val tail = List(2) { shuffled[(REEL_FILLERS + it) % shuffled.size] }
    val first = from?.takeIf { it.isNotBlank() } ?: shuffled.last()
    val strip = listOf(first) + fillers + listOf(pick) + tail
    return NuvioCReelSpin(token, strip, 1 + REEL_FILLERS)
}

/** Fast start, long smooth slow-down (exponential ease-out). */
private val ReelEasing = Easing { t -> if (t >= 1f) 1f else 1f - 2f.pow(-10f * t) }

/**
 * The reel. [edgeColor] is the colour behind it (the side fades blend into it). [onLanded] gets the spin's token
 * once the pick is in the frame (at once when there's nothing to spin through).
 */
@Composable
internal fun NuvioCPosterReel(
    spin: NuvioCReelSpin,
    cardWidth: Dp,
    cardHeight: Dp,
    edgeColor: Color,
    modifier: Modifier = Modifier,
    gap: Dp = 14.dp,
    edgeFade: Dp = 72.dp,
    durationMs: Int = 1800,
    onLanded: (Int) -> Unit
) {
    NuvioCPosterReelV65(spin, cardWidth, cardHeight, edgeColor, modifier, gap, edgeFade, durationMs, onLanded)
    return
}
