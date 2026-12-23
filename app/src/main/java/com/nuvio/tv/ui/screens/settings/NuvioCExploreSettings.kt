package com.nuvio.tv.ui.screens.settings

// [fork] Nuvio C round 85 EXPLORE_REGION (plan A4): Settings > Layout > Explore, where Roulette's settings were.
// Show Explore in the sidebar, Your region (per profile, synced; Nigeria preselected; the US where TMDB has
// little data), and Reset hidden picks (round 105; was Refresh, the match counts renew daily on their own).

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Check
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nuvio.tv.R
import com.nuvio.tv.data.nuvioc.NuvioCExploreConfig
import com.nuvio.tv.data.nuvioc.NuvioCExplorePrefs
import com.nuvio.tv.data.nuvioc.NuvioCExploreRegion
import com.nuvio.tv.data.nuvioc.NuvioCExploreRepository
import com.nuvio.tv.ui.components.NuvioDialog
import com.nuvio.tv.ui.screens.detail.requestFocusAfterFrames
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class NuvioCExploreSettingsViewModel @Inject constructor(
    private val prefs: NuvioCExplorePrefs,
    private val repo: NuvioCExploreRepository
) : ViewModel() {
    val config: StateFlow<NuvioCExploreConfig> = prefs.config

    /** null = idle, -1 = working, -2 = failed, else titles counted. */
    private val _refresh = MutableStateFlow<Int?>(null)
    val refresh: StateFlow<Int?> = _refresh.asStateFlow()

    fun setMenuVisible(on: Boolean) = prefs.setMenuVisible(on)
    fun setRegion(code: String) = prefs.setRegion(code)

    /** [fork] round 105 EXPLORE_RESET_105: true for a few seconds after a reset. */
    private val _reset = MutableStateFlow(false)
    val reset: StateFlow<Boolean> = _reset.asStateFlow()

    /** Titles this profile already shuffled may come up again. Recent picks stay; match counts refresh daily by themselves. */
    fun resetHidden() {
        repo.clearSeen()
        _reset.value = true
        viewModelScope.launch { delay(4_000); _reset.value = false }
    }

    fun refreshCounts() {
        if (_refresh.value == -1) return
        _refresh.value = -1
        viewModelScope.launch {
            val started = System.currentTimeMillis()
            val n = runCatching { repo.clearAndCount(NuvioCExploreRegion(config.value.region)) }.getOrDefault(0)
            val elapsed = System.currentTimeMillis() - started
            if (elapsed < 700) delay(700 - elapsed)
            val result = if (n > 0) n else -2
            _refresh.value = result
            delay(4_000)
            if (_refresh.value == result) _refresh.value = null
        }
    }
}

/** Lives in Settings > Layout, after Calendar (Roulette's place). */
@Composable
internal fun LayoutExploreSection(viewModel: NuvioCExploreSettingsViewModel = hiltViewModel()) {
    val config by viewModel.config.collectAsState()
    var regionOpen by remember { mutableStateOf(false) }
    if (!com.nuvio.tv.NuvioCFeatures.SETTINGS_ORDER_108) SettingsToggleRow( // round 108: else in Layout > Sidebar
        title = stringResource(R.string.nuvio_c_explore_setting_menu),
        subtitle = stringResource(R.string.nuvio_c_explore_setting_menu_sub),
        checked = config.menuVisible,
        onToggle = { viewModel.setMenuVisible(!config.menuVisible) }
    )
    if (com.nuvio.tv.NuvioCFeatures.EXPLORE_REGION) SettingsActionRow(
        title = stringResource(R.string.nuvio_c_explore_setting_region),
        subtitle = stringResource(R.string.nuvio_c_explore_setting_region_sub),
        value = NuvioCExploreRegion.CHOICES.firstOrNull { it.first == config.region }?.second ?: config.region,
        onClick = { regionOpen = true }
    )
    if (com.nuvio.tv.NuvioCFeatures.EXPLORE_RESET_105) {
        val done by viewModel.reset.collectAsState()
        SettingsActionRow(
            title = stringResource(R.string.nuvio_c_explore_reset),
            subtitle = stringResource(R.string.nuvio_c_explore_reset_sub),
            value = if (done) stringResource(R.string.nuvio_c_explore_reset_done) else null,
            trailingIcon = if (done) Icons.Default.Check else Icons.AutoMirrored.Filled.KeyboardArrowRight,
            onClick = { viewModel.resetHidden() }
        )
    }
    val status by viewModel.refresh.collectAsState()
    if (!com.nuvio.tv.NuvioCFeatures.EXPLORE_RESET_105) SettingsActionRow(
        title = stringResource(R.string.nuvio_c_explore_setting_refresh),
        subtitle = stringResource(R.string.nuvio_c_explore_setting_refresh_sub),
        value = when (val s = status) {
            null -> null
            -1 -> stringResource(R.string.nuvio_c_shuffle_refreshing)
            -2 -> stringResource(R.string.nuvio_c_shuffle_refresh_failed)
            else -> stringResource(R.string.nuvio_c_shuffle_refreshed, s)
        },
        trailingIcon = if ((status ?: 0) > 0) Icons.Default.Check else Icons.AutoMirrored.Filled.KeyboardArrowRight,
        onClick = { viewModel.refreshCounts() }
    )
    if (regionOpen) {
        val first = remember { FocusRequester() }
        LaunchedEffect(Unit) { first.requestFocusAfterFrames() }
        NuvioDialog(
            onDismiss = { regionOpen = false },
            title = stringResource(R.string.nuvio_c_explore_setting_region),
            subtitle = stringResource(R.string.nuvio_c_explore_setting_region_sub),
            width = 520.dp,
            contentSpacing = 8.dp
        ) {
            Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()).padding(vertical = 2.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                val currentIndex = NuvioCExploreRegion.CHOICES.indexOfFirst { it.first == config.region }.coerceAtLeast(0)
                NuvioCExploreRegion.CHOICES.forEachIndexed { i, (code, name) ->
                    com.nuvio.tv.ui.screens.explore.ExploreFilterRowShell(
                        label = name, value = "", set = code == config.region, compact = false, chevronRight = true,
                        onClick = { viewModel.setRegion(code); regionOpen = false },
                        modifier = if (i == currentIndex) Modifier.focusRequester(first) else Modifier,
                        trailing = {
                            if (code == config.region) androidx.tv.material3.Icon(Icons.Default.Check, contentDescription = null, tint = com.nuvio.tv.ui.theme.NuvioTheme.focusRing.solidColor)
                        }
                    )
                }
            }
        }
    }
}
