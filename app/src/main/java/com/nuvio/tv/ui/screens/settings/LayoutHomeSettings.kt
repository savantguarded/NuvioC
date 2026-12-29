@file:OptIn(ExperimentalTvMaterial3Api::class)

package com.nuvio.tv.ui.screens.settings

import com.nuvio.tv.ui.theme.NuvioTheme

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Border
import androidx.tv.material3.Card
import androidx.tv.material3.CardDefaults
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.nuvio.tv.R
import com.nuvio.tv.domain.model.DiscoverLocation
import com.nuvio.tv.domain.model.HomeImdbRatingsVisibility
import com.nuvio.tv.domain.model.HomeLayout
import com.nuvio.tv.ui.components.ClassicLayoutPreview
import com.nuvio.tv.ui.components.GridLayoutPreview
import com.nuvio.tv.ui.components.ModernLayoutPreview

@Composable
internal fun LayoutHomeLayoutSection(
    uiState: LayoutSettingsUiState,
    onEvent: (LayoutSettingsEvent) -> Unit
) {
    val firstHomeLayoutFocusRequester = remember { FocusRequester() }
    val (nuvioCFeatured, nuvioCSetFeatured) = com.nuvio.tv.ui.screens.home.rememberNuvioCFeaturedSetting() // [fork] home_featured
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .settingsOptionRow(firstHomeLayoutFocusRequester),
        horizontalArrangement = Arrangement.spacedBy(NuvioTheme.spacing.md)
    ) {
        listOf(HomeLayout.MODERN, HomeLayout.GRID, HomeLayout.CLASSIC).filter { !com.nuvio.tv.NuvioCFeatures.NO_GRID_LAYOUT || it != HomeLayout.GRID }.forEachIndexed { index, layout -> // [fork] no_grid_layout
            LayoutCard(
                layout = layout,
                isSelected = uiState.selectedLayout == layout && !(layout == HomeLayout.MODERN && nuvioCFeatured), // [fork] home_featured
                onClick = {
                    if (nuvioCFeatured) nuvioCSetFeatured(false) // [fork] home_featured: any other card turns Featured off
                    onEvent(LayoutSettingsEvent.SelectLayout(layout))
                },
                modifier = Modifier
                    .weight(1f)
                    .then(if (index == 0) Modifier.focusRequester(firstHomeLayoutFocusRequester) else Modifier)
            )
        }
        if (com.nuvio.tv.NuvioCFeatures.HOME_FEATURED) { // [fork] home_featured: fourth card
            com.nuvio.tv.ui.screens.home.NuvioCFeaturedLayoutCard(
                isSelected = uiState.selectedLayout == HomeLayout.MODERN && nuvioCFeatured,
                onClick = { nuvioCSetFeatured(true) },
                modifier = Modifier.weight(1f)
            )
        }
    }

    if (uiState.selectedLayout == HomeLayout.MODERN && !com.nuvio.tv.NuvioCFeatures.HERO_BACKDROP_ONCE_76) { // [fork] round 76: the per-layout block below already draws it
        SettingsToggleRow(
            title = stringResource(R.string.layout_fullscreen_hero_backdrop),
            subtitle = stringResource(R.string.layout_fullscreen_hero_backdrop_sub),
            checked = uiState.modernHeroFullScreenBackdropEnabled,
            onToggle = {
                onEvent(LayoutSettingsEvent.SetModernHeroFullScreenBackdropEnabled(!uiState.modernHeroFullScreenBackdropEnabled))
            }
        )
    }
    if (uiState.selectedLayout == HomeLayout.MODERN) BackgroundModeRow( // [fork] beta.11: out of the block above, which round 76 leaves out
        mode = uiState.homeBackgroundMode,
        onModeSelected = { onEvent(LayoutSettingsEvent.SetHomeBackgroundMode(it)) }
    )

    LayoutPerLayoutToggles(
        layout = uiState.selectedLayout,
        fullScreenBackdropEnabled = uiState.modernHeroFullScreenBackdropEnabled,
        onToggleFullScreenBackdrop = {
            onEvent(LayoutSettingsEvent.SetModernHeroFullScreenBackdropEnabled(!uiState.modernHeroFullScreenBackdropEnabled))
        },
        classicFocusGradientEnabled = uiState.classicFocusGradientEnabled,
        classicFocusGradientSubtitle = stringResource(R.string.layout_classic_focus_gradient_sub),
        onToggleClassicFocusGradient = {
            onEvent(LayoutSettingsEvent.SetClassicFocusGradientEnabled(!uiState.classicFocusGradientEnabled))
        }
    )

    if (uiState.selectedLayout != HomeLayout.MODERN || nuvioCFeatured) { // [fork] home_featured: hero catalogs pick the carousel
        SettingsToggleRow(
            title = stringResource(R.string.layout_show_hero),
            subtitle = stringResource(R.string.layout_show_hero_sub),
            checked = uiState.heroSectionEnabled,
            onToggle = { onEvent(LayoutSettingsEvent.SetHeroSectionEnabled(!uiState.heroSectionEnabled)) }
        )
        if (uiState.heroSectionEnabled && uiState.availableCatalogs.isNotEmpty()) {
            Text(
                text = stringResource(R.string.layout_hero_catalogs),
                style = MaterialTheme.typography.labelLarge,
                color = NuvioTheme.colors.TextSecondary
            )
            Text(
                text = stringResource(R.string.layout_hero_catalogs_sub),
                style = MaterialTheme.typography.bodySmall,
                color = NuvioTheme.colors.TextTertiary
            )
            val firstHeroCatalogFocusRequester = remember { FocusRequester() }
            LazyRow(
                modifier = Modifier.settingsOptionRow(firstHeroCatalogFocusRequester),
                contentPadding = PaddingValues(end = NuvioTheme.spacing.sm),
                horizontalArrangement = Arrangement.spacedBy(NuvioTheme.spacing.sm)
            ) {
                itemsIndexed(
                    items = uiState.availableCatalogs,
                    key = { _, catalog -> catalog.key }
                ) { catalogIndex, catalog ->
                    CatalogChip(
                        catalogInfo = catalog,
                        isSelected = catalog.key in uiState.heroCatalogKeys,
                        onClick = { onEvent(LayoutSettingsEvent.ToggleHeroCatalog(catalog.key)) },
                        modifier = if (catalogIndex == 0) {
                            Modifier.focusRequester(firstHeroCatalogFocusRequester)
                        } else {
                            Modifier
                        }
                    )
                }
            }
        }
    }
}

