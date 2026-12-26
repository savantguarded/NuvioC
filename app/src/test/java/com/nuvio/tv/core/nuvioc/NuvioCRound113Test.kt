package com.nuvio.tv.core.nuvioc

import com.nuvio.tv.core.nuvioc.NuvioCRound113Rules.Ep
import com.nuvio.tv.core.nuvioc.NuvioCRound113Rules.Skip
import com.nuvio.tv.core.nuvioc.NuvioCRound113Rules.Way
import com.nuvio.tv.core.nuvioc.NuvioCRound113Rules.Zone
import com.nuvio.tv.data.local.AutoSkipSegmentType
import com.nuvio.tv.data.nuvioc.NuvioCSkipSources113
import com.nuvio.tv.ui.screens.player.nuvioCAutoTypes113
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NuvioCRound113Test {
    // ---- new episodes ----

    @Test
    fun `new episodes are the next one and the later ones not watched`() {
        val aired = listOf(0 to 1, 1 to 1, 1 to 2, 1 to 3, 1 to 4, 2 to 1)
        assertEquals(3, NuvioCRound113Rules.newCount(aired, setOf(1 to 1, 1 to 2), 1, 3))
        assertEquals(2, NuvioCRound113Rules.newCount(aired, setOf(1 to 1, 1 to 2, 1 to 4), 1, 3))
        // a gap left behind earlier is not new
        assertEquals(1, NuvioCRound113Rules.newCount(aired, setOf(1 to 3), 2, 1))
        assertEquals(0, NuvioCRound113Rules.newCount(aired, emptySet(), 3, 1))
    }

    // ---- finding an episode ----

    private val eps = listOf(Ep(0, 0, 1, "Behind the scenes"), Ep(1, 1, 1, "Pilot"), Ep(2, 1, 2, "Café society"), Ep(3, 2, 1, "The return"), Ep(4, 2, 2, "The last café"))

    @Test
    fun `numbers codes and words find episodes`() {
        fun f(q: String) = NuvioCRound113Rules.find(eps, q).map { it.index }
        assertEquals(listOf(2, 4), f("2"))
        // the fourth of the whole show, when no season has that many
        assertEquals(listOf(4), f("4"))
        assertEquals(listOf(3), f("s2e1"))
        assertEquals(listOf(3), f("2x01"))
        assertEquals(listOf(2, 4), f("CAFE"))
        assertEquals(listOf(4), f("last the"))
        assertEquals(listOf(0), f("scenes"))
        assertTrue(f("nothing like it").isEmpty() && f("  ").isEmpty())
    }

    private fun go(z: Zone, w: Way, top: Boolean = false, mine: Boolean = false, results: Boolean = false, graph: Boolean = true, typed: Boolean = false) =
        NuvioCRound113Rules.step(z, w, top, mine, results, graph, typed)

    @Test
    fun `the way between the graph the field and the matches`() {
        assertEquals(Zone.GRAPH, NuvioCRound113Rules.opens(graph = true, search = false))
        assertEquals(Zone.FIELD, NuvioCRound113Rules.opens(graph = true, search = true))
        assertEquals(Zone.FIELD, NuvioCRound113Rules.opens(graph = false, search = false))
        assertEquals(Zone.GRAPH, go(Zone.GRAPH, Way.UP))
        assertEquals(Zone.FIELD, go(Zone.GRAPH, Way.UP, top = true))
        assertEquals(Zone.TOGGLE, go(Zone.FIELD, Way.LEFT, mine = true))
        assertEquals(Zone.FIELD, go(Zone.FIELD, Way.LEFT))
        assertEquals(Zone.GRAPH, go(Zone.TOGGLE, Way.DOWN, mine = true))
        assertEquals(Zone.FIELD, go(Zone.TOGGLE, Way.UP, mine = true))
        assertEquals(Zone.GRAPH, go(Zone.FIELD, Way.DOWN))
        assertEquals(Zone.RESULTS, go(Zone.FIELD, Way.DOWN, results = true, typed = true))
        // nothing found, or no graph to go back to: stay
        assertEquals(Zone.FIELD, go(Zone.FIELD, Way.DOWN, typed = true))
        assertEquals(Zone.FIELD, go(Zone.FIELD, Way.DOWN, graph = false))
        assertEquals(Zone.FIELD, go(Zone.RESULTS, Way.UP, top = true, results = true, typed = true))
        assertEquals(Zone.RESULTS, go(Zone.RESULTS, Way.UP, results = true, typed = true))
    }

    @Test
    fun `back leaves the search first and the page after`() {
        assertEquals(Zone.GRAPH, NuvioCRound113Rules.back(Zone.RESULTS, typed = true, graph = true))
        assertEquals(Zone.FIELD, NuvioCRound113Rules.back(Zone.RESULTS, typed = true, graph = false))
        assertEquals(Zone.GRAPH, NuvioCRound113Rules.back(Zone.FIELD, typed = false, graph = true))
        assertNull(NuvioCRound113Rules.back(Zone.FIELD, typed = false, graph = false))
        assertNull(NuvioCRound113Rules.back(Zone.GRAPH, typed = false, graph = true))
    }

    // ---- skip sources ----

    private val order = NuvioCRound113Rules.DEFAULT_ORDER

    @Test
    fun `two that agree win over the highest`() {
        val all = listOf(Skip("skipdb", "intro", 10.0, 70.0), Skip("theintrodb", "intro", 60.0, 120.0), Skip("introdb", "intro", 64.0, 118.0), Skip("introdb", "outro", 2000.0, 2100.0))
        val won = NuvioCRound113Rules.choose(all, order, majority = true)
        assertEquals("theintrodb", won.first { it.part == "intro" }.source)
        assertEquals("introdb", won.first { it.part == "outro" }.source)
        assertEquals("skipdb", NuvioCRound113Rules.choose(all, order, majority = false).first { it.part == "intro" }.source)
        // nobody agrees: the highest
        assertEquals("skipdb", NuvioCRound113Rules.choose(all.take(2), order, majority = true).single().source)
        // your order decides
        assertEquals("introdb", NuvioCRound113Rules.choose(all, listOf("introdb", "skipdb", "theintrodb"), majority = false).first { it.part == "intro" }.source)
        assertTrue(NuvioCRound113Rules.agree(Skip("a", "outro", 5.0, Double.MAX_VALUE), Skip("b", "outro", 9.0, Double.MAX_VALUE)))
    }

    @Test
    fun `the answers of both new sources are read`() {
        val a = NuvioCSkipSources113.skipDb("""{"segments":{"intro":{"start_ms":314499,"end_ms":331126,"match":"exact","confidence":0.9},"recap":null,"outro":{"start_ms":1,"end_ms":2,"match":"out-of-range"},"preview":{"start_ms":1,"end_ms":9}}}""")
        assertEquals(listOf(Skip("skipdb", "intro", 314.499, 331.126)), a)
        val b = NuvioCSkipSources113.theIntroDb("""{"type":"tv","intro":[{"start_ms":null,"end_ms":331126}],"credits":[{"start_ms":2848809,"end_ms":null}],"recap":[]}""")
        assertEquals(listOf(Skip("theintrodb", "intro", 0.0, 331.126), Skip("theintrodb", "outro", 2848.809, Double.MAX_VALUE)), b)
        assertTrue(NuvioCSkipSources113.skipDb("{}").isEmpty() && NuvioCSkipSources113.theIntroDb("[]").isEmpty())
    }

    @Test
    fun `the choices survive being saved`() {
        val c = NuvioCSkipSources113.Config(listOf("introdb", "skipdb", "theintrodb", "introhater", "aniskip"), setOf("skipdb"), majority = false)
        assertEquals(c, NuvioCSkipSources113.decode(c.encode()))
        assertEquals(NuvioCSkipSources113.Config(), NuvioCSkipSources113.decode(null))
        assertEquals(NuvioCSkipSources113.Config(), NuvioCSkipSources113.decode("rubbish"))
        // an unknown name goes, a missing one comes back at the end
        assertEquals(listOf("introdb", "skipdb", "theintrodb", "introhater", "aniskip"), NuvioCSkipSources113.decode("major|introdb,old,-animeskip").order)
    }

    @Test
    fun `auto skip for the sitting touches the intro only`() {
        val set = setOf(AutoSkipSegmentType.RECAP)
        assertEquals(set, nuvioCAutoTypes113(set, null))
        assertEquals(set + AutoSkipSegmentType.INTRO, nuvioCAutoTypes113(set, true))
        assertEquals(set, nuvioCAutoTypes113(set + AutoSkipSegmentType.INTRO, false))
    }
}
