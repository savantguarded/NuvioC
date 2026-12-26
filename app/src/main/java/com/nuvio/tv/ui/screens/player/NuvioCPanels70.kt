package com.nuvio.tv.ui.screens.player

// [fork] Nuvio C round 70 OSD_PANELS_V70 (boards P1-P11, Modern style only): one look for every player panel.
// - Outer card kept from round 69 (14,15,19 at 78%, 1 dp edge at 10% white, 18 dp corners, no blur, no full-screen dark
//   layer, its own graphics layer).
// - Inside, every row is a tile: 6% white, 12 dp corners, 4 dp apart; focus = white tile, dark text, 1.03 grow; the
//   chosen item keeps an accent tick; headings are small caps labels. More keeps plain rows (accent focus, same grow).
// - No clipping: the card's inner padding is larger than the focus grow, and every list gets 8 dp of vertical content
//   padding so a grown first / last row isn't cut by the list's edge.
// - Sizes follow the content between a minimum and a maximum; long lists show three full rows and a half-faded fourth;
//   scrolling keeps one row in view above and below the focused one (a BringIntoViewSpec, so focus code is untouched).
// - All panels 20 dp from the screen edges, anchored at the bottom just above the controls.
// Focus behaviour inside the panels is unchanged: only colours, shapes, sizes and positions are set here.

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.BringIntoViewSpec
import androidx.compose.foundation.gestures.LocalBringIntoViewSpec
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.basicMarquee
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.runtime.setValue
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material.icons.filled.Check
import com.nuvio.tv.core.nuvioc.NuvioCRound70Rules

internal object NuvioCPanels70 {
    /** Round 70 panels apply: the switch, the round 69 card and the Modern style. */
    val on: Boolean get() = com.nuvio.tv.NuvioCFeatures.OSD_PANELS_V70 && NuvioCPanels69.active

    // [fork] round 73 PANEL_ROWS_DARK_73: rows a dark tint so they hold up over bright scenes (the card is unchanged)
    private val TILE_LIGHT = Color.White.copy(alpha = 0.06f)
    private val TILE_DARK = Color.Black.copy(alpha = 0.34f)
    private val TILE_DARK_74 = Color.Black.copy(alpha = 0.46f) // [fork] round 74 PANEL_READABLE_74 (option B)
    val TILE: Color get() = when {
        com.nuvio.tv.NuvioCFeatures.PANEL_ROWS_DARK_73 && com.nuvio.tv.NuvioCFeatures.PANEL_READABLE_74 -> TILE_DARK_74
        com.nuvio.tv.NuvioCFeatures.PANEL_ROWS_DARK_73 -> TILE_DARK
        else -> TILE_LIGHT
    }
    val TILE_RADIUS = 12.dp
    val TILE_SHAPE = RoundedCornerShape(TILE_RADIUS)
    val GAP: Dp get() = if (rows72) 8.dp else 4.dp // [fork] round 72 PANEL_ROWS_72: official's 8 dp
    /** [fork] round 72 PANEL_ROWS_72: 8 dp rows, 10 dp side room. */
    val rows72: Boolean get() = com.nuvio.tv.NuvioCFeatures.PANEL_ROWS_72
    /** [fork] round 72 PANEL_SLOT_72: frame, edge and bottom line in real dp for scaled and unscaled panels alike. */
    val slot72: Boolean get() = frame && com.nuvio.tv.NuvioCFeatures.PANEL_SLOT_72
    const val GROW = NuvioCRound70Rules.PANEL_FOCUS_GROW
    /** Vertical content padding of every list in a panel (a grown first / last row stays inside). */
    val LIST_PAD = 8.dp
    /** Distance of a bottom-anchored panel from the screen's bottom: just above the seek bar and the pills. */
    val BOTTOM: Dp get() = if (com.nuvio.tv.NuvioCFeatures.PANEL_LOWER_73) (if (com.nuvio.tv.NuvioCFeatures.CONTROLS_LOWER_120) 72.dp else 80.dp) /* round 120: the controls stand 8 dp lower */ else 112.dp // [fork] round 73: bottom on the seek bar line, same size
    /** [fork] round 71 PANEL_FRAME_71: every panel (not Stream info, not More) is this tall, same top and bottom lines. */
    val FRAME_H = 320.dp
    /** [fork] round 125 EPISODES_CARD_125: the Episodes card, on screen: four episodes under the season tabs. */
    val TALL_125 = 412.dp
    val frame: Boolean get() = on && com.nuvio.tv.NuvioCFeatures.PANEL_FRAME_71
    /** [fork] round 71 PANEL_ACCENT_FOCUS: focused rows keep a light tile with an accent ring; text stays white. */
    val accent: Boolean get() = com.nuvio.tv.NuvioCFeatures.PANEL_ACCENT_FOCUS
    val focusFill: Color get() = if (accent) Color.White.copy(alpha = 0.16f) else Color.White
    /** Text and icons on a focused row. */
    val ink: Color get() = if (accent) Color.White else Color(0xFF0D0D0D)
    /** Room around a row so the focus grow and ring are never cut by the list's edge. */
    val ROOM: Dp get() = if (rows72) 12.dp else 6.dp // [fork] round 72: grow (1.03) plus the 2 dp ring fit on any width
    @androidx.compose.runtime.Composable
    fun focusBorder(shape: androidx.compose.ui.graphics.Shape = TILE_SHAPE): androidx.tv.material3.Border =
        if (accent) androidx.tv.material3.Border(androidx.compose.foundation.BorderStroke(2.dp, com.nuvio.tv.ui.theme.NuvioTheme.focusRing.solidColor), shape = shape)
        else androidx.tv.material3.Border.None
    val TITLE_SP = 13.sp
    val DETAIL_SP = 10.sp
    val HEADING_SP = 10.sp
    val headingStyle = TextStyle(fontSize = HEADING_SP, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold, letterSpacing = 1.2.sp, color = Color.White.copy(alpha = 0.55f))

