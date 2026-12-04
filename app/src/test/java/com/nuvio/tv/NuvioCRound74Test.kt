package com.nuvio.tv

import com.nuvio.tv.core.nuvioc.NuvioCCloudSettings
import com.nuvio.tv.ui.components.nuvioCBadgeText
import com.nuvio.tv.ui.screens.player.NuvioCSyncBy
import com.nuvio.tv.ui.screens.player.autosync.AutoSyncState
import com.nuvio.tv.ui.screens.player.autosync.AutoSyncSyncedSubtitle
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** [fork] Nuvio C round 74: the pure rules behind the round's tweaks. */
class NuvioCRound74Test {

    @After fun clear() = AutoSyncSyncedSubtitle.clear()

    @Test fun resolutionBadgesReadWithASmallP() {
        assertEquals("1080p", nuvioCBadgeText("1080P"))
        assertEquals("720p", nuvioCBadgeText("720P"))
        assertEquals("480p", nuvioCBadgeText("480P"))
        assertEquals("2160p", nuvioCBadgeText("2160P"))
    }

    @Test fun otherBadgesKeepTheirCapitals() {
        assertEquals("4K", nuvioCBadgeText("4K"))
        assertEquals("WEB-DL", nuvioCBadgeText("WEB-DL"))
        assertEquals("DD+", nuvioCBadgeText("DD+"))
        assertEquals("HDR10", nuvioCBadgeText("HDR10"))
        assertEquals("DOLBY VISION", nuvioCBadgeText("DOLBY VISION"))
    }

    @Test fun showSyncStatusTravelsWithTheProfile() {
        val defaults = NuvioCCloudSettings.decode(NuvioCCloudSettings.DEFAULTS)!!
        assertEquals(true, defaults["sub_sync_pill"]?.content?.toBooleanStrict())
    }

    /** Every setting key in NuvioCPrefs either travels with the profile or is listed as this-TV-only on purpose. */
    @Test fun everyForkPrefsSettingIsSyncedOrListed() {
        val src = listOf("src/main/java/com/nuvio/tv/core/nuvioc/NuvioCPrefs.kt", "app/src/main/java/com/nuvio/tv/core/nuvioc/NuvioCPrefs.kt")
            .map(::File).first { it.exists() }.readText()
        val keys = Regex("""get(?:Boolean|String|Int|Float|Long)\((?:KEY_[A-Z_]+|"([a-z0-9_]+)")""").findAll(src)
            .mapNotNull { it.groupValues[1].ifBlank { null } }.toSet() +
            Regex("""const val KEY_[A-Z_]+ = "([a-z0-9_]+)"""").findAll(src).map { it.groupValues[1] }.toSet()
        assertTrue(keys.isNotEmpty())
        val travelling = NuvioCCloudSettings.decode(NuvioCCloudSettings.DEFAULTS)!!.keys
        val missing = keys.filter { it !in travelling && it !in NuvioCCloudSettings.THIS_TV_ONLY }
        assertTrue("not synced and not listed as this TV only: $missing", missing.isEmpty())
    }

    @Test fun syncSourceFollowsWhoSetTheStatus() {
        AutoSyncSyncedSubtitle.mark("u", AutoSyncState.SYNCED)
        assertEquals(NuvioCSyncBy.Source.EMBEDDED, NuvioCSyncBy.current())
        AutoSyncSyncedSubtitle.mark("u", AutoSyncState.SYNCED)
        NuvioCSyncBy.noteAudio()
        assertEquals(NuvioCSyncBy.Source.AUDIO, NuvioCSyncBy.current())
        AutoSyncSyncedSubtitle.mark("u", AutoSyncState.SYNCED)
        NuvioCSyncBy.noteSaved()
        assertEquals(NuvioCSyncBy.Source.SAVED, NuvioCSyncBy.current())
        AutoSyncSyncedSubtitle.mark("u", AutoSyncState.SYNCED) // auto sync again: a new status
        assertEquals(NuvioCSyncBy.Source.EMBEDDED, NuvioCSyncBy.current())
        AutoSyncSyncedSubtitle.start("u")
        assertNull(NuvioCSyncBy.current())
    }
}
