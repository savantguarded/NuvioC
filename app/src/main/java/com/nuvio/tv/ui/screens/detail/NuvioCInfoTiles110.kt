@file:OptIn(androidx.tv.material3.ExperimentalTvMaterial3Api::class)

package com.nuvio.tv.ui.screens.detail

// [fork] Nuvio C round 110 INFO_TILES_110: the Information block as tiles. The same fields as the lines of rounds 43 to 83,
// nothing added: Facts on the left, Where to watch over Awards on the right, both sides ending level. Without a major award
// the Awards tile goes and the other two take the full width, one under the other. Awards come last (Wikidata), so until
// they answer their tile holds its place with a dash.

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.Placeable
import androidx.compose.ui.layout.SubcomposeLayout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.nuvio.tv.NuvioCFeatures
import com.nuvio.tv.R
import com.nuvio.tv.core.nuvioc.NuvioCRound110Rules
import com.nuvio.tv.core.nuvioc.NuvioCRound70Rules.WatchProvider
import com.nuvio.tv.ui.theme.NuvioTheme

private val TILE = Color(0xFF17181C)
private val TILE_SHAPE = RoundedCornerShape(10.dp)
private val TILE_GAP = 12.dp
private const val NONE = "\u2013"
private const val WATCH_ROWS = 3

/** Facts, in reading order; Based on always follows them. */
private val FILM_FACTS = listOf(
    R.string.nuvio_c_info_theatrical, R.string.nuvio_c_info_digital, R.string.nuvio_c_info_budget, R.string.nuvio_c_info_box_office,
    R.string.nuvio_c_info_country, R.string.nuvio_c_info_language
)
private val SHOW_FACTS = NUVIO_C_SHOW_SLOTS - R.string.nuvio_c_info_based_on

@Composable
internal fun NuvioCInfoTiles110(info: NuvioCDetailInfo, margin: Dp) {
    val names = mapOf(
        NuvioCAwardBody.OSCARS to stringResource(R.string.nuvio_c_award_oscars),
        NuvioCAwardBody.EMMYS to stringResource(R.string.nuvio_c_award_emmys),
        NuvioCAwardBody.GLOBES to stringResource(R.string.nuvio_c_award_globes),
        NuvioCAwardBody.BAFTA to stringResource(R.string.nuvio_c_award_bafta),
        NuvioCAwardBody.FESTIVALS to stringResource(R.string.nuvio_c_award_festivals)
    )
    val wins = remember(info.awards, names) { NuvioCAwardBodies.winsLines(info.awards, names) }
    val awards = NuvioCFeatures.DETAIL_AWARDS_WINS && (wins.isNotEmpty() || !info.awardsChecked)
    val watch = NuvioCFeatures.WHERE_TO_WATCH
    Column(Modifier.fillMaxWidth().padding(horizontal = margin)) {
        Text(stringResource(R.string.nuvio_c_info_title), style = MaterialTheme.typography.titleLarge, color = NuvioTheme.colors.TextPrimary, maxLines = 1, modifier = Modifier.padding(bottom = 12.dp))
        if (awards) SideBySide(
            facts = { Inside(R.string.nuvio_c_info_facts) { Facts(info, 2) } },
            watch = if (watch) ({ Inside(R.string.nuvio_c_info_where_to_watch) { Services(info.watch.orEmpty()) } }) else null,
            awards = { Inside(R.string.nuvio_c_info_awards) { Awards(wins) } }
        ) else {
            Box(Modifier.fillMaxWidth().background(TILE, TILE_SHAPE)) { Inside(R.string.nuvio_c_info_facts) { Facts(info, 4) } }
            if (watch) {
                Spacer(Modifier.padding(top = TILE_GAP))
                Box(Modifier.fillMaxWidth().background(TILE, TILE_SHAPE)) { Inside(R.string.nuvio_c_info_where_to_watch) { Services(info.watch.orEmpty()) } }
            }
        }
    }
}

/** Two equal columns. The tiles' grounds are laid out after what stands on them, so both sides end at the same height. */
@Composable
private fun SideBySide(facts: @Composable () -> Unit, watch: (@Composable () -> Unit)?, awards: @Composable () -> Unit) {
    val none: @Composable () -> Unit = {}
    val grounds: @Composable () -> Unit = { repeat(3) { Box(Modifier.background(TILE, TILE_SHAPE)) } }
    Layout(contents = listOf(facts, watch ?: none, awards, grounds), modifier = Modifier.fillMaxWidth()) { (f, w, a, g), constraints ->
        val gap = TILE_GAP.roundToPx()
        val side = ((constraints.maxWidth - gap) / 2).coerceAtLeast(0)
        val c = Constraints.fixedWidth(side)
        val left = f.first().measure(c)
        val top = w.firstOrNull()?.measure(c)
        val low = a.first().measure(c)
        val lowAt = top?.let { it.height + gap } ?: 0
        val height = maxOf(left.height, lowAt + low.height)
        val g0 = g[0].measure(Constraints.fixed(side, height))
        val g1 = g[1].measure(Constraints.fixed(side, top?.height ?: 0))
        val g2 = g[2].measure(Constraints.fixed(side, height - lowAt))
        val x = constraints.maxWidth - side
        layout(constraints.maxWidth, height) {
            g0.placeRelative(0, 0)
            left.placeRelative(0, 0)
            if (top != null) { g1.placeRelative(x, 0); top.placeRelative(x, 0) }
            g2.placeRelative(x, lowAt)
            low.placeRelative(x, lowAt)
        }
    }
}

