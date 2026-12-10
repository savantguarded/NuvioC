package com.nuvio.tv.ui.screens.calendar

import com.nuvio.tv.ui.util.nuvioCListGate
import android.view.KeyEvent as AndroidKeyEvent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.zIndex
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.nuvio.tv.R
import com.nuvio.tv.ui.screens.detail.requestFocusAfterFrames
import com.nuvio.tv.ui.theme.NuvioTheme
import java.time.LocalDate
import java.time.YearMonth

@Composable
internal fun CalendarMonthView(
    viewModel: CalendarViewModel,
    uiState: CalendarUiState,
    formats: CalendarFormats,
    performance: Boolean,
    onOpen: (CalendarRow) -> Unit,
    onOptions: (CalendarRow) -> Unit,
    tabsRequester: FocusRequester
) {
    val today = uiState.today ?: return
    val monthState by viewModel.month.collectAsState()
    val month = monthState.month(today)
    val focusedDay = monthState.focusedDay(today)
    val gridRequester = remember { FocusRequester() }
    val dayListRequester = remember { FocusRequester() }
    val nuvioCLeftArrow = remember { FocusRequester() } // [fork] round 32 calendar_month_keys
    val nuvioCRightArrow = remember { FocusRequester() }
    var nuvioCInDayList by remember { mutableStateOf(false) }
    var gridFocused by remember { mutableStateOf(false) }
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val grid = remember(month, formats.firstDayOfWeek) { calendarMonthGrid(month, formats.firstDayOfWeek) }
    val dayRows = uiState.days[focusedDay].orEmpty()
    // [fork] round 78 MONTH_MOTION_78: official beta.6's month slide (220 ms, 32 dp, emphasized easing, fade to 40%)
    val nuvioCSlide = remember { androidx.compose.animation.core.Animatable(0f) }
    var nuvioCShownMonth by remember { mutableStateOf(month) }
    LaunchedEffect(month) {
        val direction = month.compareTo(nuvioCShownMonth).let { if (it > 0) 1 else if (it < 0) -1 else 0 }
        nuvioCShownMonth = month
        if (!com.nuvio.tv.NuvioCFeatures.MONTH_MOTION_78 || direction == 0) return@LaunchedEffect
        nuvioCSlide.snapTo(direction.toFloat())
        nuvioCSlide.animateTo(0f, androidx.compose.animation.core.tween(220, easing = NuvioTheme.motion.easings.emphasized))
    }
    val nuvioCSlidePx = with(androidx.compose.ui.platform.LocalDensity.current) { 32.dp.toPx() }

    LaunchedEffect(Unit) { gridRequester.requestFocusAfterFrames() }
    LaunchedEffect(focusedDay, dayRows.firstOrNull()) {
        val first = dayRows.firstOrNull()
        if (first == null) viewModel.clearFocus() else viewModel.onRowFocused(first, fromList = false)
    }

    // Back anywhere in the month goes straight up to Week / List / Month; Back there leaves the Calendar as usual.
    Row(
        Modifier.fillMaxSize().onPreviewKeyEvent { event ->
            if (event.nativeKeyEvent.keyCode != AndroidKeyEvent.KEYCODE_BACK) return@onPreviewKeyEvent false
            if (com.nuvio.tv.NuvioCFeatures.CALENDAR_MONTH_KEYS && nuvioCInDayList) { // [fork] round 32: day list -> grid
                if (event.nativeKeyEvent.action == AndroidKeyEvent.ACTION_UP) runCatching { gridRequester.requestFocus() }
                return@onPreviewKeyEvent true
            }
            if (!nuvioCBackToTabs) return@onPreviewKeyEvent false // [fork] calendar_back_leaves: Back leaves the page
            if (event.nativeKeyEvent.action == AndroidKeyEvent.ACTION_UP) runCatching { tabsRequester.requestFocus() }
            true
        }
    ) {
        Column(Modifier.weight(NUVIO_C_MONTH_GRID_WEIGHT).fillMaxHeight().padding(bottom = if (com.nuvio.tv.NuvioCFeatures.CALENDAR_MONTH_FILL) 12.dp else NuvioTheme.spacing.xxl)) { // [fork] calendar_month_wide
            // Up from the grid turns the month, so the month row is how focus gets back up to Week / List / Month;
            // Back from the grid jumps here.
            Row(
                verticalAlignment = Alignment.CenterVertically,
                // [fork] calendar_month_wide: the arrows sit at the grid's two edges, the month name between them.
                horizontalArrangement = if (com.nuvio.tv.NuvioCFeatures.CALENDAR_MONTH_WIDE) Arrangement.SpaceBetween else Arrangement.spacedBy(NuvioTheme.spacing.md),
                modifier = Modifier.focusRestorer().then(if (com.nuvio.tv.NuvioCFeatures.CALENDAR_MONTH_WIDE) Modifier.fillMaxWidth() else Modifier)
            ) {
                CalendarRoundButton(
                    icon = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                    description = formats.month(month.minusMonths(1)),
                    performance = performance,
                    onClick = { viewModel.focusDay(focusedDay.minusMonths(1)) },
                    modifier = Modifier.focusRequester(nuvioCLeftArrow).focusProperties { up = tabsRequester }
                )
                Text(
                    text = formats.month(month),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = NuvioTheme.colors.TextPrimary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.widthIn(min = 150.dp)
                )
                CalendarRoundButton(
                    icon = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    description = formats.month(month.plusMonths(1)),
                    performance = performance,
                    onClick = { viewModel.focusDay(focusedDay.plusMonths(1)) },
                    modifier = Modifier.focusRequester(nuvioCRightArrow).focusProperties { up = tabsRequester }
                )
            }
            Spacer(Modifier.height(NuvioTheme.spacing.sm))
            Row(Modifier.fillMaxWidth()) {
                grid.take(7).forEach { date ->
                    Text(
                        text = formats.weekday(date.dayOfWeek),
                        style = MaterialTheme.typography.labelMedium,
                        color = NuvioTheme.colors.TextTertiary,
                        modifier = Modifier.weight(1f).padding(start = NuvioTheme.spacing.sm),
                        maxLines = 1
                    )
                }
            }
            Spacer(Modifier.height(NuvioTheme.spacing.xs))
            Column(
                Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .focusRequester(gridRequester)
                    .onFocusChanged { gridFocused = it.isFocused }
                    .onPreviewKeyEvent { event ->
                        val native = event.nativeKeyEvent
                        val key = when (native.keyCode) {
                            AndroidKeyEvent.KEYCODE_DPAD_LEFT -> if (rtl) CalendarMonthKey.RIGHT else CalendarMonthKey.LEFT
                            AndroidKeyEvent.KEYCODE_DPAD_RIGHT -> if (rtl) CalendarMonthKey.LEFT else CalendarMonthKey.RIGHT
                            AndroidKeyEvent.KEYCODE_DPAD_UP -> CalendarMonthKey.UP
                            AndroidKeyEvent.KEYCODE_DPAD_DOWN -> CalendarMonthKey.DOWN
                            else -> null
                        }
                        val select = native.keyCode == AndroidKeyEvent.KEYCODE_DPAD_CENTER ||
                            native.keyCode == AndroidKeyEvent.KEYCODE_ENTER || native.keyCode == AndroidKeyEvent.KEYCODE_NUMPAD_ENTER
                        when {
                            select -> {
                                if (native.action == AndroidKeyEvent.ACTION_UP) {
                                    // [fork] calendar_no_week: OK moves into the day list
                                    if (dayRows.isNotEmpty()) runCatching { dayListRequester.requestFocus() }
                                }
                                true
                            }
                            key == null || native.action != AndroidKeyEvent.ACTION_DOWN -> false
                            else -> when (val move = if (com.nuvio.tv.NuvioCFeatures.CALENDAR_MONTH_NAV) { // [fork] calendar_month_nav
                                nuvioCMonthMoveRound32(focusedDay, month, formats.firstDayOfWeek, key, held = native.repeatCount > 0) // [fork] calendar_month_wide + round 32 keys
                            } else calendarMonthMove(focusedDay, month, formats.firstDayOfWeek, key)) {
                                is CalendarMonthMove.To -> {
                                    viewModel.focusDay(move.date)
                                    true
                                }
                                is CalendarMonthMove.Leave -> if (move.key == CalendarMonthKey.RIGHT) {
                                    if (dayRows.isNotEmpty()) runCatching { dayListRequester.requestFocus() }
                                    // [fork] calendar_month_nav: nothing on that day = no list to go to, so wrap to the next day.
                                    else if (com.nuvio.tv.NuvioCFeatures.CALENDAR_MONTH_NAV && native.repeatCount == 0) viewModel.focusDay(focusedDay.plusDays(1))
                                    true
                                } else if (move.key == CalendarMonthKey.UP && com.nuvio.tv.NuvioCFeatures.CALENDAR_MONTH_KEYS) {
                                    // [fork] round 32: the arrow on your side of the grid
                                    val toRight = nuvioCMonthUpToRight(nuvioCMonthColumn(focusedDay, month, formats.firstDayOfWeek))
                                    runCatching { (if (toRight) nuvioCRightArrow else nuvioCLeftArrow).requestFocus() }
                                    true
                                } else false
                            }
                        }
                    }
                    .focusable()
                    .graphicsLayer { // [fork] round 78 MONTH_MOTION_78
                        translationX = nuvioCSlide.value * nuvioCSlidePx
                        alpha = 1f - kotlin.math.abs(nuvioCSlide.value) * 0.6f
                    }
            ) {
                nuvioCMonthWeeks(grid, month).forEach { week -> // [fork] round 32 calendar_month_fill
                    Row(Modifier.fillMaxWidth().weight(1f).zIndex(if (com.nuvio.tv.NuvioCFeatures.MONTH_MOTION_78 && focusedDay in week) 1f else 0f)) {
                        week.forEach { date ->
                            CalendarMonthCell(
                                date = date,
                                inMonth = YearMonth.from(date) == month,
                                today = date == today,
                                focused = gridFocused && date == focusedDay,
                                selected = date == focusedDay,
                                mosaic = calendarMosaic(uiState.days[date]),
                                performance = performance,
                                modifier = Modifier.weight(1f).fillMaxHeight()
                            )
                        }
                    }
                }
            }
        }
        Spacer(Modifier.width(NuvioTheme.spacing.xl))
        CalendarDayPanel(
            date = focusedDay,
            today = today,
            rows = dayRows,
            formats = formats,
            performance = performance,
            firstRequester = dayListRequester,
            modifier = Modifier.weight(NUVIO_C_MONTH_LIST_WEIGHT).fillMaxHeight()
                .padding(bottom = if (com.nuvio.tv.NuvioCFeatures.CALENDAR_MONTH_FILL) 12.dp else NuvioTheme.spacing.xxl)
                .onFocusChanged { nuvioCInDayList = it.hasFocus }, // [fork] calendar_month_wide + round 32
            onFocused = { viewModel.onRowFocused(it, fromList = false) },
            onOpen = onOpen,
            onOptions = onOptions
        )
    }
}

