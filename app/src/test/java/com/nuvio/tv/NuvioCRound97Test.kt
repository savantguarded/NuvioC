package com.nuvio.tv

import com.nuvio.tv.domain.model.Video
import com.nuvio.tv.ui.screens.detail.nuvioCGraphIndexOf
import com.nuvio.tv.ui.screens.detail.nuvioCGraphModel
import com.nuvio.tv.ui.screens.detail.nuvioCGraphSeasonEpisodes
import com.nuvio.tv.ui.screens.detail.nuvioCGraphVideoFor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Round 97: series graph cell to episode mapping for the episode menu (GRAPH_OK_MENU). */
class NuvioCRound97Test {
    private fun ep(s: Int, e: Int) =
        Video(id = "tt1:$s:$e", title = "Ep $e", released = "2018-01-01", thumbnail = null, season = s, episode = e, overview = null)

    @Test fun cellMapsToItsEpisode() {
        val videos = listOf(ep(0, 1), ep(1, 1), ep(1, 2), ep(2, 1))
        assertEquals("tt1:1:2", nuvioCGraphVideoFor(videos, 1, 2)!!.id)
        assertNull(nuvioCGraphVideoFor(videos, 3, 1))
    }

    @Test fun indexSkipsSpecialsAndMissingEpisodes() {
        val videos = listOf(ep(0, 1), ep(1, 1), ep(1, 3), ep(2, 1), ep(2, 2))
        val m = nuvioCGraphModel(videos, emptyMap())
        assertEquals(1 to 1, nuvioCGraphIndexOf(m, 2, 2)) // specials are not a graph column
        assertNull(nuvioCGraphIndexOf(m, 0, 1))
        assertNull(nuvioCGraphIndexOf(m, 9, 1))
    }

    @Test fun seasonEpisodesInOrderForLeftRight() {
        val videos = listOf(ep(1, 3), ep(1, 1), ep(2, 1), ep(1, 2), ep(1, 2))
        assertEquals(listOf(1, 2, 3), nuvioCGraphSeasonEpisodes(videos, 1).map { it.episode })
    }
}
