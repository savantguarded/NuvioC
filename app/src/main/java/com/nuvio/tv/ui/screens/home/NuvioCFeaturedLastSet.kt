package com.nuvio.tv.ui.screens.home

// [fork] Nuvio C round 91 FEATURED_LAST_SET_91: the Featured carousel's last set, saved on this TV per profile
// (titles, TMDB facts / tagline, MDBList scores), so a fresh start opens on it at once instead of waiting for the
// add-ons. Plain org.json (no reflection, safe under R8). The time-based context line ("NEW EPISODE TODAY") is not
// kept: it is asked again with the fresh answers.

import android.content.Context
import com.nuvio.tv.core.di.NuvioCFeaturedInfo
import com.nuvio.tv.core.nuvioc.NuvioCRound91Rules
import com.nuvio.tv.domain.model.ContentType
import com.nuvio.tv.domain.model.MDBListRatings
import com.nuvio.tv.domain.model.MetaPreview
import com.nuvio.tv.domain.model.PosterShape
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

internal data class NuvioCFeaturedLastSet(
    val items: List<MetaPreview>,
    val infos: Map<String, NuvioCFeaturedInfo>,
    val ratings: Map<String, MDBListRatings>,
    /** Titles whose MDBList answer was in (with or without scores). */
    val ratingsDone: Set<String>
)

internal object NuvioCFeaturedLastSetStore {
    private const val VERSION = 1

    private fun file(context: Context, profile: Int) = File(context.filesDir, "nuvio_c_featured_last_$profile.json")

