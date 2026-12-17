package com.nuvio.tv.domain.model

// [fork] Nuvio C round 87 SHUFFLE_KEEP_PICK: one random episode per show and profile, kept until it is played or the
// viewer changes it in the details selector. Home's card and the details Play button both read it, so they agree.
// The kept pick is saved in EpisodeShuffleStore (this TV); this object also holds the newest pick in memory so a
// screen sees a new pick at once, before the store write lands (no second pick in between).

/** A kept random episode: its video id and when it was picked (epoch ms). */
data class NuvioCShufflePick(val videoId: String, val at: Long)

object NuvioCShuffleKeep {
    private val recent = java.util.concurrent.ConcurrentHashMap<String, NuvioCShufflePick>()

    private fun key(profileId: Int, contentId: String) = "$profileId|$contentId"

    /** Note a new pick (the caller also saves it to the store). */
    fun remember(profileId: Int, contentId: String, videoId: String, at: Long = System.currentTimeMillis()): NuvioCShufflePick =
        NuvioCShufflePick(videoId, at).also { recent[key(profileId, contentId)] = it }

    /** The newest pick known for the show: the store's or the one noted in memory, whichever is later. */
    fun current(profileId: Int, contentId: String, stored: NuvioCShufflePick?): NuvioCShufflePick? =
        newer(stored, recent[key(profileId, contentId)])

    fun newer(a: NuvioCShufflePick?, b: NuvioCShufflePick?): NuvioCShufflePick? = when {
        a == null -> b
        b == null -> a
        b.at >= a.at -> b
        else -> a
    }

    /**
     * The kept episode if it still counts: still in the show's list and available, not watched unless watched
     * episodes are allowed, and nothing of the show played since it was picked. Null = pick a new one.
     */
    fun keptVideo(
        pick: NuvioCShufflePick?,
        videos: List<Video>,
        includeWatched: Boolean,
        watched: Set<Pair<Int, Int>>,
        lastPlayedAt: Long?
    ): Video? {
        pick ?: return null
        if (lastPlayedAt != null && lastPlayedAt > pick.at) return null
        val video = videos.firstOrNull { it.id == pick.videoId } ?: return null
        val season = video.season ?: return null
        val episode = video.episode ?: return null
        if (video.available == false) return null
        if (!includeWatched && (season to episode) in watched) return null
        return video
    }
}
