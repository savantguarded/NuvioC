package com.nuvio.tv.core.nuvioc

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.MonthDay
import java.time.format.TextStyle
import java.time.temporal.ChronoUnit
import java.util.Locale

/**
 * [fork] Nuvio C round 119 CONCIERGE_ROWS_119: which subjects Concierge shows on a day. One for the season, one for the
 * moment (the weekday, payday, rain, a new month) and two from everything else, every second day one of those from Africa.
 * A subject rests seven days, the one unseen for longest comes first, and one crime (or hero) row a day is enough.
 * The list came from Watchly (MIT, see NOTICE.md) plus our own in [NuvioCConciergeThemes]. Pure, so it can be tested.
 */
object NuvioCConciergeRows119 {
    enum class Kind { SEASON, MOMENT, EVERGREEN }

    /** One TMDB question. [words] are keyword names (any counts), [wordIds] the same as ids. */
    data class Look(
        val genres: String? = null, val words: List<String> = emptyList(), val wordIds: String? = null, val without: String? = null, val countries: String? = null,
        val longer: Int? = null, val shorter: Int? = null, val sort: String = "vote_average.desc", val votes: Int, val rating: Double? = null,
        val recentDays: Int? = null, val from: String? = null, val to: String? = null, val language: String? = "en", val extra: Map<String, String> = emptyMap()
    )

    data class Spec(
        val key: String, val kind: Kind, val names: List<String>, val films: List<Look> = emptyList(), val shows: List<Look> = emptyList(),
        val from: MonthDay? = null, val to: MonthDay? = null, val groups: Set<String> = emptySet(), val floor: Double = 6.5, val minVotes: Int = 100,
        /** Only titles few have heard of. */
        val quiet: Double? = null,
        /** TMDB holds few votes for these, so the usual quality rule would empty the row. */
        val fewVotes: Boolean = false,
        /** Genres that make a profile likely to enjoy it; empty = anyone. */
        val moods: Set<String> = emptySet()
    ) {
        val id: String get() = PREFIX + key
        fun looks(show: Boolean) = if (show) shows else films
    }

    const val PREFIX = "ctx:"
    private const val REST_DAYS = 7L
    private const val WANTED = 4
    private const val SPARES = 3
    private const val PLAIN_FILMS = "99,10770"
    private const val PLAIN_SHOWS = "10763,10764,10766,10767"

    private fun own(key: String, name: String, words: String, genres: String? = null, shows: Boolean = true, films: Boolean = true, from: MonthDay? = null, to: MonthDay? = null, moods: Set<String> = emptySet(), groups: Set<String> = emptySet()) = Spec(
        key, if (from == null) Kind.EVERGREEN else Kind.SEASON, listOf(name),
        films = if (films) listOf(Look(genres = genres, wordIds = words, without = PLAIN_FILMS, votes = 200, language = null)) else emptyList(),
        shows = if (shows) listOf(Look(genres = genres, wordIds = words, without = PLAIN_SHOWS, votes = 60, language = null)) else emptyList(),
        from = from, to = to, moods = moods, groups = groups
    )

    /** Ours that say the same as one below stay out. */
    private val SAME = setOf("heists", "cons", "court", "spies", "space", "dystopia", "after", "time", "road", "survival", "islands", "noir", "school", "press", "satire", "mock", "small_town", "growing", "suburbs", "outlaws", "true", "kitchen", "music", "friends", "monsters", "haunted")
    private val CRIME = setOf("serial", "undercover", "mob", "prison", "hitmen", "missing", "conspiracy", "hostage", "detectives", "badcops", "trade", "blackmail")

    private val OURS: List<Spec> = NuvioCConciergeThemes.ALL.filter { it.id !in SAME }.map {
        own("own_" + it.id, it.title, it.words, it.genres, it.shows, it.films, moods = it.moods, groups = if (it.id in CRIME) setOf("crime") else emptySet())
    } + listOf(
        own("christmas", "Christmas films worth your evening", "207317", shows = false, from = MonthDay.of(12, 8), to = MonthDay.of(12, 26)),
        own("christmas_crime", "Christmas, but make it crime", "207317", genres = "80|53|28", shows = false, from = MonthDay.of(12, 8), to = MonthDay.of(12, 26), groups = setOf("crime")),
        own("newyear", "Before midnight strikes", "613", shows = false, from = MonthDay.of(12, 27), to = MonthDay.of(12, 31)),
        own("winter", "Snowed in", "10794|1442", shows = false, from = MonthDay.of(1, 5), to = MonthDay.of(1, 25)),
        own("moon", "The week we reached the Moon", "9882", shows = false, from = MonthDay.of(7, 18), to = MonthDay.of(7, 22)),
        own("windows_down", "Windows down, no map", "7312", shows = false, from = MonthDay.of(7, 1), to = MonthDay.of(7, 17))
    )

    private val DECADE = Spec("decade", Kind.EVERGREEN, listOf("Time machine: the {decade}s", "Back to the {decade}s", "The {decade}s revisited", "{decade}s throwback"),
        films = listOf(Look(votes = 1500, rating = 7.2)), shows = listOf(Look(votes = 400, rating = 7.3)))
    private const val FIRST_DECADE = 1970

    fun decade(day: LocalDate): Int { val all = (FIRST_DECADE..day.year / 10 * 10 step 10).toList(); return all[(day.toEpochDay() / REST_DAYS).mod(all.size.toLong()).toInt()] }

    private val WEEKDAYS = mapOf("monday" to setOf(DayOfWeek.MONDAY), "tuesday" to setOf(DayOfWeek.TUESDAY), "midweek" to setOf(DayOfWeek.WEDNESDAY), "thursday" to setOf(DayOfWeek.THURSDAY),
        "weekend" to setOf(DayOfWeek.FRIDAY, DayOfWeek.SATURDAY), "sunday" to setOf(DayOfWeek.SUNDAY))

    val ALL: List<Spec> by lazy { watchly() + OURS + DECADE }
    private val byId by lazy { ALL.associateBy { it.id } }
    fun spec(id: String): Spec? = byId[id]

    fun fits(s: Spec, day: LocalDate, rain: Boolean): Boolean {
        if (s.from != null && s.to != null) return MonthDay.from(day).let { !it.isBefore(s.from) && !it.isAfter(s.to) }
        WEEKDAYS[s.key]?.let { return day.dayOfWeek in it }
        return when (s.key) { "payday" -> day.dayOfMonth >= 25; "month_start" -> day.dayOfMonth <= 4; "rainy" -> rain; else -> true }
    }

    /** Stable for a day, different on the next. */
    private fun chance(key: String, day: LocalDate, who: String) = NuvioCConciergeEngine.dayPush(who + "row|$key", day)

    /**
     * Today's subjects in the order they are tried: the first four, then a few to stand in for one that comes up short.
     * [shown]: subject -> the last day it stood on the page. [who]: round 124, the profile, so two of them differ.
     */
    fun choose(day: LocalDate, shown: Map<String, String>, usual: List<String>, rain: Boolean, who: String = ""): List<Spec> {
        val since = day.minusDays(REST_DAYS - 1).toString()
        val top = usual.map { it.lowercase() }.take(4).toSet()
        val open = ALL.filter { s -> fits(s, day, rain) && (shown[s.key] ?: "").let { it < since || it == day.toString() } && (s.moods.isEmpty() || top.isEmpty() || s.moods.any { it in top }) }
        val out = ArrayList<Spec>()
        val crowded = HashSet<String>()
        fun take(ok: (Spec) -> Boolean): Boolean {
            val s = open.filter { it !in out && ok(it) && it.groups.none { g -> g in crowded } }.minWithOrNull(compareBy<Spec>({ s -> (shown[s.key] ?: "").takeIf { it != day.toString() } ?: "" }, { chance(it.key, day, who) })) ?: return false
            out += s; crowded += s.groups
            return true
        }
        val wide = { s: Spec -> s.kind == Kind.EVERGREEN && !s.fewVotes }
        take { it.kind == Kind.SEASON }
        take { it.kind == Kind.MOMENT }
        if (day.toEpochDay() % 2 == 0L) take { it.kind == Kind.EVERGREEN && it.fewVotes }
        while (out.size < WANTED + SPARES && take(wide)) Unit
        return out
    }

