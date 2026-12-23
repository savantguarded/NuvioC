package com.nuvio.tv.core.nuvioc.live

// [fork] Nuvio C round 111 LIVE_TV_111: M3U, XMLTV and Xtream readers. All read as the data arrives and hand each entry over
// at once, so a 200 MB guide never sits in memory. The playlist quirks handled here (Kodi headers, quoted VLC options, stray
// tags, guides cut off half way) follow Nuvio + IPTV by homelessbrian and contributors (GPL v3).

import com.google.gson.stream.JsonReader
import com.google.gson.stream.JsonToken
import org.xmlpull.v1.XmlPullParser
import java.io.BufferedReader
import java.io.Reader

object NuvioCM3u {
    /** Returns the guide links named in the playlist's first line. */
    fun read(reader: BufferedReader, onEntry: (LiveRaw) -> Unit): List<String> {
        val guides = LinkedHashSet<String>()
        var info: String? = null
        var group: String? = null
        val headers = LinkedHashMap<String, String>()
        var n = 0
        while (true) {
            val line = (reader.readLine() ?: break).trim().removePrefix("\uFEFF")
            when {
                line.isEmpty() -> Unit
                line.startsWith("#EXTM3U", true) -> attributes(line).let { a ->
                    listOf("url-tvg", "x-tvg-url", "tvg-url").forEach { k -> a[k]?.split(',')?.map { it.trim() }?.filter { it.startsWith("http") }?.let(guides::addAll) }
                }
                line.startsWith("#EXTINF", true) -> { info = line; group = null }
                line.startsWith("#EXTGRP:", true) -> group = line.substringAfter(':').trim().ifEmpty { null }
                line.startsWith("#EXTVLCOPT:", true) -> {
                    val opt = line.substringAfter(':')
                    val v = opt.substringAfter('=', "").trim().removeSurrounding("\"").trim()
                    when (opt.substringBefore('=').trim().lowercase()) {
                        "http-user-agent" -> headers["User-Agent"] = v
                        "http-referrer", "http-referer" -> headers["Referer"] = v
                        "http-origin" -> headers["Origin"] = v
                    }
                }
                line.startsWith("#") -> Unit
                else -> {
                    val i = info
                    if (i != null) {
                        val pipe = line.indexOf('|')
                        val url = (if (pipe > 0) line.substring(0, pipe) else line).trim()
                        if (pipe > 0) line.substring(pipe + 1).split('&').forEach { p ->
                            val k = p.substringBefore('=').trim()
                            if (k.isNotEmpty()) headers[header(k)] = runCatching { java.net.URLDecoder.decode(p.substringAfter('=', ""), "UTF-8") }.getOrDefault("")
                        }
                        val a = attributes(i)
                        val name = title(i).ifBlank { a["tvg-name"].orEmpty() }
                        if (name.isNotBlank() && !NuvioCLiveRules.isOnDemand(url) && !NuvioCLiveRules.isHeading(name)) {
                            a["user-agent"]?.let { headers["User-Agent"] = it }
                            n++
                            onEntry(
                                LiveRaw(
                                    (a["tvg-chno"] ?: a["channel-number"])?.trim()?.toIntOrNull() ?: n, name.trim(),
                                    (a["group-title"]?.trim()?.ifEmpty { null } ?: group)?.substringBefore(';')?.trim().orEmpty().ifEmpty { "Other" },
                                    (a["tvg-logo"] ?: a["logo"]).orEmpty().trim(), url, a["tvg-id"].orEmpty().trim(), headers.toMap()
                                )
                            )
                        }
                    }
                    info = null; group = null; headers.clear()
                }
            }
        }
        return guides.toList()
    }

    private fun header(k: String) = when (k.lowercase()) { "user-agent" -> "User-Agent"; "referer", "referrer" -> "Referer"; "origin" -> "Origin"; "cookie" -> "Cookie"; else -> k }

    /** name="value" pairs, in one pass. */
    fun attributes(line: String): Map<String, String> {
        val out = HashMap<String, String>(12)
        var i = 0
        while (true) {
            val eq = line.indexOf('=', i)
            if (eq < 0 || eq + 1 >= line.length) return out
            var s = eq
            while (s > 0 && (line[s - 1].isLetterOrDigit() || line[s - 1] == '-' || line[s - 1] == '_')) s--
            val key = line.substring(s, eq).lowercase()
            if (line[eq + 1] == '"') {
                val close = line.indexOf('"', eq + 2)
                if (close < 0) return out
                if (key.isNotEmpty()) out[key] = line.substring(eq + 2, close)
                i = close + 1
            } else {
                var e = eq + 1
                while (e < line.length && line[e] != ' ' && line[e] != ',') e++
                if (key.isNotEmpty() && key !in out) out[key] = line.substring(eq + 1, e)
                i = maxOf(e, eq + 1)
            }
        }
    }

