package com.nuvio.tv.domain.model

import androidx.compose.runtime.Immutable

@Immutable
data class PersonDetail(
    val tmdbId: Int,
    val name: String,
    val biography: String?,
    val birthday: String?,
    val deathday: String?,
    val placeOfBirth: String?,
    val profilePhoto: String?,
    val knownFor: String?,
    val movieCredits: List<MetaPreview>,
    val tvCredits: List<MetaPreview>,
    /** [fork] Nuvio C: line under each title (character or "Director · Writer"), keyed "movie:<id>" / "tv:<id>". */
    val nuvioCRoleLines: Map<String, String> = emptyMap(),
    /** [fork] Nuvio C: full release / first-air date per title (same keys), for newest-first order. */
    val nuvioCDates: Map<String, String> = emptyMap(),
    /** [fork] round 106 FILMOGRAPHY_106 (same keys): TMDB vote counts, credit ids, episodes per show, and which role lines are jobs. */
    val nuvioCVotes: Map<String, Int> = emptyMap(),
    val nuvioCCreditIds: Map<String, List<String>> = emptyMap(),
    val nuvioCEpisodeCounts: Map<String, Int> = emptyMap(),
    val nuvioCJobLabels: Set<String> = emptySet(),
    /** [fork] round 107 FILMOGRAPHY_ROLES_107: Everything only, the job in a title the person also acts in. */
    val nuvioCAlsoJobs: Map<String, String> = emptyMap(),
    /** The same person seen by one role each; empty for people with one kind of work. [nuvioCRole] is the one to open on. */
    val nuvioCRoles: List<NuvioCRoleView> = emptyList(),
    val nuvioCRole: String? = null
) {
    /** This page showing only what belongs to [role]; itself when there is no such role. */
    fun nuvioCAs(role: String?): PersonDetail = nuvioCRoles.firstOrNull { it.role == role }?.let { v ->
        copy(
            movieCredits = v.movies, tvCredits = v.tv, nuvioCRoleLines = v.roleLines, nuvioCDates = v.dates, nuvioCVotes = v.votes,
            nuvioCCreditIds = v.creditIds, nuvioCEpisodeCounts = v.episodeCounts, nuvioCJobLabels = v.jobLabels, nuvioCAlsoJobs = v.alsoJobs
        )
    } ?: this
}

/** [fork] round 107: one role of a person, with the same maps [PersonDetail] has. */
@Immutable
data class NuvioCRoleView(
    val role: String,
    val movies: List<MetaPreview>,
    val tv: List<MetaPreview>,
    val roleLines: Map<String, String>,
    val dates: Map<String, String>,
    val votes: Map<String, Int>,
    val creditIds: Map<String, List<String>>,
    val episodeCounts: Map<String, Int>,
    val jobLabels: Set<String> = emptySet(),
    val alsoJobs: Map<String, String> = emptyMap()
) {
    val count: Int get() = movies.size + tv.size
}
