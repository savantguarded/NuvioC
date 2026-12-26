package com.nuvio.tv.core.nuvioc.live

// [fork] Nuvio C round 111 LIVE_TV_111: pure rules, all unit-tested. Names and qualities, version order, moving in time in the Guide.

import java.text.Normalizer

object NuvioCLiveRules {
    private val SMALL = mapOf('ᴴ' to 'H', 'ᴰ' to 'D', 'ᶠ' to 'F', 'ᵁ' to 'U', '⁴' to '4', 'ᴷ' to 'K', 'ˢ' to 'S', '⁸' to '8', '⁶' to '6', '⁵' to '5', '⁰' to '0', 'ᵖ' to 'p', 'ⱽ' to 'V', 'ᴵ' to 'I', 'ᴾ' to 'P', 'ᴿ' to 'R', 'ᴬ' to 'A', 'ᵂ' to 'W')
    private val PREFIX = Regex("""^\s*(?:[|\[(]\s*([A-Z]{2,4})\s*[|\])]|([A-Z]{2,4})\s*[:|]|([A-Z]{2,3})\s+-)\s*""")
    private val QUALITY = Regex("""(?i)(?<![\p{L}\p{N}])(8K|4K|UHD|2160p?|FHD|FULL ?HD|1080[pi]?|HD|720p?|SD|576[pi]?|480p?)(?![\p{L}\p{N}])""")
    private val NOISE = Regex("""(?i)(?<![\p{L}\p{N}])(HEVC|H\.?26[45]|RAW|VIP|50 ?FPS|60 ?FPS|HDR|DOLBY|BACKUP|BKP|MULTI(?=\s*[)\]])|LOW ?BIT)(?![\p{L}\p{N}])""")
    private val EMPTY_BRACKETS = Regex("""[\[(|]\s*[\])|]""")
    private val SPACES = Regex("""\s+""")
    private val MARKS = Regex("""\p{M}+""")

    data class Name(val base: String, val quality: Int, val label: String, val key: String)

    fun plain(raw: String): String = buildString(raw.length) { for (c in raw) append(SMALL[c] ?: c) }

    fun quality(token: String): Int = token.uppercase().replace(" ", "").let {
        when {
            it.startsWith("8K") || it.startsWith("4K") || it == "UHD" || it.startsWith("2160") -> 4
            it == "FHD" || it == "FULLHD" || it.startsWith("1080") -> 3
            it == "HD" || it.startsWith("720") -> 2
            else -> 1
        }
    }

    fun label(q: Int): String = when (q) { 4 -> "4K"; 3 -> "FHD"; 2 -> "HD"; 1 -> "SD"; else -> "" }

    /** "UK: Sky Sports Main Event ᶠᴴᴰ" = Sky Sports Main Event, 3. The country stays in the key, so two countries never merge. */
    fun name(raw: String): Name {
        val text = plain(raw).trim()
        val prefix = PREFIX.find(text)
        val country = prefix?.groupValues?.drop(1)?.firstOrNull { it.isNotEmpty() }.orEmpty()
        val body = if (prefix != null && prefix.range.last + 1 < text.length) text.substring(prefix.range.last + 1) else text
        val found = QUALITY.findAll(body).map { quality(it.value) }.maxOrNull() ?: 0
        val stripped = NOISE.replace(QUALITY.replace(body, " "), " ").replace(EMPTY_BRACKETS, " ").replace(SPACES, " ").trim(' ', '-', '|', ':', '.', '_', '*')
        val base = stripped.ifBlank { text }
        return Name(base, found, label(found), (if (country.isEmpty()) "" else country.lowercase() + ":") + norm(base).ifEmpty { base.lowercase().replace('|', ' ') })
    }

    /** Lower case, no accents, letters and digits only, "&" and "+" kept as words. */
    fun norm(raw: String): String = (if (com.nuvio.tv.NuvioCFeatures.SPORTS_FAST_125) plainNorm(raw) else null) ?: slowNorm(raw)