    /** The name after the first comma outside quotes. */
    fun title(info: String): String {
        var quoted = false
        info.forEachIndexed { i, c -> if (c == '"') quoted = !quoted else if (c == ',' && !quoted) return info.substring(i + 1).trim() }
        return ""
    }
}

object NuvioCXmltv {
    /**
     * [choose] is asked once, when the guide's channel list has been read: which ids to keep. A guide with no list up front asks
     * [chooseLate] per id. Returns how many programmes were handed over; a file broken half way keeps what came before.
     */
    fun read(
        p: XmlPullParser, from: Long, to: Long,
        choose: (Map<String, List<String>>) -> Set<String>, chooseLate: (String) -> Boolean, onProgram: (String, LiveProgram) -> Unit
    ): Int {
        val channels = LinkedHashMap<String, List<String>>()
        var wanted: Set<String>? = null
        val late = HashMap<String, Boolean>()
        var n = 0
        try {
            var e = p.eventType
            while (e != XmlPullParser.END_DOCUMENT) {
                if (e == XmlPullParser.START_TAG && p.name == "channel") {
                    val id = p.getAttributeValue(null, "id")
                    val names = ArrayList<String>(2)
                    val depth = p.depth
                    e = p.next()
                    while (e != XmlPullParser.END_DOCUMENT && !(e == XmlPullParser.END_TAG && p.depth <= depth)) {
                        if (e == XmlPullParser.START_TAG && p.name == "display-name") text(p).takeIf { it.isNotBlank() }?.let(names::add)
                        e = p.next()
                    }
                    if (id != null) channels[id] = names
                } else if (e == XmlPullParser.START_TAG && p.name == "programme") {
                    val w = wanted ?: choose(channels).also { wanted = it }
                    val id = p.getAttributeValue(null, "channel").orEmpty()
                    val keep = id.isNotEmpty() && (id in w || (id !in channels && late.getOrPut(id) { chooseLate(id) }))
                    val a = time(p.getAttributeValue(null, "start")); val b = time(p.getAttributeValue(null, "stop"))
                    val use = keep && a != null && (b == null || (b > from && b > a)) && a < to
                    var title = ""; var sub = ""; var desc = ""; var kind = ""; var icon = ""
                    val depth = p.depth
                    e = p.next()
                    // a programme that was never closed ends where the next one starts
                    while (e != XmlPullParser.END_DOCUMENT && !(e == XmlPullParser.END_TAG && p.depth <= depth) && !(e == XmlPullParser.START_TAG && p.name == "programme")) {
                        if (use && e == XmlPullParser.START_TAG) when (p.name) {
                            "title" -> { val lang = p.getAttributeValue(null, "lang"); val t = text(p); if (title.isEmpty() || lang == "en") title = t }
                            "sub-title" -> if (sub.isEmpty()) sub = text(p)
                            "desc" -> if (desc.isEmpty()) desc = text(p)
                            "category" -> if (kind.isEmpty()) kind = text(p)
                            "icon" -> icon = p.getAttributeValue(null, "src").orEmpty()
                        }
                        e = p.next()
                    }
                    if (use && a != null && (title.isNotBlank() || b != null)) { // a last entry cut off half way has neither
                        val words = listOf(sub, desc).filter { it.isNotBlank() && it != title }.joinToString(". ").take(500)
                        onProgram(id, LiveProgram(a, b ?: (a + 3_600_000L), title.ifBlank { "No information" }.take(200), words, kind.take(40), icon.take(300)))
                        n++
                    }
                    if (e == XmlPullParser.START_TAG) continue // already on the next programme
                }
                e = p.next()
            }
        } catch (x: org.xmlpull.v1.XmlPullParserException) { if (n == 0) throw LiveFailure(LiveFail.ANSWER)
        } catch (x: java.io.IOException) { if (n == 0) throw LiveFailure(LiveFail.NETWORK) }
        return n
    }

    /** The words in a tag; leaves the parser on its end tag. */
    private fun text(p: XmlPullParser): String {
        val sb = StringBuilder()
        val depth = p.depth
        var e = p.next()
        while (e != XmlPullParser.END_DOCUMENT && !(e == XmlPullParser.END_TAG && p.depth <= depth)) {
            if (e == XmlPullParser.TEXT) sb.append(p.text)
            e = p.next()
        }
        return sb.toString().trim()
    }

