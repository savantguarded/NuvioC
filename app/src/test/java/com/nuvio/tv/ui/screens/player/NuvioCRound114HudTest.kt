package com.nuvio.tv.ui.screens.player

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** [fork] Nuvio C round 114 HUD_STILL_114: a warning never adds a line to Stats for nerds. */
class NuvioCRound114HudTest {
    private fun lines(vararg system: NuvioCStatsRow) =
        nuvioCHudLines69(nuvioCSteadySections(listOf(NuvioCStatsSection("SYSTEM", system.toList())), isMpv = false, full = true))

    @Test fun warningsKeepTheHeight() {
        val calm = lines(NuvioCStatsRow("CPU", "40%"), NuvioCStatsRow("Memory", "212 MB"))
        val hot = lines(NuvioCStatsRow("CPU", "40%"), NuvioCStatsRow("Memory", "212 MB"), NuvioCStatsRow("Thermal", "Severe", DebugStatSeverity.DANGER), NuvioCStatsRow("Paging", "9/s", DebugStatSeverity.WARNING))
        assertEquals(calm.map { s -> s.rows.map { it.label } }, hot.map { s -> s.rows.map { it.label } })
        assertFalse(calm.last().rows.any { "OK" in it.value })
        val cpu = hot.last().rows.first { it.label == "CPU" }
        assertTrue("heat" in cpu.value)
        assertEquals(DebugStatSeverity.DANGER, cpu.severity)
    }
}
