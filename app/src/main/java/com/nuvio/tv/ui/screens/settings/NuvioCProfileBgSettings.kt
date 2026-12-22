package com.nuvio.tv.ui.screens.settings

import android.content.Context
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.focus.focusRequester
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.nuvio.tv.domain.model.AmbientModeSettings
import com.nuvio.tv.domain.model.enabledAddons
import com.nuvio.tv.domain.repository.AddonRepository
import com.nuvio.tv.ui.components.NuvioCTrendingBg
import com.nuvio.tv.ui.screens.ambient.AmbientSlideLoader
import com.nuvio.tv.ui.screens.ambient.ambientCatalogs
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

// [fork] Nuvio C round 53d `profile_bg_catalogs`: Settings > Appearance > Profile background. A toggle and a catalog
// picker (up to three), the same as Ambient mode, feed the profile picker's pictures: the catalogs' backdrops, with
// each title's logo and genres at the bottom right over the dark overlay. Off = the TMDB trending pool. Kept on this
// TV (the picker shows before a profile is chosen).

@EntryPoint
@InstallIn(SingletonComponent::class)
interface NuvioCProfileBgEntryPoint {
    fun ambientSlideLoader(): AmbientSlideLoader
    fun addonRepository(): AddonRepository
}

/** Reads the chosen catalogs and hands their pictures to the profile picker pool. */
internal suspend fun nuvioCRefreshProfileBgCatalogs(context: Context) {
    if (!com.nuvio.tv.NuvioCFeatures.PROFILE_BG_CATALOGS || !NuvioCTrendingBg.catalogOn.value) return
    val ep = EntryPointAccessors.fromApplication(context.applicationContext, NuvioCProfileBgEntryPoint::class.java)
    val slides = runCatching { ep.ambientSlideLoader().load(NuvioCTrendingBg.catalogKeys.value) }.getOrDefault(emptyList())
    NuvioCTrendingBg.setCatalogPool(context, slides.map { s ->
        NuvioCTrendingBg.Entry(
            id = s.id,
            title = s.title,
            backdrop = s.backdropUrl,
            logo = s.logoUrl,
            tag = "",
            meta = "",
            line = s.genres.joinToString(" · ")
        )
    })
}

@Composable
internal fun NuvioCProfileBgSettingsCard() {
    if (!com.nuvio.tv.NuvioCFeatures.PROFILE_BG_CATALOGS || !com.nuvio.tv.NuvioCFeatures.PROFILE_BG_BUILTIN) return
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    LaunchedEffect(Unit) { NuvioCTrendingBg.loadSettings(context) }
    val ep = remember { EntryPointAccessors.fromApplication(context.applicationContext, NuvioCProfileBgEntryPoint::class.java) }
    val catalogs by remember { ep.addonRepository().getInstalledAddons().map { it.enabledAddons().ambientCatalogs() } }.collectAsState(initial = emptyList())
    val on by NuvioCTrendingBg.catalogOn
    val keys by NuvioCTrendingBg.catalogKeys
    val selected = keys.filter { k -> catalogs.any { it.key == k } }
    var showCatalogs by remember { mutableStateOf(false) }

    SettingsGroupCard(
        modifier = Modifier.fillMaxWidth(),
        title = "Profile background",
        subtitle = "Pictures behind the profiles when the app starts"
    ) {
        SettingsToggleRow(
            title = "Use catalogs",
            subtitle = if (on) "Backdrops from your chosen catalogs, with logo and genres" else "Off: what's trending on TMDB today",
            checked = on,
            onToggle = {
                NuvioCTrendingBg.setCatalogOn(context, !on)
                if (!on) scope.launch { nuvioCRefreshProfileBgCatalogs(context) }
            }
        )
        if (on) SettingsActionRow(
            title = "Catalogs",
            subtitle = "Up to ${AmbientModeSettings.MAX_CATALOGS}, mixed together",
            value = if (selected.isEmpty()) "Home hero" else "${selected.size} of ${AmbientModeSettings.MAX_CATALOGS}",
            enabled = catalogs.isNotEmpty(),
            onClick = { showCatalogs = true }
        )
        if (com.nuvio.tv.NuvioCFeatures.PROFILE_WEATHER_90 && !com.nuvio.tv.NuvioCFeatures.WEATHER_CARD_105) NuvioCWeatherSettingRows90() // [fork] round 90
    }
    if (com.nuvio.tv.NuvioCFeatures.PROFILE_WEATHER_90 && com.nuvio.tv.NuvioCFeatures.WEATHER_CARD_105) SettingsGroupCard( // [fork] round 105: its own card, it isn't a background
        modifier = Modifier.fillMaxWidth(),
        title = "Weather",
        subtitle = "On the profile screen"
    ) { NuvioCWeatherSettingRows90() }

    if (showCatalogs) {
        SettingsMultiChoiceDialog(
            title = "Profile background catalogs",
            subtitle = "Pick up to ${AmbientModeSettings.MAX_CATALOGS}",
            options = catalogs.map { c -> SettingsPickerOption(c.key, c.title, description = c.source) },
            selectedValues = selected,
            onValuesSelected = { picked ->
                NuvioCTrendingBg.setCatalogKeys(context, picked)
                showCatalogs = false
                scope.launch { nuvioCRefreshProfileBgCatalogs(context) }
            },
            onDismiss = { showCatalogs = false },
            width = 620.dp,
            maxHeight = 460.dp,
            maxSelections = AmbientModeSettings.MAX_CATALOGS
        )
    }
}

