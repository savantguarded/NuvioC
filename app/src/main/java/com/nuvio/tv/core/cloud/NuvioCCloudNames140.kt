package com.nuvio.tv.core.cloud

/**
 * [fork] Nuvio C round 140 CLOUD_NUMBERS_140: what a cloud file is, from its name. Official numbers every file S1E1, S1E2 and
 * so on, which made a show of every film. Pure, tested.
 */
object NuvioCCloudNames140 {
    private val MARKS = listOf(
        Regex("""(?<![A-Za-z0-9])[Ss](\d{1,2})[ ._-]*[Ee][Pp]?(\d{1,3})(?!\d)"""),
        Regex("""(?<![A-Za-z0-9])(\d{1,2})[xX](\d{2,3})(?![0-9A-Za-z])"""),
        Regex("""(?i)season[ ._-]*(\d{1,2})[ ._-]*episode[ ._-]*(\d{1,3})(?!\d)""")
    )
    private val YEAR = Regex("""(?<!\d)(19[2-9]\d|20[0-4]\d)(?!\d)""")
    private const val FOLDER = 4

    /** "S02E05", "2x05" or "Season 2 Episode 5" in [name]. */
    fun marks(name: String): Pair<Int, Int>? = MARKS.firstNotNullOfOrNull { r -> r.find(name)?.let { it.groupValues[1].toInt() to it.groupValues[2].toInt() } }

    /**
     * Season and episode of the file at [at] among [names] (with their [sizes]); null = a film. A folder of several files of
     * about the same size, none with a number or a year, keeps official's count: those are episodes named by hand.
     */
    fun number(names: List<String>, sizes: List<Long?>, at: Int): Pair<Int, Int>? {
        val name = names.getOrNull(at) ?: return null
        marks(name)?.let { return it }
        if (names.size < FOLDER || names.any { marks(it) != null || YEAR.containsMatchIn(it) }) return null
        val known = sizes.filterNotNull().filter { it > 0 }.sorted()
        if (known.size != names.size || known.last() > known[known.size / 2] * 2 || known.first() * 3 < known[known.size / 2]) return null
        return 1 to at + 1
    }

    fun number(item: CloudLibraryItem, file: CloudLibraryFile?): Pair<Int, Int>? {
        val files = item.playableFiles
        val at = files.indexOfFirst { it.stableKey == file?.stableKey }
        if (at < 0) return null
        return if (com.nuvio.tv.NuvioCFeatures.CLOUD_NUMBERS_140) number(files.map { it.name }, files.map { it.sizeBytes }, at) else 1 to at + 1
    }
}