    /** The card's inner padding for a card at most [maxWidth] wide: 10 dp plus the extra width a row gains at 1.03. */
    fun pad(maxWidth: Dp): Dp = NuvioCRound70Rules.panelPadding(maxWidth.value).dp
}

/** The kinds of panel and their width ranges (dp). */
internal enum class NuvioCPanelKind(val min: Dp, val max: Dp) {
    TRACKS(220.dp, 280.dp),   // Subtitles, Audio, Chapters, Watch Party, Speed and other choices
    MORE(250.dp, 300.dp),
    WIDE(320.dp, 400.dp),     // Episodes, Details
    SOURCES(400.dp, 400.dp)
}

/**
 * Width for a panel from its longest label: text width plus row padding, tick and card padding, kept inside the
 * kind's range. [extra] adds fixed parts (a pill, a picture) on top of the text.
 */
@Composable
internal fun rememberNuvioCPanelWidth70(kind: NuvioCPanelKind, labels: List<String>, extra: Dp = 0.dp, style: TextStyle = TextStyle(fontSize = NuvioCPanels70.TITLE_SP, fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold)): Dp {
    if (kind.min == kind.max) return kind.max
    val measurer = rememberTextMeasurer(cacheSize = 32)
    val density = LocalDensity.current
    return remember(labels, kind, extra) {
        val longest = labels.take(400).maxOfOrNull { l -> measurer.measure(l, style, maxLines = 1).size.width } ?: 0
        val textDp = with(density) { longest.toDp() }
        val pad = NuvioCPanels70.pad(kind.max)
        NuvioCRound70Rules.panelWidth(textDp.value + extra.value + 20f /* row sides */ + 30f /* tick */ + pad.value * 2, kind.min.value, kind.max.value).dp
    }
}

