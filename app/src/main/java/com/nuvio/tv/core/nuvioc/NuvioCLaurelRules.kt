package com.nuvio.tv.core.nuvioc

// [fork] Nuvio C laurels build (2026-12-16, plan claude/laurels-build-plan.md, canvas "Nuvio C: Details top area").
// Pure rules for the details hero: which award laurels show top right (DETAIL_LAURELS), how they fade with the page
// scroll, when the bell is drawn (BELL_HIDE_RELEASED) and how the watched / rated buttons look (STATE_ACCENT_ICON).
// No Compose, no Android: unit tests in NuvioCLaurelRulesTest.

import com.nuvio.tv.ui.screens.detail.NuvioCAwardBody
import com.nuvio.tv.ui.screens.detail.NuvioCAwards
import java.time.LocalDate

object NuvioCLaurelRules {

    /** One laurel: the small caps label ("OSCARS") and the title line ("Best Picture", "2 Wins"). */
    data class Laurel(val label: String, val title: String)

    const val MAX_LAURELS = 3

    // Festival prizes as the award list names them (NuvioCAwardBodies.classify keeps the whole label for festivals).
    private val CANNES = Regex("^(Palme d['’]Or|Grand Prix \\(Cannes Film Festival\\)|Cannes Best Director Award)$", RegexOption.IGNORE_CASE)
    private val VENICE = Regex("^(Golden Lion|Silver Lion|Volpi Cup.*)$", RegexOption.IGNORE_CASE)
    private val BERLIN = Regex("^(Golden Bear|Silver Bear.*)$", RegexOption.IGNORE_CASE)

    // Top prizes, matched on the category text, case-insensitive.
    private val OSCAR_TOP = Regex("^Best Picture$", RegexOption.IGNORE_CASE)
    private val EMMY_TOP = Regex("^Outstanding ((Drama|Comedy|Limited|Limited or Anthology) )?Series$|^Outstanding Miniseries$", RegexOption.IGNORE_CASE)
    private val BAFTA_TOP = Regex("^Best Film$", RegexOption.IGNORE_CASE)
    private val GLOBE_TOP = Regex("^Best Motion Picture(\\s*[–—-]\\s*(Drama|Musical or Comedy|Comedy or Musical))?$", RegexOption.IGNORE_CASE)
    private val PALME = Regex("^Palme d['’]Or$", RegexOption.IGNORE_CASE)
    private val LION = Regex("^Golden Lion$", RegexOption.IGNORE_CASE)
    private val BEAR = Regex("^Golden Bear$", RegexOption.IGNORE_CASE)

    fun winsText(n: Int): String = if (n == 1) "1 Win" else "$n Wins"

    /**
     * Up to three laurels from the same award list the Information Awards line uses: Oscars (Emmys for shows), then
     * one festival (Cannes, Venice, Berlin: the one holding its top prize first, else the most wins), then BAFTA,
     * then Golden Globes. Wins only; a body with no wins is skipped. Empty = draw nothing.
     */
    fun laurels(awards: NuvioCAwards?, isShow: Boolean): List<Laurel> {
        val bodies = awards?.bodies ?: return emptyList()
        fun cats(body: NuvioCAwardBody): List<String> =
            bodies[body]?.takeIf { it.wins > 0 }?.categories?.map { it.trim() }?.filter { it.isNotEmpty() }?.distinctBy { it.lowercase() }.orEmpty()

        fun laurel(label: String, cats: List<String>, top: Regex, topName: String): Laurel? {
            if (cats.isEmpty()) return null
            return Laurel(label, if (cats.any { top.matches(it) }) topName else winsText(cats.size))
        }

        val out = ArrayList<Laurel>(MAX_LAURELS)
        if (isShow) laurel("EMMYS", cats(NuvioCAwardBody.EMMYS), EMMY_TOP, "Outstanding Series")?.let(out::add)
        else laurel("OSCARS", cats(NuvioCAwardBody.OSCARS), OSCAR_TOP, "Best Picture")?.let(out::add)

        val fest = cats(NuvioCAwardBody.FESTIVALS)
        val festivals = listOf(
            Triple("CANNES", fest.filter { CANNES.matches(it) }, PALME to "Palme d'Or"),
            Triple("VENICE", fest.filter { VENICE.matches(it) }, LION to "Golden Lion"),
            Triple("BERLIN", fest.filter { BERLIN.matches(it) }, BEAR to "Golden Bear")
        ).filter { it.second.isNotEmpty() }
        val pick = festivals.firstOrNull { f -> f.second.any { f.third.first.matches(it) } }
            ?: festivals.maxByOrNull { it.second.size } // ties keep Cannes, Venice, Berlin order (first max wins)
        pick?.let { laurel(it.first, it.second, it.third.first, it.third.second) }?.let(out::add)

        laurel("BAFTA", cats(NuvioCAwardBody.BAFTA), BAFTA_TOP, "Best Film")?.let(out::add)
        laurel("GLOBES", cats(NuvioCAwardBody.GLOBES), GLOBE_TOP, "Best Picture")?.let(out::add)
        return out.take(MAX_LAURELS)
    }

