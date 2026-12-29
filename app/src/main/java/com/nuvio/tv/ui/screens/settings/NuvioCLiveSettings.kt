package com.nuvio.tv.ui.screens.settings

// [fork] Nuvio C round 111 LIVE_TV_111: Settings > Live TV. Providers belong to this TV; the rest to the profile.

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import com.nuvio.tv.ui.components.WindowButton131 as Button // [fork] round 131: one look inside pop-ups
import androidx.tv.material3.ButtonDefaults
import androidx.tv.material3.Text
import com.nuvio.tv.R
import com.nuvio.tv.core.nuvioc.live.LiveKind
import com.nuvio.tv.core.nuvioc.live.LiveProvider
import com.nuvio.tv.core.nuvioc.live.NuvioCLiveRules.Prefer
import com.nuvio.tv.data.nuvioc.live.NuvioCLiveNet
import com.nuvio.tv.data.nuvioc.live.NuvioCLivePrefs
import com.nuvio.tv.data.nuvioc.live.NuvioCLiveRepo
import com.nuvio.tv.data.nuvioc.live.NuvioCLiveSports
import com.nuvio.tv.ui.components.NuvioDialog
import com.nuvio.tv.ui.screens.collection.NuvioTextField
import com.nuvio.tv.ui.screens.detail.requestFocusAfterFrames
import com.nuvio.tv.ui.screens.livetv.LivePhoneCode
import com.nuvio.tv.ui.screens.livetv.NuvioCLiveAddProvider
import com.nuvio.tv.ui.screens.livetv.NuvioCLiveChooseGroups
import com.nuvio.tv.ui.theme.NuvioTheme
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import javax.inject.Inject

@HiltViewModel
class NuvioCLiveSettingsViewModel @Inject constructor(val repo: NuvioCLiveRepo) : ViewModel() { init { repo.start() } }

/** Layout > Sidebar: Live TV's page switch. */
@Composable
internal fun LiveMenuRow111() {
    val context = LocalContext.current
    val config by NuvioCLivePrefs.config.collectAsState()
    SettingsToggleRow(title = stringResource(R.string.nuvio_c_live_tv), subtitle = stringResource(R.string.nuvio_c_live_tv_menu_sub), checked = config.menu, onToggle = { NuvioCLivePrefs.flag(context, "menu", !config.menu) })
}

private fun date(ms: Long) = Instant.ofEpochMilli(ms).atZone(ZoneId.systemDefault()).format(DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.ENGLISH))
private fun stamp(ms: Long) = if (ms == 0L) "never" else Instant.ofEpochMilli(ms).atZone(ZoneId.systemDefault()).format(DateTimeFormatter.ofPattern("d MMM, HH:mm", Locale.ENGLISH))
private fun about(p: LiveProvider) = p.error.ifEmpty { listOfNotNull("${p.channels} channels", p.streams.takeIf { it > 0 }?.let { if (it == 1) "1 stream at a time" else "$it streams at once" }, p.expiresMs.takeIf { it > 0 }?.let { "ends ${date(it)}" }).joinToString(", ") }

private val SHIFTS = (-12..14).map { it * 60 }.plus(listOf(-30, 30, 90, 270, 330, 570)).sorted()
private fun shift(m: Int) = if (m == 0) "None" else (if (m > 0) "+" else "-") + (kotlin.math.abs(m) / 60).let { h -> if (h == 0) "" else "$h h" } + (kotlin.math.abs(m) % 60).let { if (it == 0) "" else " $it min" }

