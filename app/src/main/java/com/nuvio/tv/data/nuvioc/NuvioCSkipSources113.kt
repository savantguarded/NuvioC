package com.nuvio.tv.data.nuvioc

import android.content.Context
import android.os.SystemClock
import android.util.Log
import androidx.core.content.edit
import com.nuvio.tv.NuvioCFeatures
import com.nuvio.tv.core.nuvioc.NuvioCRound113Rules
import com.nuvio.tv.data.repository.SkipInterval
import com.nuvio.tv.ui.components.NuvioCSidebarStyle
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runInterruptible
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

/**
 * [fork] Nuvio C round 113 SKIP_SOURCES_113: skip times from SkipDB (skipdb.tv, data under ODbL) and TheIntroDB
 * (theintrodb.org) beside official's three, and the choice between all five: your order, and "Go with the majority".
 * Every source gets four seconds and none waits for another. Nothing is written to the TV: the answers stay in memory.
 */
@Singleton
class NuvioCSkipSources113 @Inject constructor(@ApplicationContext private val context: Context) {

    /** The profile's choices. Kept as one line of text, synced with the other Nuvio C settings: "major|skipdb,-introdb,...". */
    data class Config(val order: List<String> = NuvioCRound113Rules.DEFAULT_ORDER, val off: Set<String> = emptySet(), val majority: Boolean = true) {
        fun encode(): String = (if (majority) "major" else "order") + "|" + order.joinToString(",") { if (it in off) "-$it" else it }
    }

    companion object {
        const val KEY = "skip_sources"
        private const val TAG = "NuvioCSkip"
        private const val WAIT_MS = 4_000L

        fun decode(raw: String?): Config {
            if (raw.isNullOrBlank() || '|' !in raw) return Config()
            val names = raw.substringAfter('|').split(',').map { it.trim() }.filter { it.isNotEmpty() }
            return Config(
                NuvioCRound113Rules.order(names.map { it.removePrefix("-") }),
                names.filter { it.startsWith("-") }.map { it.removePrefix("-") }.filter { it in NuvioCRound113Rules.DEFAULT_ORDER }.toSet(),
                raw.substringBefore('|') != "order"
            )
        }

        private fun prefs(c: Context) = c.applicationContext.getSharedPreferences(NuvioCSidebarStyle.PREFS, Context.MODE_PRIVATE)
        fun read(c: Context): Config = decode(prefs(c).getString(KEY, null))
        fun save(c: Context, v: Config) = prefs(c).edit { putString(KEY, v.encode()) }

        /** Pure, for tests. SkipDB: { segments: { intro: { start_ms, end_ms, match } | null, ... } }. */
        fun skipDb(body: String): List<NuvioCRound113Rules.Skip> {
            val s = (Json.parseToJsonElement(body) as? JsonObject)?.get("segments") as? JsonObject ?: return emptyList()
            return NuvioCRound113Rules.PARTS.mapNotNull { part ->
                val o = s[part].let { it as? JsonObject ?: (it as? JsonArray)?.firstOrNull() as? JsonObject } ?: return@mapNotNull null
                if ((o["match"] as? JsonPrimitive)?.contentOrNull == "out-of-range") null else span("skipdb", part, o, openEnd = false)
            }
        }

        /** Pure, for tests. TheIntroDB: { intro: [{ start_ms, end_ms }], credits: [...] }; no start = 0, credits without an end run out the file. */
        fun theIntroDb(body: String): List<NuvioCRound113Rules.Skip> {
            val o = Json.parseToJsonElement(body) as? JsonObject ?: return emptyList()
            return listOf("intro" to "intro", "recap" to "recap", "credits" to "outro").mapNotNull { (name, part) ->
                val first = (o[name] as? JsonArray)?.firstOrNull() as? JsonObject ?: return@mapNotNull null
                span("theintrodb", part, first, openEnd = part == "outro", openStart = true)
            }
        }

        /**
         * Pure, for tests. IntroHater: [{ start, end, label, source, votes, seriesSkip }] in seconds. It also passes on
         * TheIntroDB, IntroDB and AniSkip, which are asked here already, so only its own community's rows count; else one
         * source would agree with itself. A time given for a whole series says nothing sure about one episode.
         */
        fun introHater(body: String): List<NuvioCRound113Rules.Skip> {
            val root = Json.parseToJsonElement(body)
            val rows = (root as? JsonArray ?: (root as? JsonObject)?.get("segments") as? JsonArray).orEmpty().mapNotNull { it as? JsonObject }
            fun JsonObject.p(k: String) = this[k] as? JsonPrimitive
            return rows.filter { it.p("source")?.contentOrNull?.lowercase() == "community" && it.p("seriesSkip")?.contentOrNull != "true" && (it.p("votes")?.doubleOrNull ?: 0.0) >= 0 }
                .sortedByDescending { it.p("votes")?.doubleOrNull ?: 0.0 }
                .mapNotNull { o ->
                    val part = when (o.p("label")?.contentOrNull?.lowercase()) { "intro", "opening" -> "intro"; "recap" -> "recap"; "credits", "outro", "ending" -> "outro"; else -> return@mapNotNull null }
                    val start = o.p("start")?.doubleOrNull; val end = o.p("end")?.doubleOrNull
                    if (start == null || end == null || !start.isFinite() || !end.isFinite() || start < 0 || end <= start) null else NuvioCRound113Rules.Skip("introhater", part, start, end)
                }.distinctBy { it.part }
        }

        private fun span(source: String, part: String, o: JsonObject, openEnd: Boolean, openStart: Boolean = false): NuvioCRound113Rules.Skip? {
            fun ms(k: String): Double? = (o[k] as? JsonPrimitive)?.doubleOrNull?.takeIf { it.isFinite() && it >= 0 }?.div(1000.0)
            val start = ms("start_ms") ?: if (openStart) 0.0 else return null
            val end = ms("end_ms") ?: if (openEnd) Double.MAX_VALUE else return null
            return if (end > start) NuvioCRound113Rules.Skip(source, part, start, end) else null
        }
    }

