package com.nuvio.tv.core.nuvioc

// [fork] Nuvio C round 70: pure rules shared by the round 70 items, kept here so NuvioCRound70Test can check them
// without Android. Each block names the plan item it belongs to (project doc claude/round70-build-plan.md).

import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale

object NuvioCRound70Rules {

    // ---- Items 1-9 REVIEWS_V70 / REVIEWS_STEADY / REVIEW_READER_V70 ----
    const val TRAKT = "trakt"
    const val IMDB = "imdb"
    const val TMDB = "tmdb"
    val SOURCE_ORDER = listOf(TRAKT, IMDB, TMDB)

    enum class RatingBand { GREEN, AMBER, ORANGE, RED }

    /** Rating chip colour: 8-10 green, 6-7 amber, 4-5 orange, 1-3 red (a score out of 10). */
    fun ratingBand(rating: Int): RatingBand = when {
        rating >= 8 -> RatingBand.GREEN
        rating >= 6 -> RatingBand.AMBER
        rating >= 4 -> RatingBand.ORANGE
        else -> RatingBand.RED
    }

    /**
     * Tabs shown, in the fixed order Trakt, IMDb, TMDB: one per source that answered with reviews, none at all when
     * only one source has any (no All tab, no counts).
     */
    fun reviewTabs(answered: Collection<String>): List<String> {
        val with = SOURCE_ORDER.filter { it in answered }
        return if (with.size >= 2) with else emptyList()
    }

    /**
     * One source's order under a sort. Most liked = by the likes number shown on the card (a stable sort, so equal
     * counts keep the source's own order); TMDB has no likes, so it is by date. Newest = by date, newest first.
     */
    fun <T> sortReviews(source: String, items: List<T>, newest: Boolean, likes: (T) -> Int, date: (T) -> String?): List<T> =
        if (newest || source == TMDB) items.sortedByDescending { reviewEpochDay(date(it)) ?: Long.MIN_VALUE }
        else items.sortedByDescending { likes(it) }

    /** IMDb's GraphQL sort for a sort choice: Newest pages by submission date so paging stays in order. */
    fun imdbSort(newest: Boolean): String =
        if (newest) "{by: SUBMISSION_DATE, order: DESC}" else "{by: TOTAL_VOTES, order: DESC}"

    /**
     * A review's date from any source: epoch seconds / millis, an ISO instant (with or without milliseconds), an
     * offset date-time, a local date-time ("T" or a space), or a date only (IMDb's "2025-03-12"). Null when unreadable.
     */
    fun parseReviewDate(raw: String?, zone: ZoneId = ZoneOffset.UTC): LocalDate? {
        val s = raw?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        if (s.all { it.isDigit() }) {
            val n = s.toLongOrNull() ?: return null
            val millis = if (n < 100_000_000_000L) n * 1000L else n
            return Instant.ofEpochMilli(millis).atZone(zone).toLocalDate()
        }
        runCatching { return Instant.parse(s).atZone(zone).toLocalDate() }
        runCatching { return OffsetDateTime.parse(s).atZoneSameInstant(zone).toLocalDate() }
        runCatching { return LocalDateTime.parse(s).toLocalDate() }
        runCatching { return LocalDateTime.parse(s.replace(' ', 'T')).toLocalDate() }
        runCatching { return LocalDate.parse(s.take(10)) }
        return null
    }

    /** The date as an epoch day, for sorting (null = unknown, sorts last). */
    fun reviewEpochDay(raw: String?): Long? = parseReviewDate(raw)?.toEpochDay()

    /** "12 Mar 2025" for cards and the reader. */
    fun formatReviewDate(raw: String?, locale: Locale = Locale.getDefault()): String? =
        parseReviewDate(raw)?.let { DateTimeFormatter.ofPattern("d MMM yyyy", locale).format(it) }

    /** "214 likes" / "1 like". */
    fun likesLabel(likes: Int): String = "%,d %s".format(likes, if (likes == 1) "like" else "likes")

    // ---- Items 11-16 OSD_PANELS_V70 ----
    /** The focused row's grow (official's). */
    const val PANEL_FOCUS_GROW = 1.03f

    /** A card's inner padding (dp): at least 10 dp plus the extra width a row gains on each side at [PANEL_FOCUS_GROW]. */
    fun panelPadding(cardWidth: Float): Float = kotlin.math.ceil(10f + cardWidth * (PANEL_FOCUS_GROW - 1f) / 2f)

