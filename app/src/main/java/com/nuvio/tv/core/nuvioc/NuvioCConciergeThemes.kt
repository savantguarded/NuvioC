package com.nuvio.tv.core.nuvioc

import java.time.LocalDate
import java.time.MonthDay

// [fork] Nuvio C round 109 CONCIERGE_109: the hand-named subjects behind Concierge's niche row, one a day, and the
// seasonal ones, shown only in their season. [words] are TMDB keyword ids (any of them counts), [genres] TMDB genre ids
// that must also fit ("|" = any), [moods] the genres that make a profile likely to enjoy it.
object NuvioCConciergeThemes {

    data class Theme(
        val id: String,
        val title: String,
        val words: String,
        val moods: Set<String>,
        val genres: String? = null,
        val shows: Boolean = true,
        val films: Boolean = true
    )

    private fun t(id: String, title: String, words: String, moods: String, genres: String? = null, shows: Boolean = true, films: Boolean = true) =
        Theme(id, title, words, moods.split(' ').toSet(), genres, shows, films)

    val ALL: List<Theme> = listOf(
        t("one_night", "One very long night", "162914", "thriller crime comedy", shows = false),
        t("heists", "Plans that go wrong", "10051|15363|642", "crime thriller action"),
        t("small_town", "Small towns with big secrets", "1415", "mystery crime drama horror", genres = "9648|80|53"),
        t("serial", "On the trail of a killer", "10714", "crime thriller mystery"),
        t("undercover", "Living a lie", "1568|848|851", "crime thriller drama"),
        t("cons", "Never trust a con artist", "10453|3202", "crime comedy drama"),
        t("mob", "Loyalty and the mob", "10391", "crime drama"),
        t("submarine", "Deep under water", "339|2580", "thriller war adventure action"),
        t("court", "Order in the court", "33519|11038|10909", "drama crime", genres = "18|80"),
        t("prison", "Behind bars", "378|156786", "drama crime thriller"),
        t("hitmen", "Professionals with a gun", "2708|782", "action crime thriller"),
        t("obsession", "When it becomes an obsession", "1523|6844", "thriller drama mystery"),
        t("missing", "Someone is missing", "1930", "thriller crime mystery"),
        t("road", "Take the long way round", "7312", "comedy drama adventure"),
        t("ring", "Twelve rounds", "209476", "drama sport action"),
        t("kitchen", "Best watched hungry", "18293|1946", "comedy drama romance"),
        t("press", "Hold the front page", "736|918", "drama thriller crime"),
        t("spies", "Spies with something to hide", "470|2106", "thriller action drama"),
        t("conspiracy", "They don\u2019t want you to know", "10410|11208|209799|18420", "thriller mystery crime"),
        t("machines", "Machines that think", "310|14544", "sci-fi thriller"),
        t("space", "A long way from home", "9882", "sci-fi adventure", genres = "878|10765"),
        t("dystopia", "Futures gone wrong", "4565", "sci-fi action thriller"),
        t("after", "After the end", "4458", "sci-fi horror action"),
        t("time", "Out of time", "4379|10854", "sci-fi adventure comedy"),
        t("memory", "Trust nobody, not even yourself", "1453|11469|1284", "mystery thriller sci-fi"),
        t("cults", "Strange beliefs", "6158", "horror thriller mystery drama"),
        t("haunted", "Houses that remember", "3358|162846", "horror mystery"),
        t("islands", "Stranded", "2041|2580", "adventure thriller mystery"),
        t("desert", "Heat and dust", "18034", "western adventure war action"),
        t("snow", "Snowed in", "10794|1442", "thriller drama mystery horror"),
        t("survival", "Against the odds", "10349", "adventure thriller drama"),
        t("trains", "All aboard", "13008", "thriller mystery action", shows = false),
        t("planes", "Trouble at thirty thousand feet", "3800", "thriller action drama", genres = "53|28|18", shows = false),
        t("hostage", "Nobody leaves", "1562", "thriller action crime"),
        t("gambling", "All in", "395|383|585", "crime drama comedy"),
        t("vegas", "What happens in Vegas", "14570", "comedy crime drama", shows = false),
        t("music", "Played by heart", "4048|1416|18001", "music drama romance"),
        t("painters", "Artists and their demons", "437|2679|13028", "drama romance history"),
        t("magic", "Now you see it", "2343|291", "fantasy mystery drama"),
        t("samurai", "The way of the sword", "1462|779", "action history drama"),
        t("revenge", "A dish served cold", "9748", "action thriller crime western"),
        t("noir", "Rain, neon and bad decisions", "207268|195402|9016", "crime mystery thriller"),
        t("detectives", "Detectives in too deep", "155790|703", "mystery crime thriller"),
        t("true", "You couldn\u2019t make it up", "9672", "drama history crime", genres = "18|36|80"),
        t("growing", "Growing up is hard", "10683", "drama comedy romance"),
        t("school", "Old school", "6271|6270", "comedy drama romance"),
        t("fathers", "Fathers and sons", "494", "drama crime"),
        t("mothers", "Mothers and daughters", "10707", "drama comedy romance"),
        t("brothers", "Brothers in trouble", "380", "drama crime war"),
        t("friends", "Friends to the end", "6054", "comedy adventure drama"),
        t("weddings", "Something borrowed", "13027", "romance comedy", shows = false),
        t("splits", "Falling apart", "15160", "drama romance comedy"),
        t("paris", "An evening in Paris", "90", "romance drama comedy", shows = false),
        t("london", "Meet me in London", "212", "drama crime comedy"),
        t("newyork", "Only in New York", "242", "comedy drama crime"),
        t("seventies", "Straight from the seventies", "1228", "crime drama comedy"),
        t("eighties", "Back to the eighties", "208289", "horror sci-fi comedy"),
        t("resistance", "The war behind the war", "1956", "war history drama"),
        t("power", "Power and its price", "6078|8570|417", "drama thriller history"),
        t("badcops", "Good cops, bad cops", "11734", "crime thriller drama"),
        t("trade", "The trade", "2231|10175", "crime drama thriller"),
        t("possessed", "Something got in", "2626|10093", "horror"),
        t("vampires", "Out for blood", "3133", "horror fantasy romance"),
        t("zombies", "The dead won\u2019t stay down", "12377", "horror action comedy"),
        t("visitors", "We are not alone", "9951", "sci-fi horror adventure"),
        t("monsters", "Here be monsters", "1299", "horror fantasy adventure"),
        t("witches", "By the light of the moon", "616", "horror fantasy"),
        t("mind", "It\u2019s all in the mind", "6259|41329|4142", "thriller mystery drama"),
        t("alone", "Alone in there", "1533|9957|2147", "drama thriller sci-fi"),
        t("blackmail", "Somebody knows", "1936", "thriller crime mystery"),
        t("suburbs", "Behind the picket fence", "10532", "drama comedy horror"),
        t("satire", "Dead serious jokes", "8201|10123", "comedy drama"),
        t("mock", "Caught on camera", "11800|163053", "comedy horror", shows = false),
        t("treasure", "X marks the spot", "6956|41586|12988", "adventure action comedy"),
        t("outlaws", "Outlaws and open skies", "75|9503|10511", "western action drama"),
        t("racing", "Foot to the floor", "830|14735", "action drama", shows = false),
        t("hackers", "Behind the screen", "2157|6104", "thriller sci-fi crime"),
        t("money", "Greed is good", "5636", "drama comedy crime"),
        t("dogs", "Good dogs", "15162|1994", "family comedy adventure", shows = false)
    )

