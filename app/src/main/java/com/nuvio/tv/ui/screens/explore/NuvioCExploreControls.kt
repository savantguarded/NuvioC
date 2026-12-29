package com.nuvio.tv.ui.screens.explore

// [fork] Nuvio C round 85 EXPLORE: chips, lists, filter rows and sliders, built from Roulette's controls
// (round 37 chips, round 77 Refine rows and multi-pick lists) so Explore looks and moves like the app does today.
// No glows. Theme tokens only.

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MenuDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Card
import androidx.tv.material3.CardDefaults
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import com.nuvio.tv.R
import com.nuvio.tv.data.nuvioc.NuvioCRouletteLanguage
import com.nuvio.tv.data.nuvioc.NuvioCRouletteRegion
import com.nuvio.tv.data.nuvioc.NuvioCRouletteTheme
import com.nuvio.tv.ui.screens.detail.requestFocusAfterFrames
import com.nuvio.tv.ui.theme.NuvioTheme
import kotlinx.coroutines.delay

internal val EXPLORE_CHIP_H = 32.dp
internal val EXPLORE_PILL_H = 44.dp

/** One line of a list. [onPick] runs on OK; [stays] = the list stays open (multi-pick); [enabled] = false greys it. */
internal data class ExploreOpt(
    val label: String,
    val picked: Boolean = false,
    val header: String? = null,
    val enabled: Boolean = true,
    val hint: String? = null,
    val stays: Boolean = false,
    val onPick: () -> Unit = {}
)

/** A chip on or off: on = tick + accent; off = plain. Focus is white either way. */
@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
internal fun ExploreToggleChip(label: String, on: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier, icon: ImageVector? = null, plain: Boolean = false, solid: Boolean = false) {
    Surface(
        onClick = onClick,
        modifier = modifier.height(EXPLORE_CHIP_H),
        shape = ClickableSurfaceDefaults.shape(RoundedCornerShape(50)),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1.05f),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = if (on) NuvioTheme.colors.Secondary else if (solid) SOLID_128 else Color.White.copy(alpha = if (plain) 0.16f else 0.07f),
            contentColor = if (on) NuvioTheme.colors.OnSecondary else if (plain) Color.White else NuvioTheme.colors.TextSecondary,
            focusedContainerColor = Color.White,
            focusedContentColor = Color.Black
        ),
        border = solidEdge128(solid && !on)
    ) {
        Row(Modifier.fillMaxHeight().padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            when {
                icon != null -> { Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp)); Spacer(Modifier.width(6.dp)) }
                on -> { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp)); Spacer(Modifier.width(6.dp)) }
            }
            Text(text = label, style = MaterialTheme.typography.labelLarge, maxLines = 1)
        }
    }
}

/** [fork] round 128 EXPLORE_SOLID_PILLS_128: a pill over a picture of any brightness: dark, with a thin light edge. */
private val SOLID_128 = Color(0xFF101216).copy(alpha = 0.78f)

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun solidEdge128(solid: Boolean) = ClickableSurfaceDefaults.border(
    border = if (solid) androidx.tv.material3.Border(androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)), shape = RoundedCornerShape(50)) else androidx.tv.material3.Border.None,
    focusedBorder = androidx.tv.material3.Border.None,
    pressedBorder = androidx.tv.material3.Border.None
)