    const val ROWS_A_DAY = WANTED

    fun name(s: Spec, day: LocalDate): String = s.names[(day.toEpochDay() + s.key.hashCode()).mod(s.names.size.toLong()).toInt()]
        .replace("{weekday}", day.dayOfWeek.getDisplayName(TextStyle.FULL, Locale.ENGLISH)).replace("{decade}", decade(day).toString())

    private val NUMBERS = listOf("no", "one", "two", "three", "four", "five", "six", "seven", "eight", "nine")

    /** The small line beside the row's name. */
    fun why(id: String, day: LocalDate): String {
        val s = spec(id) ?: return ""
        val turn = { o: List<String> -> o[(day.toEpochDay() + s.key.length).mod(o.size.toLong()).toInt()] }
        return when {
            s.kind == Kind.SEASON -> {
                val left = ChronoUnit.DAYS.between(day, s.to!!.atYear(day.year)).toInt() + 1
                when (left) { 1 -> "Last night to use this excuse"; in 2..9 -> "${NUMBERS[left].replaceFirstChar { it.uppercase() }} nights left to use this excuse"; else -> "While the season lasts" }
            }
            s.key == "rainy" -> "Listen to that outside"
            s.key == "payday" -> "It is that time of the month"
            s.key == "month_start" -> "A clean start"
            s.kind == Kind.MOMENT -> if (s.key == "weekend") "Only at the weekend" else "Only on ${day.dayOfWeek.getDisplayName(TextStyle.FULL, Locale.ENGLISH)}s"
            s.fewVotes -> turn(listOf("From closer to home", "Stories you won\u2019t find in every list"))
            else -> turn(listOf("Today\u2019s subject, gone tomorrow", "One idea, told many ways", "Back in a week at the earliest"))
        }
    }

    /** TMDB's own words for [look]; [level] 1 asks for less. [ids] are the keyword ids found for its names. */
    fun query(spec: Spec, look: Look, show: Boolean, level: Int, page: Int, day: LocalDate, ids: List<Int>): Map<String, String> = buildMap {
        put("sort_by", look.sort)
        put("vote_count.gte", maxOf(look.votes / (1 + level), if (spec.fewVotes) 5 else 10).toString())
        put("vote_average.gte", (look.rating ?: spec.floor).let { if (level > 0) minOf(it, maxOf(spec.floor, it - 0.4)) else it }.toString())
        spec.quiet?.let { put("vote_count.lte", "1500") }
        look.genres?.let { put("with_genres", it) }
        look.without?.let { put("without_genres", it) }
        (look.wordIds ?: ids.joinToString("|").ifEmpty { null })?.let { put("with_keywords", it) }
        look.countries?.let { put("with_origin_country", it) }
        look.language?.let { put("with_original_language", it) }
        look.longer?.let { put("with_runtime.gte", it.toString()) }
        look.shorter?.let { put("with_runtime.lte", it.toString()) }
        val date = if (show) "first_air_date" else "primary_release_date"
        var from = look.from; var to = look.to
        look.recentDays?.let { from = day.minusDays(it.toLong()).toString(); to = day.toString() }
        if (spec.key == "decade") decade(day).let { from = "$it-01-01"; to = "${it + 9}-12-31" }
        from?.let { put("$date.gte", it) }
        to?.let { put("$date.lte", it) }
        putAll(look.extra)
        put("page", page.toString())
    }

    // ---- moods, two a day ----

    private val MOODS = listOf(listOf("gems", "short"), listOf("light", "odd"), listOf("dark", "old"), listOf("new", "best"))
    fun moods(day: LocalDate): List<String> = MOODS[day.toEpochDay().mod(MOODS.size.toLong()).toInt()]
    val ALL_MOODS: Set<String> = MOODS.flatten().toSet()

    // ---- the title a "because" row is built around ----

    /** How strongly a title asks to be one: how much you liked it, leaning gently to what you watched lately. */
    fun seedOrder(liked: List<NuvioCConciergeEngine.Signal>, used: Map<String, String>, day: LocalDate, now: Long, who: String = ""): List<NuvioCConciergeEngine.Signal> {
        val since = day.minusDays(29).toString()
        val (resting, fresh) = liked.partition { s -> used[s.key]?.let { it >= since && it != day.toString() } == true }
        fun draw(s: NuvioCConciergeEngine.Signal): Double {
            val age = ((now - s.at) / 86_400_000L).coerceAtLeast(0L)
            val weight = s.z.coerceAtLeast(0.05) * (0.5 + 0.5 / (1 + age / 365.0))
            val luck = (NuvioCConciergeEngine.dayPush(who + "seed|" + s.key, day) / 0.7 + 0.5).coerceIn(0.0001, 0.9999)
            return Math.pow(luck, 1 / weight)
        }
        return fresh.sortedByDescending(::draw) + resting.sortedBy { used[it.key] }
    }

    /** Something real ties [f] to [seed]: its people, its set, its subject, or its fans together with its genre. */
    fun tied(seed: NuvioCConciergeEngine.Fact, f: NuvioCConciergeEngine.Fact, rank: Int): Boolean {
        val people = (seed.makers.map { it.id } + seed.crew).toSet()
        if (f.makers.any { it.id in people } || f.crew.count { it in people } >= 2) return true
        if (seed.setId != null && seed.setId == f.setId) return true
        val leads = seed.cast.take(5).map { it.id }.toSet()
        if (f.cast.take(5).count { it.id in leads } >= 2) return true
        val words = f.keywords.count { it in seed.keywords }
        val a = seed.genres.map { it.lowercase() }.toSet(); val b = f.genres.map { it.lowercase() }.toSet()
        val genres = if (a.isEmpty() || b.isEmpty()) 0.0 else (a intersect b).size.toDouble() / (a union b).size
        return words >= 2 || (words == 1 && genres >= 0.34) || (rank < 12 && genres >= 0.5)
    }

    /** Whether a title stood in a row in the last 14 days, not counting today. */
    fun rests(key: String, inRows: Map<String, String>, day: LocalDate): Boolean = inRows[key]?.let { it >= day.minusDays(13).toString() && it != day.toString() } == true

    /** Titles not shown in a row for 14 days first, in their order; then the ones shown longest ago. */
    fun <T> rested(list: List<T>, inRows: Map<String, String>, day: LocalDate, key: (T) -> String): List<T> {
        val (resting, fresh) = list.partition { rests(key(it), inRows, day) }
        return fresh + resting.sortedBy { inRows[key(it)] }
    }

    // in four parts, so no function grows past what Android compiles
    private fun watchly(): List<Spec> = first() + second() + third() + fourth()

