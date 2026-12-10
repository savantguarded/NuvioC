package com.nuvio.tv.core.calendar

// [fork] round 78: Extended calendar switch and Coming Soon filters. Pure rules, unit tested in NuvioCRound78Test.

/** How strict Coming Soon is. Keys are stored in the profile's Calendar settings (synced). */
enum class NuvioCSoonPicky(val key: String) {
    BIG("big"),
    NOTABLE("notable"),
    EVERYTHING("everything");

    companion object {
        fun of(key: String?): NuvioCSoonPicky = entries.firstOrNull { it.key == key } ?: NOTABLE
    }
}

/** Which kinds of titles Coming Soon lists. */
enum class NuvioCSoonShow(val key: String) {
    BOTH("both"),
    FILMS("films"),
    SHOWS("shows");

    companion object {
        fun of(key: String?): NuvioCSoonShow = entries.firstOrNull { it.key == key } ?: BOTH
    }
}

/** A genre that can be left out, with TMDB's film and show genre ids (null where TMDB has no such show genre). */
enum class NuvioCSoonGenre(val key: String, val movieId: Int?, val tvId: Int?) {
    TV_MOVIE("tv_movie", 10770, null),
    HORROR("horror", 27, null),
    ANIMATION("animation", 16, 16),
    DOCUMENTARY("documentary", 99, 99),
    FAMILY("family", 10751, 10751),
    ROMANCE("romance", 10749, null),
    MUSIC("music", 10402, null);

    companion object {
        fun of(key: String): NuvioCSoonGenre? = entries.firstOrNull { it.key == key }
    }
}

data class NuvioCSoonFilter(
    val picky: NuvioCSoonPicky = NuvioCSoonPicky.NOTABLE,
    val leaveOut: Set<NuvioCSoonGenre> = DEFAULT_LEAVE_OUT,
    val show: NuvioCSoonShow = NuvioCSoonShow.BOTH
) {
    companion object {
        /** A fresh profile leaves out TV movies, where most made-for-TV filler sits. */
        val DEFAULT_LEAVE_OUT: Set<NuvioCSoonGenre> = setOf(NuvioCSoonGenre.TV_MOVIE)

        /** Null keys = never set: the defaults. An empty stored set = nothing left out. */
        fun read(picky: String?, leaveOut: Set<String>?, show: String?) = NuvioCSoonFilter(
            picky = NuvioCSoonPicky.of(picky),
            leaveOut = leaveOut?.mapNotNullTo(linkedSetOf()) { NuvioCSoonGenre.of(it) } ?: DEFAULT_LEAVE_OUT,
            show = NuvioCSoonShow.of(show)
        )
    }
}

/** Verdicts kept per title: no, passes today's rules only, or also passes Notable. */
internal object NuvioCSoonLevel {
    const val NO = 0
    const val EVERYTHING = 1
    const val NOTABLE = 2
}

/** TMDB popularity a title needs for Big releases (unless Trakt lists it among the most anticipated). */
internal const val NUVIO_C_SOON_BIG_POPULARITY = 30.0

/** Does a checked Coming Soon title pass the profile's filter? */
internal fun nuvioCSoonPasses(
    type: CalendarTitleType,
    genreIds: List<Int>,
    level: Int,
    popularity: Double,
    anticipated: Boolean,
    filter: NuvioCSoonFilter
): Boolean {
    if (level <= NuvioCSoonLevel.NO) return false
    when (filter.show) {
        NuvioCSoonShow.FILMS -> if (type != CalendarTitleType.MOVIE) return false
        NuvioCSoonShow.SHOWS -> if (type == CalendarTitleType.MOVIE) return false
        NuvioCSoonShow.BOTH -> Unit
    }
    val blocked = filter.leaveOut.mapNotNullTo(hashSetOf()) { if (type == CalendarTitleType.MOVIE) it.movieId else it.tvId }
    if (genreIds.any { it in blocked }) return false
    return when (filter.picky) {
        NuvioCSoonPicky.EVERYTHING -> true
        NuvioCSoonPicky.NOTABLE -> level >= NuvioCSoonLevel.NOTABLE
        NuvioCSoonPicky.BIG -> level >= NuvioCSoonLevel.NOTABLE && (anticipated || popularity >= NUVIO_C_SOON_BIG_POPULARITY)
    }
}

/**
 * Extended calendar: off keeps only shows (episodes) from the sources that follow them; films, Coming Soon, the
 * MDBList calendar list and your own lists drop out. On, Films can still be turned off on its own.
 */
internal fun nuvioCExtendedKeeps(candidate: CalendarTitleCandidate, extended: Boolean, films: Boolean): Boolean {
    if (!com.nuvio.tv.NuvioCFeatures.CALENDAR_EXTENDED_78) return true
    if (!extended) {
        if (candidate.type == CalendarTitleType.MOVIE) return false
        if (candidate.origin in NUVIO_C_EXTENDED_ORIGINS) return false
        return true
    }
    if (!films && candidate.type == CalendarTitleType.MOVIE && candidate.origin != CalendarOrigin.TMDB_SOON) return false
    return true
}

/** Origins that only Extended brings in. */
internal val NUVIO_C_EXTENDED_ORIGINS: Set<CalendarOrigin> = setOf(
    CalendarOrigin.TMDB_SOON,
    CalendarOrigin.MDBLIST_CALENDAR,
    CalendarOrigin.MDBLIST_CALENDAR_SAVED,
    CalendarOrigin.MDBLIST_CALENDAR_EXTRA
)
