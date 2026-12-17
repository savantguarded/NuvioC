package com.nuvio.tv.data.nuvioc

// [fork] Nuvio C round 85 EXPLORE (plan claude/explore-build-plan.md, canvas "Nuvio C: Explore"): what Explore
// filters on. One filter per idea (plan A2b): Pool, Genres (with Quick picks), Theme, Year, Rating, Language,
// Origin, Runtime on the start screen; Leave out, People, Studio / Network, Age rating, Show status, Only out to
// watch at home, Where to watch and Hide titles in my library under All filters. Stored per profile as JSON
// (kotlinx), values by key so a renamed label never breaks a saved set. Pure: unit-tested in NuvioCExploreTest.

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

enum class NuvioCExploreType(val key: String, val tmdb: String) {
    MOVIES("movies", "movie"), SHOWS("shows", "tv");

    val movie: Boolean get() = this == MOVIES
    val other: NuvioCExploreType get() = if (this == MOVIES) SHOWS else MOVIES

    companion object {
        fun of(key: String?): NuvioCExploreType = entries.firstOrNull { it.key == key } ?: MOVIES
    }
}

/** How big the pool is: TMDB vote floors, Roulette's per-age floors (Wide is Roulette's default pool). */
enum class NuvioCExplorePool(val key: String) {
    MAINSTREAM("mainstream"), WIDE("wide"), DEEP_CUTS("deep_cuts"), EVERYTHING("everything");

    /** (min votes, min score) for one type; [old] = released before 1980 (TMDB votes skew recent). */
    fun floor(movie: Boolean, old: Boolean): Pair<Int, Float> {
        val type = if (movie) "movie" else "tv"
        val decade = if (old) 1970 else 2000
        return when (this) {
            MAINSTREAM -> NuvioCRoulettePool.CURATED.floor(type, false, decade)
            WIDE -> NuvioCRoulettePool.WIDE.floor(type, false, decade)
            DEEP_CUTS -> NuvioCRoulettePool.CUTS.floor(type, false, decade)
            EVERYTHING -> 0 to 0f
        }
    }

    /** Only Wide's floors differ before and after 1980, so only Wide needs two TMDB queries. */
    val splitsByAge: Boolean get() = this == WIDE

    companion object {
        fun of(key: String?): NuvioCExplorePool = entries.firstOrNull { it.key == key } ?: WIDE
    }
}

/** TMDB genres for films and shows (null = that type has no such genre). */
enum class NuvioCExploreGenre(val key: String, val movie: Int?, val tv: Int?) {
    ACTION("action", 28, 10759), ADVENTURE("adventure", 12, 10759), ANIMATION("animation", 16, 16),
    COMEDY("comedy", 35, 35), CRIME("crime", 80, 80), DOCUMENTARY("documentary", 99, 99), DRAMA("drama", 18, 18),
    FAMILY("family", 10751, 10751), FANTASY("fantasy", 14, 10765), HISTORY("history", 36, null),
    HORROR("horror", 27, null), MUSIC("music", 10402, null), MYSTERY("mystery", 9648, 9648),
    ROMANCE("romance", 10749, null), SCI_FI("sci_fi", 878, 10765), THRILLER("thriller", 53, null),
    WAR("war", 10752, 10768), WESTERN("western", 37, 37), KIDS("kids", null, 10762), REALITY("reality", null, 10764);

    fun id(movie: Boolean): Int? = if (movie) this.movie else tv

    companion object {
        fun of(key: String): NuvioCExploreGenre? = entries.firstOrNull { it.key == key }
    }
}

/** Quick picks under Genres: they only fill in genre ticks (any of them). */
enum class NuvioCExploreQuickPick(val key: String, val genres: List<NuvioCExploreGenre>) {
    FEEL_GOOD("feel_good", listOf(NuvioCExploreGenre.COMEDY, NuvioCExploreGenre.FAMILY, NuvioCExploreGenre.ROMANCE, NuvioCExploreGenre.ANIMATION)),
    EDGE("edge", listOf(NuvioCExploreGenre.THRILLER, NuvioCExploreGenre.ACTION, NuvioCExploreGenre.CRIME)),
    DARK("dark", listOf(NuvioCExploreGenre.HORROR, NuvioCExploreGenre.CRIME, NuvioCExploreGenre.WAR)),
    MIND_BENDING("mind_bending", listOf(NuvioCExploreGenre.SCI_FI, NuvioCExploreGenre.MYSTERY));

