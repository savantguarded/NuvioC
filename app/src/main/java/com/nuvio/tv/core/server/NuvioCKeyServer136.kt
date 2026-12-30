package com.nuvio.tv.core.server

// [fork] Nuvio C round 136 SEEKR_136: the page a phone opens to paste a key. Runs only while the TV shows its code, answers
// only on the secret path in that code, and logs nothing.

import fi.iki.elonen.NanoHTTPD
import java.security.SecureRandom

class NuvioCKeyServer136 private constructor(port: Int, private val service: String, private val onKey: (String) -> Unit) : NanoHTTPD(port) {
    private val secret: String = SecureRandom().let { r -> (1..8).map { "abcdefghjkmnpqrstuvwxyz23456789"[r.nextInt(31)] }.joinToString("") }
    val path get() = "$listeningPort/$secret"

    override fun serve(session: IHTTPSession): Response {
        if (session.uri.trimEnd('/') != "/$secret") return newFixedLengthResponse(Response.Status.NOT_FOUND, MIME_PLAINTEXT, "Not found")
        if (session.method == Method.GET) return html("""<h1>$service key</h1><p>It goes straight to your TV over your Wi-Fi.</p><form method=post><label for=k>Key</label>
<input id=k name=key autocapitalize=off autocorrect=off autocomplete=off spellcheck=false required><button>Send to TV</button></form>""")
        if ((session.headers["content-length"]?.toLongOrNull() ?: 0) > 4_000) return html("<h1>$service key</h1><p>That is too long for a key.</p>")
        val key = runCatching {
            session.parseBody(HashMap())
            session.parameters["key"]?.firstOrNull()?.trim()
        }.getOrNull()
        if (key == null || !looksLikeKey(key)) return html("<h1>$service key</h1><p>That does not look like a key. Go back and copy it again.</p>")
        onKey(key)
        return html("<h1>Sent</h1><p>The TV is checking it now.</p>")
    }

    private fun html(body: String) = newFixedLengthResponse(Response.Status.OK, "text/html; charset=utf-8", HEAD + body).apply { addHeader("Cache-Control", "no-store") }

    companion object {
        /** One word of plain signs; anything else can't travel in a request's header. */
        fun looksLikeKey(key: String): Boolean = key.length in 8..256 && key.all { it in '!'..'~' }

        fun start(service: String, onKey: (String) -> Unit): NuvioCKeyServer136? {
            for (port in 8121..8130) { val s = NuvioCKeyServer136(port, service, onKey); if (runCatching { s.start(SOCKET_READ_TIMEOUT, true) }.isSuccess) return s }
            return null
        }

        private const val HEAD = """<!doctype html><meta charset=utf-8><meta name=viewport content="width=device-width,initial-scale=1"><title>Nuvio C</title><style>
body{background:#0b0e13;color:#fff;font:17px/1.5 system-ui,sans-serif;max-width:480px;margin:auto;padding:28px 20px 60px}h1{font-size:26px;margin:0 0 6px}p{color:#aab1bc;margin:0 0 20px}
label{display:block;margin:14px 0 6px}input{width:100%;box-sizing:border-box;font:inherit;color:#fff;background:#171e29;border:1px solid #2a3442;border-radius:12px;padding:13px}
button{width:100%;font:inherit;font-weight:600;border:0;border-radius:14px;padding:15px;margin-top:24px;background:#3184f5;color:#fff}</style>"""
    }
}