    /** "20261223203000 +0100", also without seconds or zone (then UTC). */
    fun time(raw: String?): Long? {
        val t = raw?.trim() ?: return null
        val digits = t.takeWhile { it.isDigit() }
        if (digits.length < 12) return null
        fun n(a: Int, b: Int) = digits.substring(a, b).toInt()
        val sec = if (digits.length >= 14) n(12, 14) else 0
        val y = n(0, 4); val m = n(4, 6); val d = n(6, 8)
        if (m !in 1..12 || d !in 1..31) return null
        // days since 1970 (civil calendar), so no date object is made for each of half a million programmes
        val yy = if (m <= 2) y - 1 else y
        val era = Math.floorDiv(yy, 400)
        val yoe = yy - era * 400
        val doy = (153 * (m + (if (m > 2) -3 else 9)) + 2) / 5 + d - 1
        val days = era * 146097L + (yoe * 365L + yoe / 4 - yoe / 100 + doy) - 719468L
        val zone = t.substring(digits.length).trim()
        val sign = when (zone.firstOrNull()) { '+' -> 1; '-' -> -1; else -> 0 }
        val zd = zone.drop(1).filter { it.isDigit() }
        val off = if (sign != 0 && zd.length >= 4) sign * (zd.substring(0, 2).toInt() * 60 + zd.substring(2, 4).toInt()) else 0
        return (days * 86400L + n(8, 10) * 3600L + n(10, 12) * 60L + sec - off * 60L) * 1000L
    }
}

object NuvioCXtream {
    data class Account(val ok: Boolean, val expired: Boolean, val expiresMs: Long, val streams: Int)

    fun account(reader: Reader, now: Long): Account {
        var auth = true; var status = ""; var exp = 0L; var max = 0
        JsonReader(reader).apply { isLenient = true }.use { r ->
            each(r) { top ->
                if (top != "user_info" || r.peek() != JsonToken.BEGIN_OBJECT) r.skipValue()
                else each(r) { k ->
                    val v = scalar(r)
                    when (k) { "auth" -> auth = v != "0" && v != "false"; "status" -> status = v; "exp_date" -> exp = (v.toLongOrNull() ?: 0) * 1000; "max_connections" -> max = v.toIntOrNull() ?: 0 }
                }
            }
        }
        val over = status.equals("Expired", true) || (exp in 1 until now)
        return Account(auth && !status.equals("Banned", true) && !status.equals("Disabled", true), over, exp, max)
    }

    fun categories(reader: Reader): Map<String, String> {
        val out = LinkedHashMap<String, String>()
        rows(reader) { m -> val id = m["category_id"].orEmpty(); if (id.isNotEmpty()) out[id] = m["category_name"].orEmpty().trim().ifEmpty { "Other" } }
        return out
    }

    fun streams(reader: Reader, categories: Map<String, String>, onEntry: (LiveRaw) -> Unit) {
        var n = 0
        rows(reader) { m ->
            val id = m["stream_id"].orEmpty(); val name = m["name"].orEmpty().trim()
            if (id.isNotEmpty() && name.isNotEmpty() && !NuvioCLiveRules.isHeading(name)) {
                n++
                onEntry(LiveRaw(m["num"]?.toIntOrNull() ?: n, name, categories[m["category_id"].orEmpty()] ?: "Other", m["stream_icon"].orEmpty(), id, m["epg_channel_id"].orEmpty().trim()))
            }
        }
    }

    /** An array of flat objects, or (some panels) an object of them. */
    private fun rows(reader: Reader, onRow: (Map<String, String>) -> Unit) {
        val r = JsonReader(reader).apply { isLenient = true }
        val row = HashMap<String, String>()
        fun one() {
            if (r.peek() != JsonToken.BEGIN_OBJECT) { r.skipValue(); return }
            row.clear()
            each(r) { k -> val v = scalar(r); if (v.isNotEmpty()) row[k] = v }
            onRow(row)
        }
        when (r.peek()) {
            JsonToken.BEGIN_ARRAY -> { r.beginArray(); while (r.hasNext()) one(); r.endArray() }
            JsonToken.BEGIN_OBJECT -> { r.beginObject(); while (r.hasNext()) { r.nextName(); one() }; r.endObject() }
            else -> Unit
        }
    }

    private inline fun each(r: JsonReader, on: (String) -> Unit) { r.beginObject(); while (r.hasNext()) on(r.nextName()); r.endObject() }

    private fun scalar(r: JsonReader): String = when (r.peek()) {
        JsonToken.STRING, JsonToken.NUMBER -> r.nextString()
        JsonToken.BOOLEAN -> r.nextBoolean().toString()
        else -> { r.skipValue(); "" }
    }
}
