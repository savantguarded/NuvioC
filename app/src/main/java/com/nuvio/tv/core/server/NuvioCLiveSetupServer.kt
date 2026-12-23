package com.nuvio.tv.core.server

// [fork] Nuvio C round 111 LIVE_TV_111: the page a phone opens to type a provider's details, or to copy this TV's setup to
// another one. Runs only while the TV shows its code, answers only on the secret path in that code, and logs nothing.

import com.nuvio.tv.core.nuvioc.live.LiveKind
import com.nuvio.tv.core.nuvioc.live.LiveProvider
import com.nuvio.tv.core.nuvioc.live.NuvioCLiveRules
import fi.iki.elonen.NanoHTTPD
import java.net.HttpURLConnection
import java.net.URL
import java.security.SecureRandom

class NuvioCLiveSetupServer private constructor(port: Int, private val copying: List<LiveProvider>?, private val onProviders: (List<LiveProvider>) -> Unit) : NanoHTTPD(port) {
    private val secret: String = SecureRandom().let { r -> (1..6).map { "abcdefghjkmnpqrstuvwxyz23456789"[r.nextInt(31)] }.joinToString("") }
    val path get() = "$listeningPort/$secret"

    override fun serve(session: IHTTPSession): Response {
        if (!session.uri.startsWith("/$secret")) return newFixedLengthResponse(Response.Status.NOT_FOUND, MIME_PLAINTEXT, "Not found")
        val length = session.headers["content-length"]?.toLongOrNull() ?: 0
        if (length > 200_000) return newFixedLengthResponse(Response.Status.BAD_REQUEST, MIME_PLAINTEXT, "Too long")
        if (session.method == Method.GET) return html(if (copying != null) COPY else FORM)
        return runCatching {
            val files = HashMap<String, String>()
            session.parseBody(files)
            fun f(k: String) = session.parameters[k]?.firstOrNull().orEmpty().trim()
            when {
                session.uri.endsWith("/copy") && copying == null -> { // another TV sends its providers
                    val list = LiveProvider.decode(f("providers"))
                    if (list.isEmpty()) reply("Nothing arrived.") else { onProviders(list.map { it.copy(channelsMs = 0, guideMs = 0) }); reply("OK") }
                }
                copying != null -> reply(send(f("to")))
                else -> read(::f)?.let { onProviders(listOf(it)); reply("Sent. The TV is checking it now, you can put your phone away.") } ?: reply("Something is missing. Go back and fill in the boxes for one kind.")
            }
        }.getOrElse { reply("That did not work. Go back and try again.") }
    }

    private fun read(f: (String) -> String): LiveProvider? {
        val kind = LiveKind.entries.firstOrNull { it.name == f("kind") } ?: return null
        return provider(kind, f("name"), f("url"), f("user"), f("pass"), f("mac"), f("epg"))
    }

    private fun send(to: String): String {
        val address = to.trim().removePrefix("http://").trimEnd('/')
        // only another TV on the home network, never an address outside it
        if (!Regex("""(10|192\.168|172\.(1[6-9]|2\d|3[01]))\.[\d.]+:\d{4,5}/[a-z0-9]{6}""").matches(address)) return "That is not the address on the other TV. It looks like 192.168.1.20:8110/ab12cd."
        val body = "providers=" + NuvioCLiveRules.enc(LiveProvider.encode(copying.orEmpty()))
        val c = URL("http://$address/copy").openConnection() as HttpURLConnection
        c.connectTimeout = 6_000; c.readTimeout = 6_000; c.requestMethod = "POST"; c.doOutput = true
        c.setRequestProperty("Content-Type", "application/x-www-form-urlencoded")
        c.outputStream.use { it.write(body.toByteArray()) }
        return if (c.responseCode == 200) "Sent. The other TV is getting its channels now." else "The other TV did not answer. Is its code still on screen?"
    }

    private fun html(body: String) = newFixedLengthResponse(Response.Status.OK, "text/html; charset=utf-8", HEAD + body).apply { addHeader("Cache-Control", "no-store") }
    private fun reply(text: String) = html("<h1>Live TV</h1><p>${text.replace("<", "&lt;")}</p>")