@Composable
private fun CalendarMonthCell(
    date: LocalDate,
    inMonth: Boolean,
    today: Boolean,
    focused: Boolean,
    selected: Boolean,
    mosaic: CalendarMosaic,
    performance: Boolean,
    modifier: Modifier
) {
    val v2 = LocalV2Appearance.current != null
    val shape = RoundedCornerShape(NuvioTheme.radii.sm)
    if (!inMonth && !nuvioCMonthShowsOtherMonths) { Box(modifier); return } // [fork] calendar_month_wide: only this month's days
    // [fork] round 78 MONTH_MOTION_78: official's focus grow (6%) and the selected day's soft outline while focus is
    // in the day panel; the focused cell sits above its neighbours so the grown edge is never covered.
    val nuvioCMotion = com.nuvio.tv.NuvioCFeatures.MONTH_MOTION_78
    val nuvioCScale by androidx.compose.animation.core.animateFloatAsState(
        targetValue = if (nuvioCMotion && focused) 1.06f else 1f,
        animationSpec = com.nuvio.tv.ui.theme.NuvioMotion.focusTween(),
        label = "nuvioCMonthCellScale"
    )
    val nuvioCOutline = NuvioTheme.focusRing.solidColor.copy(alpha = 0.7f)
    Box(modifier.zIndex(if (nuvioCMotion && focused) 1f else 0f).padding(NuvioTheme.spacing.xxs)) {
        Box(
            Modifier
                .fillMaxSize()
                .graphicsLayer { scaleX = nuvioCScale; scaleY = nuvioCScale }
                .then(if (nuvioCMotion && selected && !focused) Modifier.border(1.5.dp, nuvioCOutline, shape) else Modifier)
                .nuvioV2Focus(focused, shape, stationary = true)
                .then(
                    when {
                        v2 && focused -> Modifier.nuvioGlass(GlassRole.CONTROL, focused = true, shape = shape)
                        focused -> Modifier.border(NuvioTheme.focusRing.border(NuvioTheme.spacing.xxs), shape)
                        else -> Modifier
                    }
                )
                .clip(shape)
                .background(
                    when {
                        selected && !focused -> NuvioTheme.colors.FocusBackground.copy(alpha = .5f)
                        inMonth -> NuvioTheme.colors.BackgroundCard.copy(alpha = .35f)
                        else -> Color.Transparent
                    }
                )
        ) {
            if (com.nuvio.tv.NuvioCFeatures.CALENDAR_MONTH_PR4945) { // [fork] round 71: day cell posters like upstream PR #4945
                if (mosaic.layout != CalendarMosaicLayout.NONE) NuvioCPosterRow71(mosaic, Modifier.align(Alignment.BottomStart).padding(NuvioTheme.spacing.xs).alpha(if (inMonth) 1f else 0.4f))
            } else if (com.nuvio.tv.NuvioCFeatures.CALENDAR_MONTH_POSTERS) { // [fork] round 70: poster stacks, clear of the date
                if (mosaic.layout != CalendarMosaicLayout.NONE) NuvioCPosterStack70(mosaic, Modifier.fillMaxSize().alpha(if (inMonth) 1f else 0.45f))
            } else if (inMonth || mosaic.layout != CalendarMosaicLayout.NONE) {
                CalendarMosaicArt(mosaic, performance, Modifier.fillMaxSize().alpha(if (inMonth) 1f else 0.45f))
            }
            val number = date.dayOfMonth.toString()
            Box(
                Modifier
                    .padding(NuvioTheme.spacing.xxs)
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(
                        when {
                            today -> NuvioTheme.colors.Secondary
                            mosaic.layout != CalendarMosaicLayout.NONE -> Color.Black.copy(alpha = 0.55f)
                            else -> Color.Transparent
                        }
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = number,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = if (today) FontWeight.Bold else FontWeight.SemiBold,
                    color = when {
                        today -> NuvioTheme.colors.OnSecondary
                        inMonth -> NuvioTheme.colors.TextPrimary
                        else -> NuvioTheme.colors.TextDisabled
                    }
                )
            }
        }
    }
}

