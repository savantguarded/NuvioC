package com.nuvio.tv.data.nuvioc

// [fork] Nuvio C round 37 `roulette_refine` + `roulette_pool_size`: what the Refine panel narrows.
// Every option is a plain TMDB discover filter on Roulette's own raw shuffle (NuvioCRouletteRaw), so a refined
// spin is still one random title from everything that matches. Saved per Nuvio profile with the other choices.

/** How deep the shuffle reaches. Curated = the round 34 floor (300 votes, 6.5). */
enum class NuvioCRoulettePool(val key: String) {
    CURATED("curated"), WIDE("wide"), DEEP("deep"),
    /** [fork] round 40 roulette_popularity: Deep cuts, a handful of votes is enough (small film industries live here). */
    CUTS("cuts");

    /** Minimum TMDB votes and score for one decade of one type. Older decades need fewer votes (TMDB votes skew recent). */
    fun floor(type: String, anime: Boolean, decadeStart: Int?): Pair<Int, Float> {
        val old = decadeStart != null && decadeStart < 1980
        val tv = type == "tv"
        return when (this) {
            CURATED -> (if (anime) 150 else 300) to 6.5f
            WIDE -> when {
                anime -> 60
                tv -> if (old) 30 else 80
                else -> if (old) 50 else 100
            } to 6.4f
            DEEP -> when {
                anime -> 30
                tv -> if (old) 15 else 30
                else -> if (old) 25 else 40
            } to 6.0f
            CUTS -> when {
                anime -> 12
                tv -> 8
                else -> 10
            } to 5.8f
        }
    }
}

enum class NuvioCRouletteDecade(val key: String, val from: Int?, val to: Int?) {
    ANY("any", null, null),
    D2020("2020s", 2020, 2029),
    D2010("2010s", 2010, 2019),
    D2000("2000s", 2000, 2009),
    D1990("1990s", 1990, 1999),
    D1980("1980s", 1980, 1989),
    D1970("1970s", 1970, 1979),
    D1960("1960s", 1960, 1969),
    EARLIER("earlier", null, 1959)
}

/** Production countries (TMDB `with_origin_country`, "|" = any of them). */
enum class NuvioCRouletteRegion(val key: String, val countries: String?) {
    ANY("any", null),
    AFRICA("africa", "NG|ZA|KE|GH|EG|MA|SN"),
    EUROPE("europe", "GB|IE|FR|DE|IT|ES|PT|NL|BE|AT|CH|PL|CZ|HU|RO|GR"),
    NORDIC("nordic", "SE|NO|DK|FI|IS"),
    EAST_ASIA("east_asia", "JP|KR|CN|TW|HK"),
    SOUTH_ASIA("south_asia", "IN|PK|BD|LK|TH|ID|PH|MY|SG|VN"),
    MIDDLE_EAST("middle_east", "TR|IL|IR|SA|AE|EG|LB|JO"),
    LATIN_AMERICA("latin_america", "MX|BR|AR|CO|CL|PE|CU"),
    NORTH_AMERICA("north_america", "US|CA"),
    OCEANIA("oceania", "AU|NZ"),
    // [fork] round 39 roulette_refine_more: single countries, after the regions so saved choices keep their meaning
    HOLLYWOOD("us", "US"),
    BRITISH("gb", "GB"),
    FRENCH("fr", "FR"),
    SPANISH("es", "ES"),
    KOREAN("kr", "KR"),
    JAPANESE("jp", "JP"),
    INDIAN("in", "IN"),
    NIGERIAN("ng", "NG"),
    // [fork] round 77 REFINE_V77: more countries (appended so saved choices keep their meaning)
    CHINESE("cn", "CN|HK|TW"),
    GERMAN("de", "DE|AT"),
    ITALIAN("it", "IT"),
    TURKISH("tr", "TR"),
    BRAZILIAN("br", "BR"),
    MEXICAN("mx", "MX"),
    SOUTH_AFRICAN("za", "ZA");

