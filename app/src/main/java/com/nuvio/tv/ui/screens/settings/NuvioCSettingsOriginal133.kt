package com.nuvio.tv.ui.screens.settings

// [fork] Nuvio C round 133 SETTINGS_ORIGINAL_133 (canvas "Nuvio C: Round 133", boards 1 to 3): official's own list of categories and
// sections again, drawn in our look, with "Find a setting" above it. Only five rows stand in another section than official's
// ([NuvioCSettingsFind133.moved]). Sections open in place; the search opens the category and the section and goes to the row.

import android.content.Context
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.nuvio.tv.NuvioCFeatures
import com.nuvio.tv.R
import com.nuvio.tv.ui.screens.collection.NuvioTextField
import com.nuvio.tv.ui.theme.NuvioTheme

/** The list on the left: the search, then official's categories as they come. */
internal fun nuvioCSettingsCategories133(official: List<SettingsCategory>): List<SettingsCategory> = listOf(SettingsCategory.C_FIND) + official

/** Where a row stands. [section]: a [LayoutSection] or [PlaybackSection] that has to be open, or the [Src131] of a page inside Integrations. */
internal class Place133(val title: Any, val category: SettingsCategory, val section: Any?, /** False: there is no row of that name, only the place. */ val row: Boolean = true)

internal object NuvioCSettingsFind133 {
    /** Rows that stand in another section than the one official draws them in. */
    val moved: Map<Any, Any> = mapOf(
        R.string.layout_use_episode_thumbnails_calendar to LayoutSection.CALENDAR, R.string.layout_blur_calendar to LayoutSection.CALENDAR,
        R.string.autoplay_preload_next_episode to PlaybackSection.UP_NEXT,
        R.string.settings_stream_badges_in_player_title to PlaybackSection.PLAYER_INTERFACE, R.string.settings_stream_player_badges_title to PlaybackSection.PLAYER_INTERFACE
    )

    private val inside = setOf(Src131.CLOUD, Src131.USENET, Src131.TMDB, Src131.RATINGS, Src131.MDB_KEY, Src131.TVDB_KEY, Src131.RATINGS_ROW)

    fun place(from: Any, title: Any): Place133 = when (val at = moved[title] ?: from) {
        is LayoutSection -> Place133(title, SettingsCategory.LAYOUT, at, row = title != NUVIO_C_MENU_PAGES_131)
        is PlaybackSection -> Place133(title, SettingsCategory.PLAYBACK, at)
        Src131.ACCOUNT -> Place133(title, SettingsCategory.ACCOUNT, null, row = false)
        Src131.PROFILES -> Place133(title, SettingsCategory.PROFILES, null)
        Src131.PARTY -> Place133(title, SettingsCategory.WATCH_PARTY, null)
        Src131.PROFILE_SCREEN, Src131.THEME, Src131.SCREENSAVER -> Place133(title, SettingsCategory.APPEARANCE, null)
        Src131.HOME_ROWS, Src131.ADDONS, Src131.SERVERS -> Place133(title, SettingsCategory.CONTENT_DISCOVERY, null)
        Src131.LIVE -> Place133(title, SettingsCategory.LIVE_TV, null)
        Src131.TRACKING -> Place133(title, SettingsCategory.TRACKING, null)
        Src131.ADVANCED -> Place133(title, SettingsCategory.ADVANCED, null)
        Src131.MENU_PAGES -> Place133(title, SettingsCategory.LAYOUT, LayoutSection.SIDEBAR, row = false)
        in inside -> Place133(title, SettingsCategory.INTEGRATION, at, row = at == Src131.TMDB)
        else -> Place133(title, SettingsCategory.ABOUT, null)
    }

    val rows: List<Place133> by lazy {
        NuvioCSettingsTitles131.of.flatMap { (from, rows) -> rows.map { place(from, it.title) } } +
            LayoutSection.entries.filter { it != LayoutSection.DISCOVER_LAYOUT }.map { Place133(it.title, SettingsCategory.LAYOUT, it, row = false) } +
            PlaybackSection.entries.map { Place133(it.title, SettingsCategory.PLAYBACK, it, row = false) }
    }

    /** Only the moved rows of [section], or all but those that moved out of it. */
    fun out(context: Context, section: Any): Pick131 = Pick131(not = moved.filterValues { it != section }.keys.map { nuvioCName131(context, it) }.toSet(), flow = false)
    fun only(context: Context, section: Any): Pick131 = Pick131(only = moved.filterValues { it == section }.keys.map { nuvioCName131(context, it) }.toSet(), flow = false)
}

/** What a search result asks of the category it opens. */
internal class Find133(val category: SettingsCategory, val section: Any?, val target: Target131?)
internal val LocalFind133 = compositionLocalOf<Find133?> { null }