@Composable
internal fun LiveTvSettingsContent(initialFocusRequester: FocusRequester? = null, viewModel: NuvioCLiveSettingsViewModel = hiltViewModel()) {
    val context = LocalContext.current
    val repo = viewModel.repo
    val scope = rememberCoroutineScope()
    val config by NuvioCLivePrefs.config.collectAsState()
    val providers by NuvioCLivePrefs.providers.collectAsState()
    val busy by repo.busy.collectAsState()
    val changes by repo.changes.collectAsState()
    var open by remember { mutableStateOf("") } // which dialog
    var chosen by remember { mutableStateOf<String?>(null) } // a provider's id
    var league by remember { mutableStateOf<String?>(null) }
    var small by remember { mutableStateOf(0) } // goes up when a this-TV setting changes, so its row reads again
    var kept by remember { mutableStateOf("") }
    LaunchedEffect(changes, providers.size) { kept = repo.allGroups().let { g -> if (g.isEmpty()) "" else "${g.count { it.kept }} of ${g.size}" } }
    val first = if (initialFocusRequester != null) Modifier.focusRequester(initialFocusRequester) else Modifier

    NuvioCThemeColumn131(Modifier.fillMaxSize().nuvioCPaneScroll131(rememberScrollState()), Arrangement.spacedBy(NuvioTheme.spacing.md)) {
        SettingsDetailHeader(title = stringResource(R.string.nuvio_c_live_tv), subtitle = stringResource(R.string.nuvio_c_live_tv_settings_sub))
        SettingsGroupCard(title = "Provider", subtitle = "Shared by every profile on this TV. The login never leaves it.") {
            SettingsActionRow("Providers", busy ?: if (providers.isEmpty()) "None yet" else providers.joinToString("; ") { "${it.name}: ${about(it)}" }, onClick = { open = "providers" }, modifier = first)
            if (providers.isNotEmpty()) {
                SettingsActionRow("Channel groups", "Only the groups you keep are shown and get a guide.", kept, onClick = { open = "groups" })
                SettingsActionRow("Extra guide link", "For channels your provider has no guide for.", remember(small) { if (NuvioCLivePrefs.extraGuide(context).isEmpty()) "None" else "On" }, onClick = { open = "extra" })
                SettingsActionRow("Hidden channels", "Bring back anything you hid.", config.hidden.size.toString(), onClick = { open = "hidden" }, enabled = config.hidden.isNotEmpty())
                SettingsActionRow("Copy setup to another TV", "From your phone, on the same Wi-Fi.", onClick = { open = "copy" })
            }
        }
        SettingsGroupCard(title = "Watching", subtitle = "This profile only, except DNS.") {
            SettingsActionRow("Open on", "What Live TV shows first.", if (config.openGuide) "Guide" else if (config.openSports && !com.nuvio.tv.core.nuvioc.live.NuvioCLiveNav.SPLIT) "Sports" else "Channels", onClick = { open = "first" })
            SettingsToggleRow("Start with the last channel", "Plays it full screen when you open Live TV.", config.startLast, onToggle = { NuvioCLivePrefs.flag(context, "last", !config.startLast) })
            SettingsActionRow("Preferred quality", "Which version of a channel plays first.", quality(config.prefer), onClick = { open = "quality" })
            SettingsActionRow("Buffer", "Large rides out a shaky stream, but channels start slower.", if (config.bigBuffer) "Large" else "Normal", onClick = { open = "buffer" })
            SettingsToggleRow("Reverse Up and Down", "Up goes to the next channel instead of the one before.", config.reverse, onToggle = { NuvioCLivePrefs.flag(context, "reverse", !config.reverse) })
            SettingsToggleRow("Match frame rate", "Smoother sport on TVs that can switch. The screen goes black for a moment when a channel starts.", config.matchRate, onToggle = { NuvioCLivePrefs.flag(context, "rate", !config.matchRate) })
            SettingsActionRow("DNS", "Live TV only. Try another if channels do not open.", remember(small) { dns(NuvioCLivePrefs.dns(context)) }, onClick = { open = "dns" })
        }
        SettingsGroupCard(title = "Sports", subtitle = "This profile only.") {
            SettingsActionRow("Leagues", "Which games the Sports page shows.", config.leagues.size.toString(), onClick = { open = "leagues" })
            SettingsActionRow("Teams", "They come first on the Sports page.", config.teams.size.toString(), onClick = { open = "teams" })
            SettingsToggleRow("Hide scores", "Scores stay hidden on the Sports page.", config.hideScores, onToggle = { NuvioCLivePrefs.flag(context, "scores", !config.hideScores) })
            SettingsActionRow("Remind me", "For games and programmes with a reminder, while Nuvio C is open.", if (config.remindEarly) "10 minutes before" else "When it starts", onClick = { open = "early" })
            if (com.nuvio.tv.NuvioCFeatures.LIVE_TEAM_BELLS_125) SettingsToggleRow("Remind me of my teams", "Their games get a reminder by themselves.", config.teamBells, onToggle = { NuvioCLivePrefs.flag(context, "teambells", !config.teamBells) })
            SettingsActionRow("Forget channel fixes", "Clears every \"Wrong channel?\" choice.", if (open == "forgot") "Done" else null, onClick = { NuvioCLivePrefs.clearNotes(context, "team"); open = "forgot" })
        }
        SettingsGroupCard(title = "Multiview") {
            SettingsActionRow("Pictures at once", if (MemoryBudget.isLowRamTier) "Automatic is two on this TV. More may stutter with its memory." else "Automatic is four on this TV.", remember(small) { NuvioCLivePrefs.panes(context).let { if (it == 0) "Automatic" else it.toString() } }, onClick = { open = "panes" })
        }
    }

    val close = { open = "" }
    // round 127: Save closes the window and says so
    fun saved(text: String) { close(); com.nuvio.tv.ui.components.NuvioCMessage112.makeText(context, text, android.widget.Toast.LENGTH_SHORT).show() }
    when (open) {
        "providers" -> SettingsSingleChoiceDialog(
            "Providers", providers.map { SettingsPickerOption(it.id, it.name, about(it)) } + SettingsPickerOption("add", "Add a provider"), "", { id -> if (id == "add") open = "add" else { chosen = id; open = "provider" } }, close
        )
        "add" -> Whole(close) { f -> NuvioCLiveAddProvider(repo, f) { open = "groups" } }
        "groups" -> Whole(close) { f -> NuvioCLiveChooseGroups(repo, f) { open = "" } }
        "extra" -> TextDialog("Extra guide link", "An XMLTV link, zipped or not. Leave it empty for none.", NuvioCLivePrefs.extraGuide(context), close) { NuvioCLivePrefs.setExtraGuide(context, it); small++; repo.updateLater(guideOnly = true) }
        "hidden" -> {
            var names by remember { mutableStateOf<List<SettingsPickerOption<String>>?>(null) }
            LaunchedEffect(Unit) { names = repo.byKeys(config.hidden.toList()).map { SettingsPickerOption(it.key, it.name, it.group) } }
            names?.let { list -> SettingsMultiChoiceDialog("Hidden channels", list, list.map { it.value }, { NuvioCLivePrefs.list(context, "hidden", it); saved("Hidden channels saved") }, close, "Untick a channel to bring it back.") }
        }
        "copy" -> NuvioDialog(onDismiss = close, title = "Copy setup to another TV", subtitle = "Keep this open until your phone says it is done.", width = 420.dp) {
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { LivePhoneCode(providers, "Scan this with your phone", "Then type in the address shown on the other TV when you add a provider there.") {} }
            Done(close)
        }
        "quality" -> SettingsSingleChoiceDialog("Preferred quality", Prefer.entries.map { SettingsPickerOption(it, quality(it)) }, config.prefer, { NuvioCLivePrefs.prefer(context, it); close() }, close)
        "dns" -> SettingsSingleChoiceDialog("DNS", listOf("system", "cloudflare", "google").map { SettingsPickerOption(it, dns(it)) }, NuvioCLivePrefs.dns(context), { NuvioCLivePrefs.setDns(context, it); small++; close() }, close)
        "leagues" -> SettingsMultiChoiceDialog("Leagues", NuvioCLiveSports.LEAGUES.map { SettingsPickerOption(it.id, it.name, it.sport) }, config.leagues.toList(), { NuvioCLivePrefs.list(context, "leagues", it); saved("Leagues saved") }, close)
        "teams" -> SettingsSingleChoiceDialog(
            "Teams", config.teams.sorted().map { SettingsPickerOption("-$it", it, "OK to stop following") } + NuvioCLiveSports.LEAGUES.filter { it.sport !in com.nuvio.tv.data.nuvioc.live.NuvioCLiveMore133.NO_TEAMS }.map { SettingsPickerOption(it.id, "Add from ${it.name}", it.sport) }, "",
            { id -> if (id.startsWith("-")) NuvioCLivePrefs.toggleTeam(context, id.drop(1)) else { league = id; open = "league" } }, close
        )
        "league" -> {
            var names by remember(league) { mutableStateOf<List<String>?>(null) }
            LaunchedEffect(league) { names = repo.teams(league.orEmpty()) }
            names?.let { list ->
                if (list.isEmpty()) NuvioDialog(onDismiss = { open = "teams" }, title = "Teams", subtitle = "That list did not load. Try again in a moment.") { Done({ open = "teams" }) }
                else SettingsMultiChoiceDialog("Teams", list.map { SettingsPickerOption(it, it) }, list.filter { it in config.teams }, { now -> NuvioCLivePrefs.list(context, "teams", (config.teams - list.toSet()) + now); saved("Teams saved") }, { open = "teams" })
            }
        }
        // round 112: a choice of two opens the same list every other setting does
        "first" -> if (com.nuvio.tv.NuvioCFeatures.LIVE_SPORTS_FIRST_126 && !com.nuvio.tv.core.nuvioc.live.NuvioCLiveNav.SPLIT) SettingsSingleChoiceDialog("Open on", com.nuvio.tv.core.nuvioc.live.NuvioCLiveNav.TABS.map { SettingsPickerOption(it, it) }, if (config.openGuide) "Guide" else if (config.openSports && !com.nuvio.tv.core.nuvioc.live.NuvioCLiveNav.SPLIT) "Sports" else "Channels",
            { NuvioCLivePrefs.flag(context, "guide", it == "Guide"); NuvioCLivePrefs.flag(context, "opensports", it == "Sports"); close() }, close)
        else SettingsSingleChoiceDialog("Open on", listOf(SettingsPickerOption(false, "Channels"), SettingsPickerOption(true, "Guide")), config.openGuide, { NuvioCLivePrefs.flag(context, "guide", it); close() }, close)
        "buffer" -> SettingsSingleChoiceDialog("Buffer", listOf(SettingsPickerOption(false, "Normal", "Channels start fastest."), SettingsPickerOption(true, "Large", "Rides out a shaky stream, but channels start slower.")), config.bigBuffer, { NuvioCLivePrefs.flag(context, "buffer", it); close() }, close)
        "early" -> SettingsSingleChoiceDialog("Remind me", listOf(SettingsPickerOption(false, "When it starts"), SettingsPickerOption(true, "10 minutes before")), config.remindEarly, { NuvioCLivePrefs.flag(context, "early", it); close() }, close)
        "panes" -> SettingsSingleChoiceDialog("Pictures at once", listOf(0, 2, 3, 4).map { SettingsPickerOption(it, if (it == 0) "Automatic" else it.toString()) }, NuvioCLivePrefs.panes(context), { NuvioCLivePrefs.setPanes(context, it); small++; close() }, close)
    }

    // ---- one provider ----
    val p = providers.firstOrNull { it.id == chosen }
    fun edit(change: (LiveProvider) -> LiveProvider) = NuvioCLivePrefs.saveProviders(context, NuvioCLivePrefs.providers.value.map { if (it.id == chosen) change(it) else it })
    if (p != null) when (open) {
        "provider" -> SettingsSingleChoiceDialog(
            p.name, listOfNotNull(
                SettingsPickerOption("name", "Name", p.name), SettingsPickerOption("update", "Update now", "Channels ${stamp(p.channelsMs)}. Guide ${stamp(p.guideMs)}."),
                SettingsPickerOption("shift", "Guide time shift", "${shift(p.shiftMin)}. For a guide that runs early or late."),
                if (p.kind == LiveKind.XTREAM) SettingsPickerOption("format", "Stream type", format(p.format)) else null,
                if (p.kind != LiveKind.STALKER) SettingsPickerOption("epg", "Guide link", if (p.epgUrl.isEmpty()) "The provider's own" else "Your own link") else null,
                if (p.kind != LiveKind.STALKER) SettingsPickerOption("backup", "Backup address", p.backup.ifEmpty { "None. Used by itself when the main address is down." }) else null,
                SettingsPickerOption("agent", "Player name sent", p.userAgent.ifEmpty { "Automatic" }), SettingsPickerOption("remove", "Remove", "Its channels and login are deleted from this TV.")
            ), "", { id -> if (id == "update") { repo.updateLater(p.id); close() } else open = "p-$id" }, { open = "providers" }, focusIndex = 0
        )
        "p-name" -> TextDialog("Name", null, p.name, { open = "provider" }) { v -> edit { it.copy(name = v.ifBlank { "My TV" }) } }
        "p-shift" -> SettingsSingleChoiceDialog("Guide time shift", SHIFTS.map { SettingsPickerOption(it, shift(it)) }, p.shiftMin, { v -> edit { it.copy(shiftMin = v) }; open = "provider" }, { open = "provider" })
        "p-format" -> SettingsSingleChoiceDialog("Stream type", listOf("auto", "ts", "hls").map { SettingsPickerOption(it, format(it)) }, p.format, { v -> edit { it.copy(format = v) }; open = "provider" }, { open = "provider" })
        "p-epg" -> TextDialog("Guide link", "Leave it empty for the provider's own.", p.epgUrl, { open = "provider" }) { v -> edit { it.copy(epgUrl = v) }; repo.updateLater(p.id, guideOnly = true) }
        "p-backup" -> TextDialog("Backup address", "Only the server part, like http://example.com:8080.", p.backup, { open = "provider" }) { v -> edit { it.copy(backup = v) } }
        "p-agent" -> TextDialog("Player name sent", "Some providers accept only certain players. Leave it empty for automatic.", p.userAgent, { open = "provider" }) { v -> edit { it.copy(userAgent = v) }; NuvioCLiveNet.forget(p.id) }
        "p-remove" -> SettingsSingleChoiceDialog("Remove ${p.name}?", listOf(SettingsPickerOption(false, "Keep it"), SettingsPickerOption(true, "Remove")), false, { yes -> close(); if (yes) scope.launch { repo.remove(p.id) } }, { open = "provider" })
    }
}