    /** The focused row still fits inside the card's padding (true for every width the panels use). */
    fun growFits(cardWidth: Float, padding: Float = panelPadding(cardWidth)): Boolean =
        (cardWidth - padding * 2f) * (PANEL_FOCUS_GROW - 1f) / 2f < padding - 0.001f

    /** Width (dp) from the content, kept between [min] and [max]. */
    fun panelWidth(content: Float, min: Float, max: Float): Float = content.coerceIn(min, max)

    /** Height cap (dp) of a panel list: [rows] rows (3 full and half a fourth), the gaps between them, the list padding. */
    fun listCap(row: Float, gap: Float, pad: Float, rows: Float = 3.5f): Float =
        row * rows + gap * kotlin.math.floor(rows) + pad * 2f

    /** Rows shown at once for a list of [count] rows: all of them when short, else three and a half. */
    fun visibleRows(count: Int): Float = if (count <= 3) count.toFloat() else 3.5f

    /**
     * Scroll needed to bring a row ([offset] from the list's top edge, [size] tall) into view with [margin] (one row)
     * above and below it, inside a list [container] tall. 0 when it already is; a big row aligns to the top.
     */
    fun scrollDistance(offset: Float, size: Float, container: Float, margin: Float): Float {
        val m = margin.coerceAtMost(((container - size) / 2f).coerceAtLeast(0f))
        val top = offset - m
        val bottom = offset + size + m - container
        return when {
            top < 0f -> top
            bottom > 0f -> bottom
            else -> 0f
        }
    }

    // ---- Item 17: Fit (Top) / Fill (Top) removed ----
    /** A saved aspect mode name, with the removed Top modes mapped to their plain modes (Fit, Fill = Slight zoom). */
    fun aspectFallback(saved: String): String = when (saved) {
        "FIT_TOP" -> "ORIGINAL"
        "FILL_TOP" -> "SLIGHT_ZOOM"
        else -> saved
    }

    // ---- Item 18 OSD_MESSAGE_SPOT ----
    /** Add a note to the spot's queue: a newer note of the same kind (night / sync) replaces the waiting one. */
    fun <T> enqueueMessage(queue: List<T>, m: T, isNight: (T) -> Boolean): List<T> =
        queue.filter { isNight(it) != isNight(m) } + m

    /** The note to show next: night mode first, then the sync note; null when empty. */
    fun <T> nextMessage(queue: List<T>, isNight: (T) -> Boolean): T? = queue.firstOrNull(isNight) ?: queue.firstOrNull()

    // ---- Item 19 SYNC_AUDIO_V70 ----
    enum class SyncPress { SAY_ALREADY, SYNC }
    const val ALREADY_NOTE_MS = 2_500L

    /** "Sync subtitles to audio" pressed: an already synced subtitle first gets the note; a press while it shows syncs. */
    fun syncPressAction(synced: Boolean, nowMs: Long, noteUntilMs: Long): SyncPress =
        if (synced && nowMs >= noteUntilMs) SyncPress.SAY_ALREADY else SyncPress.SYNC

    // ---- Item 20 SYNC_REMEMBER ----
    /**
     * Where a sync result is remembered: profile, title / episode, subtitle and the file (name + size). Null when the
     * file can't be told apart (no name and no size) or there is no title.
     */
    fun syncMemoryKey(profile: Int, contentId: String?, videoId: String?, subtitleUrl: String, fileName: String?, fileSize: Long?): String? {
        val title = contentId?.takeIf { it.isNotBlank() } ?: return null
        val name = fileName?.trim()?.takeIf { it.isNotEmpty() }
        val size = fileSize?.takeIf { it > 0 }
        if (name == null && size == null) return null
        return listOf(profile.toString(), title, videoId.orEmpty(), subtitleUrl, name.orEmpty(), size?.toString().orEmpty()).joinToString("\u001F")
    }

    /** A file name for a key (hex of a 64-bit hash, two different hashes so clashes are practically impossible). */
    fun syncMemoryFileName(key: String): String {
        var h1 = -0x340d631b7bdddcdbL
        var h2 = 0x100000001b3L
        key.forEach { ch -> h1 = (h1 xor ch.code.toLong()) * 0x100000001b3L; h2 = h2 * 31 + ch.code }
        return java.lang.Long.toHexString(h1) + java.lang.Long.toHexString(h2) + ".sync"
    }

    data class SyncTiming(val key: String, val starts: LongArray, val durations: LongArray)

