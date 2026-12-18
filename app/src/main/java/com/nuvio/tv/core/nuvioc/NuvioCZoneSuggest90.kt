package com.nuvio.tv.core.nuvioc

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.time.ZoneId

/**
 * [fork] round 90 CALENDAR_ZONE_SUGGEST_90: a time zone guessed from the internet connection, for the Calendar
 * picker's "Suggested" row. ipwho.is first, ipapi.co as backup; asked once per app run, nothing is stored.
 */
object NuvioCZoneSuggest90 {
    @Volatile private var answer: CompletableDeferred<String?>? = null

    private fun get(url: String): JSONObject? {
        val c = URL(url).openConnection() as HttpURLConnection
        return try {
            c.connectTimeout = 4_000
            c.readTimeout = 4_000
            c.setRequestProperty("User-Agent", "NuvioC")
            if (c.responseCode !in 200..299) null else JSONObject(c.inputStream.bufferedReader().use { it.readText() })
        } catch (_: Exception) {
            null
        } finally {
            c.disconnect()
        }
    }

    private fun valid(id: String?): String? =
        id?.takeIf { it.contains('/') && runCatching { ZoneId.of(it) }.isSuccess }

    private fun lookUp(): String? =
        valid(get("https://ipwho.is/?fields=timezone")?.optJSONObject("timezone")?.optString("id"))
            ?: valid(get("https://ipapi.co/json/")?.optString("timezone"))

    private val scope = kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.SupervisorJob() + Dispatchers.IO)

    /** Starts the lookup (once per run); safe to call often. */
    fun warm(): CompletableDeferred<String?> = synchronized(this) {
        answer ?: CompletableDeferred<String?>().also { d ->
            answer = d
            scope.launch { d.complete(runCatching { lookUp() }.getOrNull()) }
        }
    }

    /** The suggested zone id, waiting at most [waitMs] for the lookup. */
    suspend fun get(waitMs: Long = 2_500L): String? = withTimeoutOrNull(waitMs) { warm().await() }
}
