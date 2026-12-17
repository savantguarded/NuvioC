package com.nuvio.tv.data.nuvioc

// [fork] Nuvio C round 85 EXPLORE: pure rules (unit-tested in NuvioCExploreTest): Roulette migration mapping,
// the MATCHED line, "cutting the most", the spin caption filters and small helpers moved from Roulette.

import com.nuvio.tv.domain.model.MetaPreview

object NuvioCExploreRules {
    val GENRE_NAMES = mapOf(
        28 to "action", 12 to "adventure", 16 to "animation", 35 to "comedy", 80 to "crime", 99 to "documentary",
        18 to "drama", 10751 to "family", 14 to "fantasy", 36 to "history", 27 to "horror", 10402 to "music",
        9648 to "mystery", 10749 to "romance", 878 to "science fiction", 10770 to "tv movie", 53 to "thriller",
        10752 to "war", 37 to "western", 10759 to "action & adventure", 10762 to "kids", 10763 to "news",
        10764 to "reality", 10765 to "sci fi & fantasy", 10766 to "soap", 10767 to "talk", 10768 to "war & politics"
    )

    /** A TMDB recommendation as an item (null without a TMDB id). Moved from Roulette's Spin similar. */
    fun itemOf(m: MetaPreview): NuvioCShuffleItem? {
        val tmdb = m.id.removePrefix("tmdb:").toIntOrNull() ?: return null
        return NuvioCShuffleItem(
            id = "tmdb:$tmdb",
            type = if (m.apiType.equals("series", true) || m.apiType.equals("tv", true)) "series" else "movie",
            name = m.name,
            poster = m.poster,
            background = m.background,
            logo = m.logo,
            description = m.description,
            year = (m.releaseInfo ?: m.released)?.let { Regex("\\d{4}").find(it)?.value },
            released = m.released,
            genres = m.genres,
            imdbId = m.imdbId,
            tmdbId = tmdb,
            from = "tmdb",
            score = m.imdbRating
        )
    }

    /** "A, B" for two picks, "A, B +1" for three, [none] for none. */
    fun picksText(labels: List<String>, none: String): String = when {
        labels.isEmpty() -> none
        labels.size <= 2 -> labels.joinToString(", ")
        else -> labels.take(2).joinToString(", ") + " +" + (labels.size - 2)
    }

    // ---- MATCHED line (plan L6): the set filters this title meets, at most 4 -------------------------

    sealed interface Match {
        data class Genre(val genre: NuvioCExploreGenre) : Match
        data class Year(val year: Int) : Match
        data class Rating(val score: Float) : Match
        data class Language(val language: NuvioCRouletteLanguage) : Match
        data class Origin(val region: NuvioCRouletteRegion) : Match
        data class Filter(val id: NuvioCExploreFilterId) : Match
    }

    /**
     * What the pick meets, most specific first: its genres among the picked ones, its year, its rating, its
     * language and origin; other set filters by name (every result meets them, TMDB checked). Max [max].
     */
    fun matched(f: NuvioCExploreFilters, type: NuvioCExploreType, t: NuvioCExploreTitle, max: Int = 4): List<Match> {
        val out = ArrayList<Match>()
        val movie = type.movie
        if (f.isSet(NuvioCExploreFilterId.GENRES)) {
            val mine = f.genreValues.filter { g -> g.id(movie)?.let { it in t.genreIds } == true }
            (mine.ifEmpty { f.genreValues.take(1) }).take(2).forEach { out += Match.Genre(it) }
        }
        if (f.isSet(NuvioCExploreFilterId.THEME)) out += Match.Filter(NuvioCExploreFilterId.THEME)
        if (f.isSet(NuvioCExploreFilterId.YEAR)) t.item.year?.toIntOrNull()?.let { out += Match.Year(it) }
        if (f.isSet(NuvioCExploreFilterId.RATING)) t.item.score?.let { out += Match.Rating(it) }
        if (f.isSet(NuvioCExploreFilterId.LANGUAGE)) {
            val l = f.languageValues.firstOrNull { it.code == t.language } ?: f.languageValues.firstOrNull()
            l?.let { out += Match.Language(it) }
        }
        if (f.isSet(NuvioCExploreFilterId.ORIGIN)) {
            val r = f.originValues.firstOrNull { reg -> reg.countries?.split('|')?.any { it in t.countries } == true } ?: f.originValues.firstOrNull()
            r?.let { out += Match.Origin(it) }
        }
        val rest = listOf(NuvioCExploreFilterId.RUNTIME, NuvioCExploreFilterId.PEOPLE, NuvioCExploreFilterId.STUDIO,
            NuvioCExploreFilterId.AGE, NuvioCExploreFilterId.STATUS, NuvioCExploreFilterId.AT_HOME, NuvioCExploreFilterId.WHERE)
        rest.filter { f.isSet(it) && it.applies(type) }.forEach { out += Match.Filter(it) }
        return out.take(max)
    }

