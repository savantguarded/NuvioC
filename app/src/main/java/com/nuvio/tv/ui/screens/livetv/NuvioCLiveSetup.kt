package com.nuvio.tv.ui.screens.livetv

// [fork] Nuvio C round 111 LIVE_TV_111: adding a provider (on the TV or from a phone) and choosing its groups.

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Border
import androidx.tv.material3.Button
import androidx.tv.material3.ButtonDefaults
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import com.nuvio.tv.core.nuvioc.live.LiveGroup
import com.nuvio.tv.core.nuvioc.live.LiveKind
import com.nuvio.tv.core.nuvioc.live.LiveProvider
import com.nuvio.tv.core.qr.QrCodeGenerator
import com.nuvio.tv.core.server.DeviceIpAddress
import com.nuvio.tv.core.server.NuvioCLiveSetupServer
import com.nuvio.tv.data.nuvioc.live.NuvioCLiveRepo
import com.nuvio.tv.ui.components.LoadingIndicator
import com.nuvio.tv.ui.screens.collection.NuvioTextField
import com.nuvio.tv.ui.screens.detail.requestFocusAfterFrames
import com.nuvio.tv.ui.theme.NuvioTheme
import kotlinx.coroutines.launch

/** A held key never leaves the page: only a fresh Left opens the sidebar. */
private fun Modifier.liveHeldLeftStops() = onPreviewKeyEvent { e -> e.nativeKeyEvent.let { it.keyCode == android.view.KeyEvent.KEYCODE_DPAD_LEFT && it.action == android.view.KeyEvent.ACTION_DOWN && it.repeatCount > 0 } }

@Composable
private fun Choice(title: String, detail: String, onClick: () -> Unit, modifier: Modifier = Modifier, trailing: String = "", ticked: Boolean? = null) = Surface(
    onClick = onClick, modifier = modifier, shape = ClickableSurfaceDefaults.shape(RoundedCornerShape(10.dp)), scale = ClickableSurfaceDefaults.scale(focusedScale = 1f),
    border = ClickableSurfaceDefaults.border(focusedBorder = Border(NuvioTheme.focusRing.border(2.dp), shape = RoundedCornerShape(10.dp))),
    colors = ClickableSurfaceDefaults.colors(containerColor = NuvioTheme.colors.BackgroundCard, focusedContainerColor = NuvioTheme.colors.FocusBackground, contentColor = NuvioTheme.colors.TextPrimary, focusedContentColor = NuvioTheme.colors.TextPrimary)
) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
        if (ticked != null) Box(Modifier.padding(end = 11.dp).size(17.dp).clip(RoundedCornerShape(4.dp)).background(if (ticked) NuvioTheme.colors.Secondary else Color(0x24FFFFFF)), contentAlignment = Alignment.Center) {
            if (ticked) Icon(Icons.Default.Check, null, Modifier.size(13.dp), tint = NuvioTheme.colors.OnSecondary)
        }
        Column(Modifier.weight(1f)) {
            Line(title, live(14, FontWeight.Medium), NuvioTheme.colors.TextPrimary)
            if (detail.isNotEmpty()) Line(detail, live(12), NuvioTheme.colors.TextSecondary)
        }
        if (trailing.isNotEmpty()) Line(trailing, live(12), NuvioTheme.colors.TextTertiary, Modifier.padding(start = 10.dp))
    }
}

/** The code a phone scans. The little server behind it runs only while this is on screen. */
@Composable
internal fun LivePhoneCode(copying: List<LiveProvider>?, title: String, text: String, onProviders: (List<LiveProvider>) -> Unit) {
    val context = LocalContext.current
    val main = rememberCoroutineScope()
    var address by remember { mutableStateOf<String?>(null) }
    DisposableEffect(copying != null) {
        val server = NuvioCLiveSetupServer.start(copying) { list -> main.launch { onProviders(list) } }
        val ip = DeviceIpAddress.get(context)
        address = if (server != null && ip != null) "$ip:${server.path}" else ""
        onDispose { server?.stop() }
    }
    val code = remember(address) { address?.ifEmpty { null }?.let { QrCodeGenerator.generate("http://$it", 380, 2).asImageBitmap() } }
    Column(Modifier.width(250.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        if (code != null) Image(code, contentDescription = title, modifier = Modifier.size(170.dp).clip(RoundedCornerShape(10.dp)))
        else if (address == "") Text("Connect this TV to your network to use a phone.", style = MaterialTheme.typography.bodyMedium, color = NuvioTheme.colors.TextSecondary, textAlign = TextAlign.Center)
        Line(title, live(14, FontWeight.Medium), NuvioTheme.colors.TextPrimary, Modifier.padding(top = 12.dp))
        Text(text, style = MaterialTheme.typography.bodyMedium.merge(live(12, line = 17)), color = NuvioTheme.colors.TextSecondary, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 3.dp))
        address?.ifEmpty { null }?.let { Line(it, live(13, FontWeight.Medium), NuvioTheme.colors.Secondary, Modifier.padding(top = 6.dp)) }
    }
}

