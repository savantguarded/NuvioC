package com.nuvio.tv.ui.screens.settings

import com.nuvio.tv.ui.theme.NuvioTheme

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nuvio.tv.R
import com.nuvio.tv.ui.screens.addon.QrCodeOverlay

@Composable
fun LayoutSettingsScreen(
    viewModel: LayoutSettingsViewModel = hiltViewModel(),
    onBackPress: () -> Unit
) {
    BackHandler { onBackPress() }

    SettingsStandaloneScaffold(
        title = stringResource(R.string.layout_title),
        subtitle = stringResource(R.string.layout_subtitle)
    ) {
        LayoutSettingsContent(viewModel = viewModel)
    }
}

@Composable
fun LayoutSettingsContent(
    viewModel: LayoutSettingsViewModel = hiltViewModel(),
    initialFocusRequester: FocusRequester? = null,
    essentialMode: Boolean = false
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val streamBadgeUiState by viewModel.streamBadgeUiState.collectAsStateWithLifecycle()
    val customPosterQrState by viewModel.customPosterQrState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val sections = visibleLayoutSections(
        essentialMode = essentialMode,
        focusedPosterHasOptions = uiState.focusedPosterHasOptions()
    )
    var expandedSections by rememberSaveable(essentialMode) {
        mutableStateOf(if (essentialMode) listOf(LayoutSection.HOME_LAYOUT.name) else emptyList())
    }
    val customPosterQrFocusRequester = remember { FocusRequester() }
    val streamBadgeQrFocusRequester = remember { FocusRequester() }

    LaunchedEffect(streamBadgeUiState.serverError) {
        val error = streamBadgeUiState.serverError ?: return@LaunchedEffect
        com.nuvio.tv.ui.components.NuvioCMessage112.makeText(context, error, Toast.LENGTH_SHORT).show()
    }

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        SettingsDetailHeader(
            title = stringResource(R.string.layout_title),
            subtitle = stringResource(
                if (essentialMode) R.string.layout_selection_subtitle else R.string.layout_subtitle
            )
        )

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            SettingsGroupCard(modifier = Modifier.fillMaxSize()) {
                val listState = rememberLazyListState()
                val find133 = LocalFind133.current // [fork] round 133: a search result opens its section
                LaunchedEffect(find133) {
                    val at = sections.indexOf(find133?.section as? LayoutSection ?: return@LaunchedEffect)
                    if (at >= 0) { if (sections[at].name !in expandedSections) expandedSections = expandedSections + sections[at].name; listState.scrollToItem(at) }
                }
                Box(modifier = Modifier.fillMaxSize()) {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = 18.dp),
                        verticalArrangement = Arrangement.spacedBy(if (nuvioCPanels132()) 5.dp else NuvioTheme.spacing.md) // [fork] round 133
                    ) {
                        items(items = sections, key = { it.name }) { section ->
                            val expanded = section.name in expandedSections
                            SettingsCollapsibleSection(
                                title = stringResource(section.title),
                                description = stringResource(section.description),
                                icon = section.icon,
                                expanded = expanded,
                                onToggle = {
                                    expandedSections = if (expanded) {
                                        expandedSections - section.name
                                    } else {
                                        expandedSections + section.name
                                    }
                                },
                                focusRequester = if (section == sections.first()) initialFocusRequester else null,
                                nuvioCValue = if (section == LayoutSection.HOME_LAYOUT) nuvioCLayoutName133(uiState) else null,
                                modifier = Modifier.testTag(LayoutSettingsTestTags.section(section))
                            ) {
                                LayoutSectionContent(
                                    section = section,
                                    uiState = uiState,
                                    streamBadgeUiState = streamBadgeUiState,
                                    viewModel = viewModel,
                                    customPosterQrFocusRequester = customPosterQrFocusRequester,
                                    streamBadgeQrFocusRequester = streamBadgeQrFocusRequester
                                )
                            }
                        }
                    }
                    SettingsVerticalScrollIndicators(state = listState)
                }
            }

        if (streamBadgeUiState.isQrModeActive) {
            QrCodeOverlay(
                qrBitmap = streamBadgeUiState.qrCodeBitmap,
                serverUrl = streamBadgeUiState.serverUrl,
                instruction = stringResource(R.string.stream_badge_qr_instruction),
                onClose = {
                    streamBadgeQrFocusRequester.requestFocus()
                    viewModel.stopStreamBadgeQrMode()
                },
                qrSize = 168.dp,
                modifier = Modifier.clip(settingsGroupShape())
            )
        }

        if (customPosterQrState.isActive) {
            QrCodeOverlay(
                qrBitmap = customPosterQrState.qrCodeBitmap,
                serverUrl = customPosterQrState.serverUrl,
                instruction = stringResource(R.string.custom_poster_qr_instruction),
                onClose = {
                    customPosterQrFocusRequester.requestFocus()
                    viewModel.stopCustomPosterQrMode()
                },
                qrSize = 168.dp,
                modifier = Modifier.clip(settingsGroupShape())
            )
        }
        }
    }
}

