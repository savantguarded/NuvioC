package com.nuvio.tv.data.nuvioc.live

// [fork] Nuvio C round 111 LIVE_TV_111: Live TV's own web client (its DNS choice never touches the rest of the app) and the
// Stalker portal connection. The Stalker client itself (com.nuvio.stalker) is from Nuvio + IPTV by ghbarker and homelessbrian (GPL v3).

import android.content.Context
import com.nuvio.stalker.StalkerClient
import com.nuvio.stalker.StalkerConfig
import com.nuvio.stalker.StalkerError
import com.nuvio.stalker.StalkerException
import com.nuvio.stalker.StalkerGuideHttpResponse
import com.nuvio.stalker.StalkerGuideReader
import com.nuvio.stalker.StalkerGuideRow
import com.nuvio.stalker.StalkerHttpResponse
import com.nuvio.stalker.StalkerStreamRef
import com.nuvio.stalker.StalkerStreamingGuideTransport
import com.nuvio.tv.core.network.IPv4FirstDns
import com.nuvio.tv.core.nuvioc.live.LiveFail
import com.nuvio.tv.core.nuvioc.live.LiveFailure
import com.nuvio.tv.core.nuvioc.live.LiveProvider
import com.nuvio.tv.core.nuvioc.live.NuvioCLiveRules
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runInterruptible
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.dnsoverhttps.DnsOverHttps
import java.io.BufferedInputStream
import java.io.InputStream
import java.net.InetAddress
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import java.util.zip.GZIPInputStream

object NuvioCLiveNet {
    const val AGENT = "Mozilla/5.0 (Linux; Android 12) NuvioC"
    @Volatile private var made: Pair<String, OkHttpClient>? = null

    fun client(c: Context): OkHttpClient {
        val dns = NuvioCLivePrefs.dns(c)
        made?.let { if (it.first == dns) return it.second }
        val base = OkHttpClient.Builder().connectTimeout(12, TimeUnit.SECONDS).readTimeout(30, TimeUnit.SECONDS).retryOnConnectionFailure(true).build()
        fun over(url: String, vararg ip: String) = DnsOverHttps.Builder().client(base).url(url.toHttpUrl()).bootstrapDnsHosts(ip.map { InetAddress.getByName(it) }).build()
        val pick = when (dns) {
            "cloudflare" -> over("https://cloudflare-dns.com/dns-query", "1.1.1.1", "1.0.0.1")
            "google" -> over("https://dns.google/dns-query", "8.8.8.8", "8.8.4.4")
            else -> okhttp3.Dns.SYSTEM
        }
        return base.newBuilder().dns(IPv4FirstDns(pick)).build().also { made = dns to it }
    }

    private fun request(url: String, agent: String): Request = try {
        Request.Builder().url(url).header("User-Agent", agent.ifBlank { AGENT }).build()
    } catch (_: IllegalArgumentException) { throw LiveFailure(LiveFail.NETWORK) }

    /** Opens [url] and hands over its text or XML as it arrives, unzipped when it is zipped. */
    fun <T> open(c: Context, url: String, agent: String, use: (InputStream) -> T): T {
        val call = client(c).newCall(request(url, agent))
        val res = try { call.execute() } catch (_: java.io.IOException) { throw LiveFailure(LiveFail.NETWORK) }
        return res.use { r ->
            if (!r.isSuccessful) throw LiveFailure(NuvioCLiveRules.fail(r.code))
            val raw = BufferedInputStream(r.body?.byteStream() ?: throw LiveFailure(LiveFail.NETWORK), 1 shl 16)
            raw.mark(4)
            val zipped = raw.read() == 0x1f && raw.read() == 0x8b
            raw.reset()
            try { use(if (zipped) GZIPInputStream(raw, 1 shl 16) else raw) } catch (_: com.google.gson.stream.MalformedJsonException) { throw LiveFailure(LiveFail.ANSWER) } catch (_: java.io.IOException) { throw LiveFailure(LiveFail.NETWORK) }
        }
    }

    // ---- Stalker ----

    private class Portal(val key: String, val client: StalkerClient)
    private val portals = ConcurrentHashMap<String, Portal>()

    fun stalker(c: Context, p: LiveProvider): StalkerClient {
        val key = listOf(p.url, p.mac, p.user, p.pass, NuvioCLivePrefs.dns(c)).joinToString("|")
        portals[p.id]?.let { if (it.key == key) return it.client }
        val zone = ZoneId.systemDefault().id
        val made = StalkerClient(
            StalkerConfig(NuvioCLiveRules.server(p.url).let { s -> if (p.url.contains("/c", true) && !s.endsWith("/c")) "$s/c/" else "$s/" }, p.mac.trim().uppercase(), p.user, p.pass, timezone = zone),
            object : StalkerStreamingGuideTransport {
                override suspend fun get(url: String, headers: Map<String, String>) = runInterruptible(Dispatchers.IO) {
                    call(c, url, headers).use { StalkerHttpResponse(it.code, it.body?.string().orEmpty(), it.headers.toMap(), it.request.url.toString()) }
                }
                override suspend fun getGuide(url: String, headers: Map<String, String>, onRow: (String?, StalkerGuideRow) -> Unit) = runInterruptible(Dispatchers.IO) {
                    call(c, url, headers).use { r ->
                        val error = if (r.isSuccessful) r.body?.charStream()?.let { StalkerGuideReader.read(it, onRow) } else null
                        StalkerGuideHttpResponse(r.code, error, r.request.url.toString())
                    }
                }
            },
            { System.currentTimeMillis() },
            { value, z -> runCatching { LocalDateTime.parse(value.replace('T', ' '), DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")).atZone(ZoneId.of(z)).toInstant().toEpochMilli() }.getOrNull() }
        )
        portals[p.id] = Portal(key, made)
        return made
    }

    fun forget(pid: String) { portals.remove(pid) }

    private fun call(c: Context, url: String, headers: Map<String, String>): Response = try {
        client(c).newCall(Request.Builder().url(url).apply { headers.forEach { (k, v) -> header(k, v) } }.build()).execute()
    } catch (_: java.net.SocketTimeoutException) { throw StalkerException(StalkerError.TIMED_OUT)
    } catch (_: java.io.IOException) { throw StalkerException(StalkerError.CONNECTION_FAILED) }

    /** A fresh address every time: a portal's links stop working after a while. */
    suspend fun stalkerLink(c: Context, p: LiveProvider, saved: String): Pair<String, Map<String, String>> {
        val ref = StalkerStreamRef.decode(saved) ?: throw LiveFailure(LiveFail.GONE)
        val client = stalker(c, p)
        return try {
            val r = client.resolve(ref)
            r.url to (r.headers + client.mediaAuthorization().headersFor(r.url))
        } catch (e: StalkerException) { throw LiveFailure(why(e)) }
    }

    fun why(e: StalkerException): LiveFail = when (e.error) {
        StalkerError.AUTHENTICATION_REQUIRED, StalkerError.AUTHENTICATION_FAILED, StalkerError.DEVICE_AUTH_REQUIRED, StalkerError.INVALID_CONFIG -> LiveFail.LOGIN
        StalkerError.ACCOUNT_BLOCKED -> LiveFail.EXPIRED
        StalkerError.LINK_UNAVAILABLE -> LiveFail.GONE
        else -> LiveFail.NETWORK
    }
}