    data class Season(val id: String, val words: String, val from: MonthDay, val to: MonthDay, val plain: String, val crossed: String)

    /** [crossed] takes the profile's genre: "Christmas, but make it crime". */
    val SEASONS: List<Season> = listOf(
        // round 112: more of the year, from subjects already in the list above
        Season("winter", "10794|1442", MonthDay.of(1, 5), MonthDay.of(1, 25), "Snowed in", "Cold outside, %s inside"),
        Season("mothers", "10707", MonthDay.of(5, 5), MonthDay.of(5, 12), "Mothers and daughters", "Mothers and daughters"),
        Season("fathers", "494", MonthDay.of(6, 14), MonthDay.of(6, 21), "Fathers and sons", "Fathers and sons"),
        Season("summer", "7312", MonthDay.of(7, 1), MonthDay.of(7, 17), "Windows down, no map", "Windows down, no map"),
        Season("moon", "9882", MonthDay.of(7, 18), MonthDay.of(7, 22), "The week we reached the Moon", "The week we reached the Moon"),
        Season("school", "6271|6270", MonthDay.of(8, 28), MonthDay.of(9, 14), "Back to school", "Back to school"),
        Season("christmas", "207317", MonthDay.of(12, 8), MonthDay.of(12, 26), "Christmas films worth your evening", "Christmas, but make it %s"),
        Season("newyear", "613", MonthDay.of(12, 27), MonthDay.of(12, 31), "Before midnight strikes", "Counting down to midnight"),
        Season("valentine", "128|13027", MonthDay.of(2, 10), MonthDay.of(2, 14), "Love, more or less", "Valentine\u2019s, but make it %s"),
        Season("halloween", "3335|616|162846", MonthDay.of(10, 17), MonthDay.of(10, 31), "Lights off, volume up", "Lights off, volume up")
    )

    fun season(day: LocalDate): Season? = MonthDay.from(day).let { d -> SEASONS.firstOrNull { !d.isBefore(it.from) && !d.isAfter(it.to) } }

    /** Genres a season can be crossed with: word in the title -> TMDB film genre id. */
    val CROSS: Map<String, Int> = linkedMapOf("crime" to 80, "action" to 28, "horror" to 27, "thriller" to 53, "comedy" to 35, "drama" to 18, "fantasy" to 14, "romance" to 10749)

    /**
     * The subject of the day for one side: one that suits the profile's usual genres, not shown in the last weeks. The
     * same all day; an empty [usual] takes any.
     */
    fun ofDay(day: LocalDate, shows: Boolean, usual: List<String>, shown: Set<String>, skip: Int = 0): Theme? {
        val side = ALL.filter { if (shows) it.shows else it.films }
        val top = usual.map { it.lowercase() }.take(4)
        val fit = side.filter { t -> top.isEmpty() || t.moods.any { it in top } }.ifEmpty { side }
        val fresh = fit.filter { it.id !in shown }.ifEmpty { fit }
        val seed = day.toEpochDay() * 7919 + (if (shows) 31 else 0)
        val order = fresh.sortedBy { ((it.id.hashCode() * 2654435761L + seed * 48271L) ushr 7) and 0xffff }
        return order.getOrNull(skip.mod(order.size.coerceAtLeast(1)))
    }
}
