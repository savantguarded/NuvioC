package com.nuvio.tv.ui.screens.settings

// [fork] Nuvio C round 131 SETTINGS_MAP_131 (canvas "Nuvio C: Settings", board 1): a group's pages, one page, and "Find a setting".
// The rail around it is official's. What a page holds: NuvioCSettingsMap131.kt.

import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.nuvio.tv.core.build.AppFeaturePolicy
import com.nuvio.tv.domain.model.HomeLayout
import com.nuvio.tv.ui.screens.collection.NuvioTextField
import com.nuvio.tv.ui.screens.detail.requestFocusAfterFrames
import com.nuvio.tv.ui.screens.party.PartySettingsContent
import com.nuvio.tv.ui.theme.NuvioTheme

/** Where in the new Settings you are. [page], and [left], the row that led out of Settings, outlive a trip to another screen; the rest is about one key press. */
@Stable
internal class Nav131(private val saved: MutableState<String?>, private val trip: MutableState<String?>) {
    val page: String? get() = saved.value
    /** The page just left: its row takes the focus. */
    var from by mutableStateOf<String?>(null); private set
    /** Goes up with every step inside the pane, so the focus follows; the rail's own steps don't count. */
    var steps by mutableIntStateOf(0); private set
    var target by mutableStateOf<String?>(null); private set
    var more by mutableStateOf(false); private set

    val left: String? get() = trip.value

    /** Round 132 SETTINGS_HOLD_132: takes the focus while one page makes way for another. Without it the focus fell on the rail, which lit up for a moment. */
    val hold = FocusRequester()
    var holding = false
    @Composable
    fun Holder() = Box(Modifier.size(1.dp).focusRequester(hold).focusProperties { canFocus = holding }.focusable())
    private fun keep() { if (com.nuvio.tv.NuvioCFeatures.SETTINGS_HOLD_132) { holding = true; runCatching { hold.requestFocus() } } }
    /** Round 133: a search result is about to open another category. */
    fun hold133() = keep()
    fun leaveBy(title: String) { trip.value = title }

    fun open(id: String, target: String? = null, more: Boolean = false) { keep(); trip.value = null; from = null; this.target = target; this.more = more; saved.value = id; steps++ }
    fun back() { val now = page ?: return; keep(); trip.value = null; from = now; target = null; saved.value = NuvioCSettingsMap131.page(now)?.parent; steps++ }
    /** Another group was chosen on the rail. */
    fun leave() { trip.value = null; saved.value = null; from = null; target = null; steps = 0 }
    fun found() { target = null }
}

/** What leads out of Settings, and what this profile may see. */
internal class Go131(
    val primary: Boolean, val readOnlyAddons: Boolean, val party: Boolean, val signIn: () -> Unit, val profiles: () -> Unit, val watchParty: () -> Unit, val addons: () -> Unit, val plugins: () -> Unit,
    val catalogOrder: () -> Unit, val collections: () -> Unit, val supporters: () -> Unit, val licences: () -> Unit
) {
    fun offers(page: Page131) = when (page.id) { "account" -> primary; "party" -> party; else -> true }
}

/** A row's name as it is on screen; the size in a name is left out, it isn't known here. */
internal fun nuvioCName131(context: Context, title: Any): String = if (title is Int) context.getString(title).replace(Regex(" \\([^)]*%[^)]*\\)"), "") else title.toString()

/** "New" for 14 days after the update that brought a row reached this TV; not on a first install, where everything is new. */
internal object NuvioCSettingsNew131 {
    private const val DAYS_MS = 14L * 24 * 3_600_000

    fun fresh(context: Context): Set<Any> {
        val info = runCatching { context.packageManager.getPackageInfo(context.packageName, 0) }.getOrNull() ?: return emptySet()
        val prefs = context.applicationContext.getSharedPreferences("nuvio_c_new_settings", Context.MODE_PRIVATE)
        val now = System.currentTimeMillis()
        val out = HashSet<Any>()
        var edit: android.content.SharedPreferences.Editor? = null
        for ((title, round) in NuvioCSettingsMap131.NEW) {
            val name = "r$round" // one date a round
            var seen = prefs.getLong(name, 0L)
            if (seen == 0L) {
                seen = if (info.firstInstallTime == info.lastUpdateTime) 1L else info.lastUpdateTime
                edit = (edit ?: prefs.edit()).putLong(name, seen)
            }
            if (com.nuvio.tv.core.nuvioc.NuvioCRound131Rules.stillNew(seen, now, DAYS_MS)) out += title
        }
        edit?.apply()
        return out
    }
}