    private fun first(): List<Spec> = listOf(
        Spec("spooky", Kind.SEASON, listOf("Spooky season", "Halloween watchlist", "Fright night", "Creeping dread"), films = listOf(Look(genres = "27", votes = 800), Look(genres = "27|53|9648", words = listOf("halloween", "haunted house", "ghost", "supernatural", "slasher"), votes = 400)), shows = listOf(Look(words = listOf("horror", "supernatural", "ghost", "haunted house", "witch"), votes = 300), Look(genres = "9648,10765", votes = 300)), from = MonthDay.of(10, 1), to = MonthDay.of(11, 1), groups = setOf("crime")),
        Spec("spooky_gentle", Kind.SEASON, listOf("Spooky, not scary", "Friendly frights", "Scary lite", "Halloween for the whole family"), films = listOf(Look(genres = "10751|16|35|14", words = listOf("halloween", "witch", "ghost", "monster", "haunted house"), without = "27", votes = 300)), shows = listOf(Look(genres = "10751|16|35|10765|10762", words = listOf("halloween", "witch", "ghost", "monster", "haunted house"), votes = 150)), from = MonthDay.of(10, 1), to = MonthDay.of(11, 1)),
        Spec("holiday", Kind.SEASON, listOf("Holiday season", "Festive season", "Holiday watchlist", "Cosy Christmas picks"), films = listOf(Look(words = listOf("christmas", "christmas tree", "santa claus", "holiday", "winter"), votes = 200)), shows = listOf(Look(words = listOf("christmas", "christmas tree", "santa claus", "holiday", "winter"), votes = 100)), from = MonthDay.of(12, 1), to = MonthDay.of(12, 31)),
        Spec("valentines", Kind.SEASON, listOf("Valentine’s picks", "Love is in the air", "Date night picks", "Hearts and flowers"), films = listOf(Look(genres = "10749", votes = 800), Look(genres = "35|18", words = listOf("valentine's day", "love", "romance"), votes = 500)), shows = listOf(Look(genres = "18|35", words = listOf("romance", "love", "relationship"), votes = 300)), from = MonthDay.of(2, 1), to = MonthDay.of(2, 14)),
        Spec("awards", Kind.SEASON, listOf("Awards season", "Awards contenders", "Prestige picks", "The ones everyone is talking about"), films = listOf(Look(genres = "18|36|10752|10402|53", votes = 1000, rating = 7.2, recentDays = 540)), shows = listOf(Look(genres = "18|10768|80|9648", votes = 400, rating = 7.4, recentDays = 540)), from = MonthDay.of(1, 1), to = MonthDay.of(3, 15), floor = 7.0),
        Spec("summer", Kind.SEASON, listOf("Summer blockbusters", "Big summer movies", "Popcorn season", "Summer hits"), films = listOf(Look(genres = "28|12|878", sort = "revenue.desc", votes = 2000, recentDays = 2190)), shows = listOf(Look(genres = "10759|10765", sort = "popularity.desc", votes = 1000, rating = 7.0, recentDays = 2190)), from = MonthDay.of(6, 1), to = MonthDay.of(8, 31)),
        Spec("african", Kind.SEASON, listOf("African stories", "Stories from Africa", "Across the continent", "Africa on screen"), films = listOf(Look(countries = "NG|GH|ZA|KE|EG|MA|SN|TZ|UG|CI|CM|DZ|TN|ET", sort = "popularity.desc", votes = 30, language = null)), shows = listOf(Look(countries = "NG|GH|ZA|KE|EG|MA|SN|TZ|UG|CI|CM|DZ|TN|ET", sort = "popularity.desc", votes = 30, language = null)), from = MonthDay.of(10, 1), to = MonthDay.of(10, 31), minVotes = 15, fewVotes = true),
        Spec("weekend", Kind.MOMENT, listOf("{weekday} night", "{weekday} night in", "Your {weekday} night", "{weekday} night watch"), films = listOf(Look(genres = "28|35|12", longer = 90, shorter = 135, sort = "popularity.desc", votes = 1500, rating = 6.8)), shows = listOf(Look(genres = "35|10759|80", sort = "popularity.desc", votes = 800, rating = 7.0))),
        Spec("sunday", Kind.MOMENT, listOf("Sunday slow", "Slow Sunday", "Lazy Sunday", "Sunday afternoon watch"), films = listOf(Look(genres = "18|10749|10402|36", longer = 100, votes = 1000, rating = 7.2)), shows = listOf(Look(genres = "18", votes = 500, rating = 7.5))),
        Spec("rainy", Kind.MOMENT, listOf("Rainy day comfort", "Rainy day picks", "Cosy rain day", "Stay in, it’s pouring"), films = listOf(Look(genres = "35|10749|18", shorter = 125, votes = 1000, rating = 7.0)), shows = listOf(Look(genres = "35|18", votes = 500, rating = 7.3))),
        Spec("late_night", Kind.EVERGREEN, listOf("Late night watch", "After midnight", "Can’t sleep?", "One more before bed"), films = listOf(Look(genres = "53|9648|35|878", longer = 70, shorter = 100, votes = 800, rating = 6.8)), shows = listOf(Look(genres = "35|80|9648", shorter = 35, votes = 500, rating = 7.0))),
        Spec("short_binges", Kind.EVERGREEN, listOf("Short binges", "Quick binges", "Binge in a weekend", "Minis worth watching"), shows = listOf(Look(votes = 200, rating = 7.0, extra = mapOf("with_type" to "2")))),
        Spec("monday", Kind.MOMENT, listOf("Monday motivation", "Monday boost", "Start the week strong", "Monday fuel"), films = listOf(Look(words = listOf("underdog", "sports", "inspirational", "triumph"), votes = 400, rating = 7.0), Look(genres = "18", words = listOf("underdog", "coach"), votes = 300, rating = 7.2)), shows = listOf(Look(words = listOf("underdog", "sports", "inspirational"), votes = 150, rating = 7.3))),
        Spec("midweek", Kind.MOMENT, listOf("Midweek pick-me-up", "Midweek lift", "Hump day laughs", "Wednesday pick-me-up"), films = listOf(Look(genres = "35", shorter = 110, votes = 1000, rating = 7.0)), shows = listOf(Look(genres = "35", shorter = 35, votes = 400, rating = 7.5))),
        Spec("thursday", Kind.MOMENT, listOf("Thursday thrills", "Thursday suspense", "Nearly Friday thrills", "Thursday night tension"), films = listOf(Look(genres = "53|9648|80", votes = 1000, rating = 7.0)), shows = listOf(Look(genres = "80|9648", votes = 500, rating = 7.5)), groups = setOf("crime")),
        Spec("payday", Kind.MOMENT, listOf("Payday treat", "Treat yourself", "Payday watchlist", "You earned this"), films = listOf(Look(genres = "28|12|878|14", sort = "popularity.desc", votes = 2000, rating = 6.8, recentDays = 2190)), shows = listOf(Look(genres = "10759|10765", sort = "popularity.desc", votes = 800, rating = 7.2, recentDays = 2190))),
        Spec("back_to_school", Kind.SEASON, listOf("Back to school", "Back in class", "School days", "Term time"), films = listOf(Look(genres = "35|18|10749", words = listOf("high school", "teacher", "college"), votes = 400)), shows = listOf(Look(words = listOf("high school", "teacher", "college"), votes = 200)), from = MonthDay.of(8, 25), to = MonthDay.of(9, 20)),
        Spec("detty_december", Kind.SEASON, listOf("Detty December", "December in Lagos", "Detty December vibes", "December to remember"), films = listOf(Look(genres = "35|10402|10749", votes = 500, rating = 6.8)), shows = listOf(Look(genres = "35", votes = 200, rating = 7.2)), from = MonthDay.of(12, 10), to = MonthDay.of(12, 31)),
        Spec("mind_benders", Kind.EVERGREEN, listOf("Mind benders", "Brain twisters", "Wait, what?", "Mind-bending stories"), films = listOf(Look(words = listOf("twist ending", "nonlinear timeline", "time loop", "parallel universe", "dream"), votes = 800, rating = 7.2)), shows = listOf(Look(words = listOf("twist ending", "time travel", "parallel universe", "mystery"), votes = 200, rating = 7.4))),
        Spec("true_stories", Kind.EVERGREEN, listOf("True stories", "Based on real life", "Real events, real people", "Truth on screen"), films = listOf(Look(words = listOf("based on true story", "biography", "true crime"), votes = 800, rating = 7.2)), shows = listOf(Look(words = listOf("based on true story", "true crime"), votes = 200, rating = 7.3)), groups = setOf("crime")),
        Spec("feel_good", Kind.EVERGREEN, listOf("Feel-good favourites", "Feel-good picks", "Smiles guaranteed", "Pure good vibes"), films = listOf(Look(genres = "35|10751|10749", shorter = 120, votes = 800, rating = 7.0)), shows = listOf(Look(genres = "35|10751", votes = 300, rating = 7.3))),
        Spec("heists", Kind.EVERGREEN, listOf("Heists and cons", "Capers and heists", "The big score", "Pulling off the job"), films = listOf(Look(words = listOf("heist", "con artist", "robbery"), votes = 500, rating = 6.9)), shows = listOf(Look(words = listOf("heist", "con artist", "robbery"), votes = 150, rating = 7.2)), groups = setOf("crime")),
        Spec("classics", Kind.EVERGREEN, listOf("Certified classics", "Timeless classics", "Classics worth another look", "The greats"), films = listOf(Look(votes = 4000, rating = 7.8, from = "1950-01-01", to = "2005-12-31"))),
        Spec("finished_series", Kind.EVERGREEN, listOf("Finished and worth the binge", "Complete series to binge", "Whole story, start to finish", "Binge-ready series"), shows = listOf(Look(votes = 1000, rating = 8.0, extra = mapOf("with_status" to "3")))),
        Spec("short_and_sweet", Kind.EVERGREEN, listOf("Short and sweet", "Quick movie night", "Home before bedtime", "Ninety minutes or less"), films = listOf(Look(longer = 60, shorter = 95, votes = 800, rating = 7.0))),
        Spec("epics", Kind.EVERGREEN, listOf("Epics worth the time", "Big epics", "Settle in for these", "Clear your evening"), films = listOf(Look(longer = 150, votes = 2000, rating = 7.6))),
        Spec("animation_grown_up", Kind.EVERGREEN, listOf("Animation beyond kids", "Adult animation", "Animation for grown-ups", "Cartoons after bedtime"), films = listOf(Look(genres = "16", without = "10751", votes = 800, rating = 7.4)), shows = listOf(Look(genres = "16", without = "10751|10762", votes = 300, rating = 7.6))),
        Spec("documentaries", Kind.EVERGREEN, listOf("Docs worth your time", "Real stories, great docs", "Docs that stay with you", "Documentary night"), films = listOf(Look(genres = "99", votes = 300, rating = 7.3)), shows = listOf(Look(genres = "99", votes = 150, rating = 7.5))),
        Spec("sci_fi", Kind.EVERGREEN, listOf("Sci-fi to stay up for", "Sci-fi night", "Futures and other worlds", "Science fiction worth staying up for"), films = listOf(Look(genres = "878", votes = 1500, rating = 7.2)), shows = listOf(Look(genres = "10765", votes = 600, rating = 7.4))),
        Spec("crime", Kind.EVERGREEN, listOf("Crime and consequence", "Crime night", "Wrong side of the law", "Crime stories done well"), films = listOf(Look(genres = "80", votes = 1000, rating = 7.2)), shows = listOf(Look(genres = "80", votes = 500, rating = 7.5)), groups = setOf("crime")),
        Spec("fresh", Kind.EVERGREEN, listOf("New and worth it", "Fresh and good", "New releases worth your time", "Just in and worth it"), films = listOf(Look(sort = "popularity.desc", votes = 200, rating = 7.0, recentDays = 150)), shows = listOf(Look(sort = "popularity.desc", votes = 100, rating = 7.3, recentDays = 150))),
        Spec("made_in_nigeria", Kind.EVERGREEN, listOf("Made in Nigeria", "Naija picks", "Nollywood and more", "Home-grown stories"), films = listOf(Look(countries = "NG", sort = "popularity.desc", votes = 10, language = null)), shows = listOf(Look(countries = "NG", sort = "popularity.desc", votes = 5, language = null)), floor = 6.0, minVotes = 5, fewVotes = true),
        Spec("cozy_night", Kind.EVERGREEN, listOf("Cosy night in", "Blanket and snacks", "Nothing heavy tonight"), films = listOf(Look(genres = "35|10749|10751", shorter = 115, votes = 800, rating = 7.0)), shows = listOf(Look(genres = "35|10751", votes = 300, rating = 7.3))),
        Spec("adrenaline", Kind.EVERGREEN, listOf("Adrenaline rush", "Heart-racing picks", "Hold onto your seat"), films = listOf(Look(genres = "28|53", votes = 1500, rating = 7.0)), shows = listOf(Look(genres = "10759|80", votes = 500, rating = 7.4))),
        Spec("slow_burns", Kind.EVERGREEN, listOf("Slow burns", "Worth the patience", "Let it simmer"), films = listOf(Look(genres = "18|53|9648", longer = 110, votes = 1000, rating = 7.4)), shows = listOf(Look(genres = "18|9648", votes = 400, rating = 7.6)))
    )