    /** Scroll distance over which the laurels fade out and rise. */
    const val FADE_DISTANCE_DP = 96f
    const val RISE_DP = 7f

    /** 0 at the top of the page, 1 once the page has scrolled [FADE_DISTANCE_DP] or further (any later item first). */
    fun scrollProgress(firstVisibleIndex: Int, offsetPx: Int, density: Float): Float {
        if (firstVisibleIndex > 0) return 1f
        val d = FADE_DISTANCE_DP * density
        if (d <= 0f) return 1f
        return (offsetPx / d).coerceIn(0f, 1f)
    }

    fun scrollAlpha(progress: Float): Float = 1f - progress.coerceIn(0f, 1f)

    /** A film released within this many days keeps its bell (may still be in cinemas: the bell reminds of its digital release). */
    const val RECENT_FILM_DAYS = 120L

    /**
     * Whether the details bell is drawn. Shows: always. Films: hidden once released, unless the release is unknown,
     * within the last [RECENT_FILM_DAYS] days, or the bell is already on (so it can be switched off).
     * [released] is the meta add-on's date ("2019-05-30", "2019-05-30T00:00:00.000Z"); [releaseInfo] its year text.
     */
    fun bellShown(isShow: Boolean, released: String?, releaseInfo: String?, bellOn: Boolean, today: LocalDate): Boolean {
        if (isShow || bellOn) return true
        val date = isoDate(released)
        if (date != null) return date.isAfter(today) || !date.isBefore(today.minusDays(RECENT_FILM_DAYS))
        // a year only: released for sure once the whole year plus the recent window has passed
        val year = (releaseInfo ?: released)?.let { Regex("(18|19|20)\\d\\d").find(it)?.value?.toIntOrNull() } ?: return true
        val lastDay = LocalDate.of(year, 12, 31)
        return !lastDay.plusDays(RECENT_FILM_DAYS).isBefore(today)
    }

    fun isoDate(raw: String?): LocalDate? {
        val s = raw?.trim()?.take(10) ?: return null
        if (!Regex("\\d{4}-\\d{2}-\\d{2}").matches(s)) return null
        return runCatching { LocalDate.parse(s) }.getOrNull()
    }

    enum class Fill { CARD, ACCENT }
    enum class Ink { WHITE, ACCENT, ON_ACCENT }

    /** Watched (eye) and rated (star) buttons: accent fill means focus only; an accent icon means "you've done this". */
    data class Look(val fill: Fill, val ink: Ink)

    fun stateLook(done: Boolean, focused: Boolean): Look = when {
        focused -> Look(Fill.ACCENT, Ink.ON_ACCENT)
        done -> Look(Fill.CARD, Ink.ACCENT)
        else -> Look(Fill.CARD, Ink.WHITE)
    }
}
