package com.nuvio.tv.ui.components

// [fork] Nuvio C round 122 DETAILS_FADE_122: one calm fade for everything that arrives late on the details page. The strength
// is read while drawing only, so a fade never rebuilds what it fades.

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer

internal const val NUVIO_C_FADE_MS_122 = 450

/** 0 until [shown], then up to 1. What is there from the first moment stands at 1 at once. */
@Composable
internal fun rememberNuvioCFade122(shown: Boolean, ms: Int = NUVIO_C_FADE_MS_122): State<Float> =
    animateFloatAsState(if (shown) 1f else 0f, tween(if (shown) ms else 0, easing = FastOutSlowInEasing), label = "nuvioCFade122")

internal fun Modifier.nuvioCFade122(strength: () -> Float): Modifier =
    graphicsLayer { alpha = strength(); compositingStrategy = CompositingStrategy.ModulateAlpha }