    private fun second(): List<Spec> = listOf(
        Spec("date_night", Kind.EVERGREEN, listOf("Date night", "Dinner and a movie", "Something for two"), films = listOf(Look(genres = "10749|35", longer = 90, shorter = 125, votes = 1000, rating = 7.0)), shows = listOf(Look(genres = "18|35", words = listOf("romance", "relationship"), votes = 300, rating = 7.3))),
        Spec("family_night", Kind.EVERGREEN, listOf("Family movie night", "Everyone on the couch", "Fun for all ages"), films = listOf(Look(genres = "10751|16|12", votes = 1500, rating = 7.0)), shows = listOf(Look(genres = "10751|16", votes = 400, rating = 7.4))),
        Spec("big_laughs", Kind.EVERGREEN, listOf("Big laughs", "Proper funny", "Cry-laughing material"), films = listOf(Look(genres = "35", votes = 1500, rating = 7.0)), shows = listOf(Look(genres = "35", votes = 500, rating = 7.6))),
        Spec("tearjerkers", Kind.EVERGREEN, listOf("Tearjerkers", "Bring tissues", "Heavy on the feels"), films = listOf(Look(genres = "18|10749", words = listOf("grief", "terminal illness", "loss of loved one"), votes = 800, rating = 7.3)), shows = listOf(Look(genres = "18", words = listOf("grief", "terminal illness", "loss of loved one"), votes = 200, rating = 7.5))),
        Spec("true_crime", Kind.EVERGREEN, listOf("True crime files", "Real cases, real fallout", "Crimes that happened"), films = listOf(Look(genres = "99,80", votes = 150, rating = 7.0)), shows = listOf(Look(genres = "99,80", votes = 100, rating = 7.2)), groups = setOf("crime")),
        Spec("great_pretenders", Kind.EVERGREEN, listOf("Great pretenders", "Fakers and frauds", "Nothing but a con"), films = listOf(Look(words = listOf("con artist", "impostor", "fraud", "scam"), votes = 400, rating = 6.9)), shows = listOf(Look(words = listOf("con artist", "impostor", "fraud", "scam"), votes = 150, rating = 7.2)), groups = setOf("crime")),
        Spec("spy_games", Kind.EVERGREEN, listOf("Spy games", "Cloak and dagger", "Secret agents at work"), films = listOf(Look(words = listOf("spy", "secret agent", "espionage", "double agent"), votes = 500, rating = 6.9)), shows = listOf(Look(words = listOf("spy", "secret agent", "espionage", "double agent"), votes = 150, rating = 7.2)), groups = setOf("crime")),
        Spec("courtroom", Kind.EVERGREEN, listOf("Courtroom drama", "Order in the court", "Your honour"), films = listOf(Look(words = listOf("courtroom", "lawyer", "trial"), votes = 500, rating = 7.0)), shows = listOf(Look(words = listOf("courtroom", "lawyer", "trial"), votes = 150, rating = 7.3)), groups = setOf("crime")),
        Spec("hospital", Kind.EVERGREEN, listOf("Code blue", "Doctors and drama", "Life in the ward"), films = listOf(Look(words = listOf("hospital", "doctor", "surgeon", "nurse"), votes = 400, rating = 7.0)), shows = listOf(Look(words = listOf("hospital", "doctor", "surgeon", "nurse"), votes = 200, rating = 7.3))),
        Spec("power_games", Kind.EVERGREEN, listOf("Power corrupts", "Corridors of power", "Politics behind closed doors"), films = listOf(Look(words = listOf("politics", "political corruption", "president", "election"), votes = 500, rating = 7.0)), shows = listOf(Look(words = listOf("politics", "political corruption", "president", "election"), votes = 200, rating = 7.4))),
        Spec("newsroom", Kind.EVERGREEN, listOf("Stop the presses", "Chasing the story", "Newsroom drama"), films = listOf(Look(words = listOf("journalist", "journalism", "newspaper", "reporter"), votes = 300, rating = 7.0)), shows = listOf(Look(words = listOf("journalist", "journalism", "newspaper", "reporter"), votes = 100, rating = 7.3))),
        Spec("war_stories", Kind.EVERGREEN, listOf("Under fire", "War stories", "Courage on the front line"), films = listOf(Look(genres = "10752", votes = 1000, rating = 7.3)), shows = listOf(Look(genres = "10768", votes = 300, rating = 7.5))),
        Spec("westerns", Kind.EVERGREEN, listOf("Saddle up", "Dust, guns and gold", "Riders and outlaws"), films = listOf(Look(genres = "37", votes = 500, rating = 7.2)), shows = listOf(Look(genres = "37", votes = 100, rating = 7.3))),
        Spec("sing_along", Kind.EVERGREEN, listOf("Sing along", "Big musical numbers", "Showstoppers"), films = listOf(Look(genres = "10402", words = listOf("musical"), votes = 500, rating = 7.0)), shows = listOf(Look(words = listOf("musical", "music"), votes = 100, rating = 7.3))),
        Spec("game_on", Kind.EVERGREEN, listOf("Game on", "Sports dramas", "Underdogs and champions"), films = listOf(Look(words = listOf("sports", "boxing", "coach", "underdog"), votes = 500, rating = 7.0)), shows = listOf(Look(words = listOf("sports", "boxing", "coach", "underdog"), votes = 100, rating = 7.3))),
        Spec("beyond_earth", Kind.EVERGREEN, listOf("Beyond Earth", "To the stars", "Out in space"), films = listOf(Look(words = listOf("space", "astronaut", "space travel", "spaceship"), votes = 800, rating = 7.0)), shows = listOf(Look(words = listOf("space", "astronaut", "space travel", "spaceship"), votes = 200, rating = 7.3))),
        Spec("end_times", Kind.EVERGREEN, listOf("The end of the world", "Last ones standing", "After the collapse"), films = listOf(Look(words = listOf("post-apocalyptic future", "apocalypse", "end of the world", "dystopia"), votes = 600, rating = 6.9)), shows = listOf(Look(words = listOf("post-apocalyptic future", "apocalypse", "end of the world", "dystopia"), votes = 200, rating = 7.3))),
        Spec("time_twists", Kind.EVERGREEN, listOf("Time twisters", "Rewind and fast-forward", "Timelines gone wrong"), films = listOf(Look(words = listOf("time travel", "time loop", "time machine"), votes = 500, rating = 7.0)), shows = listOf(Look(words = listOf("time travel", "time loop", "time machine"), votes = 150, rating = 7.3))),
        Spec("heroes", Kind.EVERGREEN, listOf("Heroes and villains", "Capes, masks and mayhem", "Super powered"), films = listOf(Look(words = listOf("superhero", "supervillain", "superpower"), votes = 1500, rating = 6.8)), shows = listOf(Look(words = listOf("superhero", "supervillain", "superpower"), votes = 400, rating = 7.2)), groups = setOf("heroes")),
        Spec("quests", Kind.EVERGREEN, listOf("Quests and kingdoms", "Dragons and wizards", "Fantasy worth the journey"), films = listOf(Look(words = listOf("dragon", "wizard", "magic", "sword and sorcery", "quest"), votes = 800, rating = 6.9)), shows = listOf(Look(words = listOf("dragon", "wizard", "magic", "sword and sorcery", "quest"), votes = 300, rating = 7.3)), groups = setOf("heroes")),
        Spec("creature_features", Kind.EVERGREEN, listOf("Creature features", "Things with teeth", "Monster mash"), films = listOf(Look(words = listOf("monster", "giant monster", "creature", "kaiju"), votes = 400, rating = 6.3)), shows = listOf(Look(words = listOf("monster", "giant monster", "creature", "kaiju"), votes = 100, rating = 7.0)), floor = 6.2),
        Spec("bump_in_the_night", Kind.EVERGREEN, listOf("Things that go bump", "Haunted and hunted", "Don’t turn off the lights"), films = listOf(Look(words = listOf("ghost", "haunted house", "possession", "exorcism"), votes = 500, rating = 6.4)), shows = listOf(Look(words = listOf("ghost", "haunted house", "possession", "exorcism"), votes = 150, rating = 7.0)), floor = 6.3),
        Spec("slashers", Kind.EVERGREEN, listOf("Slashers and final girls", "Masked killers", "Stalk and slash"), films = listOf(Look(words = listOf("slasher", "serial killer"), votes = 400, rating = 6.2)), groups = setOf("crime"), floor = 6.1),
        Spec("head_games", Kind.EVERGREEN, listOf("Messing with your head", "Mind games", "Is it real?"), films = listOf(Look(words = listOf("psychological thriller", "paranoia", "unreliable narrator", "gaslighting"), votes = 500, rating = 6.8)), shows = listOf(Look(words = listOf("psychological thriller", "paranoia", "unreliable narrator", "gaslighting"), votes = 150, rating = 7.2))),
        Spec("survival", Kind.EVERGREEN, listOf("Survival stories", "Fight to survive", "Stranded"), films = listOf(Look(words = listOf("survival", "stranded", "shipwreck", "wilderness"), votes = 500, rating = 6.8)), shows = listOf(Look(words = listOf("survival", "stranded", "shipwreck", "wilderness"), votes = 150, rating = 7.2))),
        Spec("disaster_zone", Kind.EVERGREEN, listOf("Disaster zone", "When it all goes wrong", "Nature strikes back"), films = listOf(Look(words = listOf("natural disaster", "earthquake", "volcano", "tsunami", "flood", "asteroid"), votes = 300, rating = 6.5)), shows = listOf(Look(words = listOf("natural disaster", "earthquake", "volcano", "tsunami", "flood", "asteroid"), votes = 100, rating = 7.0))),
        Spec("road_trips", Kind.EVERGREEN, listOf("On the road", "Hit the road", "Road trip rides"), films = listOf(Look(words = listOf("road trip", "road movie"), votes = 500, rating = 6.9)), shows = listOf(Look(words = listOf("road trip", "road movie"), votes = 100, rating = 7.2))),
        Spec("growing_up", Kind.EVERGREEN, listOf("Growing up", "Growing pains", "The awkward years"), films = listOf(Look(words = listOf("coming of age", "first love"), votes = 600, rating = 7.0)), shows = listOf(Look(words = listOf("coming of age", "first love"), votes = 200, rating = 7.3))),
        Spec("rom_coms", Kind.EVERGREEN, listOf("Rom-com comfort", "Meet-cutes and mix-ups", "Laughing and falling in love"), films = listOf(Look(genres = "35,10749", votes = 1200, rating = 6.8)), shows = listOf(Look(genres = "35", words = listOf("romance", "love"), votes = 300, rating = 7.3))),
        Spec("love_stories", Kind.EVERGREEN, listOf("Love stories that last", "Swoon-worthy romance", "For the hopeless romantics"), films = listOf(Look(genres = "10749,18", votes = 1000, rating = 7.3)), shows = listOf(Look(genres = "18", words = listOf("romance", "love"), votes = 300, rating = 7.5))),
        Spec("best_friends", Kind.EVERGREEN, listOf("Best friends forever", "Partners in crime", "Ride or die"), films = listOf(Look(words = listOf("buddy comedy", "best friend", "buddy cop", "bromance"), votes = 600, rating = 6.8)), shows = listOf(Look(words = listOf("buddy comedy", "best friend", "buddy cop", "bromance"), votes = 150, rating = 7.2))),
        Spec("family_secrets", Kind.EVERGREEN, listOf("Family secrets", "Skeletons in the closet", "Family drama"), films = listOf(Look(words = listOf("family secrets", "dysfunctional family", "inheritance", "family reunion"), votes = 300, rating = 7.0)), shows = listOf(Look(words = listOf("family secrets", "dysfunctional family", "inheritance", "family reunion"), votes = 200, rating = 7.3))),
        Spec("small_town_mysteries", Kind.EVERGREEN, listOf("Welcome to nowhere", "Small town, big secrets", "Everybody knows everybody"), films = listOf(Look(genres = "9648|18|53", words = listOf("small town"), votes = 400, rating = 6.8)), shows = listOf(Look(genres = "9648|18|80", words = listOf("small town"), votes = 150, rating = 7.3)), groups = setOf("crime")),
        Spec("island_getaways", Kind.EVERGREEN, listOf("Island getaways", "Paradise found", "Stranded in paradise"), films = listOf(Look(words = listOf("island", "tropical island", "beach"), votes = 400, rating = 6.5)), shows = listOf(Look(words = listOf("island", "tropical island", "beach"), votes = 100, rating = 7.0))),
        Spec("city_lights", Kind.EVERGREEN, listOf("City lights", "Big city stories", "Streets worth walking"), films = listOf(Look(genres = "18|10749|35", words = listOf("new york city", "paris, france", "london, england"), votes = 800, rating = 7.0)), shows = listOf(Look(genres = "18|10749|35", words = listOf("new york city", "paris, france", "london, england"), votes = 300, rating = 7.3)))
    )

