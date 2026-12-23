// [fork] Nuvio C round 101 SIDEBAR_PRISM: the Prism sidebar scaffold (glass morph between the page pill and the menu,
// focus and Back handling, in-sidebar profile picker motion, optional GPU blur from :sidebar-renderer). Ported whole from
// the proposed official Modern sidebar rework (NuvioMedia/NuvioTV issue #5304); MainActivity hooks it in place of
// ModernSidebarScaffold when the Prism style is chosen. Shares MainActivity's navigateToDrawerRoute, isBlockedContentKey
// and SidebarFocusRecoveryEffect.
package com.nuvio.tv

import com.nuvio.tv.ui.util.isRtlLayout
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.graphics.drawable.ColorDrawable
import android.os.Bundle
import android.util.Log
import android.view.KeyEvent
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.updateTransition
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.LocalBringIntoViewSpec
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.runtime.Composable
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.foundation.focusGroup
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import com.nuvio.tv.ui.screens.ambient.AmbientIdleController
import com.nuvio.tv.ui.screens.ambient.AmbientModeHost
import com.nuvio.tv.ui.screens.ambient.LocalAmbientIdleController
import com.nuvio.tv.ui.components.LaunchAnimation
import com.nuvio.tv.ui.components.LaunchAnimationState
import com.nuvio.tv.ui.components.LocalStartupLoadingState
import com.nuvio.tv.ui.components.LocalStartupSplashEnabled
import com.nuvio.tv.ui.components.StartupLoadingState
import com.nuvio.tv.ui.components.StartupDestination
import com.nuvio.tv.ui.components.shouldShowStartupSplash
import com.nuvio.tv.ui.components.startupDestinationForRoute
import com.nuvio.tv.core.runtime.PluginRuntimeHooks
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.core.content.res.use
import androidx.core.splashscreen.R as SplashR
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.lifecycleScope
import androidx.metrics.performance.JankStats
import androidx.metrics.performance.PerformanceMetricsState
import androidx.navigation.NavHostController
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.tv.material3.Card
import androidx.tv.material3.CardDefaults
import androidx.tv.material3.DrawerValue
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Icon
import androidx.tv.material3.ModalNavigationDrawer
import androidx.tv.material3.Surface
import androidx.tv.material3.SurfaceDefaults
import androidx.tv.material3.Text
import androidx.tv.material3.contentColorFor
import androidx.tv.material3.rememberDrawerState
import com.nuvio.tv.R
import com.nuvio.tv.core.auth.AuthManager
import com.nuvio.tv.core.auth.DeviceSessionRegistration
import com.nuvio.tv.core.deeplink.DeepLinkHandler
import com.nuvio.tv.core.deeplink.DeepLinkInstallResult
import com.nuvio.tv.data.repository.TrackingAddonConsentController
import com.nuvio.tv.ui.components.TrackingAddonConsentDialog
import com.nuvio.tv.core.deeplink.DeepLinkParser
import com.nuvio.tv.core.player.PlayerWindowBackdrop
import com.nuvio.tv.core.party.PartyRepository
import com.nuvio.tv.core.profile.ProfileManager
import com.nuvio.tv.core.sync.ProfileSyncService
import com.nuvio.tv.core.sync.StartupSyncService
import com.nuvio.tv.core.tracking.TrackingProgressRefreshCoordinator
import com.nuvio.tv.core.tracking.TrackingRefreshIntent
import com.nuvio.tv.data.local.AppOnboardingDataStore
import com.nuvio.tv.data.local.AuthSessionNoticeDataStore
import com.nuvio.tv.data.local.ExperienceModeDataStore
import com.nuvio.tv.data.local.LayoutPreferenceDataStore
import com.nuvio.tv.data.local.StartupAuthNotice
import com.nuvio.tv.data.local.ThemeDataStore
import com.nuvio.tv.data.repository.MemberAccessRepository
import com.nuvio.tv.data.remote.supabase.AvatarRepository
import com.nuvio.tv.data.simkl.SimklRewatchConsentRepository
import com.nuvio.tv.domain.model.AppFont
import com.nuvio.tv.domain.model.AppTheme
import com.nuvio.tv.domain.model.CustomThemeColors
import com.nuvio.tv.domain.model.AuthState
import com.nuvio.tv.domain.model.CardDepthStyle
import com.nuvio.tv.domain.model.CosmeticEntitlement
import com.nuvio.tv.domain.model.DiscoverLocation
import com.nuvio.tv.domain.model.ExperienceMode
import com.nuvio.tv.domain.model.MemberAccess
import com.nuvio.tv.domain.model.ProfileBackgroundSelection
import com.nuvio.tv.domain.model.resolveProfileBackgroundSelection
import com.nuvio.tv.domain.model.SettingsUiStyle
import com.nuvio.tv.domain.model.resolveAppTheme
import com.nuvio.tv.domain.model.resolveCustomThemeColors
import com.nuvio.tv.domain.deeplink.AppDeepLink
import com.nuvio.tv.domain.repository.AddonRepository
import com.nuvio.tv.ui.components.NuvioScrollDefaults
import com.nuvio.tv.ui.components.BrandWordmark
import com.nuvio.tv.ui.components.LocalCardDepthStyle
import com.nuvio.tv.ui.components.LocalLandscapePosterMode
import com.nuvio.tv.ui.components.LocalAlwaysBackdropWithLogo
import com.nuvio.tv.ui.components.ProfileAvatarCircle
import com.nuvio.tv.ui.components.RewatchPromptOverlay
import com.nuvio.tv.ui.navigation.LocalNavViewModelStoreOwner
import com.nuvio.tv.ui.navigation.NuvioNavHost
import com.nuvio.tv.ui.navigation.Screen
import com.nuvio.tv.ui.navigation.rememberNavSessionViewModelStoreOwner
import com.nuvio.tv.ui.screens.party.PartyEffects
import com.nuvio.tv.ui.membership.LocalMemberAccess
import com.nuvio.tv.ui.screens.account.AuthQrSignInScreen
import com.nuvio.tv.ui.screens.addon.EssentialAddonSetupScreen
import com.nuvio.tv.ui.screens.profile.ProfileSelectionScreen
import com.nuvio.tv.domain.model.UserProfile
import com.nuvio.tv.data.local.ProfileLockStateDataStore
import com.nuvio.tv.ui.theme.NuvioComponents
import com.nuvio.tv.ui.theme.NuvioLayout
import com.nuvio.tv.ui.theme.NuvioMotion
import com.nuvio.tv.ui.theme.NuvioStrokes
import com.nuvio.tv.ui.theme.NuvioTheme
import com.nuvio.tv.ui.theme.accentBrush
import com.nuvio.tv.ui.theme.brandWordmarkResource
import com.nuvio.tv.ui.util.LocalFastHorizontalNavigationEnabled
import com.nuvio.tv.ui.util.LocalRecompositionHighlighterEnabled
import com.nuvio.tv.ui.util.rememberDrawerItemFocusRequesters
import com.nuvio.tv.ui.util.rememberRawSvgPainter
import com.nuvio.tv.updater.UpdateViewModel
import com.nuvio.tv.updater.ui.UpdateBannerHost
import dagger.hilt.android.AndroidEntryPoint
import java.util.Locale
import javax.inject.Inject
import kotlinx.coroutines.delay
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import com.nuvio.tv.sidebar.render.DEFAULT_SIDEBAR_BLUR_RADIUS
import com.nuvio.tv.sidebar.render.rememberSidebarGpuMaterial
import com.nuvio.tv.sidebar.render.sidebarGpuSource
import com.nuvio.tv.sidebar.render.supportsModernSidebarBlur
import android.os.SystemClock

