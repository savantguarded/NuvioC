package com.nuvio.tv.data.nuvioc

// [fork] Nuvio C round 85 EXPLORE: one filter set -> TMDB discover parameters (plan A3 table). Pure, unit-tested.
// Usually one query; the Wide pool keeps Roulette's two vote floors (before 1980 / from 1980), so a Wide query is
// two "slices" whose totals add up. Personal filters (watched, library, Trakt hidden) are not here: they run on
// the results, by id. Always on: no adult titles, no films under 40 minutes, nothing released after today.

import java.time.LocalDate

/** Where Explore looks things up: the chosen region, or the US where TMDB has little data for it. */
data class NuvioCExploreRegion(val code: String) {
    /** Release types (Only out to watch at home). */
    val releaseRegion: String get() = if (code in RELEASE_REGIONS) code else "US"
    /** Where to watch (JustWatch). */
    val watchRegion: String get() = if (code in WATCH_REGIONS) code else "US"
    val releaseFallback: Boolean get() = releaseRegion != code
    val watchFallback: Boolean get() = watchRegion != code
    /** Age ratings are US certifications (TMDB's only complete set). */
    val ageFallback: Boolean get() = code != "US"

    companion object {
        const val DEFAULT = "NG"
        val RELEASE_REGIONS = setOf("US", "GB", "CA", "AU", "NZ", "IE", "DE", "FR", "ES", "IT", "NL", "BE", "SE", "NO", "DK", "FI", "BR", "MX", "AR", "IN", "JP", "KR", "ZA")
        val WATCH_REGIONS = RELEASE_REGIONS + setOf("PT", "PL", "AT", "CH", "TR", "CO", "CL", "PE", "PH", "SG", "MY", "TH", "ID", "EG", "NG", "KE", "GH")
        /** The regions offered in Explore settings (code, name). */
        val CHOICES = listOf(
            "NG" to "Nigeria", "GH" to "Ghana", "KE" to "Kenya", "ZA" to "South Africa", "EG" to "Egypt",
            "US" to "United States", "CA" to "Canada", "GB" to "United Kingdom", "IE" to "Ireland", "FR" to "France",
            "DE" to "Germany", "ES" to "Spain", "IT" to "Italy", "NL" to "Netherlands", "SE" to "Sweden",
            "IN" to "India", "JP" to "Japan", "KR" to "South Korea", "AU" to "Australia", "BR" to "Brazil", "MX" to "Mexico"
        )
    }
}

object NuvioCExploreQuery {
    const val PAGE_SIZE = 20
    const val MAX_REACHABLE = 500 * PAGE_SIZE // TMDB serves pages 1..500
    private const val TV_EXCLUDED = "10763|10764|10766|10767" // news, reality, soap, talk
    private const val OLD_LAST_YEAR = 1979

    enum class Sort(val key: String) {
        POPULAR("popular"), RATED("rated"), VOTES("votes"), NEWEST("newest"), OLDEST("oldest"), AZ("az");

        fun tmdb(movie: Boolean): String = when (this) {
            POPULAR -> "popularity.desc"
            RATED -> "vote_average.desc"
            VOTES -> "vote_count.desc"
            NEWEST -> if (movie) "primary_release_date.desc" else "first_air_date.desc"
            OLDEST -> if (movie) "primary_release_date.asc" else "first_air_date.asc"
            AZ -> if (movie) "title.asc" else "name.asc"
        }

        companion object {
            fun of(key: String?): Sort = entries.firstOrNull { it.key == key } ?: POPULAR
        }
    }

    fun dateKey(movie: Boolean) = if (movie) "primary_release_date" else "first_air_date"

