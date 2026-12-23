package com.nuvio.tv.core.tmdb

// [fork] Nuvio C cast-page filmography. TMDB's person credits mix real work with talk shows,
// award shows, documentaries, archive footage and producer / "thanks" credits. This keeps:
//  - actors: only cast credits that are actual roles (no Self / Himself / Herself, no archive
//    footage, no blank character, no TV talk / news / reality shows); never crew credits instead.
//  - directors, writers, creators: only Creator, Directing and Writing credits (no producer,
//    executive producer, thanks, consultant, camera, editing…).
// It also works out the line shown under each title: the character (voice roles keep "(voice)"),
// or the jobs merged in a fixed order, "Creator · Director · Writer".
// Switch: NuvioCFeatures.CAST_ACTING_ONLY (off = official filmography).

import com.nuvio.tv.data.remote.api.TmdbPersonCreditCast
import com.nuvio.tv.data.remote.api.TmdbPersonCreditCrew
import com.nuvio.tv.data.remote.api.TmdbPersonCreditsResponse
import com.nuvio.tv.domain.model.MetaPreview
import java.util.Locale

internal object NuvioCFilmography {

    private const val GENRE_NEWS = 10763
    private const val GENRE_REALITY = 10764
    private const val GENRE_TALK = 10767

    const val JOB_CREATOR = "Creator"
    const val JOB_DIRECTOR = "Director"
    const val JOB_WRITER = "Writer"
    private val JOB_ORDER = listOf(JOB_CREATOR, JOB_DIRECTOR, JOB_WRITER)

    private val SELF = Regex("""^\s*(self|himself|herself|themselves|themself)\b""", RegexOption.IGNORE_CASE)
    private val DIRECTOR_JOBS = setOf("director", "co-director", "series director")
    private val WRITING_JOBS = setOf(
        "writer", "screenplay", "story", "novel", "characters", "author", "teleplay", "book",
        "original story", "short story", "comic book", "graphic novel", "theatre play", "play",
        "co-writer", "original concept", "adaptation", "head writer", "staff writer", "idea",
        "original film writer", "original series creator", "screenstory", "dialogue",
        "story by", "written by", "novelist"
    )
    private val WRITING_EXCLUDE = listOf("editor", "consultant", "coordinator", "assistant", "researcher", "supervisor", "production", "producer", "lyric", "song")

    /** Map key shared by the service and the cast page: "movie:123" / "tv:123". */
    fun key(mediaType: String?, tmdbId: Int): String = "${mediaType ?: "?"}:$tmdbId"

    // ── actors ──

    fun isRealRole(credit: TmdbPersonCreditCast): Boolean {
        val character = credit.character?.trim().orEmpty()
        if (character.isEmpty()) return false
        if (SELF.containsMatchIn(character)) return false
        if (character.contains("archive footage", ignoreCase = true)) return false
        if (credit.mediaType == "tv") {
            val genres = credit.genreIds.orEmpty()
            if (GENRE_TALK in genres || GENRE_NEWS in genres || GENRE_REALITY in genres) return false
        }
        return true
    }

    fun actingCredits(cast: List<TmdbPersonCreditCast>): List<TmdbPersonCreditCast> = cast.filter(::isRealRole)

    /** Character per title; two parts in one title are joined "A / B". */
    fun characterLines(cast: List<TmdbPersonCreditCast>): Map<String, String> {
        val out = LinkedHashMap<String, MutableList<String>>()
        for (credit in cast) {
            val character = credit.character?.trim()?.takeIf { it.isNotEmpty() } ?: continue
            val list = out.getOrPut(key(credit.mediaType, credit.id)) { mutableListOf() }
            if (list.none { it.equals(character, ignoreCase = true) }) list += character
        }
        return out.mapValues { (_, v) -> v.joinToString(" / ") }
    }

    // ── directors / writers / creators ──

    /** The label a crew credit counts as, or null when it is not a creator/directing/writing credit. */
    fun jobLabel(department: String?, job: String?): String? {
        val dept = department?.trim()?.lowercase(Locale.US).orEmpty()
        val j = job?.trim()?.lowercase(Locale.US).orEmpty()
        if (dept == "creator" || j == "creator") return JOB_CREATOR
        if (j in DIRECTOR_JOBS && (dept.isEmpty() || dept == "directing")) return JOB_DIRECTOR
        if (dept == "writing" || (dept.isEmpty() && j in WRITING_JOBS)) {
            if (j.isEmpty()) return JOB_WRITER
            if (WRITING_EXCLUDE.any { it in j }) return null
            return JOB_WRITER
        }
        return null
    }

    fun creatorCredits(crew: List<TmdbPersonCreditCrew>): List<TmdbPersonCreditCrew> =
        crew.filter { jobLabel(it.department, it.job) != null }