private const val PRISM_FOCUS_ATTEMPTS = 15

internal class NuvioCPrismBackGesture {
    private var downTime: Long? = null

    fun consume(event: KeyEvent, action: (() -> Unit)?): Boolean {
        if (event.keyCode != KeyEvent.KEYCODE_BACK) return false
        if (event.action == KeyEvent.ACTION_DOWN && event.repeatCount == 0) {
            downTime = if (action != null) event.downTime else null
        }
        if (downTime != event.downTime) return false
        if (event.action == KeyEvent.ACTION_UP) {
            downTime = null
            if (!event.isCanceled) action?.invoke()
        }
        return true
    }
}

internal class PrismCloseKeyGuard {
    private var keyCode = -1
    private var downTime = -1L
    fun arm(event: KeyEvent) { keyCode = event.keyCode; downTime = event.downTime }
    fun consume(event: KeyEvent): Boolean {
        if (event.keyCode != keyCode) return false
        if (event.downTime != downTime) {
            keyCode = -1
            return false
        }
        if (event.action == KeyEvent.ACTION_UP) keyCode = -1
        return true
    }
}

internal suspend fun prismRequestFocus(request: () -> Boolean): Boolean {
    repeat(PRISM_FOCUS_ATTEMPTS) {
        withFrameNanos { }
        if (request()) return true
    }
    return false
}

private fun FocusRequester.prismTryFocus(): Boolean = runCatching { requestFocus() }.getOrDefault(false)

private enum class PrismMenuState {
    Expanded, Pill, Circle, Hidden, HiddenAfterExpanded;

    val isCompact: Boolean get() = this == Pill || this == Circle
}

// Convert damping to a ratio for a unit-mass spring. Quadrupling stiffness
// doubles the response speed while preserving the damping ratio.
private fun prismMorphSpring(damping: Float, stiffness: Float, visibilityThreshold: Float) =
    spring<Float>(
        dampingRatio = damping / (2f * kotlin.math.sqrt(stiffness)),
        stiffness = stiffness * 4f,
        visibilityThreshold = visibilityThreshold
    )

internal fun prismSurfaceWidth(expand: Float, pillOpacity: Float, pillWidth: Float): Float {
    val p = expand.coerceIn(0f, 1f)
    val startWidth = if (pillOpacity > 0f) pillWidth else 250f
    return startWidth + (358f - startWidth) * p
}


