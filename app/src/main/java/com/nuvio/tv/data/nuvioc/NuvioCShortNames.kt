package com.nuvio.tv.data.nuvioc

// [fork] Nuvio C round 54 (switch TASTE_MONTHS_3): fixed three-letter month and day names. Android's CLDR data gives
// four letters for some ("Sept"), so Taste uses its own list.

import java.time.DayOfWeek
import java.time.Month

private val MONTHS3 = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")
private val DAYS3 = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")

internal fun Month.nuvioC3(): String =
    MONTHS3[ordinal]

internal fun DayOfWeek.nuvioC3(): String =
    DAYS3[ordinal]
