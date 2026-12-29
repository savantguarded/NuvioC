package com.nuvio.tv.ui.screens.settings

// [fork] Nuvio C round 122 PAGE_ORDER_122: Settings > Layout > Sidebar, "Page order": the app's own reorder list, as in Skip
// sources and Reorder Home Catalogs. Hidden pages keep their place and say so.

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Reorder
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import com.nuvio.tv.NuvioCFeatures
import com.nuvio.tv.R
import com.nuvio.tv.data.nuvioc.NuvioCActivityPrefs
import com.nuvio.tv.data.nuvioc.NuvioCConciergePrefs
import com.nuvio.tv.data.nuvioc.live.NuvioCLivePrefs
import com.nuvio.tv.ui.components.NuvioCSidebarOrder122
import com.nuvio.tv.ui.components.TvReorderList
import com.nuvio.tv.ui.navigation.Screen
import com.nuvio.tv.ui.screens.detail.requestFocusAfterFrames
import com.nuvio.tv.ui.theme.NuvioTheme

/** The pages this build has; Discover only where Explore doesn't replace it. */
internal fun nuvioCPageOffered(route: String): Boolean = when (route) {
    Screen.Discover.route -> !NuvioCFeatures.EXPLORE_REPLACES_DISCOVER
    Screen.Concierge.route -> NuvioCFeatures.CONCIERGE_109
    Screen.Explore.route -> NuvioCFeatures.EXPLORE
    Screen.LiveTv.route -> NuvioCFeatures.LIVE_TV_111
    Screen.Sports.route -> NuvioCFeatures.LIVE_TV_111 && com.nuvio.tv.core.nuvioc.live.NuvioCLiveNav.SPLIT
    Screen.Calendar.route -> NuvioCFeatures.LIBRARY_CALENDAR
    Screen.Activity.route -> NuvioCFeatures.ACTIVITY
    Screen.Taste.route -> NuvioCFeatures.TASTE_PAGE
    else -> true
}

@Composable
internal fun nuvioCPageName(route: String): String = stringResource(
    when (route) {
        Screen.Search.route -> R.string.nav_search
        Screen.Concierge.route -> R.string.nuvio_c_concierge
        Screen.Explore.route -> R.string.nuvio_c_explore_title
        Screen.Discover.route -> R.string.nav_discover
        Screen.LiveTv.route -> R.string.nuvio_c_live_tv
        Screen.Sports.route -> R.string.nuvio_c_sports132
        Screen.Library.route -> R.string.nav_library
        Screen.Calendar.route -> R.string.nav_calendar
        Screen.Activity.route -> R.string.nuvio_c_activity
        else -> if (NuvioCFeatures.INSIGHTS_106) R.string.nuvio_c_insights else R.string.nuvio_c_taste
    }
)