/** A tile's room and its heading. */
@Composable
private fun Inside(title: Int, content: @Composable () -> Unit) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 16.dp), verticalArrangement = Arrangement.spacedBy(11.dp)) {
        Text(stringResource(title), style = MaterialTheme.typography.labelMedium.copy(fontSize = 11.5.sp, lineHeight = 15.sp, fontWeight = FontWeight.Medium), color = NuvioTheme.colors.Secondary, maxLines = 1)
        content()
    }
}

@Composable
private fun small(): TextStyle = MaterialTheme.typography.bodySmall.copy(fontSize = 10.5.sp, lineHeight = 14.sp)

@Composable
private fun value(): TextStyle = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.5.sp, lineHeight = 18.sp)

@Composable
private fun none(): Color = NuvioTheme.extendedColors.textTertiary.copy(alpha = 0.6f)

@Composable
private fun Facts(info: NuvioCDetailInfo, columns: Int) {
    val byLabel = info.rows.associateBy { it.label }
    @Composable fun text(label: Int): String? = byLabel[label]?.value?.let { v ->
        if (v.startsWith("\u0000")) v.drop(1).toIntOrNull()?.let { stringResource(it) } else v
    }?.takeIf { it.isNotBlank() }
    val rows = (if (info.show) SHOW_FACTS else FILM_FACTS).chunked(columns)
    val based = R.string.nuvio_c_info_based_on
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        rows.forEachIndexed { i, row ->
            Row(horizontalArrangement = Arrangement.spacedBy(15.dp)) {
                row.forEach { Fact(stringResource(it), text(it), Modifier.weight(1f)) }
                // the last line has room left: Based on takes it
                if (row.size < columns) { if (i == rows.lastIndex) Fact(stringResource(based), text(based), Modifier.weight((columns - row.size).toFloat())) }
            }
        }
        if (rows.last().size == columns) Fact(stringResource(based), text(based), Modifier.fillMaxWidth())
    }
}

@Composable
private fun Fact(label: String, text: String?, modifier: Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(1.dp)) {
        Text(label, style = small(), color = NuvioTheme.extendedColors.textTertiary, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(text ?: NONE, style = value(), color = if (text != null) NuvioTheme.colors.TextPrimary else none(), maxLines = 2, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun Awards(wins: List<Pair<String, String>>) {
    if (wins.isEmpty()) { Text(NONE, style = value(), color = none()); return }
    Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
        wins.forEach { (name, what) ->
            Column {
                Text(name, style = value().copy(fontWeight = FontWeight.Medium), color = NuvioTheme.colors.TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(what, style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp, lineHeight = 16.sp), color = NuvioTheme.colors.TextSecondary)
            }
        }
    }
}

/** The services in up to three lines; when there are more, the last place says how many. */
@Composable
private fun Services(list: List<WatchProvider>) {
    if (list.isEmpty()) { Text(NONE, style = value(), color = none()); return }
    val iconPx = with(LocalDensity.current) { 22.dp.roundToPx() }
    SubcomposeLayout(Modifier.fillMaxWidth()) { constraints ->
        val free = Constraints(maxWidth = constraints.maxWidth)
        val gapX = 17.dp.roundToPx()
        val gapY = 10.dp.roundToPx()
        val all = list.mapIndexed { i, p -> subcompose(i) { Service(p, iconPx) }.first().measure(free) }
        val widths = all.map { it.width }
        val shown = NuvioCRound110Rules.fit(widths, constraints.maxWidth, gapX, WATCH_ROWS, 72.dp.roundToPx())
        val parts: List<Placeable> = if (shown == list.size) all else all.take(shown) + subcompose("more") {
            Box(Modifier.padding(vertical = 2.dp)) { Text(stringResource(R.string.nuvio_c_info_more_services, list.size - shown), style = value(), color = NuvioTheme.colors.TextSecondary, maxLines = 1) }
        }.first().measure(free)
        val lines = NuvioCRound110Rules.wrap(parts.map { it.width }, constraints.maxWidth, gapX)
        val tall = parts.maxOf { it.height }
        val count = lines.last().first + 1
        layout(constraints.maxWidth, count * tall + (count - 1) * gapY) {
            parts.forEachIndexed { i, p -> p.placeRelative(lines[i].second, lines[i].first * (tall + gapY) + (tall - p.height) / 2) }
        }
    }
}

@Composable
private fun Service(p: WatchProvider, iconPx: Int) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        WatchLogo107(p.name, p.logoPath, iconPx)
        Spacer(Modifier.width(7.dp))
        Text(p.name, style = value(), color = NuvioTheme.colors.TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.widthIn(max = 150.dp))
    }
}