    private fun third(): List<Spec> = listOf(
        Spec("food_on_screen", Kind.EVERGREEN, listOf("Food on screen", "Hungry yet?", "Chefs and kitchens"), films = listOf(Look(words = listOf("chef", "restaurant", "cooking", "food"), votes = 200, rating = 6.8)), shows = listOf(Look(words = listOf("chef", "restaurant", "cooking", "food"), votes = 100, rating = 7.3))),
        Spec("behind_the_music", Kind.EVERGREEN, listOf("Behind the music", "Beats and rhymes", "Life on stage"), films = listOf(Look(words = listOf("rapper", "hip-hop", "musician", "singer", "band"), votes = 200, rating = 6.8)), shows = listOf(Look(words = listOf("rapper", "hip-hop", "musician", "singer", "band"), votes = 100, rating = 7.2))),
        Spec("showbiz", Kind.EVERGREEN, listOf("Lights, camera, drama", "Behind the silver screen", "Hollywood on Hollywood"), films = listOf(Look(words = listOf("hollywood", "film industry", "actor", "theater"), votes = 300, rating = 7.0)), shows = listOf(Look(words = listOf("hollywood", "film industry", "actor", "theater"), votes = 100, rating = 7.3))),
        Spec("laugh_if_you_dare", Kind.EVERGREEN, listOf("Laugh if you dare", "Dark humour", "Funny but twisted"), films = listOf(Look(words = listOf("dark comedy", "black comedy", "satire", "mockumentary"), votes = 500, rating = 7.0)), shows = listOf(Look(words = listOf("dark comedy", "black comedy", "satire", "mockumentary"), votes = 150, rating = 7.4))),
        Spec("mockumentaries", Kind.EVERGREEN, listOf("Fake docs, real laughs", "Mockumentaries", "Deadpan docs"), films = listOf(Look(words = listOf("mockumentary"), votes = 100, rating = 7.0)), shows = listOf(Look(words = listOf("mockumentary"), votes = 100, rating = 7.3))),
        Spec("stand_up", Kind.EVERGREEN, listOf("Stand-up specials", "Comics on stage", "Mic drop"), films = listOf(Look(words = listOf("stand-up comedy"), votes = 100, rating = 6.8))),
        Spec("biopics", Kind.EVERGREEN, listOf("Real lives", "Biopics worth watching", "Life stories"), films = listOf(Look(genres = "18", words = listOf("biography"), votes = 800, rating = 7.2)), shows = listOf(Look(words = listOf("biography"), votes = 100, rating = 7.4))),
        Spec("history_alive", Kind.EVERGREEN, listOf("History comes alive", "Stories from the past", "Look back in time"), films = listOf(Look(genres = "36", votes = 800, rating = 7.2)), shows = listOf(Look(words = listOf("period drama", "history"), votes = 150, rating = 7.4))),
        Spec("ancient_worlds", Kind.EVERGREEN, listOf("Ancient worlds", "Swords and sandals", "Rome, Greece and beyond"), films = listOf(Look(words = listOf("ancient rome", "ancient greece", "gladiator", "egypt"), votes = 500, rating = 6.8)), shows = listOf(Look(words = listOf("ancient rome", "ancient greece", "gladiator", "egypt"), votes = 150, rating = 7.2))),
        Spec("knights_and_kings", Kind.EVERGREEN, listOf("Knights and kings", "Crowns and castles", "Age of chivalry"), films = listOf(Look(words = listOf("knight", "medieval", "viking", "king"), votes = 400, rating = 6.6)), shows = listOf(Look(words = listOf("knight", "medieval", "viking", "king"), votes = 150, rating = 7.2))),
        Spec("high_seas", Kind.EVERGREEN, listOf("High seas", "Pirates and plunder", "Sailing into trouble"), films = listOf(Look(words = listOf("pirate", "shipwreck", "sailor"), votes = 400, rating = 6.5)), shows = listOf(Look(words = listOf("pirate", "shipwreck", "sailor"), votes = 100, rating = 7.0))),
        Spec("noir_nights", Kind.EVERGREEN, listOf("Neo-noir nights", "Shadows and smoke", "Dark streets, darker secrets"), films = listOf(Look(words = listOf("film noir", "neo-noir", "femme fatale", "private detective"), votes = 300, rating = 7.0)), shows = listOf(Look(words = listOf("film noir", "neo-noir", "femme fatale", "private detective"), votes = 100, rating = 7.2)), groups = setOf("crime")),
        Spec("cult_favourites", Kind.EVERGREEN, listOf("Cult favourites", "Cult classics", "Midnight movie picks"), films = listOf(Look(words = listOf("cult film"), votes = 500, rating = 6.8))),
        Spec("recent_greats", Kind.EVERGREEN, listOf("Recent greats", "Modern must-watches", "The best of the last few years"), films = listOf(Look(votes = 2500, rating = 7.6, recentDays = 2190)), shows = listOf(Look(votes = 1000, rating = 8.0, recentDays = 2190))),
        Spec("sitcoms", Kind.EVERGREEN, listOf("Sitcom comfort", "Laugh-track favourites", "Easy watching"), shows = listOf(Look(words = listOf("sitcom"), votes = 200, rating = 7.3))),
        Spec("animated_adventures", Kind.EVERGREEN, listOf("Animation for everyone", "Animated adventures", "Drawn together"), films = listOf(Look(genres = "16,10751", votes = 1500, rating = 7.2)), shows = listOf(Look(genres = "16,10751", votes = 400, rating = 7.4))),
        Spec("wild_planet", Kind.EVERGREEN, listOf("Wild planet", "Nature and wild places", "The natural world"), films = listOf(Look(genres = "99", words = listOf("nature", "wildlife", "ocean"), votes = 150, rating = 7.3)), shows = listOf(Look(genres = "99", words = listOf("nature", "wildlife", "ocean"), votes = 100, rating = 7.6))),
        Spec("curious_minds", Kind.EVERGREEN, listOf("Docs for curious minds", "Big ideas", "Science and society"), films = listOf(Look(genres = "99", words = listOf("science", "technology", "universe"), votes = 150, rating = 7.2)), shows = listOf(Look(genres = "99", words = listOf("science", "technology", "universe"), votes = 100, rating = 7.5))),
        Spec("music_docs", Kind.EVERGREEN, listOf("Music docs", "The story behind the songs", "Backstage passes"), films = listOf(Look(genres = "99,10402", votes = 100, rating = 7.2))),
        Spec("sports_docs", Kind.EVERGREEN, listOf("Sports docs", "Behind the game", "The real story of the sport"), films = listOf(Look(genres = "99", words = listOf("sports", "football (soccer)", "basketball", "boxing"), votes = 100, rating = 7.2)), shows = listOf(Look(genres = "99", words = listOf("sports", "football (soccer)", "basketball", "boxing"), votes = 100, rating = 7.4))),
        Spec("whodunits", Kind.EVERGREEN, listOf("Whodunits", "Who did it?", "Murder, mystery and misdirection"), films = listOf(Look(genres = "9648", votes = 800, rating = 7.0)), shows = listOf(Look(genres = "9648", votes = 300, rating = 7.4)), groups = setOf("crime")),
        Spec("quick_laughs", Kind.EVERGREEN, listOf("Quick laughs", "Short episodes, big laughs", "Under 25 minutes"), shows = listOf(Look(genres = "35", shorter = 25, votes = 300, rating = 7.3))),
        Spec("weird_and_wonderful", Kind.EVERGREEN, listOf("Weird and wonderful", "Strange but good", "Off the beaten path"), films = listOf(Look(words = listOf("surrealism", "absurdism"), votes = 300, rating = 7.0)), shows = listOf(Look(words = listOf("surrealism", "absurdism"), votes = 100, rating = 7.3))),
        Spec("pets_and_pals", Kind.EVERGREEN, listOf("Pets and pals", "Animal companions", "Good dogs and good cats"), films = listOf(Look(words = listOf("dog", "cat", "horse", "pet"), votes = 800, rating = 6.8)), shows = listOf(Look(words = listOf("dog", "cat", "horse", "pet"), votes = 100, rating = 7.2))),
        Spec("teen_dramas", Kind.EVERGREEN, listOf("Teen dramas", "Growing up messy", "High school, higher stakes"), films = listOf(Look(genres = "18", words = listOf("teenager", "high school"), votes = 600, rating = 7.0)), shows = listOf(Look(genres = "18", words = listOf("teenager", "high school"), votes = 300, rating = 7.3))),
        Spec("cyberpunk", Kind.EVERGREEN, listOf("Neon and chrome", "Cyberpunk futures", "High tech, low life"), films = listOf(Look(words = listOf("cyberpunk", "android", "virtual reality", "artificial intelligence (a.i.)"), votes = 500, rating = 6.8)), shows = listOf(Look(words = listOf("cyberpunk", "android", "virtual reality", "artificial intelligence (a.i.)"), votes = 150, rating = 7.3))),
        Spec("nollywood_thrillers", Kind.EVERGREEN, listOf("Nollywood thrillers", "Naija suspense", "Nigerian crime and mystery"), films = listOf(Look(genres = "53|80|9648", countries = "NG", sort = "popularity.desc", votes = 10, language = null)), shows = listOf(Look(genres = "80|9648|18", countries = "NG", sort = "popularity.desc", votes = 5, language = null)), groups = setOf("crime"), floor = 6.0, minVotes = 5, fewVotes = true),
        Spec("nollywood_comedy", Kind.EVERGREEN, listOf("Nollywood comedy", "Naija laughs", "Funny from Nigeria"), films = listOf(Look(genres = "35", countries = "NG", sort = "popularity.desc", votes = 10, language = null)), shows = listOf(Look(genres = "35", countries = "NG", sort = "popularity.desc", votes = 5, language = null)), floor = 6.0, minVotes = 5, fewVotes = true),
        Spec("nollywood_love", Kind.EVERGREEN, listOf("Nollywood love stories", "Naija romance", "Love, Lagos style"), films = listOf(Look(genres = "10749|18", countries = "NG", sort = "popularity.desc", votes = 10, language = null)), shows = listOf(Look(genres = "18", countries = "NG", sort = "popularity.desc", votes = 5, language = null)), floor = 6.0, minVotes = 5, fewVotes = true),
        Spec("nollywood_action", Kind.EVERGREEN, listOf("Action and epics from Nigeria", "Naija action and adventure", "Big Nigerian productions"), films = listOf(Look(genres = "28|12|14|878", countries = "NG", sort = "popularity.desc", votes = 10, language = null)), shows = listOf(Look(genres = "10759|10765", countries = "NG", sort = "popularity.desc", votes = 5, language = null)), floor = 6.0, minVotes = 5, fewVotes = true),
        Spec("ghana_stories", Kind.EVERGREEN, listOf("Ghana stories", "Made in Ghana", "Ghollywood picks"), films = listOf(Look(countries = "GH", sort = "popularity.desc", votes = 10, language = null)), shows = listOf(Look(countries = "GH", sort = "popularity.desc", votes = 5, language = null)), floor = 6.0, minVotes = 5, fewVotes = true),
        Spec("south_africa_stories", Kind.EVERGREEN, listOf("South African stories", "Mzansi on screen", "Made in South Africa"), films = listOf(Look(countries = "ZA", sort = "popularity.desc", votes = 10, language = null)), shows = listOf(Look(countries = "ZA", sort = "popularity.desc", votes = 5, language = null)), floor = 6.0, minVotes = 5, fewVotes = true),
        Spec("east_africa_stories", Kind.EVERGREEN, listOf("East African stories", "Made in East Africa", "Nairobi, Dar and Addis"), films = listOf(Look(countries = "KE|TZ|UG|ET", sort = "popularity.desc", votes = 10, language = null)), shows = listOf(Look(countries = "KE|TZ|UG|ET", sort = "popularity.desc", votes = 5, language = null)), floor = 6.0, minVotes = 5, fewVotes = true),
        Spec("north_africa_cinema", Kind.EVERGREEN, listOf("North African cinema", "Cairo to Casablanca", "Made in North Africa"), films = listOf(Look(countries = "EG|MA|TN|DZ", sort = "popularity.desc", votes = 10, language = null)), shows = listOf(Look(countries = "EG|MA|TN|DZ", sort = "popularity.desc", votes = 5, language = null)), floor = 6.0, minVotes = 5, fewVotes = true),
        Spec("francophone_africa", Kind.EVERGREEN, listOf("Francophone Africa", "Dakar to Douala", "Stories from Francophone Africa"), films = listOf(Look(countries = "SN|CI|CM", sort = "popularity.desc", votes = 10, language = null)), shows = listOf(Look(countries = "SN|CI|CM", sort = "popularity.desc", votes = 5, language = null)), floor = 6.0, minVotes = 5, fewVotes = true)
    )

