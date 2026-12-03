package com.nuvio.tv.ui.util

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection

/** [fork] round 71: upstream dev's helper, needed by the PR #4981 Search port (beta.4 lacks it). */
@Composable
fun isRtlLayout(): Boolean = LocalLayoutDirection.current == LayoutDirection.Rtl