/** The groups with something new in them, for the dot on the rail. */
@Composable
internal fun rememberNewGroups131(): Set<SettingsCategory> {
    val context = LocalContext.current
    return remember { val fresh = NuvioCSettingsNew131.fresh(context); if (fresh.isEmpty()) emptySet() else NuvioCSettingsMap131.rows.filter { it.title in fresh }.map { it.group }.toSet() }
}

@Composable
internal fun NuvioCSettingsGroup131(group: SettingsCategory, nav: Nav131, go: Go131, initial: FocusRequester?) {
    val context = LocalContext.current
    val fresh = remember { NuvioCSettingsNew131.fresh(context) }
    val page = NuvioCSettingsMap131.page(nav.page)?.takeIf { NuvioCSettingsMap131.groupOf(it.id) == group && go.offers(it) }
    val entry = remember { FocusRequester() }
    BackHandler(enabled = page != null) { nav.back() }
    LaunchedEffect(nav.steps) {
        if (nav.steps == 0) return@LaunchedEffect
        if (nav.target != null) { // a row that another setting hides can't take it: the page's first one does
            kotlinx.coroutines.delay(450)
            if (nav.target == null) return@LaunchedEffect
            nav.found()
        }
        entry.requestFocusAfterFrames()
        nav.holding = false
    }
    val qr = remember { Qr131() }
    CompositionLocalProvider(LocalOpen131 provides { id -> nav.open(id) }, LocalQr131 provides qr) {
        Box(Modifier.fillMaxSize()) {
            if (page == null) Pages(group, nav, go, fresh, initial, entry)
            else key(page.id) { Page(group, page, nav, go, fresh, initial, entry) }
            NuvioCLayoutCodes131(qr)
        }
    }
}

private fun FocusRequester?.on(): Modifier = if (this == null) Modifier else Modifier.focusRequester(this)

// ---- a group's pages ----

@Composable
private fun Pages(group: SettingsCategory, nav: Nav131, go: Go131, fresh: Set<Any>, initial: FocusRequester?, entry: FocusRequester) {
    val pages = NuvioCSettingsMap131.groups[group].orEmpty().filter { it.parent == null && go.offers(it) }
    val new = remember(fresh, group) { NuvioCSettingsMap131.rows.filter { it.title in fresh && it.group == group }.map { it.page.parent?.let(NuvioCSettingsMap131::page)?.name ?: it.page.name }.toSet() }
    val focusOn = pages.indexOfFirst { it.id == nav.from }.coerceAtLeast(0)
    val now = now131(group)
    Column(Modifier.fillMaxSize()) {
        Head131(null, name131(group))
        Scrolls131(Modifier.weight(1f)) {
            CompositionLocalProvider(LocalMarks131 provides Marks131(new = new)) {
                pages.forEachIndexed { i, page ->
                    key(page.id) {
                        val set = now[page.id].takeIf { nuvioCSmaller132() } // round 132: what is set stands on the right
                        SettingsActionRow(
                            title = page.name, subtitle = if (set != null) null else now[page.id] ?: page.about, value = set, onClick = { nav.open(page.id) },
                            modifier = if (i == focusOn) initial.on().focusRequester(entry) else Modifier
                        )
                    }
                }
            }
        }
    }
}

