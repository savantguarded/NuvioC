@file:androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)

package com.nuvio.tv.ui.screens.livetv

// [fork] Nuvio C round 111 LIVE_TV_111: what is on screen while Live TV plays, full screen or up to four pictures.

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nuvio.tv.core.NuvioCPlayerMemory
import com.nuvio.tv.core.nuvioc.live.LiveChannel
import com.nuvio.tv.core.nuvioc.live.LiveGroup
import com.nuvio.tv.core.nuvioc.live.LiveProgram
import com.nuvio.tv.core.nuvioc.live.NuvioCLiveNav
import com.nuvio.tv.core.nuvioc.live.NuvioCLiveRules
import com.nuvio.tv.data.nuvioc.live.NuvioCLivePrefs
import com.nuvio.tv.data.nuvioc.live.NuvioCLiveRepo
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class NuvioCLiveOver { NONE, BANNER, CONTROLS, QUICK, /** Round 129: Stream info. */ INFO }

/** One picture of Multiview; an empty one has no channel and costs nothing. */
class NuvioCLivePane(val id: Int, val channel: LiveChannel?, val engine: NuvioCLiveEngine?)

@HiltViewModel
class NuvioCLivePlayerViewModel @Inject constructor(val repo: NuvioCLiveRepo, @ApplicationContext private val context: Context) : ViewModel() {
    var multi by mutableStateOf(false); private set
    var engine by mutableStateOf<NuvioCLiveEngine?>(null); private set
    /** The channel shown in the banner; the picture follows once the key rests. */
    var channel by mutableStateOf<LiveChannel?>(null); private set
    var listName by mutableStateOf(""); private set
    var list by mutableStateOf<List<LiveChannel>>(emptyList()); private set
    var over by mutableStateOf(NuvioCLiveOver.BANNER); private set
    var button by mutableStateOf(0); private set
    var quick by mutableStateOf(0); private set
    /** Round 112: what the list on the left shows; the list you zap through changes only when a channel is picked from it. */
    var quickList by mutableStateOf<List<LiveChannel>>(emptyList()); private set
    var quickName by mutableStateOf(""); private set
    var groups by mutableStateOf<List<LiveGroup>>(emptyList()); private set
    var group by mutableStateOf(0); private set
    var inGroups by mutableStateOf(false); private set
    private var reading: Job? = null
    var now by mutableStateOf(System.currentTimeMillis()); private set
    var programs by mutableStateOf<Map<String, List<LiveProgram>>>(emptyMap()); private set
    var shape by mutableStateOf(0); private set
    var sleepAt by mutableStateOf(0L); private set
    var message by mutableStateOf<String?>(null); private set
    var closed by mutableStateOf(false); private set

    var panes by mutableStateOf<List<NuvioCLivePane>>(emptyList()); private set
    var pane by mutableStateOf(0); private set
    /** Round 112: how the pictures share the screen, remembered for each number of them. */
    var layouts by mutableStateOf<Map<Int, NuvioCLiveNav.Layout>>(NuvioCLiveSession.layouts.toMap()); private set
    val layout: NuvioCLiveNav.Layout get() = layouts[panes.size] ?: NuvioCLiveNav.usual(panes.size)
    val maxPanes = nuvioCLivePanes(context)

    private var previous: LiveChannel? = null
    private var previousList: Pair<String, List<LiveChannel>>? = null
    private var fromMulti = false
    private var tuning: Job? = null
    private var hiding: Job? = null
    private var watching: Job? = null
    private var said: Job? = null
    private var near: Job? = null
    private var paneIds = 0
    private var background = false

