package com.nuvio.tv.ui.screens.settings

// [fork] Nuvio C round 109 CONCIERGE_109: Settings > Layout > Concierge. The bar on Home, the page in the sidebar, how
// adventurous, genres to leave out, a reset, and a check of how well it knows you (it hides some of your own ratings,
// picks without them, and counts how many of its picks you had scored well).

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nuvio.tv.ui.components.PopupButton134 as Button // [fork] round 134: keeps its width in pop-ups
import androidx.tv.material3.ButtonDefaults
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.nuvio.tv.NuvioCFeatures
import com.nuvio.tv.R
import com.nuvio.tv.core.nuvioc.NuvioCConciergeEngine.Adventure
import com.nuvio.tv.core.nuvioc.NuvioCConciergeEngine.Report
import com.nuvio.tv.data.nuvioc.NuvioCConcierge
import com.nuvio.tv.data.nuvioc.NuvioCConciergePrefs
import com.nuvio.tv.ui.components.LoadingIndicator
import com.nuvio.tv.ui.components.NuvioDialog
import com.nuvio.tv.ui.screens.detail.requestFocusAfterFrames
import com.nuvio.tv.ui.theme.NuvioTheme
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.Locale
import javax.inject.Inject

data class NuvioCConciergeTest(val running: Boolean = false, val films: Report? = null, val shows: Report? = null)

@HiltViewModel
class NuvioCConciergeSettingsViewModel @Inject constructor(private val concierge: NuvioCConcierge) : ViewModel() {
    private val _test = MutableStateFlow(NuvioCConciergeTest())
    val test: StateFlow<NuvioCConciergeTest> = _test.asStateFlow()
    private val _reset = MutableStateFlow(false)
    val reset: StateFlow<Boolean> = _reset.asStateFlow()

    fun runTest() {
        if (_test.value.running) return
        _test.value = NuvioCConciergeTest(running = true)
        viewModelScope.launch {
            val (films, shows) = runCatching { concierge.report() }.getOrDefault(null to null)
            _test.value = NuvioCConciergeTest(false, films, shows)
        }
    }

    fun resetPicks() {
        _reset.value = true
        later { concierge.reset() }
        viewModelScope.launch { delay(4_000); _reset.value = false }
    }

    /** Several changes in a row are worked out once; it carries on when the page is left. */
    fun chooseAgain() = later { delay(2_500); concierge.chooseAgain() }

    private fun later(block: suspend () -> Unit) {
        job?.cancel()
        job = scope.launch { runCatching { block() } }
    }

    private companion object {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        var job: Job? = null
    }
}

/** The page's sidebar switch, with the other pages in Layout > Sidebar. */
@Composable
internal fun ConciergeMenuRow109() {
    val context = LocalContext.current
    val config by NuvioCConciergePrefs.config.collectAsState()
    SettingsToggleRow(
        title = stringResource(R.string.nuvio_c_concierge), subtitle = stringResource(R.string.nuvio_c_concierge_set_menu_sub), checked = config.menu,
        onToggle = { NuvioCConciergePrefs.setMenu(context, !config.menu) }
    )
}