    // ---- No matches (plan L8): the filter whose removal brings back the most ------------------------

    /** The filter to loosen: the one whose removal gives the most matches (ties: the later one in the list). */
    fun cuttingMost(without: Map<NuvioCExploreFilterId, Int>): Pair<NuvioCExploreFilterId, Int>? =
        without.entries.filter { it.value > 0 }.maxWithOrNull(compareBy<Map.Entry<NuvioCExploreFilterId, Int>> { it.value }.thenBy { it.key.ordinal })
            ?.let { it.key to it.value }

    /** The set filters "cutting the most" is worked out over (personal ones don't change TMDB's count). */
    fun countable(f: NuvioCExploreFilters, type: NuvioCExploreType): List<NuvioCExploreFilterId> =
        f.setIds(type).filter { it != NuvioCExploreFilterId.HIDE_LIBRARY }

    // ---- Roulette migration (plan A6, EXPLORE_MIGRATE_ROULETTE) -----------------------------------------

    data class Migrated(
        val type: NuvioCExploreType,
        val watch: NuvioCWatchFilter,
        val filters: NuvioCExploreFilters
    )

    /** Roulette's saved choices -> Explore. [mood] is Roulette's saved mood key. */
    fun fromRoulette(refineEncoded: String?, mood: String?, kind: String?, watch: String?, unwatched: Boolean): Migrated {
        val r = NuvioCRouletteRefine.decode(refineEncoded)
        val type = if (kind == "shows") NuvioCExploreType.SHOWS else NuvioCExploreType.MOVIES
        val movie = type.movie
        val pool = when (r.pool) {
            NuvioCRoulettePool.CURATED -> NuvioCExplorePool.MAINSTREAM
            NuvioCRoulettePool.WIDE -> NuvioCExplorePool.WIDE
            NuvioCRoulettePool.DEEP, NuvioCRoulettePool.CUTS -> NuvioCExplorePool.DEEP_CUTS
        }
        // Decade -> Year range (the widest span of the picks)
        val decades = r.decadePicks
        var yearFrom: Int? = null
        var yearTo: Int? = null
        if (decades.isNotEmpty()) {
            yearFrom = if (decades.any { it.from == null }) null else decades.mapNotNull { it.from }.minOrNull()
            yearTo = if (decades.any { it.to == null }) null else decades.mapNotNull { it.to }.maxOrNull()
        }
        // Length -> Runtime
        val lengths = r.lengthPicks
        var runFrom: Int? = null
        var runTo: Int? = null
        if (lengths.isNotEmpty()) {
            val froms = lengths.map { l -> if (movie) (if (l == NuvioCRouletteLength.STANDARD) 90 else l.movieMin) else (if (l == NuvioCRouletteLength.STANDARD) 30 else l.tvMin) }
            val tos = lengths.map { if (movie) it.movieMax else it.tvMax }
            runFrom = if (froms.any { it == null }) null else froms.filterNotNull().minOrNull()
            runTo = if (tos.any { it == null }) null else tos.filterNotNull().maxOrNull()
        }
        // Acclaim -> Rating (the lowest floor of the picks); Cult classics also end in 1999
        val acclaims = r.acclaimPicks
        val ratingFrom = acclaims.mapNotNull {
            when (it) {
                NuvioCRouletteAcclaim.CROWD -> 7.0f
                NuvioCRouletteAcclaim.TOP -> 8.0f
                NuvioCRouletteAcclaim.GEMS -> 7.5f
                NuvioCRouletteAcclaim.CULT -> 7.0f
                NuvioCRouletteAcclaim.ANY -> null
            }
        }.minOrNull()
        if (acclaims == setOf(NuvioCRouletteAcclaim.CULT)) yearTo = minOf(yearTo ?: 1999, 1999)
        val age = when (r.audience) {
            NuvioCRouletteAudience.FAMILY -> NuvioCExploreAge.FAMILY
            NuvioCRouletteAudience.ADULTS -> NuvioCExploreAge.ADULTS
            NuvioCRouletteAudience.ANY -> NuvioCExploreAge.ANY
        }
        val status = when (r.status) {
            NuvioCRouletteStatus.ONGOING -> listOf(NuvioCExploreStatus.RETURNING)
            NuvioCRouletteStatus.ENDED -> listOf(NuvioCExploreStatus.ENDED)
            NuvioCRouletteStatus.MINISERIES -> listOf(NuvioCExploreStatus.MINISERIES)
            NuvioCRouletteStatus.ANY -> emptyList()
        }
        val leave = r.leaveOut.map {
            when (it) {
                NuvioCRouletteLeaveOut.ANIMATION -> NuvioCExploreGenre.ANIMATION
                NuvioCRouletteLeaveOut.DOCUMENTARY -> NuvioCExploreGenre.DOCUMENTARY
                NuvioCRouletteLeaveOut.HORROR -> NuvioCExploreGenre.HORROR
                NuvioCRouletteLeaveOut.REALITY -> NuvioCExploreGenre.REALITY
                NuvioCRouletteLeaveOut.MUSICAL -> NuvioCExploreGenre.MUSIC
                NuvioCRouletteLeaveOut.ROMANCE -> NuvioCExploreGenre.ROMANCE
            }.key
        }
        // The last mood -> its genres (multi-genre moods as their Quick pick); True story is a theme
        val themes = r.themePicks.map { it.key }.toMutableList()
        val genres: List<String> = when (mood) {
            "feel_good" -> NuvioCExploreQuickPick.FEEL_GOOD.genres.map { it.key }
            "gripping" -> NuvioCExploreQuickPick.EDGE.genres.map { it.key }
            "dark" -> NuvioCExploreQuickPick.DARK.genres.map { it.key }
            "mind_bending" -> NuvioCExploreQuickPick.MIND_BENDING.genres.map { it.key }
            "funny" -> listOf(NuvioCExploreGenre.COMEDY.key)
            "romantic" -> listOf(NuvioCExploreGenre.ROMANCE.key)
            "animated" -> listOf(NuvioCExploreGenre.ANIMATION.key)
            "western" -> listOf(NuvioCExploreGenre.WESTERN.key)
            "documentary" -> listOf(NuvioCExploreGenre.DOCUMENTARY.key)
            "adventure" -> listOf(NuvioCExploreGenre.ADVENTURE.key)
            "family" -> listOf(NuvioCExploreGenre.FAMILY.key)
            "music" -> listOf(NuvioCExploreGenre.MUSIC.key)
            "true_story" -> { if (NuvioCRouletteTheme.TRUE_STORY.key !in themes) themes += NuvioCRouletteTheme.TRUE_STORY.key; emptyList() }
            else -> emptyList()
        }
        val filters = NuvioCExploreFilters(
            pool = pool.key,
            genres = genres,
            themes = themes,
            yearFrom = yearFrom,
            yearTo = yearTo,
            ratingFrom = ratingFrom,
            languages = r.languages.map { it.key },
            origins = r.regionPicks.map { it.key },
            runtimeFrom = runFrom,
            runtimeTo = runTo,
            leaveGenres = leave - genres.toSet(),
            age = age.key,
            showStatus = status.map { it.key }
        )
        val w = NuvioCWatchFilter.entries.firstOrNull { it.key == watch } ?: if (unwatched) NuvioCWatchFilter.UNWATCHED else NuvioCWatchFilter.ALL
        return Migrated(type, w, filters)
    }
}