    /** [fork] round 77: regions first, single countries after (Origin list in two parts). */
    val isCountry: Boolean get() = ordinal >= HOLLYWOOD.ordinal
}

/** [fork] round 39 roulette_refine_more: a theme, from TMDB keywords (War uses the war genre). */
enum class NuvioCRouletteTheme(val key: String, val keyword: String?, val search: String?) {
    ANY("any", null),
    HEIST("heist", "10051"),
    REVENGE("revenge", "9748"),
    BOOK("book", "818"),
    TIME_TRAVEL("time_travel", "4379"),
    SURVIVAL("survival", "10349"),
    COURTROOM("courtroom", "33519"),
    SPORTS("sports", "6075"),
    WAR("war", null),
    // [fork] round 77 REFINE_V77: more themes; ids resolved from TMDB keyword search by [search] (cached), except true story
    SPACE("space", null, "space"),
    DETECTIVE("detective", null, "detective"),
    COMING_OF_AGE("coming_of_age", null, "coming of age"),
    TRUE_STORY("true_story", "9672"),
    DYSTOPIA("dystopia", null, "dystopia"),
    TWIST("twist", null, "twist ending"),
    ROAD_TRIP("road_trip", null, "road trip"),
    SMALL_TOWN("small_town", null, "small town");

    constructor(key: String, keyword: String?) : this(key, keyword, null)
}

/** [fork] round 39 roulette_refine_more: who it's for (films only: TMDB has US certifications for films, not shows). */
enum class NuvioCRouletteAudience(val key: String) { ANY("any"), FAMILY("family"), ADULTS("adults") }

/** [fork] round 39 roulette_refine_more: show status / format (shows only, TMDB `with_status` / `with_type`). */
enum class NuvioCRouletteStatus(val key: String) { ANY("any"), ONGOING("ongoing"), ENDED("ended"), MINISERIES("miniseries") }

/** Film running time / episode length (TMDB `with_runtime`, minutes). */
enum class NuvioCRouletteLength(val key: String, val movieMin: Int?, val movieMax: Int?, val tvMin: Int?, val tvMax: Int?) {
    ANY("any", null, null, null, null),
    SHORT("short", null, 90, null, 30),
    STANDARD("standard", null, 120, null, 60),
    LONG("long", 150, null, 50, null)
}

/** How well received. Gems = loved but little known. */
enum class NuvioCRouletteAcclaim(val key: String) {
    ANY("any"), CROWD("crowd"), TOP("top"), GEMS("gems"), CULT("cult")
}

/** [fork] round 77 REFINE_V77: original language (TMDB `with_original_language`, "|" = any of them). */
enum class NuvioCRouletteLanguage(val key: String, val code: String) {
    ENGLISH("en", "en"), KOREAN("ko", "ko"), JAPANESE("ja", "ja"), SPANISH("es", "es"), FRENCH("fr", "fr"),
    HINDI("hi", "hi"), YORUBA("yo", "yo"), MANDARIN("zh", "zh"), CANTONESE("cn", "cn"), GERMAN("de", "de"),
    ITALIAN("it", "it"), PORTUGUESE("pt", "pt"), TURKISH("tr", "tr"), ARABIC("ar", "ar"), RUSSIAN("ru", "ru"),
    DANISH("da", "da"), SWEDISH("sv", "sv"), NORWEGIAN("no", "no"), TAMIL("ta", "ta"), TELUGU("te", "te"),
    THAI("th", "th"), INDONESIAN("id", "id")
}

/** [fork] round 77 REFINE_V77: genres a spin never lands on (TMDB `without_genres`); null = that type has no such genre. */
enum class NuvioCRouletteLeaveOut(val key: String, val movieGenre: String?, val tvGenre: String?) {
    ANIMATION("animation", "16", "16"),
    DOCUMENTARY("documentary", "99", "99"),
    HORROR("horror", "27", null),
    REALITY("reality", null, "10764"),
    MUSICAL("musical", "10402", null),
    ROMANCE("romance", "10749", null)
}

