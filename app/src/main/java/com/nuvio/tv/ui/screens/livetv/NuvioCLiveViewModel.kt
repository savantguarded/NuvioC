package com.nuvio.tv.ui.screens.livetv

// [fork] Nuvio C round 111 LIVE_TV_111: the Live TV page. Holds one place (NuvioCLiveNav.Pos) and only the listings near it.

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nuvio.tv.core.nuvioc.NuvioCRound118Rules
import com.nuvio.tv.core.nuvioc.live.LiveChannel
import com.nuvio.tv.core.nuvioc.live.LiveGroup
import com.nuvio.tv.core.nuvioc.live.LiveProgram
import com.nuvio.tv.core.nuvioc.live.NuvioCLiveNav
import com.nuvio.tv.core.nuvioc.live.NuvioCLiveNav.Pos
import com.nuvio.tv.core.nuvioc.live.NuvioCLiveNav.Zone
import com.nuvio.tv.core.nuvioc.live.NuvioCLiveRules
import com.nuvio.tv.data.nuvioc.live.LiveGame
import com.nuvio.tv.data.nuvioc.live.NuvioCLiveArt
import com.nuvio.tv.data.nuvioc.live.NuvioCLivePrefs
import com.nuvio.tv.data.nuvioc.live.NuvioCLiveRepo
import com.nuvio.tv.data.nuvioc.live.NuvioCLiveSports
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.ZoneId
import javax.inject.Inject

/** What the player is asked to show, and what the page should show when it closes. Never saved. */
object NuvioCLiveSession {
    data class Start(val channel: LiveChannel?, val list: List<LiveChannel>, val listName: String, val version: Int? = null, val multi: List<LiveChannel>? = null)
    var start: Start? = null
    var current: String? = null
    var openGuide = false
    /** Round 129: a reminder opened while the player is up already. */
    val asked = kotlinx.coroutines.flow.MutableStateFlow<Start?>(null)
    /** The pictures left in Multiview, so opening it again brings them back. */
    var panes: List<LiveChannel> = emptyList()
    /** Round 112: the layout picked for 2, 3 and 4 pictures. */
    val layouts = HashMap<Int, NuvioCLiveNav.Layout>()
    private var owner = 0

    /** Another profile starts with nothing of the last one's. */
    fun forProfile(id: Int) {
        if (owner == id) return
        owner = id
        start = null; asked.value = null; current = null; openGuide = false; panes = emptyList(); layouts.clear()
    }
}

enum class NuvioCLiveStage { LOADING, ADD, CHOOSE, READY }

@HiltViewModel
class NuvioCLiveViewModel @Inject constructor(val repo: NuvioCLiveRepo, @ApplicationContext private val context: Context) : ViewModel() {
    var stage by mutableStateOf(NuvioCLiveStage.LOADING); private set
    var pos by mutableStateOf(Pos()); private set
    var groups by mutableStateOf<List<LiveGroup>>(emptyList()); private set
    var rows by mutableStateOf<List<LiveChannel>>(emptyList()); private set
    /** False while a group's channels are being read, so "Nothing here" never flashes. */
    var rowsReady by mutableStateOf(false); private set
    var now by mutableStateOf(System.currentTimeMillis()); private set
    val programs = mutableStateMapOf<String, List<LiveProgram>>()
    var art by mutableStateOf<Pair<String, NuvioCLiveArt>?>(null); private set
    var message by mutableStateOf<String?>(null); private set
    var bells by mutableStateOf<Set<String>>(emptySet()); private set
    var games by mutableStateOf<List<LiveGame>>(emptyList()); private set
    var gameChannels by mutableStateOf<Map<String, List<LiveChannel>>>(emptyMap()); private set
    var gamesReady by mutableStateOf(false); private set
    /** Round 117: no league answered, which is not the same as no games. */
    var gamesFailed by mutableStateOf(false); private set
    var day by mutableStateOf(0); private set
    var mine by mutableStateOf(false); private set

    /** Round 119: how many games are being looked up in the guide. */
    var finding by mutableStateOf(0); private set
    /** The listings under the highlight are still being read. */
    val guideWaits: Boolean get() = rows.getOrNull(pos.row)?.let { it.key !in programs } == true
    /** No channel near the highlight has a guide yet. */
    val guideBare: Boolean get() = rows.isNotEmpty() && programs.values.all { it.isEmpty() }

