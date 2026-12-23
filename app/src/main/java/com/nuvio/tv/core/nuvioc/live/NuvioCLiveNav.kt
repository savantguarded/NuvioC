package com.nuvio.tv.core.nuvioc.live

// [fork] Nuvio C round 111 LIVE_TV_111: where the highlight is on the Live TV page and where each key takes it, as plain rules
// (unit-tested). One place holds the whole page's focus, so it can't get lost, and a held key stops at every edge.

object NuvioCLiveNav {
    enum class Zone { HEAD, GROUPS, LIST, PANEL, DAYS, LIVE, LATER }

    const val CHANNELS = 0
    const val GUIDE = 1
    const val SPORTS = 2
    const val HEADS = 5 // three tabs, Multiview, Search
    const val DAYS = 5 // three days, My teams, Hide scores

    data class Pos(
        val tab: Int = CHANNELS, val zone: Zone = Zone.LIST, val head: Int = 0, val group: Int = 0, val row: Int = 0,
        /** The Guide's time under the highlight, and the first time shown. */
        val time: Long = 0, val from: Long = 0,
        val pill: Int = 0, val live: Int = 0, val later: Int = 0
    )

    class Page(val groups: Int, val rows: Int, val live: Int, val later: Int, val now: Long, val span: Long, val programs: (Int) -> List<LiveProgram>)

    /** The new place; the same one = a hard stop; null = not handled here, so the sidebar opens. */
    fun move(p: Pos, page: Page, dx: Int, dy: Int, held: Boolean): Pos? = when (p.zone) {
        Zone.HEAD -> when {
            dx < 0 && p.head == 0 -> if (held) p else null
            dx != 0 -> (p.head + dx).coerceIn(0, HEADS - 1).let { h -> if (h <= SPORTS && h != p.tab) open(p.copy(head = h), h, page).copy(zone = Zone.HEAD, head = h) else p.copy(head = h) }
            dy > 0 -> enter(p, page)
            else -> p
        }
        Zone.GROUPS -> when {
            dx < 0 -> if (held) p else null
            dx > 0 -> if (page.rows > 0) p.copy(zone = Zone.LIST) else p
            dy < 0 && p.group == 0 -> if (held) p else up(p)
            else -> toGroup(p, dy, page)
        }
        Zone.PANEL -> when {
            dx < 0 -> if (held) p else null
            dx > 0 -> if (page.rows > 0) p.copy(zone = Zone.LIST) else p
            else -> toGroup(p, dy, page)
        }
        Zone.LIST -> if (p.tab == GUIDE) guide(p, page, dx, dy, held) else when {
            dx < 0 -> if (held) p else p.copy(zone = Zone.GROUPS)
            dy < 0 && p.row == 0 -> if (held) p else up(p)
            dy != 0 -> p.copy(row = (p.row + dy).coerceIn(0, maxOf(0, page.rows - 1)))
            else -> p
        }
        Zone.DAYS -> when {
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
        Zone.LATER -> when {
            dx < 0 && p.later % 2 == 0 -> if (held) p else null
            dx < 0 -> p.copy(later = p.later - 1)
            dx > 0 -> if (p.later % 2 == 0 && p.later + 1 < page.later) p.copy(later = p.later + 1) else p
            dy < 0 && p.later < 2 -> if (held && page.live == 0) p else p.copy(zone = if (page.live > 0) Zone.LIVE else Zone.DAYS)
            dy < 0 -> p.copy(later = p.later - 2)
            p.later + 2 < page.later -> p.copy(later = p.later + 2)
            // an odd last game sits under the left column: Down from the right column still reaches it
            p.later % 2 == 1 && p.later + 1 < page.later -> p.copy(later = p.later + 1)
            else -> p
        }
    }

    private fun up(p: Pos) = p.copy(zone = Zone.HEAD, head = p.tab)
    private fun toGroup(p: Pos, dy: Int, page: Page): Pos = (p.group + dy).coerceIn(0, maxOf(0, page.groups - 1)).let { if (it == p.group) p else p.copy(group = it, row = 0) }

    private fun below(p: Pos, page: Page) = when { page.live > 0 -> p.copy(zone = Zone.LIVE); page.later > 0 -> p.copy(zone = Zone.LATER); else -> p }

    /** Into the page from the tabs: back to the exact row that was left. */
    fun enter(p: Pos, page: Page): Pos = when (p.tab) {
        CHANNELS -> p.copy(zone = if (page.rows > 0) Zone.LIST else Zone.GROUPS)
        GUIDE -> p.copy(zone = if (page.rows > 0) Zone.LIST else Zone.PANEL)
        else -> below(p, page).let { if (it == p) p.copy(zone = Zone.DAYS) else it }
    }

    /** Opens a tab; the Guide starts at now. */
    fun open(p: Pos, tab: Int, page: Page): Pos {
        val fresh = if (tab == GUIDE) p.copy(time = page.now, from = NuvioCLiveRules.floor(page.now)) else p
        return enter(fresh.copy(tab = tab, head = tab), page)
    }

    private fun guide(p: Pos, page: Page, dx: Int, dy: Int, held: Boolean): Pos {
        if (dy < 0 && p.row == 0) return if (held) p else up(p)
        if (dy != 0) return p.copy(row = (p.row + dy).coerceIn(0, maxOf(0, page.rows - 1)))
        val floor = NuvioCLiveRules.floor(page.now)
        val t = NuvioCLiveRules.step(page.programs(p.row), p.time, dx > 0, page.now, floor)
            ?: return if (dx > 0 || held) p else p.copy(zone = Zone.PANEL)
        return p.copy(time = t, from = NuvioCLiveRules.window(p.from, t, floor, page.span))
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

    /** Pictures as left, top, width, height on a 960 x 540 screen. [big] = one large and one small. */
    fun layout(n: Int, big: Boolean): List<IntArray> = when {
        n <= 2 && big -> listOf(intArrayOf(0, 73, 700, 394), intArrayOf(704, 73, 256, 144))
        n <= 2 -> listOf(intArrayOf(0, 135, 478, 270), intArrayOf(482, 135, 478, 270))
        n == 3 -> listOf(intArrayOf(0, 88, 638, 363), intArrayOf(642, 88, 318, 180), intArrayOf(642, 272, 318, 180))
        else -> listOf(intArrayOf(0, 0, 478, 268), intArrayOf(482, 0, 478, 268), intArrayOf(0, 272, 478, 268), intArrayOf(482, 272, 478, 268))
    }

    fun pane(n: Int, f: Int, dx: Int, dy: Int): Int = when {
        n <= 2 -> (f + dx).coerceIn(0, 1)
        n == 3 -> when { dx < 0 -> 0; dx > 0 && f == 0 -> 1; dy > 0 && f == 1 -> 2; dy < 0 && f == 2 -> 1; else -> f }
        dx != 0 -> if (dx > 0) f or 1 else f and 2
        else -> if (dy > 0) f or 2 else f and 1
    }
}