/** A chip showing a value with a chevron; OK opens its list. */
@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
internal fun ExploreDropdownChip(value: String, options: List<ExploreOpt>, modifier: Modifier = Modifier, solid: Boolean = false) {
    var expanded by remember { mutableStateOf(false) }
    Box(modifier) {
        Surface(
            onClick = { expanded = true },
            modifier = Modifier.height(EXPLORE_CHIP_H),
            shape = ClickableSurfaceDefaults.shape(RoundedCornerShape(50)),
            scale = ClickableSurfaceDefaults.scale(focusedScale = 1.05f),
            colors = ClickableSurfaceDefaults.colors(
                containerColor = if (solid) SOLID_128 else Color.White.copy(alpha = 0.16f),
                contentColor = Color.White,
                focusedContainerColor = Color.White,
                focusedContentColor = Color.Black
            ),
            border = solidEdge128(solid)
        ) {
            Row(Modifier.fillMaxHeight().padding(start = 12.dp, end = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(text = value, style = MaterialTheme.typography.labelLarge, maxLines = 1)
                Spacer(Modifier.width(2.dp))
                Icon(Icons.Default.KeyboardArrowDown, contentDescription = null, modifier = Modifier.size(18.dp))
            }
        }
        ExploreMenu(expanded = expanded, options = options, minWidth = 180.dp, onDismiss = { expanded = false })
    }
}

/**
 * The list (official Library-picker look, Roulette's focus handling): focus lands on the first picked line, OK
 * runs the line; a multi-pick line keeps the list open, Back closes it. Headers aren't focusable; greyed lines
 * show their hint and can't be picked. Held Up / Down stop at the ends.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun ExploreMenu(expanded: Boolean, options: List<ExploreOpt>, minWidth: Dp, onDismiss: () -> Unit) {
    val target = remember { FocusRequester() }
    val bring = remember { BringIntoViewRequester() }
    val focusTarget = remember(expanded) { options.indexOfFirst { it.picked && it.enabled }.takeIf { it >= 0 } ?: options.indexOfFirst { it.enabled }.coerceAtLeast(0) }
    var focusedIndex by remember(expanded) { mutableStateOf(focusTarget) }
    val firstEnabled = options.indexOfFirst { it.enabled }
    val lastEnabled = options.indexOfLast { it.enabled }
    LaunchedEffect(expanded) {
        if (!expanded) return@LaunchedEffect
        var ok = target.requestFocusAfterFrames(frames = 3)
        var attempt = 0
        while (!ok && attempt < 6) {
            delay(32)
            ok = runCatching { target.requestFocus() }.getOrDefault(false)
            attempt++
        }
        if (ok) runCatching { bring.bringIntoView() }
    }
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismiss,
        modifier = Modifier.widthIn(min = minWidth).heightIn(max = 360.dp)
            .then(Modifier.onPreviewKeyEvent { e ->
                val n = e.nativeKeyEvent
                com.nuvio.tv.NuvioCFeatures.EXPLORE_HOLD_STOPS && n.action == android.view.KeyEvent.ACTION_DOWN && n.repeatCount > 0 &&
                    ((n.keyCode == android.view.KeyEvent.KEYCODE_DPAD_UP && focusedIndex == firstEnabled) ||
                        (n.keyCode == android.view.KeyEvent.KEYCODE_DPAD_DOWN && focusedIndex == lastEnabled))
            }),
        shape = RoundedCornerShape(16.dp),
        containerColor = NuvioTheme.colors.BackgroundCard,
        tonalElevation = NuvioTheme.spacing.none,
        shadowElevation = NuvioTheme.spacing.sm,
        border = BorderStroke(NuvioTheme.spacing.hairline, NuvioTheme.colors.Border)
    ) {
        options.forEachIndexed { index, option ->
            if (option.header != null) {
                Text(
                    text = option.header.uppercase(),
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, letterSpacing = 1.sp),
                    color = NuvioTheme.colors.TextTertiary,
                    modifier = Modifier.padding(start = 18.dp, end = 18.dp, top = 8.dp, bottom = 2.dp)
                )
            }
            val isFocused = index == focusedIndex
            val textColor = when {
                !option.enabled -> NuvioTheme.colors.TextTertiary
                isFocused -> NuvioTheme.colors.OnSecondary
                else -> NuvioTheme.colors.TextPrimary
            }
            DropdownMenuItem(
                modifier = Modifier
                    .then(if (index == focusTarget) Modifier.focusRequester(target).bringIntoViewRequester(bring) else Modifier)
                    .padding(horizontal = 6.dp, vertical = NuvioTheme.spacing.xxs)
                    .background(
                        color = when {
                            isFocused && option.enabled -> NuvioTheme.colors.Secondary
                            option.picked -> NuvioTheme.colors.FocusBackground
                            else -> Color.Transparent
                        },
                        shape = RoundedCornerShape(10.dp)
                    )
                    .onFocusChanged { if (it.isFocused || it.hasFocus) focusedIndex = index else if (focusedIndex == index) focusedIndex = -1 },
                text = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(text = option.label, color = textColor, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                        if (option.hint != null) Text(
                            text = option.hint, color = NuvioTheme.colors.TextTertiary, maxLines = 1, overflow = TextOverflow.Ellipsis,
                            style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(start = 10.dp).widthIn(max = 120.dp)
                        )
                    }
                },
                trailingIcon = if (option.picked) ({ Icon(Icons.Default.Check, contentDescription = null, tint = textColor, modifier = Modifier.size(18.dp)) }) else null,
                enabled = option.enabled,
                onClick = {
                    option.onPick()
                    if (!option.stays) onDismiss()
                },
                colors = MenuDefaults.itemColors(textColor = textColor, disabledTextColor = textColor)
            )
        }
    }
}

/** The result / start screen pill (44 dp, white when focused). */
@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
internal fun ExplorePill(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: Painter? = null,
    iconVector: ImageVector? = null,
    sidePadding: Dp = 22.dp,
    enabled: Boolean = true,
    dot: Boolean = false,
    onLongClick: (() -> Unit)? = null
) {
    Surface(
        onClick = onClick,
        onLongClick = onLongClick,
        enabled = enabled,
        modifier = modifier.height(EXPLORE_PILL_H).graphicsLayer { alpha = if (enabled) 1f else 0.38f },
        shape = ClickableSurfaceDefaults.shape(RoundedCornerShape(50)),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1.05f),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = Color.White.copy(alpha = 0.16f),
            contentColor = Color.White,
            focusedContainerColor = Color.White,
            focusedContentColor = Color.Black,
            disabledContainerColor = Color.White.copy(alpha = 0.08f),
            disabledContentColor = Color.White
        )
    ) {
        Row(Modifier.fillMaxHeight().padding(horizontal = sidePadding), verticalAlignment = Alignment.CenterVertically) {
            if (icon != null) { Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp)); Spacer(Modifier.width(8.dp)) }
            else if (iconVector != null) { Icon(iconVector, contentDescription = null, modifier = Modifier.size(18.dp)); Spacer(Modifier.width(8.dp)) }
            Text(text = label, style = MaterialTheme.typography.titleSmall.copy(fontSize = 15.sp), maxLines = 1)
            if (dot) { Spacer(Modifier.width(8.dp)); Box(Modifier.size(7.dp).background(Color(0xFFE8B04B), CircleShape)) }
        }
    }
}