    companion object {
        /** The quick pick whose genres are exactly these (any of them), else null. */
        fun matching(genres: Set<String>, all: Boolean): NuvioCExploreQuickPick? =
            if (all || genres.isEmpty()) null else entries.firstOrNull { q -> q.genres.map { it.key }.toSet() == genres }
    }
}

/** Age rating presets (US certifications; TMDB has film certifications only). */
enum class NuvioCExploreAge(val key: String, val certifications: String?) {
    ANY("any", null), FAMILY("family", "G|PG"), TEENS("teens", "PG-13"), ADULTS("adults", "R|NC-17");

    companion object {
        fun of(key: String?): NuvioCExploreAge = entries.firstOrNull { it.key == key } ?: ANY
    }
}

/** Show status (TMDB `with_status` / `with_type`). */
enum class NuvioCExploreStatus(val key: String) { RETURNING("returning"), ENDED("ended"), MINISERIES("miniseries") }

/** Big networks for shows (TMDB has no network search). */
enum class NuvioCExploreNetwork(val key: String, val id: Int, val label: String) {
    NETFLIX("netflix", 213, "Netflix"), HBO("hbo", 49, "HBO"), APPLE("apple", 2552, "Apple TV+"),
    DISNEY("disney", 2739, "Disney+"), PRIME("prime", 1024, "Prime Video"), HULU("hulu", 453, "Hulu"),
    BBC("bbc", 4, "BBC One"), AMC("amc", 174, "AMC"), FX("fx", 88, "FX"), SHOWTIME("showtime", 67, "Showtime"),
    PARAMOUNT("paramount", 4330, "Paramount+"), PEACOCK("peacock", 3353, "Peacock")
}

/** Streaming services for Where to watch (TMDB / JustWatch provider ids). */
enum class NuvioCExploreProvider(val key: String, val id: Int, val label: String) {
    NETFLIX("netflix", 8, "Netflix"), PRIME("prime", 119, "Prime Video"), DISNEY("disney", 337, "Disney+"),
    APPLE("apple", 350, "Apple TV+"), MAX("max", 1899, "Max"), HULU("hulu", 15, "Hulu"),
    PARAMOUNT("paramount", 531, "Paramount+"), PEACOCK("peacock", 386, "Peacock"), SHOWMAX("showmax", 55, "Showmax"),
    MUBI("mubi", 11, "MUBI"), CRUNCHYROLL("crunchyroll", 283, "Crunchyroll"), YOUTUBE("youtube_free", 235, "YouTube (free)")
}

/** Every filter, in the All filters order. [films] / [shows]: which types it applies to. */
enum class NuvioCExploreFilterId(val films: Boolean = true, val shows: Boolean = true) {
    POOL, GENRES, THEME, YEAR, RATING, LANGUAGE, ORIGIN, RUNTIME,
    LEAVE_OUT, PEOPLE(shows = false), STUDIO, AGE(shows = false), STATUS(films = false),
    AT_HOME(shows = false), WHERE, HIDE_LIBRARY;

    fun applies(type: NuvioCExploreType): Boolean = if (type.movie) films else shows

    companion object {
        /** The start screen's rows (plan L1). */
        val START = listOf(POOL, GENRES, THEME, YEAR, RATING, LANGUAGE, ORIGIN, RUNTIME)
    }
}

@Serializable
data class NuvioCExploreNamed(val id: Int, val name: String)

