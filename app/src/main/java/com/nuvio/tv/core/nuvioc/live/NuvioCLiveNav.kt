package com.nuvio.tv.core.nuvioc.live

import com.nuvio.tv.core.nuvioc.NuvioCRound125Rules

// [fork] Nuvio C round 111 LIVE_TV_111: where the highlight is on the Live TV page and where each key takes it, as plain rules
// (unit-tested). One place holds the whole page's focus, so it can't get lost, and a held key stops at every edge.

object NuvioCLiveNav {
    /** Read by [SPLIT], so it stands first. */
    private val GRID0 = com.nuvio.tv.NuvioCFeatures.SPORTS_GRID_118 && com.nuvio.tv.NuvioCFeatures.LIVE_LOOK_114 &&
        com.nuvio.tv.NuvioCFeatures.SPORTS_MATCH_131 && com.nuvio.tv.NuvioCFeatures.SPORTS_PARTS_125
    enum class Zone { HEAD, PICK, GROUPS, LIST, PANEL, DAYS, LIVE, LATER }

    /** The tabs, by their place from the left (round 126 LIVE_SPORTS_FIRST_126: Sports first). */
    private val FIRST = if (com.nuvio.tv.NuvioCFeatures.LIVE_SPORTS_FIRST_126) 1 else 0
    val CHANNELS = FIRST
    val GUIDE = FIRST + 1
    val SPORTS = if (FIRST == 1) 0 else 2
    /** Their names, in that order. */
    val TABS = listOf(CHANNELS to "Channels", GUIDE to "Guide", SPORTS to "Sports").sortedBy { it.first }.map { it.second }
    /**
     * Round 132 LIVE_SPLIT_132: no tabs. Sports is a page of its own in the sidebar; Channels and Guide are one page, and [VIEW],
     * the first button of its top line, changes from one to the other with OK. Passing over the line changes nothing.
     */
    val SPLIT = GRID0 && com.nuvio.tv.NuvioCFeatures.LIVE_SPLIT_132 && !com.nuvio.tv.NuvioCFeatures.LIVE_TABS_133
    /** Round 133 LIVE_TABS_133: one page with the tabs Sports, Channels, Guide again; passing over them changes nothing, OK does. */
    val OK_TABS = GRID0 && com.nuvio.tv.NuvioCFeatures.LIVE_TABS_133
    private const val LAST_TAB = 2
    const val VIEW = 2
    const val MULTI = 3 // round 116: a button beside Search, no longer a tab; opens on OK only
    const val SEARCH = 4
    const val HEADS = 5 // three tabs, Multiview, Search
    /** Round 116 LIVE_PLAYLISTS_116: the playlist button ([Zone.PICK]) stands over the groups. */
    val PICKS = com.nuvio.tv.NuvioCFeatures.LIVE_PLAYLISTS_116 && com.nuvio.tv.NuvioCFeatures.LIVE_LOOK_114
    private const val AWAY_FROM = 3 // rows down when the tabs step aside
    /** Sports' day pills: round 114 LIVE_LOOK_114 today and the 14 days after it, else three. Then My teams and Hide scores. */
    val DAY_PILLS = if (com.nuvio.tv.NuvioCFeatures.LIVE_LOOK_114) 15 else 3
    val MINE = DAY_PILLS
    /** Round 118 SPORTS_GRID_118: one Day button and one Filter button, then every game of the day in one grid ([Zone.LATER]). */
    val GRID = com.nuvio.tv.NuvioCFeatures.SPORTS_GRID_118 && com.nuvio.tv.NuvioCFeatures.LIVE_LOOK_114
    const val DAY = 0
    const val FILTER = 1
    val DAYS = if (GRID) 2 else DAY_PILLS + 2
    /** Games side by side. */
    /** Round 131 SPORTS_MATCH_131: Day and Filter stand in the line of the tabs, between them and Multiview. */
    val MATCH = GRID && com.nuvio.tv.NuvioCFeatures.SPORTS_MATCH_131 && com.nuvio.tv.NuvioCFeatures.SPORTS_PARTS_125
    val ACROSS = if (!GRID) 2 else if (MATCH) 4 else if (com.nuvio.tv.NuvioCFeatures.SPORTS_CARDS_119) 3 else 4

    data class Pos(
        val tab: Int = CHANNELS, val zone: Zone = Zone.LIST, val head: Int = tab, val group: Int = 0, val row: Int = 0,
        /** The Guide's time under the highlight, and the first time shown. */
        val time: Long = 0, val from: Long = 0,
        val pill: Int = 0, val live: Int = 0, val later: Int = 0,
        /** Round 112: the tabs have made room for the list. */
        val away: Boolean = false
    )