@Composable
internal fun NuvioCPageOrderRow122(calendar: CalendarSettingsViewModel = hiltViewModel(), explore: NuvioCExploreSettingsViewModel = hiltViewModel()) {
    if (!NuvioCFeatures.PAGE_ORDER_122) return
    var open by remember { mutableStateOf(false) }
    SettingsActionRow(title = stringResource(R.string.nuvio_c_page_order), subtitle = stringResource(R.string.nuvio_c_page_order_sub), onClick = { open = true })
    if (!open) return
    val calendarSettings by calendar.settings.collectAsState()
    val exploreConfig by explore.config.collectAsState()
    val concierge by NuvioCConciergePrefs.config.collectAsState()
    val live by NuvioCLivePrefs.config.collectAsState()
    val activity by NuvioCActivityPrefs.menu.collectAsState()
    val hidden = buildSet {
        if (calendarSettings?.menuVisible == false) add(Screen.Calendar.route)
        if (!exploreConfig.menuVisible) add(Screen.Explore.route)
        if (!concierge.menu) add(Screen.Concierge.route)
        if (!live.menu) add(Screen.LiveTv.route)
        if (!live.sportsMenu) add(Screen.Sports.route)
        if (!activity) add(Screen.Activity.route)
    }
    Page(hidden) { open = false }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun Page(hidden: Set<String>, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val saved by NuvioCSidebarOrder122.order.collectAsState()
    var moving by remember { mutableStateOf<String?>(null) }
    // the order while a page is being moved; saved when it is put down
    var order by remember { mutableStateOf(saved.filter(::nuvioCPageOffered)) }
    val first = remember { order.firstOrNull() }
    val firstFocus = remember { FocusRequester() }
    LaunchedEffect(Unit) { firstFocus.requestFocusAfterFrames() }
    fun putBack() { order = saved.filter(::nuvioCPageOffered); moving = null }
    Dialog(onDismissRequest = { if (moving != null) putBack() else onDismiss() }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Box(Modifier.fillMaxSize().background(NuvioTheme.colors.Background)) {
            TvReorderList(
                items = order, key = { it }, canMove = { moving == null }, movingKey = moving,
                onStartMove = { moving = it },
                onMoveBy = { key, by ->
                    val from = order.indexOf(key)
                    val to = from + by
                    if (from < 0 || to !in order.indices) null else { order = order.toMutableList().apply { add(to, removeAt(from)) }; to }
                },
                onConfirmMove = { moving = null; NuvioCSidebarOrder122.save(context, order) },
                onCancelMove = { putBack() },
                modifier = Modifier.fillMaxSize(), rowSpacing = 7.dp,
                contentPadding = PaddingValues(start = 180.dp, end = 180.dp, top = 24.dp, bottom = 32.dp),
                header = {
                    Row(Modifier.fillMaxWidth().padding(bottom = 14.dp), verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(stringResource(R.string.nuvio_c_page_order), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.SemiBold, color = NuvioTheme.colors.TextPrimary)
                            Text(stringResource(R.string.nuvio_c_page_order_note), style = MaterialTheme.typography.bodyMedium, color = NuvioTheme.colors.TextSecondary)
                        }
                        Surface(
                            onClick = { if (moving == null) { order = NuvioCSidebarOrder122.STANDARD.filter(::nuvioCPageOffered); NuvioCSidebarOrder122.save(context, NuvioCSidebarOrder122.STANDARD) } },
                            colors = ClickableSurfaceDefaults.colors(containerColor = NuvioTheme.colors.BackgroundCard, contentColor = NuvioTheme.colors.TextPrimary, focusedContainerColor = Color.White, focusedContentColor = Color.Black),
                            shape = ClickableSurfaceDefaults.shape(RoundedCornerShape(50)), scale = ClickableSurfaceDefaults.scale(focusedScale = 1f)
                        ) { Text(stringResource(R.string.nuvio_c_page_order_reset), Modifier.padding(horizontal = 15.dp, vertical = 7.dp), style = MaterialTheme.typography.labelLarge, maxLines = 1) }
                    }
                },
                useHeaderAwareBringIntoView = true, scrollToTopOnEdgeItem = true
            ) { route, isMoving, onStart, onConfirm ->
                val shape = RoundedCornerShape(10.dp)
                val off = route in hidden
                Row(
                    Modifier.fillMaxWidth().height(48.dp).background(if (isMoving) NuvioTheme.colors.FocusBackground else NuvioTheme.colors.BackgroundCard, shape)
                        .then(if (isMoving) Modifier.border(BorderStroke(2.dp, NuvioTheme.colors.FocusRing), shape) else Modifier).padding(start = 16.dp, end = 8.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(nuvioCPageName(route), style = MaterialTheme.typography.titleSmall, color = if (off) NuvioTheme.colors.TextSecondary else NuvioTheme.colors.TextPrimary, maxLines = 1)
                    Text(if (off) stringResource(R.string.nuvio_c_page_order_hidden) else "", Modifier.weight(1f), style = MaterialTheme.typography.bodySmall, color = NuvioTheme.colors.TextSecondary, maxLines = 1)
                    val label = stringResource(R.string.nuvio_c_skip113_move)
                    Surface(
                        onClick = { if (isMoving) onConfirm() else onStart() },
                        modifier = Modifier.semantics { contentDescription = label }.then(if (route == first) Modifier.focusRequester(firstFocus) else Modifier),
                        colors = ClickableSurfaceDefaults.colors(containerColor = Color.Transparent, contentColor = NuvioTheme.colors.TextSecondary, focusedContainerColor = Color.White, focusedContentColor = Color.Black),
                        shape = ClickableSurfaceDefaults.shape(RoundedCornerShape(50)), scale = ClickableSurfaceDefaults.scale(focusedScale = 1f)
                    ) { Icon(Icons.Default.Reorder, contentDescription = null, modifier = Modifier.padding(8.dp).size(22.dp)) }
                }
            }
        }
    }
}
