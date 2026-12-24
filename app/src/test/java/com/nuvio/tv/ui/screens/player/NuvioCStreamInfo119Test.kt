package com.nuvio.tv.ui.screens.player

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class NuvioCStreamInfo119Test {
    private fun rows(d: StreamInfoData, visual: String? = "SDR", untouched: Boolean = false) =
        nuvioCInfoRows119(d, visual, untouched, "Off", "Add-on", "Inside the file", "Embedded", "Passthrough") { mapOf("en" to "English")[it] ?: it }

    @Test
    fun `always the same five rows`() {
        assertEquals(rows(StreamInfoData()).map { it.label }, rows(StreamInfoData(videoWidth = 3840, videoHeight = 2160, subtitleName = "English SDH")).map { it.label })
        assertEquals(5, rows(StreamInfoData()).size)
        assertEquals("Off", rows(StreamInfoData())[2].main)
    }

    @Test
    fun `every fact once`() {
        val r = rows(
            StreamInfoData(
                addonName = "AIOStreams", streamName = "1080p", filename = "Utopia.S02E03.1080p.ALL4.WEB-DL.AAC2.0.H.264-RAWR.mkv", fileSize = 1_700_000_000L, videoCodec = "H.264", videoWidth = 1920, videoHeight = 1080,
                videoFrameRate = 25f, videoBitrate = 5_300_000, audioCodec = "AAC", audioChannels = "Stereo", audioSampleRate = 48_000, audioLanguage = "en", subtitleName = "English SDH", subtitleLanguage = "en", subtitleCodec = "SRT",
                subtitleSource = "Embedded", playerEngine = "ExoPlayer"
            )
        )
        assertEquals("1080p", r[0].main); assertEquals("25 fps \u00B7 5.3 Mbps \u00B7 H.264", r[0].rest)
        assertTrue(r[1].rest, "English" in r[1].rest && "48 kHz" in r[1].rest)
        assertEquals("English SDH", r[2].main); assertEquals("SRT \u00B7 Inside the file", r[2].rest)
        assertEquals("WEB-DL from ALL4", r[3].main); assertTrue(r[3].rest, r[3].rest.startsWith("RAWR"))
        assertEquals("ExoPlayer", r[4].main); assertEquals("AIOStreams", r[4].rest)
    }

    @Test
    fun `passthrough takes the place of the sample rate`() {
        val r = rows(StreamInfoData(videoWidth = 3840, videoHeight = 2160, audioCodec = "TrueHD", audioSampleRate = 48_000), visual = "DV", untouched = true)
        assertEquals("4K Dolby Vision", r[0].main); assertTrue("Passthrough" in r[1].rest && "kHz" !in r[1].rest)
    }
}