    init {
        repo.start()
        repo.playing = true
        NuvioCPlayerMemory.onPlayerOpened(context)
        val s = NuvioCLiveSession.start
        NuvioCLiveSession.start = null
        when {
            s == null -> closed = true // the app was restarted here by the system: nothing to show
            s.multi != null -> { list = s.list; listName = s.listName; openMulti(s.multi) }
            s.channel != null -> { list = s.list; listName = s.listName; show(s.channel, s.version, wait = 0) }
            else -> closed = true
        }
        // round 129: a reminder's channel, asked for while Live TV is already playing
        viewModelScope.launch {
            NuvioCLiveSession.asked.collect { a ->
                val ch = a?.channel ?: return@collect
                NuvioCLiveSession.asked.value = null
                if (multi) { list = a.list; listName = a.listName; fullScreen(ch, returns = true) }
                else { if (ch.key != channel?.key) show(ch); list = a.list; listName = a.listName }
            }
        }
        viewModelScope.launch {
            while (isActive) {
                delay(15_000)
                now = System.currentTimeMillis()
                if (sleepAt in 1..now) { say("Sleep timer: Live TV stopped"); delay(1_500); close() }
            }
        }
    }

    // ---- full screen ----

    fun show(ch: LiveChannel, version: Int? = null, wait: Long = 0) {
        channel?.let { if (it.key != ch.key) { previous = it; previousList = listName to list } }
        channel = ch
        shape = NuvioCLivePrefs.note(context, "shape", ch.key).toIntOrNull() ?: 0
        over = NuvioCLiveOver.BANNER
        hideLater(4_200)
        listings()
        tuning?.cancel(); watching?.cancel()
        tuning = viewModelScope.launch {
            delay(wait)
            (engine ?: NuvioCLiveEngine(context, repo, viewModelScope, pane = false).also { engine = it }).tune(ch, version)
            watching = viewModelScope.launch { delay(10_000); NuvioCLivePrefs.watched(context, ch.key) }
        }
    }

    fun zap(d: Int) {
        if (list.size < 2) return
        val step = if (NuvioCLivePrefs.config.value.reverse) -d else d
        val i = list.indexOfFirst { it.key == channel?.key }
        show(list[(i + step + list.size) % list.size], wait = 350)
    }

    fun back() { // the channel before this one
        val p = previous ?: return
        previousList?.let { listName = it.first; list = it.second }
        show(p)
    }

    /** Round 131 LIVE_QUICK_131: the list as Left will show it, with its listings, before anyone presses Left. */
    fun quickWarm() {
        if (over == NuvioCLiveOver.QUICK) return
        val at = list.indexOfFirst { it.key == channel?.key }.coerceAtLeast(0)
        if (quickList !== list) quickList = list
        quickName = listName; inGroups = false; quick = at
        listings()
    }

    private fun listings(wait: Long = 0) {
        near?.cancel()
        near = viewModelScope.launch {
            if (wait > 0) delay(wait) // round 131: not during the slide
            val i = if (over == NuvioCLiveOver.QUICK) quick else list.indexOfFirst { it.key == channel?.key }.coerceAtLeast(0)
            val from = if (over == NuvioCLiveOver.QUICK) quickList else list
            val want = (from.drop(maxOf(0, i - 12)).take(30) + listOfNotNull(channel)).filter { it.key !in programs }
            if (want.isEmpty()) return@launch
            val t = System.currentTimeMillis()
            val got = repo.programs(want, t, t + 6 * 3_600_000L)
            programs = (if (programs.size > 200) emptyMap() else programs) + got
        }
    }

    fun on(ch: LiveChannel?): LiveProgram? = ch?.let { programs[it.key] }?.let { NuvioCLiveRules.at(it, now) }
    fun next(ch: LiveChannel?): LiveProgram? = ch?.let { programs[it.key] }?.firstOrNull { it.start > now }