/** [fork] round 133: Featured is Modern with the carousel, so the layout alone doesn't say it. */
@Composable
private fun nuvioCLayoutName133(uiState: LayoutSettingsUiState): String {
    val featured = com.nuvio.tv.ui.screens.home.rememberNuvioCFeaturedSetting().first
    return when (uiState.selectedLayout) {
        com.nuvio.tv.domain.model.HomeLayout.MODERN -> if (featured) "Featured" else "Modern"
        com.nuvio.tv.domain.model.HomeLayout.GRID -> "Grid"
        com.nuvio.tv.domain.model.HomeLayout.CLASSIC -> "Classic"
    }
}

/** [fork] round 133 SETTINGS_ORIGINAL_133: the Calendar's two rows stand with the Calendar, the player's badges with the player. */
@Composable
private fun LayoutSectionContent(
    section: LayoutSection,
    uiState: LayoutSettingsUiState,
    streamBadgeUiState: StreamBadgeSettingsUiState,
    viewModel: LayoutSettingsViewModel,
    customPosterQrFocusRequester: FocusRequester,
    streamBadgeQrFocusRequester: FocusRequester
) {
    val context = LocalContext.current
    @Composable
    fun rows(of: LayoutSection) = LayoutSectionRows(of, uiState, streamBadgeUiState, viewModel, customPosterQrFocusRequester, streamBadgeQrFocusRequester)
    if (!com.nuvio.tv.NuvioCFeatures.SETTINGS_ORIGINAL_133 || LocalPick131.current != null) { rows(section); return }
    if (section == LayoutSection.CONTINUE_WATCHING || section == LayoutSection.STREAMS) {
        val out = remember(section) { NuvioCSettingsFind133.out(context, section) }
        androidx.compose.runtime.CompositionLocalProvider(LocalPick131 provides out) { rows(section) }
        return
    }
    rows(section)
    if (section == LayoutSection.CALENDAR) {
        val only = remember { NuvioCSettingsFind133.only(context, section) }
        androidx.compose.runtime.CompositionLocalProvider(LocalPick131 provides only) { rows(LayoutSection.CONTINUE_WATCHING) }
    }
}

