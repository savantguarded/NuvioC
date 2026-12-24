package com.nuvio.tv.ui.util

import androidx.compose.runtime.Composable

// [fork] Nuvio C round 118: Android never compiles a single function of more than 10,000 instructions; it runs in slow
// mode every time. The details page and the player each had one (17,086 and 14,306 in the round 117 APK). Wrapping a part
// of such a function in one of these moves it to a function of its own, in the same place and order, with nothing else
// changed. app/proguard-rules.pro keeps R8 from merging them back; the build lists what is still too large.

/** A piece of a large screen, drawn where it stands. */
@Composable
fun NuvioCPart118(content: @Composable () -> Unit) = content()

/** The same for ordinary code, such as the body of a `remember`. */
fun <T> nuvioCMade118(block: () -> T): T = block()
