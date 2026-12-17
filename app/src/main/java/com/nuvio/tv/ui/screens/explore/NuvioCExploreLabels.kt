package com.nuvio.tv.ui.screens.explore

// [fork] Nuvio C round 85 EXPLORE: names, one-line values and the lists behind every filter row (plan L1-L3,
// A2b guards: a genre or theme picked in Genres / Theme is greyed in Leave out and the reverse; a region greys
// its countries; films-only and shows-only filters say so).

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.nuvio.tv.R
import com.nuvio.tv.data.nuvioc.NuvioCExploreAge
import com.nuvio.tv.data.nuvioc.NuvioCExploreFilterId
import com.nuvio.tv.data.nuvioc.NuvioCExploreFilters
import com.nuvio.tv.data.nuvioc.NuvioCExploreGenre
import com.nuvio.tv.data.nuvioc.NuvioCExploreNetwork
import com.nuvio.tv.data.nuvioc.NuvioCExplorePool
import com.nuvio.tv.data.nuvioc.NuvioCExploreProvider
import com.nuvio.tv.data.nuvioc.NuvioCExploreQuery
import com.nuvio.tv.data.nuvioc.NuvioCExploreQuickPick
import com.nuvio.tv.data.nuvioc.NuvioCExploreRegion
import com.nuvio.tv.data.nuvioc.NuvioCExploreRules
import com.nuvio.tv.data.nuvioc.NuvioCExploreStatus
import com.nuvio.tv.data.nuvioc.NuvioCExploreType
import com.nuvio.tv.data.nuvioc.NuvioCRouletteLanguage
import com.nuvio.tv.data.nuvioc.NuvioCRouletteRegion
import com.nuvio.tv.data.nuvioc.NuvioCRouletteTheme
import com.nuvio.tv.data.nuvioc.NuvioCWatchFilter
import com.nuvio.tv.data.nuvioc.covers

/** How a row edits its filter. */
internal enum class ExploreEdit { LIST, RANGE, TOGGLE }

internal fun exploreEditOf(id: NuvioCExploreFilterId): ExploreEdit = when (id) {
    NuvioCExploreFilterId.YEAR, NuvioCExploreFilterId.RATING, NuvioCExploreFilterId.RUNTIME -> ExploreEdit.RANGE
    NuvioCExploreFilterId.AT_HOME, NuvioCExploreFilterId.HIDE_LIBRARY -> ExploreEdit.TOGGLE
    else -> ExploreEdit.LIST
}

@Composable
internal fun exploreFilterName(id: NuvioCExploreFilterId): String = stringResource(
    when (id) {
        NuvioCExploreFilterId.POOL -> R.string.nuvio_c_explore_f_pool
        NuvioCExploreFilterId.GENRES -> R.string.nuvio_c_explore_f_genres
        NuvioCExploreFilterId.THEME -> R.string.nuvio_c_explore_f_theme
        NuvioCExploreFilterId.YEAR -> R.string.nuvio_c_explore_f_year
        NuvioCExploreFilterId.RATING -> R.string.nuvio_c_explore_f_rating
        NuvioCExploreFilterId.LANGUAGE -> R.string.nuvio_c_explore_f_language
        NuvioCExploreFilterId.ORIGIN -> R.string.nuvio_c_explore_f_origin
        NuvioCExploreFilterId.RUNTIME -> R.string.nuvio_c_explore_f_runtime
        NuvioCExploreFilterId.LEAVE_OUT -> R.string.nuvio_c_explore_f_leave_out
        NuvioCExploreFilterId.PEOPLE -> R.string.nuvio_c_explore_f_people
        NuvioCExploreFilterId.STUDIO -> R.string.nuvio_c_explore_f_studio
        NuvioCExploreFilterId.AGE -> R.string.nuvio_c_explore_f_age
        NuvioCExploreFilterId.STATUS -> R.string.nuvio_c_explore_f_status
        NuvioCExploreFilterId.AT_HOME -> R.string.nuvio_c_explore_f_at_home
        NuvioCExploreFilterId.WHERE -> R.string.nuvio_c_explore_f_where
        NuvioCExploreFilterId.HIDE_LIBRARY -> R.string.nuvio_c_explore_f_hide_library
    }
)