@Composable
internal fun LayoutSearchLayoutSection(
    uiState: LayoutSettingsUiState,
    onEvent: (LayoutSettingsEvent) -> Unit
) = LayoutScopedLayoutSection(
    followHome = uiState.searchLayoutFollowHome,
    onToggleFollowHome = {
        onEvent(LayoutSettingsEvent.SetSearchLayoutFollowHome(!uiState.searchLayoutFollowHome))
    },
    layout = uiState.searchLayout,
    onSelectLayout = { layout -> onEvent(LayoutSettingsEvent.SelectSearchLayout(layout)) },
    fullScreenBackdropEnabled = uiState.searchModernHeroFullScreenBackdropEnabled,
    onToggleFullScreenBackdrop = {
        onEvent(
            LayoutSettingsEvent.SetSearchModernHeroFullScreenBackdropEnabled(
                !uiState.searchModernHeroFullScreenBackdropEnabled
            )
        )
    },
    classicFocusGradientEnabled = uiState.searchClassicFocusGradientEnabled,
    classicFocusGradientSubtitle = stringResource(R.string.layout_search_classic_focus_gradient_sub),
    nuvioCTwoLayouts = com.nuvio.tv.NuvioCFeatures.SEARCH_TWO_LAYOUTS, // [fork] round 72: Modern or Default
    onToggleClassicFocusGradient = {
        onEvent(
            LayoutSettingsEvent.SetSearchClassicFocusGradientEnabled(
                !uiState.searchClassicFocusGradientEnabled
            )
        )
    }
)