    companion object {
        fun start(copying: List<LiveProvider>? = null, onProviders: (List<LiveProvider>) -> Unit): NuvioCLiveSetupServer? {
            for (port in 8110..8120) { val s = NuvioCLiveSetupServer(port, copying, onProviders); if (runCatching { s.start(SOCKET_READ_TIMEOUT, true) }.isSuccess) return s }
            return null
        }

        /** Null when something needed is missing. Shared by the TV's own form and the phone page. */
        fun provider(kind: LiveKind, name: String, url: String, user: String, pass: String, mac: String, epg: String): LiveProvider? {
            if (url.isBlank()) return null
            if (kind == LiveKind.XTREAM && NuvioCLiveRules.loginIn(url) == null && (user.isBlank() || pass.isBlank())) return null
            if (kind == LiveKind.STALKER && !Regex("""([0-9A-Fa-f]{2}:){5}[0-9A-Fa-f]{2}""").matches(mac.trim())) return null
            val login = if (kind == LiveKind.XTREAM) NuvioCLiveRules.loginIn(url) else null
            val address = login?.first ?: if (kind == LiveKind.M3U && !url.trim().startsWith("http", true)) "http://${url.trim()}" else url.trim()
            return LiveProvider(
                java.util.UUID.randomUUID().toString().take(8), kind, name.trim().ifEmpty { "My TV" }, address, login?.second ?: user.trim(), login?.third ?: pass.trim(),
                mac.trim().uppercase(), epg.trim()
            )
        }

        private const val HEAD = """<!doctype html><meta charset=utf-8><meta name=viewport content="width=device-width,initial-scale=1"><title>Live TV</title><style>
body{background:#0b0e13;color:#fff;font:17px/1.5 system-ui,sans-serif;max-width:480px;margin:auto;padding:28px 20px 60px}h1{font-size:26px;margin:0 0 6px}p{color:#aab1bc;margin:0 0 20px}
label{display:block;margin:14px 0 6px}input,select{width:100%;box-sizing:border-box;font:inherit;color:#fff;background:#171e29;border:1px solid #2a3442;border-radius:12px;padding:13px}
button{width:100%;font:inherit;font-weight:600;border:0;border-radius:14px;padding:15px;margin-top:24px;background:#3184f5;color:#fff}[hidden]{display:none}</style>"""
        private const val FORM = """<h1>Add your TV provider</h1><p>The details go straight to your TV over your Wi-Fi and stay on it.</p><form method=post>
<label>Kind</label><select name=kind id=k onchange=s()><option value=XTREAM>Xtream login</option><option value=M3U>M3U link</option><option value=STALKER>Stalker portal</option></select>
<label>Address</label><input name=url id=u inputmode=url autocapitalize=off autocorrect=off required>
<div class="x st"><label>Username</label><input name=user autocapitalize=off autocorrect=off><label>Password</label><input name=pass autocapitalize=off autocorrect=off></div>
<div class=st><label>MAC address</label><input name=mac placeholder=00:1A:79:00:00:00 autocapitalize=characters></div>
<div class=m><label>Guide link, if you have one</label><input name=epg inputmode=url autocapitalize=off></div>
<label>Name (optional)</label><input name=name placeholder="My TV"><button>Send to TV</button></form>
<script>function s(){var v=k.value,q=function(c,o){document.querySelectorAll('.'+c).forEach(function(e){e.hidden=!o})};q('x',v!='M3U');q('m',v=='M3U');if(v!='XTREAM')q('st',v=='STALKER');u.placeholder=v=='M3U'?'http://.../playlist.m3u':'http://example.com:8080'}
var k=document.getElementById('k'),u=document.getElementById('u');function init(){document.querySelectorAll('div.st:not(.x)').forEach(function(e){e.hidden=k.value!='STALKER'})}k.addEventListener('change',init);s();init()</script>"""
        private const val COPY = """<h1>Copy to another TV</h1><p>On the other TV open Live TV, or Settings, Live TV, Providers, Add. Type the address shown under its code here.</p>
<form method=post><label>Address on the other TV</label><input name=to inputmode=url autocapitalize=off autocorrect=off placeholder=192.168.1.20:8110/ab12cd required><button>Copy</button></form>"""
    }
}
