package com.nuvio.tv.core.nuvioc

import com.nuvio.tv.core.nuvioc.NuvioCConciergeEngine.Evidence
import com.nuvio.tv.core.nuvioc.NuvioCConciergeEngine.Fact
import com.nuvio.tv.core.nuvioc.NuvioCConciergeEngine.Kind
import com.nuvio.tv.core.nuvioc.NuvioCConciergeEngine.Role
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.ChronoUnit

/**
 * [fork] Nuvio C round 112: what Concierge says. Several ways to say each thing, taken in turn by day, so no line stands two
 * days running; only what is known is said (your score, the hour, the season, the length). Pure, tested.
 */
object NuvioCConciergeWords112 {
    /** The day's wording: neighbours in time always differ. */
    private fun turn(day: LocalDate, id: String, o: List<String>): String = o[(day.toEpochDay() + id.hashCode()).mod(o.size.toLong()).toInt()]
    private fun turn(day: LocalDate, id: String, vararg o: String): String = turn(day, id, o.toList())

    fun greeting(hour: Int, name: String?): String {
        val part = when (hour) { in 5..11 -> "Good morning"; in 12..17 -> "Good afternoon"; in 18..22 -> "Good evening"; else -> "Still up" }
        return when {
            name != null -> "$part, $name" + if (part == "Still up") "?" else ""
            part == "Still up" -> "Still up?"
            else -> part
        }
    }

    fun under(day: LocalDate): String = turn(
        day, "under", "One title if you want an answer, four ways in if you want a mood.", "Take the first one, or pick a door.",
        "One safe answer on the left. Four better questions on the right.", "Start on the left. Get curious on the right.", "The short answer, and four longer ones."
    )

    private val WEEKEND = setOf(DayOfWeek.FRIDAY, DayOfWeek.SATURDAY)

    /** The name of a row, by its id; null = the row keeps the name it came with. */
    fun title(id: String, day: LocalDate, hour: Int): String? = when (id) {
        "today" -> turn(day, id, "The rest of today\u2019s picks", "Also chosen for you today", "If the first one isn\u2019t it", "Today\u2019s other good ideas")
        "top" -> "Top picks for today" // round 140
        "also" -> turn(day, id, "Also worth a look today", "If none of the first ones will do", "Today\u2019s other good ideas")
        "gems" -> turn(day, id, "Hardly anyone has seen these", "Hidden gems", "Loved by the few who found them", "The ones people forget to mention")
        "short" -> if (hour in 19..21) turn(day, id, "Done before midnight", "In bed by midnight", "Short enough for tonight") else turn(day, id, "Under 100 minutes", "No commitment", "In and out in under 100 minutes")
        "light" -> if (day.dayOfWeek == DayOfWeek.SUNDAY) turn(day, id, "For a slow Sunday", "Sunday, gently") else turn(day, id, "Easy ones", "Nothing heavy", "Something lighter", "For a tired brain")
        "dark" -> if (day.dayOfWeek in WEEKEND) turn(day, id, "Lights off, phones away", "For the late half of the weekend") else turn(day, id, "Something darker", "Not before bed", "Bad people, good stories")
        "odd" -> turn(day, id, "Somewhere stranger", "A little stranger", "Hard to explain, easy to watch", "Off the map")
        "old" -> turn(day, id, "Older, and still great", "They still hold up", "Before everything was a sequel")
        "new" -> turn(day, id, "New at home", "Fresh out of cinemas and studios", "Just landed at home")
        "best" -> turn(day, id, "Loved by nearly everyone", "Hard to argue with", "The safe side of great")
        "makers" -> turn(day, id, "From people whose work you love", "Same hands, different story", "You liked how they did it last time")
        "left" -> turn(day, id, "You left these halfway", "Unfinished business", "They\u2019re still where you left them")
        "sets" -> turn(day, id, "The next one in line", "You started the set", "Part one is done. Next.")
        "mini" -> turn(day, id, "One season and done", "A whole story in one season", "Start it, finish it")
        "again" -> turn(day, id, "Watch it again", "Worth a second time", "Old favourites", "You know you want to") // round 124
        "rate" -> turn(day, id, "You watched these. How were they?", "One tap each: how were these?")
        else -> null
    }

