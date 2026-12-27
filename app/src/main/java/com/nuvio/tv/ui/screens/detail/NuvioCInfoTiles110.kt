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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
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
import com.nuvio.tv.core.nuvioc.NuvioCRound112Rules
import com.nuvio.tv.core.nuvioc.NuvioCRound117Rules
import com.nuvio.tv.core.nuvioc.NuvioCRound118Rules
import com.nuvio.tv.core.nuvioc.NuvioCRound114Rules
import com.nuvio.tv.core.nuvioc.NuvioCRound70Rules.WatchProvider
import com.nuvio.tv.ui.theme.NuvioTheme

/** Round 118 INFO_PLAIN_118: the theme's own card colour (was a fixed grey in every theme). */
private val TILE: Color @Composable get() = if (NuvioCFeatures.INFO_PLAIN_118) NuvioTheme.colors.BackgroundCard else Color(0xFF17181C)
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
        Text(stringResource(R.string.nuvio_c_info_title), style = nuvioCRowTitle123(), color = NuvioTheme.colors.TextPrimary, maxLines = 1, modifier = Modifier.padding(bottom = 12.dp).nuvioCSameHeight123())
        if (NuvioCFeatures.INFO_STEADY_114) SideBySide( // [fork] round 114: three tiles on every page, each thing in its own place
            facts = { Inside(R.string.nuvio_c_info_facts) { Facts114(info) } },
            watch = if (watch) ({ Inside(R.string.nuvio_c_info_where_to_watch) { Services114(info) } }) else null,
            awards = if (NuvioCFeatures.DETAIL_AWARDS_WINS) ({ Inside(R.string.nuvio_c_info_awards) { Awards114(wins, info.awardsChecked) } }) else null,
            waits = NuvioCFeatures.INFO_WAIT_119 && !info.loaded, awardsWait = NuvioCFeatures.INFO_WAIT_119 && !info.awardsChecked,
            middle = NuvioCFeatures.INFO_EMPTY_MIDDLE_128 && wins.isEmpty() // [fork] round 128
        ) else if (NuvioCFeatures.INFO_GRID_112) { // [fork] round 112: two columns whatever is known, unknown facts left out
            if (watch || awards) SideBySide(
                facts = { Inside(R.string.nuvio_c_info_facts) { FactGrid112(info, 2) } },
                watch = if (watch) ({ Inside(R.string.nuvio_c_info_where_to_watch) { Services112(info) } }) else null,
                awards = if (awards) ({ Inside(R.string.nuvio_c_info_awards) { Awards(wins) } }) else null
            ) else Box(Modifier.fillMaxWidth().background(TILE, TILE_SHAPE)) { Inside(R.string.nuvio_c_info_facts) { FactGrid112(info, 4) } }
        } else if (awards) SideBySide(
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
private fun SideBySide(facts: @Composable () -> Unit, watch: (@Composable () -> Unit)?, awards: (@Composable () -> Unit)?, waits: Boolean = false, awardsWait: Boolean = false, middle: Boolean = false) {
    val none: @Composable () -> Unit = {}
    // [fork] round 119: while a tile waits its words are laid out but not drawn, so it already has its height
    @Composable fun ground(wait: Boolean) { if (wait) com.nuvio.tv.ui.components.NuvioCWaitBox119(Modifier, TILE_SHAPE, TILE) else Box(Modifier.background(TILE, TILE_SHAPE)) }
    val grounds: @Composable () -> Unit = { ground(waits); ground(waits); ground(awardsWait) }
    // [fork] round 122 DETAILS_FADE_122: the words come up in place instead of standing there at once (the strengths live here, above the switch below)
    val fade = NuvioCFeatures.DETAILS_FADE_122
    val factsUp = com.nuvio.tv.ui.components.rememberNuvioCFade122(!waits)
    val awardsUp = com.nuvio.tv.ui.components.rememberNuvioCFade122(!awardsWait)
    fun hidden(wait: Boolean, up: androidx.compose.runtime.State<Float>, content: @Composable () -> Unit): @Composable () -> Unit =
        if (fade) ({ Box(Modifier.graphicsLayer { alpha = up.value; compositingStrategy = androidx.compose.ui.graphics.CompositingStrategy.ModulateAlpha }) { content() } })
        else if (!wait) content else ({ Box(Modifier.graphicsLayer { alpha = 0f }) { content() } })
    if (awardsWait || waits) com.nuvio.tv.ui.components.NuvioCWaitGroup119 { Tiles119(hidden(waits, factsUp, facts), if (watch == null) none else hidden(waits, factsUp, watch), if (awards == null) none else hidden(awardsWait, awardsUp, awards), grounds, middle) }
    else if (fade) Tiles119(hidden(false, factsUp, facts), if (watch == null) none else hidden(false, factsUp, watch), if (awards == null) none else hidden(false, awardsUp, awards), grounds, middle)
    else Tiles119(facts, watch ?: none, awards ?: none, grounds, middle)
}

@Composable
private fun Tiles119(facts: @Composable () -> Unit, watch: @Composable () -> Unit, awards: @Composable () -> Unit, grounds: @Composable () -> Unit, middle: Boolean = false) {
    Layout(contents = listOf(facts, watch, awards, grounds), modifier = Modifier.fillMaxWidth()) { (f, w, a, g), constraints ->
        val gap = TILE_GAP.roundToPx()
        val side = ((constraints.maxWidth - gap) / 2).coerceAtLeast(0)
        val c = Constraints.fixedWidth(side)
        val left = f.first().measure(c)
        val top = w.firstOrNull()?.measure(c)
        val low = a.firstOrNull()?.measure(c)
        val lowAt = if (low == null) 0 else top?.let { it.height + gap } ?: 0
        val height = maxOf(left.height, if (low == null) top?.height ?: 0 else lowAt + low.height)
        val g0 = g[0].measure(Constraints.fixed(side, height))
        // [fork] round 112: with no Awards, Where to watch has the whole right side
        val g1 = g[1].measure(Constraints.fixed(side, if (low == null) height else top?.height ?: 0))
        val g2 = g[2].measure(Constraints.fixed(side, if (low == null) 0 else height - lowAt))
        val x = constraints.maxWidth - side
        layout(constraints.maxWidth, height) {
            g0.placeRelative(0, 0)
            left.placeRelative(0, 0)
            if (top != null) { g1.placeRelative(x, 0); top.placeRelative(x, 0) }
            if (low != null) { g2.placeRelative(x, lowAt); low.placeRelative(x, lowAt + if (middle) (height - lowAt - low.height) / 2 else 0) }
        }
    }
}

/** A tile's room and its heading. */
@Composable
private fun Inside(title: Int, content: @Composable () -> Unit) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 16.dp), verticalArrangement = Arrangement.spacedBy(11.dp)) {
        if (!NuvioCFeatures.INFO_PLAIN_118) Text(stringResource(title), style = MaterialTheme.typography.labelMedium.copy(fontSize = 11.5.sp, lineHeight = 15.sp, fontWeight = FontWeight.Medium), color = NuvioTheme.colors.Secondary, maxLines = 1)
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

/** [fork] round 112: only what is known, on one grid: every cell of a column starts at the same place. */
@Composable
private fun FactGrid112(info: NuvioCDetailInfo, columns: Int) {
    val byLabel = info.rows.associateBy { it.label }
    val order = (if (info.show) SHOW_FACTS else FILM_FACTS) + R.string.nuvio_c_info_based_on
    val known = order.mapNotNull { label ->
        val v = byLabel[label]?.value.orEmpty()
        val text = if (v.startsWith("\u0000")) v.drop(1).toIntOrNull()?.let { stringResource(it) }.orEmpty() else v
        if (text.isBlank()) null else stringResource(label) to text
    }
    if (known.isEmpty()) { Text(NONE, style = value(), color = none()); return }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        known.chunked(columns).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(15.dp)) {
                row.forEach { (label, text) -> Fact(label, text, Modifier.weight(1f)) }
                repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

/** [fork] round 114: every fact keeps its place, one line each, a dash when unknown. Based on has the whole width and two lines. */
@Composable
private fun Facts114(info: NuvioCDetailInfo) {
    val byLabel = info.rows.associateBy { it.label }
    @Composable fun text(label: Int): String? = byLabel[label]?.value?.let { v ->
        if (v.startsWith("\u0000")) v.drop(1).toIntOrNull()?.let { stringResource(it) } else v
    }?.takeIf { it.isNotBlank() }
    @Composable fun one(label: Int, modifier: Modifier, lines: Int) = Column(modifier) {
        val known = text(label)
        Text(stringResource(label), style = small(), color = NuvioTheme.extendedColors.textTertiary, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(known ?: NONE, style = value().copy(fontSize = 13.sp), color = if (known != null) NuvioTheme.colors.TextPrimary else none(), minLines = lines, maxLines = lines, overflow = TextOverflow.Ellipsis)
    }
    Column(verticalArrangement = Arrangement.spacedBy(11.dp)) {
        // the left side holds the long ones (countries), so it is the wider one
        val wide = if (info.show) 1.5f else 1.9f
        (if (info.show) SHOW_FACTS else FILM_FACTS).chunked(2).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(15.dp)) { row.forEachIndexed { i, label -> one(label, Modifier.weight(if (i == 0) wide else 1f), 1) } }
        }
        one(R.string.nuvio_c_info_based_on, Modifier.fillMaxWidth(), 2)
    }
}

/** [fork] round 118 INFO_PLAIN_118: the logos alone, larger. */
@Composable
private fun Services118(services: List<NuvioCRound112Rules.Service>) {
    val logo = 40.dp
    val px = with(LocalDensity.current) { logo.roundToPx() }
    androidx.compose.foundation.layout.BoxWithConstraints(Modifier.fillMaxWidth()) {
        val fit = ((maxWidth + 12.dp) / (logo + 12.dp)).toInt().coerceAtLeast(1)
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) { services.take(fit).forEach { s -> WatchLogo107(s.name, s.provider.logoPath, px, logo) } }
    }
}

