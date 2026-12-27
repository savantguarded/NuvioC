package com.nuvio.tv.ui.screens.livetv

// [fork] Nuvio C round 111 LIVE_TV_111: reminders show as a small line at the top of any page while the app is open. It takes no
// focus, so it never gets in the way of what is playing.

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Icon
import com.nuvio.tv.data.nuvioc.live.NuvioCLivePrefs
import com.nuvio.tv.data.nuvioc.live.NuvioCLiveRepo
import com.nuvio.tv.ui.theme.NuvioTheme
import kotlinx.coroutines.delay

@Composable
fun BoxScope.NuvioCLiveReminders(onOpen: (NuvioCLiveSession.Start) -> Unit = {}, repo: () -> NuvioCLiveRepo) {
    val openNow by androidx.compose.runtime.rememberUpdatedState(onOpen)
    val context = LocalContext.current
    var text by remember { mutableStateOf("") }
    var on by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(15_000)
            val now = System.currentTimeMillis()
            val early = if (NuvioCLivePrefs.config.value.remindEarly) 600_000L else 0L
            NuvioCLivePrefs.reminders(context).filter { (it.substringBefore('|').toLongOrNull() ?: 0) - early <= now }.forEach { id ->
                NuvioCLivePrefs.dropReminder(context, id)
                val part = id.split('|', limit = 3)
                val start = part[0].toLongOrNull() ?: return@forEach
                if (now - start > 1_200_000L) return@forEach // the app was closed when it began
                val found = part.getOrNull(2)?.ifEmpty { null }?.let { k -> runCatching { repo().byKeys(listOf(k)).firstOrNull() }.getOrNull() }
                val channel = found?.name
                text = part[1] + (if (start > now) " starts at ${nuvioCLiveClock(start)}" else " is on now") + (channel?.let { ", $it" } ?: "")
                // round 129 LIVE_BELL_OPEN_129: OK switches to it; over a film OK stays Pause, so there it only tells
                val opens = com.nuvio.tv.NuvioCFeatures.LIVE_BELL_OPEN_129 && found != null && !com.nuvio.tv.core.NuvioCPlayback.active
                if (opens && found != null) {
                    val list = runCatching { repo().channels(com.nuvio.tv.core.nuvioc.live.LiveGroup(found.group, 1)) }.getOrDefault(emptyList()).let { l -> if (l.any { it.key == found.key }) l else listOf(found) }
                    text += ". OK to watch"
                    NuvioCLiveBell129.offer { on = false; openNow(NuvioCLiveSession.Start(found, list, found.group)) }
                }
                on = true
                try { delay(if (opens) 14_000 else 9_000) } finally { NuvioCLiveBell129.withdraw() }
                on = false
                delay(600)
            }
        }
    }
    // round 125 LIVE_TEAM_BELLS_125: today's and tomorrow's games of the teams you follow, looked up a while after the start and every six hours
    if (com.nuvio.tv.NuvioCFeatures.LIVE_TEAM_BELLS_125) LaunchedEffect(Unit) {
        var who = -1; var at = 0L
        while (true) {
            delay(90_000)
            val id = com.nuvio.tv.core.nuvioc.NuvioCActiveProfile.id()
            val now = android.os.SystemClock.elapsedRealtime()
            if (id == who && now - at < 6 * 3_600_000L) continue
            if (runCatching { repo().playing }.getOrDefault(false)) continue // a stream has the connection to itself
            who = id; at = now
            runCatching {
                val live = repo()
                live.start()
                val cfg = NuvioCLivePrefs.config.value
                if (cfg.teamBells && cfg.teams.isNotEmpty()) live.gamesAhead(tomorrow = true)
            }.onFailure { if (it is kotlinx.coroutines.CancellationException) throw it }
        }
    }
    // round 129 LIVE_FRESH_129: channels a day old and a guide half a day old are brought in without a visit, in a quiet moment
    if (com.nuvio.tv.NuvioCFeatures.LIVE_FRESH_129) LaunchedEffect(Unit) {
        delay(4 * 60_000L)
        while (true) {
            val quiet = android.os.SystemClock.elapsedRealtime() - NuvioCLiveBell129.lastKey > 60_000L
            val started = quiet && !com.nuvio.tv.core.NuvioCPlayback.active && runCatching {
                val live = repo()
                if (live.playing) false else { live.start(); if (NuvioCLivePrefs.providers.value.isNotEmpty()) live.freshen(); true }
            }.getOrDefault(false)
            delay(if (started) 60 * 60_000L else 60_000L)
        }
    }
    AnimatedVisibility(on, Modifier.align(Alignment.TopCenter), enter = fadeIn(), exit = fadeOut()) {
        Row(Modifier.padding(top = 22.dp).clip(RoundedCornerShape(50)).background(Color(0xF0121821)).padding(horizontal = 16.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(NuvioCLiveIcons.bell, null, Modifier.size(15.dp), tint = NuvioTheme.colors.Secondary)
            Line(text, live(13, FontWeight.Medium), Color.White)
        }
    }
}