    /** Round 125: the same for text without accents, in one pass; a guide has tens of thousands of titles. Null when it has any. */
    internal fun plainNorm(raw: String): String? {
        val out = StringBuilder(raw.length + 8)
        var gap = false
        fun word(w: String) { if (out.isNotEmpty()) out.append(' '); out.append(w); gap = true }
        for (c in raw) {
            if (c.code >= 128) return null
            when {
                c == '&' -> word("and")
                c == '+' -> word("plus")
                c in 'a'..'z' || c in '0'..'9' -> { if (gap && out.isNotEmpty()) out.append(' '); gap = false; out.append(c) }
                c in 'A'..'Z' -> { if (gap && out.isNotEmpty()) out.append(' '); gap = false; out.append(c + 32) }
                else -> gap = true
            }
        }
        return out.toString()
    }

    internal fun slowNorm(raw: String): String = MARKS.replace(Normalizer.normalize(raw.replace("&", " and ").replace("+", " plus "), Normalizer.Form.NFD), "")
        .lowercase().map { if (it.isLetterOrDigit()) it else ' ' }.joinToString("").replace(SPACES, " ").trim()

    /** Heading rows some providers put between channels: "##### SPORTS #####", "-----". */
    fun isHeading(raw: String): Boolean {
        val t = raw.trim()
        if (t.none { it.isLetterOrDigit() }) return true
        return Regex("""^([#=*_\-~•●▬★]{2,}).*\1$|^[#=*▬]{3,}""").containsMatchIn(t)
    }

    /** Films and episodes that come along in an "m3u_plus" link. */
    fun isOnDemand(url: String): Boolean {
        val u = url.substringBefore('?').lowercase()
        return "/movie/" in u || "/series/" in u || listOf(".mp4", ".mkv", ".avi", ".mov", ".m4v").any { u.endsWith(it) }
    }

    enum class Prefer { BEST, UP_TO_1080, SMALLEST }

    /** The order versions are tried in; no quality in the name counts as HD. */
    fun order(versions: List<LiveVersion>, prefer: Prefer): List<LiveVersion> {
        fun q(v: LiveVersion) = if (v.quality == 0) 2 else v.quality
        return when (prefer) {
            Prefer.BEST -> versions.sortedByDescending(::q)
            Prefer.UP_TO_1080 -> versions.sortedByDescending { if (q(it) <= 3) q(it) + 10 else 0 }
            Prefer.SMALLEST -> versions.sortedBy(::q)
        }
    }

    /** Rows of one group, joined into channels in the provider's order. Version names that repeat get a number. */
    fun merge(pid: String, group: String, rows: List<Row>): List<LiveChannel> {
        val out = LinkedHashMap<String, MutableList<Row>>()
        rows.forEach { out.getOrPut(it.key) { ArrayList(1) }.add(it) }
        return out.map { (key, list) ->
            val seen = HashMap<String, Int>()
            val versions = list.sortedByDescending { it.quality }.map { r ->
                val l = label(r.quality).ifEmpty { if (list.size > 1) "Standard" else "" }
                val n = (seen[l] ?: 0) + 1; seen[l] = n
                LiveVersion(if (n > 1) "$l $n" else l, r.quality, r.link, r.headers, r.gid)
            }
            LiveChannel("$pid|$key", pid, list.first().num, list.first().name, group, list.firstOrNull { it.logo.isNotEmpty() }?.logo.orEmpty(), versions)
        }
    }

    data class Row(val key: String, val num: Int, val name: String, val quality: Int, val logo: String, val link: String, val headers: String, val gid: String)

    // ---- the Guide ----
    const val HALF_HOUR = 1_800_000L

    fun at(list: List<LiveProgram>, t: Long): LiveProgram? = list.firstOrNull { it.start <= t && it.end > t }

    /** The time the highlight stands on after Left / Right, or null at a hard stop. Gaps in the guide are stepped over. */
    fun step(list: List<LiveProgram>, t: Long, right: Boolean, now: Long, floor: Long): Long? {
        val here = at(list, t)
        if (right) return list.firstOrNull { it.start >= (here?.end ?: (t + 1)) }?.start
        val before = list.lastOrNull { it.end > floor && it.start < (here?.start ?: t) } ?: return null
        return if (before.start <= now && before.end > now) now else maxOf(floor, before.start)
    }

    /** First half hour shown: the last one before now. */
    fun floor(now: Long): Long = now - now % HALF_HOUR

    /** Moves the window by whole hours so that [t] is in it with room to its right. */
    fun window(start: Long, t: Long, floor: Long, span: Long): Long {
        var w = start
        while (t >= w + span - HALF_HOUR) w += 2 * HALF_HOUR
        while (t < w) w -= 2 * HALF_HOUR
        return maxOf(floor, w)
    }