/** What is set now, for the pages where one line can say it; the others say what is inside. */
@Composable
private fun now131(group: SettingsCategory): Map<String, String> = when (group) {
    SettingsCategory.C_HOME, SettingsCategory.C_LOOK, SettingsCategory.C_PAGES -> {
        val s by hiltViewModel<LayoutSettingsViewModel>().uiState.collectAsStateWithLifecycle()
        val featured = com.nuvio.tv.ui.screens.home.rememberNuvioCFeaturedSetting().first // round 132: it is Modern with a carousel, so the layout alone doesn't say it
        val layout = if (featured && s.selectedLayout == HomeLayout.MODERN) "Featured" else when (s.selectedLayout) { HomeLayout.MODERN -> "Modern"; HomeLayout.GRID -> "Grid"; HomeLayout.CLASSIC -> "Classic" }
        mapOf(
            "home_layout" to layout,
            "continue" to if (s.continueWatchingEnabled) "On" + (if (s.useEpisodeThumbnailsInCw) ", episode pictures" else "") else "Off",
            "focused" to if (s.focusedPosterBackdropExpandEnabled) "Expands after ${s.focusedPosterBackdropExpandDelaySeconds} s" else "Doesn't expand",
            "trailers" to if (!s.detailPageTrailerAutoplayEnabled) "Don't play by themselves" else if (s.detailPageTrailerPlayInBackground) "Play in the background after ${s.detailPageTrailerAutoplayDelaySeconds} s" else "Play after ${s.detailPageTrailerAutoplayDelaySeconds} s",
            "spoilers" to listOf(s.blurContinueWatchingNextUp, s.blurUnwatchedEpisodes).count { it }.let { if (it == 0) "Not blurred" else "Blurred" }
        )
    }
    SettingsCategory.C_PLAYER, SettingsCategory.C_SOURCES -> {
        val vm = hiltViewModel<PlaybackSettingsViewModel>()
        val s by vm.playerSettings.collectAsStateWithLifecycle(initialValue = null)
        val p = s
        if (p == null) emptyMap() else mapOf(
            "next" to (if (p.streamAutoPlayNextEpisodeEnabled) "Plays by itself" else "Waits for you") + if (p.stillWatchingEnabled) ", asks after ${p.stillWatchingEpisodeThreshold}" else "",
            "skip" to if (!p.skipIntroEnabled) "Off" else if (p.autoSkipSegmentTypes.isEmpty()) "Button only" else "Skips by itself",
            "audio" to audioLanguageLabel(p.preferredAudioLanguage),
            "subtitles" to subtitleLanguageLabel(p.subtitleStyle)
        )
    }
    else -> emptyMap()
}

// ---- one page ----

@Composable
private fun Page(group: SettingsCategory, page: Page131, nav: Nav131, go: Go131, fresh: Set<Any>, initial: FocusRequester?, entry: FocusRequester) {
    val context = LocalContext.current
    val marks = remember(fresh) { Marks131(fresh.map { nuvioCName131(context, it) }.toSet(), NuvioCSettingsMap131.LOCAL.map { nuvioCName131(context, it) }.toSet()) }
    val target = nav.target?.let { t -> remember(t, nav.steps) { Target131(t) { nav.found() } } }
    var more by rememberSaveable(page.id) { mutableStateOf(nav.more) }
    CompositionLocalProvider(LocalMarks131 provides marks, LocalTarget131 provides target, LocalReturn131 provides nav.left?.let { left -> initial?.let { left to it } }) {
        Column(Modifier.fillMaxSize()) {
            Head131(page.parent?.let { NuvioCSettingsMap131.page(it)?.name } ?: name131(group), page.name)
            if (page.pane) {
                val part = page.parts.first()
                CompositionLocalProvider(LocalPick131 provides pick(context, part, flow = false)) {
                    // the pane puts the focus where it can stand (a row that waits for an account can't take it)
                    val first = initial ?: entry
                    val panels = rememberPanels132()
                    CompositionLocalProvider(LocalPanels132 provides panels) {
                        Box(
                            Modifier.weight(1f).fillMaxWidth().then(if (initial != null) Modifier.focusRequester(entry).focusGroup() else Modifier)
                                .then(if (panels != null) Modifier.clipToBounds().nuvioCPanelGround132(panels).padding(horizontal = 4.dp) else Modifier)
                        ) { Pane(part.from, go, first) }
                    }
                }
            } else Scrolls131(Modifier.weight(1f), (if (nav.left == null) initial.on() else Modifier).focusRequester(entry)) {
                page.parts.forEachIndexed { i, part -> key(i) { Part(context, part, go, nav) } }
                if (page.more.isNotEmpty()) {
                    SettingsActionRow(title = "Advanced", subtitle = null, value = if (more) "Hide" else "Show", onClick = { more = !more }, modifier = if (nuvioCSmaller132()) Modifier.padding(top = 14.dp) else Modifier)
                    if (more) page.more.forEachIndexed { i, part -> key("more", i) { Part(context, part, go, nav) } }
                }
            }
        }
    }
}

private fun pick(context: Context, part: Part131, flow: Boolean) =
    Pick131(part.only?.map { nuvioCName131(context, it) }?.toSet(), part.not.map { nuvioCName131(context, it) }.toSet(), part.cards, flow)

