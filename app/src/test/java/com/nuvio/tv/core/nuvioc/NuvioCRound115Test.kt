package com.nuvio.tv.core.nuvioc

import com.nuvio.tv.core.nuvioc.NuvioCSeekThumbRules as R
import java.io.File
import kotlinx.serialization.json.booleanOrNull
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Round 115: seek thumbnails. */
class NuvioCRound115Test {
    @Test
    fun onlyPlainFilesOnTheWebGetPictures() {
        assertTrue(R.canUse("https://store-1.example.com/dl/film.mkv?token=a", live = false, torrent = false))
        assertTrue(R.canUse("http://192.168.1.20:8096/Videos/1/stream.mkv", live = false, torrent = false))
        assertTrue(R.canUse("https://user:pw@example.com/film.mp4", live = false, torrent = false))
        assertFalse(R.canUse("https://example.com/film.mkv", live = true, torrent = false))
        assertFalse(R.canUse("https://example.com/film.mkv", live = false, torrent = true))
        assertFalse(R.canUse(null, live = false, torrent = false))
        listOf(
            "http://127.0.0.1:8090/stream/0", "http://localhost:1234/a.mkv", "http://[::1]:80/a.mkv", "http://a@127.0.0.1/x.mkv",
            "https://example.com/master.m3u8?x=1", "https://example.com/manifest.mpd", "content://media/1", "file:///sdcard/a.mkv", "http://", ""
        ).forEach { assertFalse(it, R.canUse(it, live = false, torrent = false)) }
        // a playlist name in the query is not a playlist
        assertTrue(R.canUse("https://example.com/film.mkv?from=list.m3u8", live = false, torrent = false))
    }

    @Test
    fun closestPictureIsTheOneTheSeekLandsOn() {
        val t = longArrayOf(1_000, 11_000, 20_000)
        assertEquals(0, R.closest(t, 0))
        assertEquals(0, R.closest(t, 6_000)) // tie: the earlier one, as ExoPlayer
        assertEquals(1, R.closest(t, 6_001))
        assertEquals(1, R.closest(t, 11_000))
        assertEquals(2, R.closest(t, 999_999))
        assertEquals(-1, R.closest(LongArray(0), 5))
    }

    @Test
    fun aRefusedConnectionStopsAtOnce() {
        assertTrue(R.givesUp("net: http: range answered 429", opened = true, failures = 1))
        assertTrue(R.givesUp("net: http: range answered 403", opened = false, failures = 1))
        assertTrue(R.givesUp("net: http: range answered 200", opened = false, failures = 1)) // ignores ranges
        assertFalse(R.givesUp("net: http: range answered 503", opened = true, failures = 1))
        assertFalse(R.givesUp("net: http: timeout: global", opened = false, failures = 2))
        assertTrue(R.givesUp("net: http: timeout: global", opened = false, failures = 3))
        assertTrue(R.givesUp("file: no index", opened = false, failures = 1))
        assertFalse(R.givesUp("file: decode: bad picture", opened = true, failures = 1))
    }

    @Test
    fun jumpReadsLikeTheClock() {
        assertEquals("+9:08", R.jump(2_292_000, 2_840_000))
        assertEquals("-0:40", R.jump(60_500, 20_500))
        assertEquals("+1:13:18", R.jump(2_292_000, 6_690_000))
        assertEquals("+0:00", R.jump(5_000, 5_900))
    }

    @Test
    fun pictureStopsAtTheBarsEnds() {
        assertEquals(380f, R.place(500f, 240f, 32f, 928f), 0f)
        assertEquals(32f, R.place(40f, 240f, 32f, 928f), 0f)
        assertEquals(688f, R.place(920f, 240f, 32f, 928f), 0f)
        assertEquals(32f, R.place(500f, 2_000f, 32f, 928f), 0f)
    }

    @Test
    fun settingTravelsWithTheProfileAndIsOnByDefault() {
        assertEquals(true, NuvioCCloudSettings.decode(NuvioCCloudSettings.DEFAULTS)!!["seek_thumbs"]?.booleanOrNull)
    }

    /** The library in the app must carry every call the Kotlin side makes. */
    @Test
    fun libraryHasEveryCall() {
        val lib = listOf("app/src/main/jniLibs", "src/main/jniLibs").map { File(it, "armeabi-v7a/libnuvio_c_seekthumbs.so") }.first { it.exists() }
        val text = lib.readBytes().toString(Charsets.ISO_8859_1)
        listOf("open", "times", "fetch", "render", "discard", "release", "close").forEach {
            assertTrue(it, "Java_com_nuvio_tv_core_nuvioc_NuvioCSeekThumbsNative_$it" in text)
        }
    }
}
