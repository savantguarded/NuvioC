package com.nuvio.tv.data.nuvioc

// [fork] Nuvio C round 40: the small shared rules behind Insights (title keys, your score for a title, labels, months).
// Pure, so they are unit-tested and cost no requests.

import com.nuvio.tv.domain.model.WatchedItem
import java.time.Instant
import java.time.YearMonth
import java.time.ZoneId

/** A film collection's parts in release order (TMDB id, name), fetched once per collection. */
data class NuvioCTasteCollection(val id: Int, val name: String, val parts: List<Pair<Int, String>>)

internal fun tasteKeyOf(w: WatchedItem): String {
    val show = w.season != null || w.contentType.equals("series", true) || w.contentType.equals("tv", true)
    val raw = w.contentId.trim().let { if (it.startsWith("tmdb:")) it else it.substringBefore(':') }
    return (if (show) "tv:" else "movie:") + raw
}

private fun usable(w: WatchedItem) = w.contentId.startsWith("tt") || w.contentId.startsWith("tmdb:")

internal fun tasteScoreFor(k: String, titles: Map<String, NuvioCTasteTitle>, scores: Map<String, Int>): Int? {
    val t = titles[k]
    val prefix = if (k.startsWith("tv:")) "show:" else "movie:"
    val raw = k.substringAfter(':')
    return scores[prefix + raw] ?: t?.imdbId?.let { scores[prefix + it] } ?: t?.tmdbId?.let { scores[prefix + "tmdb" + it] }
}

internal fun tasteDecadeLabel(start: Int): String = if (start >= 2000) "${start}s" else "${start % 100}".padStart(2, '0') + "s"

/** The epoch-ms range of a calendar month in [zone]. */
internal fun tasteMonthWindow(month: YearMonth, zone: ZoneId): LongRange {
    val start = month.atDay(1).atStartOfDay(zone).toInstant().toEpochMilli()
    val end = month.plusMonths(1).atDay(1).atStartOfDay(zone).toInstant().toEpochMilli() - 1
    return start..end
}

/** Months that have any history, oldest first (for stepping with Left / Right). */
internal fun tasteHistoryMonths(history: List<WatchedItem>, zone: ZoneId): List<YearMonth> =
    history.filter(::usable).map { YearMonth.from(Instant.ofEpochMilli(it.watchedAt).atZone(zone)) }.toSortedSet().toList()

