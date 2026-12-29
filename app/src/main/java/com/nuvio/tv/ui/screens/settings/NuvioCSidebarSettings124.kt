@file:OptIn(ExperimentalTvMaterial3Api::class, ExperimentalFoundationApi::class)

package com.nuvio.tv.ui.screens.settings

// [fork] Nuvio C round 124 SIDEBAR_SETTINGS_124: Settings > Layout > Sidebar in two parts. Style: three cards, one "hide"
// switch for every style, blur only where it does something. Pages: one list; OK switches a page on or off, the button on
// its right moves it (OK, arrows, OK; Back puts it back). The rows are composed in a fixed order and only placed by the
// chosen one, so the row being moved keeps its focus.

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Reorder
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.tv.material3.Border
import androidx.tv.material3.Card
import androidx.tv.material3.CardDefaults
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.nuvio.tv.NuvioCFeatures
import com.nuvio.tv.R
import com.nuvio.tv.core.nuvioc.NuvioCRound124Rules
import com.nuvio.tv.data.nuvioc.NuvioCActivityPrefs
import com.nuvio.tv.data.nuvioc.NuvioCConciergePrefs
import com.nuvio.tv.data.nuvioc.live.NuvioCLivePrefs
import com.nuvio.tv.ui.components.NuvioCInsightsMenu124
import com.nuvio.tv.ui.components.NuvioCSidebarOrder122
import com.nuvio.tv.ui.components.NuvioCSidebarStyle
import com.nuvio.tv.ui.components.NuvioCSidebarStyleChoice
import com.nuvio.tv.ui.navigation.Screen
import com.nuvio.tv.ui.theme.NuvioTheme
import kotlinx.coroutines.delay

private val ROW_H = 46.dp
private val ROW_GAP = 4.dp
private const val STEP_MS = 140L

@Composable
internal fun NuvioCSidebarSettings124(uiState: LayoutSettingsUiState, onEvent: (LayoutSettingsEvent) -> Unit) {
    val context = LocalContext.current
    val fade by NuvioCSidebarStyle.fade.collectAsState()
    val prism by NuvioCSidebarStyle.prism.collectAsState()
    LaunchedEffect(Unit) { NuvioCSidebarStyle.reload(context) }
    val current = NuvioCSidebarStyle.choice(uiState.modernSidebarEnabled, fade, prism)

    SettingsSectionLabel(text = stringResource(R.string.nuvio_c_sidebar124_style))
    val chosen = remember { FocusRequester() }
    Row(Modifier.fillMaxWidth().settingsOptionRow(chosen), horizontalArrangement = Arrangement.spacedBy(NuvioTheme.spacing.sm)) {
        NuvioCSidebarStyle.offered().forEach { style ->
            StyleCard(style, style == current, Modifier.weight(1f).then(if (style == current) Modifier.focusRequester(chosen) else Modifier)) {
                val (modern, toFade, toPrism) = NuvioCSidebarStyle.store(style)
                NuvioCSidebarStyle.setStyle(context, toFade, toPrism)
                if (modern != uiState.modernSidebarEnabled) onEvent(LayoutSettingsEvent.SetModernSidebarEnabled(modern))
            }
        }
    }
    SettingsToggleRow(
        title = stringResource(R.string.nuvio_c_sidebar124_hide), subtitle = stringResource(R.string.nuvio_c_sidebar124_hide_sub),
        checked = uiState.sidebarCollapsedByDefault, onToggle = { onEvent(LayoutSettingsEvent.SetSidebarCollapsed(!uiState.sidebarCollapsedByDefault)) }
    )
    val glass = current == NuvioCSidebarStyleChoice.PRISM || current == NuvioCSidebarStyleChoice.MODERN
    if (glass && android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) SidebarGlassRow( // beta.11: none, dark or light glass (was on / off)
        glass = uiState.modernSidebarGlass, onGlassSelected = { onEvent(LayoutSettingsEvent.SetModernSidebarGlass(it)) }
    )

    if (LocalPick131.current != null) { // round 131: a page of its own, like every list you put in order
        val open = LocalOpen131.current
        SettingsActionRow(title = NUVIO_C_MENU_PAGES_131, subtitle = "Which pages the menu shows, in your order", onClick = { open("menu_order") })
        return
    }
    SettingsSectionLabel(text = stringResource(R.string.nuvio_c_sidebar124_pages), description = stringResource(R.string.nuvio_c_sidebar124_pages_sub))
    Pages()
}

