package com.nuvio.tv

import com.nuvio.tv.ui.screens.player.NuvioCCleanOrder
import com.nuvio.tv.ui.screens.player.NuvioCCleanZone
import com.nuvio.tv.ui.screens.player.NuvioCOsdButton
import com.nuvio.tv.ui.screens.player.NuvioCPanels69
import com.nuvio.tv.ui.screens.settings.NuvioCButtonsEditor69
import com.nuvio.tv.ui.screens.settings.NuvioCCommentSourcesPref
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** [fork] Nuvio C round 69b. */
class NuvioCRound69bTest {
    @Test fun commentSourcesPref() {
        assertEquals(setOf("trakt", "imdb", "tmdb"), NuvioCCommentSourcesPref.decode(null))
        assertEquals(setOf("imdb"), NuvioCCommentSourcesPref.decode("imdb,bogus"))
        assertEquals(emptySet<String>(), NuvioCCommentSourcesPref.decode(""))
        assertEquals("trakt,tmdb", NuvioCCommentSourcesPref.encode(setOf("tmdb", "trakt")))
    }

    @Test fun editorPushesTheLastIntoMoreWhenFull() {
        // a 5th button down into a full Left (4) pushes Left's last pushable button into More
        val slots = NuvioCCleanOrder.defaults.map {
            if (it.button in setOf(NuvioCOsdButton.SOURCES, NuvioCOsdButton.CAST)) it.copy(zone = NuvioCCleanZone.LEFT) else it
        }.let(NuvioCCleanOrder::sortedByZone)
        assertEquals(4, slots.count { it.zone == NuvioCCleanZone.LEFT })
        val moved = NuvioCButtonsEditor69.cleanZone(slots, NuvioCOsdButton.EPISODES, -1) // Right -> Left
        assertEquals(4, moved.count { it.zone == NuvioCCleanZone.LEFT })
        assertTrue(moved.first { it.button == NuvioCOsdButton.EPISODES }.zone == NuvioCCleanZone.LEFT)
        assertTrue(moved.count { it.zone == NuvioCCleanZone.MORE } == slots.count { it.zone == NuvioCCleanZone.MORE } + 1)
    }

    @Test fun panelScaleIsShared() {
        assertEquals(0.85f, NuvioCPanels69.CONTENT_SCALE, 0.0001f)
    }
}