/** The round 70 outer card: [width] wide (inside its kind's range), at most [maxHeight] tall, padding above the grow. */
internal fun Modifier.nuvioCPanel70(width: Dp, maxHeight: Dp = Dp.Unspecified, frame: Boolean = true, tall: Dp? = null): Modifier =
    if (frame && NuvioCPanels70.slot72) this.composed {
        // [fork] round 72 PANEL_SLOT_72: Subtitles / Audio / Watch Party are drawn unscaled, Sources / Episodes / Chapters /
        // Details inside NuvioCPanelContent (0.85). Edge and height are the unscaled panels' real sizes, converted to
        // this panel's own dp, so every card has the same height and the same bottom line on screen.
        val k = if (LocalNuvioCPanelScaled.current) 1f / NuvioCPanels69.CONTENT_SCALE else 1f
        Modifier.padding(NuvioCPanels69.real(NuvioCPanels69.EDGE) * k)
            .width(NuvioCPanels69.real(width))
            .height(if (tall != null) tall * k else NuvioCPanels69.real(NuvioCPanels70.FRAME_H) * k)
            .nuvioCPanel70Card(width)
    } else this
    .padding(NuvioCPanels69.real(NuvioCPanels69.EDGE))
    .width(NuvioCPanels69.real(width))
    .then(if (frame && NuvioCPanels70.frame) Modifier.height(NuvioCPanels69.real(NuvioCPanels70.FRAME_H)) // [fork] round 71: one frame for every panel
        else if (maxHeight != Dp.Unspecified) Modifier.heightIn(max = maxHeight) else Modifier)
    .nuvioCPanel70Card(width)

private fun Modifier.nuvioCPanel70Card(width: Dp): Modifier = this
    .graphicsLayer { } // its own layer
    .clip(NuvioCPanels69.SHAPE)
    .background(NuvioCPanels69.FILL)
    .border(NuvioCPanels69.real(1.dp), NuvioCPanels69.BORDER, NuvioCPanels69.SHAPE)
    .padding(NuvioCPanels69.real(NuvioCPanels70.pad(width)))

/**
 * A panel list's height cap: three full rows and half of a fourth (the "more below" hint), from the rows' real
 * height once laid out ([nominalRow] before that), plus the list padding; the bottom fades while more is below.
 */
@Composable
internal fun Modifier.nuvioCListCap70(state: LazyListState, nominalRow: Dp, gap: Dp = NuvioCPanels70.GAP, rows: Float = 3.5f, frame: Boolean = true): Modifier {
    val density = LocalDensity.current
    val rowPx by remember(state) { derivedStateOf { state.layoutInfo.visibleItemsInfo.take(4).maxOfOrNull { it.size } ?: 0 } }
    val row = if (rowPx > 0) with(density) { rowPx.toDp() } else nominalRow
    val cap = NuvioCRound70Rules.listCap(row.value, gap.value, NuvioCPanels70.LIST_PAD.value, rows).dp
    val more by remember(state) { derivedStateOf { state.canScrollForward } }
    return (if (frame && NuvioCPanels70.frame) this.fillMaxHeight() else this.heightIn(max = cap)) // [fork] round 71: the list fills the frame
        .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
        .drawWithContent {
            drawContent()
            if (more) {
                val fadeFrom = (1f - (row.toPx() * 0.6f + NuvioCPanels70.LIST_PAD.toPx()) / size.height).coerceIn(0f, 1f)
                drawRect(Brush.verticalGradient(0f to Color.Black, fadeFrom to Color.Black, 1f to Color.Black.copy(alpha = 0.15f)), blendMode = BlendMode.DstIn)
            }
            // [fork] round 122 PANEL_TABS_122: rows going up fade out below the tabs or the heading, never cut against them
            val span = 27.dp.toPx()
            val top = if (com.nuvio.tv.NuvioCFeatures.PANEL_TABS_122) com.nuvio.tv.core.nuvioc.NuvioCRound122Rules.topFade(state.firstVisibleItemIndex, state.firstVisibleItemScrollOffset, span) else 0f
            if (top > 0f) drawRect(
                Brush.verticalGradient(0f to Color.Black.copy(alpha = 1f - top), 1f to Color.Black, startY = 0f, endY = span),
                size = androidx.compose.ui.geometry.Size(size.width, span), blendMode = BlendMode.DstIn
            )
        }
}