@Composable
private fun LayoutScopedLayoutSection(
    followHome: Boolean,
    onToggleFollowHome: () -> Unit,
    layout: HomeLayout,
    onSelectLayout: (HomeLayout) -> Unit,
    fullScreenBackdropEnabled: Boolean,
    onToggleFullScreenBackdrop: () -> Unit,
    classicFocusGradientEnabled: Boolean,
    classicFocusGradientSubtitle: String,
    onToggleClassicFocusGradient: () -> Unit,
    nuvioCTwoLayouts: Boolean = false
) {
    SettingsToggleRow(
        title = stringResource(R.string.layout_follow_home),
        subtitle = stringResource(R.string.layout_follow_home_sub),
        checked = followHome,
        onToggle = onToggleFollowHome
    )

    if (!followHome) {
        LayoutOptionRow(
            selectedLayout = if (nuvioCTwoLayouts && layout != HomeLayout.MODERN) HomeLayout.CLASSIC else layout,
            onSelectLayout = onSelectLayout,
            nuvioCTwoLayouts = nuvioCTwoLayouts
        )
        if (!nuvioCTwoLayouts || layout == HomeLayout.MODERN) LayoutPerLayoutToggles( // [fork] round 72: no Classic gradient for Search
            layout = layout,
            fullScreenBackdropEnabled = fullScreenBackdropEnabled,
            onToggleFullScreenBackdrop = onToggleFullScreenBackdrop,
            classicFocusGradientEnabled = classicFocusGradientEnabled,
            classicFocusGradientSubtitle = classicFocusGradientSubtitle,
            onToggleClassicFocusGradient = onToggleClassicFocusGradient
        )
    }
}

@Composable
private fun LayoutPerLayoutToggles(
    layout: HomeLayout,
    fullScreenBackdropEnabled: Boolean,
    onToggleFullScreenBackdrop: () -> Unit,
    classicFocusGradientEnabled: Boolean,
    classicFocusGradientSubtitle: String,
    onToggleClassicFocusGradient: () -> Unit
) {
    if (layout == HomeLayout.MODERN) {
        SettingsToggleRow(
            title = stringResource(R.string.layout_fullscreen_hero_backdrop),
            subtitle = stringResource(R.string.layout_fullscreen_hero_backdrop_sub),
            checked = fullScreenBackdropEnabled,
            onToggle = onToggleFullScreenBackdrop
        )
    }

    if (layout == HomeLayout.CLASSIC) {
        SettingsToggleRow(
            title = stringResource(R.string.layout_classic_focus_gradient),
            subtitle = classicFocusGradientSubtitle,
            checked = classicFocusGradientEnabled,
            onToggle = onToggleClassicFocusGradient
        )
    }
}

@Composable
private fun LayoutOptionRow(
    selectedLayout: HomeLayout,
    onSelectLayout: (HomeLayout) -> Unit,
    nuvioCTwoLayouts: Boolean = false
) {
    val firstOptionFocusRequester = remember { FocusRequester() }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .settingsOptionRow(firstOptionFocusRequester),
        horizontalArrangement = Arrangement.spacedBy(NuvioTheme.spacing.md)
    ) {
        (if (nuvioCTwoLayouts) listOf(HomeLayout.MODERN, HomeLayout.CLASSIC) else listOf(HomeLayout.MODERN, HomeLayout.GRID, HomeLayout.CLASSIC)).forEachIndexed { index, layout ->
            LayoutCard(
                layout = layout,
                nuvioCLabel = if (nuvioCTwoLayouts && layout == HomeLayout.CLASSIC) "Default" else null, // [fork] round 72
                isSelected = selectedLayout == layout,
                onClick = { onSelectLayout(layout) },
                modifier = Modifier
                    .weight(1f)
                    .then(if (index == 0) Modifier.focusRequester(firstOptionFocusRequester) else Modifier)
            )
        }
    }
}