    fun controls() { over = NuvioCLiveOver.CONTROLS; button = 0; now = System.currentTimeMillis(); hideLater(8_000) }
    fun button(d: Int) { button = (button + d).coerceIn(0, BUTTONS - 1); hideLater(8_000) }
    fun quickOpen() { hiding?.cancel(); quickList = list; quickName = listName; inGroups = false; quick = list.indexOfFirst { it.key == channel?.key }.coerceAtLeast(0); over = NuvioCLiveOver.QUICK; now = System.currentTimeMillis(); listings(if (com.nuvio.tv.NuvioCFeatures.LIVE_QUICK_131) 260 else 0) }
    fun quick(d: Int) {
        if (!inGroups) { quick = (quick + d).coerceIn(0, maxOf(0, quickList.size - 1)); listings(); return }
        val to = (group + d).coerceIn(0, maxOf(0, groups.size - 1))
        if (to == group) return
        group = to
        val g = groups.getOrNull(to) ?: return
        reading?.cancel()
        reading = viewModelScope.launch {
            delay(140) // a held key runs past groups without reading each one
            val found = repo.channels(g)
            quickList = found; quickName = g.name
            quick = found.indexOfFirst { it.key == channel?.key }.coerceAtLeast(0)
            listings()
        }
    }
    /** One more Left: the groups. */
    fun quickLeft() {
        if (inGroups) return
        inGroups = true
        reading?.cancel()
        reading = viewModelScope.launch { if (groups.isEmpty()) groups = repo.groups().filter { it.count > 0 }; group = groups.indexOfFirst { it.name == quickName }.coerceAtLeast(0) }
    }
    fun quickRight() { if (!inGroups) hideOver() else if (quickList.isNotEmpty()) inGroups = false }
    fun quickPick() {
        if (inGroups) return quickRight()
        val ch = quickList.getOrNull(quick) ?: return
        val from = quickList; val name = quickName
        if (ch.key == channel?.key) hideOver() else show(ch)
        list = from; listName = name
    }
    fun hideOver() { hiding?.cancel(); over = NuvioCLiveOver.NONE }
    fun hold(on: Boolean) { if (on) hiding?.cancel() else if (over == NuvioCLiveOver.BANNER || over == NuvioCLiveOver.CONTROLS) hideLater(8_000) }
    private fun hideLater(ms: Long) { hiding?.cancel(); hiding = viewModelScope.launch { delay(ms); if (over == NuvioCLiveOver.BANNER || over == NuvioCLiveOver.CONTROLS) over = NuvioCLiveOver.NONE } }

    /** Round 129: stays until Back or OK, which go back to its button; Up and Down change the channel as ever. */
    fun info() { hiding?.cancel(); over = NuvioCLiveOver.INFO }
    fun infoBack() { controls(); button(INFO) }

    fun version(i: Int) {
        val ch = channel ?: return
        NuvioCLivePrefs.setNote(context, "version", ch.key, ch.versions[i].label)
        engine?.tune(ch, i)
    }

    fun shape(i: Int) { shape = i; channel?.let { NuvioCLivePrefs.setNote(context, "shape", it.key, if (i == 0) "" else i.toString()) } }

    /** Moves the sound; the stream is opened again once the presses stop, which is when it takes hold everywhere. */
    fun delaySound(ms: Int) {
        val e = engine ?: return
        e.setDelay(ms.coerceIn(-1_000, 1_000))
        retune?.cancel()
        retune = viewModelScope.launch { delay(900); e.retry() }
    }
    private var retune: Job? = null

    fun sleep(at: Long) { sleepAt = at; if (at > 0) say("Live TV stops at ${nuvioCLiveClock(at)}") else say("Sleep timer off") }
    fun favourite() { channel?.let { NuvioCLivePrefs.toggleFavourite(context, it.key) } }
    fun say(text: String) { said?.cancel(); message = text; said = viewModelScope.launch { delay(3_200); message = null } }

    fun toGuide() { NuvioCLiveSession.openGuide = true; close() }

    /** True when it moved within the player; false = leave it. */
    fun backOut(): Boolean {
        if (multi) { val c = panes.getOrNull(pane)?.channel ?: return false; fullScreen(c, returns = false); return true }
        if (over == NuvioCLiveOver.QUICK && inGroups) { quickRight(); if (!inGroups) return true }
        if (over == NuvioCLiveOver.INFO) { infoBack(); return true }
        if (over == NuvioCLiveOver.CONTROLS || over == NuvioCLiveOver.QUICK) { hideOver(); return true }
        if (fromMulti) { fromMulti = false; openMulti(NuvioCLiveSession.panes); return true }
        return false
    }

    fun close() { NuvioCLiveSession.current = channel?.key; closed = true }

    // ---- Multiview ----

    fun addToMulti() {
        val ch = channel ?: return
        val old = NuvioCLiveSession.panes.filter { it.key != ch.key }
        openMulti(listOf(ch) + old.take(maxPanes - 1))
    }

