package com.nuvio.tv.ui.screens.detail

// [fork] Nuvio C round 123 DETAILS_HERO_123 / FEATURED_LOOK_123: the details page's top, and the same parts for the Featured
// carousel. Order: logo, tagline, facts with the quality badges, genre pills, synopsis, then the buttons with the ratings on
// the right of the same line. HeroSection.kt keeps the logo, the buttons and what they do; the look is here.

import androidx.compose.runtime.State
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFontFamilyResolver
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.nuvio.tv.NuvioCFeatures
import com.nuvio.tv.R
import com.nuvio.tv.core.nuvioc.NuvioCRound123Rules
import com.nuvio.tv.domain.model.ContentType
import com.nuvio.tv.domain.model.MDBListRatings
import com.nuvio.tv.domain.model.Meta
import com.nuvio.tv.ui.components.MDBListRatingsRow
import com.nuvio.tv.ui.components.NuvioCBadge69
import com.nuvio.tv.ui.components.NuvioCHeroSpec
import com.nuvio.tv.ui.components.SynopsisDescription
import com.nuvio.tv.ui.components.nuvioCFade122
import com.nuvio.tv.ui.components.rememberNuvioCFade122
import com.nuvio.tv.ui.theme.NuvioTheme
import com.nuvio.tv.ui.theme.nuvioCWeighted
import com.nuvio.tv.ui.util.localizedGenreLabel

internal object NuvioCHero123 {
    /** Play, Details and the round buttons. */
    val BUTTON = 36.dp
    val BUTTON_GAP = 8.dp
    val GLYPH = 18.dp
    val VECTOR_GLYPH = 19.dp
    val PLAY_ICON = 15.dp
    val PLAY_PADDING = PaddingValues(start = 15.dp, end = 17.dp)
    /** The block's foot to the screen's foot. */
    val FOOT = 36.dp
    val LOGO_GAP = 12.dp
    val SYNOPSIS_GAP = 18.dp
    /** Tagline and synopsis: 57% of the screen, as a share of the page between its margins. */
    const val TEXT_WIDTH = 0.62f
    val SYNOPSIS_LINES = if (NuvioCFeatures.SYNOPSIS_LINES_126) 7 else 4
    val RATINGS_GAP = 24.dp
    val DOT = 3.5.dp
    val DOT_SPACE = 7.5.dp
}

/** True inside the new hero and carousel: the shared buttons take their new size, colours and names. */
internal val LocalNuvioCHero123 = staticCompositionLocalOf { false }

/** Where Up goes from a button: the synopsis when it is cut, nowhere otherwise. */
internal val LocalNuvioCHeroUp123 = compositionLocalOf<FocusRequester?> { null }

/** The new look for [content], with your font drawn in its real weights. */
@Composable
internal fun NuvioCHeroScope123(on: Boolean, content: @Composable () -> Unit) {
    if (!on) { content(); return }
    // round 126 HERO_LIGHT_126: no theme of its own any more. It drew everything a step bolder than the rest of the app, and
    // the first page opened had to load a copy of the font for each thickness.
    val arrow = remember { NuvioCHeroFocus123() } // round 141: shared by the arrow and the buttons
    CompositionLocalProvider(LocalNuvioCHero123 provides true, LocalNuvioCArrow141 provides arrow, content = content); return
}

/** Round 126: the few words that stay a touch stronger than the text around them. One thickness, so one extra font to load. */
@Composable
internal fun TextStyle.nuvioCStrong126(): TextStyle =
    copy(fontFamily = nuvioCWeighted(fontFamily) ?: fontFamily, fontWeight = FontWeight.Medium)

// ---- buttons ----

/** A round button's colours: on = a tint of the accent with the icon in it, off = soft white. Focus only strengthens the fill; the ring says where you are. */
internal class NuvioCButtonLook123(val container: Color, val focused: Color, val content: Color, val focusedContent: Color)