@Composable
private fun LayoutSectionRows(
    section: LayoutSection,
    uiState: LayoutSettingsUiState,
    streamBadgeUiState: StreamBadgeSettingsUiState,
    viewModel: LayoutSettingsViewModel,
    customPosterQrFocusRequester: FocusRequester,
    streamBadgeQrFocusRequester: FocusRequester
) {
    val onEvent: (LayoutSettingsEvent) -> Unit = viewModel::onEvent
    when (section) {
        LayoutSection.HOME_LAYOUT -> LayoutHomeLayoutSection(uiState, onEvent)
        LayoutSection.SEARCH_LAYOUT -> LayoutSearchLayoutSection(uiState, onEvent)
        LayoutSection.DISCOVER_LAYOUT -> Unit // [fork] round 72: Discover layouts removed (PR #4981 ported for Search only)
        LayoutSection.HOME_CONTENT -> LayoutHomeContentSection(uiState, onEvent)
        LayoutSection.SIDEBAR -> LayoutSidebarSection(uiState, onEvent)
        LayoutSection.CALENDAR -> LayoutCalendarSection() // [fork] library_calendar
        LayoutSection.CONCIERGE -> LayoutConciergeSection() // [fork] round 109
        LayoutSection.EXPLORE -> LayoutExploreSection() // [fork] round 85 EXPLORE (was Roulette's section)
        LayoutSection.CONTINUE_WATCHING -> LayoutContinueWatchingSection(uiState, onEvent)
        LayoutSection.FOCUSED_POSTER -> LayoutFocusedPosterSection(uiState, onEvent)
        LayoutSection.POSTER_CARD -> LayoutPosterCardSection(uiState, onEvent)
        LayoutSection.CARD_DEPTH -> LayoutCardDepthSection(uiState, onEvent)
        LayoutSection.CUSTOM_POSTERS -> LayoutCustomPosterSection(
            uiState = uiState,
            onEvent = onEvent,
            onConfigureViaPhone = viewModel::startCustomPosterQrMode,
            focusRequester = customPosterQrFocusRequester
        )
        LayoutSection.DETAIL_PAGE -> LayoutDetailPageSection(uiState, onEvent)
        LayoutSection.TRAILERS -> LayoutTrailersSection108(uiState, onEvent) // [fork] round 108
        LayoutSection.STREAMS -> LayoutStreamsSection(
            streamBadgeUiState = streamBadgeUiState,
            onShowFileSizeBadgesChange = viewModel::setShowFileSizeBadges,
            onShowAddonLogoChange = viewModel::setShowAddonLogo,
            onBadgePlacementSelected = viewModel::setStreamBadgePlacement,
            onConfigureBadges = viewModel::startStreamBadgeQrMode,
            onShowInPlayerChange = viewModel::setShowBadgesInPlayer,
            onPlayerBadgeSourceSelected = viewModel::setPlayerBadgeSource,
            configureBadgesFocusRequester = streamBadgeQrFocusRequester
        )
    }
}

/** [fork] round 131: where a phone code's row is, so the focus finds it again when the code closes. */
internal class Qr131 { val poster = FocusRequester(); val badge = FocusRequester() }
internal val LocalQr131 = androidx.compose.runtime.compositionLocalOf { Qr131() }

/** [fork] round 131 SETTINGS_MAP_131: one section's rows, for a page of the new Settings. */
@Composable
internal fun NuvioCLayoutPart131(section: LayoutSection, viewModel: LayoutSettingsViewModel = hiltViewModel()) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val streamBadgeUiState by viewModel.streamBadgeUiState.collectAsStateWithLifecycle()
    val qr = LocalQr131.current
    if (section in visibleLayoutSections(essentialMode = false, focusedPosterHasOptions = uiState.focusedPosterHasOptions())) {
        LayoutSectionContent(section, uiState, streamBadgeUiState, viewModel, qr.poster, qr.badge)
    }
}

/** [fork] round 131: the two phone codes, over the whole page. */
@Composable
internal fun NuvioCLayoutCodes131(qr: Qr131, viewModel: LayoutSettingsViewModel = hiltViewModel()) {
    val badges by viewModel.streamBadgeUiState.collectAsStateWithLifecycle()
    val poster by viewModel.customPosterQrState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    LaunchedEffect(badges.serverError) {
        val error = badges.serverError ?: return@LaunchedEffect
        com.nuvio.tv.ui.components.NuvioCMessage112.makeText(context, error, Toast.LENGTH_SHORT).show()
    }
    if (badges.isQrModeActive) QrCodeOverlay(
        qrBitmap = badges.qrCodeBitmap, serverUrl = badges.serverUrl, instruction = stringResource(R.string.stream_badge_qr_instruction),
        onClose = { runCatching { qr.badge.requestFocus() }; viewModel.stopStreamBadgeQrMode() }, qrSize = 168.dp, modifier = Modifier.clip(settingsGroupShape())
    )
    if (poster.isActive) QrCodeOverlay(
        qrBitmap = poster.qrCodeBitmap, serverUrl = poster.serverUrl, instruction = stringResource(R.string.custom_poster_qr_instruction),
        onClose = { runCatching { qr.poster.requestFocus() }; viewModel.stopCustomPosterQrMode() }, qrSize = 168.dp, modifier = Modifier.clip(settingsGroupShape())
    )
}