@Serializable
data class NuvioCExploreFilters(
    val pool: String = NuvioCExplorePool.WIDE.key,
    val genres: List<String> = emptyList(),
    val genresAll: Boolean = false,
    /** NuvioCRouletteTheme keys (Roulette's 16 curated themes). */
    val themes: List<String> = emptyList(),
    /** "Search any keyword…" picks. */
    val keywords: List<NuvioCExploreNamed> = emptyList(),
    val yearFrom: Int? = null,
    val yearTo: Int? = null,
    val ratingFrom: Float? = null,
    val ratingTo: Float? = null,
    /** NuvioCRouletteLanguage keys. */
    val languages: List<String> = emptyList(),
    /** NuvioCRouletteRegion keys (regions and countries). */
    val origins: List<String> = emptyList(),
    val runtimeFrom: Int? = null,
    val runtimeTo: Int? = null,
    val leaveGenres: List<String> = emptyList(),
    val leaveThemes: List<String> = emptyList(),
    val people: List<NuvioCExploreNamed> = emptyList(),
    val companies: List<NuvioCExploreNamed> = emptyList(),
    val networks: List<String> = emptyList(),
    val age: String = NuvioCExploreAge.ANY.key,
    val showStatus: List<String> = emptyList(),
    val atHome: Boolean = false,
    val providers: List<String> = emptyList(),
    val hideLibrary: Boolean = false
) {
    val poolValue: NuvioCExplorePool get() = NuvioCExplorePool.of(pool)
    val genreValues: List<NuvioCExploreGenre> get() = genres.mapNotNull { NuvioCExploreGenre.of(it) }
    val themeValues: List<NuvioCRouletteTheme> get() = themes.mapNotNull { k -> NuvioCRouletteTheme.entries.firstOrNull { it.key == k && it != NuvioCRouletteTheme.ANY } }
    val leaveThemeValues: List<NuvioCRouletteTheme> get() = leaveThemes.mapNotNull { k -> NuvioCRouletteTheme.entries.firstOrNull { it.key == k && it != NuvioCRouletteTheme.ANY } }
    val languageValues: List<NuvioCRouletteLanguage> get() = languages.mapNotNull { k -> NuvioCRouletteLanguage.entries.firstOrNull { it.key == k } }
    val originValues: List<NuvioCRouletteRegion> get() = origins.mapNotNull { k -> NuvioCRouletteRegion.entries.firstOrNull { it.key == k && it != NuvioCRouletteRegion.ANY } }
    val ageValue: NuvioCExploreAge get() = NuvioCExploreAge.of(age)
    val statusValues: List<NuvioCExploreStatus> get() = showStatus.mapNotNull { k -> NuvioCExploreStatus.entries.firstOrNull { it.key == k } }
    val networkValues: List<NuvioCExploreNetwork> get() = networks.mapNotNull { k -> NuvioCExploreNetwork.entries.firstOrNull { it.key == k } }
    val providerValues: List<NuvioCExploreProvider> get() = providers.mapNotNull { k -> NuvioCExploreProvider.entries.firstOrNull { it.key == k } }

    fun isSet(id: NuvioCExploreFilterId): Boolean = when (id) {
        NuvioCExploreFilterId.POOL -> poolValue != NuvioCExplorePool.WIDE
        NuvioCExploreFilterId.GENRES -> genres.isNotEmpty()
        NuvioCExploreFilterId.THEME -> themes.isNotEmpty() || keywords.isNotEmpty()
        NuvioCExploreFilterId.YEAR -> yearFrom != null || yearTo != null
        NuvioCExploreFilterId.RATING -> ratingFrom != null || ratingTo != null
        NuvioCExploreFilterId.LANGUAGE -> languages.isNotEmpty()
        NuvioCExploreFilterId.ORIGIN -> origins.isNotEmpty()
        NuvioCExploreFilterId.RUNTIME -> runtimeFrom != null || runtimeTo != null
        NuvioCExploreFilterId.LEAVE_OUT -> leaveGenres.isNotEmpty() || leaveThemes.isNotEmpty()
        NuvioCExploreFilterId.PEOPLE -> people.isNotEmpty()
        NuvioCExploreFilterId.STUDIO -> companies.isNotEmpty() || networks.isNotEmpty()
        NuvioCExploreFilterId.AGE -> ageValue != NuvioCExploreAge.ANY
        NuvioCExploreFilterId.STATUS -> showStatus.isNotEmpty()
        NuvioCExploreFilterId.AT_HOME -> atHome
        NuvioCExploreFilterId.WHERE -> providers.isNotEmpty()
        NuvioCExploreFilterId.HIDE_LIBRARY -> hideLibrary
    }

    /** Set filters that apply to [type], in the All filters order. */
    fun setIds(type: NuvioCExploreType): List<NuvioCExploreFilterId> = NuvioCExploreFilterId.entries.filter { isSet(it) && it.applies(type) }

    /** Set filters among More filters only (not on the start screen). */
    fun moreSetCount(type: NuvioCExploreType): Int = setIds(type).count { it !in NuvioCExploreFilterId.START }

    /** One filter back to Any (Pool back to Wide). */
    fun without(id: NuvioCExploreFilterId): NuvioCExploreFilters = when (id) {
        NuvioCExploreFilterId.POOL -> copy(pool = NuvioCExplorePool.WIDE.key)
        NuvioCExploreFilterId.GENRES -> copy(genres = emptyList(), genresAll = false)
        NuvioCExploreFilterId.THEME -> copy(themes = emptyList(), keywords = emptyList())
        NuvioCExploreFilterId.YEAR -> copy(yearFrom = null, yearTo = null)
        NuvioCExploreFilterId.RATING -> copy(ratingFrom = null, ratingTo = null)
        NuvioCExploreFilterId.LANGUAGE -> copy(languages = emptyList())
        NuvioCExploreFilterId.ORIGIN -> copy(origins = emptyList())
        NuvioCExploreFilterId.RUNTIME -> copy(runtimeFrom = null, runtimeTo = null)
        NuvioCExploreFilterId.LEAVE_OUT -> copy(leaveGenres = emptyList(), leaveThemes = emptyList())
        NuvioCExploreFilterId.PEOPLE -> copy(people = emptyList())
        NuvioCExploreFilterId.STUDIO -> copy(companies = emptyList(), networks = emptyList())
        NuvioCExploreFilterId.AGE -> copy(age = NuvioCExploreAge.ANY.key)
        NuvioCExploreFilterId.STATUS -> copy(showStatus = emptyList())
        NuvioCExploreFilterId.AT_HOME -> copy(atHome = false)
        NuvioCExploreFilterId.WHERE -> copy(providers = emptyList())
        NuvioCExploreFilterId.HIDE_LIBRARY -> copy(hideLibrary = false)
    }

    /** Clear all: every filter back to Any, Pool back to Wide (type and the Unwatched chip live elsewhere). */
    fun cleared(): NuvioCExploreFilters = NuvioCExploreFilters()

    // ---- guards (plan A2b) ----

    /** New Genres picks; anything also in Leave out leaves it (a genre can't be wanted and left out). */
    fun withGenres(keys: List<String>, all: Boolean = genresAll): NuvioCExploreFilters =
        copy(genres = keys.distinct(), genresAll = all, leaveGenres = leaveGenres - keys.toSet())

    fun withQuickPick(q: NuvioCExploreQuickPick): NuvioCExploreFilters = withGenres(q.genres.map { it.key }, all = false)

    fun withThemes(keys: List<String>): NuvioCExploreFilters =
        copy(themes = keys.distinct(), leaveThemes = leaveThemes - keys.toSet())

    fun withLeaveOut(genreKeys: List<String>, themeKeys: List<String>): NuvioCExploreFilters =
        copy(leaveGenres = (genreKeys - genres.toSet()).distinct(), leaveThemes = (themeKeys - themes.toSet()).distinct())

    /**
     * Origin picks after the user toggled [toggled]: a region covers its countries, so ticking a region drops the
     * countries it already holds, and a country inside a ticked region isn't added on its own.
     */
    fun withOriginToggled(toggled: NuvioCRouletteRegion): NuvioCExploreFilters {
        val now = originValues.toMutableList()
        if (toggled in now) return copy(origins = (now - toggled).map { it.key })
        if (toggled.isCountry && now.any { !it.isCountry && it.covers(toggled) }) return this
        if (!toggled.isCountry) now.removeAll { it.isCountry && toggled.covers(it) }
        now += toggled
        return copy(origins = now.map { it.key })
    }

    /** Year range kept in order and inside [min]..[max]. */
    fun withYears(from: Int?, to: Int?, min: Int, max: Int): NuvioCExploreFilters {
        val f = from?.coerceIn(min, max)
        val t = to?.coerceIn(min, max)
        return if (f != null && t != null && f > t) copy(yearFrom = t, yearTo = f) else copy(yearFrom = f, yearTo = t)
    }

    fun withRating(from: Float?, to: Float?): NuvioCExploreFilters {
        val f = from?.coerceIn(0f, 10f)
        val t = to?.coerceIn(0f, 10f)
        return if (f != null && t != null && f > t) copy(ratingFrom = t, ratingTo = f) else copy(ratingFrom = f, ratingTo = t)
    }

    fun withRuntime(from: Int?, to: Int?): NuvioCExploreFilters {
        val f = from?.coerceIn(0, RUNTIME_MAX)
        val t = to?.coerceIn(0, RUNTIME_MAX)
        return if (f != null && t != null && f > t) copy(runtimeFrom = t, runtimeTo = f) else copy(runtimeFrom = f, runtimeTo = t)
    }

    fun encode(): String = JSON.encodeToString(serializer(), this)

    companion object {
        const val YEAR_MIN = 1920
        const val RUNTIME_MAX = 240
        const val FILM_RUNTIME_MIN = 40
        val JSON = Json { ignoreUnknownKeys = true; encodeDefaults = false; isLenient = true }

        fun decode(raw: String?): NuvioCExploreFilters =
            raw?.takeIf { it.isNotBlank() }?.let { runCatching { JSON.decodeFromString(serializer(), it) }.getOrNull() } ?: NuvioCExploreFilters()
    }
}

