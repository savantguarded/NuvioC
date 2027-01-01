package com.nuvio.tv.core.nuvioc

import kotlinx.serialization.json.JsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class NuvioCCloudSettingsTest {
    @Test
    fun encodingIgnoresInsertionOrder() {
        val a = NuvioCCloudSettings.encode(linkedMapOf("b" to JsonPrimitive(true), "a" to JsonPrimitive(3)))
        val b = NuvioCCloudSettings.encode(linkedMapOf("a" to JsonPrimitive(3), "b" to JsonPrimitive(true)))
        assertEquals(a, b)
    }

    @Test
    fun roundTrip() {
        val text = NuvioCCloudSettings.encode(mapOf("subtitle_font" to JsonPrimitive("geist"), "calendar_window_days" to JsonPrimitive(60)))
        val back = NuvioCCloudSettings.decode(text)!!
        assertEquals("geist", back["subtitle_font"]?.content)
        assertEquals("60", back["calendar_window_days"]?.content)
    }

    @Test
    fun brokenTextIsIgnored() {
        assertNull(NuvioCCloudSettings.decode("not json"))
    }

    @Test
    fun defaultsCoverEveryTravellingSetting() {
        val keys = NuvioCCloudSettings.decode(NuvioCCloudSettings.DEFAULTS)!!.keys
        // 14 settings + version (round 30: calendar_tmdb_soon), + 6 (round 51 cloud_settings_all), + 8 (round 52 cloud_settings_more)
        // round 85: Roulette's 4 keys became Explore's 3 (explore_type, explore_watch, explore_filters)
        assertEquals(37 + (if (com.nuvio.tv.NuvioCFeatures.SIDEBAR_FADE) 1 else 0) + (if (com.nuvio.tv.NuvioCFeatures.COMMENTS_V69B) 1 else 0) + (if (com.nuvio.tv.NuvioCFeatures.SYNC_PILL_CLOUD_74) 1 else 0), keys.size) // round 69: + sidebar_fade; 69b: + comment_sources; 74: + sub_sync_pill; 105: + addon_subs_first, trailer_idle_full; 106: + focus_glide; 113: + skip_sources; 115: + seek_thumbs; 122: + sidebar_order; 124: + insights_menu; 136: + seekr_key; 140: + show_specials
    }
}