/** [fork] round 106 FOCUS_GLIDE_106: "Focus movement", Fixed or Gliding (this profile, synced). */
@Composable
internal fun FocusMovementRow106() {
    val context = androidx.compose.ui.platform.LocalContext.current
    val gliding by com.nuvio.tv.ui.components.NuvioCFocusMove106.gliding.collectAsState()
    androidx.compose.runtime.LaunchedEffect(Unit) { com.nuvio.tv.ui.components.NuvioCFocusMove106.reload(context) }
    var choosing by remember { mutableStateOf(false) }
    val fixed = stringResource(R.string.nuvio_c_focus_fixed)
    val glide = stringResource(R.string.nuvio_c_focus_gliding)
    SettingsActionRow(
        title = stringResource(R.string.nuvio_c_focus_move),
        subtitle = stringResource(if (com.nuvio.tv.NuvioCFeatures.SETTINGS_ORDER_108) R.string.nuvio_c_focus_move_sub_108 else R.string.nuvio_c_focus_move_sub),
        value = if (gliding) glide else fixed,
        onClick = { choosing = true }
    )
    if (choosing) SettingsSingleChoiceDialog(
        title = stringResource(R.string.nuvio_c_focus_move),
        options = listOf(
            SettingsPickerOption(value = false, title = fixed, description = stringResource(R.string.nuvio_c_focus_fixed_desc)),
            SettingsPickerOption(value = true, title = glide, description = stringResource(R.string.nuvio_c_focus_gliding_desc))
        ),
        selectedValue = gliding,
        onOptionSelected = { com.nuvio.tv.ui.components.NuvioCFocusMove106.set(context, it); choosing = false },
        onDismiss = { choosing = false }
    )
}

