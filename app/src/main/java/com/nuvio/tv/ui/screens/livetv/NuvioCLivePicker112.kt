package com.nuvio.tv.ui.screens.livetv

// [fork] Nuvio C round 112: picking a channel for Multiview, by group or by name; and the page of a provider's first import.

import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Button
import androidx.tv.material3.ButtonDefaults
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import coil3.compose.AsyncImage
import com.nuvio.tv.core.nuvioc.live.LiveChannel
import com.nuvio.tv.core.nuvioc.live.LiveGroup
import com.nuvio.tv.core.nuvioc.live.LiveSetup
import com.nuvio.tv.data.nuvioc.live.NuvioCLiveRepo
import com.nuvio.tv.ui.components.LoadingIndicator
import com.nuvio.tv.ui.components.NuvioDialog
import com.nuvio.tv.ui.screens.collection.NuvioTextField
import com.nuvio.tv.ui.screens.detail.requestFocusAfterFrames
import com.nuvio.tv.ui.theme.NuvioTheme
import kotlinx.coroutines.delay

/** The groups on the left, their channels on the right, a search box over both. [free] leaves out what is already on screen. */
@Composable
internal fun LivePicker(title: String, repo: NuvioCLiveRepo, free: (LiveChannel) -> Boolean, onPick: (LiveChannel) -> Unit, onDismiss: () -> Unit) {
    var text by remember { mutableStateOf("") }
    var groups by remember { mutableStateOf<List<LiveGroup>?>(null) }
    var at by remember { mutableStateOf(0) }
    var found by remember { mutableStateOf<List<LiveChannel>?>(null) }
    var shows by remember { mutableStateOf<Map<String, String>>(emptyMap()) }
    val first = remember { FocusRequester() }
    val box = remember { FocusRequester() }
    val list = rememberLazyListState()
    LaunchedEffect(Unit) { groups = repo.groups().filter { it.count > 0 } }
    LaunchedEffect(groups != null) { groups?.let { (if (it.isEmpty()) box else first).requestFocusAfterFrames() } }
    LaunchedEffect(groups, at, text) {
        val all = groups ?: return@LaunchedEffect
        delay(if (text.isBlank()) 130 else 250)
        found = (if (text.isNotBlank()) repo.search(text).first else all.getOrNull(at)?.let { repo.channels(it) }.orEmpty()).filter(free)
        list.scrollToItem(0)
        shows = emptyMap()
        val now = System.currentTimeMillis()
        found.orEmpty().take(60).let { part -> shows = repo.programs(part, now, now + 60_000).mapValues { it.value.firstOrNull()?.title.orEmpty() } }
    }
    NuvioDialog(onDismiss = onDismiss, title = title, width = 680.dp, contentSpacing = NuvioTheme.spacing.md) {
        NuvioTextField(value = text, onValueChange = { text = it }, modifier = Modifier.fillMaxWidth(), placeholder = "Search", focusRequester = box)
        Row(Modifier.fillMaxWidth().height(300.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            LazyColumn(Modifier.width(210.dp), verticalArrangement = Arrangement.spacedBy(3.dp), contentPadding = PaddingValues(3.dp)) {
                itemsIndexed(groups.orEmpty(), key = { _, g -> g.name }) { i, g ->
                    Pick(g.name, "", g.count.toString(), marked = i == at && text.isBlank(), Modifier.then(if (i == 0) Modifier.focusRequester(first) else Modifier).onFocusChanged { if (it.isFocused) { at = i; text = "" } }) { at = i }
                }
            }
            Box(Modifier.weight(1f)) {
                val rows = found
                if (rows == null) LoadingIndicator(Modifier.align(Alignment.Center).size(26.dp))
                else if (rows.isEmpty()) Text(if (text.isBlank()) "No channels here." else "No channel with that name.", Modifier.padding(12.dp), style = MaterialTheme.typography.bodyMedium, color = NuvioTheme.colors.TextSecondary)
                else LazyColumn(Modifier.fillMaxSize(), state = list, verticalArrangement = Arrangement.spacedBy(3.dp), contentPadding = PaddingValues(3.dp)) {
                    itemsIndexed(rows, key = { _, c -> c.key }) { _, ch -> Pick(ch.name, shows[ch.key].orEmpty(), "", false, Modifier, ch) { onDismiss(); onPick(ch) } }
                }
            }
        }
    }
}

@Composable
private fun Pick(name: String, detail: String, trailing: String, marked: Boolean, modifier: Modifier, channel: LiveChannel? = null, onClick: () -> Unit) = Button(
    onClick = onClick, modifier = modifier.fillMaxWidth(), shape = ButtonDefaults.shape(RoundedCornerShape(10.dp)), scale = ButtonDefaults.scale(focusedScale = 1f),
    contentPadding = PaddingValues(horizontal = 10.dp, vertical = if (channel != null) 6.dp else 8.dp),
    colors = ButtonDefaults.colors(containerColor = if (marked) Color(0xFF2B2F36) else if (channel != null) NuvioTheme.colors.BackgroundCard else Color.Transparent, contentColor = NuvioTheme.colors.TextPrimary)
) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        if (channel != null) ChannelTile(channel, 46.dp, 27.dp, Modifier.padding(end = 0.dp))
        Column(Modifier.weight(1f).padding(start = if (channel != null) 10.dp else 0.dp)) {
            Text(name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (detail.isNotEmpty()) Text(detail, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        if (trailing.isNotEmpty()) Text(trailing, Modifier.padding(start = 8.dp), style = MaterialTheme.typography.bodySmall, maxLines = 1)
    }
}

/** What the first import is doing, step by step, with the channels' logos as they come in. It carries on when this page closes. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun NuvioCLiveSettingUp(setup: LiveSetup, holder: FocusRequester) {
    val back = LocalOnBackPressedDispatcherOwner.current?.onBackPressedDispatcher
    LaunchedEffect(Unit) { holder.requestFocusAfterFrames() }
    Row(Modifier.fillMaxSize().padding(start = 40.dp, end = 40.dp, top = 96.dp)) {
        Column(Modifier.width(420.dp)) {
            Text("Setting up ${setup.name.ifBlank { "your TV" }}", style = MaterialTheme.typography.bodyMedium.merge(live(26, FontWeight.SemiBold, 34)), color = NuvioTheme.colors.TextPrimary, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text("A long list can take a minute. You can leave this page, it carries on without you.", Modifier.padding(top = 6.dp, bottom = 22.dp), style = MaterialTheme.typography.bodyMedium, color = NuvioTheme.colors.TextSecondary)
            Step(if (setup.step > 0) "Signed in" else "Signing in", if (setup.streams == 1) "1 stream at a time" else if (setup.streams > 1) "${setup.streams} streams at once" else "", setup.step, 0)
            Step("Getting channels", if (setup.count > 0) "%,d".format(java.util.Locale.ENGLISH, setup.count) + if (setup.step == 1) " so far" else "" else "", setup.step, 1)
            Step("Sorting them into groups", "", setup.step, 2)
            Step("Getting the guide", "Once you have picked your groups", setup.step, 3)
            Spacer(Modifier.height(20.dp))
            Button(
                onClick = { back?.onBackPressed() }, modifier = Modifier.focusRequester(holder),
                colors = ButtonDefaults.colors(containerColor = NuvioTheme.colors.BackgroundCard, contentColor = NuvioTheme.colors.TextPrimary)
            ) { Text("Carry on in the background") }
        }
        Spacer(Modifier.width(40.dp))
        FlowRow(Modifier.weight(1f), maxItemsInEachRow = 4, horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            setup.sample.take(20).forEach { (name, logo) ->
                Box(Modifier.size(84.dp, 50.dp).clip(RoundedCornerShape(6.dp)).background(Color(0xFF1D2530)), contentAlignment = Alignment.Center) {
                    AsyncImage(model = logo, contentDescription = name, contentScale = ContentScale.Fit, modifier = Modifier.fillMaxSize().padding(horizontal = 9.dp, vertical = 7.dp))
                }
            }
        }
    }
}

@Composable
private fun Step(name: String, detail: String, now: Int, place: Int) = Row(Modifier.height(44.dp), verticalAlignment = Alignment.CenterVertically) {
    Box(Modifier.size(22.dp), contentAlignment = Alignment.Center) {
        when {
            now > place -> Box(Modifier.size(20.dp).clip(CircleShape).background(NuvioTheme.colors.Secondary), contentAlignment = Alignment.Center) { Icon(Icons.Default.Check, null, Modifier.size(14.dp), tint = NuvioTheme.colors.OnSecondary) }
            now == place -> LoadingIndicator(Modifier.size(20.dp))
            else -> Box(Modifier.size(8.dp).clip(CircleShape).background(Color(0x40FFFFFF)))
        }
    }
    Column(Modifier.padding(start = 14.dp)) {
        Line(name, live(15, FontWeight.Medium), if (now >= place) NuvioTheme.colors.TextPrimary else NuvioTheme.colors.TextTertiary)
        if (detail.isNotEmpty()) Line(detail, live(12), NuvioTheme.colors.TextSecondary)
    }
}
