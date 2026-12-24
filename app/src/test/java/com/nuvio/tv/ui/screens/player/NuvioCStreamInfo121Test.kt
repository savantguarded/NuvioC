package com.nuvio.tv.ui.screens.player

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** [fork] Nuvio C round 121 STREAM_INFO_121: every line has a place in the frame. */
class NuvioCStreamInfo121Test {
    @Test fun thePlaceInTheFilmStandsBesideTheHeading() {
        val lines = nuvioCHudLines69(nuvioCSteadySections(listOf(NuvioCStatsSection("PLAYBACK", listOf(NuvioCStatsRow("Position", "41:12 / 2:35:00"), NuvioCStatsRow("Rebuffers", "0")))), isMpv = false, full = true))
        val (head, rest) = nuvioCInfoParts121(lines)
        assertTrue(head!!.value.startsWith("41:12 / 2:35:00"))
        assertEquals(listOf("SOURCE", "VIDEO", "AUDIO", "NETWORK", "SYSTEM"), rest.map { it.header })
        assertTrue("lines that fit the frame", rest.sumOf { it.rows.size } in 15..18)
        assertNull(nuvioCInfoParts121(emptyList()).first)
    }
}
