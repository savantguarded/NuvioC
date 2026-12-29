package com.nuvio.tv.data.nuvioc.live

// [fork] Nuvio C round 111 LIVE_TV_111: brings channels and the guide in, and answers what the screens ask. Updates run one at
// a time and wait while something plays, so they never cost a picture.

import android.content.Context
import android.util.Log
import android.util.Xml
import com.nuvio.stalker.StalkerException
import com.nuvio.tv.core.nuvioc.live.LiveChannel
import com.nuvio.tv.core.nuvioc.live.LiveFail
import com.nuvio.tv.core.nuvioc.live.LiveFailure
import com.nuvio.tv.core.nuvioc.live.LiveGroup
import com.nuvio.tv.core.nuvioc.live.LiveKind
import com.nuvio.tv.core.nuvioc.live.LiveProgram
import com.nuvio.tv.core.nuvioc.live.LiveProvider
import com.nuvio.tv.core.nuvioc.live.LiveRaw
import com.nuvio.tv.core.nuvioc.live.LiveSetup
import com.nuvio.tv.core.nuvioc.live.LiveVersion
import com.nuvio.tv.core.nuvioc.live.NuvioCLiveRules
import com.nuvio.tv.core.nuvioc.live.NuvioCM3u
import com.nuvio.tv.core.nuvioc.live.NuvioCXmltv
import com.nuvio.tv.core.nuvioc.live.NuvioCXtream
import com.nuvio.tv.core.tmdb.TmdbService
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import org.xmlpull.v1.XmlPullParser
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class NuvioCLiveRepo @Inject constructor(@ApplicationContext private val context: Context, private val tmdb: TmdbService) {
    private val db by lazy { NuvioCLiveDb(context) }
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO.limitedParallelism(2))
    private val lock = Mutex()
    private var auto: Job? = null

    /** What an update is doing, in words; null when idle. */
    private val _busy = MutableStateFlow<String?>(null)
    val busy: StateFlow<String?> = _busy.asStateFlow()
    /** Round 112: the first import of a new provider, for the page that shows it; it runs on when that page closes. */
    private val _setup = MutableStateFlow<LiveSetup?>(null)
    val setup: StateFlow<LiveSetup?> = _setup.asStateFlow()
    /** Why the last one failed, in words, until the next try. */
    @Volatile var setupFail: String? = null
        private set

    private fun counted(add: (LiveRaw) -> Unit): (LiveRaw) -> Unit {
        if (_setup.value == null) return add
        var n = 0
        val sample = ArrayList<Pair<String, String>>()
        _setup.value = _setup.value?.copy(step = 1, count = 0, sample = emptyList())
        return { c ->
            add(c)
            n++
            if (sample.size < 20 && c.logo.isNotEmpty() && (n % 7 == 1 || n > 400) && sample.none { it.second == c.logo }) sample += c.name to c.logo
            if (n % 200 == 0 || (n < 200 && n % 25 == 0)) _setup.value = _setup.value?.copy(step = 1, count = n, sample = sample.toList())
        }
    }

    /** Goes up whenever channels or the guide changed, so open screens read again. */
    private val _changes = MutableStateFlow(0)
    val changes: StateFlow<Int> = _changes.asStateFlow()
    @Volatile var playing = false

    fun start() = NuvioCLivePrefs.load(context)

    // ---- reading ----

    suspend fun groups(): List<LiveGroup> = io {
        val cfg = NuvioCLivePrefs.config.value
        val pid = NuvioCLivePrefs.shownPlaylist() // round 116
        val recent = NuvioCLiveRules.ofPlaylist(cfg.recent, pid)
        buildList {
            add(LiveGroup("Favourites", db.byKeys(NuvioCLiveRules.ofPlaylist(cfg.favourites, pid)).size, special = LiveGroup.Special.FAVOURITES))
            if (recent.isNotEmpty()) add(LiveGroup("Recent", recent.size, special = LiveGroup.Special.RECENT))
            addAll(db.groups(pid, keptOnly = true))
        }
    }

    suspend fun allGroups(): List<LiveGroup> = io { db.groups(null, keptOnly = false) }

    suspend fun keepGroups(names: Set<String>) {
        io { db.keep(names); forgetGames() }
        _changes.value++
        updateLater(guideOnly = true) // the guide of newly kept channels
    }

    suspend fun channels(g: LiveGroup): List<LiveChannel> = io {
        val cfg = NuvioCLivePrefs.config.value
        val pid = NuvioCLivePrefs.shownPlaylist()
        when (g.special) {
            LiveGroup.Special.FAVOURITES -> db.byKeys(NuvioCLiveRules.ofPlaylist(cfg.favourites, pid))
            LiveGroup.Special.RECENT -> db.byKeys(NuvioCLiveRules.ofPlaylist(cfg.recent, pid))
            null -> db.inGroup(g.name, pid).filter { it.key !in cfg.hidden }
        }
    }

    suspend fun byKeys(keys: List<String>) = io { db.byKeys(keys) }
    suspend fun byGid(gids: Collection<String>) = io { db.byGid(gids) }

    /** Listings by channel key, with the provider's time shift put right. */
    suspend fun programs(list: List<LiveChannel>, from: Long, to: Long): Map<String, List<LiveProgram>> = io {
        val shifts = NuvioCLivePrefs.providers.value.associate { it.id to it.shiftMin * 60_000L }
        val span = shifts.values.maxOfOrNull { kotlin.math.abs(it) } ?: 0L
        val by = db.programs(list.map { it.gid }, from - span, to + span)
        list.associate { ch ->
            val s = shifts[ch.pid] ?: 0L
            ch.key to by[ch.gid].orEmpty().let { l -> if (s == 0L) l else l.map { it.copy(start = it.start + s, end = it.end + s) } }
        }
    }

    /** Which channels show which games: game id to channels, best first. */
    suspend fun findGames(games: List<LiveGame>): Map<String, List<LiveChannel>> = io {
        if (games.isEmpty()) return@io emptyMap()
        if (com.nuvio.tv.NuvioCFeatures.SPORTS_FAST_125) return@io findGames125(games)
        val m = NuvioCLiveSports.Matcher(games)
        val shift = NuvioCLivePrefs.providers.value.associate { it.id to it.shiftMin * 60_000L }
        db.eachOn(games.minOf { it.start } - 3_600_000L, games.maxOf { it.start } + 3_600_000L) { gid, s, e, t, d -> (shift[gid.substringBefore('|')] ?: 0L).let { x -> m.guide(gid, s + x, e + x, t, d) } }
        db.eachKept(m::channel)
        val hidden = NuvioCLivePrefs.config.value.hidden
        val byGid = db.byGid(m.gids()).groupBy { it.gid }
        val byKey = db.byKeys(m.keys() + games.mapNotNull { g -> NuvioCLivePrefs.note(context, "team", g.home.name).ifEmpty { null } }).associateBy { it.key }
        games.associate { g ->
            val own = byKey[NuvioCLivePrefs.note(context, "team", g.home.name)]
            g.id to (listOfNotNull(own) + m.found(g.id).flatMap { h -> if (h.gid) byGid[h.id].orEmpty() else listOfNotNull(byKey[h.id]) }).distinctBy { it.key }.filter { it.key !in hidden }.take(12)
        }
    }

    // round 125 SPORTS_FAST_125: what was found is kept on the TV until channels or guide change, so a second visit asks nothing
    private val foundLock = Mutex()
    private val foundBy = HashMap<String, List<String>>() // "game@start" to channel keys, best first
    private var foundStamp: String? = null
    private fun foundFile() = context.getSharedPreferences("nuvio_c_live_games", Context.MODE_PRIVATE)
    private fun stamp() = NuvioCLivePrefs.providers.value.joinToString(";") { "${it.id},${it.channelsMs},${it.guideMs},${it.shiftMin}" }
    private fun LiveGame.mark() = "$id@$start"
    private suspend fun forgetGames() = foundLock.withLock { foundBy.clear(); foundStamp = null; foundFile().edit().clear().apply() }

    private suspend fun findGames125(games: List<LiveGame>): Map<String, List<LiveChannel>> {
        val keys = foundLock.withLock {
            val now = stamp()
            if (foundStamp != now) {
                foundBy.clear()
                val f = foundFile()
                if (f.getString("stamp", null) == now) f.getString("found", "").orEmpty().split('\n').forEach { l -> l.split('\t').let { p -> if (p[0].isNotEmpty()) foundBy[p[0]] = p.drop(1).filter(String::isNotEmpty) } }
                foundStamp = now
            }
            val ask = games.filter { it.mark() !in foundBy }
            if (ask.isNotEmpty()) {
                val got = searchGames(ask)
                // a guide that arrived meanwhile makes these stale: used once, not kept
                if (stamp() == now) {
                    foundBy.putAll(got)
                    val old = System.currentTimeMillis() - DAY
                    foundBy.keys.removeAll { (it.substringAfterLast('@').toLongOrNull() ?: 0L) < old }
                    foundFile().edit().putString("stamp", now).putString("found", foundBy.entries.joinToString("\n") { (k, v) -> (listOf(k) + v).joinToString("\t") }).apply()
                }
                games.associate { it.id to (got[it.mark()] ?: foundBy[it.mark()]).orEmpty() }
            } else games.associate { it.id to foundBy[it.mark()].orEmpty() }
        }
        val hidden = NuvioCLivePrefs.config.value.hidden
        val own = games.associate { it.id to NuvioCLivePrefs.note(context, "team", it.home.name) }
        val by = db.byKeys((keys.values.flatten() + own.values.filter { it.isNotEmpty() }).distinct()).associateBy { it.key }
        return games.associate { g -> g.id to (listOf(own[g.id].orEmpty()) + keys[g.id].orEmpty()).distinct().mapNotNull { by[it] }.filter { it.key !in hidden }.take(12) }
    }

    /** Channel keys for each game, by its mark. */
    private fun searchGames(games: List<LiveGame>): Map<String, List<String>> {
        val m = NuvioCLiveSports.Matcher(games)
        val shift = NuvioCLivePrefs.providers.value.associate { it.id to it.shiftMin * 60_000L }
        val slack = shift.values.maxOfOrNull { kotlin.math.abs(it) } ?: 0L
        NuvioCLiveSports.windows(games.flatMap(NuvioCLiveMore133::starts), slack).forEach { w ->
            db.eachStarting(w) { gid, s, e, t, d -> (shift[gid.substringBefore('|')] ?: 0L).let { x -> m.guide(gid, s + x, e + x, t, d) } }
        }
        db.eachKept(m::channel)
        val byGid = db.byGid(m.gids()).groupBy({ it.gid }, { it.key })
        return games.associate { g -> g.mark() to m.found(g.id).flatMap { h -> if (h.gid) byGid[h.id].orEmpty() else listOf(h.id) }.distinct().take(16) }
    }

    private var aheadMs = 0L

    /** Quietly: today's games (and tomorrow's when [tomorrow]) with their channels, so Sports opens with them; bells for followed teams. */
    suspend fun gamesAhead(tomorrow: Boolean) {
        val now = android.os.SystemClock.elapsedRealtime()
        if (NuvioCLivePrefs.providers.value.isEmpty() || (!tomorrow && aheadMs > 0 && now - aheadMs < 30 * 60_000L)) return
        if (!tomorrow) aheadMs = now
        val leagues = NuvioCLiveSports.LEAGUES.filter { it.id in NuvioCLivePrefs.config.value.leagues }
        val zone = java.time.ZoneId.systemDefault()
        for (d in if (tomorrow) 0L..1L else 0L..0L) {
            val games = leagues.flatMap { l -> scoreboard(l, java.time.LocalDate.now().plusDays(d), zone).orEmpty() }.filter { it.state != "post" }
            if (d == 0L && com.nuvio.tv.NuvioCFeatures.SPORTS_BOARD_133) io { if (NuvioCLiveMore133.saved(context, java.time.LocalDate.now()).isEmpty()) NuvioCLiveMore133.save(context, java.time.LocalDate.now(), games) }
            if (games.isNotEmpty()) ringTeams(games, findGames(games))
        }
    }

    /** Round 125 LIVE_TEAM_BELLS_125: a bell for every coming game of a followed team that has not had one. */
    fun ringTeams(games: List<LiveGame>, channels: Map<String, List<LiveChannel>>) {
        val cfg = NuvioCLivePrefs.config.value
        if (!com.nuvio.tv.NuvioCFeatures.LIVE_TEAM_BELLS_125 || !cfg.teamBells || cfg.teams.isEmpty()) return
        com.nuvio.tv.core.nuvioc.NuvioCRound125Rules.bells(games, System.currentTimeMillis(), { it.start }, { it.state }, { NuvioCLiveSports.isMine(it, cfg.teams) }, { it.mark() }, NuvioCLivePrefs.teamBells(context))
            .forEach { g -> NuvioCLivePrefs.ringTeam(context, g, channels[g.id]?.firstOrNull()?.key.orEmpty()) }
    }

    /** One league's games on a day here; null when it did not answer. */
    suspend fun scoreboard(league: NuvioCLiveSports.League, day: java.time.LocalDate, zone: java.time.ZoneId): List<LiveGame>? = io {
        val own = NuvioCLiveMore133.has(league) // round 133: laid out differently
        (if (own) NuvioCLiveMore133.urls(league, day, zone) else NuvioCLiveSports.urls(league.id, day, zone)).mapNotNull { u -> runCatching { NuvioCLiveNet.open(context, u, "") { it.reader().readText().let { text -> if (own) NuvioCLiveMore133.parse(text, league, day, zone) else NuvioCLiveSports.parse(text, league) } } }.onFailure { Log.w(TAG, "scoreboard ${league.id}: ${(it as? LiveFailure)?.why}") }.getOrNull() }
            .takeIf { it.isNotEmpty() }?.flatten()?.distinctBy { it.id }
            ?.filter { java.time.Instant.ofEpochMilli(it.start).atZone(zone).toLocalDate() == day || it.live || it.allDay }
    }

    /** Round 133: today's games as they were last seen, and a new set to keep. */
    suspend fun savedGames(day: java.time.LocalDate): List<LiveGame> = io { NuvioCLiveMore133.saved(context, day) }
    suspend fun saveGames(day: java.time.LocalDate, games: List<LiveGame>) = io { NuvioCLiveMore133.save(context, day, games) }

    /** Team names of a league, for choosing whom to follow. */
    suspend fun teams(leagueId: String): List<String> = io {
        runCatching { NuvioCLiveNet.open(context, "https://site.api.espn.com/apis/site/v2/sports/$leagueId/teams?limit=400", "") { NuvioCLiveSports.teams(it.reader().readText()) } }.getOrDefault(emptyList())
    }

    suspend fun search(text: String): Pair<List<LiveChannel>, List<Pair<LiveChannel, LiveProgram>>> = io {
        if (text.isBlank()) return@io db.byKeys(NuvioCLivePrefs.config.value.favourites).take(8) to emptyList()
        val found = db.searchPrograms(text, System.currentTimeMillis(), 40)
        val by = db.byGid(found.map { it.first }.distinct()).associateBy { it.gid }
        db.searchChannels(text, 6) to found.mapNotNull { (g, p) -> by[g]?.let { it to p } }.take(12)
    }
    suspend fun guideNames(text: String) = io { db.guideNames(text, 40) }
    suspend fun fixGuide(channel: LiveChannel, gid: String) { io { db.fixGuide(channel.key, gid); forgetGames() }; _changes.value++; updateLater(guideOnly = true) }

    // ---- updating ----

    /** Called when Live TV opens: brings in what is a day old (channels) or half a day old (guide), after the page has settled. */
    fun freshen() {
        if (auto?.isActive == true) return
        auto = scope.launch {
            delay(6_000)
            while (playing) delay(30_000)
            val now = System.currentTimeMillis()
            val list = NuvioCLivePrefs.providers.value
            list.filter { now - it.channelsMs > DAY }.forEach { runCatching { update(it.id, channels = true, guide = true) } }
            NuvioCLivePrefs.providers.value.filter { now - it.guideMs > DAY / 2 && now - it.channelsMs <= DAY }.forEach { runCatching { update(it.id, channels = false, guide = true) } }
            if (com.nuvio.tv.NuvioCFeatures.SPORTS_FAST_125 && !playing) runCatching { gamesAhead(tomorrow = false) } // round 125
        }
    }

    fun updateLater(pid: String? = null, guideOnly: Boolean = false) {
        scope.launch { NuvioCLivePrefs.providers.value.filter { pid == null || it.id == pid }.forEach { runCatching { update(it.id, channels = !guideOnly, guide = true) } } }
    }

    /** Checks a new provider by bringing its channels in; the guide follows in the background. */
    /** Runs to its end even if the page that asked goes away, as it does the moment the channels arrive. */
    suspend fun add(p: LiveProvider): LiveFail? = scope.async { addNow(p) }.await()

    private suspend fun addNow(p: LiveProvider): LiveFail? {
        // an Xtream login inside an M3U link gives a better list, the guide and the stream limit
        val login = if (p.kind == LiveKind.M3U) NuvioCLiveRules.loginIn(p.url) else null
        val first = if (login != null) p.copy(kind = LiveKind.XTREAM, url = login.first, user = login.second, pass = login.third) else p.copy(url = if (p.kind == LiveKind.XTREAM) NuvioCLiveRules.server(p.url) else p.url.trim())
        var why = tryAdd(first)
        if (why != null && login != null) why = tryAdd(p)
        return why
    }

    private suspend fun tryAdd(p: LiveProvider): LiveFail? {
        NuvioCLivePrefs.saveProviders(context, NuvioCLivePrefs.providers.value.filter { it.id != p.id } + p)
        setupFail = null
        _setup.value = LiveSetup(p.name)
        val why = try { update(p.id, channels = true, guide = false) } finally { _setup.value = null }
        if (why != null) { setupFail = why.text; remove(p.id) } else { updateLater(p.id, guideOnly = true); _changes.value++ }
        return why
    }

    suspend fun remove(pid: String) {
        NuvioCLivePrefs.saveProviders(context, NuvioCLivePrefs.providers.value.filter { it.id != pid })
        NuvioCLiveNet.forget(pid)
        io { db.removeProvider(pid) }
        _changes.value++
    }

    private fun edit(pid: String, change: (LiveProvider) -> LiveProvider) = NuvioCLivePrefs.saveProviders(context, NuvioCLivePrefs.providers.value.map { if (it.id == pid) change(it) else it })

    suspend fun update(pid: String, channels: Boolean, guide: Boolean): LiveFail? = withContext(Dispatchers.IO) {
        lock.withLock {
            var why: LiveFail? = null
            var inGuide = false // round 116: a guide that fails says so, and not that the whole provider did
            try {
                if (channels) {
                    val p = provider(pid) ?: return@withLock null
                    _busy.value = "Getting channels"
                    val n = importChannels(p)
                    _setup.value = _setup.value?.copy(step = 2, count = n)
                    edit(pid) { it.copy(channelsMs = System.currentTimeMillis(), channels = n, error = "") }
                    _changes.value++
                }
                if (guide) {
                    inGuide = true
                    val p = provider(pid) ?: return@withLock null
                    _busy.value = "Getting the guide"
                    val n = importGuide(p)
                    Log.i(TAG, "guide: $n programmes")
                    edit(pid) { it.copy(guideMs = System.currentTimeMillis(), error = if (it.error.startsWith(GUIDE_FAILED)) "" else it.error) }
                    extraGuide()
                    _changes.value++
                }
            } catch (e: CancellationException) { throw e
            } catch (e: Exception) {
                why = reason(e)
                Log.w(TAG, "update failed: ${why.name} (${e.javaClass.simpleName})") // never the message: it can hold the login
                edit(pid) { it.copy(error = if (inGuide) "$GUIDE_FAILED ${why.title}." else why.text) }
            } finally { _busy.value = null }
            why
        }
    }

    private fun reason(e: Exception): LiveFail = when (e) { is LiveFailure -> if (e.why == LiveFail.GONE) LiveFail.ANSWER else e.why; is android.database.SQLException -> LiveFail.STORAGE; is StalkerException -> NuvioCLiveNet.why(e); is java.io.IOException -> LiveFail.NETWORK; else -> LiveFail.ANSWER }
    private fun provider(pid: String) = NuvioCLivePrefs.providers.value.firstOrNull { it.id == pid }

    /** Main address first, then the backup one. */
    private inline fun <T> onEither(p: LiveProvider, use: (String) -> T): T = try { use(p.url) } catch (e: LiveFailure) {
        if (p.backup.isBlank() || (e.why != LiveFail.NETWORK && e.why != LiveFail.SERVER)) throw e
        use(NuvioCLiveRules.server(p.backup))
    }
    private fun <T> ask(p: LiveProvider, base: String, action: String, use: (java.io.InputStream) -> T): T = NuvioCLiveNet.open(context, "$base/player_api.php?${login(p)}$action", p.userAgent, use)

    private fun login(p: LiveProvider) = "username=${NuvioCLiveRules.enc(p.user)}&password=${NuvioCLiveRules.enc(p.pass)}"

    private suspend fun importChannels(p: LiveProvider): Int = when (p.kind) {
        LiveKind.XTREAM -> {
            val acc = onEither(p) { ask(p, it, "") { s -> NuvioCXtream.account(s.reader(), System.currentTimeMillis()) } }
            if (!acc.ok) throw LiveFailure(LiveFail.LOGIN)
            edit(p.id) { it.copy(expiresMs = acc.expiresMs, streams = acc.streams) }
            if (acc.expired) throw LiveFailure(LiveFail.EXPIRED)
            _setup.value = _setup.value?.copy(step = 1, streams = acc.streams)
            val cats = onEither(p) { ask(p, it, "&action=get_live_categories") { s -> NuvioCXtream.categories(s.reader()) } }
            onEither(p) { base -> db.importChannels(p.id) { add -> ask(p, base, "&action=get_live_streams") { s -> NuvioCXtream.streams(s.bufferedReader(), cats, counted(add)) } } } // a second try starts the list again
        }
        LiveKind.M3U -> {
            var guides = emptyList<String>()
            val n = db.importChannels(p.id) { add -> NuvioCLiveNet.open(context, p.url, p.userAgent) { s -> guides = NuvioCM3u.read(s.bufferedReader(), counted(add)) } }
            if (p.epgUrl.isBlank()) guides.firstOrNull()?.let { g -> edit(p.id) { it.copy(epgUrl = g) } }
            n
        }
        LiveKind.STALKER -> {
            val client = NuvioCLiveNet.stalker(context, p)
            val groups = client.liveGroups().associate { it.id to it.name }
            val list = client.liveChannels()
            db.importChannels(p.id) { put ->
                val add = counted(put)
                list.forEachIndexed { i, c -> if (!NuvioCLiveRules.isHeading(c.name)) add(LiveRaw(c.number?.toIntOrNull() ?: (i + 1), c.name, groups[c.groupId] ?: "Other", c.logo.orEmpty(), c.stream.encode(), c.id)) }
            }
        }
    }

    private suspend fun importGuide(p: LiveProvider): Int {
        val from = System.currentTimeMillis() - 3 * 3_600_000L; val to = from + 3 * DAY
        if (p.kind == LiveKind.STALKER) {
            val list = ArrayList<Pair<String, LiveProgram>>()
            val want = HashSet<String>()
            db.keptForGuide(p.id) { _, epg, _, _ -> want += epg }
            NuvioCLiveNet.stalker(context, p).streamGuide(72, {}) { g -> if (g.channelId in want) list += g.channelId to LiveProgram(g.startMillis, g.stopMillis, g.title.take(200), g.description.orEmpty().take(500), g.category.orEmpty()) }
            return db.importGuide(p.id) { w ->
                db.keptForGuide(p.id) { id, epg, _, fixed -> if (fixed == null) w.link(id, epg) }
                list.forEach { (c, g) -> w.add(c, g) }
                list.size
            }
        }
        val urls = listOfNotNull(p.epgUrl.takeIf { it.isNotBlank() }, if (p.kind == LiveKind.XTREAM && p.epgUrl.isBlank()) "${p.url}/xmltv.php?${login(p)}" else null,
            if (p.kind == LiveKind.XTREAM && p.epgUrl.isBlank() && p.backup.isNotBlank()) "${NuvioCLiveRules.server(p.backup)}/xmltv.php?${login(p)}" else null)
        var last: LiveFailure? = null
        for (u in urls) try { return readGuide(p.id, u, p.userAgent, listOf(p.id), from, to, onlyMissing = false) } catch (e: LiveFailure) { last = e }
        last?.let { throw it }
        return 0
    }

    /** The extra guide fills in channels that no provider guide covers. */
    private fun extraGuide() {
        val url = NuvioCLivePrefs.extraGuide(context).ifBlank { return }
        val from = System.currentTimeMillis() - 3 * 3_600_000L
        runCatching { readGuide("extra", url, "", NuvioCLivePrefs.providers.value.map { it.id }, from, from + 3 * DAY, onlyMissing = true) }
    }

    private fun readGuide(src: String, url: String, agent: String, pids: List<String>, from: Long, to: Long, onlyMissing: Boolean): Int {
        class Want(val id: Long, val epg: String, val name: String)
        val wants = ArrayList<Want>()
        val fixed = HashSet<String>()
        pids.forEach { pid -> db.keptForGuide(pid) { id, epg, name, fix -> if (fix == null) wants += Want(id, epg, name) else if (fix.startsWith("$src|")) fixed += fix.substringAfter('|') } }
        val have = if (onlyMissing) covered(pids) else emptySet()
        return NuvioCLiveNet.open(context, url, agent) { s ->
            db.importGuide(src) { w ->
                val parser = Xml.newPullParser()
                parser.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
                runCatching { parser.setFeature("http://xmlpull.org/v1/doc/features.html#relaxed", true) } // stray "&" and unclosed tags are common
                parser.setInput(s, null)
                val byId = wants.groupBy { it.epg.lowercase() }
                NuvioCXmltv.read(parser, from, to, choose = { list ->
                    val names = HashMap<String, String>(list.size * 2); val ids = HashMap<String, String>(list.size * 2)
                    list.forEach { (xid, n) ->
                        ids[xid.lowercase()] = xid
                        n.forEach { raw -> names.putIfAbsent(NuvioCLiveRules.name(raw).key, xid); names.putIfAbsent(NuvioCLiveRules.norm(NuvioCLiveRules.name(raw).base), xid) }
                        w.name(xid, n.firstOrNull() ?: xid)
                    }
                    val keep = HashSet(fixed)
                    wants.forEach { c ->
                        if (c.id in have) return@forEach
                        val xid = (if (c.epg.isNotEmpty()) ids[c.epg.lowercase()] else null) ?: names[c.name] ?: names[c.name.substringAfter(':')]
                        if (xid != null) { keep += xid; w.link(c.id, xid) } else if (!onlyMissing) w.link(c.id, "")
                    }
                    keep
                }, chooseLate = { xid -> byId[xid.lowercase()].orEmpty().filter { it.id !in have }.onEach { w.link(it.id, xid) }.isNotEmpty() || xid in fixed }, onProgram = w::add)
            }
        }
    }

    private fun covered(pids: List<String>): Set<Long> = db.readableDatabase.rawQuery("SELECT DISTINCT ch.id FROM ch JOIN prog ON prog.gid = ch.gid WHERE ch.gid NOT LIKE 'extra|%' AND ch.pid IN (${pids.joinToString(",") { "?" }})", pids.toTypedArray())
        .use { c -> buildSet { while (c.moveToNext()) add(c.getLong(0)) } }

    // ---- playing ----

    /** Address, headers and "is it HLS" for one version. [backup] = on the provider's other address; [flip] = the usual kind did not play, take the other. */
    suspend fun link(ch: LiveChannel, v: LiveVersion, backup: Boolean, hls: Boolean, flip: Boolean): Triple<String, Map<String, String>, Boolean>? {
        val p = provider(ch.pid) ?: return null
        val headers = v.headers.split('\n').filter { ": " in it }.associate { it.substringBefore(": ") to it.substringAfter(": ") }.toMutableMap()
        headers.putIfAbsent("User-Agent", p.userAgent.ifBlank { NuvioCLiveNet.AGENT })
        return when (p.kind) {
            LiveKind.XTREAM -> {
                val host = if (backup) NuvioCLiveRules.server(p.backup).ifEmpty { return null } else p.url
                val list = hls || (p.format == "hls") != flip
                Triple("$host/live/${NuvioCLiveRules.enc(p.user)}/${NuvioCLiveRules.enc(p.pass)}/${v.link}.${if (list) "m3u8" else "ts"}", headers, list)
            }
            LiveKind.M3U -> {
                val url = if (backup) NuvioCLiveRules.onHost(v.link, p.url, p.backup) ?: return null else v.link
                Triple(url, headers, hls || (".m3u8" in url.lowercase()) != flip)
            }
            LiveKind.STALKER -> if (backup) null else NuvioCLiveNet.stalkerLink(context, p, v.link).let { (u, h) -> Triple(u, headers + h, hls || (".m3u8" in u.lowercase()) != flip) }
        }
    }

    // ---- artwork for films and series ----

    /** Looked up once per title and kept a month. Sport, news and anything without an exact match keep the channel's own look. */
    suspend fun art(p: LiveProgram): NuvioCLiveArt? = io {
        val kind = p.kind.lowercase()
        if (p.title.length < 2 || listOf("sport", "news", "football", "weather", "talk").any { it in kind }) return@io null
        val title = p.title.replace(Regex("""\s*\((19|20)\d\d\)|\s*S\d+ ?E\d+.*$|^(New|Live|Film|Movie):\s*""", RegexOption.IGNORE_CASE), "").trim()
        val key = NuvioCLiveRules.norm(title).ifEmpty { return@io null }
        db.art(key)?.let { return@io it.takeIf { a -> a.backdrop.isNotEmpty() } }
        val found = runCatching { lookUp(title, key, Regex("""\b(19|20)\d\d\b""").find(p.title)?.value) }.getOrElse { return@io null } ?: NuvioCLiveArt()
        db.putArt(key, found)
        found.takeIf { it.backdrop.isNotEmpty() }
    }

    private fun lookUp(title: String, key: String, year: String?): NuvioCLiveArt? {
        fun get(path: String): JsonObject? = NuvioCLiveNet.open(context, "https://api.themoviedb.org/3/$path${if ('?' in path) '&' else '?'}api_key=${tmdb.apiKey()}", "") { Json.parseToJsonElement(it.reader().readText()) as? JsonObject }
        fun JsonObject.s(k: String) = (this[k] as? JsonPrimitive)?.contentOrNull.orEmpty()
        val hit = (get("search/multi?query=${NuvioCLiveRules.enc(title)}")?.get("results") as? JsonArray).orEmpty().mapNotNull { it as? JsonObject }
            .filter { it.s("media_type") in setOf("movie", "tv") && it.s("backdrop_path").isNotEmpty() && key in setOf(NuvioCLiveRules.norm(it.s("title")), NuvioCLiveRules.norm(it.s("name"))) }
            .let { l -> l.firstOrNull { year != null && (it.s("release_date") + it.s("first_air_date")).startsWith(year) } ?: l.maxByOrNull { it.s("popularity").toDoubleOrNull() ?: 0.0 } } ?: return null
        val type = hit.s("media_type"); val id = hit.s("id")
        val more = get("$type/$id?append_to_response=images&include_image_language=en,null") ?: return null
        val logo = ((more["images"] as? JsonObject)?.get("logos") as? JsonArray).orEmpty().mapNotNull { it as? JsonObject }.firstOrNull { it.s("iso_639_1") == "en" }?.s("file_path").orEmpty()
        val genres = (more["genres"] as? JsonArray).orEmpty().mapNotNull { (it as? JsonObject)?.s("name") }.take(2).joinToString(", ")
        val date = hit.s("release_date").ifEmpty { hit.s("first_air_date") }.take(4)
        return NuvioCLiveArt(
            "https://image.tmdb.org/t/p/w780${hit.s("backdrop_path")}", if (logo.isEmpty()) "" else "https://image.tmdb.org/t/p/w300$logo",
            hit.s("overview").take(500), listOf(date, genres).filter { it.isNotEmpty() }.joinToString(" · ")
        )
    }

    private suspend fun <T> io(block: suspend () -> T): T = withContext(Dispatchers.IO) { block() }

    private companion object { const val GUIDE_FAILED = "The guide could not be updated."; const val TAG = "NuvioCLive"; const val DAY = 86_400_000L }
}
