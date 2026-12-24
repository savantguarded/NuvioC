package com.nuvio.tv.core.nuvioc

import com.nuvio.tv.ui.screens.player.NUVIO_C_CONTROLS_FOOT_DP_120
import com.nuvio.tv.ui.screens.player.NUVIO_C_LABEL_GAP_120
import com.nuvio.tv.ui.screens.player.NUVIO_C_LABEL_LINE_120
import com.nuvio.tv.ui.screens.player.NuvioCCleanOrder
import com.nuvio.tv.ui.screens.player.NuvioCCleanZone
import com.nuvio.tv.ui.screens.player.NuvioCOsdButton
import com.nuvio.tv.ui.screens.player.NuvioCOsdOrder
import com.nuvio.tv.ui.screens.player.StreamInfoData
import com.nuvio.tv.ui.screens.player.nuvioCInfoRows120
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NuvioCRound120Test {
    private val r = NuvioCRound120Rules
    private val q = NuvioCQueueRules
    private fun item(id: String, name: String = id, year: Int? = 2000, type: String = "movie") = NuvioCQueueItem(id, type, name, year, "https://x/$id.jpg")

    @Test
    fun `the size arriving late doesn't lose a saved sync`() {
        val early = r.syncKey(1, "tt1", "tt1", "http://s/a.srt", "Film.mkv", null)
        assertEquals(early, r.syncKey(1, "tt1", "tt1", "http://s/a.srt", "Film.mkv", 5_000L))
        assertNotEquals(early, r.syncKey(2, "tt1", "tt1", "http://s/a.srt", "Film.mkv", null))
        assertNotEquals(early, r.syncKey(1, "tt1", "tt1", "http://s/a.srt", "Other.mkv", null))
        assertNull(r.syncKey(1, "tt1", "tt1", "http://s/a.srt", " ", null))
        assertEquals(early to true, r.untagged(r.tagged(early!!, true)))
        assertEquals(early to false, r.untagged(r.tagged(early, false)))
    }

    @Test
    fun `last skip in words`() {
        assertEquals("SkipDB, 1:10 to 2:00", r.skipNote("SkipDB", 70.0, 120.0, 1))
        assertEquals("TheIntroDB, 1:01:05 to the end (3 sources answered)", r.skipNote("TheIntroDB", 3665.0, Double.MAX_VALUE, 3))
    }

    @Test
    fun `a skipped source in plain words`() {
        assertEquals("First source took too long. Opening the next one.", r.skipped(1, "The source did not start within 30 seconds."))
        assertEquals("Second source is no longer there. Opening the next one.", r.skipped(2, "HTTP 404 for the link"))
        assertEquals("Third source was refused. Opening the next one.", r.skipped(3, "Source error: 403 Forbidden"))
        assertEquals("Source 4 didn\u2019t open. Opening the next one.", r.skipped(4, "The link may have expired or the server returned an error page"))
    }

    @Test
    fun `titles in bold, whole words, the longer one first`() {
        val text = "You gave Heat an 8. Loved by people who love Heat 2 and Heather."
        val found = r.boldRanges(text, listOf("Heat", "Heat 2")).map { text.substring(it.first, it.last + 1) }
        assertEquals(listOf("Heat", "Heat 2"), found)
        assertTrue(r.boldRanges("Nothing here", listOf("Heat", "")).isEmpty())
        assertEquals("Incendies (2010)", r.titled("Incendies", 2010))
        assertEquals("Incendies", r.titled("Incendies", null))
    }

    @Test
    fun `where a held Play resumes`() {
        assertEquals("Resumes at 41:08, 1 hr 32 min left", r.resumes(2_468_000L, 2_468_000L + 92 * 60_000L))
        assertEquals("Resumes at 1:00:05, 1 hr left", r.resumes(3_605_000L, 3_605_000L + 60 * 60_000L))
        assertEquals("Resumes at 0:30", r.resumes(30_000L, 0L))
        assertNull(r.resumes(0L, 100_000L))
    }

    @Test
    fun `the name under a player button stays on the screen`() {
        // a 40 dp icon, the tallest side button, in the row of 46 dp
        assertTrue(r.underName(NUVIO_C_CONTROLS_FOOT_DP_120.toFloat(), 46f, 40f, NUVIO_C_LABEL_GAP_120.toFloat(), NUVIO_C_LABEL_LINE_120.toFloat()) >= 4f)
    }

    @Test
    fun `stream info, eight rows with one idea each`() {
        fun rows(d: StreamInfoData, untouched: Boolean = false) =
            nuvioCInfoRows120(d, "DV", untouched, "Off", "Inside the file", "Embedded", "Passthrough", "Decoded on the TV") { mapOf("en" to "English")[it] ?: it }
        assertEquals(8, rows(StreamInfoData()).size)
        assertEquals("Off", rows(StreamInfoData())[4].value)
        val d = StreamInfoData(
            addonName = "AIOStreams", streamName = "Torbox 4K", filename = "Film.2024.2160p.NF.WEB-DL.DDP5.1-FLUX.mkv", fileSize = 22_000_000_000L, videoCodec = "HEVC", videoWidth = 3840, videoHeight = 2160,
            videoFrameRate = 24f, videoBitrate = 18_000_000, audioCodec = "E-AC-3 JOC", audioChannels = "5.1", audioLanguage = "en", subtitleName = "English SDH", subtitleLanguage = "en", subtitleCodec = "SRT", subtitleSource = "Embedded", playerEngine = "ExoPlayer"
        )
        val v = rows(d, untouched = true).map { it.value }
        assertEquals("4K Dolby Vision \u00B7 24 fps", v[0]); assertEquals("HEVC \u00B7 18.0 Mbps", v[1]); assertEquals("Dolby Atmos 5.1 \u00B7 English", v[2]); assertEquals("Passthrough", v[3])
        assertEquals("English SDH \u00B7 SRT \u00B7 Inside the file", v[4]); assertEquals("AIOStreams", v[6]); assertEquals("ExoPlayer", v[7])
        assertTrue(v.none { "Torbox" in it })
    }

    @Test
    fun `a queue survives being written down`() {
        val saved = NuvioCQueueSaved("tt1", 42L, listOf(item("tt2", "Heat", 1995), NuvioCQueueItem("tt3", "series", "Dark\nroom", null, null)))
        val back = q.decode(q.encode(saved))!!
        assertEquals("Dark room", back.items[1].name); assertNull(back.items[1].year); assertNull(back.items[1].poster); assertTrue(back.items[1].series)
        assertEquals(saved.items[0], back.items[0]); assertEquals(42L, back.at)
        assertEquals(q.encode(back), q.encode(q.decode(q.encode(back))))
        assertNull(q.decode("")); assertNull(q.decode(null)); assertNull(q.decode("nonsense"))
        val cleared = NuvioCQueueSaved("tt1", 43L, emptyList())
        assertEquals(cleared, q.decode(q.encode(cleared)))
        listOf(true, false, null).forEach { on -> NuvioCIntroSaved("tt1", 7L, on).let { assertEquals(it, q.decodeIntro(q.encodeIntro(it))) } }
        assertNull(q.decodeIntro(""))
    }

    @Test
    fun `the newest change wins on every TV`() {
        val old = NuvioCQueueSaved("a", 1L, listOf(item("x"))); val new = NuvioCQueueSaved("a", 2L, emptyList())
        assertEquals(new, q.newer(old, new)); assertEquals(new, q.newer(new, old)); assertEquals(old, q.newer(null, old)); assertEquals(old, q.newer(old, null))
        assertEquals(NuvioCIntroSaved("a", 5L, null), q.newerIntro(NuvioCIntroSaved("a", 4L, true), NuvioCIntroSaved("a", 5L, null)))
    }

    @Test
    fun `adding, taking out and moving`() {
        val two = listOf(item("a"), item("b"))
        assertEquals(listOf("a", "b", "c"), q.toggled(two, item("c"))!!.map { it.id })
        assertEquals(listOf("b"), q.toggled(two, item("a"))!!.map { it.id })
        val full = List(q.MAX) { item("t$it") }
        assertNull(q.toggled(full, item("more"))); assertEquals(q.MAX - 1, q.toggled(full, item("t3"))!!.size)
        val five = listOf("a", "b", "c", "d", "e").map { item(it) }
        assertEquals("bacde", q.moved(five, "a", 1).joinToString("") { it.id })
        assertEquals("bcdea", q.moved(five, "a", 4).joinToString("") { it.id })
        assertEquals("bcdea", q.moved(five, "a", 9).joinToString("") { it.id })
        assertEquals(five, q.moved(five, "a", -1)); assertEquals(five, q.moved(five, "zz", 1))
        assertEquals(2, q.place(five, "b")); assertNull(q.place(five, "zz"))
    }

    @Test
    fun `search answers as one list`() {
        val a = listOf(item("1", "White Heat", 1949), item("2", "Heat", 1995)); val b = listOf(item("tmdb:949", "Heat", 1995), item("3", "Heatwave", 2022))
        assertEquals(listOf("Heat", "Heatwave", "White Heat"), q.found("heat", listOf(a, b)).map { it.name })
        assertTrue(q.found("heat", emptyList()).isEmpty())
    }

    @Test
    fun `small posters and years`() {
        assertEquals("https://image.tmdb.org/t/p/w185/a.jpg", q.small("https://image.tmdb.org/t/p/original/a.jpg"))
        assertEquals("https://other/a.jpg", q.small("https://other/a.jpg")); assertNull(q.small(" "))
        assertEquals(2019, q.year("2019\u20132023")); assertNull(q.year("soon"))
    }

    @Test
    fun `the card never cuts a film short`() {
        val two = 7_200_000L
        assertFalse(q.over(two - 60_000L, two, null, 15)); assertTrue(q.over(two - 14_000L, two, null, 15))
        assertTrue(q.over(6_900_000L, two, 6_890_000L, 15)); assertFalse(q.over(6_800_000L, two, 6_890_000L, 15))
        assertFalse("credits at the beginning are no end", q.over(200_000L, two, 100_000L, 15))
        assertFalse(q.over(10L, 0L, null, 15))
    }

    @Test
    fun `the button joins the right side, for a saved order too`() {
        assertEquals(NuvioCCleanZone.RIGHT, NuvioCCleanOrder.defaults.first { it.button == NuvioCOsdButton.QUEUE }.zone)
        val saved = NuvioCCleanOrder.parse("subtitles:l,audio:l,sources:r,cast:r,episodes:r,info:x")
        assertEquals(NuvioCOsdButton.QUEUE, saved.last { it.zone == NuvioCCleanZone.RIGHT }.button)
        assertTrue(NuvioCOsdOrder.defaults.none { it.button == NuvioCOsdButton.QUEUE })
    }
}