// ---- [fork] round 90 PROFILE_WEATHER_90: weather on the profile screen (this TV) ----------------------------------

@Composable
private fun NuvioCWeatherSettingRows90() {
    val context = LocalContext.current
    var weatherOn by remember { mutableStateOf(com.nuvio.tv.core.nuvioc.NuvioCWeather90.enabled(context)) }
    var fahrenheit by remember { mutableStateOf(com.nuvio.tv.core.nuvioc.NuvioCWeather90.fahrenheit(context)) }
    var city by remember { mutableStateOf(com.nuvio.tv.core.nuvioc.NuvioCWeather90.cityOverride(context)) }
    var editing by remember { mutableStateOf(false) }
    SettingsToggleRow(
        title = if (com.nuvio.tv.NuvioCFeatures.WEATHER_CARD_105) "Show weather" else "Weather",
        subtitle = "Temperature and sky beside the clock (Open-Meteo)",
        checked = weatherOn,
        onToggle = {
            weatherOn = !weatherOn
            com.nuvio.tv.core.nuvioc.NuvioCWeather90.setEnabled(context, weatherOn)
        }
    )
    if (weatherOn) {
        SettingsToggleRow(
            title = "Fahrenheit",
            subtitle = if (fahrenheit) "Shown in \u00B0F" else "Off: shown in \u00B0C",
            checked = fahrenheit,
            onToggle = {
                fahrenheit = !fahrenheit
                com.nuvio.tv.core.nuvioc.NuvioCWeather90.setFahrenheit(context, fahrenheit)
            }
        )
        SettingsActionRow(
            title = if (com.nuvio.tv.NuvioCFeatures.WEATHER_CARD_105) "City" else "Weather city",
            subtitle = "Empty: the city of your Calendar time zone",
            value = city.ifBlank { "Calendar city" },
            onClick = { editing = true }
        )
    }
    if (editing) NuvioCWeatherCityDialog90(
        current = city,
        onSave = { value ->
            city = value.trim()
            com.nuvio.tv.core.nuvioc.NuvioCWeather90.setCityOverride(context, city)
            editing = false
        },
        onDismiss = { editing = false }
    )
}

@Composable
private fun NuvioCWeatherCityDialog90(current: String, onSave: (String) -> Unit, onDismiss: () -> Unit) {
    var value by remember(current) { mutableStateOf(current) }
    val inputFocus = remember { androidx.compose.ui.focus.FocusRequester() }
    val keyboard = androidx.compose.ui.platform.LocalSoftwareKeyboardController.current
    com.nuvio.tv.ui.components.NuvioDialog(
        onDismiss = onDismiss,
        title = "Weather city",
        subtitle = "A city name, e.g. Abuja. Leave empty to use the Calendar time zone's city.",
        width = 620.dp
    ) {
        androidx.tv.material3.Card(
            onClick = { inputFocus.requestFocus() },
            modifier = Modifier.fillMaxWidth(),
            colors = androidx.tv.material3.CardDefaults.colors(
                containerColor = com.nuvio.tv.ui.theme.NuvioTheme.colors.BackgroundElevated,
                focusedContainerColor = com.nuvio.tv.ui.theme.NuvioTheme.colors.BackgroundElevated
            ),
            shape = androidx.tv.material3.CardDefaults.shape(androidx.compose.foundation.shape.RoundedCornerShape(10.dp)),
            scale = androidx.tv.material3.CardDefaults.scale(focusedScale = 1f)
        ) {
            androidx.compose.foundation.layout.Box(Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
                androidx.compose.foundation.text.BasicTextField(
                    value = value,
                    onValueChange = { value = it.take(60) },
                    modifier = Modifier.fillMaxWidth().focusRequester(inputFocus),
                    singleLine = true,
                    keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(imeAction = androidx.compose.ui.text.input.ImeAction.Done),
                    keyboardActions = androidx.compose.foundation.text.KeyboardActions(onDone = { keyboard?.hide() }),
                    textStyle = androidx.tv.material3.MaterialTheme.typography.bodyMedium.copy(color = com.nuvio.tv.ui.theme.NuvioTheme.colors.TextPrimary),
                    cursorBrush = androidx.compose.ui.graphics.SolidColor(com.nuvio.tv.ui.theme.NuvioTheme.colors.Primary)
                )
            }
        }
        androidx.compose.foundation.layout.Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(10.dp, androidx.compose.ui.Alignment.End)
        ) {
            androidx.tv.material3.Button(onClick = onDismiss) { androidx.tv.material3.Text("Cancel") }
            androidx.tv.material3.Button(onClick = { onSave("") }) { androidx.tv.material3.Text("Use Calendar city") }
            androidx.tv.material3.Button(onClick = { onSave(value) }) { androidx.tv.material3.Text("Save") }
        }
    }
}