/** A region holds a country when every country code of the country is in the region's list. */
fun NuvioCRouletteRegion.covers(country: NuvioCRouletteRegion): Boolean {
    val mine = countries?.split('|')?.toSet() ?: return false
    val theirs = country.countries?.split('|') ?: return false
    return theirs.all { it in mine }
}

/** A named filter set (Saved filters, plan L4). */
@Serializable
data class NuvioCExploreSaved(val name: String, val filters: NuvioCExploreFilters, val savedAt: Long = 0L)

object NuvioCExploreSavedCodec {
    fun encode(list: List<NuvioCExploreSaved>): String =
        NuvioCExploreFilters.JSON.encodeToString(kotlinx.serialization.builtins.ListSerializer(NuvioCExploreSaved.serializer()), list)

    fun decode(raw: String?): List<NuvioCExploreSaved> = raw?.takeIf { it.isNotBlank() }?.let {
        runCatching { NuvioCExploreFilters.JSON.decodeFromString(kotlinx.serialization.builtins.ListSerializer(NuvioCExploreSaved.serializer()), it) }.getOrNull()
    }.orEmpty()

    /** Pure list edits (unit-tested). A name already used is replaced (the newest wins). */
    fun saved(list: List<NuvioCExploreSaved>, name: String, filters: NuvioCExploreFilters, at: Long): List<NuvioCExploreSaved> =
        listOf(NuvioCExploreSaved(name.trim(), filters, at)) + list.filter { !it.name.equals(name.trim(), ignoreCase = true) }

    fun renamed(list: List<NuvioCExploreSaved>, from: String, to: String): List<NuvioCExploreSaved> {
        val clean = to.trim()
        if (clean.isEmpty()) return list
        return list.filter { it.name == from || !it.name.equals(clean, ignoreCase = true) }.map { if (it.name == from) it.copy(name = clean) else it }
    }

    fun updated(list: List<NuvioCExploreSaved>, name: String, filters: NuvioCExploreFilters, at: Long): List<NuvioCExploreSaved> =
        list.map { if (it.name == name) it.copy(filters = filters, savedAt = at) else it }

    fun deleted(list: List<NuvioCExploreSaved>, name: String): List<NuvioCExploreSaved> = list.filter { it.name != name }
}
