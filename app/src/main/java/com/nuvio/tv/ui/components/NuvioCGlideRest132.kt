package com.nuvio.tv.ui.components

// [fork] Nuvio C round 132 GLIDE_REST_132: the rows that did not follow Focus movement yet: Collections on the Classic Home, episode
// ratings, Insights' posters and a catalog's See all. With Fixed nothing changes.

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import com.nuvio.tv.NuvioCFeatures

@Composable
internal fun NuvioCGlideOn132(margin: Dp, content: @Composable () -> Unit) {
    if (NuvioCFeatures.GLIDE_REST_132) NuvioCGlideRow107(margin, steady = NuvioCFeatures.GLIDE_STEADY_110, content = content) else content()
}

@Composable
internal fun Modifier.nuvioCGlideExit132(): Modifier = if (NuvioCFeatures.GLIDE_REST_132) nuvioCGlideExit107() else this
