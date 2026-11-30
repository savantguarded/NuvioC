package com.nuvio.tv.core.nuvioc.health

// [fork] Nuvio C round 69 HEALTH_V69 (board 4): Service Health shows only Working (green) or Down (red); TorBox's
// state comes from its own Better Stack status page; TVmaze is probed at a real API path. Pure, for tests.

object NuvioCHealth69 {
    /** TorBox's own status page (Better Stack JSON). Built in for TorBox only (Charles asked for it, round 69). */
    const val TORBOX_STATUS_URL = "https://status.torbox.app/index.json"
    /** TorBox's API root, checked by This TV when the status page can't be read. */
    const val TORBOX_API_PROBE = "https://api.torbox.app/"
    /** TVmaze: the root answers 302 to another host (refused by the health client), so it always read as down. */
    const val TVMAZE_PROBE = "https://api.tvmaze.com/shows/1"

    private val TORBOX_PARTS = listOf("api", "torrent", "usenet", "webdav")

    /**
     * Two states only. Working: it answered (rate-limited included) or its source says up. Down: trouble, maintenance,
     * no answer, blocked, down. Checking, Off and Not tracked stay as they are (grey, not counted).
     */
    fun binary(v: HealthVerdict): HealthVerdict = when (v) {
        HealthVerdict.WORKING, HealthVerdict.WORKING_SOURCE_DISAGREES, HealthVerdict.RATE_LIMITED -> HealthVerdict.WORKING
        HealthVerdict.CANT_REACH, HealthVerdict.BLOCKED, HealthVerdict.DOWN, HealthVerdict.TROUBLE, HealthVerdict.MAINTENANCE -> HealthVerdict.DOWN
        HealthVerdict.CHECKING, HealthVerdict.OFF, HealthVerdict.NOT_TRACKED -> v
    }

    /** The whole state made binary (every add-on and used service). */
    fun binary(s: HealthState): HealthState = s.copy(
        addons = s.addons.map { it.copy(verdict = binary(it.verdict)) },
        services = s.services.map { it.copy(verdict = binary(it.verdict)) }
    )

    /**
     * TorBox's state from its status page: the worst of its API / Torrent / Usenet / WebDAV resources when the page
     * lists any of them, else the page's aggregate state. Null = nothing readable (This TV checks api.torbox.app).
     */
    fun torBoxState(aggregate: SourceState?, resources: List<SourceService>): SourceState? {
        val mine = resources.filter { r -> TORBOX_PARTS.any { r.name.contains(it, ignoreCase = true) } && r.state != SourceState.UNKNOWN }
        if (mine.isNotEmpty()) return mine.maxBy { rank(it.state) }.state
        return aggregate?.takeIf { it != SourceState.UNKNOWN }
    }

    private fun rank(s: SourceState): Int = when (s) {
        SourceState.UP -> 0; SourceState.UNKNOWN -> 0; SourceState.DEGRADED -> 2; SourceState.MAINTENANCE -> 2; SourceState.DOWN -> 3
    }

    /** Down first, then Working, as the counters read ("N Down · N Working"). */
    fun counters(s: HealthState): Pair<Int, Int> = s.down to s.working
}
