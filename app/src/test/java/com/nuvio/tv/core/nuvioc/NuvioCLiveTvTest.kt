package com.nuvio.tv.core.nuvioc

import com.nuvio.tv.core.nuvioc.live.LiveFail
import com.nuvio.tv.core.nuvioc.live.LiveKind
import com.nuvio.tv.core.nuvioc.live.LiveProgram
import com.nuvio.tv.core.nuvioc.live.LiveProvider
import com.nuvio.tv.core.nuvioc.live.LiveRaw
import com.nuvio.tv.core.nuvioc.live.LiveVersion
import com.nuvio.tv.core.nuvioc.live.NuvioCLiveNav
import com.nuvio.tv.core.nuvioc.live.NuvioCLiveNav.Page
import com.nuvio.tv.core.nuvioc.live.NuvioCLiveNav.Pos
import com.nuvio.tv.core.nuvioc.live.NuvioCLiveNav.Zone
import com.nuvio.tv.core.nuvioc.live.NuvioCLiveRules
import com.nuvio.tv.core.nuvioc.live.NuvioCM3u
import com.nuvio.tv.core.nuvioc.live.NuvioCXmltv
import com.nuvio.tv.core.nuvioc.live.NuvioCXtream
import com.nuvio.tv.core.server.NuvioCLiveSetupServer
import com.nuvio.tv.data.nuvioc.live.NuvioCLiveSports
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.kxml2.io.KXmlParser
import java.time.LocalDate
import java.time.ZoneId

class NuvioCLiveTvTest {
    private val H = 3_600_000L
    private val NOW = 1_000 * H + 33 * 60_000L

    // ---- names ----

    @Test
    fun `quality and country come off the name and the same channel gets the same key`() {
        val a = NuvioCLiveRules.name("UK: Sky Sports Main Event ᶠᴴᴰ")
        val b = NuvioCLiveRules.name("UK| Sky Sports Main Event 4K HEVC")
        assertEquals("Sky Sports Main Event", a.base); assertEquals(3, a.quality)
        assertEquals("Sky Sports Main Event", b.base); assertEquals(4, b.quality)
        assertEquals(a.key, b.key)
        assertNotEquals(a.key, NuvioCLiveRules.name("DE: Sky Sports Main Event HD").key)
        assertEquals("HD", NuvioCLiveRules.name("HD").base) // never an empty name
        assertNotEquals(NuvioCLiveRules.name("Canal+").key, NuvioCLiveRules.name("Canal").key)
    }

    @Test
    fun `heading rows and films are left out`() {
        assertTrue(NuvioCLiveRules.isHeading("##### SPORTS #####")); assertTrue(NuvioCLiveRules.isHeading("-----")); assertFalse(NuvioCLiveRules.isHeading("#Vibes TV"))
        assertTrue(NuvioCLiveRules.isOnDemand("http://a/movie/u/p/1.mkv")); assertFalse(NuvioCLiveRules.isOnDemand("http://a/live/u/p/1.ts"))
    }

    @Test
    fun `versions of one channel share a row, best first, repeats numbered`() {
        fun row(q: Int, link: String) = NuvioCLiveRules.Row("sky", 1, "Sky", q, "", link, "", "")
        val c = NuvioCLiveRules.merge("p", "Sport", listOf(row(2, "a"), row(4, "b"), row(2, "c"), row(0, "d"))).single()
        assertEquals(listOf("4K", "HD", "HD 2", "Standard"), c.versions.map { it.label })
        val v = c.versions
        assertEquals(2, NuvioCLiveRules.order(v, NuvioCLiveRules.Prefer.UP_TO_1080).first().quality)
        assertEquals(4, NuvioCLiveRules.order(v, NuvioCLiveRules.Prefer.BEST).first().quality)
        assertTrue(NuvioCLiveRules.order(listOf(LiveVersion("4K", 4, "x", "", "")), NuvioCLiveRules.Prefer.UP_TO_1080).isNotEmpty())
    }

    // ---- readers ----