/** Keeps one row in view above and below the focused one while a panel list scrolls. */
@OptIn(ExperimentalFoundationApi::class)
private class NuvioCPanelScrollSpec(private val marginPx: Float) : BringIntoViewSpec {
    override fun calculateScrollDistance(offset: Float, size: Float, containerSize: Float): Float =
        NuvioCRound70Rules.scrollDistance(offset, size, containerSize, marginPx)
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun NuvioCPanelScroll70(state: LazyListState, nominalRow: Dp, content: @Composable () -> Unit) {
    if (!NuvioCPanels70.on) { content(); return }
    val density = LocalDensity.current
    val rowPx by remember(state) { derivedStateOf { state.layoutInfo.visibleItemsInfo.take(4).maxOfOrNull { it.size } ?: 0 } }
    val margin = if (rowPx > 0) rowPx.toFloat() else with(density) { nominalRow.toPx() }
    val gapPx = with(density) { NuvioCPanels70.GAP.toPx() }
    val spec = remember(margin) { NuvioCPanelScrollSpec(margin + gapPx) }
    CompositionLocalProvider(LocalBringIntoViewSpec provides spec) { content() }
}

/**
 * The round 70 tile row (Subtitles, Audio, Chapters, choices): 6% white tile, white with dark text on focus at 1.03,
 * the source pill inline before the title, details on a second line, an accent tick on the chosen item. Same focus
 * requester chain as [NuvioCPanelRow] (one requester always present).
 */
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
internal fun NuvioCPanelTile70(
    title: String,
    detail: String?,
    selected: Boolean,
    focusRequester: androidx.compose.ui.focus.FocusRequester?,
    onClick: () -> Unit,
    trailing: (@Composable () -> Unit)? = null,
    modifier: Modifier = Modifier,
    pill: String? = null,
    value: String? = null
) {
    var focused by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
    val ownRequester = remember { androidx.compose.ui.focus.FocusRequester() }
    val dark = NuvioCPanels70.ink
    androidx.tv.material3.Card(
        onClick = onClick,
        modifier = modifier
            .padding(horizontal = if (NuvioCPanels70.accent) NuvioCPanels70.ROOM else 0.dp) // [fork] round 71: room for the grow and ring
            .fillMaxWidth()
            .focusRequester(focusRequester ?: ownRequester)
            .onFocusChanged { focused = it.isFocused },
        colors = androidx.tv.material3.CardDefaults.colors(containerColor = NuvioCPanels70.TILE, focusedContainerColor = NuvioCPanels70.focusFill),
        shape = androidx.tv.material3.CardDefaults.shape(NuvioCPanels70.TILE_SHAPE),
        border = androidx.tv.material3.CardDefaults.border(focusedBorder = NuvioCPanels70.focusBorder()),
        scale = androidx.tv.material3.CardDefaults.scale(focusedScale = NuvioCPanels70.GROW, pressedScale = NuvioCPanels70.GROW)
    ) {
        androidx.compose.foundation.layout.Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
        ) {
            val fg = if (focused) dark else Color.White
            androidx.compose.foundation.layout.Column(Modifier.weight(1f)) {
                androidx.compose.foundation.layout.Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                    if (pill != null) androidx.compose.foundation.layout.Box(
                        Modifier.padding(end = 6.dp)
                            .background(if (focused && !NuvioCPanels70.accent) Color.Black.copy(alpha = 0.10f) else Color.White.copy(alpha = 0.14f), RoundedCornerShape(50))
                            .padding(horizontal = 6.dp, vertical = 1.dp)
                    ) {
                        androidx.tv.material3.Text(pill.uppercase(), fontSize = if (com.nuvio.tv.NuvioCFeatures.PANEL_TAGS_105) 10.sp else 8.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold, color = if (focused) dark.copy(alpha = 0.8f) else Color.White.copy(alpha = 0.9f), maxLines = 1)
                    }
                    androidx.tv.material3.Text(
                        title, fontSize = NuvioCPanels70.TITLE_SP, fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold, color = fg, maxLines = 1,
                        overflow = if (focused) androidx.compose.ui.text.style.TextOverflow.Clip else androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false).then(if (focused) Modifier.basicMarquee(iterations = Int.MAX_VALUE) else Modifier)
                    )
                }
                if (!detail.isNullOrBlank()) androidx.tv.material3.Text(
                    detail, fontSize = NuvioCPanels70.DETAIL_SP, color = if (focused) dark.copy(alpha = 0.62f) else Color.White.copy(alpha = 0.65f), maxLines = 1,
                    overflow = if (focused) androidx.compose.ui.text.style.TextOverflow.Clip else androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                    modifier = if (focused) Modifier.basicMarquee(iterations = Int.MAX_VALUE) else Modifier
                )
            }
            trailing?.invoke()
            if (value != null) androidx.tv.material3.Text(value, fontSize = NuvioCPanels70.DETAIL_SP, color = if (focused) dark.copy(alpha = 0.7f) else Color.White.copy(alpha = 0.6f), maxLines = 1, modifier = Modifier.padding(start = 8.dp))
            if (selected) {
                androidx.compose.foundation.layout.Spacer(Modifier.width(8.dp))
                androidx.tv.material3.Icon(androidx.compose.material.icons.Icons.Default.Check, contentDescription = null,
                    tint = if (focused && !NuvioCPanels70.accent) dark else if (NuvioCPanels70.accent) com.nuvio.tv.ui.theme.NuvioTheme.focusRing.solidColor else com.nuvio.tv.ui.theme.NuvioTheme.colors.Secondary, modifier = Modifier.size(16.dp))
            }
        }
    }
}

