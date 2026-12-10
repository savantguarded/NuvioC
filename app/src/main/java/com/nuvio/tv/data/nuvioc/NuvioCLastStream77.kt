package com.nuvio.tv.data.nuvioc

import android.content.Context
import com.nuvio.tv.NuvioCFeatures
import com.nuvio.tv.core.nuvioc.NuvioCActiveProfile
import com.nuvio.tv.domain.model.Stream
import org.json.JSONObject

// [fork] Nuvio C round 77 STREAM_LAST_USED_77 (canvas "Nuvio C: Round 77", Streams board): the release you
// last played for a title, per profile, on this TV (never synced). The stream list and the player's Sources
// panel mark it "Last played" (same episode / film, same file) or "Same release" (same release group on
// another episode), and the stream list starts focus on it when you pick by hand.

enum class NuvioCStreamMark77 { LAST_PLAYED, SAME_RELEASE }

data class NuvioCLastStreamEntry77(
    val videoId: String,
    val bingeGroup: String?,
    val filename: String?,
    val infoHash: String?,
    val name: String?
)

object NuvioCLastStream77 {
    private const val PREFS = "nuvio_c_last_stream_77"
    private const val MAX_TITLES = 400

    @Volatile private var appContext: Context? = null

    fun init(context: Context) {
        if (appContext == null) appContext = context.applicationContext
    }

    private fun prefs() = appContext?.getSharedPreferences(PREFS + "_" + NuvioCActiveProfile.id(), Context.MODE_PRIVATE)

    /** Remembers [stream] as the one played for [contentId] / [videoId]. */
    /** The title the player is on (set as it plays a stream), for its Sources panel. */
    @Volatile var playerContentId: String? = null

    fun remember(contentId: String?, videoId: String?, stream: Stream) {
        remember(contentId, videoId, stream.behaviorHints?.bingeGroup, stream.behaviorHints?.filename, stream.infoHash, stream.getDisplayNameOrNull())
    }

    fun remember(contentId: String?, videoId: String?, bingeGroup: String?, filename: String?, infoHash: String?, name: String?) {
        if (!NuvioCFeatures.STREAM_LAST_USED_77) return
        val cid = contentId?.takeIf { it.isNotBlank() } ?: return
        val vid = videoId?.takeIf { it.isNotBlank() } ?: cid
        if (bingeGroup.isNullOrBlank() && filename.isNullOrBlank() && infoHash.isNullOrBlank()) return
        val p = prefs() ?: return
        val o = JSONObject()
            .put("v", vid)
            .put("t", System.currentTimeMillis())
        bingeGroup?.takeIf { it.isNotBlank() }?.let { o.put("b", it) }
        filename?.takeIf { it.isNotBlank() }?.let { o.put("f", it) }
        infoHash?.takeIf { it.isNotBlank() }?.let { o.put("h", it.lowercase()) }
        name?.takeIf { it.isNotBlank() }?.let { o.put("n", it.take(120)) }
        val e = p.edit().putString(cid, o.toString())
        if (p.all.size > MAX_TITLES) {
            // drop the oldest few
            p.all.entries.mapNotNull { (k, v) -> runCatching { k to JSONObject(v as String).optLong("t") }.getOrNull() }
                .sortedBy { it.second }.take(p.all.size - MAX_TITLES + 20).forEach { e.remove(it.first) }
        }
        e.apply()
    }

    fun get(contentId: String?): NuvioCLastStreamEntry77? {
        if (!NuvioCFeatures.STREAM_LAST_USED_77) return null
        val cid = contentId?.takeIf { it.isNotBlank() } ?: return null
        val raw = prefs()?.getString(cid, null) ?: return null
        return runCatching {
            val o = JSONObject(raw)
            NuvioCLastStreamEntry77(
                videoId = o.getString("v"),
                bingeGroup = o.optString("b").takeIf { it.isNotBlank() },
                filename = o.optString("f").takeIf { it.isNotBlank() },
                infoHash = o.optString("h").takeIf { it.isNotBlank() },
                name = o.optString("n").takeIf { it.isNotBlank() }
            )
        }.getOrNull()
    }

    /**
     * Pure rule (unit-tested): the one stream to mark in [streams] for [videoId], and how. A stream with the same
     * file (info hash, else file name) on the same episode / film = LAST_PLAYED; else the first with the same
     * release group (binge group) = SAME_RELEASE. Returns the index in [streams] or null.
     */
    fun pick(
        entry: NuvioCLastStreamEntry77?,
        videoId: String?,
        streams: List<Triple<String?, String?, String?>> // (bingeGroup, filename, infoHash)
    ): Pair<Int, NuvioCStreamMark77>? {
        if (entry == null || streams.isEmpty()) return null
        val sameVideo = videoId.isNullOrBlank() || videoId == entry.videoId
        if (sameVideo) {
            val i = streams.indexOfFirst { (_, fn, ih) ->
                (entry.infoHash != null && ih != null && ih.equals(entry.infoHash, ignoreCase = true)) ||
                    (entry.infoHash == null || ih == null) && entry.filename != null && fn != null && fn == entry.filename
            }
            if (i >= 0) return i to NuvioCStreamMark77.LAST_PLAYED
        }
        val bg = entry.bingeGroup ?: return null
        val j = streams.indexOfFirst { (b, _, _) -> b != null && b == bg }
        return if (j >= 0) j to NuvioCStreamMark77.SAME_RELEASE else null
    }

    fun pickIn(contentId: String?, videoId: String?, streams: List<Stream>): Pair<Int, NuvioCStreamMark77>? =
        pick(get(contentId), videoId, streams.map { Triple(it.behaviorHints?.bingeGroup, it.behaviorHints?.filename, it.infoHash) })
}
