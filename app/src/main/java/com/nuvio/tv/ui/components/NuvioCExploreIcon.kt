package com.nuvio.tv.ui.components

// [fork] Nuvio C round 86 EXPLORE_ICON (owner's pick C, 2026-12-17): Explore's own icon, a filter funnel with a
// sparkle, so it no longer shares Discover's compass. Filled like the other sidebar icons.

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.dp

object NuvioCExploreIcon {
    /** Material's FilterAlt, shrunk to the lower left, plus a four-point sparkle top right. */
    val vector: ImageVector by lazy {
        ImageVector.Builder(name = "NuvioCExplore", defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f)
            .addGroup(name = "funnel", scaleX = 0.8f, scaleY = 0.8f, translationX = -1.2f, translationY = 4f)
            .addPath(
                pathData = PathParser().parsePathString(
                    "M4.25,5.61C6.27,8.2 10,13 10,13v6c0,0.55 0.45,1 1,1h2c0.55,0 1,-0.45 1,-1v-6c0,0 3.72,-4.8 5.74,-7.39C20.25,4.95 19.78,4 18.95,4H5.04C4.21,4 3.74,4.95 4.25,5.61z"
                ).toNodes(),
                fill = SolidColor(Color.Black)
            )
            .clearGroup()
            .addPath(
                pathData = PathParser().parsePathString("M18.5,1L19.6,4.4L23,5.5L19.6,6.6L18.5,10L17.4,6.6L14,5.5L17.4,4.4Z").toNodes(),
                fill = SolidColor(Color.Black)
            )
            .build()
    }
}
