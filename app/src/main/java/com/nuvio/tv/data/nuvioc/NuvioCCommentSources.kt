package com.nuvio.tv.data.nuvioc

// [fork] Nuvio C round 69 COMMENTS_V69 (boards 8a, 8b): IMDb user reviews and TMDB reviews beside Trakt comments.
// - IMDb has no public API: its own GraphQL endpoint (caching.graphql.imdb.com, already used by
//   NuvioCImdbTrailerResolver), reviews by helpfulness, 25 a page by cursor. Any failure just drops the IMDb tab.
// - TMDB: /movie|tv/{id}/reviews, 20 a page; films and shows only (TMDB has no episode reviews).
// Everything is mapped onto the app's review model (TraktCommentReview) with a source tag, so the reader overlay works
// unchanged. Pure parsing and ordering rules live in NuvioCCommentRules for the tests.

import android.util.Log
import com.nuvio.tv.BuildConfig
import com.nuvio.tv.domain.model.TraktCommentReview
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

/** One page from one source: [total] is the source's full count (for the tab), [next] its next page / cursor. */
data class NuvioCCommentPage(val items: List<TraktCommentReview>, val total: Int, val next: String?)

object NuvioCCommentRules {
    const val TRAKT = "trakt"
    const val IMDB = "imdb"
    const val TMDB = "tmdb"
    const val IMDB_PAGE = 25
    const val LOAD_MORE_WITHIN = 5

    /** A stable Long id per source review (the model keys cards by Long). */
    fun idOf(source: String, raw: String): Long = (source + ":" + raw).hashCode().toLong() and 0xFFFFFFFFL or (when (source) {
        IMDB -> 1L shl 40; TMDB -> 2L shl 40; else -> 0L
    })

    /** IMDb's GraphQL answer to reviews. Null when it isn't a reviews answer. */
    fun parseImdb(body: String): NuvioCCommentPage? = runCatching {
        val reviews = JSONObject(body).optJSONObject("data")?.optJSONObject("title")?.optJSONObject("reviews") ?: return null
        val total = reviews.optInt("total", 0)
        val edges = reviews.optJSONArray("edges")
        val items = (0 until (edges?.length() ?: 0)).mapNotNull { i ->
            val n = edges!!.optJSONObject(i)?.optJSONObject("node") ?: return@mapNotNull null
            val id = n.optString("id").takeIf { it.isNotBlank() } ?: return@mapNotNull null
            val text = n.optJSONObject("text")?.optJSONObject("originalText")?.optString("plainText")?.trim().orEmpty()
            if (text.isBlank()) return@mapNotNull null
            TraktCommentReview(
                id = idOf(IMDB, id),
                authorDisplayName = n.optJSONObject("author")?.optString("nickName")?.takeIf { it.isNotBlank() } ?: "IMDb user",
                comment = text,
                spoiler = n.optBoolean("spoiler", false),
                review = true,
                likes = n.optJSONObject("helpfulness")?.optInt("upVotes", 0) ?: 0,
                rating = n.optInt("authorRating", -1).takeIf { it in 1..10 },
                createdAt = n.optString("submissionDate").takeIf { it.isNotBlank() },
                source = IMDB,
                title = n.optJSONObject("summary")?.optString("originalText")?.trim()?.takeIf { it.isNotBlank() }
            )
        }
        val page = reviews.optJSONObject("pageInfo")
        NuvioCCommentPage(items, total, page?.optString("endCursor")?.takeIf { page.optBoolean("hasNextPage") && it.isNotBlank() })
    }.getOrNull()

    private val SPOILER_TAG = Regex("\\[/?spoiler\\]", RegexOption.IGNORE_CASE)

    /** TMDB's /reviews answer. Only [spoiler] tags mark spoilers (TMDB has no flag). */
    fun parseTmdb(body: String): NuvioCCommentPage? = runCatching {
        val o = JSONObject(body)
        val results = o.optJSONArray("results") ?: return null
        val page = o.optInt("page", 1)
        val pages = o.optInt("total_pages", 1)
        val items = (0 until results.length()).mapNotNull { i ->
            val r = results.optJSONObject(i) ?: return@mapNotNull null
            val raw = r.optString("content").trim().takeIf { it.isNotBlank() } ?: return@mapNotNull null
            val details = r.optJSONObject("author_details")
            TraktCommentReview(
                id = idOf(TMDB, r.optString("id")),
                authorDisplayName = details?.optString("username")?.takeIf { it.isNotBlank() } ?: r.optString("author").ifBlank { "TMDB user" },
                comment = raw.replace(SPOILER_TAG, "").trim(),
                containsInlineSpoilers = SPOILER_TAG.containsMatchIn(raw),
                review = true,
                likes = 0,
                rating = details?.optDouble("rating", Double.NaN)?.takeIf { !it.isNaN() }?.let { kotlin.math.round(it).toInt() }?.takeIf { it in 1..10 },
                createdAt = r.optString("created_at").takeIf { it.isNotBlank() },
                updatedAt = r.optString("updated_at").takeIf { it.isNotBlank() },
                source = TMDB
            )
        }
        NuvioCCommentPage(items, o.optInt("total_results", items.size), if (page < pages) (page + 1).toString() else null)
    }.getOrNull()

    /**
     * The All tab. Most liked: take turns between sources, each in its own order (like counts aren't comparable across
     * sites); a source with nothing left drops out of the rotation. Newest: one list by date (newest first).
     */
    fun mergeAll(lists: List<List<TraktCommentReview>>, newest: Boolean): List<TraktCommentReview> {
        if (newest) return lists.flatten().sortedByDescending { it.updatedAt ?: it.createdAt ?: "" }
        val out = ArrayList<TraktCommentReview>(lists.sumOf { it.size })
        val idx = IntArray(lists.size)
        while (true) {
            var added = false
            lists.forEachIndexed { s, l -> if (idx[s] < l.size) { out += l[idx[s]++]; added = true } }
            if (!added) break
        }
        return out
    }

