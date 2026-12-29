package com.nuvio.tv.ui.screens.settings

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class NuvioCSettingsOriginal133Test {
    private val official = visibleSettingsCategories(isPrimaryProfile = true, isEssentialMode = false, isDebugBuild = false, isWatchPartyAvailable = true)

    @Test
    fun `the menu is official's with the search on top`() {
        assertEquals(listOf(SettingsCategory.C_FIND) + official, nuvioCSettingsCategories133(official))
        assertTrue(official.none { it.group == SettingsRailGroup.NUVIO_C })
    }

    @Test
    fun `every row the search knows is in a category on show`() {
        NuvioCSettingsFind133.rows.forEach { assertTrue("${it.title}", it.category in official) }
        NuvioCSettingsFind133.rows.forEach { p ->
            if (p.section is LayoutSection) assertEquals(SettingsCategory.LAYOUT, p.category)
            if (p.section is PlaybackSection) assertEquals(SettingsCategory.PLAYBACK, p.category)
        }
    }

    @Test
    fun `the moved rows exist where they come from`() {
        val drawn = NuvioCSettingsTitles131.of.values.flatten().map { it.title }.toSet()
        NuvioCSettingsFind133.moved.keys.forEach { assertTrue("$it", it in drawn) }
        assertEquals(5, NuvioCSettingsFind133.moved.size)
    }
}