    val config = NuvioCLivePrefs.config
    private var loadRows: Job? = null
    private var loadPrograms: Job? = null
    private var loadArt: Job? = null
    private var loadGames: Job? = null
    private var said: Job? = null
    private val asked = HashSet<Int>()
    private var greeted = false

    init {
        repo.start()
        bells = NuvioCLivePrefs.reminders(context).toSet()
        viewModelScope.launch { repo.changes.drop(1).collect { reload(keep = true) } }
        viewModelScope.launch { while (isActive) { delay(20_000); now = System.currentTimeMillis(); if (pos.tab == NuvioCLiveNav.GUIDE) pos = pos.copy(from = maxOf(pos.from, NuvioCLiveRules.floor(now)), time = maxOf(pos.time, NuvioCLiveRules.floor(now))) } }
    }

    /** Runs each time the page shows. Returns true when the last channel should start by itself. */
    fun open(sports: Boolean = false): Boolean { // [sports] round 132: this is the Sports page
        NuvioCLiveSession.forProfile(com.nuvio.tv.core.nuvioc.NuvioCActiveProfile.id())
        repo.start()
        now = System.currentTimeMillis()
        bells = NuvioCLivePrefs.reminders(context).toSet()
        val cfg = config.value
        val first = !greeted
        greeted = true
        if (NuvioCLiveNav.SPLIT) {
            if (sports && first) { pos = NuvioCLiveNav.settle(pos.copy(tab = NuvioCLiveNav.SPORTS, head = NuvioCLiveNav.MULTI, zone = Zone.DAYS)); toGame = com.nuvio.tv.NuvioCFeatures.LIVE_FIRST_GAME_129 }
            else if (!sports && first) pos = pos.copy(tab = if (cfg.openGuide) NuvioCLiveNav.GUIDE else NuvioCLiveNav.CHANNELS, head = NuvioCLiveNav.VIEW)
        } else if (first && cfg.openGuide) pos = pos.copy(tab = NuvioCLiveNav.GUIDE, head = NuvioCLiveNav.GUIDE)
        else if (first && cfg.openSports) pos = NuvioCLiveNav.settle(pos.copy(tab = NuvioCLiveNav.SPORTS, head = NuvioCLiveNav.SPORTS, zone = Zone.DAYS)).also { toGame = com.nuvio.tv.NuvioCFeatures.LIVE_FIRST_GAME_129 } // round 126, 129
        if (NuvioCLiveSession.openGuide && !(sports && NuvioCLiveNav.SPLIT)) pos = pos.copy(tab = NuvioCLiveNav.GUIDE, head = NuvioCLiveNav.GUIDE, zone = Zone.LIST)
        if (pos.tab == NuvioCLiveNav.GUIDE) pos = pos.copy(time = now, from = NuvioCLiveRules.floor(now))
        reload(keep = !first)
        repo.freshen()
        val last = first && !sports && cfg.startLast && cfg.recent.isNotEmpty() && NuvioCLivePrefs.providers.value.isNotEmpty()
        if (!last && com.nuvio.tv.NuvioCFeatures.LIVE_ENDING_129) ending()
        return last
    }

    /** Round 129: the subscription that ends first, once a day in its last week. */
    private fun ending() {
        val zone = ZoneId.systemDefault()
        val (p, text) = NuvioCLivePrefs.providers.value.sortedBy { it.expiresMs }.firstNotNullOfOrNull { p ->
            com.nuvio.tv.core.nuvioc.NuvioCRound129Rules.ending(p.name, p.expiresMs, now, zone, NuvioCLivePrefs.note(context, "ending", p.id))?.let { p to it }
        } ?: return
        NuvioCLivePrefs.setNote(context, "ending", p.id, LocalDate.now(zone).toString())
        said?.cancel()
        said = viewModelScope.launch { delay(1_200); message = text; delay(7_000); message = null }
    }

    // round 129 LIVE_FIRST_GAME_129: the highlight goes to the first game once there is one, and stays with the first while leagues come in
    private var toGame = false
    /** A key was pressed: it stays where you are. */
    fun settleHere() { toGame = false }
    private fun waitsForGame(before: Pos, after: Pos) = com.nuvio.tv.NuvioCFeatures.LIVE_FIRST_GAME_129 && after.tab == NuvioCLiveNav.SPORTS && before.zone == Zone.HEAD && after.zone == Zone.DAYS && !gamesReady

