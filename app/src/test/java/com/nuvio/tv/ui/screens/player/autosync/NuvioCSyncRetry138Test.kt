package com.nuvio.tv.ui.screens.player.autosync

import kotlinx.coroutines.runBlocking
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class NuvioCSyncRetry138Test {
    @Test
    fun `a second try really asks the server again`(): Unit = runBlocking {
        MockWebServer().use { server ->
            repeat(2) { server.enqueue(MockResponse().setResponseCode(503)) }
            val url = server.url("/busy.mkv").toString()
            assertNull(EmbeddedSubtitleTimelineLoader.load(url))
            assertNull(EmbeddedSubtitleTimelineLoader.load(url)) // the failure is remembered
            assertEquals(1, server.requestCount)
            assertNull(EmbeddedSubtitleTimelineLoader.loadAgain(url))
            assertEquals(2, server.requestCount)
        }
    }
}
