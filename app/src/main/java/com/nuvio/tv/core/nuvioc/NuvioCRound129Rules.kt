package com.nuvio.tv.core.nuvioc

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

// [fork] Nuvio C round 129: plain rules (unit-tested).
object NuvioCRound129Rules {
    /** CONCIERGE_FIVE_129: what may fill a gap in the five, best first: not [taken], and [fits]. */
    fun spare(ranked: List<String>, taken: Set<String>, fits: (String) -> Boolean): Sequence<String> =
        ranked.asSequence().distinct().filter { it !in taken && fits(it) }

    /** LIVE_GUIDE_DAY_129: a place in the Guide to jump to. */
    data class Jump(val name: String, val at: Long)

    /** Now, this evening, then morning and evening of the two days after; the guide on the TV reaches three days. */
    fun jumps(now: Long, zone: ZoneId): List<Jump> {
        val today = Instant.ofEpochMilli(now).atZone(zone).toLocalDate()
        fun at(d: LocalDate, hour: Int) = d.atTime(hour, 0).atZone(zone).toInstant().toEpochMilli()
        return buildList {
            add(Jump("Now", now))
            at(today, 20).takeIf { it > now + 30 * 60_000L }?.let { add(Jump("This evening", it)) }
            for (i in 1L..2L) {
                val d = today.plusDays(i)
                val name = if (i == 1L) "Tomorrow" else d.format(DateTimeFormatter.ofPattern("EEEE", Locale.ENGLISH))
                add(Jump("$name morning", at(d, 8))); add(Jump("$name evening", at(d, 20)))
            }
        }
    }

    /** How far ahead listings are read so that [from] and the day after it are there; a day and a half at least. */
    fun reach(now: Long, from: Long): Long = maxOf(now + 36 * HOUR, from + 24 * HOUR)

    /** LIVE_ENDING_129: what to say about a subscription, or null: it ends within a week and nothing was said on [today]. */
    fun ending(name: String, expires: Long, now: Long, zone: ZoneId, said: String): String? {
        if (expires <= now) return null
        val today = Instant.ofEpochMilli(now).atZone(zone).toLocalDate()
        val days = java.time.temporal.ChronoUnit.DAYS.between(today, Instant.ofEpochMilli(expires).atZone(zone).toLocalDate())
        if (days > 7 || said == today.toString()) return null
        return "Your subscription with $name ends " + when (days) { 0L -> "today"; 1L -> "tomorrow"; else -> "in $days days" }
    }

    /** LIVE_BELL_OPEN_129: OK belongs to the reminder only once it has stood there a moment, so a press meant for the page isn't taken. */
    fun mine(shownFor: Long): Boolean = shownFor in 1_200L..60_000L

    /** LIVE_INFO_129: "8.2 Mb/s" from the bytes of the last [ms]. */
    fun speed(bytes: Long, ms: Long): String = if (ms <= 0) "\u2014" else String.format(Locale.US, "%.1f Mb/s", bytes * 8.0 / ms / 1000.0)

    private const val HOUR = 3_600_000L
}