    fun reload(keep: Boolean) {
        viewModelScope.launch {
            if (repo.setup.value != null) { stage = NuvioCLiveStage.ADD; return@launch } // the first import is still running: its page shows how far it is
            if (NuvioCLivePrefs.providers.value.isEmpty()) { stage = NuvioCLiveStage.ADD; rows = emptyList(); groups = emptyList(); return@launch }
            val name = groups.getOrNull(pos.group)?.name
            val list = repo.groups()
            if (NuvioCLivePrefs.shownPlaylist() == null && list.none { it.special == null } && list.all { it.count == 0 }) { groups = list; stage = NuvioCLiveStage.CHOOSE; return@launch }
            groups = list
            val saved = config.value.group
            val at = (if (keep) list.indexOfFirst { it.name == name } else -1).takeIf { it >= 0 } ?: list.indexOfFirst { it.name == saved && it.count > 0 }.takeIf { it >= 0 }
                ?: list.indexOfFirst { it.count > 0 }.coerceAtLeast(0)
            if (at != pos.group) pos = pos.copy(group = at, row = 0)
            readRows(wait = 0)
            if (pos.tab == NuvioCLiveNav.SPORTS) readGames()
        }
    }

    private fun readRows(wait: Long) {
        drop(keep = false) // round 125: the list is about to be another one
        loadRows?.cancel()
        rowsReady = false
        val g = groups.getOrNull(pos.group) ?: return
        loadRows = viewModelScope.launch {
            delay(wait)
            val list = repo.channels(g)
            programs.clear(); asked.clear()
            rows = list; rowsReady = true
            val was = NuvioCLiveSession.current
            if (was != null) { list.indexOfFirst { it.key == was }.takeIf { it >= 0 }?.let { pos = pos.copy(row = it) }; NuvioCLiveSession.current = null }
            NuvioCLiveSession.openGuide = false
            stage = NuvioCLiveStage.READY
            pos = NuvioCLiveNav.fit(pos, page())
            // the first real list takes the highlight, unless you are already somewhere else
            if (list.isNotEmpty() && !landed && pos.zone == Zone.GROUPS) pos = pos.copy(zone = Zone.LIST)
            landed = true
            near()
        }
    }
    private var landed = false

    fun page() = NuvioCLiveNav.Page(groups.size, rows.size, if (NuvioCLiveNav.GRID) 0 else liveGames().size, laterGames().size, now, SPAN) { r -> rows.getOrNull(r)?.let { programs[it.key] }.orEmpty() }
        .also { if (NuvioCLiveNav.GRID && com.nuvio.tv.NuvioCFeatures.SPORTS_PARTS_125) it.lines = com.nuvio.tv.core.nuvioc.NuvioCRound125Rules.rows(laterGames().map { g -> g.state }, NuvioCLiveNav.ACROSS) }

    /** Null = let the sidebar have it. */
    fun move(dx: Int, dy: Int, held: Boolean): Boolean {
        toGame = false
        if (moving != null) { shift(dy); return true }
        val before = pos
        movedAt = android.os.SystemClock.uptimeMillis()
        val after = NuvioCLiveNav.move(before, page(), dx, dy, held) ?: return false
        if (after == before) return true
        pos = after
        toGame = waitsForGame(before, after)
        if (after.group != before.group) { groups.getOrNull(after.group)?.let { NuvioCLivePrefs.group(context, it.name) }; rows = emptyList(); readRows(wait = 110) }
        if (after.tab != before.tab && after.tab == NuvioCLiveNav.SPORTS) readGames()
        near()
        return true
    }

    /** Back: tabs first, then the sidebar. */
    fun back(): Boolean = if (moving != null) { drop(keep = false); true } else if (NuvioCLiveNav.SPLIT) NuvioCLiveNav.back(pos, page())?.let { pos = it; near(); true } ?: false else when (pos.zone) {
        Zone.HEAD -> false
        Zone.PANEL -> if (rows.isNotEmpty()) { pos = pos.copy(zone = Zone.LIST); true } else { pos = NuvioCLiveNav.settle(pos.copy(zone = Zone.HEAD, head = pos.tab)); true }
        else -> { pos = NuvioCLiveNav.settle(pos.copy(zone = Zone.HEAD, head = pos.tab)); true }
    }