@Composable
internal fun exploreGenreLabel(g: NuvioCExploreGenre): String = stringResource(
    when (g) {
        NuvioCExploreGenre.ACTION -> R.string.nuvio_c_explore_g_action
        NuvioCExploreGenre.ADVENTURE -> R.string.nuvio_c_explore_g_adventure
        NuvioCExploreGenre.ANIMATION -> R.string.nuvio_c_explore_g_animation
        NuvioCExploreGenre.COMEDY -> R.string.nuvio_c_explore_g_comedy
        NuvioCExploreGenre.CRIME -> R.string.nuvio_c_explore_g_crime
        NuvioCExploreGenre.DOCUMENTARY -> R.string.nuvio_c_explore_g_documentary
        NuvioCExploreGenre.DRAMA -> R.string.nuvio_c_explore_g_drama
        NuvioCExploreGenre.FAMILY -> R.string.nuvio_c_explore_g_family
        NuvioCExploreGenre.FANTASY -> R.string.nuvio_c_explore_g_fantasy
        NuvioCExploreGenre.HISTORY -> R.string.nuvio_c_explore_g_history
        NuvioCExploreGenre.HORROR -> R.string.nuvio_c_explore_g_horror
        NuvioCExploreGenre.MUSIC -> R.string.nuvio_c_explore_g_music
        NuvioCExploreGenre.MYSTERY -> R.string.nuvio_c_explore_g_mystery
        NuvioCExploreGenre.ROMANCE -> R.string.nuvio_c_explore_g_romance
        NuvioCExploreGenre.SCI_FI -> R.string.nuvio_c_explore_g_sci_fi
        NuvioCExploreGenre.THRILLER -> R.string.nuvio_c_explore_g_thriller
        NuvioCExploreGenre.WAR -> R.string.nuvio_c_explore_g_war
        NuvioCExploreGenre.WESTERN -> R.string.nuvio_c_explore_g_western
        NuvioCExploreGenre.KIDS -> R.string.nuvio_c_explore_g_kids
        NuvioCExploreGenre.REALITY -> R.string.nuvio_c_explore_g_reality
    }
)

@Composable
internal fun exploreQuickPickLabel(q: NuvioCExploreQuickPick): String = stringResource(
    when (q) {
        NuvioCExploreQuickPick.FEEL_GOOD -> R.string.nuvio_c_explore_q_feel_good
        NuvioCExploreQuickPick.EDGE -> R.string.nuvio_c_explore_q_edge
        NuvioCExploreQuickPick.DARK -> R.string.nuvio_c_explore_q_dark
        NuvioCExploreQuickPick.MIND_BENDING -> R.string.nuvio_c_explore_q_mind_bending
    }
)

@Composable
internal fun explorePoolLabel(p: NuvioCExplorePool): String = stringResource(
    when (p) {
        NuvioCExplorePool.MAINSTREAM -> R.string.nuvio_c_explore_pool_mainstream
        NuvioCExplorePool.WIDE -> R.string.nuvio_c_explore_pool_wide
        NuvioCExplorePool.DEEP_CUTS -> R.string.nuvio_c_explore_pool_deep
        NuvioCExplorePool.EVERYTHING -> R.string.nuvio_c_explore_pool_everything
    }
)

@Composable
internal fun explorePoolHint(p: NuvioCExplorePool): String = stringResource(
    when (p) {
        NuvioCExplorePool.MAINSTREAM -> R.string.nuvio_c_explore_pool_mainstream_hint
        NuvioCExplorePool.WIDE -> R.string.nuvio_c_explore_pool_wide_hint
        NuvioCExplorePool.DEEP_CUTS -> R.string.nuvio_c_explore_pool_deep_hint
        NuvioCExplorePool.EVERYTHING -> R.string.nuvio_c_explore_pool_everything_hint
    }
)

@Composable
internal fun exploreAgeLabel(a: NuvioCExploreAge): String = stringResource(
    when (a) {
        NuvioCExploreAge.ANY -> R.string.nuvio_c_explore_age_any
        NuvioCExploreAge.FAMILY -> R.string.nuvio_c_explore_age_family
        NuvioCExploreAge.TEENS -> R.string.nuvio_c_explore_age_teens
        NuvioCExploreAge.ADULTS -> R.string.nuvio_c_explore_age_adults
    }
)