data class NuvioCRouletteRefine(
    val decade: NuvioCRouletteDecade = NuvioCRouletteDecade.ANY,
    val region: NuvioCRouletteRegion = NuvioCRouletteRegion.ANY,
    val length: NuvioCRouletteLength = NuvioCRouletteLength.ANY,
    val acclaim: NuvioCRouletteAcclaim = NuvioCRouletteAcclaim.ANY,
    val pool: NuvioCRoulettePool = NuvioCRoulettePool.WIDE,
    val theme: NuvioCRouletteTheme = NuvioCRouletteTheme.ANY,
    val audience: NuvioCRouletteAudience = NuvioCRouletteAudience.ANY,
    val status: NuvioCRouletteStatus = NuvioCRouletteStatus.ANY,
    // [fork] round 77 REFINE_V77: several picks per row; empty = any. The single fields above follow them
    // (the only pick, else ANY) so older code paths and the episode spin keep working.
    val decades: Set<NuvioCRouletteDecade> = emptySet(),
    val regions: Set<NuvioCRouletteRegion> = emptySet(),
    val languages: Set<NuvioCRouletteLanguage> = emptySet(),
    val leaveOut: Set<NuvioCRouletteLeaveOut> = emptySet(),
    val lengths: Set<NuvioCRouletteLength> = emptySet(),
    val acclaims: Set<NuvioCRouletteAcclaim> = emptySet(),
    val themes: Set<NuvioCRouletteTheme> = emptySet(),
    /** [fork] round 77 ROULETTE_EXTRAS_77: the time you have tonight, minutes (0 = any). Films fit it; shows fit it whole. */
    val tonight: Int = 0
) {
    /** [fork] round 77: the picks of each row, from the sets or (older saves) the single fields. */
    val decadePicks: Set<NuvioCRouletteDecade> get() = decades.ifEmpty { setOfNotNull(decade.takeIf { it != NuvioCRouletteDecade.ANY }) }
    val regionPicks: Set<NuvioCRouletteRegion> get() = regions.ifEmpty { setOfNotNull(region.takeIf { it != NuvioCRouletteRegion.ANY }) }
    val lengthPicks: Set<NuvioCRouletteLength> get() = lengths.ifEmpty { setOfNotNull(length.takeIf { it != NuvioCRouletteLength.ANY }) }
    val acclaimPicks: Set<NuvioCRouletteAcclaim> get() = acclaims.ifEmpty { setOfNotNull(acclaim.takeIf { it != NuvioCRouletteAcclaim.ANY }) }
    val themePicks: Set<NuvioCRouletteTheme> get() = themes.ifEmpty { setOfNotNull(theme.takeIf { it != NuvioCRouletteTheme.ANY }) }

    /** [fork] round 77: set the picks of the multi rows; the single fields follow (only pick, else ANY). */
    fun withPicks(
        decades: Set<NuvioCRouletteDecade> = decadePicks,
        regions: Set<NuvioCRouletteRegion> = regionPicks,
        languages: Set<NuvioCRouletteLanguage> = this.languages,
        leaveOut: Set<NuvioCRouletteLeaveOut> = this.leaveOut,
        lengths: Set<NuvioCRouletteLength> = lengthPicks,
        acclaims: Set<NuvioCRouletteAcclaim> = acclaimPicks,
        themes: Set<NuvioCRouletteTheme> = themePicks
    ): NuvioCRouletteRefine {
        val d = decades - NuvioCRouletteDecade.ANY
        val r = regions - NuvioCRouletteRegion.ANY
        val l = lengths - NuvioCRouletteLength.ANY
        val a = acclaims - NuvioCRouletteAcclaim.ANY
        val t = themes - NuvioCRouletteTheme.ANY
        return copy(
            decade = d.singleOrNull() ?: NuvioCRouletteDecade.ANY, decades = d,
            region = r.singleOrNull() ?: NuvioCRouletteRegion.ANY, regions = r,
            length = l.singleOrNull() ?: NuvioCRouletteLength.ANY, lengths = l,
            acclaim = a.singleOrNull() ?: NuvioCRouletteAcclaim.ANY, acclaims = a,
            theme = t.singleOrNull() ?: NuvioCRouletteTheme.ANY, themes = t,
            languages = languages, leaveOut = leaveOut
        )
    }

    /** [fork] round 77: TMDB origin countries for all Origin picks ("|" = any), null = anywhere. */
    fun originCountries(): String? = regionPicks.mapNotNull { it.countries }.flatMap { it.split('|') }.distinct().takeIf { it.isNotEmpty() }?.joinToString("|")

    /**
     * [fork] round 77 (unit-tested): one single-valued refine per combination of the picks TMDB can't OR in one query
     * (decade, length, acclaim; War next to keyword themes). Each is drawn from by its size, so every title stays
     * about equally likely. At most [MAX_VARIANTS]; Origin, Language, Leave out and keyword themes stay sets.
     */
    fun variants(): List<NuvioCRouletteRefine> {
        if (!com.nuvio.tv.NuvioCFeatures.REFINE_V77) return listOf(this)
        val ds = decadePicks.ifEmpty { setOf(NuvioCRouletteDecade.ANY) }
        val ls = lengthPicks.ifEmpty { setOf(NuvioCRouletteLength.ANY) }
        val acs = acclaimPicks.ifEmpty { setOf(NuvioCRouletteAcclaim.ANY) }
        val tp = themePicks
        val themeGroups: List<Set<NuvioCRouletteTheme>> =
            if (NuvioCRouletteTheme.WAR in tp && tp.size > 1) listOf(setOf(NuvioCRouletteTheme.WAR), tp - NuvioCRouletteTheme.WAR) else listOf(tp)
        val out = ArrayList<NuvioCRouletteRefine>()
        for (d in ds) for (l in ls) for (a in acs) for (tg in themeGroups) {
            out += copy(
                decade = d, decades = emptySet(), length = l, lengths = emptySet(), acclaim = a, acclaims = emptySet(),
                theme = tg.singleOrNull() ?: NuvioCRouletteTheme.ANY, themes = tg,
                region = region, regions = regionPicks
            )
            if (out.size >= MAX_VARIANTS) return out
        }
        return out
    }

    /** Filters switched on (pool size isn't a filter). Shown on the Refine chip. */
    val active: Int
        get() = listOf(decadePicks.isNotEmpty(), regionPicks.isNotEmpty(),
            lengthPicks.isNotEmpty(), acclaimPicks.isNotEmpty(),
            themePicks.isNotEmpty(), audience != NuvioCRouletteAudience.ANY, status != NuvioCRouletteStatus.ANY,
            languages.isNotEmpty(), leaveOut.isNotEmpty()).count { it }

    /** [fork] round 39: the filters only (pool size kept), what a fresh visit starts from. */
    fun cleared(): NuvioCRouletteRefine = NuvioCRouletteRefine(pool = pool, tonight = tonight) // [fork] round 77: Tonight is its own chip

    /** What a raw query actually uses (switch off = round 34 behaviour). */
    fun effective(): NuvioCRouletteRefine = when {
        !com.nuvio.tv.NuvioCFeatures.ROULETTE_REFINE && !com.nuvio.tv.NuvioCFeatures.ROULETTE_POOL_SIZE -> NuvioCRouletteRefine(pool = NuvioCRoulettePool.CURATED)
        !com.nuvio.tv.NuvioCFeatures.ROULETTE_REFINE -> NuvioCRouletteRefine(pool = pool)
        !com.nuvio.tv.NuvioCFeatures.ROULETTE_POOL_SIZE -> copy(pool = NuvioCRoulettePool.CURATED)
        !com.nuvio.tv.NuvioCFeatures.ROULETTE_POPULARITY && pool == NuvioCRoulettePool.CUTS -> copy(pool = NuvioCRoulettePool.DEEP)
        else -> this
    }

    fun encode(): String = (listOf(decade.key, region.key, length.key, acclaim.key, pool.key, theme.key, audience.key, status.key) +
        // [fork] round 77: the picks, "+"-joined, after the old fields (older builds ignore them)
        listOf(decades, regions, languages, leaveOut, lengths, acclaims, themes).map { set ->
            set.joinToString("+") { v -> when (v) {
                is NuvioCRouletteDecade -> v.key; is NuvioCRouletteRegion -> v.key; is NuvioCRouletteLanguage -> v.key
                is NuvioCRouletteLeaveOut -> v.key; is NuvioCRouletteLength -> v.key; is NuvioCRouletteAcclaim -> v.key
                is NuvioCRouletteTheme -> v.key; else -> "" } }
        } + listOf(tonight.toString())).joinToString(",")

    companion object {
        const val MAX_VARIANTS = 12

        private inline fun <reified E : Enum<E>> picks(s: String?, key: (E) -> String): Set<E> =
            s?.split('+')?.mapNotNull { k -> enumValues<E>().firstOrNull { key(it) == k } }?.toSet().orEmpty()

        /** [fork] round 77: Tonight chip choices, minutes (0 = any time). */
        val TONIGHT_CHOICES = listOf(0, 90, 120, 180, 240, 360, 480)

        fun decode(s: String?): NuvioCRouletteRefine {
            val p = s?.split(',').orEmpty()
            return decodeOld(p).copy(
                decades = picks<NuvioCRouletteDecade>(p.getOrNull(8)) { it.key },
                regions = picks<NuvioCRouletteRegion>(p.getOrNull(9)) { it.key },
                languages = picks<NuvioCRouletteLanguage>(p.getOrNull(10)) { it.key },
                leaveOut = picks<NuvioCRouletteLeaveOut>(p.getOrNull(11)) { it.key },
                lengths = picks<NuvioCRouletteLength>(p.getOrNull(12)) { it.key },
                acclaims = picks<NuvioCRouletteAcclaim>(p.getOrNull(13)) { it.key },
                themes = picks<NuvioCRouletteTheme>(p.getOrNull(14)) { it.key },
                tonight = p.getOrNull(15)?.toIntOrNull()?.coerceIn(0, 24 * 60) ?: 0
            )
        }

        private fun decodeOld(p: List<String>): NuvioCRouletteRefine {
            return NuvioCRouletteRefine(
                decade = NuvioCRouletteDecade.entries.firstOrNull { it.key == p.getOrNull(0) } ?: NuvioCRouletteDecade.ANY,
                region = NuvioCRouletteRegion.entries.firstOrNull { it.key == p.getOrNull(1) } ?: NuvioCRouletteRegion.ANY,
                length = NuvioCRouletteLength.entries.firstOrNull { it.key == p.getOrNull(2) } ?: NuvioCRouletteLength.ANY,
                acclaim = NuvioCRouletteAcclaim.entries.firstOrNull { it.key == p.getOrNull(3) } ?: NuvioCRouletteAcclaim.ANY,
                pool = NuvioCRoulettePool.entries.firstOrNull { it.key == p.getOrNull(4) } ?: NuvioCRoulettePool.WIDE,
                theme = NuvioCRouletteTheme.entries.firstOrNull { it.key == p.getOrNull(5) } ?: NuvioCRouletteTheme.ANY,
                audience = NuvioCRouletteAudience.entries.firstOrNull { it.key == p.getOrNull(6) } ?: NuvioCRouletteAudience.ANY,
                status = NuvioCRouletteStatus.entries.firstOrNull { it.key == p.getOrNull(7) } ?: NuvioCRouletteStatus.ANY
            )
        }
    }
}