    /** [lines]: how many games each row holds (round 125 SPORTS_PARTS_125: every part starts a new row); null = [ACROSS] in all but the last. */
    class Page(val groups: Int, val rows: Int, val live: Int, val later: Int, val now: Long, val span: Long, val programs: (Int) -> List<LiveProgram>) {
        var lines: List<Int>? = null
    }

    /** The new place; the same one = a hard stop; null = not handled here, so the sidebar opens. */
    fun move(p: Pos, page: Page, dx: Int, dy: Int, held: Boolean): Pos? = step(p, page, dx, dy, held)?.let { if (it == p) p else settle(it) }

    /** The tabs go once the list is [AWAY_FROM] rows down, and come back at its top or when the highlight goes to them. */
    fun settle(p: Pos): Pos = p.copy(away = when {
        p.zone == Zone.LIST && p.row >= AWAY_FROM -> true
        p.zone == Zone.LIST && p.row == 0 -> false
        p.zone == Zone.LIST || p.zone == Zone.GROUPS || p.zone == Zone.PANEL || p.zone == Zone.PICK -> p.away
        else -> false
    })

    private fun step(p: Pos, page: Page, dx: Int, dy: Int, held: Boolean): Pos? = when (p.zone) {
        Zone.HEAD -> when {
            dx < 0 && (p.head == 0 || SPLIT && p.tab != SPORTS && p.head <= VIEW) -> if (held) p else null
            MATCH && p.tab == SPORTS && dx < 0 && p.head == MULTI -> p.copy(zone = Zone.DAYS, pill = FILTER) // round 131
            OK_TABS && MATCH && p.tab == SPORTS && dx > 0 && p.head == LAST_TAB -> p.copy(zone = Zone.DAYS, pill = DAY)
            OK_TABS && dx != 0 -> p.copy(head = (p.head + dx).coerceIn(0, HEADS - 1))
            SPLIT && dx != 0 -> p.copy(head = (p.head + dx).coerceIn(if (p.tab == SPORTS) MULTI else VIEW, HEADS - 1))
            dx != 0 -> (p.head + dx).coerceIn(0, HEADS - 1).let { h -> if (h < MULTI && h != p.tab) open(p.copy(head = h), h, page).copy(zone = Zone.HEAD, head = h) else p.copy(head = h) }
            dy > 0 -> enter(p, page)
            else -> p
        }
        Zone.PICK -> when {
            dx < 0 -> if (held) p else null
            dx > 0 -> if (page.rows > 0) p.copy(zone = Zone.LIST) else p
            dy < 0 -> if (held) p else up(p)
            else -> p.copy(zone = if (p.tab == GUIDE) Zone.PANEL else Zone.GROUPS)
        }
        Zone.GROUPS -> when {
            dx < 0 -> if (held) p else null
            dx > 0 -> if (page.rows > 0) p.copy(zone = Zone.LIST) else p
            dy < 0 && p.group == 0 -> if (held) p else if (PICKS) p.copy(zone = Zone.PICK) else up(p)
            else -> toGroup(p, dy, page)
        }
        Zone.PANEL -> when {
            dx < 0 -> if (held) p else null
            dx > 0 -> if (page.rows > 0) p.copy(zone = Zone.LIST) else p
            dy < 0 && p.group == 0 && PICKS -> if (held) p else p.copy(zone = Zone.PICK)
            else -> toGroup(p, dy, page)
        }
        Zone.LIST -> if (p.tab == GUIDE) guide(p, page, dx, dy, held) else when {
            dx < 0 -> if (held) p else p.copy(zone = Zone.GROUPS)
            dy < 0 && p.row == 0 -> if (held) p else up(p)
            dy != 0 -> p.copy(row = (p.row + dy).coerceIn(0, maxOf(0, page.rows - 1)))
            else -> p
        }
        // round 129 LIVE_GUIDE_DAY_129: the Guide's one button, between the tabs and its first line
        Zone.DAYS -> if (p.tab == GUIDE) when {
            dx < 0 -> if (held) p else p.copy(zone = Zone.PANEL)
            dx > 0 -> p
            dy < 0 -> if (held) p else up(p)
            else -> if (page.rows > 0) p.copy(zone = Zone.LIST) else p
        } else when {
            // round 131: one line with the tabs: Left goes to Sports, Right to Multiview, and nothing is above
            MATCH && dx < 0 && p.pill == 0 -> if (held) p else if (SPLIT) null else if (OK_TABS) p.copy(zone = Zone.HEAD, head = LAST_TAB) else up(p)
            MATCH && dx > 0 && p.pill == FILTER -> if (held) p else p.copy(zone = Zone.HEAD, head = MULTI)
            MATCH && dy < 0 -> p
            dx < 0 && p.pill == 0 -> if (held) p else null
            dx != 0 -> p.copy(pill = (p.pill + dx).coerceIn(0, DAYS - 1))
            dy < 0 -> if (held) p else up(p)
            else -> below(p, page)
        }
        Zone.LIVE -> when {
            dx < 0 && p.live == 0 -> if (held) p else null
            dx != 0 -> p.copy(live = (p.live + dx).coerceIn(0, maxOf(0, page.live - 1)))
            dy < 0 -> p.copy(zone = Zone.DAYS)
            page.later > 0 -> p.copy(zone = Zone.LATER, later = 0)
            else -> p
        }
        Zone.LATER -> if (page.lines != null) inParts(p, page.lines.orEmpty(), dx, dy, held) else when {
            dx < 0 && p.later % ACROSS == 0 -> if (held) p else null
            dx < 0 -> p.copy(later = p.later - 1)
            dx > 0 -> if (p.later % ACROSS < ACROSS - 1 && p.later + 1 < page.later) p.copy(later = p.later + 1) else p
            dy < 0 && p.later < ACROSS -> if (held && page.live == 0) p else p.copy(zone = if (page.live > 0) Zone.LIVE else Zone.DAYS)
            dy < 0 -> p.copy(later = p.later - ACROSS)
            p.later + ACROSS < page.later -> p.copy(later = p.later + ACROSS)
            // the last line may be shorter: Down from past its end still reaches its last game
            p.later / ACROSS < (page.later - 1) / ACROSS -> p.copy(later = page.later - 1)
            else -> p
        }
    }