@Composable
internal fun exploreStatusLabel(s: NuvioCExploreStatus): String = stringResource(
    when (s) {
        NuvioCExploreStatus.RETURNING -> R.string.nuvio_c_explore_status_returning
        NuvioCExploreStatus.ENDED -> R.string.nuvio_c_explore_status_ended
        NuvioCExploreStatus.MINISERIES -> R.string.nuvio_c_explore_status_miniseries
    }
)

@Composable
internal fun exploreSortLabel(s: NuvioCExploreQuery.Sort): String = stringResource(
    when (s) {
        NuvioCExploreQuery.Sort.POPULAR -> R.string.nuvio_c_explore_sort_popular
        NuvioCExploreQuery.Sort.RATED -> R.string.nuvio_c_explore_sort_rated
        NuvioCExploreQuery.Sort.VOTES -> R.string.nuvio_c_explore_sort_votes
        NuvioCExploreQuery.Sort.NEWEST -> R.string.nuvio_c_explore_sort_newest
        NuvioCExploreQuery.Sort.OLDEST -> R.string.nuvio_c_explore_sort_oldest
        NuvioCExploreQuery.Sort.AZ -> R.string.nuvio_c_explore_sort_az
    }
)

@Composable
internal fun exploreTypeLabel(t: NuvioCExploreType): String =
    stringResource(if (t.movie) R.string.nuvio_c_explore_movies else R.string.nuvio_c_explore_shows)

@Composable
internal fun exploreWatchLabel(w: NuvioCWatchFilter): String = stringResource(
    when (w) {
        NuvioCWatchFilter.UNWATCHED -> R.string.nuvio_c_explore_unwatched
        NuvioCWatchFilter.WATCHED -> R.string.nuvio_c_explore_watched
        NuvioCWatchFilter.ALL -> R.string.nuvio_c_explore_all_titles
    }
)

/** "films" / "shows" in running text. */
@Composable
internal fun exploreNoun(t: NuvioCExploreType): String =
    stringResource(if (t.movie) R.string.nuvio_c_explore_noun_films else R.string.nuvio_c_explore_noun_shows)

/** [fork] round 86b: "film" / "show" for exactly one match, else the plural. */
@Composable
internal fun exploreNoun(t: NuvioCExploreType, n: Int): String =
    if (n == 1) stringResource(if (t.movie) R.string.nuvio_c_explore_noun_film else R.string.nuvio_c_explore_noun_show) else exploreNoun(t)

internal fun exploreNumber(n: Int): String = java.text.NumberFormat.getIntegerInstance().format(n)

internal fun exploreRatingText(v: Float): String = if (v == v.toInt().toFloat()) "${v.toInt()}.0" else v.toString()

// ---- one-line values -------------------------------------------------------------------------------------

@Composable
internal fun exploreYearValue(f: NuvioCExploreFilters): String {
    val from = f.yearFrom
    val to = f.yearTo
    return when {
        from == null && to == null -> stringResource(R.string.nuvio_c_explore_any)
        from != null && to == null -> stringResource(R.string.nuvio_c_explore_year_from, from)
        from == null && to != null -> stringResource(R.string.nuvio_c_explore_year_to, to)
        from == to -> from.toString()
        else -> stringResource(R.string.nuvio_c_explore_year_range, from!!, to!!)
    }
}

@Composable
internal fun exploreRatingValue(f: NuvioCExploreFilters): String {
    val from = f.ratingFrom
    val to = f.ratingTo
    return when {
        from == null && to == null -> stringResource(R.string.nuvio_c_explore_any)
        from != null && to == null -> stringResource(R.string.nuvio_c_explore_rating_from, exploreRatingText(from))
        from == null && to != null -> stringResource(R.string.nuvio_c_explore_rating_to, exploreRatingText(to))
        else -> stringResource(R.string.nuvio_c_explore_rating_range, exploreRatingText(from!!), exploreRatingText(to!!))
    }
}

@Composable
internal fun exploreRuntimeValue(f: NuvioCExploreFilters): String {
    val from = f.runtimeFrom
    val to = f.runtimeTo
    return when {
        from == null && to == null -> stringResource(R.string.nuvio_c_explore_any)
        from != null && to == null -> stringResource(R.string.nuvio_c_explore_runtime_from, from)
        from == null && to != null -> stringResource(R.string.nuvio_c_explore_runtime_to, to)
        else -> stringResource(R.string.nuvio_c_explore_runtime_range, from!!, to!!)
    }
}

