package com.nuvio.tv.ui.screens.settings

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.nuvio.tv.R
import com.nuvio.tv.core.calendar.CalendarSettings
import com.nuvio.tv.core.calendar.NuvioCSoonFilter
import com.nuvio.tv.core.calendar.NuvioCSoonGenre
import com.nuvio.tv.core.calendar.NuvioCSoonPicky
import com.nuvio.tv.core.calendar.NuvioCSoonShow

// [fork] round 78 CALENDAR_EXTENDED_78 / SOON_FILTERS_78: Calendar settings rows for the Extended calendar switch, what
// it adds, and the Coming Soon filters. Only official settings parts: toggle rows, action rows with a value, and
// official's single / multi choice dialogs, so the rows look and move like every other settings page.

@Composable
internal fun NuvioCCalendarExtendedRows(
    viewModel: CalendarSettingsViewModel,
    current: CalendarSettings,
    openDialog: (String) -> Unit
) {
    SettingsToggleRow(
        title = stringResource(R.string.nuvio_c_calendar_extended),
        subtitle = stringResource(R.string.nuvio_c_calendar_extended_sub),
        checked = current.extended,
        onToggle = { viewModel.setExtended(!current.extended) }
    )
    if (!current.extended) return
    SettingsToggleRow(
        title = stringResource(R.string.nuvio_c_calendar_films),
        subtitle = stringResource(R.string.nuvio_c_calendar_films_sub),
        checked = current.films,
        onToggle = { viewModel.setFilms(!current.films) }
    )
    SettingsToggleRow(
        title = stringResource(R.string.calendar_setting_lists),
        subtitle = stringResource(R.string.calendar_setting_lists_sub),
        checked = current.includePersonalLists,
        onToggle = { viewModel.setIncludePersonalLists(!current.includePersonalLists) }
    )
    if (com.nuvio.tv.NuvioCFeatures.CALENDAR_MDBLIST && !com.nuvio.tv.NuvioCFeatures.CALENDAR_NO_MDBLIST_SWITCH && viewModel.mdbListSignedIn()) {
        SettingsToggleRow(
            title = stringResource(R.string.nuvio_c_calendar_mdblist),
            subtitle = stringResource(R.string.nuvio_c_calendar_mdblist_sub),
            checked = current.useMdbListCalendar,
            onToggle = { viewModel.setUseMdbListCalendar(!current.useMdbListCalendar) }
        )
    }
    if (!com.nuvio.tv.NuvioCFeatures.CALENDAR_TMDB_SOON) return
    val count by viewModel.soonCount.collectAsState()
    val soonSub = stringResource(R.string.nuvio_c_calendar_soon_sub_78)
    SettingsToggleRow(
        title = stringResource(R.string.nuvio_c_calendar_soon_78),
        subtitle = count?.takeIf { current.useTmdbSoonCalendar }?.let {
            soonSub + " · " + pluralStringResource(R.plurals.nuvio_c_soon_count, it, it)
        } ?: soonSub,
        checked = current.useTmdbSoonCalendar,
        onToggle = { viewModel.setUseTmdbSoonCalendar(!current.useTmdbSoonCalendar) }
    )
    if (!current.useTmdbSoonCalendar || !com.nuvio.tv.NuvioCFeatures.SOON_FILTERS_78) return
    val filter = current.soonFilter
    SettingsActionRow(
        title = stringResource(R.string.nuvio_c_soon_picky),
        subtitle = nuvioCPickyDescription(filter.picky),
        value = nuvioCPickyLabel(filter.picky),
        onClick = { openDialog("soon_picky") }
    )
    SettingsActionRow(
        title = stringResource(R.string.nuvio_c_soon_genres),
        subtitle = stringResource(R.string.nuvio_c_soon_genres_sub),
        value = nuvioCGenresValue(filter.leaveOut),
        onClick = { openDialog("soon_genres") }
    )
    SettingsActionRow(
        title = stringResource(R.string.nuvio_c_soon_show),
        subtitle = stringResource(R.string.nuvio_c_soon_show_sub),
        value = nuvioCShowLabel(filter.show),
        onClick = { openDialog("soon_show") }
    )
}