@Composable
internal fun LayoutHomeContentSection(
    uiState: LayoutSettingsUiState,
    onEvent: (LayoutSettingsEvent) -> Unit
) {
    if (!com.nuvio.tv.NuvioCFeatures.SETTINGS_ORDER_108 && com.nuvio.tv.NuvioCFeatures.FOCUS_GLIDE_106 && uiState.selectedLayout == HomeLayout.MODERN) FocusMovementRow106() // [fork] round 106
    if (uiState.selectedLayout == HomeLayout.MODERN) {
        SettingsToggleRow(
            title = stringResource(R.string.layout_poster_labels),
            subtitle = stringResource(R.string.layout_modern_poster_labels_sub),
            checked = uiState.modernPosterLabelsEnabled,
            onToggle = { onEvent(LayoutSettingsEvent.SetModernPosterLabelsEnabled(!uiState.modernPosterLabelsEnabled)) }
        )
    }
    if (uiState.selectedLayout != HomeLayout.MODERN) {
        SettingsToggleRow(
            title = stringResource(R.string.layout_poster_labels),
            subtitle = stringResource(R.string.layout_poster_labels_sub),
            checked = uiState.posterLabelsEnabled,
            onToggle = { onEvent(LayoutSettingsEvent.SetPosterLabelsEnabled(!uiState.posterLabelsEnabled)) }
        )
        SettingsToggleRow(
            title = stringResource(R.string.layout_addon_name),
            subtitle = stringResource(R.string.layout_addon_name_sub),
            checked = uiState.catalogAddonNameEnabled,
            onToggle = { onEvent(LayoutSettingsEvent.SetCatalogAddonNameEnabled(!uiState.catalogAddonNameEnabled)) }
        )
    }
    SettingsToggleRow(
        title = stringResource(R.string.layout_catalog_type),
        subtitle = stringResource(R.string.layout_catalog_type_sub),
        checked = uiState.catalogTypeSuffixEnabled,
        onToggle = { onEvent(LayoutSettingsEvent.SetCatalogTypeSuffixEnabled(!uiState.catalogTypeSuffixEnabled)) }
    )
    SettingsToggleRow(
        title = stringResource(R.string.layout_hide_unreleased),
        subtitle = stringResource(R.string.layout_hide_unreleased_sub),
        checked = uiState.hideUnreleasedContent,
        onToggle = { onEvent(LayoutSettingsEvent.SetHideUnreleasedContent(!uiState.hideUnreleasedContent)) }
    )
    if (com.nuvio.tv.NuvioCFeatures.LIBRARY_CALENDAR) CalendarComingUpRowSetting() // [fork] From Your Library row
    SettingsToggleRow(
        title = stringResource(R.string.layout_overall_ratings),
        subtitle = stringResource(
            if (uiState.homeImdbRatingsVisibility.showRatings) {
                R.string.layout_overall_ratings_sub_on
            } else {
                R.string.layout_overall_ratings_sub_off
            }
        ),
        checked = uiState.homeImdbRatingsVisibility.showRatings,
        onToggle = {
            val visibility = if (uiState.homeImdbRatingsVisibility.showRatings) {
                HomeImdbRatingsVisibility.HIDE_ALL
            } else {
                HomeImdbRatingsVisibility.SHOW_ALL
            }
            onEvent(LayoutSettingsEvent.SetHomeImdbRatingsVisibility(visibility))
        }
    )
    // Grid only shows descriptions in the hero carousel, Classic also in expanded cards.
    if (
        uiState.selectedLayout == HomeLayout.MODERN ||
        uiState.heroSectionEnabled ||
        (uiState.selectedLayout == HomeLayout.CLASSIC && uiState.focusedPosterBackdropExpandEnabled)
    ) {
        SettingsToggleRow(
            title = stringResource(R.string.layout_hero_description_auto_scroll),
            subtitle = stringResource(R.string.layout_hero_description_auto_scroll_sub),
            checked = uiState.heroDescriptionAutoScrollEnabled,
            onToggle = {
                onEvent(LayoutSettingsEvent.SetHeroDescriptionAutoScrollEnabled(!uiState.heroDescriptionAutoScrollEnabled))
            }
        )
    }
}

@Composable
internal fun ActivityMenuRow() {
    val context = androidx.compose.ui.platform.LocalContext.current
    if (com.nuvio.tv.NuvioCFeatures.ACTIVITY) { // [fork] round 84: Activity page in the sidebar (per profile, synced)
        val nuvioCActivityMenu by com.nuvio.tv.data.nuvioc.NuvioCActivityPrefs.menu.collectAsState()
        SettingsToggleRow(
            title = stringResource(R.string.nuvio_c_activity_menu),
            subtitle = stringResource(R.string.nuvio_c_activity_menu_sub),
            checked = nuvioCActivityMenu,
            onToggle = { com.nuvio.tv.data.nuvioc.NuvioCActivityPrefs.setMenu(context, !nuvioCActivityMenu) }
        )
    }
}