/** One-line value of a filter row ("Crime, Thriller +2", "2000 to now", "Wide"). */
@Composable
internal fun exploreValue(id: NuvioCExploreFilterId, f: NuvioCExploreFilters, type: NuvioCExploreType): String {
    val any = stringResource(R.string.nuvio_c_explore_any)
    if (!id.applies(type)) return stringResource(if (type.movie) R.string.nuvio_c_explore_shows_only else R.string.nuvio_c_explore_films_only)
    return when (id) {
        NuvioCExploreFilterId.POOL -> explorePoolLabel(f.poolValue)
        NuvioCExploreFilterId.GENRES -> {
            val q = NuvioCExploreQuickPick.matching(f.genres.toSet(), f.genresAll)
            if (q != null) exploreQuickPickLabel(q)
            else NuvioCExploreRules.picksText(f.genreValues.map { exploreGenreLabel(it) }, any).let {
                if (f.genresAll && f.genres.size > 1) stringResource(R.string.nuvio_c_explore_all_of, it) else it
            }
        }
        NuvioCExploreFilterId.THEME -> NuvioCExploreRules.picksText(f.themeValues.map { exploreThemeLabel(it) } + f.keywords.map { it.name }, any)
        NuvioCExploreFilterId.YEAR -> exploreYearValue(f)
        NuvioCExploreFilterId.RATING -> exploreRatingValue(f)
        NuvioCExploreFilterId.LANGUAGE -> NuvioCExploreRules.picksText(f.languageValues.map { exploreLanguageLabel(it) }, any)
        NuvioCExploreFilterId.ORIGIN -> NuvioCExploreRules.picksText(f.originValues.map { exploreRegionLabel(it) }, any)
        NuvioCExploreFilterId.RUNTIME -> exploreRuntimeValue(f)
        NuvioCExploreFilterId.LEAVE_OUT -> NuvioCExploreRules.picksText(
            f.leaveGenres.mapNotNull { NuvioCExploreGenre.of(it) }.map { exploreGenreLabel(it) } + f.leaveThemeValues.map { exploreThemeLabel(it) },
            stringResource(R.string.nuvio_c_explore_nothing)
        )
        NuvioCExploreFilterId.PEOPLE -> NuvioCExploreRules.picksText(f.people.map { it.name }, any)
        NuvioCExploreFilterId.STUDIO -> NuvioCExploreRules.picksText(f.companies.map { it.name } + f.networkValues.map { it.label }, any)
        NuvioCExploreFilterId.AGE -> exploreAgeLabel(f.ageValue)
        NuvioCExploreFilterId.STATUS -> NuvioCExploreRules.picksText(f.statusValues.map { exploreStatusLabel(it) }, any)
        NuvioCExploreFilterId.AT_HOME, NuvioCExploreFilterId.HIDE_LIBRARY ->
            stringResource(if (f.isSet(id)) R.string.nuvio_c_explore_on else R.string.nuvio_c_explore_off)
        NuvioCExploreFilterId.WHERE -> NuvioCExploreRules.picksText(f.providerValues.map { it.label }, stringResource(R.string.nuvio_c_explore_off))
    }
}

/** Grey hint under a row's name in All filters (region fallbacks, what a filter needs). */
@Composable
internal fun exploreHint(id: NuvioCExploreFilterId, f: NuvioCExploreFilters, region: NuvioCExploreRegion): String? = when (id) {
    NuvioCExploreFilterId.POOL -> if (com.nuvio.tv.NuvioCFeatures.EXPLORE_POOL_PLAIN) null else explorePoolHint(f.poolValue)
    NuvioCExploreFilterId.AGE -> if (region.ageFallback) stringResource(R.string.nuvio_c_explore_us_ratings) else null
    NuvioCExploreFilterId.AT_HOME -> if (region.releaseFallback) stringResource(R.string.nuvio_c_explore_us_release) else null
    NuvioCExploreFilterId.WHERE -> if (region.watchFallback) stringResource(R.string.nuvio_c_explore_us_services) else null
    else -> null
}

// ---- the lists ---------------------------------------------------------------------------------------------

/**
 * The lines of a filter's list. [change] applies a new filter set; [search] opens the keyword / people /
 * company search ("keyword", "person", "company").
 */