private fun quality(p: Prefer) = when (p) { Prefer.BEST -> "Best"; Prefer.UP_TO_1080 -> "Up to 1080p"; Prefer.SMALLEST -> "Smallest" }
private fun dns(v: String) = when (v) { "cloudflare" -> "Cloudflare"; "google" -> "Google"; else -> "This TV's own" }
private fun format(v: String) = when (v) { "ts" -> "TS"; "hls" -> "HLS"; else -> "Automatic" }

@Composable
private fun Whole(onDismiss: () -> Unit, content: @Composable (FocusRequester) -> Unit) {
    val first = remember { FocusRequester() }
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        androidx.compose.runtime.CompositionLocalProvider(LocalPanels132 provides null) { Box(Modifier.fillMaxSize().background(NuvioTheme.colors.Background)) { content(first) } }
    }
}

@Composable
private fun Done(onClick: () -> Unit, label: String = "Done") {
    val first = remember { FocusRequester() }
    LaunchedEffect(Unit) { first.requestFocusAfterFrames() }
    Button(onClick = onClick, modifier = Modifier.focusRequester(first), colors = ButtonDefaults.colors(containerColor = NuvioTheme.colors.BackgroundCard, contentColor = NuvioTheme.colors.TextPrimary)) { Text(label) }
}

@Composable
private fun TextDialog(title: String, subtitle: String?, start: String, onDismiss: () -> Unit, onSave: (String) -> Unit) {
    var text by remember { mutableStateOf(start) }
    val box = remember { FocusRequester() }
    LaunchedEffect(Unit) { box.requestFocusAfterFrames() }
    NuvioDialog(onDismiss = onDismiss, title = title, subtitle = subtitle) {
        NuvioTextField(text, { text = it }, Modifier.fillMaxWidth().padding(vertical = 4.dp), "", box)
        Button(onClick = { onSave(text.trim()); onDismiss() }, colors = ButtonDefaults.colors(containerColor = NuvioTheme.colors.BackgroundCard, contentColor = NuvioTheme.colors.TextPrimary)) { Text("Save") }
    }
}