/**
 * [fork] round 71 CALENDAR_MONTH_PR4945 (board C1): upstream PR #4945's day cell artwork. Up to three posters
 * (16 x 24 dp, each 11 dp right of the one before, 1 dp page-colour outline) at the bottom left, "+N" as text after
 * them. Decoded at their small size.
 */
@Composable
private fun NuvioCPosterRow71(mosaic: CalendarMosaic, modifier: Modifier) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val density = androidx.compose.ui.platform.LocalDensity.current
    val w = 16.dp; val h = 24.dp; val step = 11.dp
    val wPx = with(density) { w.roundToPx() }; val hPx = with(density) { h.roundToPx() }
    val (shownCount, more) = com.nuvio.tv.core.nuvioc.NuvioCRound71Rules.cellPosters(mosaic.tiles.size + mosaic.more)
    val shown = mosaic.tiles.take(shownCount)
    val shape = RoundedCornerShape(3.dp)
    val outline = NuvioTheme.colors.Background
    androidx.compose.foundation.layout.Row(modifier, verticalAlignment = Alignment.Bottom) {
        Box(Modifier.width(w + step * (shown.size - 1).coerceAtLeast(0)).height(h)) {
            shown.forEachIndexed { i, row ->
                Box(
                    Modifier.offset(x = step * i).size(w, h).clip(shape)
                        .background(NuvioTheme.colors.SurfaceVariant).border(1.dp, outline, shape)
                ) {
                    val url = row.poster
                    var nuvioCFailed by remember(url) { mutableStateOf(false) } // [fork] round 78 ART_FALLBACK_78
                    if (com.nuvio.tv.NuvioCFeatures.ART_FALLBACK_78 && (url.isNullOrBlank() || nuvioCFailed)) NuvioCPosterTile78(row.name)
                    else if (url != null) coil3.compose.AsyncImage(
                        model = remember(url, wPx, hPx) { coil3.request.ImageRequest.Builder(context).data(url).size(wPx, hPx).build() },
                        contentDescription = null,
                        contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                        onError = { nuvioCFailed = true },
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }
        if (more > 0) Text(
            "+$more", style = MaterialTheme.typography.labelSmall, color = NuvioTheme.colors.TextSecondary,
            modifier = Modifier.padding(start = NuvioTheme.spacing.xxs)
        )
    }
}

/**
 * [fork] round 70 CALENDAR_MONTH_POSTERS (board 7): up to three small posters (26 x 39 dp) fanned from the cell's
 * bottom right, "+N" on the front one for the rest; they never touch the date (NuvioCRound70Rules.posterStack decides
 * sizes and places). Decoded at their small size.
 */
@Composable
private fun NuvioCPosterStack70(mosaic: CalendarMosaic, modifier: Modifier) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val density = androidx.compose.ui.platform.LocalDensity.current
    val count = mosaic.tiles.size + mosaic.more
    // the date circle: 22 dp plus its padding
    val dateBox = 22f + NuvioTheme.spacing.xxs.value * 2
    androidx.compose.foundation.layout.BoxWithConstraints(modifier) {
        val stack = remember(maxWidth, maxHeight, count) { com.nuvio.tv.core.nuvioc.NuvioCRound70Rules.posterStack(maxWidth.value, maxHeight.value, count, date = dateBox) }
        val rows = mosaic.tiles
        stack.posters.forEachIndexed { i, b ->
            // back to front: the front (last) poster is the day's first title
            val row = rows.getOrNull(stack.posters.size - 1 - i) ?: return@forEachIndexed
            Box(
                Modifier
                    .offset(b.x.dp, b.y.dp)
                    .size(b.w.dp, b.h.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(Color(0xFF222226))
                    .border(0.5.dp, Color.Black.copy(alpha = 0.5f), RoundedCornerShape(3.dp))
            ) {
                val url = row.poster
                if (com.nuvio.tv.NuvioCFeatures.ART_FALLBACK_78 && url.isNullOrBlank()) NuvioCPosterTile78(row.name) // [fork] round 78
                else if (url != null) coil3.compose.AsyncImage(
                    model = coil3.request.ImageRequest.Builder(context).data(url)
                        .size(with(density) { b.w.dp.roundToPx() }, with(density) { b.h.dp.roundToPx() }).build(),
                    contentDescription = row.name,
                    contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
        stack.moreAt?.takeIf { stack.more > 0 }?.let { b ->
            val tag = minOf(b.h, 14f)
            Box(Modifier.offset(b.x.dp, (b.y + b.h - tag).dp).size(b.w.dp, tag.dp).clip(RoundedCornerShape(bottomStart = 3.dp, bottomEnd = 3.dp)).background(Color.Black.copy(alpha = 0.72f)), contentAlignment = Alignment.Center) {
                Text("+${stack.more}", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, lineHeight = 11.sp), fontWeight = FontWeight.Bold, color = Color.White, maxLines = 1)
            }
        }
    }
}

/** One title fills the day, two share it side by side, three or four make a 2 x 2 grid with "+N" for the rest. */
@Composable
private fun CalendarMosaicArt(mosaic: CalendarMosaic, performance: Boolean, modifier: Modifier) {
    if (mosaic.layout == CalendarMosaicLayout.NONE) return
    val more = if (performance) mosaic.more + mosaic.tiles.size - 1 else mosaic.more
    val layout = if (performance) CalendarMosaicLayout.FULL else mosaic.layout
    Box(modifier) {
        when (layout) {
            CalendarMosaicLayout.FULL -> CalendarMosaicTile(mosaic.tiles.first(), 18.dp, Modifier.fillMaxSize())
            CalendarMosaicLayout.SPLIT -> Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(1.dp)) {
                mosaic.tiles.forEach { CalendarMosaicTile(it, 11.dp, Modifier.weight(1f).fillMaxHeight()) }
            }
            else -> Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                listOf(0, 2).forEach { start ->
                    Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(1.dp)) {
                        for (index in start until start + 2) {
                            val tile = mosaic.tiles.getOrNull(index)
                            val cell = Modifier.weight(1f).fillMaxHeight()
                            when {
                                tile != null -> CalendarMosaicTile(tile, 9.dp, cell)
                                index == 3 && mosaic.more > 0 -> CalendarMoreTile(mosaic.more, cell)
                                else -> Spacer(cell)
                            }
                        }
                    }
                }
            }
        }
        if (performance && more > 0) {
            Text(
                text = stringResource(R.string.calendar_month_more, more),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(NuvioTheme.spacing.xxs)
                    .clip(RoundedCornerShape(NuvioTheme.radii.sm))
                    .background(Color.Black.copy(alpha = 0.55f))
                    .padding(horizontal = NuvioTheme.spacing.xs)
            )
        }
    }
}

@Composable
private fun CalendarMosaicTile(row: CalendarRow, logoHeight: Dp, modifier: Modifier) {
    Box(modifier) {
        CalendarArtImage(url = row.backdrop, fallback = row.poster, modifier = Modifier.fillMaxSize(), card = NuvioCCalendarCard(row.name, null, NuvioCCardSize.BARE))
        Box(Modifier.fillMaxSize().background(calendarArtScrim()))
        if (!row.logo.isNullOrBlank() || logoHeight >= 18.dp) {
            CalendarLogo(
                logo = row.logo,
                name = row.name,
                height = logoHeight,
                maxWidth = 160.dp,
                textStyle = MaterialTheme.typography.labelMedium,
                modifier = Modifier.align(Alignment.BottomStart).padding(horizontal = 3.dp, vertical = 2.dp)
            )
        }
    }
}

@Composable
private fun CalendarMoreTile(more: Int, modifier: Modifier) {
    Box(modifier.background(NuvioTheme.colors.BackgroundElevated), contentAlignment = Alignment.Center) {
        Text(
            text = stringResource(R.string.calendar_month_more, more),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = NuvioTheme.colors.TextPrimary
        )
    }
}

@Composable
private fun CalendarDayPanel(
    date: LocalDate,
    today: LocalDate,
    rows: List<CalendarRow>,
    formats: CalendarFormats,
    performance: Boolean,
    firstRequester: FocusRequester,
    modifier: Modifier,
    onFocused: (CalendarRow) -> Unit,
    onOpen: (CalendarRow) -> Unit,
    onOptions: (CalendarRow) -> Unit
) {
    val v2 = LocalV2Appearance.current != null
    val shape = RoundedCornerShape(if (v2) NuvioTheme.radii.xxl else NuvioTheme.radii.md)
    val content: @Composable () -> Unit = {
        Column(Modifier.fillMaxSize().padding(NuvioTheme.spacing.md)) {
            val day = formats.longDate(date)
            Text(
                text = if (date == today) stringResource(R.string.calendar_line_join, stringResource(R.string.calendar_section_today), day) else day,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = if (date == today) NuvioTheme.colors.Secondary else NuvioTheme.colors.TextPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(start = NuvioTheme.spacing.xs)
            )
            val summary = calendarDaySummary(rows)
            val counts = listOfNotNull(
                summary.episodes.takeIf { it > 0 }?.let { pluralStringResource(R.plurals.calendar_month_episodes, it, it) },
                summary.films.takeIf { it > 0 }?.let { pluralStringResource(R.plurals.calendar_month_films, it, it) }
            )
            Text(
                text = calendarJoinedNames(counts).ifEmpty { stringResource(R.string.calendar_month_day_empty) },
                style = MaterialTheme.typography.bodySmall,
                color = NuvioTheme.colors.TextSecondary,
                modifier = Modifier.padding(start = NuvioTheme.spacing.xs, bottom = NuvioTheme.spacing.sm)
            )
            LazyColumn(
                modifier = Modifier.nuvioCListGate(), // [fork] list_repeat_gate
                contentPadding = PaddingValues(NuvioTheme.spacing.xs),
                verticalArrangement = Arrangement.spacedBy(NuvioTheme.spacing.sm)
            ) {
                itemsIndexed(rows, key = { _, row -> row.key }) { index, row ->
                    CalendarDayPanelItem(
                        row = row,
                        big = index == 0,
                        formats = formats,
                        performance = performance,
                        focusRequester = if (index == 0) firstRequester else null,
                        onFocused = onFocused,
                        onOpen = onOpen,
                        onOptions = onOptions
                    )
                }
            }
        }
    }
    if (v2) NuvioGlassSurface(GlassRole.PANEL, modifier, shape = shape) { content() }
    else Box(modifier.clip(shape).background(NuvioTheme.colors.BackgroundCard)) { content() }
}

/** The day's first title as a large picture, the rest as a small picture with name, episode, time and network. */
@Composable
private fun CalendarDayPanelItem(
    row: CalendarRow,
    big: Boolean,
    formats: CalendarFormats,
    performance: Boolean,
    focusRequester: FocusRequester?,
    onFocused: (CalendarRow) -> Unit,
    onOpen: (CalendarRow) -> Unit,
    onOptions: (CalendarRow) -> Unit
) {
    val v2 = LocalV2Appearance.current != null
    val shape = RoundedCornerShape(if (v2) NuvioTheme.radii.lg else NuvioTheme.radii.md)
    val press = remember { CalendarPress() }
    val code = if (row.kind == CalendarRowKind.EPISODE && row.season != null && row.episode != null) {
        stringResource(R.string.calendar_episode_code, row.season, row.episode)
    } else null
    val cardModifier = Modifier
        .then(if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier)
        .calendarOptionsKeys(press) { onOptions(row) }
    val details = listOfNotNull(row.time?.let(formats::time)?.let { if (row.timeEstimated) "~$it" else it }, row.network) // [fork] round 52: estimate marked
    val marquee = com.nuvio.tv.NuvioCFeatures.CALENDAR_DAY_MARQUEE // [fork] round 33
    var bigFocused by remember { mutableStateOf(false) }
    if (big) {
        Column {
            CalendarFocusCard(
                onClick = { press.click { onOpen(row) } },
                shape = shape,
                performance = performance,
                focusedScale = 1.02f,
                modifier = cardModifier.fillMaxWidth().aspectRatio(16f / 9f),
                onFocus = { bigFocused = it; if (it) onFocused(row) }
            ) {
                CalendarArtTile(row, code, row.time, showLabel = true, logoHeight = 30.dp, modifier = Modifier.fillMaxSize().clip(shape), formats = formats)
            }
            Spacer(Modifier.height(NuvioTheme.spacing.xs))
            if (marquee) {
                com.nuvio.tv.ui.components.NuvioCTurnMarquee(
                    first = com.nuvio.tv.ui.components.NuvioCMarqueeSpec(
                        calendarRowLine(row),
                        MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        NuvioTheme.colors.TextPrimary
                    ),
                    second = details.takeIf { it.isNotEmpty() }?.let {
                        com.nuvio.tv.ui.components.NuvioCMarqueeSpec(it.joinToString(" · "), MaterialTheme.typography.bodySmall, NuvioTheme.colors.TextSecondary)
                    },
                    focused = bigFocused
                )
                return@Column
            }
            Text(
                text = calendarRowLine(row),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = NuvioTheme.colors.TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (details.isNotEmpty()) {
                Text(
                    text = details.joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall,
                    color = NuvioTheme.colors.TextSecondary,
                    maxLines = 1
                )
            }
        }
        return
    }
    CalendarFocusCard(
        onClick = { press.click { onOpen(row) } },
        shape = shape,
        performance = performance,
        focusedScale = 1.02f,
        modifier = cardModifier.fillMaxWidth(),
        onFocus = { if (it) onFocused(row) }
    ) { focused ->
        Row(
            Modifier
                .fillMaxWidth()
                .then(if (v2 && focused) Modifier.nuvioGlass(GlassRole.CONTROL, focused = true, shape = shape) else Modifier)
                .background(if (!v2 && focused) NuvioTheme.colors.FocusBackground else Color.Transparent)
                .padding(NuvioTheme.spacing.xxs),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(Modifier.size(100.dp, 56.dp).clip(RoundedCornerShape(NuvioTheme.radii.sm))) {
                var thumbNoArt by remember(row.key) { mutableStateOf(false) } // [fork] round 33
                CalendarArtImage(
                    url = row.backdrop, fallback = row.poster, modifier = Modifier.fillMaxSize(),
                    card = NuvioCCalendarCard(row.name, row.network, NuvioCCardSize.THUMB),
                    onNoArt = { thumbNoArt = it }
                )
                if (!row.logo.isNullOrBlank() && !(com.nuvio.tv.NuvioCFeatures.CALENDAR_NO_ART_CARD && thumbNoArt)) {
                    Box(Modifier.fillMaxSize().background(calendarArtScrim()))
                    CalendarLogo(
                        logo = row.logo,
                        name = row.name,
                        height = 16.dp,
                        maxWidth = 80.dp,
                        textStyle = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.align(Alignment.BottomStart).padding(4.dp)
                    )
                }
            }
            Spacer(Modifier.width(NuvioTheme.spacing.sm))
            if (marquee) {
                com.nuvio.tv.ui.components.NuvioCTurnMarquee(
                    first = com.nuvio.tv.ui.components.NuvioCMarqueeSpec(
                        row.name ?: stringResource(R.string.calendar_unknown_title),
                        MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        NuvioTheme.colors.TextPrimary
                    ),
                    second = com.nuvio.tv.ui.components.NuvioCMarqueeSpec(
                        (listOfNotNull(code ?: calendarRowLine(row).takeIf { it.isNotEmpty() }) + details).joinToString(" · "),
                        MaterialTheme.typography.bodySmall,
                        NuvioTheme.colors.TextSecondary
                    ),
                    focused = focused,
                    modifier = Modifier.weight(1f).alpha(if (row.dimmed) 0.6f else 1f)
                )
            } else Column(Modifier.weight(1f).alpha(if (row.dimmed) 0.6f else 1f)) {
                Text(
                    text = row.name ?: stringResource(R.string.calendar_unknown_title),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = NuvioTheme.colors.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = (listOfNotNull(code ?: calendarRowLine(row).takeIf { it.isNotEmpty() }) + details).joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall,
                    color = NuvioTheme.colors.TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