    /** "Creator · Director · Writer" per title, always in that order, each once. */
    fun jobLines(crew: List<TmdbPersonCreditCrew>): Map<String, String> {
        val out = LinkedHashMap<String, MutableSet<String>>()
        for (credit in crew) {
            val label = jobLabel(credit.department, credit.job) ?: continue
            out.getOrPut(key(credit.mediaType, credit.id)) { mutableSetOf() } += label
        }
        return out.mapValues { (_, labels) -> JOB_ORDER.filter { it in labels }.joinToString(" · ") }
    }

    // ── hook used by TmdbMetadataService.fetchPersonDetail ──

    class Pick(
        val movies: List<MetaPreview>,
        val tv: List<MetaPreview>,
        val roleLines: Map<String, String>,
        val dates: Map<String, String>,
        val extra: Extra106 = Extra106() // [fork] round 106
    )

    /** [fork] round 106 FILMOGRAPHY_106: what the sort and the info line need, per "movie:<id>" / "tv:<id>". */
    class Extra106(
        val votes: Map<String, Int> = emptyMap(),
        val creditIds: Map<String, List<String>> = emptyMap(),
        val episodeCounts: Map<String, Int> = emptyMap(),
        val jobLabels: Set<String> = emptySet()
    )

    /** One credit row for [extra106]: map key, votes, credit id, episodes. */
    data class Row106(val key: String, val votes: Int?, val creditId: String?, val episodes: Int?)

    fun extra106(rows: List<Row106>, jobLabels: Set<String> = emptySet()): Extra106 {
        val by = rows.groupBy { it.key }
        return Extra106(
            votes = by.mapValues { (_, r) -> r.maxOf { it.votes ?: 0 } },
            creditIds = by.filterKeys { it.startsWith("tv:") }.mapValues { (_, r) -> r.mapNotNull { it.creditId?.takeIf(String::isNotBlank) }.distinct() },
            // two parts (or two jobs) in one show can share episodes, so the larger number is the honest one
            episodeCounts = by.filterKeys { it.startsWith("tv:") }.mapValues { (_, r) -> r.maxOf { it.episodes ?: 0 } }.filterValues { it > 0 },
            jobLabels = jobLabels
        )
    }

    /** Full release / first-air date ("yyyy-mm-dd") per title, for newest-first ordering. */
    fun releaseDates(pairs: List<Triple<String?, Int, String?>>): Map<String, String> {
        val out = HashMap<String, String>()
        for ((media, id, date) in pairs) {
            val d = date?.trim()?.takeIf { it.length >= 4 } ?: continue
            val k = key(media, id)
            if ((out[k] ?: "") < d) out[k] = d
        }
        return out
    }

    /** Sort key: the full date when known, else the year shown on the card; undated titles sort last. */
    fun sortDate(dates: Map<String, String>, key: String?, releaseInfo: String?): String =
        key?.let { dates[it] }
            ?: releaseInfo?.trim()?.take(4)?.takeIf { y -> y.length == 4 && y.all { it.isDigit() } }
            ?: ""

    // ---- [fork] round 107 FILMOGRAPHY_ROLES_107 ----
    const val ROLE_ACTING = "ACTING"
    const val ROLE_DIRECTING = "DIRECTING"
    const val ROLE_WRITING = "WRITING"
    const val ROLE_CREATING = "CREATING"
    const val ROLE_ALL = "ALL"

    private fun itemKey(item: MetaPreview, tv: Boolean): String? =
        item.id.removePrefix("tmdb:").toIntOrNull()?.let { key(if (tv) "tv" else "movie", it) }