@Composable
internal fun LayoutSidebarSection(
    uiState: LayoutSettingsUiState,
    onEvent: (LayoutSettingsEvent) -> Unit
) {
    if (com.nuvio.tv.NuvioCFeatures.SIDEBAR_SETTINGS_124) { NuvioCSidebarSettings124(uiState, onEvent); return } // [fork] round 124
    // [fork] round 69 SIDEBAR_FADE: one "Sidebar style" choice (Classic / Modern / Fade) instead of the Modern switch
    val nuvioCContext = androidx.compose.ui.platform.LocalContext.current
    if (!com.nuvio.tv.NuvioCFeatures.SETTINGS_ORDER_108) ActivityMenuRow() // [fork] round 108: else with the other pages, below
    val nuvioCFade by com.nuvio.tv.ui.components.NuvioCSidebarStyle.fade.collectAsState()
    val nuvioCPrism by com.nuvio.tv.ui.components.NuvioCSidebarStyle.prism.collectAsState() // [fork] round 101
    androidx.compose.runtime.LaunchedEffect(Unit) { com.nuvio.tv.ui.components.NuvioCSidebarStyle.reload(nuvioCContext) }
    if (com.nuvio.tv.NuvioCFeatures.SIDEBAR_FADE) {
        var showStyles by remember { mutableStateOf(false) }
        val current = com.nuvio.tv.ui.components.NuvioCSidebarStyle.choice(uiState.modernSidebarEnabled, nuvioCFade, nuvioCPrism)
        val labels = mapOf(
            com.nuvio.tv.ui.components.NuvioCSidebarStyleChoice.CLASSIC to stringResource(R.string.nuvio_c_sidebar_classic),
            com.nuvio.tv.ui.components.NuvioCSidebarStyleChoice.MODERN to stringResource(R.string.nuvio_c_sidebar_modern),
            com.nuvio.tv.ui.components.NuvioCSidebarStyleChoice.FADE to stringResource(R.string.nuvio_c_sidebar_fade),
            com.nuvio.tv.ui.components.NuvioCSidebarStyleChoice.PRISM to stringResource(if (com.nuvio.tv.NuvioCFeatures.SIDEBAR_MODERN_IS_PRISM_105) R.string.nuvio_c_sidebar_modern else R.string.nuvio_c_sidebar_prism) // [fork] round 105
        )
        SettingsActionRow(
            title = stringResource(R.string.nuvio_c_sidebar_style),
            subtitle = stringResource(R.string.nuvio_c_sidebar_style_sub),
            value = labels.getValue(current),
            onClick = { showStyles = true }
        )
        if (showStyles) {
            SettingsSingleChoiceDialog(
                title = stringResource(R.string.nuvio_c_sidebar_style),
                options = com.nuvio.tv.ui.components.NuvioCSidebarStyle.offered().map { SettingsPickerOption(value = it.name, title = labels.getValue(it), description = if (!com.nuvio.tv.NuvioCFeatures.SIDEBAR_MODERN_IS_PRISM_105) null else stringResource(when (it) { // [fork] round 105
                    com.nuvio.tv.ui.components.NuvioCSidebarStyleChoice.CLASSIC -> R.string.nuvio_c_sidebar_classic_desc
                    com.nuvio.tv.ui.components.NuvioCSidebarStyleChoice.FADE -> R.string.nuvio_c_sidebar_fade_desc
                    else -> R.string.nuvio_c_sidebar_modern_desc
                })) },
                selectedValue = current.name,
                onOptionSelected = { name ->
                    val (modern, fade, prism) = com.nuvio.tv.ui.components.NuvioCSidebarStyle.store(com.nuvio.tv.ui.components.NuvioCSidebarStyleChoice.valueOf(name))
                    com.nuvio.tv.ui.components.NuvioCSidebarStyle.setStyle(nuvioCContext, fade, prism) // [fork] round 101: + Prism
                    if (modern != uiState.modernSidebarEnabled) onEvent(LayoutSettingsEvent.SetModernSidebarEnabled(modern))
                    showStyles = false
                },
                onDismiss = { showStyles = false }
            )
        }
    } else
    SettingsToggleRow(
        title = stringResource(R.string.layout_modern_sidebar),
        subtitle = stringResource(R.string.layout_modern_sidebar_sub),
        checked = uiState.modernSidebarEnabled,
        onToggle = { onEvent(LayoutSettingsEvent.SetModernSidebarEnabled(!uiState.modernSidebarEnabled)) }
    )
    if (uiState.modernSidebarEnabled && !(com.nuvio.tv.NuvioCFeatures.SIDEBAR_FADE && nuvioCFade)) { // round 69: Fade has no options of its own
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
            SidebarGlassRow(
                glass = uiState.modernSidebarGlass,
                onGlassSelected = { onEvent(LayoutSettingsEvent.SetModernSidebarGlass(it)) }
            )
        }
        SettingsToggleRow(
            title = stringResource(R.string.layout_hide_floating_pill),
            subtitle = stringResource(R.string.layout_hide_floating_pill_sub),
            checked = uiState.sidebarCollapsedByDefault,
            onToggle = { onEvent(LayoutSettingsEvent.SetSidebarCollapsed(!uiState.sidebarCollapsedByDefault)) }
        )
    } else {
        SettingsToggleRow(
            title = stringResource(R.string.layout_collapse_sidebar),
            subtitle = stringResource(R.string.layout_collapse_sidebar_sub),
            checked = uiState.sidebarCollapsedByDefault,
            onToggle = { onEvent(LayoutSettingsEvent.SetSidebarCollapsed(!uiState.sidebarCollapsedByDefault)) }
        )
    }
    if (com.nuvio.tv.NuvioCFeatures.SETTINGS_ORDER_108) SidebarPagesRows108() // [fork] round 108
    if (!com.nuvio.tv.NuvioCFeatures.EXPLORE_REPLACES_DISCOVER) DiscoverLocationRow( // [fork] round 86: Explore replaces Discover
        selectedLocation = uiState.discoverLocation,
        rememberedLocation = uiState.lastNonOffDiscoverLocation,
        onLocationSelected = { location -> onEvent(LayoutSettingsEvent.SetDiscoverLocation(location)) }
    )
    if (!com.nuvio.tv.NuvioCFeatures.LIBRARY_CALENDAR) SettingsToggleRow( // [fork] round 78: our Calendar has its own "Show Calendar in the menu"
        title = stringResource(R.string.layout_hide_calendar),
        subtitle = stringResource(R.string.layout_hide_calendar_sub),
        checked = uiState.hideCalendar,
        onToggle = { onEvent(LayoutSettingsEvent.SetHideCalendar(!uiState.hideCalendar)) }
    )
}

