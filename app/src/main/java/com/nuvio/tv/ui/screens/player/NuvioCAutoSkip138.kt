package com.nuvio.tv.ui.screens.player

// [fork] Nuvio C round 138. AUTO_SKIP_SURE_138: auto skip looks at the value the player's button shows, at the moment the part
// plays (a second copy of it could say something else), and a part counts as skipped only once the film is past it.
// SKIPPED_NOTE_138: "Intro skipped" where the Skip Intro button sits. Only this little box is drawn for it, nothing else.

import android.os.SystemClock
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Icon
import androidx.tv.material3.Text
import com.nuvio.tv.NuvioCFeatures
import com.nuvio.tv.R
import com.nuvio.tv.core.nuvioc.NuvioCRound138Rules
import com.nuvio.tv.data.local.AutoSkipSegmentType
import com.nuvio.tv.data.repository.SkipInterval
import com.nuvio.tv.ui.theme.NuvioPrimitives
import com.nuvio.tv.ui.theme.NuvioTheme
import kotlinx.coroutines.delay

/** A jump over a part: [endMs] is where the film stands once it has arrived. */
internal class NuvioCSkipTry138(val key: String, val url: String, val type: AutoSkipSegmentType, val endMs: Long, val jumps: Int, val atMs: Long)

/** What was skipped last; [seq] makes two of the same kind two notes. */
internal data class NuvioCSkipped138(val type: AutoSkipSegmentType, val seq: Long)

/** From the playback tick, with the part that plays. True = it is being skipped, so its button stays away. */
internal fun PlayerRuntimeController.nuvioCAutoSkip138(active: SkipInterval): Boolean {
    if (!NuvioCFeatures.AUTO_SKIP_SURE_138 || isPartyControlLocked) return false
    val type = AutoSkipSegmentType.fromSkipIntervalType(active.type) ?: return false
    if (NuvioCFeatures.ENDING_MARKS_139 && (type == AutoSkipSegmentType.OUTRO || type == AutoSkipSegmentType.MOVIE_CREDITS)) return false // round 139: only the button skips an ending
    val covered = type == AutoSkipSegmentType.INTRO || (NuvioCFeatures.AUTO_SKIP_RECAP_139 && type == AutoSkipSegmentType.RECAP)
    if (!NuvioCRound138Rules.skipsItself(covered, nuvioCAutoIntro113.value, type in autoSkipSegmentTypes)) return false
    val key = active.autoSkipKey()
    if (key in autoSkippedIntervalKeys) return false
    val last = nuvioCSkipTry138?.takeIf { it.key == key && it.url == currentStreamUrl }
    val now = SystemClock.elapsedRealtime()
    return when (NuvioCRound138Rules.next(last?.jumps ?: 0, now - (last?.atMs ?: 0L))) {
        NuvioCRound138Rules.Skip.WAIT -> true
        NuvioCRound138Rules.Skip.GIVE_UP -> { autoSkippedIntervalKeys.add(key); nuvioCSkipTry138 = null; false }
        NuvioCRound138Rules.Skip.JUMP -> {
            val length = currentPlaybackDurationMs()
            val end = if (active.endTime == Double.MAX_VALUE) Long.MAX_VALUE else NuvioCRound138Rules.landing(active.endTime)
            if (length > 0L && end >= length - 2_000L) autoSkippedIntervalKeys.add(key) // to the end of the file: the next episode takes over
            else nuvioCSkipTry138 = NuvioCSkipTry138(key, currentStreamUrl, type, end, (last?.jumps ?: 0) + 1, now)
            skipInterval(active)
            true
        }
    }
}

/** The jump has arrived: the part is done with, and the note shows. */
internal fun PlayerRuntimeController.nuvioCSkipArrived138(positionMs: Long) {
    val t = nuvioCSkipTry138 ?: return
    if (t.url != currentStreamUrl) { nuvioCSkipTry138 = null; return }
    if (positionMs < t.endMs) return
    nuvioCSkipTry138 = null
    autoSkippedIntervalKeys.add(t.key)
    if (NuvioCFeatures.SKIPPED_NOTE_138) nuvioCSkipped138.value = NuvioCSkipped138(t.type, t.atMs)
}

/** Draws nothing, and is asked nothing, until something was skipped. [allowed] = the button's place is free. */
@Composable
internal fun NuvioCSkippedNote138(controller: PlayerRuntimeController, allowed: Boolean, modifier: Modifier = Modifier) {
    if (!NuvioCFeatures.SKIPPED_NOTE_138) return
    val note by controller.nuvioCSkipped138.collectAsState()
    val now = note ?: return
    var shown by remember { mutableStateOf(false) }
    LaunchedEffect(now) {
        shown = true
        delay(2_500)
        shown = false
        delay(350)
        controller.nuvioCSkipped138.compareAndSet(now, null)
    }
    AnimatedVisibility(visible = shown && allowed, enter = fadeIn(tween(200)), exit = fadeOut(tween(300)), modifier = modifier) {
        Row(
            Modifier.background(NuvioPrimitives.neutral875.copy(alpha = 0.85f), RoundedCornerShape(NuvioTheme.radii.md)).padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(Icons.Default.Check, contentDescription = null, tint = Color.White.copy(alpha = 0.85f), modifier = Modifier.size(16.dp))
            Text(
                stringResource(when (now.type) {
                    AutoSkipSegmentType.INTRO -> R.string.nuvio_c_skipped_intro
                    AutoSkipSegmentType.RECAP -> R.string.nuvio_c_skipped_recap
                    AutoSkipSegmentType.OUTRO -> R.string.nuvio_c_skipped_ending
                    AutoSkipSegmentType.MOVIE_CREDITS -> R.string.nuvio_c_skipped_credits
                }),
                color = Color.White.copy(alpha = 0.92f), fontSize = 13.sp, maxLines = 1
            )
        }
    }
}