    fun openMulti(channels: List<LiveChannel>) {
        tuning?.cancel(); watching?.cancel(); hiding?.cancel()
        engine?.release(); engine = null
        multi = true; over = NuvioCLiveOver.NONE; pane = 0
        val list = channels.take(maxPanes)
        panes = (0 until maxOf(2, list.size)).map { make(list.getOrNull(it)) }
        remember()
        viewModelScope.launch { // one after another, so a provider that counts streams answers for each on its own
            panes.toList().forEach { p -> if (p.engine != null && p in panes) { p.engine.sound(panes.indexOf(p) == pane); p.engine.tune(p.channel!!); delay(700) } }
        }
        loadPanes()
    }

    private fun make(ch: LiveChannel?) = NuvioCLivePane(paneIds++, ch, ch?.let { NuvioCLiveEngine(context, repo, viewModelScope, pane = true) })
    private fun remember() { NuvioCLiveSession.panes = panes.mapNotNull { it.channel } }
    private fun loadPanes() = viewModelScope.launch { val t = System.currentTimeMillis(); programs = programs + repo.programs(panes.mapNotNull { it.channel }, t, t + 6 * 3_600_000L) }

    fun movePane(dx: Int, dy: Int) {
        val f = NuvioCLiveNav.pane(panes.size, pane, dx, dy, layout)
        if (f == pane) return
        pane = f
        sounds()
    }

    private fun sounds() = panes.forEachIndexed { i, p -> p.engine?.sound(i == pane) }

    fun put(ch: LiveChannel) {
        val old = panes.getOrNull(pane) ?: return
        old.engine?.release()
        val fresh = make(ch)
        panes = panes.toMutableList().also { it[pane] = fresh }
        remember()
        fresh.engine?.let { it.sound(true); it.tune(ch) }
        loadPanes()
    }

    fun addPane() { if (panes.size < maxPanes) { panes = panes + make(null); pane = panes.size - 1; sounds() } }
    fun layout(l: NuvioCLiveNav.Layout) { NuvioCLiveSession.layouts[panes.size] = l; layouts = layouts + (panes.size to l) }

    /** The picture you are on takes the big place; the two swap, and both keep playing. */
    fun makeBig() {
        if (pane == 0 || pane !in panes.indices) return
        panes = panes.toMutableList().also { val a = it[0]; it[0] = it[pane]; it[pane] = a }
        pane = 0
        remember(); sounds()
    }

    /** Stops every picture and forgets them: the next Multiview starts empty. */
    fun closeMulti() {
        panes.forEach { it.engine?.release() }
        panes = emptyList()
        remember()
        close()
    }

    fun removePane() {
        val old = panes.getOrNull(pane) ?: return
        old.engine?.release()
        val rest = panes.filter { it !== old }
        if (rest.none { it.channel != null }) { panes = emptyList(); remember(); close(); return }
        panes = if (rest.size < 2) rest + make(null) else rest
        pane = panes.indexOfFirst { it.channel != null }.coerceAtLeast(0)
        remember(); sounds()
    }

    fun fullScreen(ch: LiveChannel, returns: Boolean) {
        panes.forEach { it.engine?.release() }
        panes = emptyList()
        multi = false; fromMulti = returns
        if (list.none { it.key == ch.key }) list = listOf(ch) + list
        show(ch, wait = 250) // lets the provider see the small streams close
    }


    // ---- the app going away and coming back ----

    fun stop() { background = true; tuning?.cancel(); engine?.stop(); panes.forEach { it.engine?.stop() } }
    fun start() {
        if (!background) return
        background = false
        if (sleepAt in 1..System.currentTimeMillis()) return close()
        now = System.currentTimeMillis()
        if (multi) openMultiAgain() else channel?.let { show(it) }
    }
    private fun openMultiAgain() = viewModelScope.launch { panes.toList().forEachIndexed { i, p -> p.channel?.let { ch -> p.engine?.sound(i == pane); p.engine?.tune(ch); delay(700) } } }

    override fun onCleared() {
        repo.playing = false
        engine?.release()
        panes.forEach { it.engine?.release() }
    }

    companion object { const val INFO = 9; val BUTTONS = if (com.nuvio.tv.NuvioCFeatures.LIVE_INFO_129) 10 else 9 }
}