/** Null outside the new look. */
@Composable
internal fun nuvioCButtonLook123(on: Boolean): NuvioCButtonLook123? {
    if (!LocalNuvioCHero123.current) return null
    val accent = NuvioTheme.colors.Secondary
    return remember(on, accent) {
        if (on) lerp(accent, Color.White, 0.3f).let { NuvioCButtonLook123(accent.copy(alpha = 0.30f), accent.copy(alpha = 0.46f), it, it) }
        else NuvioCButtonLook123(Color.White.copy(alpha = 0.13f), Color.White.copy(alpha = 0.26f), Color.White.copy(alpha = 0.92f), Color.White)
    }
}

/**
 * The buttons, with [side] (the ratings) at the right end of the same line. When the two don't fit, [side] takes a line of its
 * own above, so nothing is left out.
 */
@Composable
internal fun NuvioCFoot123(side: @Composable () -> Unit, modifier: Modifier = Modifier, buttons: @Composable () -> Unit) {
    Layout(contents = listOf(buttons, side), modifier = modifier.fillMaxWidth()) { (buttonParts, sideParts), constraints ->
        val loose = Constraints(maxWidth = constraints.maxWidth)
        val b = buttonParts.map { it.measure(loose) }
        val s = sideParts.map { it.measure(loose) }
        val bw = b.maxOfOrNull { it.width } ?: 0
        val bh = b.maxOfOrNull { it.height } ?: 0
        val sw = s.maxOfOrNull { it.width } ?: 0
        val sh = s.maxOfOrNull { it.height } ?: 0
        val gap = NuvioCHero123.RATINGS_GAP.roundToPx()
        val width = if (constraints.hasBoundedWidth) constraints.maxWidth else bw + gap + sw
        if (sw == 0 || NuvioCRound123Rules.sameLine(width, bw, sw, gap)) {
            val h = maxOf(bh, sh)
            layout(width, h) {
                b.forEach { it.placeRelative(0, (h - it.height) / 2) }
                s.forEach { it.placeRelative(width - it.width, (h - it.height) / 2) }
            }
        } else {
            val between = 12.dp.roundToPx()
            layout(width, sh + between + bh) {
                s.forEach { it.placeRelative(0, 0) }
                b.forEach { it.placeRelative(0, sh + between) }
            }
        }
    }
}

/** The details page's button line: [up] = where Up goes from a button. */
@Composable
internal fun NuvioCHeroButtons123(up: FocusRequester?, ratings: @Composable () -> Unit, buttons: @Composable () -> Unit) {
    if (!NuvioCFeatures.DETAILS_HERO_123) { buttons(); return }
    CompositionLocalProvider(LocalNuvioCHeroUp123 provides up) { NuvioCFoot123(side = ratings, buttons = buttons) }
}

/** The small ratings; they fade in once when they come after the page. */
@Composable
internal fun NuvioCRatings123(ratings: MDBListRatings?, order: List<String>, alpha: () -> Float = { 1f }) {
    val shown = ratings?.takeIf { !it.isEmpty() }
    val fade by rememberNuvioCFade122(shown != null)
    if (shown != null) MDBListRatingsRow(ratings = shown, order = order, nuvioCSmall = true, modifier = Modifier.nuvioCFade122 { fade * alpha() })
}

/** The details page's ratings: MDBList's, or IMDb and TMDB where a profile has no MDBList. */
@Composable
internal fun NuvioCHeroRatings123(meta: Meta, ratings: MDBListRatings?, order: List<String>, pending: Boolean, hideImdb: Boolean, tmdbRating: Float?, alpha: () -> Float) {
    NuvioCWarmMarks130() // round 130
    val waiting = rememberNuvioCRatingsHold(pending, meta.id)
    val own = ratings?.takeIf { !it.isEmpty() }
    val plain = if (own != null || waiting) null else MDBListRatings(
        imdb = if (hideImdb) null else meta.imdbRating?.toDouble(),
        tmdb = tmdbRating?.let { it * 10.0 }
    )
    NuvioCRatings123(own ?: plain, if (own != null) order else PLAIN_ORDER, alpha)
}

private val PLAIN_ORDER = listOf("imdb", "tmdb")

// ---- the text above the buttons ----