    @Test
    fun `playlist with quoted commas, headers, pipes and films`() {
        val got = ArrayList<LiveRaw>()
        val guides = NuvioCM3u.read("""#EXTM3U url-tvg="http://g/epg.xml.gz"
#EXTINF:-1 tvg-id="one.uk" tvg-logo="http://l/1.png" group-title="Sport, UK",Sport One HD
#EXTVLCOPT:http-user-agent="Foo/1"
http://s/live/1.ts
#EXTINF:-1 group-title=News,World News
http://s/2.m3u8|Referer=http%3A%2F%2Fr&User-Agent=Bar
#EXTINF:-1 group-title="Films",Some Film
http://s/movie/3.mkv
#EXTINF:-1,Plain
#EXTGRP:Extra
http://s/4
http://s/stray""".reader().buffered()) { got += it }
        assertEquals(listOf("http://g/epg.xml.gz"), guides)
        assertEquals(listOf("Sport One HD", "World News", "Plain"), got.map { it.name })
        assertEquals("Sport, UK", got[0].group); assertEquals("one.uk", got[0].epg); assertEquals("Foo/1", got[0].headers["User-Agent"])
        assertEquals("http://s/2.m3u8", got[1].link); assertEquals("http://r", got[1].headers["Referer"]); assertEquals("Bar", got[1].headers["User-Agent"])
        assertEquals("Extra", got[2].group); assertTrue(got[2].headers.isEmpty())
    }

    private fun guide(xml: String, from: Long = 0, to: Long = Long.MAX_VALUE, want: Set<String>): Pair<Int, List<Pair<String, LiveProgram>>> {
        val out = ArrayList<Pair<String, LiveProgram>>()
        val p = KXmlParser().apply { setFeature("http://xmlpull.org/v1/doc/features.html#relaxed", true); setInput(xml.reader()) }
        return NuvioCXmltv.read(p, from, to, choose = { it.keys intersect want }, chooseLate = { it in want }, onProgram = { id, g -> out += id to g }) to out
    }