@Composable
private fun LayoutCard(
    layout: HomeLayout,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    nuvioCLabel: String? = null // [fork] round 72: Search's "Default"
) {
    var isFocused by remember { mutableStateOf(false) }
    val animatePreview = isSelected || isFocused

    Card(
        onClick = onClick,
        modifier = modifier
            .onFocusChanged { state ->
                val nowFocused = state.isFocused
                if (isFocused != nowFocused) {
                    isFocused = nowFocused
                }
            }
            .semantics {
                role = Role.RadioButton
                this.selected = isSelected
            },
        colors = CardDefaults.colors(
            containerColor = NuvioTheme.colors.Background,
            focusedContainerColor = NuvioTheme.colors.Background
        ),
        border = CardDefaults.border(
            border = if (isSelected) Border(
                border = NuvioTheme.focusRing.border(NuvioTheme.spacing.hairline),
                shape = RoundedCornerShape(SettingsSecondaryCardRadius)
            ) else Border.None,
            focusedBorder = Border(
                border = NuvioTheme.focusRing.border(NuvioTheme.spacing.xxs),
                shape = RoundedCornerShape(SettingsSecondaryCardRadius)
            )
        ),
        shape = CardDefaults.shape(RoundedCornerShape(SettingsSecondaryCardRadius)),
        scale = CardDefaults.scale(focusedScale = 1f, pressedScale = 1f)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(112.dp)
            ) {
                when (layout) {
                    HomeLayout.CLASSIC -> ClassicLayoutPreview(
                        modifier = Modifier.fillMaxWidth(),
                        animated = animatePreview
                    )
                    HomeLayout.GRID -> GridLayoutPreview(
                        modifier = Modifier.fillMaxWidth(),
                        animated = animatePreview
                    )
                    HomeLayout.MODERN -> ModernLayoutPreview(
                        modifier = Modifier.fillMaxWidth(),
                        animated = animatePreview
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                if (isSelected) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = null,
                        tint = NuvioTheme.colors.FocusRing,
                        modifier = Modifier
                            .size(NuvioTheme.spacing.lg)
                            .padding(end = 6.dp)
                    )
                }
                Text(
                    text = nuvioCLabel ?: when (layout) {
                        HomeLayout.CLASSIC -> stringResource(R.string.layout_classic)
                        HomeLayout.GRID -> stringResource(R.string.layout_grid)
                        HomeLayout.MODERN -> stringResource(R.string.layout_modern)
                    },
                    style = MaterialTheme.typography.labelLarge,
                    color = if (isSelected || isFocused) NuvioTheme.colors.TextPrimary else NuvioTheme.colors.TextSecondary
                )
            }
        }
    }
}

