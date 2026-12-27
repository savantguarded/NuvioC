package com.nuvio.tv.core.nuvioc

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime
import java.time.ZoneId

class NuvioCRound129Test {
    private val r = NuvioCRound129Rules
    private val zone = ZoneId.of("Africa/Lagos")
    private fun at(text: String) = LocalDateTime.parse(text).atZone(zone).toInstant().toEpochMilli()

    @Test
    fun `a gap in the five is filled with the best that is new and fits`() {
        assertEquals(listOf("c", "e"), r.spare(listOf("a", "b", "c", "c", "d", "e", "f"), setOf("a", "b")) { it != "d" }.take(2).toList())
        assertTrue(r.spare(listOf("a"), setOf("a")) { true }.none())
    }

    @Test
    fun `the guide's jumps are in order and leave out an evening that is here already`() {
        val noon = at("2026-12-27T12:00:00")
        val all = r.jumps(noon, zone)
        assertEquals(listOf("Now", "This evening", "Tomorrow morning", "Tomorrow evening", "Tuesday morning", "Tuesday evening"), all.map { it.name })
        assertEquals(all.map { it.at }.sorted(), all.map { it.at })
        assertEquals(at("2026-12-28T20:00:00"), all[3].at)
        assertFalse(r.jumps(at("2026-12-27T19:45:00"), zone).any { it.name == "This evening" })
    }

    @Test
    fun `listings reach a day past where the guide stands`() {
        val now = at("2026-12-27T12:00:00")
        assertEquals(now + 36 * 3_600_000L, r.reach(now, 0))
        assertEquals(at("2026-12-30T20:00:00"), r.reach(now, at("2026-12-29T20:00:00")))
    }

    @Test
    fun `a subscription's end is said once a day in its last week`() {
        val now = at("2026-12-27T22:00:00")
        assertEquals("Your subscription with TV ends in 3 days", r.ending("TV", at("2026-12-30T01:00:00"), now, zone, ""))
        assertEquals("Your subscription with TV ends tomorrow", r.ending("TV", at("2026-12-28T01:00:00"), now, zone, "2026-12-26"))
        assertEquals("Your subscription with TV ends today", r.ending("TV", at("2026-12-27T23:00:00"), now, zone, ""))
        assertNull(r.ending("TV", at("2026-12-30T01:00:00"), now, zone, "2026-12-27"))
        assertNull(r.ending("TV", at("2027-01-30T01:00:00"), now, zone, ""))
        assertNull(r.ending("TV", 0, now, zone, "")); assertNull(r.ending("TV", now - 1, now, zone, ""))
    }

    @Test
    fun `a press meant for the page is not taken by a reminder, and speeds read well`() {
        assertFalse(r.mine(300)); assertTrue(r.mine(3_000))
        assertEquals("8.0 Mb/s", r.speed(1_000_000, 1_000)); assertEquals("\u2014", r.speed(5, 0))
    }
}