    /** One source's own order under a sort: Most liked keeps the source's order (TMDB has no likes: by date). */
    fun sortSource(source: String, items: List<TraktCommentReview>, newest: Boolean): List<TraktCommentReview> =
        if (newest || source == TMDB) items.sortedByDescending { it.updatedAt ?: it.createdAt ?: "" } else items

    /** Tabs shown: All only with two or more sources; a source tab only when it returned comments. */
    fun tabs(counts: Map<String, Int>): List<String> {
        val with = listOf(TRAKT, IMDB, TMDB).filter { (counts[it] ?: 0) > 0 }
        return if (with.size >= 2) listOf("all") + with else emptyList()
    }

    /** Load the next page when focus gets within [LOAD_MORE_WITHIN] cards of the end of what's loaded. */
    fun shouldLoadMore(focusedIndex: Int, loaded: Int, hasMore: Boolean): Boolean =
        hasMore && loaded > 0 && focusedIndex >= loaded - LOAD_MORE_WITHIN
}

@Singleton
class NuvioCCommentSources @Inject constructor() {
    private val http: OkHttpClient by lazy {
        OkHttpClient.Builder().connectTimeout(8, TimeUnit.SECONDS).readTimeout(10, TimeUnit.SECONDS).callTimeout(15, TimeUnit.SECONDS).build()
    }
    private val tmdbIds = HashMap<String, Int?>()

    /** IMDb reviews of [imdbId] (title or episode), most helpful first; [cursor] for the next page. */
    suspend fun imdb(imdbId: String, cursor: String?, newest: Boolean = false): NuvioCCommentPage? = withContext(Dispatchers.IO) {
        if (!Regex("^tt\\d{6,}$").matches(imdbId)) return@withContext null
        val after = cursor?.let { ", after: \"" + it.replace("\"", "") + "\"" } ?: ""
        // [fork] round 70 REVIEWS_V70: Most liked asks for the vote order (HELPFULNESS_SCORE isn't the likes number the
        // card shows), Newest for the submission date so paging stays in order.
        val sort = if (com.nuvio.tv.NuvioCFeatures.REVIEWS_V70) com.nuvio.tv.core.nuvioc.NuvioCRound70Rules.imdbSort(newest) else "{by: HELPFULNESS_SCORE, order: DESC}"
        val gql = "query { title(id: \"$imdbId\") { reviews(first: ${NuvioCCommentRules.IMDB_PAGE}$after, sort: $sort) { " +
            "total pageInfo { endCursor hasNextPage } edges { node { id spoiler authorRating submissionDate " +
            "author { nickName } summary { originalText } text { originalText { plainText } } helpfulness { upVotes } } } } } }"
        runCatching {
            val req = Request.Builder().url("https://caching.graphql.imdb.com/")
                .post(JSONObject().put("query", gql).toString().toRequestBody("application/json".toMediaType()))
                .header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/127.0.0.0 Safari/537.36")
                .header("Accept", "application/json")
                .header("Origin", "https://www.imdb.com")
                .header("Referer", "https://www.imdb.com/")
                .header("x-imdb-client-name", "imdb-web-next-localized")
                .build()
            http.newCall(req).execute().use { r ->
                if (!r.isSuccessful) { Log.w(TAG, "IMDb reviews HTTP ${r.code}"); null }
                else r.body?.string()?.let { NuvioCCommentRules.parseImdb(it) }
            }
        }.onFailure { Log.w(TAG, "IMDb reviews failed: ${it.message}") }.getOrNull()
    }

    /** TMDB reviews of a film or show; [page] from 1. [id] is the app's id ("tmdb:123" or an IMDb "tt" id). */
    suspend fun tmdb(id: String, isShow: Boolean, page: String?): NuvioCCommentPage? = withContext(Dispatchers.IO) {
        val key = BuildConfig.TMDB_API_KEY.takeIf { it.isNotBlank() } ?: return@withContext null
        val tmdbId = resolveTmdb(id, isShow, key) ?: return@withContext null
        val kind = if (isShow) "tv" else "movie"
        get("https://api.themoviedb.org/3/$kind/$tmdbId/reviews?api_key=$key&page=${page ?: "1"}")?.let { NuvioCCommentRules.parseTmdb(it) }
    }

    private fun resolveTmdb(id: String, isShow: Boolean, key: String): Int? {
        Regex("^tmdb:(\\d+)").find(id.trim())?.let { return it.groupValues[1].toIntOrNull() }
        val imdb = id.substringBefore(':').takeIf { it.startsWith("tt") } ?: return null
        synchronized(tmdbIds) { if (tmdbIds.containsKey(imdb)) return tmdbIds[imdb] }
        val found = get("https://api.themoviedb.org/3/find/$imdb?api_key=$key&external_source=imdb_id")?.let { body ->
            runCatching { JSONObject(body).optJSONArray(if (isShow) "tv_results" else "movie_results")?.optJSONObject(0)?.optInt("id") }.getOrNull()
        }?.takeIf { it > 0 }
        synchronized(tmdbIds) { tmdbIds[imdb] = found }
        return found
    }

    private fun get(url: String): String? = runCatching {
        http.newCall(Request.Builder().url(url).header("Accept", "application/json").build()).execute().use { r ->
            if (r.isSuccessful) r.body?.string() else { Log.w(TAG, "TMDB HTTP ${r.code}"); null }
        }
    }.getOrNull()

    private companion object { const val TAG = "NuvioCComments" }
}