    /** Saved form: the key on line 1, then "start,duration" in microseconds per cue. */
    fun encodeSyncTiming(key: String, starts: LongArray, durations: LongArray): String = buildString {
        append(key.replace('\n', ' ')).append('\n')
        for (i in starts.indices) append(starts[i]).append(',').append(durations.getOrElse(i) { 0L }).append('\n')
    }

    fun decodeSyncTiming(body: String): SyncTiming? {
        val lines = body.split('\n')
        val key = lines.firstOrNull()?.takeIf { it.isNotBlank() } ?: return null
        val pairs = lines.drop(1).filter { it.isNotBlank() }.map { l ->
            val p = l.split(',')
            if (p.size != 2) return null
            (p[0].toLongOrNull() ?: return null) to (p[1].toLongOrNull() ?: return null)
        }
        return SyncTiming(key, LongArray(pairs.size) { pairs[it].first }, LongArray(pairs.size) { pairs[it].second })
    }

    // ---- Item 26 SIDEBAR_FADE_V70 ----
    /** Darker fade: 97% at the edge, 93% at 20%, 72% at 32%, 32% at 43%, clear by 52%. */
    val FADE_STOPS_70: List<Pair<Float, Float>> = listOf(0f to 0.97f, 0.20f to 0.93f, 0.32f to 0.72f, 0.43f to 0.32f, 0.52f to 0f)

    /**
     * Top (px) of a Fade sidebar slot: the profile row is taller ([profilePx]) and a hairline block ([hairPx]) sits
     * above the pages when there's a profile, and inside the gap above Settings.
     */
    fun fadeSlotY70(slot: Int, hasProfile: Boolean, settingsSlot: Int, rowPx: Float, profilePx: Float, hairPx: Float, gapPx: Float): Float {
        if (hasProfile && slot == 0) return 0f
        val firstPage = if (hasProfile) profilePx + hairPx else 0f
        val pageIndex = slot - (if (hasProfile) 1 else 0)
        return firstPage + pageIndex * rowPx + if (settingsSlot >= 0 && slot >= settingsSlot) gapPx else 0f
    }

    /** The highlight snaps (no travel) on the first placement after opening and while a key is held. */
    fun fadeSnap(firstPlacement: Boolean, repeating: Boolean): Boolean = firstPlacement || repeating

    // ---- Item 28 WHERE_TO_WATCH ----
    data class WatchProvider(val id: Int, val name: String, val logoPath: String?, val priority: Int, val rentBuy: Boolean)

    /**
     * Services in order: streaming ones first (TMDB's display priority), then the rent / buy ones not already in the
     * streaming list, tagged [WatchProvider.rentBuy]. Each service once.
     */
    fun orderWatchProviders(streaming: List<WatchProvider>, rentBuy: List<WatchProvider>): List<WatchProvider> {
        val s = streaming.sortedBy { it.priority }.distinctBy { it.id }
        val ids = s.map { it.id }.toSet()
        val r = rentBuy.filter { it.id !in ids }.sortedBy { it.priority }.distinctBy { it.id }.map { it.copy(rentBuy = true) }
        return s + r
    }

    // ---- Item 29 COMPANY_CARDS_V70 ----
    /** Relative luminance (0-1) of an sRGB colour given as 0-255 channels. */
    fun luminance(r: Int, g: Int, b: Int): Double {
        fun lin(c: Int): Double { val v = c / 255.0; return if (v <= 0.04045) v / 12.92 else Math.pow((v + 0.055) / 1.055, 2.4) }
        return 0.2126 * lin(r) + 0.7152 * lin(g) + 0.0722 * lin(b)
    }

    /**
     * A logo is "mostly white" (it would vanish on the white card) when most of its visible pixels are very light:
     * [pixels] = ARGB ints. Transparent pixels don't count; fewer than 1% visible = not white.
     */
    fun mostlyWhite(pixels: IntArray, lightAt: Double = 0.80, share: Double = 0.75): Boolean {
        var seen = 0; var light = 0
        for (px in pixels) {
            val a = (px ushr 24) and 0xFF
            if (a < 64) continue
            seen++
            if (luminance((px shr 16) and 0xFF, (px shr 8) and 0xFF, px and 0xFF) >= lightAt) light++
        }
        if (seen < pixels.size / 100 || seen == 0) return false
        return light.toDouble() / seen >= share
    }

    // ---- Item 39 ROULETTE_NO_SHORTS ----
    const val SHORT_MAX_MINUTES = 40