    fun load(context: Context, profile: Int): NuvioCFeaturedLastSet? = runCatching {
        val f = file(context, profile)
        if (!f.exists()) return null
        val root = JSONObject(f.readText())
        if (root.optInt("v") != VERSION) return null
        val arr = root.getJSONArray("items")
        val items = ArrayList<MetaPreview>()
        val infos = HashMap<String, NuvioCFeaturedInfo>()
        val ratings = HashMap<String, MDBListRatings>()
        val done = HashSet<String>()
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            val item = readItem(o.getJSONObject("m")) ?: continue
            items += item
            o.optJSONObject("info")?.let { infos[item.id] = readInfo(it) }
            o.optJSONObject("r")?.let { ratings[item.id] = readRatings(it) }
            if (o.optBoolean("rd")) done += item.id
        }
        if (items.isEmpty()) null else NuvioCFeaturedLastSet(items, infos, ratings, done)
    }.getOrNull()

    /** Returns the text written, so the caller can skip writing the same set again. */
    fun encode(set: NuvioCFeaturedLastSet): String {
        val arr = JSONArray()
        set.items.take(NuvioCRound91Rules.MAX_SAVED).forEach { item ->
            val o = JSONObject().put("m", writeItem(item))
            set.infos[item.id]?.let { o.put("info", writeInfo(it)) }
            set.ratings[item.id]?.let { o.put("r", writeRatings(it)) }
            if (item.id in set.ratingsDone) o.put("rd", true)
            arr.put(o)
        }
        return JSONObject().put("v", VERSION).put("items", arr).toString()
    }

    fun save(context: Context, profile: Int, text: String) {
        runCatching {
            val f = file(context, profile)
            val tmp = File(f.parentFile, f.name + ".tmp")
            tmp.writeText(text)
            if (!tmp.renameTo(f)) { f.delete(); tmp.renameTo(f) }
        }
    }

    // ---- MetaPreview (the fields the carousel and its buttons use) ----
    private fun writeItem(m: MetaPreview) = JSONObject().apply {
        put("id", m.id); put("type", m.type.name); put("rawType", m.rawType); put("name", m.name)
        put("shape", m.posterShape.name)
        putStr("poster", m.poster); putStr("bg", m.background); putStr("logo", m.logo); putStr("desc", m.description)
        putStr("release", m.releaseInfo); m.imdbRating?.let { put("imdbR", it.toDouble()) }
        put("genres", JSONArray(m.genres))
        putStr("runtime", m.runtime); putStr("status", m.status); putStr("age", m.ageRating); putStr("lang", m.language)
        putStr("released", m.released); putStr("country", m.country); putStr("imdb", m.imdbId); putStr("slug", m.slug)
        putStr("land", m.landscapePoster); putStr("rawPoster", m.rawPosterUrl)
        put("director", JSONArray(m.director)); put("writer", JSONArray(m.writer))
        put("ytIds", JSONArray(m.trailerYtIds)); put("tUrls", JSONArray(m.trailerUrls))
        m.seasonCount?.let { put("seasons", it) }; m.voteCount?.let { put("votes", it) }
        putStr("addon", m.sourceAddonBaseUrl)
        m.mdbListRatings?.let { put("mdb", writeRatings(it)) }
        put("order", JSONArray(m.mdbListRatingOrder)); put("cast", JSONArray(m.nuvioCCast))
    }

    private fun readItem(o: JSONObject): MetaPreview? {
        val id = o.str("id") ?: return null
        val name = o.str("name") ?: return null
        val type = runCatching { ContentType.valueOf(o.getString("type")) }.getOrNull() ?: return null
        val shape = runCatching { PosterShape.valueOf(o.getString("shape")) }.getOrNull() ?: return null
        val base = MetaPreview(
            id = id, type = type, rawType = o.str("rawType") ?: type.toApiString(), name = name,
            poster = o.str("poster"), posterShape = shape, background = o.str("bg"), logo = o.str("logo"),
            description = o.str("desc"), releaseInfo = o.str("release"),
            imdbRating = if (o.has("imdbR")) o.getDouble("imdbR").toFloat() else null,
            genres = o.strings("genres"),
            runtime = o.str("runtime"), status = o.str("status"), ageRating = o.str("age"), language = o.str("lang"),
            released = o.str("released"), country = o.str("country"), imdbId = o.str("imdb"), slug = o.str("slug"),
            landscapePoster = o.str("land"), rawPosterUrl = o.str("rawPoster"),
            director = o.strings("director"), writer = o.strings("writer"),
            trailerYtIds = o.strings("ytIds"), trailerUrls = o.strings("tUrls"),
            seasonCount = if (o.has("seasons")) o.getInt("seasons") else null,
            voteCount = if (o.has("votes")) o.getInt("votes") else null,
            sourceAddonBaseUrl = o.str("addon"),
            mdbListRatings = o.optJSONObject("mdb")?.let { readRatings(it) },
            nuvioCCast = o.strings("cast")
        )
        val order = o.strings("order")
        return if (order.isEmpty()) base else base.copy(mdbListRatingOrder = order)
    }

    // ---- TMDB facts (context line left out on purpose: it depends on the day) ----
    private fun writeInfo(i: NuvioCFeaturedInfo) = JSONObject().apply {
        putStr("tagline", i.tagline); putStr("release", i.releaseDate); i.latestSeason?.let { put("ls", it) }
        putStr("lsDate", i.latestSeasonAirDate); putStr("cert", i.certificate); i.seasons?.let { put("seasons", it) }
        putStr("identity", i.identity)
        i.lastAired?.let { (s, e, d) -> put("la", JSONArray().put(s).put(e).put(d)) }
    }

    private fun readInfo(o: JSONObject) = NuvioCFeaturedInfo(
        tagline = o.str("tagline"), releaseDate = o.str("release"),
        latestSeason = if (o.has("ls")) o.getInt("ls") else null, latestSeasonAirDate = o.str("lsDate"),
        certificate = o.str("cert"), seasons = if (o.has("seasons")) o.getInt("seasons") else null,
        identity = o.str("identity"),
        lastAired = o.optJSONArray("la")?.takeIf { it.length() == 3 }?.let { Triple(it.getInt(0), it.getInt(1), it.getString(2)) }
    )

    // ---- MDBList scores ----
    private fun writeRatings(r: MDBListRatings) = JSONObject().apply {
        r.trakt?.let { put("trakt", it) }; r.imdb?.let { put("imdb", it) }; r.tmdb?.let { put("tmdb", it) }
        r.letterboxd?.let { put("lb", it) }; r.tomatoes?.let { put("rt", it) }; r.audience?.let { put("aud", it) }
        r.metacritic?.let { put("mc", it) }; r.mal?.let { put("mal", it) }
        put("rtC", r.tomatoesCertified); put("audC", r.audienceCertified)
    }

    private fun readRatings(o: JSONObject) = MDBListRatings(
        trakt = o.dbl("trakt"), imdb = o.dbl("imdb"), tmdb = o.dbl("tmdb"), letterboxd = o.dbl("lb"),
        tomatoes = o.dbl("rt"), audience = o.dbl("aud"), metacritic = o.dbl("mc"), mal = o.dbl("mal"),
        tomatoesCertified = o.optBoolean("rtC"), audienceCertified = o.optBoolean("audC")
    )

    private fun JSONObject.putStr(key: String, value: String?) { if (value != null) put(key, value) }
    private fun JSONObject.str(key: String): String? = if (has(key) && !isNull(key)) getString(key) else null
    private fun JSONObject.dbl(key: String): Double? = if (has(key) && !isNull(key)) getDouble(key) else null
    private fun JSONObject.strings(key: String): List<String> {
        val a = optJSONArray(key) ?: return emptyList()
        return (0 until a.length()).mapNotNull { a.optString(it).takeIf { s -> s.isNotEmpty() } }
    }
}