    /** The small line beside a row's name: why it is there. */
    fun why(id: String, day: LocalDate): String = if (id.startsWith(NuvioCConciergeRows119.PREFIX)) NuvioCConciergeRows119.why(id, day) else when (id) {
        "today" -> turn(day, "w$id", "Hold OK on any of them to see why", "Chosen this morning, gone tomorrow")
        "top" -> turn(day, "w$id", "Chosen this morning, gone tomorrow", "Hold OK on any of them to see why") // round 140
        "gems" -> turn(day, "w$id", "Few votes, high marks", "Checked against a second rating")
        "short" -> turn(day, "w$id", "Films only, credits included", "Every one under 100 minutes")
        "odd" -> turn(day, "w$id", "Nothing like your usual", "Off your usual path, on purpose")
        "old" -> "Films before 2000, shows before 2014"
        "new" -> "In the last three months"
        "makers" -> turn(day, "w$id", "Directors and creators behind your favourites", "Because of who made them")
        "left" -> turn(day, "w$id", "You stopped early on", "Give one a second chance")
        "sets" -> "You have seen the ones before"
        "mini" -> "Finished, no waiting for more"
        "rate" -> "It makes every other row better"
        "again" -> turn(day, "w$id", "It has been a while", "Seen before, on purpose") // round 124
        "otd" -> "In cinemas on this date"
        "behind" -> turn(day, "w$id", "Same director, same faces", "They have done it more than once")
        "season" -> season(day)
        else -> ""
    }

    /** How long the season still runs: "Three nights left to use this excuse". */
    fun season(day: LocalDate): String {
        val s = NuvioCConciergeThemes.season(day) ?: return ""
        val end = s.to.atYear(day.year)
        return when (val n = ChronoUnit.DAYS.between(day, end).toInt() + 1) {
            1 -> "Last night to use this excuse"
            in 2..9 -> "${NUMBERS[n].replaceFirstChar { it.uppercase() }} nights left to use this excuse"
            else -> "While the season lasts"
        }
    }

    private val NUMBERS = listOf("no", "one", "two", "three", "four", "five", "six", "seven", "eight", "nine", "ten")
    private fun count(n: Int) = NUMBERS.getOrNull(n) ?: n.toString()

    /** The line on a door. [cards]: how many stand behind it. */
    fun door(id: String, day: LocalDate, hour: Int, cards: Int): String = if (id.startsWith(NuvioCConciergeRows119.PREFIX)) NuvioCConciergeRows119.why(id, day) else when (id) {
        "short" -> if (hour in 19..21) turn(day, "d$id", "Under 100 minutes, starting now", "Press play now and still sleep") else turn(day, "d$id", "Under 100 minutes, all of them", "For when two hours is a lot")
        "left" -> count(cards).replaceFirstChar { it.uppercase() } + (if (cards == 1) " show" else " shows") + turn(day, "d$id", ", one good evening", ", all waiting for you")
        "odd" -> turn(day, "d$id", "Nothing like your usual, and loved", "You won\u2019t guess the ending")
        "gems" -> turn(day, "d$id", "Few votes, very high marks", "Be the one who recommends it")
        "light" -> turn(day, "d$id", "Nobody has a hard time in these", "Low effort, high reward")
        "dark" -> turn(day, "d$id", "Best with the lights off", "Not for the faint-hearted")
        "makers" -> turn(day, "d$id", "By directors and creators you like", "Familiar hands")
        "new" -> turn(day, "d$id", "Out in the last three months", "Still being talked about")
        "sets" -> turn(day, "d$id", "You know how the last one ended", "Pick up where the story stopped")
        "mini" -> turn(day, "d$id", "A beginning, a middle and an end", "Done in a week")
        "best" -> turn(day, "d$id", "Nearly everyone agrees on these", "When you can\u2019t risk a bad one")
        "old" -> turn(day, "d$id", "Older than most of what you watch", "Proof they used to make them")
        "again" -> turn(day, "d$id", "It has been a while", "You already know they\u2019re good") // round 124
        "otd" -> "In cinemas on this date"
        "behind" -> turn(day, "d$id", "Same director, same faces", "They have done it more than once")
        "season" -> season(day)
        "theme" -> turn(day, "d$id", "Today\u2019s subject, gone tomorrow", "One idea, told many ways")
        "blind" -> turn(day, "d$id", "Praised, and you missed them", "By people whose work you like") // round 140
        "pattern" -> turn(day, "d$id", "Found in your own scores", "You keep rating these highly")
        "because", "because_b" -> turn(day, "d$id", "People who love it love these", "The same itch, scratched")
        else -> ""
    }

    private fun an(score: Int) = if (score == 8 || score == 11) "an $score" else "a $score"