@Composable
internal fun NuvioCSoonFilterDialog(
    which: String,
    filter: NuvioCSoonFilter,
    onChange: (NuvioCSoonFilter) -> Unit,
    onDismiss: () -> Unit
) {
    when (which) {
        "soon_picky" -> SettingsSingleChoiceDialog(
            title = stringResource(R.string.nuvio_c_soon_picky),
            options = NuvioCSoonPicky.entries.map { SettingsPickerOption(it, nuvioCPickyLabel(it), nuvioCPickyDescription(it)) },
            selectedValue = filter.picky,
            onOptionSelected = { onChange(filter.copy(picky = it)); onDismiss() },
            onDismiss = onDismiss
        )
        "soon_genres" -> SettingsMultiChoiceDialog(
            title = stringResource(R.string.nuvio_c_soon_genres),
            subtitle = stringResource(R.string.nuvio_c_soon_genres_sub),
            options = NuvioCSoonGenre.entries.map { SettingsPickerOption(it, nuvioCGenreLabel(it)) },
            selectedValues = NuvioCSoonGenre.entries.filter { it in filter.leaveOut },
            onValuesSelected = { onChange(filter.copy(leaveOut = it.toSet())); onDismiss() },
            onDismiss = onDismiss
        )
        "soon_show" -> SettingsSingleChoiceDialog(
            title = stringResource(R.string.nuvio_c_soon_show),
            options = NuvioCSoonShow.entries.map { SettingsPickerOption(it, nuvioCShowLabel(it)) },
            selectedValue = filter.show,
            onOptionSelected = { onChange(filter.copy(show = it)); onDismiss() },
            onDismiss = onDismiss
        )
    }
}

@Composable
private fun nuvioCPickyLabel(picky: NuvioCSoonPicky): String = stringResource(
    when (picky) {
        NuvioCSoonPicky.BIG -> R.string.nuvio_c_soon_picky_big
        NuvioCSoonPicky.NOTABLE -> R.string.nuvio_c_soon_picky_notable
        NuvioCSoonPicky.EVERYTHING -> R.string.nuvio_c_soon_picky_everything
    }
)

@Composable
private fun nuvioCPickyDescription(picky: NuvioCSoonPicky): String = stringResource(
    when (picky) {
        NuvioCSoonPicky.BIG -> R.string.nuvio_c_soon_picky_big_sub
        NuvioCSoonPicky.NOTABLE -> R.string.nuvio_c_soon_picky_notable_sub
        NuvioCSoonPicky.EVERYTHING -> R.string.nuvio_c_soon_picky_everything_sub
    }
)

@Composable
private fun nuvioCShowLabel(show: NuvioCSoonShow): String = stringResource(
    when (show) {
        NuvioCSoonShow.BOTH -> R.string.nuvio_c_soon_show_both
        NuvioCSoonShow.FILMS -> R.string.nuvio_c_soon_show_films
        NuvioCSoonShow.SHOWS -> R.string.nuvio_c_soon_show_shows
    }
)

@Composable
private fun nuvioCGenreLabel(genre: NuvioCSoonGenre): String = stringResource(
    when (genre) {
        NuvioCSoonGenre.TV_MOVIE -> R.string.nuvio_c_soon_genre_tv_movie
        NuvioCSoonGenre.HORROR -> R.string.nuvio_c_soon_genre_horror
        NuvioCSoonGenre.ANIMATION -> R.string.nuvio_c_soon_genre_animation
        NuvioCSoonGenre.DOCUMENTARY -> R.string.nuvio_c_soon_genre_documentary
        NuvioCSoonGenre.FAMILY -> R.string.nuvio_c_soon_genre_family
        NuvioCSoonGenre.ROMANCE -> R.string.nuvio_c_soon_genre_romance
        NuvioCSoonGenre.MUSIC -> R.string.nuvio_c_soon_genre_music
    }
)

/** The row's value: none, one or two names, or the first name and "+N", so it stays on one line. */
@Composable
private fun nuvioCGenresValue(leaveOut: Set<NuvioCSoonGenre>): String {
    val names = NuvioCSoonGenre.entries.filter { it in leaveOut }.map { nuvioCGenreLabel(it) }
    return when {
        names.isEmpty() -> stringResource(R.string.action_none)
        names.size <= 2 -> names.joinToString(", ")
        else -> names.first() + " +" + (names.size - 1)
    }
}