@Composable
private fun CatalogChip(
    catalogInfo: CatalogInfo,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    SettingsChoiceChip(
        modifier = modifier,
        label = catalogInfo.name,
        selected = isSelected,
        onClick = onClick,
        multiSelect = true
    )
}

@Composable
private fun DiscoverLocationRow(
    selectedLocation: DiscoverLocation,
    rememberedLocation: DiscoverLocation,
    onLocationSelected: (DiscoverLocation) -> Unit
) {
    val sectionEnabled = selectedLocation != DiscoverLocation.OFF
    var dialogOpen by remember { mutableStateOf(false) }

    SettingsToggleRow(
        title = stringResource(R.string.layout_show_discover),
        subtitle = stringResource(R.string.layout_show_discover_sub),
        checked = sectionEnabled,
        onToggle = {
            onLocationSelected(
                when (selectedLocation) {
                    DiscoverLocation.OFF -> rememberedLocation
                    DiscoverLocation.IN_SEARCH,
                    DiscoverLocation.IN_SIDEBAR -> DiscoverLocation.OFF
                }
            )
        }
    )
    if (sectionEnabled) {
        val currentLabel = when (selectedLocation) {
            DiscoverLocation.IN_SIDEBAR -> stringResource(R.string.layout_discover_location_in_sidebar)
            DiscoverLocation.IN_SEARCH -> stringResource(R.string.layout_discover_location_in_search)
            DiscoverLocation.OFF -> ""
        }
        SettingsActionRow(
            title = stringResource(R.string.layout_discover_location_action),
            subtitle = null,
            value = currentLabel,
            onClick = { dialogOpen = true }
        )
    }

    if (dialogOpen) {
        DiscoverLocationDialog(
            selectedLocation = selectedLocation,
            onLocationSelected = { location ->
                onLocationSelected(location)
                dialogOpen = false
            },
            onDismiss = { dialogOpen = false }
        )
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun DiscoverLocationDialog(
    selectedLocation: DiscoverLocation,
    onLocationSelected: (DiscoverLocation) -> Unit,
    onDismiss: () -> Unit
) {
    val options = listOf(
        SettingsPickerOption(
            DiscoverLocation.IN_SEARCH,
            stringResource(R.string.layout_discover_location_in_search),
            stringResource(R.string.layout_discover_location_in_search_desc)
        ),
        SettingsPickerOption(
            DiscoverLocation.IN_SIDEBAR,
            stringResource(R.string.layout_discover_location_in_sidebar),
            stringResource(R.string.layout_discover_location_in_sidebar_desc)
        )
    )

    val effectiveSelected = if (selectedLocation == DiscoverLocation.OFF) {
        DiscoverLocation.IN_SEARCH
    } else {
        selectedLocation
    }

    SettingsSingleChoiceDialog(
        title = stringResource(R.string.layout_discover_location_dialog_title),
        options = options,
        selectedValue = effectiveSelected,
        onOptionSelected = onLocationSelected,
        onDismiss = onDismiss,
        width = 460.dp,
        maxHeight = 320.dp
    )
}
