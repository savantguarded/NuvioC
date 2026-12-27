package com.nuvio.tv.ui.screens.home

// [fork] Nuvio C round 123 FEATURED_LOOK_123: the Featured carousel in the details page's order: context line, logo, tagline
// (NuvioCHomeFeatured.kt), then year • age rating • seasons or length, genre pills, three lines of synopsis, and the buttons with
// the ratings on the right. No quality badges here.

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Text
import com.nuvio.tv.R
import com.nuvio.tv.core.di.NuvioCFeaturedInfo
import com.nuvio.tv.core.nuvioc.NuvioCRound123Rules
import com.nuvio.tv.domain.model.MetaPreview
import com.nuvio.tv.ui.components.NuvioCHeroSpec
import com.nuvio.tv.ui.screens.detail.NuvioCFactsRow123
import com.nuvio.tv.ui.screens.detail.NuvioCFoot123
import com.nuvio.tv.ui.screens.detail.NuvioCGenrePills123
import com.nuvio.tv.ui.screens.detail.NuvioCHero123
import com.nuvio.tv.ui.screens.detail.nuvioCRuntimeHrMin
import com.nuvio.tv.ui.screens.detail.nuvioCSynopsisStyle123
import com.nuvio.tv.ui.screens.detail.nuvioCYearText
import com.nuvio.tv.ui.theme.NuvioTheme
import com.nuvio.tv.ui.util.localizedGenreLabel

private val SYNOPSIS_LINES = if (com.nuvio.tv.NuvioCFeatures.SYNOPSIS_LINES_126) 3 else 2

/** The lines between the tagline and the buttons. */
@Composable
internal fun NuvioCFeaturedLines123(item: MetaPreview, info: NuvioCFeaturedInfo?, isSeries: Boolean, slideIn: Boolean) {
    val context = LocalContext.current
    val seasonCount = if (isSeries) info?.seasons ?: info?.latestSeason ?: item.seasonCount else null
    val certificate = info?.certificate ?: item.ageRating
    val facts = remember(item.id, item.releaseInfo, item.runtime, seasonCount, certificate) {
        NuvioCRound123Rules.facts(
            year = nuvioCYearText(item.releaseInfo),
            ageRating = certificate,
            seasons = seasonCount?.takeIf { it > 0 }?.let { context.resources.getQuantityString(R.plurals.nuvio_c_featured_seasons, it, it) },
            length = nuvioCRuntimeHrMin(item.runtime)
        )
    }
    NuvioCLateLine108(item.id, facts.isNotEmpty(), slideIn) { NuvioCFactsRow123(facts, Modifier.padding(top = 9.dp)) }
    val genres = remember(item.id, item.genres) { item.genres.filter { it.isNotBlank() }.take(3).map { localizedGenreLabel(context, it) } }
    NuvioCLateLine108(item.id, genres.isNotEmpty(), slideIn) { NuvioCGenrePills123(genres, null, Modifier.padding(top = 10.dp)) }
    val synopsis = remember(item.id, item.description) { item.description?.let { NuvioCHeroSpec.homeSynopsis(it) } }
    if (!synopsis.isNullOrBlank()) Text(
        text = synopsis,
        style = nuvioCSynopsisStyle123(),
        color = NuvioTheme.colors.TextPrimary.copy(alpha = NuvioCHeroSpec.DETAIL_SYNOPSIS_ALPHA),
        maxLines = SYNOPSIS_LINES,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.padding(top = 11.dp).fillMaxWidth(NuvioCHero123.TEXT_WIDTH)
    )
}

/** The buttons, with [ratings] at the right end of their line; off = the buttons alone, as before. */
@Composable
internal fun NuvioCFeaturedFoot123(on: Boolean, ratings: @Composable () -> Unit, buttons: @Composable () -> Unit) {
    if (!on) { buttons(); return }
    NuvioCFoot123(side = ratings, buttons = buttons)
}