    /**
     * The person by role: acting, directing, writing and shows they created, each only when there is something in it, then
     * everything together. Empty when there is only one kind of work, so no Role pill shows.
     */
    fun roleViews(
        cast: List<TmdbPersonCreditCast>, crew: List<TmdbPersonCreditCrew>,
        castMovies: List<MetaPreview>, castTv: List<MetaPreview>, crewMovies: List<MetaPreview>, crewTv: List<MetaPreview>
    ): List<com.nuvio.tv.domain.model.NuvioCRoleView> {
        fun row(c: TmdbPersonCreditCrew) = Row106(key(c.mediaType, c.id), c.voteCount, c.creditId, c.episodeCount)
        val castRows = cast.map { Row106(key(it.mediaType, it.id), it.voteCount, it.creditId, it.episodeCount) }
        val characters = characterLines(cast)
        val jobs = jobLines(crew)
        val castDates = releaseDates(cast.map { Triple(it.mediaType, it.id, it.releaseDate ?: it.firstAirDate) })
        val crewDates = releaseDates(crew.map { Triple(it.mediaType, it.id, it.releaseDate ?: it.firstAirDate) })
        fun view(role: String, movies: List<MetaPreview>, tv: List<MetaPreview>, lines: Map<String, String>, dates: Map<String, String>, e: Extra106, also: Map<String, String> = emptyMap()) =
            com.nuvio.tv.domain.model.NuvioCRoleView(role, movies, tv, lines, dates, e.votes, e.creditIds, e.episodeCounts, e.jobLabels, also)
        fun job(role: String, label: String): com.nuvio.tv.domain.model.NuvioCRoleView {
            val own = crew.filter { jobLabel(it.department, it.job) == label }
            val keys = own.map { key(it.mediaType, it.id) }.toSet()
            return view(role, crewMovies.filter { itemKey(it, false) in keys }, crewTv.filter { itemKey(it, true) in keys },
                jobs.filterKeys { it in keys }, crewDates, extra106(own.map(::row), jobs.values.toSet()))
        }
        val roles = listOf(
            view(ROLE_ACTING, castMovies, castTv, characters, castDates, extra106(castRows)),
            job(ROLE_DIRECTING, JOB_DIRECTOR), job(ROLE_WRITING, JOB_WRITER), job(ROLE_CREATING, JOB_CREATOR)
        ).filter { it.count > 0 }
        if (roles.size < 2) return emptyList()
        val counted = crew.filter { jobLabel(it.department, it.job) != null }
        return roles + view(
            ROLE_ALL, (castMovies + crewMovies).distinctBy { it.id }, (castTv + crewTv).distinctBy { it.id },
            jobs + characters, crewDates + castDates, extra106(castRows + counted.map(::row), jobs.values.toSet()),
            also = jobs.filterKeys { it in characters }
        )
    }

    /** The role to open on: acting from the cast row; else the one the person is known for, else their largest behind the camera. */
    fun openingRole(roles: List<com.nuvio.tv.domain.model.NuvioCRoleView>, crewList: Boolean, knownFor: String?): String? {
        val acting = roles.firstOrNull { it.role == ROLE_ACTING }
        if (!crewList && acting != null) return acting.role
        val known = when (knownFor?.trim()?.lowercase(Locale.US)) { "directing" -> ROLE_DIRECTING; "writing" -> ROLE_WRITING; "creator" -> ROLE_CREATING; else -> null }
        return (roles.firstOrNull { it.role == known }
            ?: roles.filter { it.role != ROLE_ACTING && it.role != ROLE_ALL }.maxByOrNull { it.count } ?: acting)?.role
    }

    /** The credit lists official code maps (filtered when [active]), and which list the page shows. */
    class Source private constructor(
        val cast: List<TmdbPersonCreditCast>,
        val crew: List<TmdbPersonCreditCrew>,
        private val active: Boolean
    ) {
        /**
         * Null when the switch is off (official choice stands). Opened from the cast row
         * ([preferCrewCredits] false): acting roles only, never crew. Opened as director / writer /
         * creator, or a person known for that: their crew list (acting only if they have none).
         */
        fun pick(
            preferCrewCredits: Boolean?,
            preferCrewFilmography: Boolean,
            castMovies: List<MetaPreview>,
            castTv: List<MetaPreview>,
            crewMovies: List<MetaPreview>,
            crewTv: List<MetaPreview>
        ): Pick? {
            if (!active) return null
            val hasCast = castMovies.isNotEmpty() || castTv.isNotEmpty()
            val hasCrew = crewMovies.isNotEmpty() || crewTv.isNotEmpty()
            val useCrew = when {
                preferCrewCredits == false -> false
                preferCrewFilmography -> hasCrew || !hasCast
                else -> !hasCast && hasCrew
            }
            return if (useCrew) {
                Pick(crewMovies, crewTv, jobLines(crew),
                    releaseDates(crew.map { Triple(it.mediaType, it.id, it.releaseDate ?: it.firstAirDate) }),
                    crew.filter { jobLabel(it.department, it.job) != null }.map { Row106(key(it.mediaType, it.id), it.voteCount, it.creditId, it.episodeCount) }
                        .let { extra106(it, jobLines(crew).values.toSet()) })
            } else {
                Pick(castMovies, castTv, characterLines(cast),
                    releaseDates(cast.map { Triple(it.mediaType, it.id, it.releaseDate ?: it.firstAirDate) }),
                    extra106(cast.map { Row106(key(it.mediaType, it.id), it.voteCount, it.creditId, it.episodeCount) }))
            }
        }

        /** [fork] round 107 FILMOGRAPHY_ROLES_107, see [roleViews]. */
        fun roles(castMovies: List<MetaPreview>, castTv: List<MetaPreview>, crewMovies: List<MetaPreview>, crewTv: List<MetaPreview>) =
            if (active) roleViews(cast, crew, castMovies, castTv, crewMovies, crewTv) else emptyList()

        companion object {
            fun of(credits: TmdbPersonCreditsResponse?, active: Boolean): Source {
                val cast = credits?.cast.orEmpty()
                val crew = credits?.crew.orEmpty()
                return if (active) Source(actingCredits(cast), creatorCredits(crew), true)
                else Source(cast, crew, false)
            }
        }
    }
}