/** Tagline, facts, genres and synopsis. */
@Composable
internal fun NuvioCHeroText123(
    meta: Meta,
    tagline: String?,
    alpha: () -> Float,
    synopsisAlpha: () -> Float,
    synopsisRequester: FocusRequester,
    playRequester: FocusRequester?,
    onSynopsisFocus: (Boolean) -> Unit,
    onFocused: () -> Unit,
    onShowFullDescription: () -> Unit,
    onTruncationChanged: (Boolean) -> Unit
) {
    if (NuvioCFeatures.DETAIL_TAGLINE && !tagline.isNullOrBlank()) {
        NuvioCTagline(tagline = tagline, widthFraction = NuvioCHero123.TEXT_WIDTH, modifier = Modifier.nuvioCFade(alpha).padding(bottom = 9.dp))
    }
    val context = LocalContext.current
    val isSeries = meta.type == ContentType.SERIES || meta.type == ContentType.TV
    val facts = remember(meta.id, meta.releaseInfo, meta.ageRating, meta.runtime, meta.videos.size) {
        val seasons = if (isSeries) meta.videos.mapNotNull { it.season }.filter { it > 0 }.distinct().size else 0
        NuvioCRound123Rules.facts(
            year = nuvioCYearText(meta.releaseInfo),
            ageRating = meta.ageRating,
            seasons = if (seasons > 0) context.resources.getQuantityString(R.plurals.nuvio_c_hero_seasons, seasons, seasons) else null,
            length = nuvioCRuntimeHrMin(meta.runtime),
            both = true
        )
    }
    NuvioCQualityLine(meta = meta, nuvioCFacts = facts, modifier = Modifier.nuvioCFade(alpha).fillMaxWidth().padding(bottom = 10.dp))
    val genres = remember(meta.id, meta.genres) { meta.genres.filter { it.isNotBlank() }.take(3).map { localizedGenreLabel(context, it) } }
    NuvioCGenrePills123(genres, nuvioCNextEpisode123(meta, isSeries), Modifier.nuvioCFade(alpha).padding(bottom = 11.dp))
    meta.description?.nuvioCCleanSynopsis()?.let { description ->
        SynopsisDescription(
            description = description,
            onShowFullDescription = onShowFullDescription,
            maxLines = NuvioCHero123.SYNOPSIS_LINES,
            focusRequester = synopsisRequester,
            upFocusRequester = FocusRequester.Cancel, // nothing stands above it
            downFocusRequester = playRequester,
            onFocused = onFocused,
            onTruncationChanged = onTruncationChanged,
            nuvioCTextStyle = nuvioCSynopsisStyle123(),
            nuvioCHang = true,
            modifier = Modifier
                .nuvioCFade(synopsisAlpha)
                .onFocusChanged { onSynopsisFocus(it.hasFocus) }
                .fillMaxWidth(NuvioCHero123.TEXT_WIDTH)
        )
    }
    Spacer(Modifier.height(NuvioCHero123.SYNOPSIS_GAP))
}

@Composable
internal fun nuvioCSynopsisStyle123(): TextStyle =
    NuvioCHeroSpec.detailSynopsisStyle(MaterialTheme.typography.bodyMedium).copy(fontSize = 12.5.sp, lineHeight = 18.sp, fontWeight = FontWeight.Medium)

/** The next episode's countdown, once its date is known. */
@Composable
private fun nuvioCNextEpisode123(meta: Meta, isSeries: Boolean): String? {
    if (!NuvioCFeatures.DETAIL_NEXT_EP_BADGE || !isSeries) return null
    val info by NuvioCDetailInfoStore.current.collectAsState()
    return info?.takeIf { it.metaId == meta.id }?.next?.let { nuvioCNextEpisodeBadge(it) }
}

/** Genres as outlined pills; [accent] (the next episode's countdown) as one more in your accent colour. */
@Composable
internal fun NuvioCGenrePills123(genres: List<String>, accent: String?, modifier: Modifier = Modifier) {
    if (genres.isEmpty() && accent == null) return
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
        genres.forEach { GenrePill(it, Color.White.copy(alpha = 0.84f), Color.White.copy(alpha = 0.24f)) }
        if (accent != null) {
            val color = lerp(NuvioTheme.colors.Secondary, Color.White, 0.3f)
            GenrePill(accent, color, color.copy(alpha = 0.55f))
        }
    }
}