/** A round button like the details hero's (44 dp), its name shown under it on focus. */
@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
internal fun ExploreRoundButton(label: String, icon: Painter, onClick: () -> Unit) {
    var focused by remember { mutableStateOf(false) }
    Column(Modifier.width(44.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Surface(
            onClick = onClick,
            modifier = Modifier.size(44.dp).onFocusChanged { focused = it.isFocused },
            shape = ClickableSurfaceDefaults.shape(CircleShape),
            scale = ClickableSurfaceDefaults.scale(focusedScale = 1.05f),
            colors = ClickableSurfaceDefaults.colors(
                containerColor = Color.White.copy(alpha = 0.16f),
                contentColor = Color.White,
                focusedContainerColor = Color.White,
                focusedContentColor = Color(0xFF141210)
            )
        ) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Icon(icon, contentDescription = label, modifier = Modifier.size(20.dp)) }
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
            color = Color.White,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.wrapContentWidth(unbounded = true).padding(top = 6.dp).graphicsLayer { alpha = if (focused) 1f else 0f }
        )
    }
}

/**
 * One filter row in Refine's look: label left, value right (one line, "…"). [compact] = the start screen's 40 dp
 * row with a 6 dp accent dot when set (value white on the solid row colour; unset rows dimmer, value grey); else
 * the All filters 46 dp row. [accentValue] = the value in the accent (the filter cutting the most, L8).
 */