    private fun fourth(): List<Spec> = listOf(
        Spec("african_series", Kind.EVERGREEN, listOf("African series", "Binge-worthy African TV", "Made for TV in Africa", "Series from the continent"), shows = listOf(Look(countries = "NG|GH|ZA|KE|EG|MA|SN|TZ|UG|CI|CM|DZ|TN|ET", sort = "popularity.desc", votes = 5, language = null)), floor = 6.0, minVotes = 5, fewVotes = true),
        Spec("independence_day", Kind.SEASON, listOf("Freedom and nationhood", "Stories of independence", "Fighting for freedom"), films = listOf(Look(words = listOf("revolution", "apartheid", "resistance", "civil rights"), votes = 300, rating = 7.0)), shows = listOf(Look(words = listOf("revolution", "apartheid", "resistance", "civil rights"), votes = 100, rating = 7.2)), from = MonthDay.of(9, 28), to = MonthDay.of(10, 2)),
        Spec("democracy_day", Kind.SEASON, listOf("Power and the people", "Democracy on screen", "Votes and voices"), films = listOf(Look(words = listOf("election", "politics", "democracy", "political corruption"), votes = 300, rating = 7.0)), shows = listOf(Look(words = listOf("election", "politics", "democracy", "political corruption"), votes = 100, rating = 7.2)), from = MonthDay.of(6, 10), to = MonthDay.of(6, 13)),
        Spec("childrens_day", Kind.SEASON, listOf("Children’s Day picks", "Fun for the little ones", "Kids’ corner"), films = listOf(Look(genres = "16|10751", votes = 1000, rating = 7.0)), shows = listOf(Look(genres = "16|10751", votes = 200, rating = 7.2)), from = MonthDay.of(5, 25), to = MonthDay.of(5, 28)),
        Spec("mothers_day", Kind.SEASON, listOf("For Mum", "Mums on screen", "Mother knows best"), films = listOf(Look(words = listOf("mother daughter relationship", "mother son relationship", "single mother"), votes = 300, rating = 7.0)), shows = listOf(Look(words = listOf("mother daughter relationship", "mother son relationship", "single mother"), votes = 100, rating = 7.2)), from = MonthDay.of(5, 5), to = MonthDay.of(5, 12)),
        Spec("fathers_day", Kind.SEASON, listOf("For Dad", "Dads on screen", "Father figures"), films = listOf(Look(words = listOf("father son relationship", "father daughter relationship", "single father"), votes = 300, rating = 7.0)), shows = listOf(Look(words = listOf("father son relationship", "father daughter relationship", "single father"), votes = 100, rating = 7.2)), from = MonthDay.of(6, 14), to = MonthDay.of(6, 21)),
        Spec("womens_day", Kind.SEASON, listOf("Women leading the story", "Her turn", "Women who run the show"), films = listOf(Look(words = listOf("female protagonist", "feminism", "woman director"), votes = 500, rating = 7.0)), shows = listOf(Look(words = listOf("female protagonist", "feminism", "woman director"), votes = 200, rating = 7.3)), from = MonthDay.of(3, 1), to = MonthDay.of(3, 9)),
        Spec("easter", Kind.SEASON, listOf("Easter weekend", "Hope and renewal", "Long weekend watching"), films = listOf(Look(genres = "10751|18|12", words = listOf("easter", "faith", "religion", "jesus christ"), votes = 200, rating = 6.8), Look(genres = "10751|35|10749", votes = 1500, rating = 7.0)), shows = listOf(Look(words = listOf("easter", "faith", "religion", "jesus christ"), votes = 100, rating = 7.0)), from = MonthDay.of(3, 25), to = MonthDay.of(4, 22)),
        Spec("thanksgiving", Kind.SEASON, listOf("Gather round", "Family feasts", "Thanksgiving tables"), films = listOf(Look(genres = "35|10751|18", words = listOf("thanksgiving", "family reunion", "dinner"), votes = 200, rating = 6.8), Look(genres = "35|10751", votes = 1500, rating = 7.0)), shows = listOf(Look(genres = "35|10751", votes = 300, rating = 7.3)), from = MonthDay.of(11, 15), to = MonthDay.of(11, 28)),
        Spec("black_voices", Kind.SEASON, listOf("Black voices on screen", "Black stories, told well", "Celebrating Black cinema"), films = listOf(Look(words = listOf("african american", "civil rights", "racism"), votes = 300, rating = 7.0)), shows = listOf(Look(words = listOf("african american", "civil rights", "racism"), votes = 100, rating = 7.2)), from = MonthDay.of(2, 1), to = MonthDay.of(2, 28)),
        Spec("harmattan", Kind.SEASON, listOf("Harmattan nights", "Cold night, warm blanket", "Wrapped up and watching"), films = listOf(Look(genres = "9648|18|10749", words = listOf("winter", "snow", "cold"), votes = 300, rating = 7.0), Look(genres = "18|10749", votes = 1500, rating = 7.4)), shows = listOf(Look(genres = "18|9648", votes = 500, rating = 7.5)), from = MonthDay.of(1, 5), to = MonthDay.of(2, 25)),
        Spec("love_is_overrated", Kind.SEASON, listOf("Love is overrated", "Anti-Valentine’s picks", "Single and thriving"), films = listOf(Look(genres = "35|18", words = listOf("breakup", "divorce", "heartbreak"), votes = 300, rating = 6.9)), shows = listOf(Look(genres = "35|18", words = listOf("breakup", "divorce", "heartbreak"), votes = 150, rating = 7.2)), from = MonthDay.of(2, 5), to = MonthDay.of(2, 14)),
        Spec("year_in_review", Kind.SEASON, listOf("Best of the year", "The year’s best", "Don’t miss these from this year"), films = listOf(Look(votes = 1500, rating = 7.4, recentDays = 365)), shows = listOf(Look(votes = 500, rating = 7.8, recentDays = 365)), from = MonthDay.of(12, 15), to = MonthDay.of(12, 31)),
        Spec("tuesday", Kind.MOMENT, listOf("Tuesday twist", "Tuesday night pick", "Midweek warm-up"), films = listOf(Look(genres = "9648|53|35", votes = 1000, rating = 7.0)), shows = listOf(Look(genres = "9648|35|80", votes = 400, rating = 7.3)), groups = setOf("crime")),
        Spec("month_start", Kind.MOMENT, listOf("New month, new watchlist", "Fresh month, fresh picks", "Start the month right"), films = listOf(Look(sort = "popularity.desc", votes = 500, rating = 7.2, recentDays = 365)), shows = listOf(Look(sort = "popularity.desc", votes = 200, rating = 7.4, recentDays = 365))),
        Spec("folk_horror", Kind.EVERGREEN, listOf("Folk horror", "Village rites", "Old gods, small towns"), films = listOf(Look(words = listOf("folk horror", "pagan"), votes = 300, rating = 6.5)), shows = listOf(Look(words = listOf("folk horror", "pagan"), votes = 100, rating = 7.0))),
        Spec("found_footage", Kind.EVERGREEN, listOf("Found footage", "Caught on camera", "The tape kept rolling"), films = listOf(Look(words = listOf("found footage"), votes = 300, rating = 6.3))),
        Spec("cosmic_dread", Kind.EVERGREEN, listOf("Cosmic dread", "Things beyond understanding", "Horror from beyond"), films = listOf(Look(words = listOf("lovecraftian", "cosmic horror", "body horror"), votes = 300, rating = 6.5)), shows = listOf(Look(words = listOf("lovecraftian", "cosmic horror", "body horror"), votes = 100, rating = 7.0))),
        Spec("one_location", Kind.EVERGREEN, listOf("One location", "Never leaving the room", "Four walls, one story"), films = listOf(Look(words = listOf("single location"), votes = 500, rating = 6.8))),
        Spec("real_time", Kind.EVERGREEN, listOf("In real time", "One crazy night", "Every minute counts"), films = listOf(Look(words = listOf("real time", "one night"), votes = 500, rating = 6.8)), shows = listOf(Look(words = listOf("real time"), votes = 100, rating = 7.2))),
        Spec("debut_films", Kind.EVERGREEN, listOf("Debut films", "First films, big talent", "Where great directors started"), films = listOf(Look(words = listOf("directorial debut"), votes = 500, rating = 7.0))),
        Spec("deep_cuts", Kind.EVERGREEN, listOf("Critics loved it, nobody saw it", "Deep cuts", "Rated highly, seen rarely"), films = listOf(Look(votes = 150, rating = 7.5)), shows = listOf(Look(votes = 80, rating = 8.0)), quiet = 15.0),
        Spec("quiet_sci_fi", Kind.EVERGREEN, listOf("Quiet sci-fi", "Small budget, big ideas", "Thoughtful sci-fi"), films = listOf(Look(genres = "878,18", without = "28|27", votes = 500, rating = 7.0)), shows = listOf(Look(genres = "10765,18", without = "10759", votes = 200, rating = 7.4))),
        Spec("space_opera", Kind.EVERGREEN, listOf("Space opera", "Empires among the stars", "Galaxies at war"), films = listOf(Look(words = listOf("space opera"), votes = 500, rating = 6.8)), shows = listOf(Look(words = listOf("space opera"), votes = 150, rating = 7.3))),
        Spec("alt_history", Kind.EVERGREEN, listOf("What if history went differently", "Alternate history", "History, rewritten"), films = listOf(Look(words = listOf("alternate history"), votes = 300, rating = 6.6)), shows = listOf(Look(words = listOf("alternate history"), votes = 100, rating = 7.2))),
        Spec("anthologies", Kind.EVERGREEN, listOf("Anthologies", "A new story every episode", "Stories in pieces"), shows = listOf(Look(words = listOf("anthology"), votes = 200, rating = 7.4))),
        Spec("culture_clash", Kind.EVERGREEN, listOf("Culture clash", "Strangers in a strange place", "Worlds collide"), films = listOf(Look(words = listOf("culture clash", "fish out of water"), votes = 500, rating = 6.8)), shows = listOf(Look(words = listOf("culture clash", "fish out of water"), votes = 150, rating = 7.2))),
        Spec("rivals", Kind.EVERGREEN, listOf("Great rivalries", "Sports without the sports", "Head to head"), films = listOf(Look(genres = "18", words = listOf("rivalry", "comeback"), votes = 500, rating = 7.0)), shows = listOf(Look(genres = "18", words = listOf("rivalry", "comeback"), votes = 150, rating = 7.3))),
        Spec("big_landscapes", Kind.EVERGREEN, listOf("Long walks and big landscapes", "Wide open spaces", "Journeys through wild country"), films = listOf(Look(words = listOf("mountain", "desert", "wilderness", "hiking"), without = "27|99", votes = 400, rating = 6.9))),
        Spec("office_life", Kind.EVERGREEN, listOf("Office life", "Nine to five", "Work is a joke"), films = listOf(Look(genres = "35", words = listOf("workplace comedy", "office"), votes = 400, rating = 6.6)), shows = listOf(Look(genres = "35", words = listOf("workplace comedy", "office", "workplace"), votes = 150, rating = 7.2))),
        Spec("monochrome", Kind.EVERGREEN, listOf("Black and white", "Shot in monochrome", "Grey scale greats"), films = listOf(Look(words = listOf("black and white"), votes = 800, rating = 7.4))),
        Spec("second_acts", Kind.EVERGREEN, listOf("Second acts", "Starting over", "Never too late"), films = listOf(Look(words = listOf("midlife crisis", "starting over"), votes = 400, rating = 6.8)), shows = listOf(Look(words = listOf("midlife crisis", "starting over"), votes = 100, rating = 7.2))),
        Spec("big_questions", Kind.EVERGREEN, listOf("Big questions", "Films that make you think", "Existential cinema"), films = listOf(Look(words = listOf("existentialism", "philosophy"), votes = 400, rating = 7.0)))
    )
}