    /** Round 116: shows one playlist, or all of them ("" ), in Channels, Guide and the player's list. */
    fun playlist(id: String) {
        if (id == config.value.playlist) return
        NuvioCLivePrefs.playlist(context, id)
        pos = pos.copy(group = 0, row = 0, away = false)
        rows = emptyList()
        reload(keep = false)
    }

    /** Round 132: the list or the guide, from the button that says so; the highlight stays on it. */
    fun turn() {
        val to = if (pos.tab == NuvioCLiveNav.GUIDE) NuvioCLiveNav.CHANNELS else NuvioCLiveNav.GUIDE
        pos = NuvioCLiveNav.settle(NuvioCLiveNav.open(pos, to, page()).copy(zone = Zone.HEAD, head = NuvioCLiveNav.VIEW))
        near()
    }
    /** Round 133 LIVE_TABS_133: OK on a tab opens it; the highlight stays there, so the next one is a press away. On the tab already open it goes into the page. */
    fun toTab(tab: Int) {
        if (tab == pos.tab) { enterPage(); return }
        pos = NuvioCLiveNav.settle(NuvioCLiveNav.open(pos, tab, page()).copy(zone = Zone.HEAD, head = tab))
        if (tab == NuvioCLiveNav.SPORTS) readGames()
        near()
    }
    /** Round 132: Back has something to do on this page. */
    val canBack: Boolean get() = moving != null || (if (NuvioCLiveNav.SPLIT) NuvioCLiveNav.back(pos, page()) != null else pos.zone != Zone.HEAD)

    fun enterPage() { val before = pos; pos = NuvioCLiveNav.settle(NuvioCLiveNav.enter(pos, page())); toGame = waitsForGame(before, pos); near() }

    // ---- round 129 LIVE_GUIDE_DAY_129 ----
    /** Listings are read up to here. */
    private var until = 0L
    fun jumps() = com.nuvio.tv.core.nuvioc.NuvioCRound129Rules.jumps(now, ZoneId.systemDefault())
    fun jump(to: Long) {
        val t = maxOf(to, now)
        val from = NuvioCLiveRules.floor(t)
        pos = NuvioCLiveNav.settle(NuvioCLiveNav.fit(pos.copy(zone = Zone.LIST, time = t, from = from), page()))
        near()
    }
    fun land(zone: Zone) { pos = NuvioCLiveNav.settle(NuvioCLiveNav.fit(pos.copy(zone = zone), page())); near() }

    // ---- listings near the highlight ----

    private fun near() {
        val reach = if (com.nuvio.tv.NuvioCFeatures.LIVE_GUIDE_DAY_129) com.nuvio.tv.core.nuvioc.NuvioCRound129Rules.reach(System.currentTimeMillis(), if (pos.tab == NuvioCLiveNav.GUIDE) pos.from else 0L) else 0L
        if (reach > until + 6 * 3_600_000L) { until = reach; asked.clear() } // further along than what is here: the same lines once more, longer
        val block = pos.row / BLOCK
        val want = (block - 1..block + 1).filter { it >= 0 && it * BLOCK < rows.size && it !in asked }
        if (want.isNotEmpty() && pos.tab != NuvioCLiveNav.SPORTS) {
            asked += want
            val list = want.flatMap { rows.drop(it * BLOCK).take(BLOCK) }
            loadPrograms = viewModelScope.launch {
                val t = System.currentTimeMillis()
                val got = repo.programs(list, NuvioCLiveRules.floor(t), maxOf(t + 36 * 3_600_000L, until))
                if (programs.size > 400) { val keep = rows.drop(maxOf(0, pos.row - 60)).take(120).map { it.key }.toSet(); programs.keys.retainAll(keep); asked.retainAll { it in block - 3..block + 3 } }
                programs.putAll(got)
                picture()
            }
        }
        picture()
    }

    /** The programme under the highlight. */
    fun here(): LiveProgram? = rows.getOrNull(pos.row)?.let { programs[it.key] }?.let { NuvioCLiveRules.at(it, if (pos.tab == NuvioCLiveNav.GUIDE) pos.time else now) }

    private fun picture() {
        loadArt?.cancel()
        val p = here() ?: return
        if (art?.first == p.title) return
        loadArt = viewModelScope.launch { delay(350); repo.art(p)?.let { art = p.title to it } }
    }

    // ---- actions ----

    fun say(text: String) { said?.cancel(); message = text; said = viewModelScope.launch { delay(3_200); message = null } }

    fun favourite(ch: LiveChannel) {
        NuvioCLivePrefs.toggleFavourite(context, ch.key)
        refreshSpecial()
    }