@Composable
internal fun NuvioCPrismScaffold(
    longPressBackHeld: MutableState<Boolean>,
    navController: NavHostController,
    startDestination: String,
    currentRoute: String?,
    rootRoutes: Set<String>,
    drawerItems: List<DrawerItem>,
    selectedDrawerRoute: String?,
    selectedDrawerItem: DrawerItem,
    sidebarCollapsed: Boolean,
    modernSidebarBlurEnabled: Boolean,
    hideBuiltInHeaders: Boolean,
    activeProfileName: String,
    activeProfileColorHex: String,
    activeProfileAvatarImageUrl: String?,
    showProfileSelector: Boolean,
    profileChoices: List<PrismProfileChoice>,
    activeProfileId: Int,
    profileSwitchId: Int?,
    profileSwitchBusy: Boolean,
    profilePinVisible: Boolean,
    registerProfileBack: ((() -> Unit)?) -> Unit,
    onProfileChoose: (Int) -> Unit,
    onCancelProfileCheck: () -> Unit,
    onAddProfile: () -> Unit,
    diagnostics: NuvioCPrismDiagnostics,
    onNavigate: (String) -> Unit,
    onExitApp: () -> Unit
) {
    val showSidebar = currentRoute in rootRoutes
    val configuration = LocalConfiguration.current
    val glassUnit = kotlin.math.sqrt((configuration.screenWidthDp / 1920f) * (configuration.screenHeightDp / 1080f))
        .coerceAtLeast(0.1f)

    val focusManager = LocalFocusManager.current
    val isRtl = isRtlLayout()
    val contentFocusRequester = remember { FocusRequester() }
    val pageFocusRequester = remember { FocusRequester() }
    val closeKeyGuard = remember { PrismCloseKeyGuard() }
    val drawerItemFocusRequesters = rememberDrawerItemFocusRequesters(drawerItems)
    val profilePillLabel = stringResource(R.string.nuvio_c_sidebar_switch_profile)
    val profilePillItem = remember(profilePillLabel) { DrawerItem("profilePicker", profilePillLabel, icon = Icons.Default.Person) }
    val keyboardController = androidx.compose.ui.platform.LocalSoftwareKeyboardController.current

    var isSidebarExpanded by remember { mutableStateOf(false) }
    var showProfilePicker by remember { mutableStateOf(false) }
    var profileGridAnimationActive by remember { mutableStateOf(false) }
    var openingProfiles by remember { mutableStateOf(false) }
    var returningFromProfiles by remember { mutableStateOf(false) }
    var closingProfilesToContent by remember { mutableStateOf(false) }
    var pickerHasFocus by remember { mutableStateOf(false) }
    val pickerFocusRequester = remember { FocusRequester() }
    val profileHeaderFocusRequester = remember { FocusRequester() }
    var sidebarCollapsePending by remember { mutableStateOf(false) }
    var pendingContentFocusTransfer by remember { mutableStateOf(false) }
    var pendingSidebarFocusRequest by remember { mutableStateOf(false) }
    var sidebarHasFocus by remember { mutableStateOf(false) }
    var focusedDrawerIndex by remember { mutableStateOf(-1) }
    var showFloatingPillAsCircle by remember { mutableStateOf(false) }
    var sidebarActivityTick by remember { mutableIntStateOf(0) }
    val profileOverlayOwnsFocus = showProfilePicker || openingProfiles || returningFromProfiles || closingProfilesToContent
    val profileBackOwned = profileOverlayOwnsFocus || profileGridAnimationActive
    val keepSidebarFocusDuringCollapse = isSidebarExpanded || sidebarCollapsePending || pendingContentFocusTransfer || openingProfiles
    fun openSidebar() {
        if (pendingContentFocusTransfer || sidebarCollapsePending || isSidebarExpanded) return
        isSidebarExpanded = true
        pendingSidebarFocusRequest = true
    }
    fun returnToMenu() {
        if (!showProfilePicker || profileSwitchBusy || profilePinVisible || returningFromProfiles || closingProfilesToContent) return
        onCancelProfileCheck()
        openingProfiles = false
        returningFromProfiles = true
        diagnostics.mark("profile_return_start")
        showProfilePicker = false
        // Keep the old focus target until the header accepts the handoff.
        isSidebarExpanded = true
        pendingSidebarFocusRequest = true
    }
    val latestProfileBack = rememberUpdatedState<() -> Unit>({ returnToMenu() })
    DisposableEffect(profileBackOwned, profilePinVisible) {
        registerProfileBack(if (profileBackOwned && !profilePinVisible) ({ latestProfileBack.value.invoke() }) else null)
        onDispose { registerProfileBack(null) }
    }
    val hasSidebarProfileItem = showProfileSelector && activeProfileName.isNotEmpty()
    val sidebarTopBoundaryIndex = if (hasSidebarProfileItem) drawerItems.size else 0

    LaunchedEffect(showSidebar) {
        if (!showSidebar) {
            showProfilePicker = false
            profileGridAnimationActive = false
            openingProfiles = false
            returningFromProfiles = false
            closingProfilesToContent = false
            isSidebarExpanded = false
            sidebarCollapsePending = false
            pendingContentFocusTransfer = false
            pendingSidebarFocusRequest = false
            showFloatingPillAsCircle = false
        }
    }

    // Collapse sidebar when navigating between root routes (e.g. Settings -> Home via Back)
    LaunchedEffect(currentRoute) {
        if (showSidebar) {
            repeat(2) { withFrameNanos { } }
            diagnostics.mark("navigation_frames=$currentRoute")
        }
    }
    LaunchedEffect(currentRoute) {
        if (isSidebarExpanded && showSidebar) {
            sidebarCollapsePending = true
        }
    }

    // Expand pill label briefly after navigating to a different root route
    LaunchedEffect(selectedDrawerRoute) {
        if (showSidebar && !isSidebarExpanded) {
            showFloatingPillAsCircle = false
            sidebarActivityTick++
        }
    }

    BackHandler(enabled = !profilePinVisible && !profileBackOwned && currentRoute in rootRoutes && !isSidebarExpanded && !sidebarCollapsePending && !pendingContentFocusTransfer) {
        openSidebar()
    }

    BackHandler(enabled = !profilePinVisible && currentRoute in rootRoutes && isSidebarExpanded && !sidebarCollapsePending && !profileBackOwned) {
        if (!longPressBackHeld.value && !profileSwitchBusy) onExitApp()
    }


    LaunchedEffect(sidebarCollapsePending, isSidebarExpanded, showSidebar) {
        if (!showSidebar || !sidebarCollapsePending) {
            return@LaunchedEffect
        }
        if (!isSidebarExpanded) {
            sidebarCollapsePending = false
            return@LaunchedEffect
        }
        // The reference starts its closing spring immediately.
        showProfilePicker = false
        isSidebarExpanded = false
        sidebarCollapsePending = false
    }

    // Reference expanded-menu inactivity timeout. Compact visibility follows content navigation.
    LaunchedEffect(isSidebarExpanded, showSidebar, focusedDrawerIndex, sidebarActivityTick, profileOverlayOwnsFocus, profilePinVisible) {
        if (!showSidebar || !isSidebarExpanded || profileOverlayOwnsFocus || profilePinVisible) return@LaunchedEffect
        delay(60_000L)
        pendingContentFocusTransfer = true
        sidebarCollapsePending = true
    }

    val profilePickerMotion = remember { androidx.compose.animation.core.Animatable(0f) }
    LaunchedEffect(showProfilePicker, showSidebar) {
        if (!showSidebar) {
            profilePickerMotion.snapTo(0f)
            return@LaunchedEffect
        }
        val motion = NuvioMotion.tokens
        profilePickerMotion.animateTo(
            targetValue = if (showProfilePicker) 1f else 0f,
            animationSpec = tween(
                durationMillis = if (showProfilePicker) motion.durations.medium else motion.durations.fast,
                easing = if (showProfilePicker) motion.easings.emphasized else motion.easings.standard
            )
        )
        if (!showProfilePicker && profileGridAnimationActive) {
            profileGridAnimationActive = false
            diagnostics.mark("profile_grid_hidden")
        }
    }
    LaunchedEffect(showSidebar, showProfilePicker, profilePinVisible, pickerHasFocus) {
        if (!showSidebar || !showProfilePicker || profilePinVisible) return@LaunchedEffect
        if (pickerHasFocus || prismRequestFocus { pickerFocusRequester.prismTryFocus() }) {
            openingProfiles = false
        } else {
            returnToMenu()
        }
    }
    val margin106 = com.nuvio.tv.NuvioCFeatures.PILL_MARGIN_106 && com.nuvio.tv.NuvioCFeatures.PRISM_GLASS_DRAW_105 // [fork] round 106: the icon in the side margin
    val canShowCompactPill = !sidebarCollapsed && (margin106 || selectedDrawerRoute != Screen.Search.route) // round 106: the margin is free on Search too
    var lastVisibleMenuState by remember { mutableStateOf(PrismMenuState.Pill) }
    val target = when {
        showProfilePicker && showSidebar -> PrismMenuState.Pill
        isSidebarExpanded && showSidebar -> PrismMenuState.Expanded
        showSidebar && canShowCompactPill -> if (margin106 || showFloatingPillAsCircle) PrismMenuState.Circle else PrismMenuState.Pill
        lastVisibleMenuState == PrismMenuState.Expanded -> PrismMenuState.HiddenAfterExpanded
        else -> PrismMenuState.Hidden
    }
    LaunchedEffect(target) {
        if (target == PrismMenuState.Expanded || target.isCompact) {
            lastVisibleMenuState = target
        }
    }
    // Compose preserves the spring velocity when the target reverses.
    val density = LocalDensity.current
    val pickerAnimating = profileGridAnimationActive || showProfilePicker
    // Keep the switch-profile pill title until the grid hide animation completes.
    val compactItem = if (profileGridAnimationActive) profilePillItem else selectedDrawerItem
    val maxCompactWidth = (configuration.screenWidthDp / glassUnit - 118f).coerceAtLeast(89f)
    val compactWidth = prismCompactWidth(compactItem.label, glassUnit, compactItem.route == profilePillItem.route).coerceAtMost(maxCompactWidth)
    val transition = updateTransition(targetState = target, label = "sidebarMorph")
    val sidebarExpandProgress by transition.animateFloat(
        transitionSpec = { prismMorphSpring(25f, 185f, .005f) },
        label = "expand"
    ) { if (it == PrismMenuState.Expanded) 1f else 0f }
    val pillOpacity by transition.animateFloat(
        transitionSpec = { prismMorphSpring(25f, 185f, .005f) },
        label = "pillOpacity"
    ) { if (it.isCompact) 1f else 0f }
    val backgroundOpacity by transition.animateFloat(
        transitionSpec = { prismMorphSpring(25f, 185f, .005f) },
        label = "background"
    ) { if (it.isCompact || it == PrismMenuState.Expanded) 1f else 0f }
    val pillScaleProgress by transition.animateFloat(
        transitionSpec = { prismMorphSpring(25f, 185f, .005f) },
        label = "pillScale"
    ) { if (it == PrismMenuState.Hidden) 0f else 1f }
    val circleProgress by transition.animateFloat(
        transitionSpec = { prismMorphSpring(25f, 185f, .005f) },
        label = "compactCircle"
    ) { if (it == PrismMenuState.Circle || (margin106 && canShowCompactPill && it != PrismMenuState.Pill)) 1f else 0f } // round 106: open and closed share the margin geometry, so the glass grows in one straight move
    // The compact title has an additional independent ease-out envelope.
    // This is separate from the spring opacity of the entire compact content.
    val compactFade by animateFloatAsState(
        targetValue = if (target == PrismMenuState.Pill) 1f else 0f,
        animationSpec = tween(if (target == PrismMenuState.Pill) 140 else 90,
            easing = LinearOutSlowInEasing),
        label = "compactContentFade"
    )
    val sidebarBlocksContentKeys by remember { derivedStateOf { sidebarExpandProgress > 0.2f } }
    val surfaceAnimationVisible by remember {
        derivedStateOf { backgroundOpacity > 0.001f || sidebarExpandProgress > 0.001f || pillOpacity > 0.001f }
    }
    // Share the material across the visible states and their transitions.
    val surfaceVisible = showSidebar && (
        target.isCompact || target == PrismMenuState.Expanded ||
            surfaceAnimationVisible || pendingContentFocusTransfer
        )
    // [fork] round 102 PRISM_BLUR_OPEN_ONLY_102: blur only while the menu or picker is open or moving.
    val menuOpenOrMoving by remember { derivedStateOf { sidebarExpandProgress > 0.001f } }
    val blurWanted = !com.nuvio.tv.NuvioCFeatures.PRISM_BLUR_OPEN_ONLY_102 ||
        target == PrismMenuState.Expanded || menuOpenOrMoving || pickerAnimating || profileOverlayOwnsFocus
    val gpuMaterialActive = modernSidebarBlurEnabled && supportsModernSidebarBlur && showSidebar && !profilePinVisible &&
        (surfaceVisible || pickerAnimating) && blurWanted
    val translucentFallback = !(modernSidebarBlurEnabled && supportsModernSidebarBlur) || !gpuMaterialActive // [fork] owner: see-through grey whenever GPU blur is off (round 102: and behind the closed pill)
    val gpuMaterial = rememberSidebarGpuMaterial(
        active = gpuMaterialActive,
        radiusPx = with(density) { (DEFAULT_SIDEBAR_BLUR_RADIUS * glassUnit).dp.toPx() },
        lite = com.nuvio.tv.NuvioCFeatures.PRISM_BLUR_LITE_102
    )

    // Keep the content draw modifier instance stable through menu animation frames.
    val contentBackdropModifier = Modifier.sidebarGpuSource(gpuMaterial, gpuMaterialActive)
    val diagnosticView = LocalView.current
    val diagnosticPhase = when {
        !showSidebar -> "hidden"
        showProfilePicker -> "profiles"
        isSidebarExpanded -> "expanded"
        transition.isRunning -> "transition"
        target == PrismMenuState.Pill -> "compact_idle"
        target == PrismMenuState.Circle -> "compact_circle"
        else -> "hidden"
    }
    LaunchedEffect(diagnosticPhase, gpuMaterialActive) {
        val state = PerformanceMetricsState.getHolderForHierarchy(diagnosticView).state
        state?.putState("SidebarPhase", diagnosticPhase)
        state?.putState("SidebarGPU", if (gpuMaterialActive) "requested" else "off")
        diagnostics.mark("phase=$diagnosticPhase gpuRequested=$gpuMaterialActive backend=${gpuMaterialActive && gpuMaterial != null}")
    }

    val waitingForProfilePicker = closingProfilesToContent && pickerAnimating
    LaunchedEffect(isSidebarExpanded, sidebarCollapsePending, pendingContentFocusTransfer, showSidebar, waitingForProfilePicker) {
        if (!showSidebar || !pendingContentFocusTransfer || isSidebarExpanded || sidebarCollapsePending || waitingForProfilePicker) {
            return@LaunchedEffect
        }
        repeat(2) { withFrameNanos { } }
        if (!contentFocusRequester.prismTryFocus()) {
            // Other root pages may not register a content focus target.
            pageFocusRequester.prismTryFocus()
        }
        pendingContentFocusTransfer = false
        closingProfilesToContent = false
    }

    LaunchedEffect(isSidebarExpanded, pendingSidebarFocusRequest, showSidebar, selectedDrawerRoute, drawerItems, returningFromProfiles, hasSidebarProfileItem) {
        if (!showSidebar || !pendingSidebarFocusRequest || !isSidebarExpanded) {
            return@LaunchedEffect
        }
        val returning = returningFromProfiles
        val selectedRequester = selectedDrawerRoute?.let(drawerItemFocusRequesters::get)
        val firstRequester = drawerItems.firstOrNull()?.let { drawerItemFocusRequesters[it.route] }
        val focused = prismRequestFocus {
            (returning && hasSidebarProfileItem && profileHeaderFocusRequester.prismTryFocus()) ||
                selectedRequester?.prismTryFocus() == true ||
                (firstRequester !== selectedRequester && firstRequester?.prismTryFocus() == true) ||
                sidebarHasFocus
        }
        pendingSidebarFocusRequest = false
        returningFromProfiles = false
        if (!focused) {
            pendingContentFocusTransfer = true
            sidebarCollapsePending = true
        } else if (returning) {
            diagnostics.mark("profile_return_focus")
        }
    }

    SidebarFocusRecoveryEffect(
        drawerItems = drawerItems,
        selectedDrawerRoute = selectedDrawerRoute,
        drawerItemFocusRequesters = drawerItemFocusRequesters,
        sidebarOwnsFocus = showSidebar && isSidebarExpanded && !sidebarCollapsePending && !profileOverlayOwnsFocus && !pendingSidebarFocusRequest && !profilePinVisible,
        sidebarHasFocus = sidebarHasFocus
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .onPreviewKeyEvent { keyEvent ->
                // Consume the closing key through release, even after focus moves into content.
                if (closeKeyGuard.consume(keyEvent.nativeKeyEvent)) return@onPreviewKeyEvent true
                if ((openingProfiles || returningFromProfiles || closingProfilesToContent) && isBlockedContentKey(keyEvent.key)) return@onPreviewKeyEvent true
                if (pendingContentFocusTransfer && isBlockedContentKey(keyEvent.key)) return@onPreviewKeyEvent true
                // Consume all Back key events after long-press until released,
                // preventing the exit-app BackHandler from firing during the hold.
                if (longPressBackHeld.value && keyEvent.key == Key.Back) {
                    if (keyEvent.type == KeyEventType.KeyUp) longPressBackHeld.value = false
                    return@onPreviewKeyEvent true
                }
                false
            }
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(contentBackdropModifier)
                .focusRequester(pageFocusRequester)
                .onPreviewKeyEvent { keyEvent ->
                    // Long-press Back on a root route directly opens the sidebar,
                    // bypassing the "scroll row to start" BackHandler in home content.
                    if (keyEvent.key == Key.Back) {
                        if (
                            keyEvent.type == KeyEventType.KeyDown &&
                            showSidebar &&
                            !isSidebarExpanded &&
                            !sidebarCollapsePending &&
                            currentRoute in rootRoutes &&
                            keyEvent.nativeKeyEvent.isLongPress
                        ) {
                            if (!longPressBackHeld.value) {
                                longPressBackHeld.value = true
                                openSidebar()
                            }
                            return@onPreviewKeyEvent true
                        }
                        if (longPressBackHeld.value) {
                            if (keyEvent.type == KeyEventType.KeyUp) longPressBackHeld.value = false
                            return@onPreviewKeyEvent true
                        }
                    }
                    if (profileOverlayOwnsFocus && !profilePinVisible && isBlockedContentKey(keyEvent.key)) return@onPreviewKeyEvent true
                    if (
                        isSidebarExpanded &&
                        !sidebarCollapsePending &&
                        sidebarBlocksContentKeys &&
                        keyEvent.type == KeyEventType.KeyDown &&
                        isBlockedContentKey(keyEvent.key)
                    ) return@onPreviewKeyEvent true

                    if (showSidebar && canShowCompactPill && !isSidebarExpanded && !profileOverlayOwnsFocus &&
                        !profilePinVisible && !pendingContentFocusTransfer && keyEvent.type == KeyEventType.KeyDown
                    ) {
                        when (keyEvent.key) {
                            Key.DirectionDown -> showFloatingPillAsCircle = true
                            Key.DirectionUp -> showFloatingPillAsCircle = false
                            else -> Unit
                        }
                    }
                    false
                }
                .onKeyEvent { keyEvent ->
                    if (showSidebar && !isSidebarExpanded && !profileOverlayOwnsFocus && !pendingContentFocusTransfer && keyEvent.type == KeyEventType.KeyDown) {
                        val openKey = if (isRtl) Key.DirectionRight else Key.DirectionLeft
                        if (keyEvent.key == openKey) {
                            if (focusManager.moveFocus(if (isRtl) FocusDirection.Right else FocusDirection.Left)) {
                                true
                            } else {
                                openSidebar()
                                true
                            }
                        } else {
                            false
                        }
                    } else {
                        false
                    }
                }
        ) {
            CompositionLocalProvider(
                LocalSidebarExpanded provides (isSidebarExpanded || profileOverlayOwnsFocus || pendingContentFocusTransfer),
                LocalContentFocusRequester provides contentFocusRequester,
                com.nuvio.tv.ui.components.LocalNuvioCPageTitle106 provides (com.nuvio.tv.NuvioCFeatures.PAGE_TITLES_106 && !com.nuvio.tv.NuvioCFeatures.SETTINGS_FULL_107) // [fork] round 106; round 107: Settings never makes room for a title
            ) {
                NuvioNavHost(
                    navController = navController,
                    startDestination = startDestination,
                    hideBuiltInHeaders = hideBuiltInHeaders,
                    discoverIsRoot = Screen.Discover.route in rootRoutes,
                    immediateRootRoutes = rootRoutes
                )
            }
        }

        // Register after NavHost so non-hardware Back is also owned by the overlay.
        BackHandler(enabled = profileBackOwned && !profilePinVisible) { returnToMenu() }

        // Read per-frame animation values in a separate restart scope so the
        // NavHost and its input/focus subtree do not recompose at spring speed.
        PrismVisualScope {
        // A single persistent surface morphs between the pill and expanded menu.
        // The focusable menu children are present only during expansion/handoff.
        if (surfaceVisible) {
            // [fork] round 105 PRISM_GLASS_DRAW_105: with it on nothing here reads a running animation while composing
            // (the values below stay at rest); the glass reads them in layout and draw through `glass105`.
            val live105 = com.nuvio.tv.NuvioCFeatures.PRISM_GLASS_DRAW_105
            val progress = if (live105) 0f else sidebarExpandProgress.coerceIn(0f, 1f)
            val compactOpacity = if (live105) 1f else pillOpacity.coerceIn(0f, 1f)
            val materialOpacity = if (live105) 1f else backgroundOpacity.coerceIn(0f, 1f)
            val visualScale = if (live105) 1f else 0.8f + 0.2f * pillScaleProgress.coerceIn(0f, 1f)
            val legacyCircle = if (live105) 0f else circleProgress
            val navigationHeight = (82f + PRISM_LIST_GAP_110 + PRISM_ROW_110 * drawerItems.size +
                10f * (drawerItems.size - 1).coerceAtLeast(0) + 19f).coerceAtMost(1010f)
            val expandedHeight = navigationHeight
            val insetUnits = PRISM_PILL_INSET - 24f * progress
            val inset = (insetUnits * glassUnit).dp
            val indicatorWidth = prismCompactIndicatorWidth(compactWidth, legacyCircle)
            val glassWidth = (prismSurfaceWidth(progress, compactOpacity, indicatorWidth) * glassUnit).dp
            val glassHeight = ((PRISM_COMPACT_HEIGHT + (expandedHeight - PRISM_COMPACT_HEIGHT) * progress) * glassUnit).dp
            val glassShape = RoundedCornerShape(((PRISM_COMPACT_HEIGHT / 2f + 22f * progress) * glassUnit).dp)
            val listOffset = 35f - insetUnits
            val glass105 = remember(compactWidth, expandedHeight, glassUnit) {
                PrismGlass105(
                    expand = { sidebarExpandProgress }, pill = { pillOpacity }, circle = { circleProgress },
                    material = { backgroundOpacity }, scaleProgress = { pillScaleProgress },
                    pillWidth = compactWidth, expandedHeight = expandedHeight, unit = glassUnit,
                    margin = { if (margin106) circleProgress else 0f }
                )
            }
            val panelNeeded105 by remember { derivedStateOf { sidebarExpandProgress > 0.005f } }
            val pillOffset = PRISM_PILL_INSET - insetUnits
            // [fork] round 102 PRISM_LIGHT_FRAMES_102: stable providers so the menu rows skip
            // recomposition and only move in layout / draw while the glass morphs.
            val panelProgressState = rememberUpdatedState(if (live105) 0f else sidebarExpandProgress)
            val panelScaleState = rememberUpdatedState((glassWidth.value / (358f * glassUnit)).coerceIn(0.1f, 1f))
            val panelOffsetState = rememberUpdatedState(listOffset)
            val panelProgressProvider: () -> Float = if (live105) remember(glass105) { { glass105.progress() } } else if (com.nuvio.tv.NuvioCFeatures.PRISM_LIGHT_FRAMES_102) remember { { panelProgressState.value } } else { { panelProgressState.value } }
            val panelScaleProvider: () -> Float = if (live105) remember(glass105) { { (glass105.width() / 358f).coerceIn(0.1f, 1f) } } else if (com.nuvio.tv.NuvioCFeatures.PRISM_LIGHT_FRAMES_102) remember { { panelScaleState.value } } else { { panelScaleState.value } }
            val panelOffsetYProvider: () -> Float = remember(glass105) { { 35f - glass105.insetY() } } // [fork] round 106
            val panelOffsetProvider: () -> Float = if (live105) remember(glass105) { { 35f - glass105.inset() } } else if (com.nuvio.tv.NuvioCFeatures.PRISM_LIGHT_FRAMES_102) remember { { panelOffsetState.value } } else { { panelOffsetState.value } }

            if (live105) {
                if (!profilePinVisible && !margin106) PrismChevron105(glass105)
            } else if (!profilePinVisible) {
                PrismPillChevron(
                    referenceScale = glassUnit,
                    pillOpacity = compactOpacity,
                    expansionProgress = progress,
                    circleProgress = circleProgress
                )
            }

            // Material alpha is independent of the content alpha. Scale the material
            // around its own center; keep list and title in reference coordinates.
            run {
                Box(
                    modifier = if (live105) Modifier.align(Alignment.TopStart).prismGlassBounds105(glass105)
                    else Modifier.align(Alignment.TopStart)
                        .padding(start = inset, top = inset)
                        .width(glassWidth).height(glassHeight)
                ) {
                    if (live105) PrismGlassSurface105(
                        glass = glass105,
                        restingExpanded = target == PrismMenuState.Expanded,
                        material = gpuMaterial,
                        translucentFallback = translucentFallback,
                        shadow = !transition.isRunning && !(margin106 && target == PrismMenuState.Circle), // round 106: no shadow under the small icon
                        modifier = Modifier.fillMaxSize()
                    ) else
                    PrismMorphSurface(
                        modifier = Modifier.fillMaxSize(),
                        shape = glassShape,
                        referenceScale = glassUnit,
                        opacity = materialOpacity,
                        scale = visualScale,
                        material = gpuMaterial,
                        translucentFallback = translucentFallback,
                        shadow = !(com.nuvio.tv.NuvioCFeatures.PRISM_LIGHT_FRAMES_102 && transition.isRunning) // [fork] round 102
                    )
                    Box(
                        modifier = Modifier.fillMaxSize().then(if (live105) Modifier.prismGlassClip105(glass105) else Modifier.clip(glassShape))
                    .selectableGroup()
                    .onFocusChanged { sidebarHasFocus = it.hasFocus }
                    .focusGroup()
                    .onPreviewKeyEvent { keyEvent ->
                        if (!isSidebarExpanded || keyEvent.type != KeyEventType.KeyDown) {
                            return@onPreviewKeyEvent false
                        }
                        sidebarActivityTick++
                        when (keyEvent.key) {
                            Key.DirectionUp -> {
                                if (focusedDrawerIndex == sidebarTopBoundaryIndex) {
                                    true
                                } else {
                                    val previous = focusedDrawerIndex - 1
                                    drawerItems.getOrNull(previous)?.route?.let { drawerItemFocusRequesters[it]?.requestFocus() }
                                        ?: if (previous < 0 && hasSidebarProfileItem) profileHeaderFocusRequester.requestFocus() else false
                                    true
                                }
                            }

                            Key.DirectionDown -> {
                                if (focusedDrawerIndex == drawerItems.lastIndex) {
                                    // Already at the bottom drawer item — stay put.
                                    true
                                } else if (focusedDrawerIndex == drawerItems.size && hasSidebarProfileItem) {
                                    // Profile → first drawer item: skip moveFocus (the
                                    // Spacer gap causes it to land in content) and
                                    // request the first drawer item directly.
                                    drawerItems.firstOrNull()?.route?.let { route ->
                                        drawerItemFocusRequesters[route]?.requestFocus()
                                    }
                                    true
                                } else {
                                    drawerItems.getOrNull(focusedDrawerIndex + 1)?.route?.let { drawerItemFocusRequesters[it]?.requestFocus() }
                                    true
                                }
                            }

                            Key.DirectionRight, Key.DirectionLeft -> {
                                val collapseKey = if (isRtl) Key.DirectionLeft else Key.DirectionRight
                                if (keyEvent.key == collapseKey) {
                                    closeKeyGuard.arm(keyEvent.nativeKeyEvent)
                                    pendingContentFocusTransfer = true
                                    sidebarCollapsePending = true
                                    true
                                } else {
                                    // Do not let focus search through the capsule into the content.
                                    true
                                }
                            }

                            else -> false
                        }
                    }
                    ) {
                    if (isSidebarExpanded || openingProfiles || (if (live105) panelNeeded105 else progress > 0.005f) || (pendingContentFocusTransfer && !profileOverlayOwnsFocus)) {
                    Box(Modifier.fillMaxSize()) {
                    NuvioCPrismPanel(
                        drawerItems = drawerItems,
                        selectedDrawerRoute = selectedDrawerRoute,
                        keepSidebarFocusDuringCollapse = keepSidebarFocusDuringCollapse && (!showProfilePicker || openingProfiles) && !profilePinVisible,
                        sidebarExpandProgress = panelProgressProvider,
                        listScale = panelScaleProvider,
                        listOffset = panelOffsetProvider,
                        listOffsetY = if (margin106) panelOffsetYProvider else panelOffsetProvider, // [fork] round 106
                        referenceScale = glassUnit,
                        drawerItemFocusRequesters = drawerItemFocusRequesters,
                        profileHeaderFocusRequester = profileHeaderFocusRequester,
                        onDrawerItemFocused = { focusedDrawerIndex = it },
                        onDrawerItemClick = { targetRoute ->
                            val sameRoute = currentRoute == targetRoute
                            diagnostics.mark("navigation_click=$targetRoute")
                            // Publish menu collapse before invoking the destination.
                            // Never await the morph or trigger a second navigation.
                            pendingSidebarFocusRequest = false
                            pendingContentFocusTransfer = sameRoute
                            isSidebarExpanded = false
                            sidebarCollapsePending = false
                            keyboardController?.hide()
                            onNavigate(targetRoute)
                            prismTrace("Sidebar/navigateRoot") {
                                navigateToDrawerRoute(
                                    navController = navController,
                                    currentRoute = currentRoute,
                                    targetRoute = targetRoute
                                )
                            }
                        },
                        activeProfileName = activeProfileName,
                        activeProfileColorHex = activeProfileColorHex,
                        activeProfileAvatarImageUrl = activeProfileAvatarImageUrl,
                        showProfileSelector = showProfileSelector,
                        onSwitchProfile = {
                            openingProfiles = true
                            profileGridAnimationActive = true
                            showProfilePicker = true
                            isSidebarExpanded = false
                            pendingSidebarFocusRequest = false
                        }
                    )
                    }
                    }
                    // Keep the compact title in the same composition slot while
                    // it fades, but never enable a hit target during handoff.
                    if (margin106) PrismMarginIcon106( // [fork] round 106
                        glass = glass105,
                        item = selectedDrawerItem,
                        interactive = target.isCompact && !transition.isRunning &&
                            !pendingContentFocusTransfer && !profileOverlayOwnsFocus && !pickerAnimating,
                        onExpand = {
                            showProfilePicker = false
                            openSidebar()
                        }
                    )
                    if (live105 && (!margin106 || target == PrismMenuState.Pill || profileGridAnimationActive)) PrismCompact105(
                        glass = glass105,
                        item = compactItem,
                        contentFade = { compactFade },
                        rtl = isRtl,
                        interactive = target.isCompact && !transition.isRunning &&
                            !pendingContentFocusTransfer && !profileOverlayOwnsFocus && !pickerAnimating,
                        onExpand = {
                            showProfilePicker = false
                            openSidebar()
                        }
                    ) else if (!live105) PrismCompactContent(
                            item = compactItem,
                            referenceScale = glassUnit,
                            opacity = compactOpacity,
                            contentFade = compactFade,
                            circleProgress = circleProgress,
                            scale = visualScale,
                            pivotX = if (isRtl) 1f else 0f,
                            pivotY = (glassHeight.value / (PRISM_COMPACT_HEIGHT * glassUnit) * 0.5f).coerceAtLeast(0f),
                            modifier = Modifier.align(Alignment.TopStart)
                                .offset(x = (pillOffset * glassUnit).dp, y = (pillOffset * glassUnit).dp)
                                .requiredWidth((indicatorWidth * glassUnit).dp),
                            interactive = target.isCompact && !transition.isRunning &&
                                !pendingContentFocusTransfer && !profileOverlayOwnsFocus && !pickerAnimating,
                            onExpand = {
                                showProfilePicker = false
                                openSidebar()
                            }
                        )
                    }
                }
            }
        }
        }
        // Keep profile motion local to this overlay so the NavHost and menu stay stable.
        PrismVisualScope {
        if (showSidebar && (profileOverlayOwnsFocus || pickerAnimating)) {
            val count = (profileChoices.size + if (profileChoices.size < 6) 1 else 0).coerceAtLeast(1)
            val gridShape = RoundedCornerShape((48 * glassUnit).dp)
            Box(
                modifier = Modifier.align(Alignment.TopStart)
                    .padding(start = (50 * glassUnit).dp, top = (126 * glassUnit).dp)
                    .width((prismProfileGridWidth(count) * glassUnit).dp)
                    .height((prismProfileGridHeight(count) * glassUnit).dp)
                    .graphicsLayer {
                        // Read animation state in the layer, not composition. Grid
                        // geometry and avatar children remain unchanged per frame.
                        val gridProgress = profilePickerMotion.value.coerceIn(0f, 1f)
                        alpha = gridProgress
                        scaleX = 0.96f + 0.04f * gridProgress
                        scaleY = scaleX
                        translationY = (24 * glassUnit).dp.toPx() * (1f - gridProgress)
                        transformOrigin = TransformOrigin.Center
                    }
                    .prismProfileNavigation(
                        enabled = showProfilePicker && !profilePinVisible,
                        busy = profileSwitchBusy,
                        rtl = isRtl,
                        moveFocus = focusManager::moveFocus,
                        returnToMenu = { event ->
                            closeKeyGuard.arm(event.nativeKeyEvent)
                            returnToMenu()
                        }
                    )
            ) {
                // Only the background sibling receives material effects.
                Box(
                    Modifier.fillMaxSize().prismGlassSurface(
                        shape = gridShape,
                        referenceScale = glassUnit,
                        gpuMaterial = gpuMaterial,
                        translucentFallback = translucentFallback,
                        shadowOpacity = .2f
                    )
                )
                PrismProfilePicker(
                    profiles = profileChoices,
                    activeId = activeProfileId,
                    referenceScale = glassUnit,
                    opacity = 1f,
                    enabled = profileOverlayOwnsFocus && !profilePinVisible,
                    interactive = showProfilePicker && !openingProfiles && !profilePinVisible,
                    onGridFocusChanged = { pickerHasFocus = it },
                    switching = profileSwitchBusy || profileSwitchId != null,
                    switchingProfileId = profileSwitchId,
                    focusRequester = pickerFocusRequester,
                    onChoose = { id ->
                        if (id == activeProfileId) {
                            closingProfilesToContent = true
                            showProfilePicker = false
                            pendingContentFocusTransfer = true
                        } else onProfileChoose(id)
                    },
                    onAddProfile = {
                        showProfilePicker = false
                        onAddProfile()
                    }
                )
            }
        }
        }
    }
}