/** [fork] round 117 WATCH_FIT_117: the services side by side with one gap between them, as many as fit whole. */
@Composable
private fun Services117(services: List<NuvioCRound112Rules.Service>, iconPx: Int) {
    Layout(
        content = {
            services.forEach { s ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    WatchLogo107(s.name, s.provider.logoPath, iconPx)
                    Spacer(Modifier.width(7.dp))
                    Text(s.name, style = value().copy(fontSize = 12.5.sp, lineHeight = 16.sp), color = NuvioTheme.colors.TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        },
        modifier = Modifier.fillMaxWidth().height(31.dp)
    ) { measurables, constraints ->
        val gap = 24.dp.roundToPx()
        val all = measurables.map { it.measure(Constraints(maxWidth = constraints.maxWidth)) }
        val shown = NuvioCRound117Rules.fits(all.map { it.width }, constraints.maxWidth, gap)
        layout(constraints.maxWidth, constraints.maxHeight) {
            var x = 0
            all.take(shown).forEach { it.placeRelative(x, (constraints.maxHeight - it.height) / 2); x += it.width + gap }
        }
    }
}

/** [fork] round 114: the three most popular services (TMDB's own order; streaming before rent and buy), each in its third. */
@Composable
private fun Services114(info: NuvioCDetailInfo) {
    val services = remember(info.watch) { NuvioCRound112Rules.services(info.watch.orEmpty()).take(if (NuvioCFeatures.WATCH_FIT_117) 8 else 3) }
    val iconPx = with(LocalDensity.current) { 26.dp.roundToPx() }
    if (NuvioCFeatures.INFO_PLAIN_118 && services.isNotEmpty()) { Services118(services); return }
    if (NuvioCFeatures.WATCH_FIT_117 && services.isNotEmpty()) { Services117(services, iconPx); return }
    Row(Modifier.fillMaxWidth().height(if (NuvioCFeatures.INFO_WAIT_119 && NuvioCFeatures.INFO_PLAIN_118) 40.dp else 31.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
        if (info.watch == null) { Text(NONE, style = value(), color = none()); return@Row } // the lookup failed: nothing is claimed
        if (services.isEmpty()) { Text(stringResource(R.string.nuvio_c_info_not_streaming), style = value().copy(fontSize = 12.5.sp), color = NuvioTheme.colors.TextSecondary, maxLines = 1); return@Row }
        services.forEach { s ->
            Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                WatchLogo107(s.name, s.provider.logoPath, iconPx)
                Spacer(Modifier.width(7.dp))
                Text(s.name, style = value().copy(fontSize = 12.5.sp, lineHeight = 16.sp), color = NuvioTheme.colors.TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        repeat(3 - services.size) { Spacer(Modifier.weight(1f)) }
    }
}

/** [fork] round 114: one line a body; the tile stays when there is nothing to show. */
@Composable
private fun Awards114(wins: List<Pair<String, String>>, checked: Boolean) {
    if (wins.isEmpty()) {
        if (checked) Text(stringResource(R.string.nuvio_c_info_no_awards), style = value().copy(fontSize = 12.5.sp), color = NuvioTheme.colors.TextSecondary) else Text(NONE, style = value(), color = none())
        return
    }
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        wins.forEach { (name, what) ->
            Column {
                Text(name, style = value().copy(fontSize = 12.5.sp, lineHeight = 16.5.sp, fontWeight = FontWeight.Medium), color = NuvioTheme.colors.TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (NuvioCFeatures.INFO_PLAIN_118) Text(NuvioCRound118Rules.awards(what), style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp, lineHeight = 16.sp), color = NuvioTheme.colors.TextSecondary) // every award, on as many lines as it takes
                else Text(NuvioCRound114Rules.awards(what), style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp, lineHeight = 15.sp), color = NuvioTheme.colors.TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

/** [fork] round 112: each service once, smaller names, and one line for the ones also sold inside another app. */
@Composable
private fun Services112(info: NuvioCDetailInfo) {
    val services = remember(info.watch) { NuvioCRound112Rules.services(info.watch.orEmpty()) }
    if (info.watch == null) { Text(NONE, style = value(), color = none()); return } // the lookup failed: nothing is claimed
    if (services.isEmpty()) {
        Text(stringResource(R.string.nuvio_c_info_no_service), style = serviceStyle112(), color = NuvioTheme.colors.TextSecondary)
        val digital = info.rows.firstOrNull { it.label == R.string.nuvio_c_info_digital }?.value?.takeIf { it.isNotBlank() && !it.startsWith("\u0000") }
        if (digital != null) Text(stringResource(R.string.nuvio_c_info_digital_on, digital), style = small(), color = NuvioTheme.extendedColors.textTertiary)
        return
    }
    Services(services.map { it.provider.copy(name = it.name) })
    services.filter { it.inside.isNotEmpty() }.take(2).forEach {
        Text(stringResource(R.string.nuvio_c_info_also_inside, it.name, it.inside.joinToString(", ")), style = small(), color = NuvioTheme.extendedColors.textTertiary, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun serviceStyle112(): TextStyle = MaterialTheme.typography.bodyMedium.copy(fontSize = 11.5.sp, lineHeight = 16.sp)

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
        Text(p.name, style = if (NuvioCFeatures.INFO_GRID_112) serviceStyle112() else value(), color = NuvioTheme.colors.TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.widthIn(max = 150.dp))
    }
}