    // round 125 LIVE_FAV_ORDER_125: a favourite being moved
    /** Its key; null when none is. */
    var moving by mutableStateOf<String?>(null); private set
    private var before: Pair<List<LiveChannel>, Int>? = null
    val inFavourites: Boolean get() = groups.getOrNull(pos.group)?.special == LiveGroup.Special.FAVOURITES

    fun lift(ch: LiveChannel) {
        val at = rows.indexOfFirst { it.key == ch.key }
        if (at < 0 || rows.size < 2) return
        before = rows to at
        pos = NuvioCLiveNav.settle(pos.copy(zone = Zone.LIST, row = at)); moving = ch.key
        said?.cancel(); message = "Up and Down move ${ch.name}. OK keeps it there, Back puts it back."
    }

    private fun shift(by: Int) {
        val at = pos.row; val to = at + by
        if (by == 0 || to !in rows.indices || rows.getOrNull(at)?.key != moving) return
        rows = rows.toMutableList().apply { add(to, removeAt(at)) }
        pos = NuvioCLiveNav.settle(pos.copy(row = to))
        near()
    }

    fun drop(keep: Boolean) {
        if (moving == null) return
        val old = before
        moving = null; before = null; message = null
        if (keep) NuvioCLivePrefs.list(context, "fav", com.nuvio.tv.core.nuvioc.NuvioCRound125Rules.merged(config.value.favourites, rows.map { it.key }))
        else if (old != null) { rows = old.first; pos = NuvioCLiveNav.fit(pos.copy(row = old.second), page()) }
    }

    fun hide(ch: LiveChannel) { NuvioCLivePrefs.list(context, "hidden", config.value.hidden + ch.key); say("Hidden. Bring it back in Settings, Live TV."); readRows(0) }

    private fun refreshSpecial() {
        viewModelScope.launch {
            groups = repo.groups()
            pos = NuvioCLiveNav.fit(pos, page())
            if (groups.getOrNull(pos.group)?.special != null) readRows(0)
        }
    }

    fun bell(start: Long, title: String, channel: String) {
        val on = NuvioCLivePrefs.toggleReminder(context, start, title, channel)
        bells = NuvioCLivePrefs.reminders(context).toSet()
        say(if (on) "Reminder set for ${nuvioCLiveDay(start)}${nuvioCLiveClock(start)}" else "Reminder removed")
    }
    fun hasBell(start: Long, title: String) = bells.any { it.startsWith("$start|") && it.split('|').getOrNull(1) == title.replace('|', ' ') }

    fun play(ch: LiveChannel, version: Int? = null, list: List<LiveChannel> = rows, name: String = groups.getOrNull(pos.group)?.name.orEmpty()) {
        NuvioCLiveSession.start = NuvioCLiveSession.Start(ch, if (list.any { it.key == ch.key }) list else listOf(ch) + list, name, version)
    }

    fun multi(add: LiveChannel?) {
        val old = NuvioCLiveSession.panes
        val max = nuvioCLivePanes(context)
        val list = when { add == null -> old; old.any { it.key == add.key } -> old; else -> old.take(max - 1) + add }
        NuvioCLiveSession.start = NuvioCLiveSession.Start(null, rows, groups.getOrNull(pos.group)?.name.orEmpty(), multi = list.take(max))
    }

    suspend fun last(): LiveChannel? = repo.byKeys(config.value.recent.take(1)).firstOrNull()

    fun fix(ch: LiveChannel, gid: String) { viewModelScope.launch { repo.fixGuide(ch, gid) } }

    /** Search: on now first, then later. */
    internal suspend fun results(text: String, play: (LiveChannel, Int?) -> Unit): List<LiveOption> {
        val (channels, later) = repo.search(text)
        val t = System.currentTimeMillis()
        val on = repo.programs(channels, t, t + 60_000)
        val seen = channels.map { it.key }.toMutableSet()
        val (live, soon) = later.partition { it.second.start <= t }
        return channels.map { ch -> LiveOption(ch.name, on[ch.key]?.firstOrNull()?.title.orEmpty()) { play(ch, null) } } +
            live.filter { seen.add(it.first.key) }.map { (ch, p) -> LiveOption(p.title, "On now, ${ch.name}") { play(ch, null) } } +
            soon.map { (ch, p) -> LiveOption(p.title, "${nuvioCLiveDay(p.start)}${nuvioCLiveClock(p.start)}, ${ch.name}. OK to be reminded.") { bell(p.start, p.title, ch.key) } }
    }