@Composable
private fun androidx.compose.foundation.layout.BoxScope.PrismVisualScope(
    content: @Composable androidx.compose.foundation.layout.BoxScope.() -> Unit
) {
    content()
}



/**
 * Debug-only aggregated UI frame timings. No extra frame callbacks, polling,
 * disk writes or per-frame log allocation. Phase changes flush the last sample.
 */
internal class NuvioCPrismDiagnostics {
    private var start = SystemClock.elapsedRealtime()
    private var phase = "initial"
    private var count = 0
    private var jank = 0
    private var slow50 = 0
    private var slow100 = 0
    private var totalNs = 0L
    private var maxNs = 0L

    @Synchronized fun mark(label: String) {
        if (!BuildConfig.IS_DEBUG_BUILD) return
        val now = SystemClock.elapsedRealtime()
        flushAt(now)
        phase = label
        Log.i("NuvioSidebarPerf", "phase=$label elapsedMs=$now")
    }

    @Synchronized fun frame(durationNs: Long, isJank: Boolean) {
        val now = SystemClock.elapsedRealtime()
        count++
        if (isJank) jank++
        if (durationNs >= 50_000_000L) slow50++
        if (durationNs >= 100_000_000L) slow100++
        totalNs += durationNs
        maxNs = maxOf(maxNs, durationNs)
        if (now - start >= 2_000L) flushAt(now)
    }

    @Synchronized fun flush() {
        if (BuildConfig.IS_DEBUG_BUILD) flushAt(SystemClock.elapsedRealtime())
    }

    private fun flushAt(now: Long) {
        if (count > 0) {
            Log.i("NuvioSidebarPerf", "sample phase=$phase windowMs=${now - start} frames=$count jank=$jank slow50=$slow50 slow100=$slow100 meanUiMs=${totalNs / count / 1_000_000.0} maxUiMs=${maxNs / 1_000_000.0}")
        }
        start = now
        count = 0
        jank = 0
        slow50 = 0
        slow100 = 0
        totalNs = 0L
        maxNs = 0L
    }
}


/** Perfetto section markers on the executing thread; no extra work when not tracing. */
internal inline fun <T> prismTrace(name: String, block: () -> T): T {
    if (!BuildConfig.IS_DEBUG_BUILD) return block()
    android.os.Trace.beginSection(name)
    return try { block() } finally { android.os.Trace.endSection() }
}
