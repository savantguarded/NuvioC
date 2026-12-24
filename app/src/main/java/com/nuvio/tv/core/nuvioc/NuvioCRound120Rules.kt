package com.nuvio.tv.core.nuvioc

/** [fork] round 120 pure rules (tests in NuvioCRound120Test). The queue's own rules: NuvioCQueueRules. */
object NuvioCRound120Rules {
    // ---- subtitle sync memory ----

    private const val SEP = "\u001F"
    private const val AUDIO = "\u001Eaudio"

    /** As round 70's key, but the size (which may arrive late) only counts for a file without a name. */
    fun syncKey(profile: Int, contentId: String?, videoId: String?, subtitleUrl: String, fileName: String?, fileSize: Long?): String? {
        val title = contentId?.takeIf { it.isNotBlank() } ?: return null
        val file = fileName?.trim()?.takeIf { it.isNotEmpty() } ?: fileSize?.takeIf { it > 0 }?.let { "#$it" } ?: return null
        return listOf("k120", profile.toString(), title, videoId.orEmpty(), subtitleUrl, file).joinToString(SEP)
    }

    fun tagged(key: String, audio: Boolean): String = if (audio) key + AUDIO else key

    /** The key, and whether its timing came from the audio. */
    fun untagged(saved: String): Pair<String, Boolean> = saved.removeSuffix(AUDIO) to saved.endsWith(AUDIO)

    // ---- skip times ----

    /** "TheIntroDB, 1:10 to 2:00 (3 sources answered)". */
    fun skipNote(source: String, startSec: Double, endSec: Double, sources: Int): String {
        val to = if (endSec >= Double.MAX_VALUE / 2) "the end" else clock(endSec)
        return "$source, ${clock(startSec)} to $to" + if (sources > 1) " ($sources sources answered)" else ""
    }

    fun clock(sec: Double): String {
        val s = sec.toLong().coerceAtLeast(0)
        return if (s >= 3600) "%d:%02d:%02d".format(java.util.Locale.US, s / 3600, s / 60 % 60, s % 60) else "%d:%02d".format(java.util.Locale.US, s / 60, s % 60)
    }

    // ---- a source that was skipped ----

    private val GONE = Regex("""\b(404|410|link expired|has expired|not found|no longer)\b""", RegexOption.IGNORE_CASE)
    private val REFUSED = Regex("""\b(401|402|403|429|451|forbidden|unauthori[sz]ed)\b""", RegexOption.IGNORE_CASE)
    private val SLOW = Regex("""timed? ?out|timeout|took too long|not start within""", RegexOption.IGNORE_CASE)

    /** [number]: which source it was, from 1. "First source took too long. Opening the next one." */
    fun skipped(number: Int, message: String): String {
        val which = when (number) { 1 -> "First source"; 2 -> "Second source"; 3 -> "Third source"; else -> "Source $number" }
        val why = when {
            GONE.containsMatchIn(message) -> "is no longer there"
            REFUSED.containsMatchIn(message) -> "was refused"
            SLOW.containsMatchIn(message) -> "took too long"
            else -> "didn\u2019t open"
        }
        return "$which $why. Opening the next one."
    }

    // ---- Concierge ----

    /** Where [titles] stand in [text], longest first, nothing twice, whole words only. */
    fun boldRanges(text: String, titles: List<String>): List<IntRange> {
        val found = ArrayList<IntRange>()
        titles.map { it.trim() }.filter { it.length > 1 }.distinct().sortedByDescending { it.length }.forEach { t ->
            var from = 0
            while (true) {
                val at = text.indexOf(t, from).takeIf { it >= 0 } ?: break
                val end = at + t.length
                val whole = (at == 0 || !text[at - 1].isLetterOrDigit()) && (end == text.length || !text[end].isLetterOrDigit())
                if (whole && found.none { it.first < end && at <= it.last }) found += at until end
                from = end
            }
        }
        return found.sortedBy { it.first }
    }

    fun titled(name: String, year: Int?): String = if (year == null || year <= 0 || name.endsWith("($year)")) name else "$name ($year)"

    // ---- a held Play ----

    /** "Resumes at 41:08, 1 hr 32 min left"; null when there is nothing to resume. */
    fun resumes(positionMs: Long, durationMs: Long): String? {
        if (positionMs < 1_000L) return null
        val left = (durationMs - positionMs) / 60_000L
        val at = "Resumes at " + clock(positionMs / 1000.0)
        if (durationMs <= 0L || left < 1L) return at
        return at + ", " + listOfNotNull((left / 60).takeIf { it > 0 }?.let { "$it hr" }, (left % 60).takeIf { it > 0 }?.let { "$it min" }).joinToString(" ") + " left"
    }

    // ---- Modern player's controls ----

    /** How much of the screen is left under a focused button's name: [foot] under the row of [row], the button [button] tall in its middle, all in dp. */
    fun underName(foot: Float, row: Float, button: Float, gap: Float, line: Float): Float = foot + (row - button) / 2f - gap - line
}