    /** Sports in parts: a row can be short in the middle of the page. */
    private fun inParts(p: Pos, lines: List<Int>, dx: Int, dy: Int, held: Boolean): Pos? {
        val (row, col) = NuvioCRound125Rules.place(lines, p.later)
        return when {
            dx < 0 && col == 0 -> if (held) p else null
            dx < 0 -> p.copy(later = p.later - 1)
            dx > 0 -> if (col + 1 < (lines.getOrNull(row) ?: 0)) p.copy(later = p.later + 1) else p
            dy < 0 && row == 0 -> if (held) p else p.copy(zone = Zone.DAYS)
            else -> NuvioCRound125Rules.beside(lines, p.later, dy)?.let { p.copy(later = it) } ?: p
        }
    }

    private fun up(p: Pos) = p.copy(zone = Zone.HEAD, head = if (!SPLIT) p.tab else if (p.tab == SPORTS) MULTI else VIEW)
    private fun toGroup(p: Pos, dy: Int, page: Page): Pos = (p.group + dy).coerceIn(0, maxOf(0, page.groups - 1)).let { if (it == p.group) p else p.copy(group = it, row = 0) }

    private fun below(p: Pos, page: Page) = when { page.live > 0 -> p.copy(zone = Zone.LIVE); page.later > 0 -> p.copy(zone = Zone.LATER); else -> p }

    /** Into the page from the tabs: back to the exact row that was left. */
    fun enter(p: Pos, page: Page): Pos = when (p.tab) {
        // round 125 LIVE_TABS_125: from the tab to the group being shown, not into the middle of its channels
        CHANNELS -> p.copy(zone = if (page.rows > 0 && !(com.nuvio.tv.NuvioCFeatures.LIVE_TABS_125 && p.zone == Zone.HEAD)) Zone.LIST else Zone.GROUPS)
        GUIDE -> p.copy(zone = if (page.rows > 0) Zone.LIST else Zone.PANEL)
        else -> below(if (com.nuvio.tv.NuvioCFeatures.LIVE_TABS_125 && p.zone == Zone.HEAD) p.copy(live = 0, later = 0) else p, page).let { if (it.zone == p.zone) p.copy(zone = Zone.DAYS) else it }
    }

    /** Opens a tab; the Guide starts at now. */
    fun open(p: Pos, tab: Int, page: Page): Pos {
        val fresh = if (tab == GUIDE) p.copy(time = page.now, from = NuvioCLiveRules.floor(page.now)) else p
        return enter(fresh.copy(tab = tab, head = tab), page)
    }

    private fun guide(p: Pos, page: Page, dx: Int, dy: Int, held: Boolean): Pos {
        if (dy < 0 && p.row == 0) return if (held) p else if (com.nuvio.tv.NuvioCFeatures.LIVE_GUIDE_DAY_129) p.copy(zone = Zone.DAYS, pill = 0) else up(p)
        if (dy != 0) return p.copy(row = (p.row + dy).coerceIn(0, maxOf(0, page.rows - 1)))
        val floor = NuvioCLiveRules.floor(page.now)
        val t = NuvioCLiveRules.step(page.programs(p.row), p.time, dx > 0, page.now, floor)
            ?: return if (dx > 0 || held) p else p.copy(zone = Zone.PANEL)
        return p.copy(time = t, from = NuvioCLiveRules.window(p.from, t, floor, page.span))
    }