    // ---- Sports ----

    fun day(): LocalDate = LocalDate.now().plusDays(day.toLong())
    private fun shown() = NuvioCLiveSports.order(games.filter { !mine || NuvioCLiveSports.isMine(it, config.value.teams) }, config.value.teams)
    fun liveGames(): List<LiveGame> = if (pos.tab != NuvioCLiveNav.SPORTS) emptyList() else shown().filter { it.live }
    /** Round 118: with the grid this is every game: live, then to come, then finished. */
    fun laterGames(): List<LiveGame> = if (pos.tab != NuvioCLiveNav.SPORTS) emptyList()
        else if (NuvioCLiveNav.GRID) shown().sortedBy { NuvioCRound118Rules.turn(it.state) }
        else shown().filter { !it.live }.sortedBy { if (it.state == "post") 1 else 0 }

    fun toDay(i: Int) { if (day != i) { pos = pos.copy(later = 0); day = i; games = emptyList(); gameChannels = emptyMap(); gamesReady = false; readGames() } }
    /** False when no team is followed yet. */
    fun onlyMine(on: Boolean): Boolean { if (on && config.value.teams.isEmpty()) { say((if (com.nuvio.tv.NuvioCFeatures.SPORTS_OK_132) "Press OK" else "Hold OK") + " on a game to follow a team, or add teams in Settings, Live TV."); return false }; mine = on; pos = NuvioCLiveNav.fit(pos, page()); return true }
    fun hideScores(on: Boolean) = NuvioCLivePrefs.flag(context, "scores", on)

    fun pill(i: Int) {
        when (i) {
            in 0 until NuvioCLiveNav.DAY_PILLS -> if (day != i) { day = i; games = emptyList(); gameChannels = emptyMap(); gamesReady = false; readGames() }
            NuvioCLiveNav.MINE -> if (config.value.teams.isEmpty() && !mine) say((if (com.nuvio.tv.NuvioCFeatures.SPORTS_OK_132) "Press OK" else "Hold OK") + " on a game to follow a team, or add teams in Settings, Live TV.") else mine = !mine
            else -> NuvioCLivePrefs.flag(context, "scores", !config.value.hideScores)
        }
    }

    fun follow(team: String) { NuvioCLivePrefs.toggleTeam(context, team); repo.ringTeams(games, gameChannels); bells = NuvioCLivePrefs.reminders(context).toSet() }
    fun wrongChannel(g: LiveGame, ch: LiveChannel) {
        NuvioCLivePrefs.setNote(context, "team", g.home.name, ch.key)
        gameChannels = gameChannels + (g.id to (listOf(ch) + gameChannels[g.id].orEmpty().filter { it.key != ch.key }))
        say("Remembered for ${g.home.short}")
    }

    private var movedAt = 0L // round 133: when a key last moved the highlight

