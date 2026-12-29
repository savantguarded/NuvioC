package com.nuvio.tv.ui.screens.settings

import com.nuvio.tv.R
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class NuvioCSettingsMap131Test {
    private val map = NuvioCSettingsMap131

    @Test
    fun `every row has exactly one place`() {
        val parts = map.groups.values.flatten().flatMap { it.parts + it.more }
        // Concierge's own menu switch stands with the other pages of the menu
        val elsewhere = setOf<Any>(R.string.nuvio_c_concierge_set_menu)
        NuvioCSettingsTitles131.of.forEach { (from, rows) ->
            assertTrue("$from is on no page", parts.any { it.from == from })
            rows.filter { it.title !in elsewhere }.forEach { row ->
                val times = parts.count { it.from == from && it.takes(row) }
                assertEquals("$from, row ${row.title} (card ${row.card})", 1, times)
            }
        }
    }

    @Test
    fun `every section of Layout and Playback is somewhere`() {
        val used = map.groups.values.flatten().flatMap { it.parts + it.more }.map { it.from }.toSet()
        assertEquals(setOf(LayoutSection.DISCOVER_LAYOUT), LayoutSection.entries.toSet() - used)
        assertEquals(emptySet<Any>(), PlaybackSection.entries.toSet() - used)
    }

    @Test
    fun `pages have their own ids and known parents`() {
        val pages = map.groups.values.flatten()
        assertEquals(pages.size, pages.map { it.id }.toSet().size)
        pages.mapNotNull { it.parent }.forEach { assertTrue(it, map.page(it) != null) }
        pages.filter { it.pane }.forEach { assertEquals(it.id, 1, it.parts.size) }
    }

    @Test
    fun `the rail has every group and Find`() {
        assertEquals(map.groups.keys + SettingsCategory.C_FIND, nuvioCSettingsGroups131(isDebugBuild = false).toSet())
        nuvioCSettingsGroups131(false).forEach { assertTrue(it.name, name131(it).isNotEmpty()) }
    }
}
