package com.nuvio.tv.core.nuvioc

import com.nuvio.tv.core.nuvioc.NuvioCRound138Rules.Skip
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NuvioCRound138Test {
    @Test
    fun `the player's choice for a show beats Settings, for intros only`() {
        assertTrue(NuvioCRound138Rules.skipsItself(intro = true, chosen = true, inSettings = false))
        assertFalse(NuvioCRound138Rules.skipsItself(intro = true, chosen = false, inSettings = true))
        assertTrue(NuvioCRound138Rules.skipsItself(intro = true, chosen = null, inSettings = true))
        assertFalse(NuvioCRound138Rules.skipsItself(intro = false, chosen = true, inSettings = false))
    }

    @Test
    fun `a show is found under any of its ids`() {
        fun id(v: String?, s: String?, d: String? = null) = NuvioCRound138Rules.showId(v, s, d)?.let { it.source + " " + it.id }
        assertEquals("imdb tt1", id("tt1:2:3", "tmdb:9"))
        assertEquals("imdb tt1", id("tmdb:9:2:3", "tmdb:9", "tt1"))
        assertEquals("tmdb 9", id("tmdb:9:2:3", "tmdb:9"))
        assertEquals("tvdb 7", id("tvdb:7:2:3", "tvdb:7"))
        assertEquals("tmdb 9", id("tvdb:7:2:3", "tmdb:9"))
        assertNull(id("custom:abc", "custom")); assertNull(id("tmdb", null)); assertNull(id(null, null))
    }

    @Test
    fun `a jump never lands before the part's end`() {
        for (ms in 1..200_000 step 7) {
            val end = ms / 1000.0
            val at = NuvioCRound138Rules.landing(end)
            assertTrue("$ms", at / 1000.0 >= end && at <= ms + 1)
        }
    }

    @Test
    fun `a jump that didn't take is tried once more, then the button comes`() {
        assertEquals(Skip.JUMP, NuvioCRound138Rules.next(0, 0))
        assertEquals(Skip.WAIT, NuvioCRound138Rules.next(1, 500))
        assertEquals(Skip.JUMP, NuvioCRound138Rules.next(1, 4_000))
        assertEquals(Skip.WAIT, NuvioCRound138Rules.next(2, 500))
        assertEquals(Skip.GIVE_UP, NuvioCRound138Rules.next(2, 4_000))
    }

    @Test
    fun `auto skip is remembered for many shows, the queue for ten`() {
        val i = NuvioCQueueRules.intros
        val all = (1..NuvioCShelf.INTROS + 1).fold(emptyList<NuvioCIntroSaved>()) { s, n -> i.put(s, NuvioCIntroSaved("t$n", n.toLong(), true)) }
        assertEquals(NuvioCShelf.INTROS, all.size)
        assertNull(i.find(all, setOf("t1"))); assertEquals(true, i.find(all, setOf("t2"))!!.on)
    }

    @Test
    fun `emoji are found whole, music notes and other scripts left alone`() {
        assertEquals(emptyList<IntRange>(), NuvioCRound138Rules.emoji("\u266A Caf\u00E9 \u4F60\u597D \u2014 3 #"))
        assertEquals(listOf(3..4), NuvioCRound138Rules.emoji("Hi \uD83D\uDE00!"))
        assertEquals(listOf(0..1), NuvioCRound138Rules.emoji("\u2764\uFE0F you"))
        val family = "\uD83D\uDC68\u200D\uD83D\uDC69\u200D\uD83D\uDC67"
        assertEquals(listOf(0 until family.length), NuvioCRound138Rules.emoji(family))
        assertEquals(listOf(1..4), NuvioCRound138Rules.emoji("a\uD83C\uDDF3\uD83C\uDDECb")) // a flag
    }

    @Test
    fun `a file is known by name and size, or name and place`() {
        assertEquals("Show.S01E01.mkv|123", NuvioCRound138Rules.rateKey("Show.S01E01.mkv", 123, "a.b"))
        assertEquals("Show.S01E01.mkv|a.b", NuvioCRound138Rules.rateKey("Show.S01E01.mkv", null, "a.b"))
        assertNull(NuvioCRound138Rules.rateKey("1.mkv", 123, "a.b")); assertNull(NuvioCRound138Rules.rateKey(null, 123, "a.b"))
    }

    @Test
    fun `a kept rate reads back, rubbish doesn't`() {
        val r = NuvioCRound138Rules.Rate(23.976f, 23.976f, 3840, 2160, false, 5)
        assertEquals(r, NuvioCRound138Rules.decode(NuvioCRound138Rules.encode(r)))
        assertNull(NuvioCRound138Rules.decode("0|0|1|1|0|1")); assertNull(NuvioCRound138Rules.decode("x")); assertNull(NuvioCRound138Rules.decode(null))
        assertEquals(listOf("a", "b"), NuvioCRound138Rules.tooMany(mapOf("c" to 3L, "a" to 1L, "b" to 2L, "d" to 4L, "e" to 5L), 4))
    }

    @Test
    fun `a short head counts only when the file itself names the rate`() {
        fun head(ns: Long) = byteArrayOf(1, 2, 0x23, 0xE3.toByte(), 0x83.toByte(), 0x84.toByte(), (ns shr 24).toByte(), (ns shr 16).toByte(), (ns shr 8).toByte(), ns.toByte(), 9)
        assertTrue(NuvioCRound138Rules.declares(head(41_708_333), 23.976f))
        assertFalse(NuvioCRound138Rules.declares(head(41_708_333), 24f))
        assertFalse(NuvioCRound138Rules.declares(head(32_000_000), 23.976f)) // the sound's
        assertFalse(NuvioCRound138Rules.declares(ByteArray(3), 23.976f))
    }
}
