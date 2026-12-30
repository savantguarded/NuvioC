package com.nuvio.tv.core.nuvioc

import com.nuvio.tv.core.nuvioc.NuvioCRound136Rules.Title
import com.nuvio.tv.core.server.NuvioCKeyServer136
import kotlinx.serialization.json.contentOrNull
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NuvioCRound136Test {
    private val r = NuvioCRound136Rules

    @Test
    fun `a film goes by its IMDb and TMDB numbers`() {
        assertEquals(Title.Movie("tt1160419", null), r.title("tt1160419", setOf("tt1160419"), false, null, null))
        assertEquals(Title.Movie("tt1160419", 438631), r.title("tmdb:438631", setOf("tmdb:438631", "tt1160419"), false, null, null))
        assertEquals(Title.Movie(null, 438631), r.title("tmdb:movie:438631", emptySet(), false, null, null))
        assertNull(r.title("some-file", setOf("jellyfin:abc"), false, null, null))
        assertNull(r.title(null, emptySet(), false, null, null))
    }

    @Test
    fun `an episode goes by its show, season and number`() {
        assertEquals(Title.Episode("tt0903747", null, 2, 5), r.title("tt0903747:2:5", setOf("tt0903747"), true, 2, 5))
        assertEquals(Title.Episode("tt0903747", 1396, 0, 3), r.title("tmdb:1396:0:3", setOf("tt0903747"), true, 0, 3))
        assertNull(r.title("tt0903747", setOf("tt0903747"), true, null, null))
        assertNull(r.title("tt0903747:1:0", setOf("tt0903747"), true, 1, 0))
    }

    @Test
    fun `anime goes by its Kitsu number`() {
        assertEquals(Title.Anime(1376, 3), r.title("kitsu:1376:3", emptySet(), true, 1, 3))
        assertEquals(Title.Anime(1376, 7), r.title("kitsu:1376", emptySet(), true, 1, 7))
        assertEquals(Title.Anime(32281, null), r.title("kitsu:32281", emptySet(), false, null, null))
        assertNull(r.title("kitsu:1376", emptySet(), true, null, null))
        assertNull(r.title("kitsu:x:1", emptySet(), true, 1, 1))
        // another anime list: only when the show's IMDb number is known
        assertEquals(Title.Episode("tt0388629", null, 1, 4), r.title("mal:21:4", setOf("mal:21", "tt0388629"), true, 1, 4))
        assertNull(r.title("mal:21:4", setOf("mal:21"), true, 1, 4))
    }

    @Test
    fun `another cut is never used while the TV can make its own`() {
        assertTrue(r.fits(1_500, true, tvCanMake = true))
        assertFalse(r.fits(6_000, true, tvCanMake = true))
        assertTrue(r.fits(6_000, true, tvCanMake = false))
        assertFalse(r.fits(45_000, false, tvCanMake = false))
        // length not told: only Seekr's own word, and only as a stand-in
        assertFalse(r.fits(null, true, tvCanMake = true))
        assertTrue(r.fits(null, true, tvCanMake = false))
        assertFalse(r.fits(null, false, tvCanMake = false))
    }

    @Test
    fun `a film at another speed is the same cut`() {
        assertEquals(500L, r.apart(7_200_500, 1.0, 7_200_000))
        assertNull(r.apart(0, 1.0, 7_200_000))
        assertNull(r.apart(7_200_000, 1.0, 0))
        assertTrue(r.apart(7_507_500, 0.95904, 7_200_000)!! < r.SAME_CUT_MS)
        assertTrue(r.apart(7_507_500, 1.0427, 7_200_000)!! < r.SAME_CUT_MS)
        assertEquals(307_500L, r.apart(7_507_500, 1.0, 7_200_000))
    }

    @Test
    fun `past the middle the next picture is nearer`() {
        assertFalse(r.nextIsNearer(12_000, 10_000, 20_000))
        assertFalse(r.nextIsNearer(15_000, 10_000, 20_000))
        assertTrue(r.nextIsNearer(18_500, 10_000, 20_000))
    }

    @Test
    fun `black bars around a picture are left out`() {
        assertArrayEquals(intArrayOf(0, 23, 320, 134), r.withoutBars(320, 180, 2.39f))
        assertArrayEquals(intArrayOf(40, 0, 240, 180), r.withoutBars(320, 180, 4f / 3f))
        assertArrayEquals(intArrayOf(0, 0, 320, 180), r.withoutBars(320, 180, 1.78f))
        assertArrayEquals(intArrayOf(0, 0, 320, 134), r.withoutBars(320, 134, 2.39f))
        assertArrayEquals(intArrayOf(0, 0, 320, 180), r.withoutBars(320, 180, null))
    }

    @Test
    fun `the key travels with the profile and is one word`() {
        assertEquals("", NuvioCCloudSettings.decode(NuvioCCloudSettings.DEFAULTS)!!["seekr_key"]?.contentOrNull)
        assertTrue(NuvioCKeyServer136.looksLikeKey("sk_live_0000example"))
        assertFalse(NuvioCKeyServer136.looksLikeKey("two words here"))
        assertFalse(NuvioCKeyServer136.looksLikeKey("short"))
        assertFalse(NuvioCKeyServer136.looksLikeKey("line\nbreak12"))
    }
}