    /**
     * The discover parameters for [f] (without api_key / page), one map per slice; null = nothing can match
     * (a range that can't hold anything, or picked genres this type doesn't have). [themeId] gives the TMDB keyword
     * id of a curated theme (null = unknown, left out).
     */
    fun slices(
        f: NuvioCExploreFilters,
        type: NuvioCExploreType,
        region: NuvioCExploreRegion,
        today: LocalDate,
        sort: Sort = Sort.POPULAR,
        themeId: (NuvioCRouletteTheme) -> String?
    ): List<Map<String, String>>? {
        val movie = type.movie
        val pool = f.poolValue
        val dk = dateKey(movie)
        val q = linkedMapOf("include_adult" to "false", "sort_by" to sort.tmdb(movie))
        if (movie) q["include_video"] = "false"

        // Genres (any = "|", all = ",")
        val wanted = f.genreValues
        if (wanted.isNotEmpty()) {
            val ids = wanted.mapNotNull { it.id(movie) }.distinct()
            if (f.genresAll && ids.size < wanted.size) return null
            if (ids.isEmpty()) return null
            q["with_genres"] = ids.joinToString(if (f.genresAll) "," else "|")
        }
        // Leave out genres (shows also skip news, reality, soap and talk unless asked for)
        val wantedIds = wanted.mapNotNull { it.id(movie) }.toSet()
        val leave = f.leaveGenres.mapNotNull { NuvioCExploreGenre.of(it)?.id(movie) }.filter { it !in wantedIds }
        val excluded = (if (movie) emptyList() else TV_EXCLUDED.split('|').mapNotNull { it.toIntOrNull() }.filter { it !in wantedIds }) + leave
        if (excluded.isNotEmpty()) q["without_genres"] = excluded.distinct().joinToString("|")
        // Theme (any of them) and themes left out
        val themeIds = (f.themeValues.mapNotNull { themeId(it) } + f.keywords.map { it.id.toString() }).distinct()
        if (themeIds.isNotEmpty()) q["with_keywords"] = themeIds.joinToString("|")
        val leaveKeywords = f.leaveThemeValues.mapNotNull { themeId(it) }.filter { it !in themeIds }
        if (leaveKeywords.isNotEmpty()) q["without_keywords"] = leaveKeywords.joinToString("|")
        // Rating (the pool's score floor only while Rating is Any)
        if (f.ratingFrom != null || f.ratingTo != null) {
            f.ratingFrom?.let { q["vote_average.gte"] = trim(it) }
            f.ratingTo?.let { q["vote_average.lte"] = trim(it) }
        }
        // Language, Origin
        f.languageValues.takeIf { it.isNotEmpty() }?.let { q["with_original_language"] = it.joinToString("|") { l -> l.code } }
        f.originValues.flatMap { it.countries?.split('|').orEmpty() }.distinct().takeIf { it.isNotEmpty() }?.let { q["with_origin_country"] = it.joinToString("|") }
        // Runtime: films from 40 minutes always
        val rMin = if (movie) maxOf(f.runtimeFrom ?: 0, NuvioCExploreFilters.FILM_RUNTIME_MIN) else f.runtimeFrom
        val rMax = f.runtimeTo
        if (rMin != null && rMax != null && rMin > rMax) return null
        rMin?.takeIf { it > 0 }?.let { q["with_runtime.gte"] = it.toString() }
        rMax?.let { q["with_runtime.lte"] = it.toString() }
        // People (films), Studio / Network
        if (movie && f.people.isNotEmpty()) q["with_people"] = f.people.joinToString("|") { it.id.toString() }
        if (f.companies.isNotEmpty()) q["with_companies"] = f.companies.joinToString("|") { it.id.toString() }
        if (!movie && f.networkValues.isNotEmpty()) q["with_networks"] = f.networkValues.joinToString("|") { it.id.toString() }
        // Age rating (films)
        if (movie) f.ageValue.certifications?.let { q["certification_country"] = "US"; q["certification"] = it }
        // Show status (shows)
        if (!movie) {
            val st = f.statusValues
            val codes = st.flatMap { when (it) { NuvioCExploreStatus.RETURNING -> listOf("0"); NuvioCExploreStatus.ENDED -> listOf("3", "4"); else -> emptyList() } }
            if (codes.isNotEmpty()) q["with_status"] = codes.joinToString("|")
            if (NuvioCExploreStatus.MINISERIES in st) q["with_type"] = "2"
        }
        // Only out to watch at home (films): a digital or physical release in the region, by today
        if (movie && f.atHome) {
            q["with_release_type"] = "4|5"
            q["region"] = region.releaseRegion
            q["release_date.lte"] = today.toString()
        }
        // Where to watch
        if (f.providerValues.isNotEmpty()) {
            q["with_watch_providers"] = f.providerValues.joinToString("|") { it.id.toString() }
            q["watch_region"] = region.watchRegion
            q["with_watch_monetization_types"] = "flatrate|free|ads"
        }
        // Year: never past today; the Wide pool splits at 1980 (older titles need fewer votes)
        val last = minOf(today.year, f.yearTo ?: today.year)
        val first = maxOf(NuvioCExploreFilters.YEAR_MIN, f.yearFrom ?: NuvioCExploreFilters.YEAR_MIN)
        if (first > last) return null
        val lteDate = minOf(today.toString(), "$last-12-31")
        val ranges = if (pool.splitsByAge && first <= OLD_LAST_YEAR && last > OLD_LAST_YEAR)
            listOf(Triple(first, OLD_LAST_YEAR, true), Triple(OLD_LAST_YEAR + 1, last, false))
        else listOf(Triple(first, last, last <= OLD_LAST_YEAR))
        return ranges.map { (from, to, old) ->
            val s = LinkedHashMap(q)
            val (poolVotes, score) = pool.floor(movie, old)
            val votes = maxOf(poolVotes, trustVotes(f, movie, old, sort))
            if (votes > 0) s["vote_count.gte"] = votes.toString()
            if (f.ratingFrom == null && f.ratingTo == null && score > 0f) s["vote_average.gte"] = trim(score)
            if (f.yearFrom != null || from > NuvioCExploreFilters.YEAR_MIN || ranges.size > 1) s["$dk.gte"] = "$from-01-01"
            s["$dk.lte"] = if (to == last) lteDate else "$to-12-31"
            s
        }
    }