    /** One or two short sentences about a pick; [seed] keeps the five of a day apart. */
    fun sentence(role: Role, f: Fact, e: Evidence?, day: LocalDate, hour: Int = -1, seed: Int = 0): String {
        fun pick(vararg o: String): String = o[(day.toEpochDay() + seed).mod(o.size.toLong()).toInt()]
        val t = e?.title.orEmpty()
        val gave = e?.score?.let { "You gave $t ${an(it)}." } ?: if (e != null) "You watched $t." else ""
        val link = when (e?.kind) {
            Kind.MAKER -> pick("$gave Same ${if (f.show) "maker" else "director"}, new story.", "$gave Here is another one by ${e.detail ?: "the same person"}.", "From ${e.detail ?: "a maker"}, who also made $t.")
            Kind.AUDIENCE -> pick("$gave People who love that one rarely skip this one.", "People who love $t keep recommending this.", "$gave This is the one its fans bring up next.")
            Kind.CAST -> pick("${e.detail} again, and just as good as in $t.", "$gave ${e.detail} is back in this one.")
            Kind.SET -> pick("It belongs with $t, and you started the set.", "$gave This is another part of the same story.")
            Kind.CLOSE -> pick("$gave This has the same feel.", "Close in spirit to $t.", "$gave If that worked, this should too.")
            Kind.SUBJECT -> pick("$gave They share a subject: ${e.detail}.", "The same subject as $t: ${e.detail}.")
            null -> null
        }
        val lighter = NuvioCConciergeEngine.tone(f) > 0
        return when (role) {
            Role.SURE -> link ?: pick("Nearly everyone rates it highly. Start here.", "The safest bet today, and it isn\u2019t close.", "If you only have one evening, spend it on this.")
            Role.DEEP -> if (link != null) pick("Few people have seen it. $link", "$link Hardly anyone talks about it.", "Easy to miss. $link")
                else pick("Few people have seen it, and they won\u2019t stop talking about it.", "Easy to miss, and well worth finding.", "A small one with very big fans.")
            Role.WILD -> if (link != null) pick("Not your usual, on purpose. $link", "$link Outside your usual, though.") else if (lighter) pick("Lighter than your usual, and very well loved.", "Not your usual. That\u2019s the point, and people adore it.", "A breather from what you normally pick.")
                else pick("Not your usual, on purpose. Very well loved.", "Outside your comfort zone, inside nearly everyone\u2019s top list.", "You wouldn\u2019t pick this yourself. Try it anyway.")
            Role.NEW -> if (link != null) pick("New at home. $link", "Just out. $link") else pick("New at home in the last few weeks.", "Just out to watch at home, and people like it.", "Fresh, and still being talked about.")
            Role.SAVED -> pick("You saved this and never pressed play.", "It has been waiting in your Library. Tonight?", "Past you wanted to see this. Trust past you.")
            Role.NEXT -> link ?: pick("Another strong match for tonight.", "Very well loved, and new to you.", "A close second, and some days the better one.")
        }.trim()
    }

    /** "2013 \u00B7 2 hr 33 min \u00B7 Crime, Drama". */
    fun facts(f: Fact, genres: Int = 2): String = listOfNotNull(
        f.year?.toString(), if (f.show) f.seasons?.takeIf { it > 0 }?.let { if (it == 1) "1 season" else "$it seasons" } else f.runtime?.takeIf { it > 0 }?.let(::length), f.genres.take(genres).joinToString(", ").ifEmpty { null }
    ).joinToString(" \u00B7 ")

    fun length(minutes: Int): String = listOfNotNull((minutes / 60).takeIf { it > 0 }?.let { "$it hr" }, (minutes % 60).takeIf { it > 0 }?.let { "$it min" }).joinToString(" ")

    /** The line under a card in row [id]. */
    fun card(id: String, f: Fact): String = if (id == "short") listOfNotNull(f.year?.toString(), f.runtime?.takeIf { it > 0 }?.let(::length)).joinToString(" \u00B7 ")
        else listOfNotNull(f.year?.toString(), f.genres.take(2).joinToString(", ").ifEmpty { null }).joinToString(" \u00B7 ")

    /** Round 120: as [card], without the year (it stands in the title). */
    fun card120(id: String, f: Fact): String = if (id == "short") f.runtime?.takeIf { it > 0 }?.let(::length).orEmpty() else f.genres.take(2).joinToString(", ")
}