    private fun readGames() {
        loadGames?.cancel()
        if (com.nuvio.tv.NuvioCFeatures.SPORTS_BOARD_133) { readGames133(); return }
        val leagues = NuvioCLiveSports.LEAGUES.filter { it.id in config.value.leagues }
        val date = day(); val zone = ZoneId.systemDefault()
        loadGames = viewModelScope.launch {
            var found = emptyMap<String, List<LiveChannel>>()
            var known = 0
            // round 125 SPORTS_FAST_125: the search runs beside the scoreboards and starts with the first league that answers
            val fast = com.nuvio.tv.NuvioCFeatures.SPORTS_FAST_125
            val more = kotlinx.coroutines.channels.Channel<Unit>(kotlinx.coroutines.channels.Channel.CONFLATED)
            if (fast) launch {
                var last = emptySet<String>()
                for (u in more) {
                    val ask = games.filter { it.state != "post" }
                    val ids = ask.map { "${it.id}@${it.start}" }.toSet()
                    if (ids == last) continue
                    last = ids
                    finding = ask.count { it.id !in gameChannels }
                    try {
                        // the ones being watched for now first, in handfuls, so their channels show without waiting for the rest
                        com.nuvio.tv.core.nuvioc.NuvioCRound125Rules.soonest(ask, System.currentTimeMillis(), { it.live }, { it.start }).chunked(12).forEach { part ->
                            gameChannels = gameChannels + repo.findGames(part)
                            finding = ask.count { it.id !in gameChannels }
                        }
                        repo.ringTeams(ask, gameChannels)
                        bells = NuvioCLivePrefs.reminders(context).toSet()
                    } finally { finding = 0 }
                }
            }
            suspend fun read(list: List<NuvioCLiveSports.League>) {
                var answered = 0
                list.chunked(3).forEach { part ->
                    val got = kotlinx.coroutines.coroutineScope { part.map { l -> async { l to repo.scoreboard(l, date, zone) } }.awaitAll().toMap() }
                    answered += got.values.count { it != null }
                    val gone = got.filterValues { it != null }.keys.map { it.id }.toSet() // no answer keeps what was there
                    val all = games.filter { it.leagueId !in gone } + got.values.filterNotNull().flatten()
                    val under = if (toGame) null else if (NuvioCLiveNav.GRID && pos.zone == Zone.LATER) laterGames().getOrNull(pos.later)?.id else null
                    games = all.sortedWith(compareBy({ g -> leagues.indexOfFirst { it.id == g.leagueId }.takeIf { g.live } ?: 0 }, { it.start }))
                    // round 118: a game that starts moves to the front; the highlight stays on the game it was on
                    if (under != null) laterGames().indexOfFirst { it.id == under }.takeIf { it >= 0 }?.let { pos = pos.copy(later = it) }
                    pos = NuvioCLiveNav.fit(pos, page())
                    if (toGame && pos.tab == NuvioCLiveNav.SPORTS) pos = NuvioCLiveNav.settle(NuvioCLiveNav.enter(pos.copy(zone = Zone.HEAD), page())) // round 129
                    if (fast) more.trySend(Unit)
                }
                if (list.size == leagues.size) gamesFailed = answered == 0 && leagues.isNotEmpty()
            }
            gamesFailed = false
            read(leagues)
            gamesReady = true
            toGame = false
            while (isActive) {
                if (!fast && games.size != known) { known = games.size; val ask = games.filter { it.state != "post" }; if (gameChannels.isEmpty()) finding = ask.size; try { found = repo.findGames(ask) } finally { finding = 0 }; gameChannels = found }
                delay(30_000)
                val t = System.currentTimeMillis()
                val busy = games.filter { it.live || (it.state == "pre" && it.start < t) }.map { it.leagueId }.toSet()
                if (gamesFailed && pos.tab == NuvioCLiveNav.SPORTS && !repo.playing) read(leagues)
                else if (busy.isNotEmpty() && pos.tab == NuvioCLiveNav.SPORTS && !repo.playing) read(leagues.filter { it.id in busy })
            }
        }
    }