@Composable
private fun GenrePill(text: String, color: Color, line: Color) {
    val shape = RoundedCornerShape(50)
    Box(
        Modifier.height(20.dp).background(Color.Black.copy(alpha = 0.16f), shape).border(1.dp, line, shape).padding(horizontal = 9.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text, color = color, maxLines = 1, softWrap = false,
            style = MaterialTheme.typography.labelMedium.copy(fontSize = 10.5.sp, lineHeight = 13.sp, letterSpacing = 0.sp, fontWeight = FontWeight.Medium)
        )
    }
}

/** The round dot between two parts of a line. */
@Composable
internal fun NuvioCDot123(modifier: Modifier = Modifier) {
    Box(modifier.size(NuvioCHero123.DOT).background(Color.White.copy(alpha = 0.5f), CircleShape))
}

/** Year • age rating • length or seasons • quality badges • editions, with one dot everywhere. [quality] and [editions] fade in where they stand when they come late. */
@Composable
internal fun NuvioCFactsRow123(
    facts: List<NuvioCRound123Rules.Fact>,
    modifier: Modifier = Modifier,
    quality: List<String> = emptyList(),
    dim: Boolean = false,
    editions: List<String> = emptyList(),
    qualityAlpha: () -> Float = { 1f },
    editionsAlpha: () -> Float = { 1f }
) {
    val color = Color.White.copy(alpha = 0.76f)
    val style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.sp, lineHeight = 16.sp, letterSpacing = 0.sp, fontWeight = FontWeight.Medium, color = color)
    Row(modifier.height(17.dp), verticalAlignment = Alignment.CenterVertically) {
        facts.forEachIndexed { i, fact ->
            if (i > 0) NuvioCDot123(Modifier.padding(horizontal = NuvioCHero123.DOT_SPACE))
            if (fact.chip) Box(
                Modifier.height(15.dp).border(1.dp, Color.White.copy(alpha = 0.55f), RoundedCornerShape(4.dp)).padding(horizontal = 4.5.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(fact.text, style = style.copy(fontSize = 9.5.sp, lineHeight = 12.sp, fontWeight = FontWeight.SemiBold).nuvioCStrong126(), maxLines = 1, softWrap = false)
            } else Text(fact.text, style = style, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        if (quality.isNotEmpty()) Row(Modifier.graphicsLayer { alpha = qualityAlpha() }, verticalAlignment = Alignment.CenterVertically) {
            if (facts.isNotEmpty()) NuvioCDot123(Modifier.padding(horizontal = NuvioCHero123.DOT_SPACE))
            if (dim) quality.forEach { NuvioCBadge69(it, color, large = true) }
            else {
                // too wide: the second edition goes, then the first with its dot, then the picture and sound words
                val ranks = quality.mapIndexed { i, l -> if (i < 2 || l == "DOLBY VISION" || l == "ATMOS") 0 else if (l == "HDR10" || l == "HDR10+") 2 else 1 }
                val editionRanks = if (editions.isEmpty()) emptyList() else listOf(0) + listOf(4, 5).take(editions.size)
                DropRow(ranks + editionRanks) {
                    quality.forEach { NuvioCBadge69(it, color, large = true) }
                    if (editions.isNotEmpty()) {
                        NuvioCDot123(Modifier.graphicsLayer { alpha = editionsAlpha() }.padding(horizontal = 1.5.dp))
                        editions.forEach { e -> Box(Modifier.graphicsLayer { alpha = editionsAlpha() }) { NuvioCBadge69(e, color, logo = null, suffix = null, large = true) } }
                    }
                }
            }
        }
    }
}

// ---- the arrow and the fade ----

/** Whether Play (round 126 ARROW_ALWAYS_126: anything in the page's top) has the focus; only the arrow listens to it. */
internal class NuvioCHeroFocus123 {
    var play by mutableStateOf(false)
    /** Round 141 ARROW_WAITS_141: the button whose name shows now; the name and the arrow share the same place. */
    var named by mutableStateOf<Any?>(null)
}

/** Round 141: the page's [NuvioCHeroFocus123], for the round buttons to say when their name shows. */
internal val LocalNuvioCArrow141 = staticCompositionLocalOf<NuvioCHeroFocus123?> { null }

/** Round 141 ARROW_WAITS_141: the arrow waits for as long as this focused button's [label] shows. */
@Composable
internal fun NuvioCArrowWaits141(label: String) {
    val focus = LocalNuvioCArrow141.current ?: return
    androidx.compose.runtime.LaunchedEffect(focus, label) {
        val me = Any()
        focus.named = me
        try {
            kotlinx.coroutines.delay(com.nuvio.tv.ui.screens.player.FOCUS_LABEL_HOLD_MS + com.nuvio.tv.ui.screens.player.FOCUS_LABEL_FADE_MS)
        } finally {
            if (focus.named === me) focus.named = null
        }
    }
}

/** How strongly the arrow shows: Play focused, something below, no full-screen trailer. */
@Composable
internal fun rememberNuvioCArrow123(focus: NuvioCHeroFocus123, trailerFull: Boolean, moreBelow: () -> Boolean): State<Float> {
    val full by rememberUpdatedState(trailerFull)
    val more by rememberUpdatedState(moreBelow)
    val shown by remember(focus) { derivedStateOf { focus.play && focus.named == null && !full && more() } }
    return animateFloatAsState(if (shown) 1f else 0f, if (focus.named != null) androidx.compose.animation.core.snap() else tween(220), label = "nuvioCArrow123")
}

/** A small arrow at the foot of the page's top, drawn only: it never takes the focus or any room. */
internal fun Modifier.nuvioCArrow123(strength: () -> Float): Modifier = drawWithContent {
    drawContent()
    val a = strength()
    if (a <= 0f) return@drawWithContent
    val half = 8.dp.toPx()
    val top = size.height - 18.5.dp.toPx()
    val path = Path().apply {
        moveTo(size.width / 2f - half, top)
        lineTo(size.width / 2f, top + 5.5.dp.toPx())
        lineTo(size.width / 2f + half, top)
    }
    drawPath(path, Color.White.copy(alpha = 0.62f * a), style = Stroke(1.6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
}

/** The picture's foot in the page colour, so the buttons and ratings read; [shade] is the left shade's strength. */
internal fun Modifier.nuvioCFootFade123(page: Color, shade: () -> Float): Modifier =
    drawWithCache {
        val h = size.height
        val light = Brush.verticalGradient(0f to page.copy(alpha = 0f), 1f to page.copy(alpha = 0.60f), startY = h - 150.dp.toPx(), endY = h)
        val still = Brush.verticalGradient(
            0f to page.copy(alpha = 0f), 0.40f to page.copy(alpha = 0.32f), 0.73f to page.copy(alpha = 0.52f), 1f to page.copy(alpha = 0.55f),
            startY = h * 0.40f, endY = h
        )
        onDrawBehind {
            val (a, b) = NuvioCRound123Rules.bottomFade(shade(), NUVIO_C_BACKGROUND_SCRIM_ALPHA)
            if (a > 0f) drawRect(light, topLeft = Offset(0f, h - 150.dp.toPx()), alpha = a)
            if (b > 0f) drawRect(still, topLeft = Offset(0f, h * 0.40f), alpha = b)
        }
    }

// ---- the rows below ----

/** A details row's title: smaller, in your font's real weight. */
@Composable
internal fun nuvioCRowTitle123(): TextStyle {
    val today = MaterialTheme.typography.titleLarge
    if (!NuvioCFeatures.DETAILS_ROWS_TEXT_123) return today
    return today.copy(fontSize = 17.sp).nuvioCStrong126()
}

private val heights = HashMap<Pair<TextStyle, Density>, Dp>()

/** Keeps the height a text had in [before], so smaller letters move nothing on the page. */
@Composable
internal fun Modifier.nuvioCSameHeight123(before: TextStyle = MaterialTheme.typography.titleLarge): Modifier {
    if (!NuvioCFeatures.DETAILS_ROWS_TEXT_123) return this
    val density = LocalDensity.current
    val resolver = LocalFontFamilyResolver.current
    // round 126: measured once per text style, not again for every row title and season tab
    val height = remember(before, density, resolver) {
        heights.getOrPut(before to density) { with(density) { TextMeasurer(resolver, density, LayoutDirection.Ltr, 0).measure("Ag", before, maxLines = 1).size.height.toDp() } }
    }
    return heightIn(min = height).wrapContentHeight(Alignment.CenterVertically)
}
