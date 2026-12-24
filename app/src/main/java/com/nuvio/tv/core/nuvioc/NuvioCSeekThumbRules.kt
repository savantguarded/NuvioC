package com.nuvio.tv.core.nuvioc

import java.util.Locale
import kotlin.math.abs

/** [fork] round 115 SEEK_THUMBS_115: the decisions behind the seek pictures. Pure, for tests. */
internal object NuvioCSeekThumbRules {
    /**
     * Only a plain file on the web. Torrents and Usenet play from an address on this TV and would have to fetch far-off
     * pieces, live has no seek bar, and playlists (HLS, DASH) have no index to read.
     */
    fun canUse(url: String?, live: Boolean, torrent: Boolean): Boolean {
        if (url == null || live || torrent) return false
        val lower = url.lowercase(Locale.ROOT)
        if (!lower.startsWith("http://") && !lower.startsWith("https://")) return false
        val authority = lower.substringAfter("://").takeWhile { it != '/' && it != '?' && it != '#' }.substringAfterLast('@')
        val host = if (authority.startsWith("[")) authority.substringBefore(']').drop(1) else authority.substringBefore(':')
        if (host.isEmpty() || host == "localhost" || host == "::1" || host == "0.0.0.0" || host.startsWith("127.")) return false
        val path = lower.substringBefore('#').substringBefore('?')
        return PLAYLISTS.none { path.endsWith(it) }
    }

    private val PLAYLISTS = listOf(".m3u8", ".m3u", ".mpd", ".ism", ".ism/manifest")

    /** The picture nearest to [ms], the earlier one on a tie: the same one ExoPlayer's CLOSEST_SYNC lands on. -1 = none. */
    fun closest(times: LongArray, ms: Long): Int {
        if (times.isEmpty()) return -1
        val found = times.binarySearch(ms)
        if (found >= 0) return found
        val after = -found - 1
        if (after == 0) return 0
        if (after == times.size) return times.size - 1
        return if (abs(times[after] - ms) < abs(ms - times[after - 1])) after else after - 1
    }

    /**
     * Whether to stop for this file. At once when the server turns the extra connection away (or ignores ranges) or the
     * file can't be read at all; a single broken picture or a slow link gets [MAX_FAILURES] in a row.
     */
    fun givesUp(message: String, opened: Boolean, failures: Int): Boolean {
        if (failures >= MAX_FAILURES) return true
        val status = ANSWERED.find(message)?.groupValues?.get(1)?.toInt()
        if (status != null) return status < 500
        return !opened && message.startsWith("file:")
    }

    /** Round 117: at most two downloads at once, and nothing twice. */
    fun fetchNow(index: Int, fetching: Set<Int>, fetched: List<Int>, making: Int?): Boolean =
        index !in fetching && index !in fetched && index != making && fetching.size < 2

    /** "Loaded in 0.6 s, made in 1.9 s". */
    fun timing(fetchMs: Long, makeMs: Long): String = String.format(Locale.US, "Loaded in %.1f s, made in %.1f s", fetchMs / 1000f, makeMs / 1000f)

    private val ANSWERED = Regex("answered (\\d{3})")
    const val MAX_FAILURES = 3

    /** "+9:08", "-0:40", "+1:13:18". */
    fun jump(fromMs: Long, toMs: Long): String {
        val s = abs(toMs / 1000 - fromMs / 1000)
        val sign = if (toMs / 1000 < fromMs / 1000) "-" else "+"
        return sign + if (s >= 3600) String.format(Locale.US, "%d:%02d:%02d", s / 3600, s / 60 % 60, s % 60)
        else String.format(Locale.US, "%d:%02d", s / 60, s % 60)
    }

    /** Left edge of something [width] wide centred on [center], kept between [from] and [to]. */
    fun place(center: Float, width: Float, from: Float, to: Float): Float =
        (center - width / 2f).coerceAtMost(to - width).coerceAtLeast(from)
}