// ---- style --------------------------------------------------------------------------------------------------

@Composable
private fun StyleCard(style: NuvioCSidebarStyleChoice, on: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val shape = RoundedCornerShape(SettingsSecondaryCardRadius)
    Card(
        onClick = onClick,
        modifier = modifier.semantics { role = Role.RadioButton; selected = on },
        colors = CardDefaults.colors(containerColor = NuvioTheme.colors.Background, focusedContainerColor = NuvioTheme.colors.Background),
        border = CardDefaults.border(
            border = if (on) Border(border = NuvioTheme.focusRing.border(NuvioTheme.spacing.hairline), shape = shape) else Border.None,
            focusedBorder = Border(border = NuvioTheme.focusRing.border(NuvioTheme.spacing.xxs), shape = shape)
        ),
        shape = CardDefaults.shape(shape), scale = CardDefaults.scale(focusedScale = 1f, pressedScale = 1f)
    ) {
        Column(Modifier.fillMaxWidth().padding(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            StylePicture(style)
            Row(Modifier.padding(top = 7.dp), verticalAlignment = Alignment.CenterVertically) {
                if (on) Icon(Icons.Default.Check, null, tint = NuvioTheme.colors.FocusRing, modifier = Modifier.padding(end = 6.dp).size(14.dp))
                Text(
                    stringResource(when (style) {
                        NuvioCSidebarStyleChoice.CLASSIC -> R.string.nuvio_c_sidebar_classic
                        NuvioCSidebarStyleChoice.FADE -> R.string.nuvio_c_sidebar_fade
                        else -> R.string.nuvio_c_sidebar_modern
                    }),
                    style = MaterialTheme.typography.labelLarge, color = NuvioTheme.colors.TextPrimary, maxLines = 1
                )
            }
        }
    }
}

/** A small Home with the menu open: a solid bar, a glass card, or a fade with no box. */
@Composable
private fun StylePicture(style: NuvioCSidebarStyleChoice) {
    val page = NuvioTheme.colors.Background
    val poster = Color(0xFF2A2C31) // fixed greys: the pure black theme would hide them
    val menu = Color(0xFF1C1D21)
    val accent = NuvioTheme.colors.Secondary
    Canvas(Modifier.fillMaxWidth().height(74.dp).clip(RoundedCornerShape(7.dp)).background(page)) {
        val r = CornerRadius(3.dp.toPx())
        val gap = 6.dp.toPx()
        val w = (size.width - gap * 6) / 5
        val top = size.height * 0.46f
        drawRect(Brush.verticalGradient(listOf(accent.copy(alpha = 0.42f), page), endY = top), size = Size(size.width, top))
        for (row in 0..1) for (i in 0..4) drawRoundRect(poster, Offset(gap + i * (w + gap), top + row * (size.height * 0.40f)), Size(w, size.height * 0.34f), r)
        val inset = if (style == NuvioCSidebarStyleChoice.CLASSIC || style == NuvioCSidebarStyleChoice.FADE) 0f else 6.dp.toPx()
        val wide = size.width * 0.34f
        when (style) {
            NuvioCSidebarStyleChoice.CLASSIC -> drawRect(menu, size = Size(wide, size.height))
            NuvioCSidebarStyleChoice.FADE -> drawRect(Brush.horizontalGradient(0f to Color.Black, 0.45f to Color.Black.copy(alpha = 0.75f), 1f to Color.Transparent, endX = size.width * 0.62f), size = Size(size.width * 0.62f, size.height))
            else -> {
                drawRoundRect(menu.copy(alpha = 0.88f), Offset(inset, inset), Size(wide, size.height - 2 * inset), CornerRadius(8.dp.toPx()))
                drawRoundRect(Color.White.copy(alpha = 0.10f), Offset(inset, inset), Size(wide, size.height - 2 * inset), CornerRadius(8.dp.toPx()))
            }
        }
        listOf(0.62f, 0.78f, 0.52f, 0.70f).forEachIndexed { i, part ->
            drawRoundRect(if (i == 0) accent else Color.White.copy(alpha = 0.82f), Offset(inset + 9.dp.toPx(), size.height * (0.24f + i * 0.16f)), Size((wide - 14.dp.toPx()) * part, 4.dp.toPx()), CornerRadius(2.dp.toPx()))
        }
    }
}

// ---- pages --------------------------------------------------------------------------------------------------

internal const val NUVIO_C_MENU_PAGES_131 = "Pages and their order"

/** Round 131: the pages alone, as the page "Pages and their order". */
@Composable
internal fun NuvioCMenuPages131() = Pages()

@Composable
private fun Pages(calendar: CalendarSettingsViewModel = hiltViewModel(), explore: NuvioCExploreSettingsViewModel = hiltViewModel()) {
    val context = LocalContext.current
    val calendarSettings by calendar.settings.collectAsState()
    val exploreConfig by explore.config.collectAsState()
    val concierge by NuvioCConciergePrefs.config.collectAsState()
    val live by NuvioCLivePrefs.config.collectAsState()
    val activity by NuvioCActivityPrefs.menu.collectAsState()
    val insights by NuvioCInsightsMenu124.on.collectAsState()
    /** On, off, or null for a page that is always there. */
    fun shown(route: String): Boolean? = when (route) {
        Screen.Calendar.route -> calendarSettings?.menuVisible ?: true
        Screen.Explore.route -> exploreConfig.menuVisible
        Screen.Concierge.route -> concierge.menu
        Screen.LiveTv.route -> live.menu
        Screen.Sports.route -> live.sportsMenu
        Screen.Activity.route -> activity
        Screen.Taste.route -> insights
        else -> null
    }
    fun turn(route: String) {
        val to = !(shown(route) ?: return)
        when (route) {
            Screen.Calendar.route -> calendar.setMenuVisible(to)
            Screen.Explore.route -> explore.setMenuVisible(to)
            Screen.Concierge.route -> NuvioCConciergePrefs.setMenu(context, to)
            Screen.LiveTv.route -> { NuvioCLivePrefs.flag(context, "sports_menu", live.sportsMenu); NuvioCLivePrefs.flag(context, "menu", to) } // Sports follows it until it has its own answer
            Screen.Sports.route -> NuvioCLivePrefs.flag(context, "sports_menu", to)
            Screen.Activity.route -> NuvioCActivityPrefs.setMenu(context, to)
            Screen.Taste.route -> NuvioCInsightsMenu124.set(context, to)
        }
    }

    val saved by NuvioCSidebarOrder122.order.collectAsState()
    val all = remember { NuvioCSidebarOrder122.STANDARD.filter(::nuvioCPageOffered) }
    var moving by remember { mutableStateOf<String?>(null) }
    var order by remember { mutableStateOf(saved.filter(::nuvioCPageOffered)) }
    LaunchedEffect(saved) { if (moving == null) order = saved.filter(::nuvioCPageOffered) }
    val lastStep = remember { longArrayOf(0L) }
    BackHandler(enabled = moving != null) { order = saved.filter(::nuvioCPageOffered); moving = null }

    Box(
        Modifier.fillMaxWidth().height((ROW_H + ROW_GAP) * all.size - ROW_GAP).onPreviewKeyEvent { event ->
            val page = moving ?: return@onPreviewKeyEvent false
            val native = event.nativeKeyEvent
            val by = when (native.keyCode) {
                android.view.KeyEvent.KEYCODE_DPAD_UP -> -1
                android.view.KeyEvent.KEYCODE_DPAD_DOWN -> 1
                android.view.KeyEvent.KEYCODE_DPAD_LEFT, android.view.KeyEvent.KEYCODE_DPAD_RIGHT -> 0
                else -> return@onPreviewKeyEvent false
            }
            if (by != 0 && native.action == android.view.KeyEvent.ACTION_DOWN) {
                val now = native.eventTime
                if (native.repeatCount == 0 || now - lastStep[0] >= STEP_MS) {
                    lastStep[0] = now
                    NuvioCRound124Rules.moved(order, page, by)?.let { order = it }
                }
            }
            true
        }
    ) {
        all.forEach { route ->
            key(route) {
                val lifted = moving == route
                val y by animateDpAsState((ROW_H + ROW_GAP) * order.indexOf(route).coerceAtLeast(0), tween(130), label = "page")
                val bring = remember { BringIntoViewRequester() }
                if (lifted) LaunchedEffect(order) { delay(150); bring.bringIntoView() } // the list follows the page being moved
                PageRow(
                    name = nuvioCPageName(route), on = shown(route), lifted = lifted, dim = moving != null && !lifted,
                    onTurn = { turn(route) },
                    onMove = { if (lifted) { moving = null; NuvioCSidebarOrder122.save(context, order) } else moving = route },
                    modifier = Modifier.fillMaxWidth().height(ROW_H).offset { IntOffset(0, y.roundToPx()) }.zIndex(if (lifted) 1f else 0f).bringIntoViewRequester(bring)
                )
            }
        }
    }
    if (saved.filter(::nuvioCPageOffered) != all) SettingsActionRow(
        title = stringResource(R.string.nuvio_c_page_order_reset), subtitle = null, onClick = { moving = null; NuvioCSidebarOrder122.save(context, NuvioCSidebarOrder122.STANDARD) }
    )
}

@Composable
private fun PageRow(name: String, on: Boolean?, lifted: Boolean, onTurn: () -> Unit, onMove: () -> Unit, modifier: Modifier, dim: Boolean = false) {
    val move = stringResource(R.string.nuvio_c_sidebar124_move, name)
    if (com.nuvio.tv.NuvioCFeatures.WINDOWS_131) { // [fork] round 131: every list you put in order has this row
        com.nuvio.tv.ui.components.ReorderRow131(
            name = name, lifted = lifted, onMove = onMove, moveLabel = move, modifier = modifier, on = on, always = if (on == null) stringResource(R.string.nuvio_c_sidebar124_always) else null, onTurn = onTurn, dim = dim
        )
        return
    }
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(ROW_GAP)) {
        Card(
            onClick = onTurn,
            modifier = Modifier.weight(1f).fillMaxHeight().semantics { if (on != null) { role = Role.Switch; toggleableState = if (on) ToggleableState.On else ToggleableState.Off } },
            colors = settingsRowColors(), border = settingsRowBorder(), shape = CardDefaults.shape(settingsRowShape()), scale = CardDefaults.scale(focusedScale = 1f, pressedScale = 1f)
        ) {
            Row(
                Modifier.fillMaxSize().then(if (lifted) Modifier.background(NuvioTheme.colors.FocusBackground, settingsRowShape()) else Modifier).padding(horizontal = SettingsRowContentInset),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    name, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    color = if (on == false) NuvioTheme.colors.TextSecondary else NuvioTheme.colors.TextPrimary
                )
                if (on == null) Text(stringResource(R.string.nuvio_c_sidebar124_always), style = MaterialTheme.typography.bodySmall, color = NuvioTheme.colors.TextTertiary, maxLines = 1)
                else SettingsTogglePill(checked = on, enabled = true)
            }
        }
        Card(
            onClick = onMove, modifier = Modifier.width(48.dp).fillMaxHeight().semantics { contentDescription = move },
            colors = settingsRowColors(), border = settingsRowBorder(), shape = CardDefaults.shape(settingsRowShape()), scale = CardDefaults.scale(focusedScale = 1f, pressedScale = 1f)
        ) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Icon(Icons.Default.Reorder, null, tint = if (lifted) NuvioTheme.colors.Secondary else NuvioTheme.colors.TextSecondary, modifier = Modifier.size(20.dp))
            }
        }
    }
}