@Composable
internal fun exploreOptions(
    id: NuvioCExploreFilterId,
    f: NuvioCExploreFilters,
    type: NuvioCExploreType,
    change: (NuvioCExploreFilters) -> Unit,
    search: (String) -> Unit
): List<ExploreOpt> {
    val movie = type.movie
    val inOther = stringResource(R.string.nuvio_c_explore_in_leave_out)
    val inGenres = stringResource(R.string.nuvio_c_explore_in_genres)
    val inTheme = stringResource(R.string.nuvio_c_explore_in_theme)
    val notForType = stringResource(if (movie) R.string.nuvio_c_explore_shows_only else R.string.nuvio_c_explore_films_only)
    return when (id) {
        // [fork] round 86 EXPLORE_POOL_PLAIN: plain words, one font, no hint lines; a caption heads the list.
        NuvioCExploreFilterId.POOL -> NuvioCExplorePool.entries.mapIndexed { i, p ->
            if (com.nuvio.tv.NuvioCFeatures.EXPLORE_POOL_PLAIN) ExploreOpt(explorePoolLabel(p), picked = f.poolValue == p, header = if (i == 0) stringResource(R.string.nuvio_c_explore_pool_caption) else null) { change(f.copy(pool = p.key)) }
            else ExploreOpt(explorePoolLabel(p), picked = f.poolValue == p, hint = explorePoolHint(p)) { change(f.copy(pool = p.key)) }
        }
        NuvioCExploreFilterId.GENRES -> buildList {
            add(ExploreOpt(stringResource(R.string.nuvio_c_explore_any_genre), picked = f.genres.isEmpty()) { change(f.withGenres(emptyList(), all = false)) })
            add(ExploreOpt(stringResource(R.string.nuvio_c_explore_one_of), picked = !f.genresAll, header = stringResource(R.string.nuvio_c_explore_match), stays = true) { change(f.copy(genresAll = false)) })
            add(ExploreOpt(stringResource(R.string.nuvio_c_explore_all_of_them), picked = f.genresAll, stays = true) { change(f.copy(genresAll = true)) })
            val quick = NuvioCExploreQuickPick.matching(f.genres.toSet(), f.genresAll)
            NuvioCExploreQuickPick.entries.forEachIndexed { i, q ->
                add(ExploreOpt(exploreQuickPickLabel(q), picked = quick == q, header = if (i == 0) stringResource(R.string.nuvio_c_explore_quick_picks) else null, stays = true) { change(f.withQuickPick(q)) })
            }
            NuvioCExploreGenre.entries.filter { it.id(movie) != null }.forEachIndexed { i, g ->
                val left = g.key in f.leaveGenres
                add(ExploreOpt(exploreGenreLabel(g), picked = g.key in f.genres, header = if (i == 0) stringResource(R.string.nuvio_c_explore_f_genres) else null,
                    enabled = !left, hint = if (left) inOther else null, stays = true) {
                    change(f.withGenres(if (g.key in f.genres) f.genres - g.key else f.genres + g.key))
                })
            }
        }
        NuvioCExploreFilterId.THEME -> buildList {
            add(ExploreOpt(stringResource(R.string.nuvio_c_explore_any_theme), picked = f.themes.isEmpty() && f.keywords.isEmpty()) { change(f.copy(themes = emptyList(), keywords = emptyList())) })
            add(ExploreOpt(stringResource(R.string.nuvio_c_explore_search_keyword)) { search("keyword") })
            f.keywords.forEach { k -> add(ExploreOpt(k.name, picked = true, stays = true) { change(f.copy(keywords = f.keywords - k)) }) }
            NuvioCRouletteTheme.entries.filter { it != NuvioCRouletteTheme.ANY }.forEach { t ->
                val left = t.key in f.leaveThemes
                add(ExploreOpt(exploreThemeLabel(t), picked = t.key in f.themes, enabled = !left, hint = if (left) inOther else null, stays = true) {
                    change(f.withThemes(if (t.key in f.themes) f.themes - t.key else f.themes + t.key))
                })
            }
        }
        NuvioCExploreFilterId.LANGUAGE -> buildList {
            add(ExploreOpt(stringResource(R.string.nuvio_c_explore_any_language), picked = f.languages.isEmpty()) { change(f.copy(languages = emptyList())) })
            NuvioCRouletteLanguage.entries.forEach { l ->
                add(ExploreOpt(exploreLanguageLabel(l), picked = l.key in f.languages, stays = true) {
                    change(f.copy(languages = if (l.key in f.languages) f.languages - l.key else f.languages + l.key))
                })
            }
        }
        NuvioCExploreFilterId.ORIGIN -> buildList {
            add(ExploreOpt(stringResource(R.string.nuvio_c_refine_anywhere), picked = f.origins.isEmpty()) { change(f.copy(origins = emptyList())) })
            val regions = NuvioCRouletteRegion.entries.filter { it != NuvioCRouletteRegion.ANY }.sortedBy { if (it.isCountry) 1 else 0 }
            val picked = f.originValues
            val regionsHeader = stringResource(R.string.nuvio_c_refine_regions)
            val countriesHeader = stringResource(R.string.nuvio_c_refine_countries)
            val inRegion = stringResource(R.string.nuvio_c_explore_in_region)
            regions.forEachIndexed { i, r ->
                val header = when {
                    i == 0 -> regionsHeader
                    r.isCountry && !regions[i - 1].isCountry -> countriesHeader
                    else -> null
                }
                val covered = r.isCountry && picked.any { !it.isCountry && it.covers(r) }
                add(ExploreOpt(exploreRegionLabel(r), picked = r in picked || covered, header = header, enabled = !covered, hint = if (covered) inRegion else null, stays = true) {
                    change(f.withOriginToggled(r))
                })
            }
        }
        NuvioCExploreFilterId.LEAVE_OUT -> buildList {
            add(ExploreOpt(stringResource(R.string.nuvio_c_explore_nothing), picked = !f.isSet(id)) { change(f.withLeaveOut(emptyList(), emptyList())) })
            NuvioCExploreGenre.entries.filter { it.id(movie) != null }.forEachIndexed { i, g ->
                val wanted = g.key in f.genres
                add(ExploreOpt(exploreGenreLabel(g), picked = g.key in f.leaveGenres, header = if (i == 0) stringResource(R.string.nuvio_c_explore_f_genres) else null,
                    enabled = !wanted, hint = if (wanted) inGenres else null, stays = true) {
                    change(f.withLeaveOut(if (g.key in f.leaveGenres) f.leaveGenres - g.key else f.leaveGenres + g.key, f.leaveThemes))
                })
            }
            NuvioCRouletteTheme.entries.filter { it != NuvioCRouletteTheme.ANY }.forEachIndexed { i, t ->
                val wanted = t.key in f.themes
                add(ExploreOpt(exploreThemeLabel(t), picked = t.key in f.leaveThemes, header = if (i == 0) stringResource(R.string.nuvio_c_explore_themes) else null,
                    enabled = !wanted, hint = if (wanted) inTheme else null, stays = true) {
                    change(f.withLeaveOut(f.leaveGenres, if (t.key in f.leaveThemes) f.leaveThemes - t.key else f.leaveThemes + t.key))
                })
            }
        }
        NuvioCExploreFilterId.PEOPLE -> buildList {
            add(ExploreOpt(stringResource(R.string.nuvio_c_explore_anyone), picked = f.people.isEmpty()) { change(f.copy(people = emptyList())) })
            add(ExploreOpt(stringResource(R.string.nuvio_c_explore_search_people)) { search("person") })
            f.people.forEach { p -> add(ExploreOpt(p.name, picked = true, stays = true) { change(f.copy(people = f.people - p)) }) }
        }
        NuvioCExploreFilterId.STUDIO -> buildList {
            add(ExploreOpt(stringResource(R.string.nuvio_c_explore_any), picked = !f.isSet(id)) { change(f.copy(companies = emptyList(), networks = emptyList())) })
            add(ExploreOpt(stringResource(R.string.nuvio_c_explore_search_studio)) { search("company") })
            f.companies.forEach { c -> add(ExploreOpt(c.name, picked = true, stays = true) { change(f.copy(companies = f.companies - c)) }) }
            NuvioCExploreNetwork.entries.forEachIndexed { i, n ->
                add(ExploreOpt(n.label, picked = n.key in f.networks, header = if (i == 0) stringResource(R.string.nuvio_c_explore_networks) else null,
                    enabled = !movie, hint = if (movie) notForType else null, stays = true) {
                    change(f.copy(networks = if (n.key in f.networks) f.networks - n.key else f.networks + n.key))
                })
            }
        }
        NuvioCExploreFilterId.AGE -> NuvioCExploreAge.entries.map { a ->
            ExploreOpt(exploreAgeLabel(a), picked = f.ageValue == a) { change(f.copy(age = a.key)) }
        }
        NuvioCExploreFilterId.STATUS -> buildList {
            add(ExploreOpt(stringResource(R.string.nuvio_c_explore_any), picked = f.showStatus.isEmpty()) { change(f.copy(showStatus = emptyList())) })
            NuvioCExploreStatus.entries.forEach { s ->
                add(ExploreOpt(exploreStatusLabel(s), picked = s.key in f.showStatus, stays = true) {
                    change(f.copy(showStatus = if (s.key in f.showStatus) f.showStatus - s.key else f.showStatus + s.key))
                })
            }
        }
        NuvioCExploreFilterId.WHERE -> buildList {
            add(ExploreOpt(stringResource(R.string.nuvio_c_explore_off), picked = f.providers.isEmpty()) { change(f.copy(providers = emptyList())) })
            NuvioCExploreProvider.entries.forEach { p ->
                add(ExploreOpt(p.label, picked = p.key in f.providers, stays = true) {
                    change(f.copy(providers = if (p.key in f.providers) f.providers - p.key else f.providers + p.key))
                })
            }
        }
        else -> emptyList()
    }
}