    /**
     * Round 133 SPORTS_BOARD_133: the games as last seen stand there at once, the new ones take their place in one go instead of league by
     * league, and nothing changes its place while the highlight is on the move.
     */
    private fun readGames133() {
        val leagues = NuvioCLiveSports.LEAGUES.filter { it.id in config.value.leagues }
        val date = day(); val zone = ZoneId.systemDefault(); val today = day == 0
        loadGames = viewModelScope.launch {
            val more = kotlinx.coroutines.channels.Channel<Unit>(kotlinx.coroutines.channels.Channel.CONFLATED)
            launch {
                var last = emptySet<String>()
                for (u in more) {
                    val ask = games.filter { it.state != "post" }
                    val ids = ask.map { "${it.id}@${it.start}" }.toSet()
                    if (ids == last) continue
                    last = ids
                    finding = ask.count { it.id !in gameChannels }
                    try {
                        com.nuvio.tv.core.nuvioc.NuvioCRound125Rules.soonest(ask, System.currentTimeMillis(), { it.live }, { it.start }).chunked(12).forEach { part ->
                            val got = repo.findGames(part)
                            if (got.any { (k, v) -> gameChannels[k] != v }) gameChannels = gameChannels + got
                            finding = ask.count { it.id !in gameChannels }
                        }
                        repo.ringTeams(ask, gameChannels)
                        bells = NuvioCLivePrefs.reminders(context).toSet()
                    } finally { finding = 0 }
                }
            }
            suspend fun put(got: Map<NuvioCLiveSports.League, List<LiveGame>?>) {
                val gone = got.filterValues { it != null }.keys.map { it.id }.toSet() // no answer keeps what was there
                val all = games.filter { it.leagueId !in gone } + got.values.filterNotNull().flatten()
                val next = all.sortedWith(compareBy({ g -> leagues.indexOfFirst { it.id == g.leagueId }.takeIf { g.live } ?: 0 }, { it.start }))
                if (next == games) return
                val quiet = com.nuvio.tv.core.nuvioc.NuvioCRound133Rules.QUIET_MS
                if (games.isNotEmpty()) while (android.os.SystemClock.uptimeMillis() - movedAt < quiet) delay(150)
                val under = if (toGame) null else if (pos.zone == Zone.LATER) laterGames().getOrNull(pos.later)?.id else null
                games = next
                if (under != null) laterGames().indexOfFirst { it.id == under }.takeIf { it >= 0 }?.let { pos = pos.copy(later = it) }
                pos = NuvioCLiveNav.fit(pos, page())
                if (toGame && pos.tab == NuvioCLiveNav.SPORTS) pos = NuvioCLiveNav.settle(NuvioCLiveNav.enter(pos.copy(zone = Zone.HEAD), page()))
                more.trySend(Unit)
            }
            suspend fun read(list: List<NuvioCLiveSports.League>, first: Boolean = false) = kotlinx.coroutines.coroutineScope {
                val got = LinkedHashMap<NuvioCLiveSports.League, List<LiveGame>?>()
                val gate = kotlinx.coroutines.sync.Semaphore(4)
                val asks = list.map { l -> launch { gate.acquire(); try { got[l] = repo.scoreboard(l, date, zone) } finally { gate.release() } } }
                // the very first time there is nothing to show yet: after a moment, what has come so far
                if (first && games.isEmpty() && kotlinx.coroutines.withTimeoutOrNull(2_500) { asks.forEach { it.join() } } == null && got.values.any { !it.isNullOrEmpty() }) put(LinkedHashMap(got))
                asks.forEach { it.join() }
                put(got)
                if (list.size == leagues.size) gamesFailed = got.values.all { it == null } && leagues.isNotEmpty()
                if (today && got.values.any { it != null }) repo.saveGames(date, games)
            }
            if (today && games.isEmpty()) {
                val ids = leagues.map { it.id }.toSet()
                repo.savedGames(date).filter { it.leagueId in ids }.takeIf { it.isNotEmpty() }?.let { old -> put(old.groupBy { g -> leagues.first { it.id == g.leagueId } }) }
            }
            if (games.isNotEmpty()) more.trySend(Unit)
            gamesFailed = false
            read(leagues, first = true)
            gamesReady = true
            toGame = false
            var tick = 0
            while (isActive) {
                delay(30_000)
                tick++
                if (pos.tab != NuvioCLiveNav.SPORTS || repo.playing) continue
                val t = System.currentTimeMillis()
                val busy = games.filter { it.live || (it.state == "pre" && !it.allDay && it.start < t) }.map { it.leagueId }
                    .filter { com.nuvio.tv.data.nuvioc.live.NuvioCLiveMore133.let { m -> !m.once(it) && (!m.slow(it) || tick % 4 == 0) } }.toSet()
                if (gamesFailed) read(leagues) else if (busy.isNotEmpty()) read(leagues.filter { it.id in busy })
            }
        }
    }

    /** Round 133: other leagues were ticked in Filter. */
    fun leagues(ids: List<String>) { NuvioCLivePrefs.list(context, "leagues", ids); games = games.filter { it.leagueId in ids }; pos = NuvioCLiveNav.fit(pos, page()); gamesReady = false; readGames() }

    fun leave() { loadGames?.cancel(); loadGames = null }
    fun resumeGames() { if (pos.tab == NuvioCLiveNav.SPORTS && loadGames == null) readGames() }

    companion object {
        /** The time across the Guide: 2 h 50 min; round 114 LIVE_LOOK_114 2 h 6 min, so more names fit their block. */
        val SPAN = (if (com.nuvio.tv.NuvioCFeatures.LIVE_LOOK_114) (if (com.nuvio.tv.NuvioCFeatures.LIVE_WIDE_125) 108 else if (com.nuvio.tv.NuvioCFeatures.LIVE_NAMES_117) 117 else 126) else 170) * 60_000L
        private const val BLOCK = 12
    }
}

internal fun nuvioCLivePanes(context: Context): Int = NuvioCLivePrefs.panes(context).takeIf { it in 2..4 } ?: if (com.nuvio.tv.ui.screens.settings.MemoryBudget.isLowRamTier) 2 else 4