    /** Minutes in a runtime text ("95 min", "1h 35m", "95"); null when there's none. */
    fun runtimeMinutes(text: String?): Int? {
        val t = text?.trim()?.lowercase() ?: return null
        Regex("(\\d+)\\s*h(?:ours?|r)?\\s*(\\d+)?").find(t)?.let { m ->
            return m.groupValues[1].toInt() * 60 + (m.groupValues[2].toIntOrNull() ?: 0)
        }
        return Regex("(\\d+)").find(t)?.groupValues?.get(1)?.toIntOrNull()
    }

    /** A short: a film under 40 minutes, or one tagged Short. Shows are never shorts. */
    fun isShort(isShow: Boolean, minutes: Int?, genres: List<String>): Boolean =
        !isShow && ((minutes != null && minutes in 1 until SHORT_MAX_MINUTES) || genres.any { it.equals("short", true) || it.equals("short film", true) })

    // ---- Item 41 CALENDAR_MONTH_POSTERS ----
    /** One poster of a day's stack: its box in the cell (dp, from the cell's top-left). */
    data class PosterBox(val x: Float, val y: Float, val w: Float, val h: Float)
    data class PosterStack(val posters: List<PosterBox>, val more: Int, val moreAt: PosterBox?)

    const val STACK_POSTER_W = 26f
    const val STACK_POSTER_H = 39f
    private const val STACK_MIN_H = 18f
    private const val STACK_STEP = 0.55f // each further poster sits this share of a width to the left
    private const val STACK_RISE = 3f   // ...and this much higher

    /**
     * Up to three posters fanned from the bottom right of a [cellW] x [cellH] cell, never touching the date (a
     * [date] x [date] square at the top left): full size below the date when there's room, smaller (same shape) when
     * the cell is short, then two, then one; "+N" for the rest. Empty when nothing fits.
     */
    fun posterStack(cellW: Float, cellH: Float, count: Int, date: Float = 26f, margin: Float = 3f): PosterStack {
        if (count <= 0) return PosterStack(emptyList(), 0, null)
        val below = cellH - date - margin * 2 - STACK_RISE * 2 // height under the date row
        var h = minOf(STACK_POSTER_H, below)
        var maxShown = 3
        if (h < 30f) maxShown = 2
        if (h < 24f) maxShown = 1
        var top = date + margin + STACK_RISE * 2
        if (h < STACK_MIN_H) {
            // too short under the date: one poster beside it, to its right
            h = minOf(STACK_POSTER_H, cellH - margin * 2)
            if (h < STACK_MIN_H || cellW - date - margin * 2 < h * 2f / 3f) return PosterStack(emptyList(), count, null)
            val w = h * 2f / 3f
            val box = PosterBox(cellW - margin - w, cellH - margin - h, w, h)
            return PosterStack(listOf(box), count - 1, if (count > 1) box else null)
        }
        var w = h * 2f / 3f
        var shown = minOf(maxShown, count)
        while (shown > 1 && w + (shown - 1) * w * STACK_STEP > cellW - margin * 2) shown--
        if (w > cellW - margin * 2) { w = cellW - margin * 2; h = w * 1.5f }
        val boxes = (0 until shown).map { i ->
            val x = cellW - margin - w - i * w * STACK_STEP
            val y = cellH - margin - h - i * STACK_RISE
            PosterBox(x, maxOf(y, top), w, h)
        }.reversed() // back to front
        val more = count - shown
        return PosterStack(boxes, more, if (more > 0) boxes.last() else null)
    }

    /** True when [b] stays clear of the date square (used by the tests). */
    fun clearOfDate(b: PosterBox, date: Float = 26f): Boolean = b.x >= date || b.y >= date

    // ---- Item 43 CALENDAR_NO_RERELEASES ----
    /** The earliest date (yyyy-MM-dd) among a film's TMDB release dates, any country, any type: its real first release. */
    fun firstRelease(dates: List<String?>): String? = dates.mapNotNull { d ->
        d?.take(10)?.takeIf { runCatching { LocalDate.parse(it) }.isSuccess }
    }.minOrNull()

    /** A film date is a re-release when it's more than a year after the real first release (TMDB's, or the earliest known). */
    fun isReRelease(date: LocalDate, firstKnown: LocalDate?, tmdbFirst: LocalDate?): Boolean {
        val first = listOfNotNull(firstKnown, tmdbFirst).minOrNull() ?: return false
        return date.isAfter(first.plusDays(365))
    }
}
