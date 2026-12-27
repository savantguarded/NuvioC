package com.nuvio.tv.core.nuvioc

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NuvioCRound128Test {
    private val q = NuvioCQueueRules.queues
    private fun item(id: String) = NuvioCQueueItem(id, "movie", id, null, null)
    private fun line(owner: String, at: Long, vararg ids: String, names: Set<String> = emptySet()) = NuvioCQueueSaved(owner, at, ids.map { item(it) }, names)

    @Test
    fun `every title keeps its own queue`() {
        val all = q.put(q.put(emptyList(), line("a", 1, "x")), line("b", 2, "y", "z"))
        assertEquals(listOf("x"), q.find(all, setOf("a"))!!.items.map { it.id })
        assertEquals(listOf("y", "z"), q.find(all, setOf("b"))!!.items.map { it.id })
        assertNull(q.find(all, setOf("c")))
        val cleared = q.put(all, line("a", 3))
        assertEquals(emptyList<NuvioCQueueItem>(), q.find(cleared, setOf("a"))!!.items)
        assertEquals(2, q.find(cleared, setOf("b"))!!.items.size)
    }

    @Test
    fun `a title is found under each of its ids, and a later change keeps them`() {
        val all = q.put(emptyList(), line("tmdb:7", 1, "x", names = setOf("tt7")))
        assertEquals("tmdb:7", q.find(all, setOf("tt7"))!!.owner)
        val later = q.put(all, line("tt7", 2, "x", "y"))
        assertEquals(1, later.size)
        assertEquals(2, q.find(later, setOf("tmdb:7"))!!.items.size)
    }

    @Test
    fun `it survives being written down, and the one queue from before still reads`() {
        val all = q.put(q.put(emptyList(), line("tmdb:7", 1, "x", names = setOf("tt7", "tvdb:9"))), line("b", 2))
        assertEquals(all, q.decode(q.encode(all)))
        val f = "\u001F"
        val old = "1${f}9${f}tt1\ntt2${f}movie${f}Heat${f}1995${f}"
        assertEquals("Heat", q.find(q.decode(old), setOf("tt1"))!!.items.single().name)
        assertTrue(q.decode("").isEmpty() && q.decode(null).isEmpty() && q.decode("nonsense").isEmpty())
    }

    @Test
    fun `two TVs end up with the same, title by title`() {
        val here = q.put(q.put(emptyList(), line("a", 5, "x")), line("b", 1, "old", names = setOf("ttb")))
        val there = q.put(q.put(emptyList(), line("tmdb:b", 7, "new", names = setOf("ttb"))), line("c", 2, "z"))
        val one = q.merge(here, there); val two = q.merge(there, here)
        assertEquals(q.encode(one), q.encode(two))
        assertEquals(q.encode(one), q.encode(q.merge(one, two)))
        assertEquals(listOf("x"), q.find(one, setOf("a"))!!.items.map { it.id })
        assertEquals(listOf("new"), q.find(one, setOf("b"))!!.items.map { it.id })
        assertEquals(listOf("z"), q.find(one, setOf("c"))!!.items.map { it.id })
        val gone = q.merge(one, listOf(line("a", 9)))
        assertTrue(q.find(gone, setOf("a"))!!.items.isEmpty())
    }

    @Test
    fun `the one changed longest ago gives way`() {
        val all = (1..NuvioCShelf.TITLES + 2).fold(emptyList<NuvioCQueueSaved>()) { s, i -> q.put(s, line("t$i", i.toLong(), "x")) }
        assertEquals(NuvioCShelf.TITLES, all.size)
        assertNull(q.find(all, setOf("t2"))); assertEquals("t3", q.find(all, setOf("t3"))!!.owner)
    }

    @Test
    fun `auto skip intro is kept the same way`() {
        val i = NuvioCQueueRules.intros
        val all = i.put(i.put(emptyList(), NuvioCIntroSaved("a", 1, true, setOf("tta"))), NuvioCIntroSaved("b", 2, false))
        assertEquals(all, i.decode(i.encode(all)))
        assertEquals(true, i.find(all, setOf("tta"))!!.on); assertEquals(false, i.find(all, setOf("b"))!!.on)
    }
}