@Composable
internal fun LayoutConciergeSection(viewModel: NuvioCConciergeSettingsViewModel = hiltViewModel()) {
    val context = LocalContext.current
    val config by NuvioCConciergePrefs.config.collectAsState()
    val reset by viewModel.reset.collectAsState()
    var dialog by remember { mutableStateOf<String?>(null) } // "adventure", "genres", "test"
    if (NuvioCFeatures.CONCIERGE_HOME_109) SettingsToggleRow(
        title = stringResource(R.string.nuvio_c_concierge_set_home), subtitle = stringResource(R.string.nuvio_c_concierge_set_home_sub), checked = config.home,
        onToggle = { NuvioCConciergePrefs.setHome(context, !config.home) }
    )
    SettingsToggleRow(
        title = stringResource(R.string.nuvio_c_concierge_set_menu), subtitle = stringResource(R.string.nuvio_c_concierge_set_menu_sub), checked = config.menu,
        onToggle = { NuvioCConciergePrefs.setMenu(context, !config.menu) }
    )
    val names = mapOf(
        Adventure.SAFE to stringResource(R.string.nuvio_c_concierge_set_adv_safe),
        Adventure.BALANCED to stringResource(R.string.nuvio_c_concierge_set_adv_balanced),
        Adventure.BOLD to stringResource(R.string.nuvio_c_concierge_set_adv_bold)
    )
    SettingsActionRow(
        title = stringResource(R.string.nuvio_c_concierge_set_adv), subtitle = null, value = names.getValue(config.adventure), onClick = { dialog = "adventure" }
    )
    val left = NuvioCConciergePrefs.GENRES.filter { it.lowercase() in config.leaveOut }
    SettingsActionRow(
        title = stringResource(R.string.nuvio_c_concierge_set_out), subtitle = stringResource(R.string.nuvio_c_concierge_set_out_sub),
        value = when { left.isEmpty() -> stringResource(R.string.nuvio_c_concierge_set_out_none); left.size <= 2 -> left.joinToString(", "); else -> left.size.toString() },
        onClick = { dialog = "genres" }
    )
    SettingsActionRow(
        title = stringResource(R.string.nuvio_c_concierge_set_test), subtitle = stringResource(R.string.nuvio_c_concierge_set_test_sub),
        onClick = { dialog = "test"; viewModel.runTest() }
    )
    SettingsActionRow(
        title = stringResource(R.string.nuvio_c_concierge_set_reset),
        subtitle = stringResource(if (reset) R.string.nuvio_c_concierge_set_reset_done else R.string.nuvio_c_concierge_set_reset_sub),
        trailingIcon = if (reset) Icons.Default.Check else Icons.AutoMirrored.Filled.KeyboardArrowRight,
        onClick = { viewModel.resetPicks() }
    )
    when (dialog) {
        "adventure" -> SettingsSingleChoiceDialog(
            title = stringResource(R.string.nuvio_c_concierge_set_adv),
            options = listOf(
                SettingsPickerOption(Adventure.SAFE, names.getValue(Adventure.SAFE), stringResource(R.string.nuvio_c_concierge_set_adv_safe_sub)),
                SettingsPickerOption(Adventure.BALANCED, names.getValue(Adventure.BALANCED), stringResource(R.string.nuvio_c_concierge_set_adv_balanced_sub)),
                SettingsPickerOption(Adventure.BOLD, names.getValue(Adventure.BOLD), stringResource(R.string.nuvio_c_concierge_set_adv_bold_sub))
            ),
            selectedValue = config.adventure,
            onOptionSelected = { a ->
                dialog = null
                if (a != config.adventure) { NuvioCConciergePrefs.setAdventure(context, a); viewModel.chooseAgain() }
            },
            onDismiss = { dialog = null }
        )
        "genres" -> SettingsMultiChoiceDialog(
            title = stringResource(R.string.nuvio_c_concierge_set_out),
            options = NuvioCConciergePrefs.GENRES.map { SettingsPickerOption(it.lowercase(), it) },
            selectedValues = config.leaveOut.toList(),
            onValuesSelected = { picked ->
                if (picked.toSet() != config.leaveOut) { NuvioCConciergePrefs.setLeaveOut(context, picked.toSet()); viewModel.chooseAgain() }
                dialog = null // round 127: Save closes the window
            },
            onDismiss = { dialog = null },
            subtitle = stringResource(R.string.nuvio_c_concierge_set_out_sub)
        )
        "test" -> TestDialog(viewModel) { dialog = null }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun TestDialog(viewModel: NuvioCConciergeSettingsViewModel, onDismiss: () -> Unit) {
    val test by viewModel.test.collectAsState()
    val first = remember { FocusRequester() }
    LaunchedEffect(Unit) { first.requestFocusAfterFrames() }
    NuvioDialog(onDismiss = onDismiss, title = stringResource(R.string.nuvio_c_concierge_set_test), subtitle = stringResource(R.string.nuvio_c_concierge_set_test_sub), width = 520.dp) {
        if (test.running) {
            LoadingIndicator()
            Text(stringResource(R.string.nuvio_c_concierge_set_test_busy), style = MaterialTheme.typography.bodyMedium, color = NuvioTheme.colors.TextSecondary)
        } else {
            Side(stringResource(R.string.nuvio_c_concierge_set_test_films), test.films)
            Side(stringResource(R.string.nuvio_c_concierge_set_test_shows), test.shows)
        }
        Button(
            onClick = onDismiss, modifier = Modifier.focusRequester(first),
            colors = ButtonDefaults.colors(containerColor = NuvioTheme.colors.BackgroundCard, contentColor = NuvioTheme.colors.TextPrimary)
        ) { Text(stringResource(R.string.nuvio_c_concierge_set_close)) }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun Side(name: String, r: Report?) {
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(name, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold), color = NuvioTheme.colors.TextPrimary)
        val style = MaterialTheme.typography.bodyMedium
        if (r == null) {
            Text(stringResource(R.string.nuvio_c_concierge_set_test_few), style = style, color = NuvioTheme.colors.TextSecondary)
            return@Column
        }
        fun n(v: Double) = String.format(Locale.US, "%.1f", v)
        Text(stringResource(R.string.nuvio_c_concierge_set_test_loved, n(r.loved), n(r.plain), n(r.luck)), style = style, color = NuvioTheme.colors.TextPrimary)
        Text(stringResource(R.string.nuvio_c_concierge_set_test_bad, n(r.disliked)) + " \u00B7 " + stringResource(R.string.nuvio_c_concierge_set_test_n, r.rated), style = style, color = NuvioTheme.colors.TextSecondary)
    }
}