    /**
     * [fork] round 100 EXPLORE_RATING_TRUST_100: TMDB's score is a plain average, so a film with 12 votes at 8.4
     * outranks one with 7,000 at 7.9. When a minimum rating is asked for (or See all sorts by rating), a title must
     * have enough votes that its score still clears the bar after a weighted (IMDb Top 250 style) correction:
     * weighted = (v * R + m * C) / (v + m). A title scoring a full point above the bar reaches it once
     * v >= m * (bar - C), so that is the vote floor. C = typical TMDB score (films 6.3, shows 7.0, TMDB shows score
     * higher), m = how many votes count as "enough" (films 100, shows 60, halved before 1980). Bars at or under C
     * need nothing extra. The pool's own floor still applies when it is higher. 0 = no extra floor.
     */
    fun trustVotes(f: NuvioCExploreFilters, movie: Boolean, old: Boolean, sort: Sort = Sort.POPULAR): Int {
        if (!com.nuvio.tv.NuvioCFeatures.EXPLORE_RATING_TRUST_100) return 0
        val bar = f.ratingFrom ?: if (sort == Sort.RATED) RATED_SORT_BAR else return 0
        val mean = if (movie) 6.3f else 7.0f
        val enough = (if (movie) 100 else 60) / (if (old) 2 else 1)
        if (bar <= mean) return 0
        return kotlin.math.round(enough * (bar - mean)).toInt()
    }

    /** Sorting See all by rating with no Rating filter treats 7.5 as the bar (keeps 1-vote 10s off the top). */
    const val RATED_SORT_BAR = 7.5f

    /** The same query cut to one year range (used to weight big pools by year). */
    fun withinYears(slice: Map<String, String>, movie: Boolean, from: Int, to: Int): Map<String, String>? {
        val dk = dateKey(movie)
        val gte = maxOf("$from-01-01", slice["$dk.gte"] ?: "$from-01-01")
        val lte = minOf("$to-12-31", slice["$dk.lte"] ?: "$to-12-31")
        if (gte > lte) return null
        return slice + mapOf("$dk.gte" to gte, "$dk.lte" to lte)
    }

    /** First and last year a slice covers. */
    fun yearsOf(slice: Map<String, String>, movie: Boolean, today: LocalDate): IntRange {
        val dk = dateKey(movie)
        val from = slice["$dk.gte"]?.take(4)?.toIntOrNull() ?: NuvioCExploreFilters.YEAR_MIN
        val to = slice["$dk.lte"]?.take(4)?.toIntOrNull() ?: today.year
        return from..to
    }

    /** Cache key of a slice (no key, no page). */
    fun key(type: NuvioCExploreType, slice: Map<String, String>): String =
        type.tmdb + slice.filterKeys { it != "api_key" && it != "page" }.toSortedMap().toString()

    /** Picks one part at random in proportion to its size (every title about equally likely). */
    fun <T> weighted(parts: List<Pair<T, Int>>, random: java.util.Random): Pair<T, Int>? {
        val sum = parts.sumOf { it.second.toLong() }
        if (sum <= 0L) return null
        var r = (random.nextDouble() * sum).toLong()
        for (p in parts) {
            if (r < p.second) return p
            r -= p.second
        }
        return parts.last()
    }

    private fun trim(v: Float): String = if (v == v.toInt().toFloat()) v.toInt().toString() else v.toString()
}