@Composable
internal fun NuvioCLiveAddProvider(repo: NuvioCLiveRepo, holder: FocusRequester, onAdded: () -> Unit) {
    val scope = rememberCoroutineScope()
    var kind by remember { mutableStateOf<LiveKind?>(null) }
    var checking by remember { mutableStateOf(false) }
    var problem by remember { mutableStateOf(repo.setupFail) }
    val setup by repo.setup.collectAsState()

    fun add(list: List<LiveProvider>) {
        if (checking) return
        checking = true; problem = null
        scope.launch {
            var good = 0
            list.forEach { p -> val why = repo.add(p); if (why == null) good++ else problem = why.text }
            checking = false
            if (good > 0) onAdded()
        }
    }

    BackHandler(enabled = kind != null && !checking) { kind = null; problem = null }
    Box(Modifier.fillMaxSize().background(NuvioTheme.colors.Background).liveHeldLeftStops()) {
        Text("Live TV", Modifier.padding(start = 40.dp, top = 21.dp), style = MaterialTheme.typography.headlineMedium, color = NuvioTheme.colors.TextPrimary, fontWeight = FontWeight.SemiBold)
        val running = setup
        if (running != null) NuvioCLiveSettingUp(running, holder) // round 112: real steps, and it can be left
        else Row(Modifier.fillMaxSize().padding(start = 40.dp, end = 40.dp, top = 78.dp)) {
            Column(Modifier.width(500.dp).fillMaxHeight().verticalScroll(rememberScrollState()).padding(bottom = 30.dp, start = 3.dp, end = 3.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                val k = kind
                Text(when (k) { null -> "Add your TV provider"; LiveKind.XTREAM -> "Xtream login"; LiveKind.M3U -> "M3U link"; LiveKind.STALKER -> "Stalker portal" }, style = MaterialTheme.typography.bodyMedium.merge(live(21, FontWeight.SemiBold)), color = NuvioTheme.colors.TextPrimary)
                Text(problem ?: "All profiles on this TV share it. Favourites stay separate. The login stays on this TV only.", style = MaterialTheme.typography.bodyMedium, color = if (problem != null) Color(0xFFFF8A80) else NuvioTheme.colors.TextSecondary)
                Spacer(Modifier.height(4.dp))
                if (checking) {
                    LaunchedEffect(Unit) { holder.requestFocusAfterFrames() }
                    Choice("Getting your channels", "A long list can take a minute.", onClick = {}, Modifier.fillMaxWidth().focusRequester(holder))
                    LoadingIndicator(Modifier.size(28.dp))
                } else if (k == null) {
                    LaunchedEffect(Unit) { holder.requestFocusAfterFrames() }
                    Choice("Xtream login", "Server address, username and password. Best guide and stream limit.", { kind = LiveKind.XTREAM }, Modifier.fillMaxWidth().focusRequester(holder))
                    Choice("M3U link", "One link, and a guide link if you have one. Films in it are skipped.", { kind = LiveKind.M3U }, Modifier.fillMaxWidth())
                    Choice("Stalker portal", "Portal address and MAC address. Usually one stream at a time.", { kind = LiveKind.STALKER }, Modifier.fillMaxWidth())
                } else Form(k, holder) { add(listOf(it)) }
            }
            Spacer(Modifier.weight(1f))
            if (!checking) Box(Modifier.fillMaxHeight().padding(top = 26.dp)) { LivePhoneCode(null, "Or type it on your phone", "Scan this with your phone on the same Wi-Fi.") { add(it) } }
        }
    }
}

@Composable
private fun Form(kind: LiveKind, holder: FocusRequester, onSave: (LiveProvider) -> Unit) {
    var url by remember { mutableStateOf("") }; var user by remember { mutableStateOf("") }; var pass by remember { mutableStateOf("") }
    var mac by remember { mutableStateOf(if (kind == LiveKind.STALKER) "00:1A:79:" else "") }; var epg by remember { mutableStateOf("") }; var name by remember { mutableStateOf("") }
    var missing by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { holder.requestFocusAfterFrames() }
    @Composable fun box(value: String, set: (String) -> Unit, hint: String, m: Modifier = Modifier, f: FocusRequester? = null) = NuvioTextField(value, { set(it); missing = false }, m.fillMaxWidth(), hint, f)
    box(url, { url = it }, when (kind) { LiveKind.XTREAM -> "Server address, like http://example.com:8080"; LiveKind.M3U -> "Link to the playlist"; LiveKind.STALKER -> "Portal address" }, f = holder)
    if (kind == LiveKind.STALKER) box(mac, { mac = it }, "MAC address")
    if (kind != LiveKind.M3U) { box(user, { user = it }, if (kind == LiveKind.STALKER) "Username, only if your portal asks" else "Username"); box(pass, { pass = it }, if (kind == LiveKind.STALKER) "Password, only if your portal asks" else "Password") }
    if (kind == LiveKind.M3U) box(epg, { epg = it }, "Guide link, if you have one")
    box(name, { name = it }, "Name, like My TV (optional)")
    if (missing) Text("Something is missing or not written right.", style = MaterialTheme.typography.bodyMedium, color = Color(0xFFFF8A80))
    Button(
        onClick = { NuvioCLiveSetupServer.provider(kind, name, url, user, pass, mac, epg)?.let(onSave) ?: run { missing = true } },
        colors = ButtonDefaults.colors(containerColor = NuvioTheme.colors.BackgroundCard, contentColor = NuvioTheme.colors.TextPrimary)
    ) { Text("Get my channels") }
}

@Composable
internal fun NuvioCLiveChooseGroups(repo: NuvioCLiveRepo, holder: FocusRequester, onDone: () -> Unit) {
    val scope = rememberCoroutineScope()
    var groups by remember { mutableStateOf<List<LiveGroup>>(emptyList()) }
    var keep by remember { mutableStateOf<Set<String>>(emptySet()) }
    var find by remember { mutableStateOf("") }
    LaunchedEffect(Unit) { groups = repo.allGroups(); keep = groups.filter { it.kept }.map { it.name }.toSet() }
    LaunchedEffect(groups.isNotEmpty()) { if (groups.isNotEmpty()) holder.requestFocusAfterFrames() }
    val shown = remember(groups, find) { groups.filter { it.name.contains(find.trim(), true) } }
    Column(Modifier.fillMaxSize().background(NuvioTheme.colors.Background).padding(start = 37.dp, end = 37.dp, top = 21.dp).liveHeldLeftStops()) {
        Text("Choose your groups", Modifier.padding(start = 3.dp), style = MaterialTheme.typography.headlineMedium, color = NuvioTheme.colors.TextPrimary, fontWeight = FontWeight.SemiBold)
        Text("Only the groups you tick are kept, so the list stays short and the guide loads quickly. Change it any time in Settings.", Modifier.padding(start = 3.dp, top = 5.dp, bottom = 12.dp), style = MaterialTheme.typography.bodyMedium, color = NuvioTheme.colors.TextSecondary, maxLines = 2)
        Row(Modifier.fillMaxSize()) {
            LazyVerticalGrid(GridCells.Fixed(2), Modifier.weight(1f).fillMaxHeight(), horizontalArrangement = Arrangement.spacedBy(9.dp), verticalArrangement = Arrangement.spacedBy(9.dp), contentPadding = PaddingValues(start = 3.dp, end = 3.dp, top = 3.dp, bottom = 40.dp)) {
                itemsIndexed(shown, key = { _, g -> g.name }) { i, g ->
                    Choice(g.name, "", { keep = if (g.name in keep) keep - g.name else keep + g.name }, Modifier.fillMaxWidth().then(if (i == 0) Modifier.focusRequester(holder) else Modifier), g.count.toString(), g.name in keep)
                }
            }
            Column(Modifier.width(250.dp).padding(start = 22.dp, top = 3.dp, end = 3.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                NuvioTextField(find, { find = it }, Modifier.fillMaxWidth(), "Find a group")
                val n = groups.filter { it.name in keep }.sumOf { it.count }
                Text("$n channels kept", style = MaterialTheme.typography.bodyMedium, color = NuvioTheme.colors.TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                val all = shown.isNotEmpty() && shown.all { it.name in keep }
                Choice(if (all) "Untick these" else "Tick these", "${shown.size} groups shown", { keep = if (all) keep - shown.map { it.name }.toSet() else keep + shown.map { it.name } }, Modifier.fillMaxWidth())
                if (keep.isNotEmpty()) Choice("Done", "The guide loads in the background", { scope.launch { repo.keepGroups(keep); onDone() } }, Modifier.fillMaxWidth())
            }
        }
    }
}