/** Around a category: the panels behind its rows, which scroll inside it. */
@Composable
internal fun NuvioCSettingsGround133(find: Find133?, content: @Composable () -> Unit) {
    if (!NuvioCFeatures.SETTINGS_ORIGINAL_133) { content(); return }
    val context = LocalContext.current
    val marks = remember { Marks131(NuvioCSettingsNew131.fresh(context).map { nuvioCName131(context, it) }.toSet(), NuvioCSettingsMap131.LOCAL.map { nuvioCName131(context, it) }.toSet()) }
    val panels = rememberPanels132()
    CompositionLocalProvider(LocalPanels132 provides panels, LocalMarks131 provides marks, LocalFind133 provides find, LocalTarget131 provides find?.target) {
        Box(if (panels != null) Modifier.fillMaxSize().clipToBounds().nuvioCPanelGround132(panels).padding(horizontal = 4.dp) else Modifier.fillMaxSize()) { content() }
    }
}

/** The rows of an open section: a darker panel of their own inside the section's. */
@Composable
internal fun NuvioCOpenSection133(content: @Composable ColumnScope.() -> Unit) {
    val inner = remember { Panels132() }
    val dark = Color.Black.copy(alpha = 0.34f).compositeOver(NuvioTheme.colors.BackgroundElevated)
    Box(Modifier.nuvioCPanelRow132().fillMaxWidth().padding(start = 8.dp, end = 8.dp, top = 2.dp, bottom = 6.dp)) {
        CompositionLocalProvider(LocalPanels132 provides inner) {
            Box(Modifier.fillMaxWidth().nuvioCPanelGround132(inner, dark).padding(horizontal = 4.dp, vertical = 3.dp)) { SettingsGroupCard(content = content) }
        }
    }
}

/** The categories with something new in them, for the dot in the list. */
@Composable
internal fun rememberNew133(): Set<SettingsCategory> {
    val context = LocalContext.current
    return remember { val fresh = NuvioCSettingsNew131.fresh(context); if (fresh.isEmpty()) emptySet() else NuvioCSettingsFind133.rows.filter { it.title in fresh }.map { it.category }.toSet() }
}

private fun section133(context: Context, section: Any?): String = when (section) {
    is LayoutSection -> context.getString(section.title)
    is PlaybackSection -> context.getString(section.title)
    Src131.CLOUD -> context.getString(R.string.debrid_title)
    Src131.USENET -> context.getString(R.string.usenet_title)
    Src131.TMDB -> "TMDB"
    Src131.RATINGS, Src131.MDB_KEY, Src131.RATINGS_ROW -> context.getString(R.string.mdblist_title)
    Src131.TVDB_KEY -> context.getString(R.string.nuvio_c_tvdb_title)
    else -> ""
}

/** Every row by name; with nothing typed, what is new. OK goes to the row where it stands. [names]: the categories on show. */
@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
internal fun NuvioCFindSettings133(names: Map<SettingsCategory, String>, initial: FocusRequester?, onGo: (Place133, String?) -> Unit) {
    val context = LocalContext.current
    var words by rememberSaveable { mutableStateOf("") }
    val fresh = remember { NuvioCSettingsNew131.fresh(context) }
    val all = remember(names) { NuvioCSettingsFind133.rows.filter { it.category in names }.map { it to nuvioCName131(context, it.title) } }
    val hits = remember(words, all) {
        val q = words.trim()
        all.filter { (row, name) -> if (q.isEmpty()) row.title in fresh else com.nuvio.tv.core.nuvioc.NuvioCRound131Rules.found(q, name + " " + NuvioCSettingsOld132.names[row.title].orEmpty()) }
            .distinctBy { (row, name) -> Triple(name, row.category, row.section) }.take(40)
    }
    Column(Modifier.fillMaxSize()) {
        Head131(null, "Find a setting")
        NuvioTextField(words, { words = it }, Modifier.fillMaxWidth().padding(start = 4.dp, end = 4.dp, bottom = 10.dp), "Try subtitles, badge, trailer or sync", initial)
        Text(
            when { words.isBlank() -> if (hits.isEmpty()) "Search by name. OK on a result goes straight to it." else "New since the last update"; hits.isEmpty() -> "Nothing with that name"; hits.size == 1 -> "1 setting"; else -> "${hits.size} settings" },
            Modifier.padding(start = 18.dp, bottom = 6.dp), style = MaterialTheme.typography.bodySmall, color = NuvioTheme.colors.TextSecondary
        )
        CompositionLocalProvider(LocalMarks131 provides Marks131(new = fresh.map { nuvioCName131(context, it) }.toSet())) {
            Scrolls131(Modifier.weight(1f)) {
                hits.forEach { (row, name) ->
                    key(row.category, row.section, name) {
                        val part = section133(context, row.section).takeIf { it.isNotEmpty() && it != name }
                        SettingsActionRow(title = name, subtitle = listOfNotNull(names[row.category], part).joinToString(" / "), onClick = { onGo(row, if (row.row) name else if (row.section is LayoutSection || row.section is PlaybackSection) section133(context, row.section) else null) })
                    }
                }
            }
        }
    }
}
