package com.nuvio.tv.ui.components

// [fork] Nuvio C round 109 CONCIERGE_109: Concierge's sidebar icon, a front-desk bell. Filled like the other sidebar icons.

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.dp

object NuvioCConciergeIcon {
    val vector: ImageVector by lazy {
        ImageVector.Builder(name = "NuvioCConcierge", defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f)
            .addPath(
                pathData = PathParser().parsePathString("M10.4,4.3h3.2a0.85,0.85 0 0 1 0,1.7H13v1.56A8.6,8.6 0 0 1 20.6,16H3.4A8.6,8.6 0 0 1 11,7.56V6h-0.6a0.85,0.85 0 0 1 0,-1.7z").toNodes(),
                fill = SolidColor(Color.Black)
            )
            .addPath(
                pathData = PathParser().parsePathString("M3.2,17.6h17.6a1.2,1.2 0 0 1 0,2.4H3.2a1.2,1.2 0 0 1 0,-2.4z").toNodes(),
                fill = SolidColor(Color.Black)
            )
            .build()
    }
}