    @Test
    fun `guide keeps wanted channels, survives an unclosed programme and a file cut half way`() {
        val (n, got) = guide("""<tv><channel id="a"><display-name>A</display-name></channel><channel id="b"><display-name>B</display-name></channel>
<programme channel="a" start="20261223200000 +0100" stop="20261223210000 +0100"><title lang="en">One</title><desc>Words</desc></programme>
<programme channel="b" start="20261223200000 +0000" stop="20261223210000 +0000"><title>No</title></programme>
<programme channel="a" start="20261223210000 +0100" stop="20261223220000 +0100"><title>Two</title>
<programme channel="a" start="20261223220000 +0100" stop="20261223230000 +0100"><title>Three</title></programme>
<programme channel="a" start="20261223230000 +0100"""", want = setOf("a"))
        assertEquals(listOf("One", "Two", "Three"), got.map { it.second.title }); assertEquals(3, n)
        assertEquals("Words", got[0].second.text); assertEquals(H, got[0].second.end - got[0].second.start)
    }

    @Test
    fun `guide times with and without a zone`() {
        assertEquals(java.time.Instant.parse("2026-12-23T19:00:00Z").toEpochMilli(), NuvioCXmltv.time("20261223200000 +0100"))
        assertEquals(java.time.Instant.parse("2024-02-29T20:15:00Z").toEpochMilli(), NuvioCXmltv.time("202402292015"))
        assertEquals(java.time.Instant.parse("2027-01-01T01:30:00Z").toEpochMilli(), NuvioCXmltv.time("20261231200000 -0530"))
        assertNull(NuvioCXmltv.time("soon")); assertNull(NuvioCXmltv.time(null))
    }

    @Test
    fun `xtream answers, also in odd shapes`() {
        val ok = NuvioCXtream.account("""{"user_info":{"auth":1,"status":"Active","exp_date":"1803340800","max_connections":"2","allowed_output_formats":["ts"]},"server_info":{"url":"x"}}""".reader(), NOW)
        assertTrue(ok.ok); assertFalse(ok.expired); assertEquals(2, ok.streams)
        assertFalse(NuvioCXtream.account("""{"user_info":{"auth":0}}""".reader(), NOW).ok)
        assertTrue(NuvioCXtream.account("""{"user_info":{"auth":1,"status":"Expired","exp_date":null}}""".reader(), NOW).expired)
        val cats = NuvioCXtream.categories("""[{"category_id":"1","category_name":"Sport"},{"category_id":2,"category_name":null}]""".reader())
        assertEquals(mapOf("1" to "Sport", "2" to "Other"), cats)
        val got = ArrayList<LiveRaw>()
        NuvioCXtream.streams("""{"0":{"num":5,"name":"One HD","stream_id":77,"stream_icon":null,"epg_channel_id":"one","category_id":"1"},"1":{"name":"### X ###","stream_id":1}}""".reader(), cats) { got += it }
        assertEquals(LiveRaw(5, "One HD", "Sport", "", "77", "one"), got.single())
    }

    @Test
    fun `logins are read from links and never printed`() {
        assertEquals(Triple("http://h:80", "u", "p w"), NuvioCLiveRules.loginIn("http://h:80/get.php?username=u&password=p%20w&type=m3u_plus"))
        assertNull(NuvioCLiveRules.loginIn("http://h/list.m3u"))
        val p = LiveProvider("1", LiveKind.XTREAM, "TV", "http://h", "bob", "secret")
        assertFalse("secret" in p.toString()); assertFalse("bob" in p.toString())
        assertEquals(listOf(p), LiveProvider.decode(LiveProvider.encode(listOf(p)))); assertTrue(LiveProvider.decode("junk").isEmpty())
        assertEquals("http://b/live/1.ts", NuvioCLiveRules.onHost("http://h:80/live/1.ts", "http://h:80/get.php?x=1", "b"))
        assertNull(NuvioCLiveSetupServer.provider(LiveKind.STALKER, "", "http://p/c/", "", "", "00:1A", "")); assertNull(NuvioCLiveSetupServer.provider(LiveKind.XTREAM, "", "http://p", "u", "", "", ""))
    }

    // ---- staying on air ----

    @Test
    fun `what is tried when a channel drops`() {
        val t = NuvioCLiveRules.tries(1, 3, hasBackup = true, canHls = true)
        assertEquals(listOf(1, 1, 2, 0, 1, 1, 1), t.map { it.version })
        assertTrue(t[4].backup); assertTrue(t[5].hls)
        assertEquals(3, NuvioCLiveRules.tries(0, 1, hasBackup = false, canHls = false).size)
        assertEquals(LiveFail.LIMIT, NuvioCLiveRules.fail(458)); assertEquals(LiveFail.LOGIN, NuvioCLiveRules.fail(401)); assertEquals(LiveFail.GONE, NuvioCLiveRules.fail(404))
    }

    @Test
    fun `frame rate from the frames shown`() {
        fun times(fps: Double) = List(48) { (it * 1_000_000 / fps).toLong() }
        assertEquals(50f, NuvioCLiveRules.frameRate(times(50.0))); assertEquals(25f, NuvioCLiveRules.frameRate(times(25.0)))
        assertEquals(59.94f, NuvioCLiveRules.frameRate(times(59.94))); assertNull(NuvioCLiveRules.frameRate(times(50.0).take(10)))
        assertNull(NuvioCLiveRules.frameRate(List(48) { (it * it * 900).toLong() }))
    }

    // ---- the highlight ----

    private fun day(row: Int): List<LiveProgram> = if (row == 2) emptyList() else List(20) { LiveProgram(999 * H + it * H, 999 * H + (it + 1) * H, "P$it") }
    private fun page(groups: Int = 5, rows: Int = 30, live: Int = 3, later: Int = 5) = Page(groups, rows, live, later, NOW, 170 * 60_000L, ::day)

    @Test
    fun `up from the top row lands on the open tab and down returns to the same row`() {
        val top = Pos(tab = NuvioCLiveNav.GUIDE, zone = Zone.LIST, row = 0, time = NOW, from = NuvioCLiveRules.floor(NOW))
        val day = NuvioCLiveNav.move(top, page(), 0, -1, held = false)!! // round 129: the Day button stands between them
        assertEquals(Zone.DAYS, day.zone); assertEquals(Zone.LIST, NuvioCLiveNav.move(day, page(), 0, 1, false)!!.zone)
        assertEquals(day, NuvioCLiveNav.move(day, page(), 0, -1, held = true)); assertEquals(Zone.PANEL, NuvioCLiveNav.move(day, page(), -1, 0, false)!!.zone)
        val up = NuvioCLiveNav.move(day, page(), 0, -1, held = false)!!
        assertEquals(Zone.HEAD, up.zone); assertEquals(NuvioCLiveNav.GUIDE, up.head)
        assertEquals(top, NuvioCLiveNav.move(top, page(), 0, -1, held = true)) // a held key stops
        assertEquals(Zone.LIST, NuvioCLiveNav.move(up, page(), 0, 1, false)!!.zone)
        val seven = Pos(row = 7)
        val head = seven.copy(zone = Zone.HEAD)
        assertEquals(7, NuvioCLiveNav.move(head, page(), 0, 1, false)!!.row)
    }

    @Test
    fun `lists do not wrap and left leads to groups, then the sidebar`() {
        val last = Pos(row = 29)
        assertEquals(last, NuvioCLiveNav.move(last, page(), 0, 1, true))
        val groups = NuvioCLiveNav.move(last, page(), -1, 0, false)!!
        assertEquals(Zone.GROUPS, groups.zone); assertEquals(last, NuvioCLiveNav.move(last, page(), -1, 0, true))
        assertNull(NuvioCLiveNav.move(groups, page(), -1, 0, false)); assertEquals(groups, NuvioCLiveNav.move(groups, page(), -1, 0, true))
    }

    @Test
    fun `guide steps over programmes, back to now, and opens groups at the left edge`() {
        val p = Pos(tab = NuvioCLiveNav.GUIDE, time = NOW, from = NuvioCLiveRules.floor(NOW))
        var q = p
        repeat(3) { q = NuvioCLiveNav.move(q, page(), 1, 0, false)!! }
        assertEquals(1_003 * H, q.time); assertTrue(q.from > p.from)
        repeat(3) { q = NuvioCLiveNav.move(q, page(), -1, 0, false)!! }
        assertEquals(NOW, q.time); assertEquals(p.from, q.from)
        assertEquals(q, NuvioCLiveNav.move(q, page(), -1, 0, true)); assertEquals(Zone.PANEL, NuvioCLiveNav.move(q, page(), -1, 0, false)!!.zone)
        val empty = p.copy(row = 2)
        assertEquals(empty, NuvioCLiveNav.move(empty, page(), 1, 0, false))
    }

    @Test
    fun `no key sequence ever leaves the page's bounds`() {
        val rnd = java.util.Random(7)
        val sizes = listOf(page(), page(rows = 0), page(live = 0), page(later = 0), page(live = 0, later = 0), page(groups = 1, rows = 1, live = 1, later = 1))
        for (pg in sizes) {
            var p = NuvioCLiveNav.open(Pos(), NuvioCLiveNav.CHANNELS, pg)
            repeat(20_000) {
                val k = rnd.nextInt(4); val held = rnd.nextInt(5) == 0
                NuvioCLiveNav.move(p, pg, if (k == 0) -1 else if (k == 1) 1 else 0, if (k == 2) -1 else if (k == 3) 1 else 0, held)?.let { p = it }
                assertEquals(p, NuvioCLiveNav.fit(p, pg))
                if (p.zone == Zone.LIST) assertTrue(p.row in 0 until pg.rows)
                assertTrue(p.from >= NuvioCLiveRules.floor(NOW) || p.tab != NuvioCLiveNav.GUIDE)
            }
        }
    }

    @Test
    fun `multiview pictures fit the screen and every one can be reached`() {
        for (n in 2..4) for (kind in NuvioCLiveNav.layouts(n)) {
            val b = NuvioCLiveNav.layout(n, kind)
            assertEquals(n, b.size)
            b.forEach { assertTrue(it[0] >= 0 && it[1] >= 0 && it[0] + it[2] <= 960 && it[1] + it[3] <= 540) }
            for (i in 0 until n) for (j in 0 until i) assertTrue(b[i][0] >= b[j][0] + b[j][2] || b[j][0] >= b[i][0] + b[i][2] || b[i][1] >= b[j][1] + b[j][3] || b[j][1] >= b[i][1] + b[i][3])
            val seen = hashSetOf(0); var more = true
            while (more) more = seen.toList().flatMap { f -> listOf(-1 to 0, 1 to 0, 0 to -1, 0 to 1).map { (x, y) -> NuvioCLiveNav.pane(n, f, x, y, kind) } }.map { seen.add(it) }.any { it }
            assertEquals((0 until n).toSet(), seen)
        }
    }

    @Test
    fun `tabs step aside three rows down and come back at the top or with back`() {
        var p = Pos(row = 0)
        repeat(2) { p = NuvioCLiveNav.move(p, page(), 0, 1, false)!!; assertFalse(p.away) }
        p = NuvioCLiveNav.move(p, page(), 0, 1, false)!!
        assertTrue(p.away)
        assertTrue(NuvioCLiveNav.move(p, page(), -1, 0, false)!!.away) // into the groups: nothing jumps
        assertFalse(NuvioCLiveNav.settle(p.copy(zone = Zone.HEAD)).away)
        repeat(3) { p = NuvioCLiveNav.move(p, page(), 0, -1, false)!! }
        assertFalse(p.away)
    }

    @Test
    fun `passing over multiview does not leave the open tab`() {
        var p = Pos(tab = NuvioCLiveNav.GUIDE, zone = Zone.HEAD)
        p = NuvioCLiveNav.move(p, page(), 1, 0, false)!!
        assertEquals(NuvioCLiveNav.MULTI, p.head); assertEquals(NuvioCLiveNav.GUIDE, p.tab) // the Guide is the last tab
    }

    // ---- sports ----

    private val board = """{"events":[{"id":"1","date":"2026-12-23T20:00Z","name":"Newcastle United at Arsenal","competitions":[{"status":{"displayClock":"33'","type":{"state":"in","shortDetail":"33'"}},
"broadcasts":[{"names":["USA Net"]}],"competitors":[{"homeAway":"home","score":"1","team":{"displayName":"Arsenal","shortDisplayName":"Arsenal","abbreviation":"ARS","color":"e20520","logo":"l"}},
{"homeAway":"away","score":"0","team":{"displayName":"Newcastle United","shortDisplayName":"Newcastle","abbreviation":"NEW","color":"000000"}}]}]},{"id":"2","date":"bad"}]}"""

    @Test
    fun `scoreboard is read and the right channels are found`() {
        val g = NuvioCLiveSports.parse(board, NuvioCLiveSports.LEAGUES.first()).single()
        assertEquals("Arsenal v Newcastle", g.title); assertTrue(g.live); assertEquals("1", g.home.score)
        val m = NuvioCLiveSports.Matcher(listOf(g))
        m.guide("a", g.start - 600_000, g.start + 2 * H, "Live: Arsenal vs Newcastle Utd", "")
        m.guide("b", g.start + 5 * H, g.start + 7 * H, "Arsenal v Newcastle", "") // a repeat later
        m.guide("c", g.start - 600_000, g.start + 2 * H, "Arsenal v Newcastle Highlights", "")
        m.guide("d", g.start - 600_000, g.start + 2 * H, "Newcastle Tonight", "")
        m.guide("e", g.start - 600_000, g.start + 2 * H, "Premier League", "Arsenal take on Newcastle United at home.")
        m.channel("p|x", "EPL 1: Arsenal v Newcastle"); m.channel("p|usa", "USA Net")
        assertEquals(listOf("a", "p|x", "e", "p|usa"), m.found(g.id).map { it.id })
        assertEquals("Live", NuvioCLiveSports.safeClock(g))
        assertTrue(NuvioCLiveSports.parse("<html>", NuvioCLiveSports.LEAGUES.first()).isEmpty())
    }

    @Test
    fun `the scoreboard day covers the day here`() {
        assertEquals(listOf("20261222", "20261223"), NuvioCLiveSports.urls("soccer/eng.1", LocalDate.of(2026, 12, 23), ZoneId.of("Africa/Lagos")).map { it.substringAfter("dates=") }) // never a range: ESPN answers 400
        assertEquals(listOf("20261223"), NuvioCLiveSports.urls("soccer/eng.1", LocalDate.of(2026, 12, 23), ZoneId.of("America/New_York")).map { it.substringAfter("dates=") })
        assertTrue(NuvioCLiveSports.DEFAULT.all { d -> NuvioCLiveSports.LEAGUES.any { it.id == d } })
    }
}