    /** Round 132: what Back does before it leaves the page: the top of the list, or the first game. Null = nothing left to go back to. */
    fun back(p: Pos, page: Page): Pos? = when (p.zone) {
        Zone.LIST -> if (p.row > 0) settle(p.copy(row = 0)) else null
        Zone.PANEL -> if (page.rows > 0) settle(p.copy(zone = Zone.LIST)) else null
        Zone.LATER -> if (p.later > 0) p.copy(later = 0) else null
        else -> null
    }

    /** Keeps the place valid when lists shrink or grow under it. */
    fun fit(p: Pos, page: Page): Pos {
        val q = p.copy(
            group = p.group.coerceIn(0, maxOf(0, page.groups - 1)), row = p.row.coerceIn(0, maxOf(0, page.rows - 1)),
            live = p.live.coerceIn(0, maxOf(0, page.live - 1)), later = p.later.coerceIn(0, maxOf(0, page.later - 1))
        )
        return when {
            q.zone == Zone.LIST && page.rows == 0 -> q.copy(zone = if (q.tab == GUIDE) Zone.PANEL else Zone.GROUPS)
            q.zone == Zone.LIVE && page.live == 0 -> q.copy(zone = if (page.later > 0) Zone.LATER else Zone.DAYS)
            q.zone == Zone.LATER && page.later == 0 -> q.copy(zone = if (page.live > 0) Zone.LIVE else Zone.DAYS)
            else -> q
        }
    }

    // ---- Multiview ----

    /** How the pictures share the screen: all alike, or one large with the rest beside it or under it. */
    enum class Layout(val label: String) { SAME("Same size"), BIG("One big"), BELOW("Two below") }

    /** The ones that make sense for [n] pictures. */
    fun layouts(n: Int): List<Layout> = if (n <= 2) listOf(Layout.SAME, Layout.BIG) else listOf(Layout.BIG, Layout.SAME, Layout.BELOW)
    fun usual(n: Int): Layout = if (n == 3) Layout.BIG else Layout.SAME
    fun name(l: Layout, n: Int): String = if (l == Layout.BELOW && n == 4) "Three below" else l.label

    private fun row(n: Int, w: Int, h: Int, y: Int, gap: Int = 4): List<IntArray> { val x = (960 - n * w - (n - 1) * gap) / 2; return List(n) { intArrayOf(x + it * (w + gap), y, w, h) } }
    private fun column(n: Int, w: Int, h: Int, x: Int, y: Int, gap: Int): List<IntArray> = List(n) { intArrayOf(x, y + it * (h + gap), w, h) }

    /** Pictures as left, top, width, height on a 960 x 540 screen. The first is the big one. */
    fun layout(n: Int, kind: Layout): List<IntArray> {
        val rest = n - 1
        return when (kind) {
            Layout.SAME -> when {
                n <= 2 -> row(2, 478, 270, 135)
                n == 3 -> row(3, 317, 178, 181)
                else -> listOf(intArrayOf(0, 0, 478, 268), intArrayOf(482, 0, 478, 268), intArrayOf(0, 272, 478, 268), intArrayOf(482, 272, 478, 268))
            }
            Layout.BIG -> when {
                n <= 2 -> listOf(intArrayOf(0, 73, 700, 394), intArrayOf(704, 73, 256, 144))
                n == 3 -> listOf(intArrayOf(0, 88, 638, 363)) + column(2, 318, 180, 642, 88, 4)
                else -> listOf(intArrayOf(0, 73, 700, 394)) + column(3, 256, 144, 704, 50, 4)
            }
            Layout.BELOW -> if (n <= 3) listOf(intArrayOf(160, 0, 640, 360)) + row(rest, 313, 176, 364) else listOf(intArrayOf(120, 0, 720, 405)) + row(rest, 233, 131, 409)
        }
    }

    /** The picture a key leads to: the nearest one on that side, else the same. */
    fun pane(n: Int, f: Int, dx: Int, dy: Int, kind: Layout): Int {
        val b = layout(n, kind)
        fun x(i: Int) = b[i][0] + b[i][2] / 2
        fun y(i: Int) = b[i][1] + b[i][3] / 2
        if (f !in b.indices) return 0
        return b.indices.filter { it != f && dx * (x(it) - x(f)) + dy * (y(it) - y(f)) > 8 }
            .minByOrNull { val ahead = dx * (x(it) - x(f)) + dy * (y(it) - y(f)); val aside = kotlin.math.abs(dy * (x(it) - x(f))) + kotlin.math.abs(dx * (y(it) - y(f))); ahead + 2 * aside } ?: f
    }
}
