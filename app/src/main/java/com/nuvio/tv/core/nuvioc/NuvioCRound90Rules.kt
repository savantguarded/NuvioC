package com.nuvio.tv.core.nuvioc

/**
 * [fork] round 90 pure rules (tests in NuvioCRound90RulesTest): Featured bottom line, profile weather, zone picker focus.
 */
object NuvioCRound90Rules {

    const val DOT = " \u00B7 "

    /** Year, seasons or length, then genres, joined by dots; blank parts are skipped with their dot. Null when nothing is left. */
    fun bottomLine(year: String?, length: String?, genres: List<String>): String? =
        (listOf(year, length) + genres).mapNotNull { it?.trim()?.takeIf(String::isNotEmpty) }
            .joinToString(DOT).takeIf { it.isNotEmpty() }

    /** The city part of a time zone id: "Africa/Lagos" -> "Lagos", "America/Argentina/Buenos_Aires" -> "Buenos Aires". */
    fun cityFromZone(zoneId: String?): String? =
        zoneId?.takeIf { '/' in it }?.substringAfterLast('/')?.replace('_', ' ')?.trim()?.takeIf { it.isNotEmpty() }

    /** The city the weather is for: the Weather city setting when set, else the Calendar / box time zone's city. */
    fun weatherCity(override: String?, zoneId: String?): String? =
        override?.trim()?.takeIf { it.isNotEmpty() } ?: cityFromZone(zoneId)

    enum class Sky { CLEAR, PARTLY, CLOUDY, FOG, DRIZZLE, RAIN, SNOW, STORM }

    /** Open-Meteo's WMO weather code to a sky. */
    fun sky(code: Int): Sky = when (code) {
        0 -> Sky.CLEAR
        1, 2 -> Sky.PARTLY
        3 -> Sky.CLOUDY
        45, 48 -> Sky.FOG
        in 51..57 -> Sky.DRIZZLE
        in 61..67, in 80..82 -> Sky.RAIN
        in 71..77, 85, 86 -> Sky.SNOW
        in 95..99 -> Sky.STORM
        else -> Sky.CLOUDY
    }

    /** "29°" from Celsius, in Fahrenheit when [fahrenheit]. */
    fun temperature(celsius: Double, fahrenheit: Boolean): String {
        val v = if (fahrenheit) celsius * 9.0 / 5.0 + 32.0 else celsius
        return "${Math.round(v)}\u00B0"
    }

    const val WEATHER_FRESH_MS = 30 * 60 * 1000L
    const val WEATHER_SHOW_MS = 6 * 60 * 60 * 1000L

    /** A saved reading is refreshed after 30 minutes and still shown while under 6 hours old (same city only). */
    fun weatherNeedsRefresh(savedAt: Long, now: Long): Boolean = now - savedAt !in 0 until WEATHER_FRESH_MS
    fun weatherShowable(savedAt: Long, now: Long): Boolean = now - savedAt in 0 until WEATHER_SHOW_MS

    /**
     * Which row the zone picker opens on. [selected] null = following the box: the suggestion row when there is one,
     * else the first place at the box's offset; a chosen zone keeps its own row.
     */
    fun zoneFocusIndex(ids: List<String?>, offsets: List<Int?>, selected: String?, suggestionIndex: Int?, boxOffset: Int): Int {
        if (selected != null) return ids.indexOf(selected).takeIf { it >= 0 } ?: 0
        if (suggestionIndex != null) return suggestionIndex
        return offsets.indexOfFirst { it == boxOffset }.takeIf { it >= 0 } ?: 0
    }
}