@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
internal fun ExploreFilterRowShell(
    label: String,
    value: String,
    set: Boolean,
    compact: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    accentValue: Boolean = false,
    chevronRight: Boolean = false,
    hint: String? = null,
    onKey: ((android.view.KeyEvent) -> Boolean)? = null,
    onLongClick: (() -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
    showChevron: Boolean = true,
    height: Dp? = null,
    onSize: (IntSize) -> Unit = {}
) {
    var focused by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(if (compact) 12.dp else 14.dp)
    val accent = NuvioTheme.focusRing.solidColor
    Card(
        onClick = { if (enabled) onClick() },
        onLongClick = onLongClick,
        modifier = modifier
            .fillMaxWidth()
            .height(height ?: if (compact) 40.dp else 46.dp)
            .onSizeChanged(onSize)
            .onFocusChanged { focused = it.isFocused }
            .then(if (onKey != null) Modifier.onPreviewKeyEvent { onKey(it.nativeKeyEvent) } else Modifier),
        shape = CardDefaults.shape(shape),
        colors = CardDefaults.colors(
            containerColor = if (compact && !set) NuvioTheme.colors.BackgroundCard.copy(alpha = 0.55f) else NuvioTheme.colors.BackgroundCard,
            focusedContainerColor = NuvioTheme.colors.FocusBackground
        ),
        border = CardDefaults.border(
            border = androidx.tv.material3.Border(BorderStroke(NuvioTheme.spacing.hairline, NuvioTheme.colors.Border), shape = shape),
            focusedBorder = androidx.tv.material3.Border(NuvioTheme.focusRing.border(2.dp), shape = shape)
        ),
        scale = CardDefaults.scale(focusedScale = 1.0f, pressedScale = 1.0f)
    ) {
        Row(
            Modifier.fillMaxSize().padding(start = if (compact) 12.dp else 16.dp, end = if (compact) 8.dp else 12.dp)
                .graphicsLayer { alpha = if (enabled) 1f else 0.45f },
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (compact && set) {
                Box(Modifier.size(6.dp).clip(CircleShape).background(accent))
                Spacer(Modifier.width(8.dp))
            }
            // [fork] round 86 EXPLORE_ALIGN: the label takes the free width (it used to share it with a spacer, so the
            // value moved with the label's length); value and chevron end on one right-hand line in every row.
            Column(Modifier.weight(1f)) {
                Text(label, style = MaterialTheme.typography.titleSmall, color = NuvioTheme.colors.TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (hint != null && !compact) Text(hint, style = MaterialTheme.typography.bodySmall, color = NuvioTheme.colors.TextTertiary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Spacer(Modifier.width(10.dp))
            if (trailing != null) trailing() else Text(
                text = value,
                style = MaterialTheme.typography.titleSmall,
                color = when {
                    accentValue -> accent
                    set -> NuvioTheme.colors.TextPrimary
                    else -> NuvioTheme.colors.TextSecondary
                },
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.widthIn(max = if (compact) 150.dp else 280.dp)
            )
            if (showChevron) Icon(
                if (chevronRight) Icons.AutoMirrored.Filled.KeyboardArrowRight else Icons.Default.KeyboardArrowDown,
                contentDescription = null,
                tint = if (focused) accent else NuvioTheme.colors.TextSecondary,
                modifier = Modifier.padding(start = 4.dp).size(18.dp)
            )
        }
    }
}

/** A range slider's track: [from] / [to] as 0..1, the [active] end drawn in the accent. */
@Composable
internal fun ExploreSliderTrack(from: Float, to: Float, active: Int, focused: Boolean, modifier: Modifier = Modifier) {
    val accent = NuvioTheme.focusRing.solidColor
    val dim = Color.White.copy(alpha = 0.18f)
    val fill = if (focused) accent else Color.White.copy(alpha = 0.7f)
    Canvas(modifier.height(16.dp)) {
        val y = size.height / 2
        val r = 6.dp.toPx()
        val x0 = r + (size.width - 2 * r) * from
        val x1 = r + (size.width - 2 * r) * to
        drawLine(dim, Offset(r, y), Offset(size.width - r, y), strokeWidth = 3.dp.toPx())
        drawLine(fill, Offset(x0, y), Offset(x1, y), strokeWidth = 3.dp.toPx())
        drawCircle(if (focused && active == 0) accent else Color.White, r, Offset(x0, y))
        drawCircle(if (focused && active == 1) accent else Color.White, r, Offset(x1, y))
    }
}

// ---- labels (moved from Roulette) ----------------------------------------------------------------------

@Composable
internal fun exploreRegionLabel(r: NuvioCRouletteRegion): String = stringResource(
    when (r) {
        NuvioCRouletteRegion.ANY -> R.string.nuvio_c_refine_anywhere
        NuvioCRouletteRegion.AFRICA -> R.string.nuvio_c_region_africa
        NuvioCRouletteRegion.EUROPE -> R.string.nuvio_c_region_europe
        NuvioCRouletteRegion.NORDIC -> R.string.nuvio_c_region_nordic
        NuvioCRouletteRegion.EAST_ASIA -> R.string.nuvio_c_region_east_asia
        NuvioCRouletteRegion.SOUTH_ASIA -> R.string.nuvio_c_region_south_asia
        NuvioCRouletteRegion.MIDDLE_EAST -> R.string.nuvio_c_region_middle_east
        NuvioCRouletteRegion.LATIN_AMERICA -> R.string.nuvio_c_region_latin_america
        NuvioCRouletteRegion.NORTH_AMERICA -> R.string.nuvio_c_region_north_america
        NuvioCRouletteRegion.OCEANIA -> R.string.nuvio_c_region_oceania
        NuvioCRouletteRegion.HOLLYWOOD -> R.string.nuvio_c_region_us
        NuvioCRouletteRegion.BRITISH -> R.string.nuvio_c_region_gb
        NuvioCRouletteRegion.FRENCH -> R.string.nuvio_c_region_fr
        NuvioCRouletteRegion.SPANISH -> R.string.nuvio_c_region_es
        NuvioCRouletteRegion.KOREAN -> R.string.nuvio_c_region_kr
        NuvioCRouletteRegion.JAPANESE -> R.string.nuvio_c_region_jp
        NuvioCRouletteRegion.INDIAN -> R.string.nuvio_c_region_in
        NuvioCRouletteRegion.NIGERIAN -> R.string.nuvio_c_region_ng
        NuvioCRouletteRegion.CHINESE -> R.string.nuvio_c_region_cn
        NuvioCRouletteRegion.GERMAN -> R.string.nuvio_c_region_de
        NuvioCRouletteRegion.ITALIAN -> R.string.nuvio_c_region_it
        NuvioCRouletteRegion.TURKISH -> R.string.nuvio_c_region_tr
        NuvioCRouletteRegion.BRAZILIAN -> R.string.nuvio_c_region_br
        NuvioCRouletteRegion.MEXICAN -> R.string.nuvio_c_region_mx
        NuvioCRouletteRegion.SOUTH_AFRICAN -> R.string.nuvio_c_region_za
    }
)

@Composable
internal fun exploreThemeLabel(t: NuvioCRouletteTheme): String = stringResource(
    when (t) {
        NuvioCRouletteTheme.ANY -> R.string.nuvio_c_theme_any
        NuvioCRouletteTheme.HEIST -> R.string.nuvio_c_theme_heist
        NuvioCRouletteTheme.REVENGE -> R.string.nuvio_c_theme_revenge
        NuvioCRouletteTheme.BOOK -> R.string.nuvio_c_theme_book
        NuvioCRouletteTheme.TIME_TRAVEL -> R.string.nuvio_c_theme_time_travel
        NuvioCRouletteTheme.SURVIVAL -> R.string.nuvio_c_theme_survival
        NuvioCRouletteTheme.COURTROOM -> R.string.nuvio_c_theme_courtroom
        NuvioCRouletteTheme.SPORTS -> R.string.nuvio_c_theme_sports
        NuvioCRouletteTheme.WAR -> R.string.nuvio_c_theme_war
        NuvioCRouletteTheme.SPACE -> R.string.nuvio_c_theme_space
        NuvioCRouletteTheme.DETECTIVE -> R.string.nuvio_c_theme_detective
        NuvioCRouletteTheme.COMING_OF_AGE -> R.string.nuvio_c_theme_coming_of_age
        NuvioCRouletteTheme.TRUE_STORY -> R.string.nuvio_c_theme_true_story
        NuvioCRouletteTheme.DYSTOPIA -> R.string.nuvio_c_theme_dystopia
        NuvioCRouletteTheme.TWIST -> R.string.nuvio_c_theme_twist
        NuvioCRouletteTheme.ROAD_TRIP -> R.string.nuvio_c_theme_road_trip
        NuvioCRouletteTheme.SMALL_TOWN -> R.string.nuvio_c_theme_small_town
    }
)

@Composable
internal fun exploreLanguageLabel(l: NuvioCRouletteLanguage): String = stringResource(
    when (l) {
        NuvioCRouletteLanguage.ENGLISH -> R.string.nuvio_c_lang_en
        NuvioCRouletteLanguage.KOREAN -> R.string.nuvio_c_lang_ko
        NuvioCRouletteLanguage.JAPANESE -> R.string.nuvio_c_lang_ja
        NuvioCRouletteLanguage.SPANISH -> R.string.nuvio_c_lang_es
        NuvioCRouletteLanguage.FRENCH -> R.string.nuvio_c_lang_fr
        NuvioCRouletteLanguage.HINDI -> R.string.nuvio_c_lang_hi
        NuvioCRouletteLanguage.YORUBA -> R.string.nuvio_c_lang_yo
        NuvioCRouletteLanguage.MANDARIN -> R.string.nuvio_c_lang_zh
        NuvioCRouletteLanguage.CANTONESE -> R.string.nuvio_c_lang_cn
        NuvioCRouletteLanguage.GERMAN -> R.string.nuvio_c_lang_de
        NuvioCRouletteLanguage.ITALIAN -> R.string.nuvio_c_lang_it
        NuvioCRouletteLanguage.PORTUGUESE -> R.string.nuvio_c_lang_pt
        NuvioCRouletteLanguage.TURKISH -> R.string.nuvio_c_lang_tr
        NuvioCRouletteLanguage.ARABIC -> R.string.nuvio_c_lang_ar
        NuvioCRouletteLanguage.RUSSIAN -> R.string.nuvio_c_lang_ru
        NuvioCRouletteLanguage.DANISH -> R.string.nuvio_c_lang_da
        NuvioCRouletteLanguage.SWEDISH -> R.string.nuvio_c_lang_sv
        NuvioCRouletteLanguage.NORWEGIAN -> R.string.nuvio_c_lang_no
        NuvioCRouletteLanguage.TAMIL -> R.string.nuvio_c_lang_ta
        NuvioCRouletteLanguage.TELUGU -> R.string.nuvio_c_lang_te
        NuvioCRouletteLanguage.THAI -> R.string.nuvio_c_lang_th
        NuvioCRouletteLanguage.INDONESIAN -> R.string.nuvio_c_lang_id
    }
)

/**
 * [fork] round 86: a choice chip for the Genres panel and the range quick picks (36 dp). Picked = accent with a
 * tick; focused = white. [onLongClick] is optional.
 */
@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
internal fun ExploreChoiceChip(
    label: String,
    picked: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val window = com.nuvio.tv.NuvioCFeatures.WINDOWS_131 && com.nuvio.tv.ui.components.LocalWindow131.current // round 131: the pop-ups' one focus look
    Surface(
        onClick = { if (enabled) onClick() },
        modifier = modifier.height(36.dp).graphicsLayer { alpha = if (enabled) 1f else 0.4f },
        shape = ClickableSurfaceDefaults.shape(RoundedCornerShape(50)),
        scale = ClickableSurfaceDefaults.scale(focusedScale = if (window) 1f else 1.05f),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = if (picked) NuvioTheme.colors.Secondary else Color.White.copy(alpha = 0.08f),
            contentColor = if (picked) NuvioTheme.colors.OnSecondary else NuvioTheme.colors.TextPrimary,
            focusedContainerColor = if (!window) Color.White else if (picked) NuvioTheme.colors.Secondary else com.nuvio.tv.ui.components.windowFill131(),
            focusedContentColor = if (!window) Color.Black else if (picked) NuvioTheme.colors.OnSecondary else NuvioTheme.colors.TextPrimary
        ),
        border = ClickableSurfaceDefaults.border(
            focusedBorder = if (window) androidx.tv.material3.Border(NuvioTheme.focusRing.border(2.dp), shape = RoundedCornerShape(50)) else androidx.tv.material3.Border.None,
            border = androidx.tv.material3.Border(BorderStroke(NuvioTheme.spacing.hairline, if (picked) Color.Transparent else NuvioTheme.colors.Border), shape = RoundedCornerShape(50))
        )
    ) {
        Row(Modifier.fillMaxSize().padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
            if (picked) { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(15.dp)); Spacer(Modifier.width(5.dp)) }
            Text(label, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

/** [fork] round 86: section caption ("QUICK PICKS", "WHEN AND HOW GOOD"). */
@Composable
internal fun ExploreCaption(text: String, modifier: Modifier = Modifier) {
    Text(
        text.uppercase(),
        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, letterSpacing = 1.3.sp),
        color = NuvioTheme.colors.TextTertiary, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = modifier
    )
}