@Composable
private fun Part(context: Context, part: Part131, go: Go131, nav: Nav131) {
    part.label?.let { SettingsSectionLabel(text = it) }
    val pick = remember(part) { pick(context, part, flow = true) }
    CompositionLocalProvider(LocalPick131 provides pick) {
        when (val from = part.from) {
            is LayoutSection -> NuvioCLayoutPart131(from)
            is PlaybackSection -> PlaybackSettingsContent(nuvioCSection = from)
            Src131.PROFILES -> if (go.primary) ProfileSettingsContent(onManageProfiles = go.profiles)
            Src131.PROFILE_SCREEN -> NuvioCProfileBgSettingsCard()
            Src131.PARTY -> PartySettingsContent(onOpen = go.watchParty)
            Src131.THEME -> ThemeSettingsContent()
            Src131.SCREENSAVER -> AmbientModeSettingsCard()
            Src131.HOME_ROWS -> HomeRows(go, nav)
            Src131.MENU_PAGES -> NuvioCMenuPages131()
            Src131.ADDONS -> Addons(go, nav)
            Src131.LIVE -> LiveTvSettingsContent()
            Src131.TRACKING -> TrackingSettingsContent()
            Src131.MDB_KEY -> NuvioCMdbKeyRow131()
            Src131.TVDB_KEY -> NuvioCTvdbKeyRow131()
            Src131.RATINGS_ROW -> { val open = LocalOpen131.current; SettingsActionRow(title = NUVIO_C_RATINGS_131, subtitle = "IMDb, Rotten Tomatoes and others, on or off and in your order", onClick = { open("ratings_order") }) }
            Src131.TMDB -> TmdbSettingsContent()
            Src131.UPDATES -> if (AppFeaturePolicy.inAppUpdatesEnabled) UpdateChannelSettings(initialFocusRequester = null)
            Src131.ADVANCED -> AdvancedSettingsContent()
            Src131.ABOUT -> AboutSettingsContent(onNavigateToSupportersContributors = go.supporters, onNavigateToLicensesAttributions = go.licences)
            else -> Unit
        }
    }
}

@Composable
private fun Pane(from: Any, go: Go131, first: FocusRequester) {
    when (from) {
        Src131.ACCOUNT -> AccountSettingsInline(onNavigateToAuthQrSignIn = go.signIn, initialFocusRequester = first)
        Src131.CLOUD -> DebridSettingsContent(initialFocusRequester = first)
        Src131.USENET -> UsenetSettingsContent(initialFocusRequester = first)
        Src131.RATINGS -> MDBListSettingsContent(initialFocusRequester = first)
        Src131.SERVERS -> {
            var server by rememberSaveable { mutableStateOf<String?>(null) }
            val second = remember { FocusRequester() }
            var returned by remember { mutableStateOf(false) }
            BackHandler(enabled = server != null) { server = null; returned = true }
            LaunchedEffect(server) { if (server != null) second.requestFocusAfterFrames() else if (returned) { returned = false; first.requestFocusAfterFrames() } }
            val id = server
            if (id == null) MediaServersSettingsContent(initialFocusRequester = first, onOpenServer = { server = it })
            else MediaServerSettingsContent(connectionId = id, initialFocusRequester = second, onOpenServer = { server = it }, onBack = { server = null; returned = true })
        }
        else -> Unit
    }
}

@Composable
private fun HomeRows(go: Go131, nav: Nav131) {
    val context = LocalContext.current
    if (!go.readOnlyAddons) Out(context.getString(com.nuvio.tv.R.string.addon_reorder_title), context.getString(com.nuvio.tv.R.string.addon_reorder_subtitle), nav, go.catalogOrder)
    Out(context.getString(com.nuvio.tv.R.string.collections_card_title), context.getString(com.nuvio.tv.R.string.collections_card_subtitle), nav, go.collections)
}

@Composable
private fun Addons(go: Go131, nav: Nav131) {
    val context = LocalContext.current
    Out(context.getString(com.nuvio.tv.R.string.addon_title), context.getString(com.nuvio.tv.R.string.settings_content_discovery_addons_list_subtitle), nav, go.addons)
    if (AppFeaturePolicy.pluginsEnabled) Out(context.getString(com.nuvio.tv.R.string.plugin_title), context.getString(com.nuvio.tv.R.string.settings_content_discovery_plugins_subtitle), nav, go.plugins)
}

/** A row that opens a screen outside Settings; Back from there finds it again. */
@Composable
private fun Out(title: String, subtitle: String, nav: Nav131, go: () -> Unit) = SettingsActionRow(title = title, subtitle = subtitle, onClick = { nav.leaveBy(title); go() })

// ---- find a setting ----