// ---- ranges (Year, Rating, Runtime): stops, so Left / Right snap (1 year, 0.5 rating, 15 min) ----------------

internal data class ExploreRange(val stops: List<Float>, val from: Int, val to: Int) {
    /** 0..1 of a stop index. */
    fun frac(i: Int): Float = if (stops.size <= 1) 0f else i.toFloat() / (stops.size - 1)
}

internal fun exploreRangeOf(id: NuvioCExploreFilterId, f: NuvioCExploreFilters, type: NuvioCExploreType): ExploreRange {
    val thisYear = java.time.LocalDate.now().year
    return when (id) {
        NuvioCExploreFilterId.YEAR -> {
            val stops = (NuvioCExploreFilters.YEAR_MIN..thisYear).map { it.toFloat() }
            ExploreRange(stops, stops.indexOf((f.yearFrom ?: NuvioCExploreFilters.YEAR_MIN).toFloat()).coerceAtLeast(0), stops.indexOf((f.yearTo ?: thisYear).toFloat()).let { if (it < 0) stops.lastIndex else it })
        }
        NuvioCExploreFilterId.RATING -> {
            val stops = (0..20).map { it / 2f }
            ExploreRange(stops, ((f.ratingFrom ?: 0f) * 2).toInt().coerceIn(0, 20), ((f.ratingTo ?: 10f) * 2).toInt().coerceIn(0, 20))
        }
        else -> {
            val stops = if (type.movie) listOf(40f) + (60..NuvioCExploreFilters.RUNTIME_MAX step 15).map { it.toFloat() }
                else (0..NuvioCExploreFilters.RUNTIME_MAX step 15).map { it.toFloat() }
            fun near(v: Int?, dflt: Int): Int = if (v == null) dflt else stops.indices.minByOrNull { kotlin.math.abs(stops[it] - v) } ?: dflt
            ExploreRange(stops, near(f.runtimeFrom, 0), near(f.runtimeTo, stops.lastIndex))
        }
    }
}

/** A range back into the filters; an end at its outer stop means open (Any). */
internal fun exploreApplyRange(id: NuvioCExploreFilterId, f: NuvioCExploreFilters, r: ExploreRange): NuvioCExploreFilters {
    val from = r.stops[r.from]
    val to = r.stops[r.to]
    val openFrom = r.from == 0
    val openTo = r.to == r.stops.lastIndex
    return when (id) {
        NuvioCExploreFilterId.YEAR -> f.copy(yearFrom = if (openFrom) null else from.toInt(), yearTo = if (openTo) null else to.toInt())
        NuvioCExploreFilterId.RATING -> f.copy(ratingFrom = if (openFrom) null else from, ratingTo = if (openTo) null else to)
        else -> f.copy(runtimeFrom = if (openFrom) null else from.toInt(), runtimeTo = if (openTo) null else to.toInt())
    }
}
