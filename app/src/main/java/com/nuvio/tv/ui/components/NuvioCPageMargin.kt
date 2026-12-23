package com.nuvio.tv.ui.components

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.nuvio.tv.NuvioCFeatures
import com.nuvio.tv.ui.theme.NuvioTheme

// [fork] Nuvio C page margin (switch `page_margin_40`): 40 dp side margin (Apple TV uses about 40)
// instead of official's 52 dp on Home / collection folders and 48 dp on the details page (hero,
// tabs, every row). Rows still run to the right edge, so this only gives the content more room on
// the left. Switch off = official margins.

val NUVIO_C_PAGE_MARGIN: Dp = 40.dp

/** Home / collection folders: rows, row titles and the hero text (official 52 dp). */
val nuvioCHomeMargin: Dp get() = if (NuvioCFeatures.PAGE_MARGIN_40) NUVIO_C_PAGE_MARGIN else 52.dp

/** Details page side margin (official `spacing.xxxl`, 48 dp). */
val nuvioCDetailMargin: Dp
    get() = if (NuvioCFeatures.PAGE_MARGIN_40) NUVIO_C_PAGE_MARGIN else NuvioTheme.spacing.xxxl

// [fork] round 84b PAGE_MARGIN_84B: Activity and Calendar sit on Home's 40 dp line. Their lists keep 8 dp of focus room
// inside the page, so the page itself starts 8 dp earlier and the heading is pushed back onto the 40 dp line.

/** Activity / Calendar page start (round 84: 48 dp). */
val nuvioCListPageStart: Dp
    get() = if (NuvioCFeatures.PAGE_MARGIN_84B) NUVIO_C_PAGE_MARGIN - NuvioTheme.spacing.sm else NuvioTheme.spacing.xxxl

/** Activity / Calendar page end (round 84: 48 dp). */
val nuvioCListPageEnd: Dp
    get() = if (NuvioCFeatures.PAGE_MARGIN_84B) NUVIO_C_PAGE_MARGIN else NuvioTheme.spacing.xxxl

/** Pushes a heading (or a view without the list's focus room) back onto the 40 dp line. */
val nuvioCListHeadingInset: Dp
    get() = if (NuvioCFeatures.PAGE_MARGIN_84B) NuvioTheme.spacing.sm else 0.dp

// [fork] round 105 PAGE_MARGIN_105: the pages still on 48 dp (Library, collections, Cast, Explore, Search) join the same
// 40 dp line, so nothing shifts sideways when you move between a page and a title.

/** Side margin of Library, collections, Cast, Explore and Search (was 48 dp; Search's history was 52). */
val nuvioCPageSide105: Dp
    get() = if (NuvioCFeatures.PAGE_MARGIN_105) NUVIO_C_PAGE_MARGIN else NuvioTheme.spacing.xxxl

// [fork] round 107 PAGE_TITLE_LOOK_107: every page's title in one look: the 24 sp SemiBold heading, no extra letter spacing
// (Calendar and Activity had some), starting on the 40 dp line with its middle about 41 dp down (Add-ons and Service health
// started at 36 dp and sat lower).
val nuvioCPageTitleSpacing107: androidx.compose.ui.unit.TextUnit
    get() = if (NuvioCFeatures.PAGE_TITLE_LOOK_107) androidx.compose.ui.unit.TextUnit(0f, androidx.compose.ui.unit.TextUnitType.Sp) else androidx.compose.ui.unit.TextUnit(0.5f, androidx.compose.ui.unit.TextUnitType.Sp)
val nuvioCPageTitleSide107: Dp
    get() = if (NuvioCFeatures.PAGE_TITLE_LOOK_107) NUVIO_C_PAGE_MARGIN else 36.dp
val nuvioCPageTitleTop107: Dp
    get() = if (NuvioCFeatures.PAGE_TITLE_LOOK_107) 25.dp else 28.dp

/** [fork] round 106 PAGE_TITLES_106: true under the Modern sidebar, where Settings shows its own title beside the margin icon. */
val LocalNuvioCPageTitle106 = androidx.compose.runtime.staticCompositionLocalOf { false }