/** Every row of every page by name; with nothing typed, what is new. OK goes straight to the row. */
@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
internal fun NuvioCFindSettings131(go: Go131, initial: FocusRequester?, onGo: (NuvioCSettingsMap131.Found, String?) -> Unit) {
    val context = LocalContext.current
    var words by rememberSaveable { mutableStateOf("") }
    val fresh = remember { NuvioCSettingsNew131.fresh(context) }
    val all = remember(go.primary, go.party) {
        NuvioCSettingsMap131.rows.filter { go.offers(it.page) }.map { it to nuvioCName131(context, it.title) } +
            NuvioCSettingsMap131.groups.flatMap { (g, pages) -> pages.filter { it.parent == null && go.offers(it) }.map { NuvioCSettingsMap131.Found("", g, it, false) to "" } }
    }
    val hits = remember(words, all) {
        val q = words.trim()
        all.filter { (row, name) -> if (q.isEmpty()) row.title in fresh else com.nuvio.tv.core.nuvioc.NuvioCRound131Rules.found(q, if (name.isEmpty()) row.page.name + " " + row.page.about else name + " " + NuvioCSettingsOld132.names[row.title].orEmpty()) }
            .distinctBy { (row, name) -> name to row.page.id }.take(40)
    }
    Column(Modifier.fillMaxSize()) {
        Head131(null, "Find a setting")
        NuvioTextField(words, { words = it }, Modifier.fillMaxWidth().padding(start = 4.dp, end = 4.dp, bottom = 10.dp), "Try subtitles, badge, trailer or sync", initial)
        Text(
            when { words.isBlank() -> if (hits.isEmpty()) "Search by name. OK on a result goes straight to it." else "New since the last update"; hits.isEmpty() -> "Nothing with that name"; hits.size == 1 -> "1 setting"; else -> "${hits.size} settings" },
            Modifier.padding(start = 18.dp, bottom = 6.dp), style = MaterialTheme.typography.bodySmall, color = NuvioTheme.colors.TextSecondary
        )
        CompositionLocalProvider(LocalMarks131 provides Marks131(new = fresh.map { nuvioCName131(context, it) }.toSet())) {
            Scrolls131(Modifier.weight(1f)) {
                hits.forEach { (row, name) ->
                    key(row.page.id, name) {
                        val group = name131(row.group)
                        SettingsActionRow(title = name.ifEmpty { row.page.name }, subtitle = if (name.isEmpty()) group else "$group / ${row.page.name}", onClick = { onGo(row, name.ifEmpty { null }) })
                    }
                }
            }
        }
    }
}

// ---- shared ----

internal fun name131(group: SettingsCategory): String = when (group) {
    SettingsCategory.C_FIND -> "Find a setting"
    SettingsCategory.C_YOU -> "Profiles and account"
    SettingsCategory.C_LOOK -> "Appearance"
    SettingsCategory.C_HOME -> "Home and sidebar"
    SettingsCategory.C_PAGES -> "Pages"
    SettingsCategory.C_SOURCES -> "Sources"
    SettingsCategory.C_PLAYER -> "Player"
    SettingsCategory.C_LIVE -> "Live TV"
    SettingsCategory.C_TRACKING -> "Tracking"
    SettingsCategory.C_SYSTEM -> "System"
    else -> ""
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
internal fun Head131(above: String?, title: String) = Text(
    buildAnnotatedString {
        if (above != null) withStyle(SpanStyle(color = NuvioTheme.colors.TextSecondary, fontWeight = FontWeight.Normal)) { append("$above / ") }
        append(title)
    },
    Modifier.padding(start = 6.dp, bottom = 8.dp), style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold).let { if (nuvioCSmaller132()) it.copy(fontSize = 19.sp, lineHeight = 24.sp) else it }, color = NuvioTheme.colors.TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis
)

/** The page's rows: room for the ring on every side, and a fade where more follows, so nothing is ever cut. */
@Composable
internal fun Scrolls131(modifier: Modifier, inside: Modifier = Modifier, content: @Composable () -> Unit) {
    val scroll = rememberScrollState()
    Box(modifier.fillMaxWidth()) {
        val panels = rememberPanels132()
        CompositionLocalProvider(LocalPanels132 provides panels) {
            PickColumn131(Modifier.fillMaxSize().then(inside).focusGroup().verticalScroll(scroll).nuvioCPanelGround132(panels).padding(start = 4.dp, end = 4.dp, top = 4.dp, bottom = 26.dp)) { content() }
        }
        NuvioCFades132(scroll)
    }
}

@Composable
internal fun rememberPanels132(): Panels132? = if (nuvioCSmaller132()) remember { Panels132() } else null
