package com.nuvio.tv.data.nuvioc

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.ZoneOffset

/** [fork] Nuvio C round 114 INSIGHTS_COMPARE_114: what a year or a month is held against. */
class NuvioCRound114TasteTest {
    private val zone: ZoneId = ZoneOffset.UTC
    private fun start(d: LocalDate) = d.atStartOfDay(zone).toInstant().toEpochMilli()
    private fun year(y: Int) = start(LocalDate.of(y, 1, 1))..(start(LocalDate.of(y + 1, 1, 1)) - 1)
    private val now = LocalDate.of(2026, 12, 23).atTime(20, 0).atZone(zone).toInstant().toEpochMilli()

    @Test fun aPastYearIsHeldAgainstTheWholeYearBefore() =
        assertEquals(year(2024) to "2024", tastePreviousWindow(year(2025), zone, now))

    @Test fun thisYearIsHeldAgainstTheSameDays() {
        val to = LocalDate.of(2025, 12, 23).atTime(20, 0).atZone(zone).toInstant().toEpochMilli()
        assertEquals((start(LocalDate.of(2025, 1, 1))..to) to "2025", tastePreviousWindow(year(2026), zone, now))
    }

    @Test fun januaryIsHeldAgainstDecember() =
        assertEquals(tasteMonthWindow(YearMonth.of(2025, 12), zone) to "December", tastePreviousWindow(tasteMonthWindow(YearMonth.of(2026, 1), zone), zone, now))

    @Test fun aRunningMonthIsHeldAgainstTheSameDays() {
        val to = LocalDate.of(2026, 11, 23).atTime(20, 0).atZone(zone).toInstant().toEpochMilli()
        assertEquals((start(LocalDate.of(2026, 11, 1))..to) to "November", tastePreviousWindow(tasteMonthWindow(YearMonth.of(2026, 12), zone), zone, now))
    }
}