    /** What an answer from the provider means. */
    fun fail(http: Int): LiveFail = when (http) {
        401, 407 -> LiveFail.LOGIN
        402 -> LiveFail.EXPIRED
        403 -> LiveFail.REFUSED
        429, 456, 458, 509 -> LiveFail.LIMIT
        404, 410 -> LiveFail.GONE
        else -> LiveFail.SERVER // it did answer
    }

    /** Round 116: after several tries, the one that tells most; tries on the side count only when there is nothing else. */
    fun telling(tries: List<LiveTry>): LiveTry? = tries.filter { !it.side }.ifEmpty { tries }.minByOrNull { it.fail.ordinal }

    /** The small line under an error: "Home IPTV \u00B7 error 503 \u00B7 tried 4 times". */
    fun small(provider: String, code: String, tried: Int): String =
        listOf(provider, code, if (tried > 1) "tried $tried times" else "").filter { it.isNotEmpty() }.joinToString(" \u00B7 ")

    /** Round 116: the channels of the chosen playlist; a key starts with its provider's id. */
    fun ofPlaylist(keys: List<String>, pid: String?): List<String> = if (pid == null) keys else keys.filter { it.startsWith("$pid|") }

    /** "example.com:8080/" = "http://example.com:8080"; also takes a whole get.php link and keeps its server. */
    fun server(raw: String): String {
        val t = raw.trim().ifEmpty { return "" }
        val full = if (t.startsWith("http://", true) || t.startsWith("https://", true)) t else "http://$t"
        return full.substringBefore("/player_api.php").substringBefore("/get.php").substringBefore("/xmltv.php").substringBefore("/c/").trimEnd('/')
    }

    /** A get.php link holds an Xtream login: server, user, password. Null for any other link. */
    fun loginIn(link: String): Triple<String, String, String>? {
        if ("/get.php" !in link) return null
        val q = link.substringAfter('?', "").split('&').associate { it.substringBefore('=') to java.net.URLDecoder.decode(it.substringAfter('=', ""), "UTF-8") }
        val u = q["username"].orEmpty(); val p = q["password"].orEmpty()
        return if (u.isEmpty() || p.isEmpty()) null else Triple(server(link), u, p)
    }

    fun enc(s: String): String = java.net.URLEncoder.encode(s, "UTF-8").replace("+", "%20")

    /** The same stream on the provider's other address. */
    fun onHost(url: String, main: String, backup: String): String? {
        val m = Regex("""^https?://[^/?]+""", RegexOption.IGNORE_CASE).find(main.trim())?.value.orEmpty(); val b = server(backup)
        return if (b.isEmpty() || m.isEmpty() || !url.startsWith(m)) null else b + url.removePrefix(m)
    }

    // ---- keeping a channel on ----

    data class Try(val version: Int, val backup: Boolean = false, val hls: Boolean = false, val waitMs: Long = 0)

    /** What to try, in order, when a channel does not start or drops: again, the next version, the other address, HLS, then once more. */
    fun tries(first: Int, versions: Int, hasBackup: Boolean, canHls: Boolean): List<Try> = buildList {
        add(Try(first)); add(Try(first, waitMs = 1_000))
        for (i in 1 until versions) add(Try((first + i) % versions))
        if (hasBackup) add(Try(first, backup = true))
        if (canHls) add(Try(first, hls = true))
        add(Try(first, waitMs = 4_000))
    }

    /** Frames per second from the times of the frames shown, or null when they are too uneven to tell. */
    fun frameRate(timesUs: List<Long>): Float? {
        if (timesUs.size < 24) return null
        val steps = timesUs.sorted().zipWithNext { a, b -> b - a }.filter { it > 0 }
        if (steps.size < 20) return null
        val mid = steps.sorted()[steps.size / 2]
        val even = steps.filter { it in mid * 8 / 10..mid * 12 / 10 }
        if (even.size < steps.size * 8 / 10) return null
        val fps = 1_000_000f / even.average().toFloat()
        return listOf(23.976f, 24f, 25f, 29.97f, 30f, 50f, 59.94f, 60f).minByOrNull { kotlin.math.abs(it - fps) }?.takeIf { kotlin.math.abs(it - fps) < it * 0.02f }
    }
}