    private val http: OkHttpClient by lazy { OkHttpClient.Builder().callTimeout(WAIT_MS, TimeUnit.MILLISECONDS).build() }
    /** A source that said "too many" rests until then (elapsed time). */
    private val restUntil = java.util.concurrent.ConcurrentHashMap<String, Long>()

    val on: Boolean get() = NuvioCFeatures.SKIP_SOURCES_113
    fun config(): Config = read(context)

    /** [block]'s answer, or nothing when the source is off, slow or fails. */
    suspend fun ask(source: String, config: Config, block: suspend () -> List<SkipInterval>): List<SkipInterval> =
        if (source in config.off) emptyList() else withTimeoutOrNull(WAIT_MS) { block() }.orEmpty()

    /** Up to four seconds for anything else on the way (an anime's other ids). */
    suspend fun <T> within(block: suspend () -> T?): T? = withTimeoutOrNull(WAIT_MS) { block() }

    suspend fun skipDb(imdb: String, season: Int?, episode: Int?, length: Int? = null): List<SkipInterval> =
        get("skipdb", url("https://api.skipdb.tv/api/segments", imdb, season, episode).let { u ->
            if (length == null) u else u.newBuilder().addQueryParameter("duration", length.toString()).build() // round 120: its times are fitted to a file of this length
        }, ::skipDb, movie = season == null)

    suspend fun theIntroDb(imdb: String, season: Int?, episode: Int?): List<SkipInterval> =
        get("theintrodb", url("https://api.theintrodb.org/v4/media", imdb, season, episode), ::theIntroDb, movie = season == null)

    /** Round 125. Episodes only: IntroHater has no films. */
    suspend fun introHater(imdb: String, season: Int, episode: Int): List<SkipInterval> =
        get("introhater", "https://introhater.com/api/v1/segments".toHttpUrl().newBuilder().addPathSegment("$imdb:$season:$episode").build(), ::introHater, movie = false)

    private fun url(base: String, imdb: String, season: Int?, episode: Int?): HttpUrl = base.toHttpUrl().newBuilder().addQueryParameter("imdb_id", imdb).apply {
        if (season != null && episode != null) { addQueryParameter("season", season.toString()); addQueryParameter("episode", episode.toString()) }
    }.build()

    private suspend fun get(source: String, url: HttpUrl, parse: (String) -> List<NuvioCRound113Rules.Skip>, movie: Boolean): List<SkipInterval> {
        if ((restUntil[source] ?: 0L) > SystemClock.elapsedRealtime()) return emptyList()
        return try {
            val body = runInterruptible(Dispatchers.IO) {
                http.newCall(Request.Builder().url(url).header("Accept", "application/json").build()).execute().use { r ->
                    if (r.code == 429) restUntil[source] = SystemClock.elapsedRealtime() + (r.header("Retry-After")?.toLongOrNull() ?: 60L).coerceIn(1L, 86_400L) * 1000L
                    if (r.isSuccessful) r.body?.string() else null
                }
            } ?: return emptyList()
            parse(body).mapNotNull { s -> if (movie && s.part != "outro") null else SkipInterval(s.start, s.end, if (movie) "movie-credits" else s.part, source) }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.d(TAG, "$source: ${e.message}")
            emptyList()
        }
    }

    /** The times to use for an episode, one per part. */
    fun choose(all: List<SkipInterval>, config: Config): List<SkipInterval> {
        val by = HashMap<NuvioCRound113Rules.Skip, SkipInterval>()
        val skips = all.mapNotNull { i ->
            val part = when (i.type.lowercase()) {
                "intro", "op", "mixed-op" -> "intro"
                "outro", "ed", "mixed-ed", "credits", "ending", "movie-credits" -> "outro"
                "recap" -> "recap"
                else -> return@mapNotNull null
            }
            NuvioCRound113Rules.Skip(i.provider, part, i.startTime, i.endTime).also { by.putIfAbsent(it, i) }
        }
        return NuvioCRound113Rules.choose(skips, config.order, config.majority).mapNotNull { by[it] }
    }

    /** A film: the credits, stopping at the scene after them when IntroDB knows of one. */
    fun chooseFilm(all: List<SkipInterval>, config: Config): List<SkipInterval> {
        val scene = all.firstOrNull { it.type == "post-credits" }
        val credits = choose(all.filter { it.type == "movie-credits" }, config).firstOrNull()
        val safe = if (credits != null && scene != null && scene.startTime < credits.endTime && scene.endTime > credits.startTime) credits.copy(endTime = scene.startTime).takeIf { it.endTime > it.startTime } else credits
        return listOfNotNull(safe, scene)
    }
}