/** [fork] round 72: true inside [NuvioCPanelContent] (the 0.85 content scale). */
internal val LocalNuvioCPanelScaled = androidx.compose.runtime.staticCompositionLocalOf { false }

/**
 * [fork] round 78 PANEL_HEADINGS_78: one heading look for every Modern panel. Panels drawn at the shared 85% scale
 * (Sources, Episodes, Chapters, Details) get the style sized back up, so every heading is 10 sp bold, 1.2 sp apart
 * and 55% white on screen, whichever panel it heads.
 */
@androidx.compose.runtime.Composable
internal fun nuvioCPanelHeadingStyle(): TextStyle {
    if (!com.nuvio.tv.NuvioCFeatures.PANEL_HEADINGS_78 || !LocalNuvioCPanelScaled.current) return NuvioCPanels70.headingStyle
    val k = 1f / NuvioCPanels69.CONTENT_SCALE
    return NuvioCPanels70.headingStyle.copy(fontSize = (NuvioCPanels70.HEADING_SP.value * k).sp, letterSpacing = (1.2f * k).sp)
}

/** True inside a round 70 panel whose buttons are tiles (Watch Party, the delay panels). */
internal val LocalNuvioCPanelTiles70 = androidx.compose.runtime.staticCompositionLocalOf { false }

/**
 * [fork] round 74 PANEL_MOTION_74: every Modern panel opens and closes like Sources: a fade plus a slide of a sixth of the
 * panel layer's width (the full-screen box the panel sits in), left panels from the left, right panels from the right.
 */
internal object NuvioCPanelMotion74 {
    val on: Boolean get() = com.nuvio.tv.NuvioCFeatures.PANEL_MOTION_74 && NuvioCPanels70.on
    /** A sixth of the screen width, so every panel moves the same distance whatever box it animates in. */
    @Composable
    private fun distancePx(): Int {
        val w = androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp.dp
        return with(LocalDensity.current) { (w / 6).roundToPx() }
    }
    @Composable
    fun enter(fromLeft: Boolean): androidx.compose.animation.EnterTransition {
        val d = distancePx()
        return androidx.compose.animation.fadeIn(androidx.compose.animation.core.tween(160)) +
            androidx.compose.animation.slideInHorizontally(androidx.compose.animation.core.tween(220)) { if (fromLeft) -d else d }
    }
    @Composable
    fun exit(toLeft: Boolean): androidx.compose.animation.ExitTransition {
        val d = distancePx()
        return androidx.compose.animation.fadeOut(androidx.compose.animation.core.tween(140)) +
            androidx.compose.animation.slideOutHorizontally(androidx.compose.animation.core.tween(200)) { if (toLeft) -d else d }
    }
}
